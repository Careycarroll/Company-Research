package com.careycarroll.gymclubidle.domain

import kotlinx.serialization.Serializable

@Serializable
data class FloorState(
    val unlocked: Boolean = false,
    val level: Int = 1,
    val cycleProgress: Double = 0.0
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
    val activeFloorId: Int = 0,
    val floors: Map<Int, FloorState> = defaultFloors(),
    val zoneCurrencies: Map<ZoneId, Double> = emptyMap(),
    val runUpgrades: Map<String, Int> = emptyMap(),
    val persistentUpgrades: Map<String, Int> = emptyMap(),
    val recruitedBros: Set<String> = emptySet(),
    val broStars: Map<String, Int> = emptyMap(),
    val skills: Map<String, SkillState> = emptyMap(),
    val supplements: Map<String, Int> = mapOf("supp_preworkout" to 1, "supp_creatine" to 1),
    val activeSupplements: Map<String, Double> = emptyMap(),
    val prestigeCount: Int = 0,
    val strength: Int = 0,
    val trophyShards: Int = 0,
    val machineRank: Int = 0,
    val machineLoadRemaining: BigNum = GameConfig.machines.first().maxLoad,
    val clubTier: ClubTier = ClubTier.COLLEGE_REC,
    val buyAmount: BuyAmount = BuyAmount.X1,
    val lastTickMs: Long = 0L
) {
    companion object {
        fun defaultFloors(): Map<Int, FloorState> =
            GameConfig.floors.associate { def ->
                def.id to FloorState(unlocked = (def.id == 0))
            }

        fun initial(nowMs: Long = 0L): GameState = GameState(lastTickMs = nowMs)
    }
}
