package com.careycarroll.gymclubidle.domain

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.pow

sealed interface GameEvent {
    data class FloorCompleted(val floorId: Int, val cashEarned: BigNum, val reps: Int) : GameEvent
    data class Tapped(val floorId: Int, val cashEarned: BigNum) : GameEvent
    data class SupplementDropped(val supplementId: String, val name: String) : GameEvent
    data class MachineCleared(val rank: Int, val name: String, val shardsEarned: Int) : GameEvent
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
    private const val SUPPLEMENT_EVERY_N_REPS = 25L

    fun clubMultiplier(state: GameState): Double {
        var mult = state.clubTier.baseMultiplier

        // Unspent Strength gives +10% each; Trophy Shards give +25% each forever
        mult *= (1.0 + state.strength * 0.10)
        mult *= (1.0 + state.trophyShards * 0.25)

        // Run universal cash upgrades
        for (upg in GameConfig.runUpgrades) {
            if (upg.kind == RunUpgradeKind.CLUB_CASH) {
                val lvl = state.runUpgrades[upg.id] ?: 0
                mult *= (1.0 + lvl * upg.effectPerLevel)
            }
        }

        // Persistent universal cash upgrades
        for (perk in GameConfig.persistentUpgrades) {
            if (perk.kind == PersistentKind.CLUB_YIELD) {
                val lvl = state.persistentUpgrades[perk.id] ?: 0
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

        // Active cash supplements
        for (supp in GameConfig.supplements) {
            if (supp.kind == SupplementKind.CASH_BOOST && (state.activeSupplements[supp.id] ?: 0.0) > 0.0) {
                mult *= supp.multiplier
            }
        }

        mult *= machineRewardMultiplier(state, MachineRewardKind.CLUB_CASH)
        return mult
    }

    fun machineRewardMultiplier(state: GameState, kind: MachineRewardKind): Double {
        var mult = 1.0
        for (machine in GameConfig.machines) {
            if (machine.rank < state.machineRank && machine.rewardKind == kind) {
                mult *= (1.0 + machine.rewardBonus)
            }
        }
        return mult
    }

    fun currencyYieldMultiplier(state: GameState): Double {
        var mult = 1.0
        for (upg in GameConfig.runUpgrades) {
            if (upg.kind == RunUpgradeKind.CURRENCY_YIELD) {
                val lvl = state.runUpgrades[upg.id] ?: 0
                mult *= (1.0 + lvl * upg.effectPerLevel)
            }
        }
        for (perk in GameConfig.persistentUpgrades) {
            if (perk.kind == PersistentKind.CURRENCY_YIELD) {
                val lvl = state.persistentUpgrades[perk.id] ?: 0
                mult *= (1.0 + lvl * perk.effectPerLevel)
            }
        }
        mult *= machineRewardMultiplier(state, MachineRewardKind.CURRENCY_YIELD)
        return mult
    }

    fun cooldownRecoveryMultiplier(state: GameState): Double {
        var mult = 1.0
        for (upg in GameConfig.runUpgrades) {
            if (upg.kind == RunUpgradeKind.COOLDOWN_SPEED) {
                val lvl = state.runUpgrades[upg.id] ?: 0
                mult += lvl * upg.effectPerLevel
            }
        }
        for (perk in GameConfig.persistentUpgrades) {
            if (perk.kind == PersistentKind.COOLDOWN_RECOVERY) {
                val lvl = state.persistentUpgrades[perk.id] ?: 0
                mult += lvl * perk.effectPerLevel
            }
        }
        mult *= machineRewardMultiplier(state, MachineRewardKind.COOLDOWN_SPEED)
        return mult
    }

    fun floorSpeedMultiplier(state: GameState, floorId: Int): Double {
        val def = GameConfig.floorDef(floorId)
        var mult = 1.0
        for (upg in GameConfig.runUpgrades) {
            if (upg.kind == RunUpgradeKind.CYCLE_SPEED) {
                val lvl = state.runUpgrades[upg.id] ?: 0
                mult *= (1.0 + lvl * upg.effectPerLevel)
            }
        }
        for (perk in GameConfig.persistentUpgrades) {
            if (perk.kind == PersistentKind.CYCLE_SPEED) {
                val lvl = state.persistentUpgrades[perk.id] ?: 0
                mult *= (1.0 + lvl * perk.effectPerLevel)
            }
        }
        for (supp in GameConfig.supplements) {
            if (supp.kind == SupplementKind.SPEED_BOOST && (state.activeSupplements[supp.id] ?: 0.0) > 0.0) {
                mult *= supp.multiplier
            }
        }
        val bro = GameConfig.gymBros.firstOrNull { it.zoneId == def.zoneId }
        if (bro != null && bro.id in state.recruitedBros) {
            val stars = state.broStars[bro.id] ?: 0
            mult *= bro.speedMultiplier * (1.0 + stars * 0.15)
        }
        mult *= machineRewardMultiplier(state, MachineRewardKind.CYCLE_SPEED)
        return mult
    }

    fun floorYieldMultiplier(state: GameState, floorId: Int): Double {
        val def = GameConfig.floorDef(floorId)
        var mult = 1.0
        val bro = GameConfig.gymBros.firstOrNull { it.zoneId == def.zoneId }
        if (bro != null && bro.id in state.recruitedBros) {
            val stars = state.broStars[bro.id] ?: 0
            mult *= bro.yieldMultiplier * (1.0 + stars * 0.25)
        }
        return mult
    }

    fun floorCashPerCycle(state: GameState, floorId: Int): BigNum {
        val def = GameConfig.floorDef(floorId)
        val floorState = state.floors[floorId] ?: return BigNum.ZERO
        if (!floorState.unlocked) return BigNum.ZERO
        return def.baseCashPerCycle * floorState.level.toDouble() * floorYieldMultiplier(state, floorId) * clubMultiplier(state)
    }

    fun floorCycleSeconds(state: GameState, floorId: Int): Double {
        val def = GameConfig.floorDef(floorId)
        return (def.baseCycleSeconds / floorSpeedMultiplier(state, floorId)).coerceAtLeast(0.20)
    }

    fun floorRatePerSec(state: GameState, floorId: Int): BigNum {
        val floorState = state.floors[floorId] ?: return BigNum.ZERO
        if (!floorState.unlocked) return BigNum.ZERO
        return floorCashPerCycle(state, floorId) / floorCycleSeconds(state, floorId)
    }

    fun totalRatePerSec(state: GameState): BigNum {
        var total = BigNum.ZERO
        for (def in GameConfig.floors) {
            total += floorRatePerSec(state, def.id)
        }
        return total
    }

    private fun addWeightedCurrencies(
        currencies: MutableMap<ZoneId, Double>,
        def: FloorDef,
        cycles: Int,
        yieldMult: Double
    ) {
        val amount = cycles.toDouble() * yieldMult
        currencies[def.primaryZone] = (currencies[def.primaryZone] ?: 0.0) + amount * def.primaryWeight
        if (def.secondaryZone != null && def.secondaryWeight > 0.0) {
            currencies[def.secondaryZone] = (currencies[def.secondaryZone] ?: 0.0) + amount * def.secondaryWeight
        }
    }

    fun tick(state: GameState, dtSeconds: Double, nowMs: Long = state.lastTickMs): TickResult {
        if (dtSeconds <= 0.0) {
            return TickResult(state.copy(lastTickMs = nowMs))
        }

        val updatedFloors = state.floors.toMutableMap()
        val updatedCurrencies = state.zoneCurrencies.toMutableMap()
        val updatedSupps = state.supplements.toMutableMap()
        val events = mutableListOf<GameEvent>()
        var earnedCash = BigNum.ZERO
        var earnedReps = 0L
        var runningTotalReps = state.totalReps
        val currYieldMult = currencyYieldMultiplier(state)

        for (def in GameConfig.floors) {
            val floorState = updatedFloors[def.id] ?: continue
            if (!floorState.unlocked) continue

            val cycleSec = floorCycleSeconds(state, def.id)
            val progressDelta = dtSeconds / cycleSec
            val totalProgress = floorState.cycleProgress + progressDelta
            val completedCycles = floor(totalProgress).toInt()
            val remainder = totalProgress - completedCycles

            if (completedCycles > 0) {
                val cash = floorCashPerCycle(state, def.id) * completedCycles.toDouble()
                earnedCash += cash
                earnedReps += completedCycles.toLong()
                events += GameEvent.FloorCompleted(def.id, cash, completedCycles)

                addWeightedCurrencies(updatedCurrencies, def, completedCycles, currYieldMult)

                val prevBucket = runningTotalReps / SUPPLEMENT_EVERY_N_REPS
                runningTotalReps += completedCycles.toLong()
                val newBucket = runningTotalReps / SUPPLEMENT_EVERY_N_REPS
                val suppDrops = (newBucket - prevBucket).toInt()
                if (suppDrops > 0) {
                    val suppDef = GameConfig.supplements[(newBucket % GameConfig.supplements.size).toInt()]
                    updatedSupps[suppDef.id] = (updatedSupps[suppDef.id] ?: 0) + suppDrops
                    events += GameEvent.SupplementDropped(suppDef.id, suppDef.name)
                }
            }

            updatedFloors[def.id] = floorState.copy(cycleProgress = remainder)
        }

        val cdMult = cooldownRecoveryMultiplier(state)
        val updatedSkills = state.skills.mapValues { (_, skillState) ->
            SkillState(
                activeRemainingSec = (skillState.activeRemainingSec - dtSeconds).coerceAtLeast(0.0),
                cooldownRemainingSec = (skillState.cooldownRemainingSec - dtSeconds * cdMult).coerceAtLeast(0.0)
            )
        }

        val updatedActiveSupps = state.activeSupplements.mapValues { (_, rem) ->
            (rem - dtSeconds).coerceAtLeast(0.0)
        }.filterValues { it > 0.0 }

        var nextState = state.copy(
            cash = state.cash + earnedCash,
            runCashEarned = state.runCashEarned + earnedCash,
            worldCashEarned = state.worldCashEarned + earnedCash,
            totalCashEarned = state.totalCashEarned + earnedCash,
            totalReps = state.totalReps + earnedReps,
            floors = updatedFloors,
            zoneCurrencies = updatedCurrencies,
            supplements = updatedSupps,
            activeSupplements = updatedActiveSupps,
            skills = updatedSkills,
            lastTickMs = nowMs
        )
        val dps = machineDps(nextState)
        if (!dps.isZero) {
            val (afterDmg, cleared) = applyMachineDamage(nextState, dps * dtSeconds)
            nextState = afterDmg
            if (cleared != null) events += cleared
        }
        return TickResult(nextState, events)
    }

    fun tapPowerMultiplier(state: GameState): Double {
        var mult = 1.0
        for (upg in GameConfig.runUpgrades) {
            if (upg.kind == RunUpgradeKind.TAP_POWER) {
                val lvl = state.runUpgrades[upg.id] ?: 0
                mult *= (1.0 + lvl * upg.effectPerLevel)
            }
        }
        for (perk in GameConfig.persistentUpgrades) {
            if (perk.kind == PersistentKind.TAP_POWER) {
                val lvl = state.persistentUpgrades[perk.id] ?: 0
                mult *= (1.0 + lvl * perk.effectPerLevel)
            }
        }
        mult *= machineRewardMultiplier(state, MachineRewardKind.TAP_POWER)
        return mult
    }

    fun machineRawTapDamage(state: GameState): BigNum {
        val broMult = 1.0 + state.recruitedBros.size * 0.5
        return BigNum.of(18.0) * tapPowerMultiplier(state) * clubMultiplier(state) * broMult
    }

    fun machineDps(state: GameState): BigNum {
        if (state.recruitedBros.isEmpty()) return BigNum.ZERO
        val totalStars = state.broStars.values.sum()
        val base = state.recruitedBros.size * 12.0 + totalStars * 8.0
        return BigNum.of(base) * clubMultiplier(state)
    }

    private fun applyMachineDamage(
        state: GameState,
        rawDamage: BigNum
    ): Pair<GameState, GameEvent.MachineCleared?> {
        val def = GameConfig.machineDef(state.machineRank) ?: return state to null
        if (rawDamage.isZero) return state to null

        val effective = BigNum.max(rawDamage - def.armor, rawDamage * 0.10)
        val remaining = (state.machineLoadRemaining - effective).coerceAtLeastZero()
        if (!remaining.isZero) {
            return state.copy(machineLoadRemaining = remaining) to null
        }

        val nextRank = state.machineRank + 1
        val nextDef = GameConfig.machineDef(nextRank)
        val nextState = state.copy(
            machineRank = nextRank,
            machineLoadRemaining = nextDef?.maxLoad ?: BigNum.ZERO,
            trophyShards = state.trophyShards + def.shardReward
        )
        return nextState to GameEvent.MachineCleared(def.rank, def.name, def.shardReward)
    }

    fun attackMachine(state: GameState): TickResult {
        val def = GameConfig.machineDef(state.machineRank) ?: return TickResult(state)
        val raw = machineRawTapDamage(state)
        val (nextState, cleared) = applyMachineDamage(state, raw)
        val events = mutableListOf<GameEvent>(GameEvent.Tapped(state.activeFloorId, BigNum.ZERO))
        if (cleared != null) events += cleared
        return TickResult(nextState.copy(totalReps = nextState.totalReps + 1L), events)
    }

    fun tapActiveFloor(state: GameState): TickResult {
        val floorId = state.activeFloorId
        val floorState = state.floors[floorId] ?: return TickResult(state)
        if (!floorState.unlocked) return TickResult(state)

        val def = GameConfig.floorDef(floorId)
        val tapMult = floorState.level.toDouble() * clubMultiplier(state) * tapPowerMultiplier(state)
        val tapCash = def.baseTapCash * tapMult

        val boostedProgress = floorState.cycleProgress + 0.25
        val completed = floor(boostedProgress).toInt()
        val remainder = boostedProgress - completed

        val events = mutableListOf<GameEvent>(GameEvent.Tapped(floorId, tapCash))
        var cycleCash = BigNum.ZERO
        val updatedCurrencies = state.zoneCurrencies.toMutableMap()
        if (completed > 0) {
            cycleCash = floorCashPerCycle(state, floorId) * completed.toDouble()
            events += GameEvent.FloorCompleted(floorId, cycleCash, completed)
            addWeightedCurrencies(updatedCurrencies, def, completed, currencyYieldMultiplier(state))
        }

        val totalGain = tapCash + cycleCash
        val updatedFloors = state.floors.toMutableMap()
        updatedFloors[floorId] = floorState.copy(cycleProgress = remainder)

        return TickResult(
            state = state.copy(
                cash = state.cash + totalGain,
                runCashEarned = state.runCashEarned + totalGain,
                worldCashEarned = state.worldCashEarned + totalGain,
                totalCashEarned = state.totalCashEarned + totalGain,
                totalReps = state.totalReps + 1L + completed.toLong(),
                floors = updatedFloors,
                zoneCurrencies = updatedCurrencies
            ),
            events = events
        )
    }

    fun selectFloor(state: GameState, floorId: Int): GameState {
        val floor = state.floors[floorId] ?: return state
        if (!floor.unlocked) return state
        return state.copy(activeFloorId = floorId)
    }

    fun setBuyAmount(state: GameState, buyAmount: BuyAmount): GameState =
        state.copy(buyAmount = buyAmount)

    fun unlockFloor(state: GameState, floorId: Int): GameState {
        val floor = state.floors[floorId] ?: return state
        if (floor.unlocked) return state
        val def = GameConfig.floorDef(floorId)
        if (state.cash < def.unlockCost) return state

        val updated = state.floors.toMutableMap()
        updated[floorId] = floor.copy(unlocked = true, level = 1, cycleProgress = 0.0)
        return state.copy(
            cash = (state.cash - def.unlockCost).coerceAtLeastZero(),
            activeFloorId = floorId,
            floors = updated
        )
    }

    fun previewFloorUpgrade(state: GameState, floorId: Int, buyAmount: BuyAmount = state.buyAmount): BulkPurchase {
        val floor = state.floors[floorId] ?: return BulkPurchase(0, BigNum.ZERO)
        if (!floor.unlocked) return BulkPurchase(0, BigNum.ZERO)
        val def = GameConfig.floorDef(floorId)

        var level = floor.level
        var remainingCash = state.cash
        var totalCost = BigNum.ZERO
        var bought = 0
        val cap = buyAmount.count

        while (bought < cap) {
            val nextCost = GameConfig.floorLevelCost(def, level)
            if (remainingCash < nextCost) break
            remainingCash = (remainingCash - nextCost).coerceAtLeastZero()
            totalCost += nextCost
            level += 1
            bought += 1
        }
        return if (bought == 0) {
            BulkPurchase(0, GameConfig.floorLevelCost(def, floor.level))
        } else {
            BulkPurchase(bought, totalCost)
        }
    }

    fun upgradeFloor(state: GameState, floorId: Int, buyAmount: BuyAmount = state.buyAmount): GameState {
        val floor = state.floors[floorId] ?: return state
        if (!floor.unlocked) return state
        val preview = previewFloorUpgrade(state, floorId, buyAmount)
        if (preview.levelsBought <= 0 || state.cash < preview.totalCost) return state

        val updated = state.floors.toMutableMap()
        updated[floorId] = floor.copy(level = floor.level + preview.levelsBought)
        return state.copy(
            cash = (state.cash - preview.totalCost).coerceAtLeastZero(),
            floors = updated
        )
    }

    fun buyRunUpgrade(state: GameState, upgradeId: String): GameState {
        val def = GameConfig.runUpgradeDef(upgradeId) ?: return state
        val currentLevel = state.runUpgrades[upgradeId] ?: 0
        if (currentLevel >= def.maxLevel) return state

        val cost = ceil(GameConfig.runUpgradeCost(def, currentLevel))
        val available = state.zoneCurrencies[def.costZone] ?: 0.0
        if (available < cost) return state

        val updatedCurrencies = state.zoneCurrencies.toMutableMap()
        updatedCurrencies[def.costZone] = available - cost
        val updatedUpgrades = state.runUpgrades.toMutableMap()
        updatedUpgrades[upgradeId] = currentLevel + 1

        return state.copy(
            zoneCurrencies = updatedCurrencies,
            runUpgrades = updatedUpgrades
        )
    }

    fun buyPersistentUpgrade(state: GameState, perkId: String): GameState {
        val def = GameConfig.persistentDef(perkId) ?: return state
        val currentLevel = state.persistentUpgrades[perkId] ?: 0
        if (currentLevel >= def.maxLevel) return state
        val cost = GameConfig.persistentCost(def, currentLevel)
        if (state.strength < cost) return state

        val updated = state.persistentUpgrades.toMutableMap()
        updated[perkId] = currentLevel + 1
        return state.copy(
            strength = state.strength - cost,
            persistentUpgrades = updated
        )
    }

    fun recruitGymBro(state: GameState, broId: String): GameState {
        val def = GameConfig.broDef(broId) ?: return state
        if (broId in state.recruitedBros) return state
        val zoneUnlocked = GameConfig.floors.any { it.zoneId == def.zoneId && state.floors[it.id]?.unlocked == true }
        if (!zoneUnlocked || state.cash < def.recruitCost) return state

        return state.copy(
            cash = (state.cash - def.recruitCost).coerceAtLeastZero(),
            recruitedBros = state.recruitedBros + broId
        )
    }

    fun starUpGymBro(state: GameState, broId: String): GameState {
        if (broId !in state.recruitedBros) return state
        val currentStars = state.broStars[broId] ?: 0
        val cost = GameConfig.broStarCost(currentStars)
        if (state.strength < cost) return state

        val updatedStars = state.broStars.toMutableMap()
        updatedStars[broId] = currentStars + 1
        return state.copy(
            strength = state.strength - cost,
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
            val updatedCurrencies = nextState.zoneCurrencies.toMutableMap()
            val currYieldMult = currencyYieldMultiplier(nextState)
            for (floorDef in GameConfig.floors) {
                val floor = nextState.floors[floorDef.id] ?: continue
                if (floor.unlocked) {
                    burstCash += floorCashPerCycle(nextState, floorDef.id) * def.instantBurstCycles.toDouble()
                    burstReps += def.instantBurstCycles.toLong()
                    addWeightedCurrencies(updatedCurrencies, floorDef, def.instantBurstCycles, currYieldMult)
                }
            }
            nextState = nextState.copy(
                cash = nextState.cash + burstCash,
                runCashEarned = nextState.runCashEarned + burstCash,
                worldCashEarned = nextState.worldCashEarned + burstCash,
                totalCashEarned = nextState.totalCashEarned + burstCash,
                totalReps = nextState.totalReps + burstReps,
                zoneCurrencies = updatedCurrencies
            )
            nextState = applyMachineDamage(nextState, machineRawTapDamage(nextState) * 10.0).first
        }

        val updatedSkills = nextState.skills.toMutableMap()
        updatedSkills[skillId] = SkillState(
            activeRemainingSec = def.durationSeconds,
            cooldownRemainingSec = def.cooldownSeconds
        )
        return nextState.copy(skills = updatedSkills)
    }

    fun useSupplement(state: GameState, supplementId: String): GameState {
        val def = GameConfig.supplementDef(supplementId) ?: return state
        val count = state.supplements[supplementId] ?: 0
        if (count <= 0) return state

        val updatedCounts = state.supplements.toMutableMap()
        updatedCounts[supplementId] = count - 1

        return when (def.kind) {
            SupplementKind.SPEED_BOOST, SupplementKind.CASH_BOOST -> {
                val updatedActive = state.activeSupplements.toMutableMap()
                updatedActive[supplementId] = (updatedActive[supplementId] ?: 0.0) + def.durationSeconds
                state.copy(supplements = updatedCounts, activeSupplements = updatedActive)
            }
            SupplementKind.COOLDOWN_RESET -> {
                val updatedSkills = state.skills.mapValues { (_, s) ->
                    s.copy(cooldownRemainingSec = s.cooldownRemainingSec * (1.0 - def.multiplier))
                }
                state.copy(supplements = updatedCounts, skills = updatedSkills)
            }
        }
    }

    fun highestFloorUnlocked(state: GameState): Int =
        state.floors.entries.filter { it.value.unlocked }.maxOfOrNull { it.key } ?: 0

    fun prestigePreviewStrength(state: GameState): Int {
        val ratio = (state.runCashEarned / PRESTIGE_BASE_CASH).toDouble()
        if (ratio < 1.0) return 0
        var gainMult = 1.0
        for (perk in GameConfig.persistentUpgrades) {
            if (perk.kind == PersistentKind.STRENGTH_GAIN) {
                val lvl = state.persistentUpgrades[perk.id] ?: 0
                gainMult += lvl * perk.effectPerLevel
            }
        }
        val depthMult = 1.12.pow(highestFloorUnlocked(state))
        return floor(ratio.pow(0.4) * depthMult * gainMult).toInt().coerceAtLeast(1)
    }

    fun prestige(state: GameState): GameState {
        val earnedStrength = prestigePreviewStrength(state)
        if (earnedStrength <= 0) return state

        val seedLevel = state.persistentUpgrades["str_seed_cash"] ?: 0
        val startingCash = BigNum.of(seedLevel * 200.0)

        return state.copy(
            cash = startingCash,
            runCashEarned = BigNum.ZERO,
            activeFloorId = 0,
            floors = GameState.defaultFloors(),
            zoneCurrencies = emptyMap(),
            runUpgrades = emptyMap(),
            skills = emptyMap(),
            prestigeCount = state.prestigeCount + 1,
            strength = state.strength + earnedStrength
        )
    }

    fun canPromoteWorld(state: GameState): Boolean {
        state.clubTier.next() ?: return false
        val reachedTopFloor = highestFloorUnlocked(state) >= GameConfig.floors.lastIndex
        return reachedTopFloor && state.worldCashEarned >= state.clubTier.promotionGateCash
    }

    fun promoteWorld(state: GameState): GameState {
        val nextTier = state.clubTier.next() ?: return state
        if (!canPromoteWorld(state)) return state

        return state.copy(
            cash = BigNum.ZERO,
            runCashEarned = BigNum.ZERO,
            worldCashEarned = BigNum.ZERO,
            activeFloorId = 0,
            floors = GameState.defaultFloors(),
            zoneCurrencies = emptyMap(),
            runUpgrades = emptyMap(),
            persistentUpgrades = emptyMap(),
            skills = emptyMap(),
            strength = 0,
            prestigeCount = 0,
            trophyShards = state.trophyShards + state.clubTier.trophyShardReward,
            clubTier = nextTier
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
        val before = state.cash
        val result = tick(state, elapsed, nowMs)
        val gained = (result.state.cash - before).coerceAtLeastZero()
        return OfflineSummary(result.state, elapsed, gained)
    }
}
