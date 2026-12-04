package com.careycarroll.gymclubidle.domain

import kotlinx.serialization.Serializable
import kotlin.math.pow

@Serializable
enum class RoomId {
    LOCKER,
    CARDIO,
    CYCLE,
    DUMBBELL,
    HEAVY_LIFT,
    YOGA,
    POOL,
    SAUNA,
    POSING
}

data class RoomDef(
    val id: RoomId,
    val name: String,
    val subtitle: String,
    val unlockCost: BigNum,
    val baseLevelCost: BigNum,
    val levelCostGrowth: Double,
    val baseCashPerCycle: BigNum,
    val baseCycleSeconds: Double,
    val baseTapCash: BigNum
)

enum class UpgradeKind {
    SPEED,
    YIELD,
    TAP_POWER,
    CLUB_MULTIPLIER
}

data class UpgradeDef(
    val id: String,
    val roomId: RoomId,
    val name: String,
    val description: String,
    val kind: UpgradeKind,
    val baseCost: BigNum,
    val costGrowth: Double,
    val multiplierPerLevel: Double,
    val maxLevel: Int = 100
)

data class GymBroDef(
    val id: String,
    val roomId: RoomId,
    val name: String,
    val role: String,
    val hypeLine: String,
    val recruitCost: BigNum,
    val speedMultiplier: Double,
    val yieldMultiplier: Double
)

data class SkillDef(
    val id: String,
    val name: String,
    val description: String,
    val durationSeconds: Double,
    val cooldownSeconds: Double,
    val rateMultiplier: Double
)

object GameConfig {
    val rooms: List<RoomDef> = listOf(
        RoomDef(
            id = RoomId.LOCKER,
            name = "Locker Room",
            subtitle = "Hygiene & Check-In",
            unlockCost = BigNum.ZERO,
            baseLevelCost = BigNum.of(10.0),
            levelCostGrowth = 1.15,
            baseCashPerCycle = BigNum.of(4.0),
            baseCycleSeconds = 2.0,
            baseTapCash = BigNum.of(1.0)
        ),
        RoomDef(
            id = RoomId.CARDIO,
            name = "Cardio Room",
            subtitle = "Treadmills & Rowers",
            unlockCost = BigNum.of(60.0),
            baseLevelCost = BigNum.of(45.0),
            levelCostGrowth = 1.16,
            baseCashPerCycle = BigNum.of(18.0),
            baseCycleSeconds = 2.4,
            baseTapCash = BigNum.of(4.0)
        ),
        RoomDef(
            id = RoomId.CYCLE,
            name = "Cycle Studio",
            subtitle = "Spin Bikes & Sprints",
            unlockCost = BigNum.of(350.0),
            baseLevelCost = BigNum.of(220.0),
            levelCostGrowth = 1.16,
            baseCashPerCycle = BigNum.of(75.0),
            baseCycleSeconds = 2.2,
            baseTapCash = BigNum.of(15.0)
        ),
        RoomDef(
            id = RoomId.DUMBBELL,
            name = "Dumbbell Room",
            subtitle = "Racks & Benches",
            unlockCost = BigNum.of(1_800.0),
            baseLevelCost = BigNum.of(950.0),
            levelCostGrowth = 1.17,
            baseCashPerCycle = BigNum.of(320.0),
            baseCycleSeconds = 2.8,
            baseTapCash = BigNum.of(55.0)
        ),
        RoomDef(
            id = RoomId.HEAVY_LIFT,
            name = "Heavy Lift",
            subtitle = "Power Racks & PRs",
            unlockCost = BigNum.of(9_500.0),
            baseLevelCost = BigNum.of(4_800.0),
            levelCostGrowth = 1.17,
            baseCashPerCycle = BigNum.of(1_450.0),
            baseCycleSeconds = 3.2,
            baseTapCash = BigNum.of(220.0)
        ),
        RoomDef(
            id = RoomId.YOGA,
            name = "Yoga Studio",
            subtitle = "Mobility & Recovery",
            unlockCost = BigNum.of(55_000.0),
            baseLevelCost = BigNum.of(24_000.0),
            levelCostGrowth = 1.18,
            baseCashPerCycle = BigNum.of(6_800.0),
            baseCycleSeconds = 3.0,
            baseTapCash = BigNum.of(900.0)
        ),
        RoomDef(
            id = RoomId.POOL,
            name = "Lap Pool",
            subtitle = "Endurance Lanes",
            unlockCost = BigNum.of(320_000.0),
            baseLevelCost = BigNum.of(130_000.0),
            levelCostGrowth = 1.18,
            baseCashPerCycle = BigNum.of(34_000.0),
            baseCycleSeconds = 3.5,
            baseTapCash = BigNum.of(4_000.0)
        ),
        RoomDef(
            id = RoomId.SAUNA,
            name = "Sauna",
            subtitle = "Steam & Recovery",
            unlockCost = BigNum.of(1_800_000.0),
            baseLevelCost = BigNum.of(750_000.0),
            levelCostGrowth = 1.19,
            baseCashPerCycle = BigNum.of(175_000.0),
            baseCycleSeconds = 4.0,
            baseTapCash = BigNum.of(18_000.0)
        ),
        RoomDef(
            id = RoomId.POSING,
            name = "Posing Room",
            subtitle = "Mirrors & Stage",
            unlockCost = BigNum.of(12_000_000.0),
            baseLevelCost = BigNum.of(4_500_000.0),
            levelCostGrowth = 1.20,
            baseCashPerCycle = BigNum.of(950_000.0),
            baseCycleSeconds = 4.5,
            baseTapCash = BigNum.of(85_000.0)
        )
    )

