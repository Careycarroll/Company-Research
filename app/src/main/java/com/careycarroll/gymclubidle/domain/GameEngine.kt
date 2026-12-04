package com.careycarroll.gymclubidle.domain

import kotlin.math.floor
import kotlin.math.pow

sealed interface GameEvent {
    data class RoomCompleted(val roomId: RoomId, val cashEarned: BigNum, val reps: Int) : GameEvent
    data class Tapped(val roomId: RoomId, val cashEarned: BigNum) : GameEvent
    data class ResourceDropped(val resource: ResourceType, val amount: Int) : GameEvent
}

data class TickResult(
    val state: GameState,
    val events: List<GameEvent> = emptyList()
)

data class OfflineSummary(
    val state: GameState,
    val elapsedSeconds: Double,
    val cashEarned: BigNum
)

data class BulkPurchase(
    val levelsBought: Int,
    val totalCost: BigNum
)

object GameEngine {

    private const val PRESTIGE_BASE_CASH = 2_500.0
    private const val DROP_EVERY_N_REPS = 5L

    fun clubMultiplier(state: GameState): Double {
        var mult = state.clubTier.baseMultiplier

        // Unspent PR cards give +15% each; Trophy Shards give +20% each forever
        mult *= (1.0 + state.prCards * 0.15)
        val shards = state.resources[ResourceType.TROPHY_SHARDS] ?: 0
        mult *= (1.0 + shards * 0.20)

        // Locker Room synergy: +1% club satisfaction per level above 1
        val lockerLevel = state.rooms[RoomId.LOCKER]?.level ?: 1
        if (lockerLevel > 1) {
            mult *= (1.0 + (lockerLevel - 1) * 0.01)
        }

        // Standard club upgrades
        for (upg in GameConfig.upgrades) {
            if (upg.kind == UpgradeKind.CLUB_MULTIPLIER) {
                val lvl = state.upgrades[upg.id] ?: 0
                mult *= (1.0 + lvl * upg.multiplierPerLevel)
            }
        }

        // Franchise perks
        for (perk in GameConfig.franchisePerks) {
            if (perk.kind == PerkKind.CLUB_YIELD) {
                val lvl = state.franchisePerks[perk.id] ?: 0
                mult *= (1.0 + lvl * perk.effectPerLevel)
            }
        }

        // Active duration skills
        for (skill in GameConfig.skills) {
            val s = state.skills[skill.id]
            if (s != null && s.activeRemainingSec > 0.0 && skill.rateMultiplier > 1.0) {
                mult *= skill.rateMultiplier
            }
        }
        return mult
    }

    fun cooldownRecoveryMultiplier(state: GameState): Double {
        var mult = 1.0
        val yoga = state.rooms[RoomId.YOGA]
        if (yoga != null && yoga.unlocked) {
            mult += yoga.level * 0.02
        }
        for (perk in GameConfig.franchisePerks) {
            if (perk.kind == PerkKind.COOLDOWN_RECOVERY) {
                val lvl = state.franchisePerks[perk.id] ?: 0
                mult += lvl * perk.effectPerLevel
            }
        }
        return mult
    }

    fun offlineGainMultiplier(state: GameState): Double {
        val sauna = state.rooms[RoomId.SAUNA]
        return if (sauna != null && sauna.unlocked) {
            1.0 + sauna.level * 0.05
        } else {
            1.0
        }
    }

    fun roomSpeedMultiplier(state: GameState, roomId: RoomId): Double {
        var mult = 1.0
        for (upg in GameConfig.upgrades) {
            if (upg.roomId == roomId && upg.kind == UpgradeKind.SPEED) {
                val lvl = state.upgrades[upg.id] ?: 0
                mult *= (1.0 + lvl * upg.multiplierPerLevel)
            }
        }
        val bro = GameConfig.gymBros.firstOrNull { it.roomId == roomId }
        val roomState = state.rooms[roomId]
        if (bro != null && roomState?.broRecruited == true) {
            val stars = state.broStars[bro.id] ?: 0
            mult *= bro.speedMultiplier * (1.0 + stars * 0.15)
        }
        return mult
    }

