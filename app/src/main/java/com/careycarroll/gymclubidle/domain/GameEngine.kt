package com.careycarroll.gymclubidle.domain

import kotlin.math.floor

sealed interface GameEvent {
    data class RoomCompleted(val roomId: RoomId, val cashEarned: BigNum, val reps: Int) : GameEvent
    data class Tapped(val roomId: RoomId, val cashEarned: BigNum) : GameEvent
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

object GameEngine {

    fun clubMultiplier(state: GameState): Double {
        var mult = 1.0 + (state.prCards * 0.25)
        for (upg in GameConfig.upgrades) {
            if (upg.kind == UpgradeKind.CLUB_MULTIPLIER) {
                val lvl = state.upgrades[upg.id] ?: 0
                mult *= (1.0 + lvl * upg.multiplierPerLevel)
            }
        }
        for (skill in GameConfig.skills) {
            val s = state.skills[skill.id]
            if (s != null && s.activeRemainingSec > 0.0) {
                mult *= skill.rateMultiplier
            }
        }
        return mult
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
            mult *= bro.speedMultiplier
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
            mult *= bro.yieldMultiplier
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
        val events = mutableListOf<GameEvent>()
        var earnedCash = BigNum.ZERO
        var earnedReps = 0L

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
            }

            updatedRooms[def.id] = roomState.copy(cycleProgress = remainder)
        }

        val updatedSkills = state.skills.mapValues { (_, skillState) ->
            SkillState(
                activeRemainingSec = (skillState.activeRemainingSec - dtSeconds).coerceAtLeast(0.0),
                cooldownRemainingSec = (skillState.cooldownRemainingSec - dtSeconds).coerceAtLeast(0.0)
            )
        }

        val nextState = state.copy(
            cash = state.cash + earnedCash,
            totalCashEarned = state.totalCashEarned + earnedCash,
            totalReps = state.totalReps + earnedReps,
            rooms = updatedRooms,
            skills = updatedSkills,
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

    fun upgradeRoom(state: GameState, roomId: RoomId): GameState {
        val room = state.rooms[roomId] ?: return state
        if (!room.unlocked) return state
        val def = GameConfig.roomDef(roomId)
        val cost = GameConfig.roomLevelCost(def, room.level)
        if (state.cash < cost) return state

        val updated = state.rooms.toMutableMap()
        updated[roomId] = room.copy(level = room.level + 1)
        return state.copy(
            cash = (state.cash - cost).coerceAtLeastZero(),
            rooms = updated
        )
    }

    fun buyUpgrade(state: GameState, upgradeId: String): GameState {
        val def = GameConfig.upgradeDef(upgradeId) ?: return state
        val room = state.rooms[def.roomId] ?: return state
        if (!room.unlocked) return state
        val currentLevel = state.upgrades[upgradeId] ?: 0
        if (currentLevel >= def.maxLevel) return state

        val cost = GameConfig.upgradeCost(def, currentLevel)
        if (state.cash < cost) return state

        val updatedUpgrades = state.upgrades.toMutableMap()
        updatedUpgrades[upgradeId] = currentLevel + 1
        return state.copy(
            cash = (state.cash - cost).coerceAtLeastZero(),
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

    fun triggerSkill(state: GameState, skillId: String): GameState {
        val def = GameConfig.skillDef(skillId) ?: return state
        val current = state.skills[skillId] ?: SkillState()
        if (current.cooldownRemainingSec > 0.0 || current.activeRemainingSec > 0.0) return state

        val updated = state.skills.toMutableMap()
        updated[skillId] = SkillState(
            activeRemainingSec = def.durationSeconds,
            cooldownRemainingSec = def.cooldownSeconds
        )
        return state.copy(skills = updated)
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