    private val roomById = rooms.associateBy { it.id }

    fun roomDef(id: RoomId): RoomDef = roomById.getValue(id)

    val upgrades: List<UpgradeDef> = listOf(
        UpgradeDef(
            id = "locker_towels",
            roomId = RoomId.LOCKER,
            name = "Fresh Towel Service",
            description = "+25% Locker Room cash per level",
            kind = UpgradeKind.YIELD,
            baseCost = BigNum.of(25.0),
            costGrowth = 1.35,
            multiplierPerLevel = 0.25
        ),
        UpgradeDef(
            id = "locker_turnstile",
            roomId = RoomId.LOCKER,
            name = "Express Check-In",
            description = "+15% Locker Room speed per level",
            kind = UpgradeKind.SPEED,
            baseCost = BigNum.of(40.0),
            costGrowth = 1.40,
            multiplierPerLevel = 0.15
        ),
        UpgradeDef(
            id = "cardio_belts",
            roomId = RoomId.CARDIO,
            name = "Pro Treadmill Belts",
            description = "+15% Cardio speed per level",
            kind = UpgradeKind.SPEED,
            baseCost = BigNum.of(120.0),
            costGrowth = 1.38,
            multiplierPerLevel = 0.15
        ),
        UpgradeDef(
            id = "cycle_cadence",
            roomId = RoomId.CYCLE,
            name = "Cadence Sync",
            description = "+30% Cycle Studio cash per level",
            kind = UpgradeKind.YIELD,
            baseCost = BigNum.of(650.0),
            costGrowth = 1.38,
            multiplierPerLevel = 0.30
        ),
        UpgradeDef(
            id = "dumbbell_urethane",
            roomId = RoomId.DUMBBELL,
            name = "Urethane Dumbbells",
            description = "+30% Dumbbell cash per level",
            kind = UpgradeKind.YIELD,
            baseCost = BigNum.of(3_200.0),
            costGrowth = 1.40,
            multiplierPerLevel = 0.30
        ),
        UpgradeDef(
            id = "heavy_chalk",
            roomId = RoomId.HEAVY_LIFT,
            name = "Competition Chalk",
            description = "+40% Tap power & Heavy Lift yield",
            kind = UpgradeKind.TAP_POWER,
            baseCost = BigNum.of(15_000.0),
            costGrowth = 1.42,
            multiplierPerLevel = 0.40
        ),
        UpgradeDef(
            id = "club_branding",
            roomId = RoomId.LOCKER,
            name = "Club Branding",
            description = "+15% All-Room club revenue per level",
            kind = UpgradeKind.CLUB_MULTIPLIER,
            baseCost = BigNum.of(250.0),
            costGrowth = 1.65,
            multiplierPerLevel = 0.15,
            maxLevel = 50
        )
    )

    private val upgradeById = upgrades.associateBy { it.id }

    fun upgradeDef(id: String): UpgradeDef? = upgradeById[id]

    val gymBros: List<GymBroDef> = listOf(
        GymBroDef(
            id = "bro_joe",
            roomId = RoomId.LOCKER,
            name = "Janitor Joe",
            role = "Locker Captain",
            hypeLine = "FLOOR IS SPOTLESS!",
            recruitCost = BigNum.of(150.0),
            speedMultiplier = 1.25,
            yieldMultiplier = 1.50
        ),
        GymBroDef(
            id = "bro_cardio",
            roomId = RoomId.CARDIO,
            name = "Pace Setter Sam",
            role = "Cardio Pacer",
            hypeLine = "NO DAYS OFF!",
            recruitCost = BigNum.of(900.0),
            speedMultiplier = 1.30,
            yieldMultiplier = 1.50
        ),
        GymBroDef(
            id = "bro_chad",
            roomId = RoomId.HEAVY_LIFT,
            name = "Spotter Chad",
            role = "PR Spotter",
            hypeLine = "LIGHTWEIGHT BABY!",
            recruitCost = BigNum.of(28_000.0),
            speedMultiplier = 1.35,
            yieldMultiplier = 1.75
        )
    )

    private val broById = gymBros.associateBy { it.id }

    fun broDef(id: String): GymBroDef? = broById[id]

    val skills: List<SkillDef> = listOf(
        SkillDef(
            id = "pre_workout",
            name = "Pre-Workout Surge",
            description = "2x club revenue for 15s",
            durationSeconds = 15.0,
            cooldownSeconds = 45.0,
            rateMultiplier = 2.0
        ),
        SkillDef(
            id = "pr_hype",
            name = "PR Hype",
            description = "3x club revenue for 10s",
            durationSeconds = 10.0,
            cooldownSeconds = 75.0,
            rateMultiplier = 3.0
        )
    )

    private val skillById = skills.associateBy { it.id }

    fun skillDef(id: String): SkillDef? = skillById[id]

    fun roomLevelCost(def: RoomDef, currentLevel: Int): BigNum {
        return def.baseLevelCost * def.levelCostGrowth.pow((currentLevel - 1).coerceAtLeast(0))
    }

    fun upgradeCost(def: UpgradeDef, currentLevel: Int): BigNum {
        return def.baseCost * def.costGrowth.pow(currentLevel.coerceAtLeast(0))
    }
}