    fun roomYieldMultiplier(state: GameState, roomId: RoomId): Double {
        var mult = 1.0
        for (upg in GameConfig.upgrades) {
            if (upg.roomId == roomId && (upg.kind == UpgradeKind.YIELD || upg.kind == UpgradeKind.TAP_POWER)) {
                val lvl = state.upgrades[upg.id] ?: 0
                mult *= (1.0 + lvl * upg.multiplierPerLevel)
            }
        }
        val bro = GameConfig.gymBros.firstOrNull { it.roomId == roomId }
        val roomState = state.rooms[roomId]
        if (bro != null && roomState?.broRecruited == true) {
            val stars = state.broStars[bro.id] ?: 0
            mult *= bro.yieldMultiplier * (1.0 + stars * 0.25)
        }
        return mult
    }

    fun roomCashPerCycle(state: GameState, roomId: RoomId): BigNum {
        val def = GameConfig.roomDef(roomId)
        val roomState = state.rooms[roomId] ?: return BigNum.ZERO
        if (!roomState.unlocked) return BigNum.ZERO
        val levelMult = roomState.level.toDouble()
        return def.baseCashPerCycle * levelMult * roomYieldMultiplier(state, roomId) * clubMultiplier(state)
    }

    fun roomCycleSeconds(state: GameState, roomId: RoomId): Double {
        val def = GameConfig.roomDef(roomId)
        return (def.baseCycleSeconds / roomSpeedMultiplier(state, roomId)).coerceAtLeast(0.25)
    }

    fun roomRatePerSec(state: GameState, roomId: RoomId): BigNum {
        val roomState = state.rooms[roomId] ?: return BigNum.ZERO
        if (!roomState.unlocked) return BigNum.ZERO
        return roomCashPerCycle(state, roomId) / roomCycleSeconds(state, roomId)
    }

    fun totalRatePerSec(state: GameState): BigNum {
        var total = BigNum.ZERO
        for (def in GameConfig.rooms) {
            total += roomRatePerSec(state, def.id)
        }
        return total
    }

    fun tick(state: GameState, dtSeconds: Double, nowMs: Long = state.lastTickMs): TickResult {
        if (dtSeconds <= 0.0) {
            return TickResult(state.copy(lastTickMs = nowMs))
        }

        val updatedRooms = state.rooms.toMutableMap()
        val updatedResources = state.resources.toMutableMap()
        val events = mutableListOf<GameEvent>()
        var earnedCash = BigNum.ZERO
        var earnedReps = 0L
        var runningTotalReps = state.totalReps

        for (def in GameConfig.rooms) {
            val roomState = updatedRooms[def.id] ?: continue
            if (!roomState.unlocked) continue

            val cycleSec = roomCycleSeconds(state, def.id)
            val progressDelta = dtSeconds / cycleSec
            val totalProgress = roomState.cycleProgress + progressDelta
            val completedCycles = floor(totalProgress).toInt()
            val remainder = totalProgress - completedCycles

            if (completedCycles > 0) {
                val cash = roomCashPerCycle(state, def.id) * completedCycles.toDouble()
                earnedCash += cash
                earnedReps += completedCycles.toLong()
                events += GameEvent.RoomCompleted(def.id, cash, completedCycles)

                val prevBucket = runningTotalReps / DROP_EVERY_N_REPS
                runningTotalReps += completedCycles.toLong()
                val newBucket = runningTotalReps / DROP_EVERY_N_REPS
                val drops = (newBucket - prevBucket).toInt()
                if (drops > 0) {
                    updatedResources[def.dropResource] = (updatedResources[def.dropResource] ?: 0) + drops
                    events += GameEvent.ResourceDropped(def.dropResource, drops)
                }
            }

            updatedRooms[def.id] = roomState.copy(cycleProgress = remainder)
        }

        val cdMult = cooldownRecoveryMultiplier(state)
        val updatedSkills = state.skills.mapValues { (_, skillState) ->
            SkillState(
                activeRemainingSec = (skillState.activeRemainingSec - dtSeconds).coerceAtLeast(0.0),
                cooldownRemainingSec = (skillState.cooldownRemainingSec - dtSeconds * cdMult).coerceAtLeast(0.0)
            )
        }

        val nextState = state.copy(
            cash = state.cash + earnedCash,
            runCashEarned = state.runCashEarned + earnedCash,
            worldCashEarned = state.worldCashEarned + earnedCash,
            totalCashEarned = state.totalCashEarned + earnedCash,
            totalReps = state.totalReps + earnedReps,
            rooms = updatedRooms,
            skills = updatedSkills,
            resources = updatedResources,
            lastTickMs = nowMs
        )
        return TickResult(nextState, events)
    }

