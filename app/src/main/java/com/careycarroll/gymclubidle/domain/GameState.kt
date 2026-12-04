package com.careycarroll.gymclubidle.domain

import kotlinx.serialization.Serializable

@Serializable
data class RoomState(
    val unlocked: Boolean = false,
    val level: Int = 1,
    val cycleProgress: Double = 0.0,
    val broRecruited: Boolean = false
)

@Serializable
data class SkillState(
    val activeRemainingSec: Double = 0.0,
    val cooldownRemainingSec: Double = 0.0
)

@Serializable
data class GameState(
    val cash: BigNum = BigNum.ZERO,
    val runCashEarned: BigNum = BigNum.ZERO,
    val worldCashEarned: BigNum = BigNum.ZERO,
    val totalCashEarned: BigNum = BigNum.ZERO,
    val totalReps: Long = 0L,
    val activeRoom: RoomId = RoomId.LOCKER,
    val rooms: Map<RoomId, RoomState> = defaultRooms(),
    val upgrades: Map<String, Int> = emptyMap(),
    val skills: Map<String, SkillState> = emptyMap(),
    val resources: Map<ResourceType, Int> = emptyMap(),
    val broStars: Map<String, Int> = emptyMap(),
    val franchisePerks: Map<String, Int> = emptyMap(),
    val prestigeCount: Int = 0,
    val prCards: Int = 0,
    val clubTier: ClubTier = ClubTier.COLLEGE_REC,
    val buyAmount: BuyAmount = BuyAmount.X1,
    val lastTickMs: Long = 0L
) {
    companion object {
        fun defaultRooms(): Map<RoomId, RoomState> =
            RoomId.entries.associateWith { id ->
                RoomState(unlocked = (id == RoomId.LOCKER))
            }

        fun initial(nowMs: Long = 0L): GameState = GameState(lastTickMs = nowMs)
    }
}