    fun tapActiveRoom(state: GameState): TickResult {
        val roomId = state.activeRoom
        val roomState = state.rooms[roomId] ?: return TickResult(state)
        if (!roomState.unlocked) return TickResult(state)

        val def = GameConfig.roomDef(roomId)
        var tapMult = roomState.level.toDouble() * clubMultiplier(state)
        for (upg in GameConfig.upgrades) {
            if (upg.kind == UpgradeKind.TAP_POWER) {
                val lvl = state.upgrades[upg.id] ?: 0
                tapMult *= (1.0 + lvl * upg.multiplierPerLevel)
            }
        }
        for (perk in GameConfig.franchisePerks) {
            if (perk.kind == PerkKind.TAP_POWER) {
                val lvl = state.franchisePerks[perk.id] ?: 0
                tapMult *= (1.0 + lvl * perk.effectPerLevel)
            }
        }
        val tapCash = def.baseTapCash * tapMult

        val boostedProgress = roomState.cycleProgress + 0.25
        val completed = floor(boostedProgress).toInt()
        val remainder = boostedProgress - completed

        val events = mutableListOf<GameEvent>(GameEvent.Tapped(roomId, tapCash))
        var cycleCash = BigNum.ZERO
        if (completed > 0) {
            cycleCash = roomCashPerCycle(state, roomId) * completed.toDouble()
            events += GameEvent.RoomCompleted(roomId, cycleCash, completed)
        }

        val totalGain = tapCash + cycleCash
        val updatedRooms = state.rooms.toMutableMap()
        updatedRooms[roomId] = roomState.copy(cycleProgress = remainder)

        return TickResult(
            state = state.copy(
                cash = state.cash + totalGain,
                runCashEarned = state.runCashEarned + totalGain,
                worldCashEarned = state.worldCashEarned + totalGain,
                totalCashEarned = state.totalCashEarned + totalGain,
                totalReps = state.totalReps + 1L + completed.toLong(),
                rooms = updatedRooms
            ),
            events = events
        )
    }

    fun selectRoom(state: GameState, roomId: RoomId): GameState {
        val room = state.rooms[roomId] ?: return state
        if (!room.unlocked) return state
        return state.copy(activeRoom = roomId)
    }

    fun setBuyAmount(state: GameState, buyAmount: BuyAmount): GameState =
        state.copy(buyAmount = buyAmount)

    fun unlockRoom(state: GameState, roomId: RoomId): GameState {
        val room = state.rooms[roomId] ?: return state
        if (room.unlocked) return state
        val def = GameConfig.roomDef(roomId)
        if (state.cash < def.unlockCost) return state

        val updated = state.rooms.toMutableMap()
        updated[roomId] = room.copy(unlocked = true, level = 1, cycleProgress = 0.0)
        return state.copy(
            cash = (state.cash - def.unlockCost).coerceAtLeastZero(),
            activeRoom = roomId,
            rooms = updated
        )
    }

    fun previewRoomUpgrade(state: GameState, roomId: RoomId, buyAmount: BuyAmount = state.buyAmount): BulkPurchase {
        val room = state.rooms[roomId] ?: return BulkPurchase(0, BigNum.ZERO)
        if (!room.unlocked) return BulkPurchase(0, BigNum.ZERO)
        val def = GameConfig.roomDef(roomId)

        var level = room.level
        var remainingCash = state.cash
        var totalCost = BigNum.ZERO
        var bought = 0
        val cap = buyAmount.count

        while (bought < cap) {
            val nextCost = GameConfig.roomLevelCost(def, level)
            if (remainingCash < nextCost) break
            remainingCash = (remainingCash - nextCost).coerceAtLeastZero()
            totalCost += nextCost
            level += 1
            bought += 1
        }
        return if (bought == 0) {
            BulkPurchase(0, GameConfig.roomLevelCost(def, room.level))
        } else {
            BulkPurchase(bought, totalCost)
        }
    }

    fun upgradeRoom(state: GameState, roomId: RoomId, buyAmount: BuyAmount = state.buyAmount): GameState {
        val room = state.rooms[roomId] ?: return state
        if (!room.unlocked) return state
        val preview = previewRoomUpgrade(state, roomId, buyAmount)
        if (preview.levelsBought <= 0 || state.cash < preview.totalCost) return state

        val updated = state.rooms.toMutableMap()
        updated[roomId] = room.copy(level = room.level + preview.levelsBought)
        return state.copy(
            cash = (state.cash - preview.totalCost).coerceAtLeastZero(),
            rooms = updated
        )
    }

    fun previewUpgradePurchase(state: GameState, upgradeId: String, buyAmount: BuyAmount = state.buyAmount): BulkPurchase {
        val def = GameConfig.upgradeDef(upgradeId) ?: return BulkPurchase(0, BigNum.ZERO)
        val room = state.rooms[def.roomId] ?: return BulkPurchase(0, BigNum.ZERO)
        if (!room.unlocked) return BulkPurchase(0, BigNum.ZERO)

        var level = state.upgrades[upgradeId] ?: 0
        if (level >= def.maxLevel) return BulkPurchase(0, BigNum.ZERO)

        var remainingCash = state.cash
        var totalCost = BigNum.ZERO
        var bought = 0
        val cap = buyAmount.count

        while (bought < cap && level < def.maxLevel) {
            val nextCost = GameConfig.upgradeCost(def, level)
            if (remainingCash < nextCost) break
            remainingCash = (remainingCash - nextCost).coerceAtLeastZero()
            totalCost += nextCost
            level += 1
            bought += 1
        }
        return if (bought == 0) {
            BulkPurchase(0, GameConfig.upgradeCost(def, state.upgrades[upgradeId] ?: 0))
        } else {
            BulkPurchase(bought, totalCost)
        }
    }

    fun buyUpgrade(state: GameState, upgradeId: String, buyAmount: BuyAmount = state.buyAmount): GameState {
        val def = GameConfig.upgradeDef(upgradeId) ?: return state
        val preview = previewUpgradePurchase(state, upgradeId, buyAmount)
        if (preview.levelsBought <= 0 || state.cash < preview.totalCost) return state

        val updatedUpgrades = state.upgrades.toMutableMap()
        val currentLevel = state.upgrades[upgradeId] ?: 0
        updatedUpgrades[upgradeId] = (currentLevel + preview.levelsBought).coerceAtMost(def.maxLevel)
        return state.copy(
            cash = (state.cash - preview.totalCost).coerceAtLeastZero(),
            upgrades = updatedUpgrades
        )
    }

    fun recruitGymBro(state: GameState, broId: String): GameState {
        val def = GameConfig.broDef(broId) ?: return state
        val room = state.rooms[def.roomId] ?: return state
        if (!room.unlocked || room.broRecruited) return state
        if (state.cash < def.recruitCost) return state

        val updatedRooms = state.rooms.toMutableMap()
        updatedRooms[def.roomId] = room.copy(broRecruited = true)
        return state.copy(
            cash = (state.cash - def.recruitCost).coerceAtLeastZero(),
            rooms = updatedRooms
        )
    }

    fun starUpGymBro(state: GameState, broId: String): GameState {
        val def = GameConfig.broDef(broId) ?: return state
        val room = state.rooms[def.roomId] ?: return state
        if (!room.unlocked || !room.broRecruited) return state

        val currentStars = state.broStars[broId] ?: 0
        val cost = GameConfig.broStarCost(currentStars)
        val available = state.resources[def.starResource] ?: 0
        if (available < cost) return state

        val updatedResources = state.resources.toMutableMap()
        updatedResources[def.starResource] = available - cost
        val updatedStars = state.broStars.toMutableMap()
        updatedStars[broId] = currentStars + 1

        return state.copy(
            resources = updatedResources,
            broStars = updatedStars
        )
    }

    fun triggerSkill(state: GameState, skillId: String): GameState {
        val def = GameConfig.skillDef(skillId) ?: return state
        val current = state.skills[skillId] ?: SkillState()
        if (current.cooldownRemainingSec > 0.0 || current.activeRemainingSec > 0.0) return state

        var nextState = state
        if (def.instantBurstCycles > 0) {
            var burstCash = BigNum.ZERO
            var burstReps = 0L
            for (roomDef in GameConfig.rooms) {
                val room = nextState.rooms[roomDef.id] ?: continue
                if (room.unlocked) {
                    burstCash += roomCashPerCycle(nextState, roomDef.id) * def.instantBurstCycles.toDouble()
                    burstReps += def.instantBurstCycles.toLong()
                }
            }
            nextState = nextState.copy(
                cash = nextState.cash + burstCash,
                runCashEarned = nextState.runCashEarned + burstCash,
                worldCashEarned = nextState.worldCashEarned + burstCash,
                totalCashEarned = nextState.totalCashEarned + burstCash,
                totalReps = nextState.totalReps + burstReps
            )
        }

        val updatedSkills = nextState.skills.toMutableMap()
        updatedSkills[skillId] = SkillState(
            activeRemainingSec = def.durationSeconds,
            cooldownRemainingSec = def.cooldownSeconds
        )
        return nextState.copy(skills = updatedSkills)
    }

    fun prestigePreviewCards(state: GameState): Int {
        val ratio = (state.runCashEarned / PRESTIGE_BASE_CASH).toDouble()
        if (ratio < 1.0) return 0
        return floor(ratio.pow(0.4)).toInt().coerceAtLeast(1)
    }

    fun prestige(state: GameState): GameState {
        val earnedCards = prestigePreviewCards(state)
        if (earnedCards <= 0) return state

        val seedLevel = state.franchisePerks["perk_seed_cash"] ?: 0
        val startingCash = BigNum.of(seedLevel * 150.0)

        return state.copy(
            cash = startingCash,
            runCashEarned = BigNum.ZERO,
            activeRoom = RoomId.LOCKER,
            rooms = GameState.defaultRooms(),
            upgrades = emptyMap(),
            skills = emptyMap(),
            prestigeCount = state.prestigeCount + 1,
            prCards = state.prCards + earnedCards
        )
    }

    fun buyFranchisePerk(state: GameState, perkId: String): GameState {
        val def = GameConfig.perkDef(perkId) ?: return state
        val currentLevel = state.franchisePerks[perkId] ?: 0
        if (currentLevel >= def.maxLevel) return state
        val cost = GameConfig.perkCardCost(def, currentLevel)
        if (state.prCards < cost) return state

        val updated = state.franchisePerks.toMutableMap()
        updated[perkId] = currentLevel + 1
        return state.copy(
            prCards = state.prCards - cost,
            franchisePerks = updated
        )
    }

    fun canPromoteWorld(state: GameState): Boolean {
        val next = state.clubTier.next() ?: return false
        return state.worldCashEarned >= state.clubTier.promotionGateCash
    }

    fun promoteWorld(state: GameState): GameState {
        val nextTier = state.clubTier.next() ?: return state
        if (!canPromoteWorld(state)) return state

        val updatedResources = state.resources.toMutableMap()
        val currentShards = updatedResources[ResourceType.TROPHY_SHARDS] ?: 0
        updatedResources[ResourceType.TROPHY_SHARDS] = currentShards + state.clubTier.trophyShardReward

        return state.copy(
            cash = BigNum.ZERO,
            runCashEarned = BigNum.ZERO,
            worldCashEarned = BigNum.ZERO,
            activeRoom = RoomId.LOCKER,
            rooms = GameState.defaultRooms(),
            upgrades = emptyMap(),
            skills = emptyMap(),
            franchisePerks = emptyMap(),
            prCards = 0,
            prestigeCount = 0,
            clubTier = nextTier,
            resources = updatedResources
        )
    }

    fun offlineProgress(
        state: GameState,
        nowMs: Long,
        maxOfflineSeconds: Double = 8 * 3600.0
    ): OfflineSummary {
        if (state.lastTickMs <= 0L || nowMs <= state.lastTickMs) {
            return OfflineSummary(state.copy(lastTickMs = nowMs), 0.0, BigNum.ZERO)
        }
        val elapsed = ((nowMs - state.lastTickMs) / 1000.0).coerceIn(0.0, maxOfflineSeconds)
        val effectiveElapsed = elapsed * offlineGainMultiplier(state)
        val before = state.cash
        val result = tick(state, effectiveElapsed, nowMs)
        val gained = (result.state.cash - before).coerceAtLeastZero()
        return OfflineSummary(result.state, elapsed, gained)
    }
}
