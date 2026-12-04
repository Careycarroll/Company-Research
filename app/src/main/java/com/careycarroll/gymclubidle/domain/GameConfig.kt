package com.careycarroll.gymclubidle.domain

import kotlinx.serialization.Serializable
import kotlin.math.pow

@Serializable
enum class ZoneId(
    val displayName: String,
    val subtitle: String,
    val currencyName: String
) {
    LOCKER("Locker Room", "Hygiene & Check-In", "Towels"),
    BODYWEIGHT("Bodyweight", "Calisthenics Basics", "Reps"),
    CARDIO("Cardio Room", "Endurance & Conditioning", "Sweat"),
    CYCLE("Cycle Studio", "Spin Bikes & Sprints", "Watts"),
    DUMBBELL("Dumbbell Room", "Free Weights & Hypertrophy", "Grips"),
    BENCH("Bench Zone", "Flat, Incline & Decline", "Plates"),
    POWER_RACK("Power Rack", "Squats, Bench & Deadlifts", "Chalk"),
    CROSSFIT("CrossFit", "WODs, Ropes & Sleds", "Grit"),
    YOGA("Yoga Studio", "Mobility & Recovery", "Focus"),
    POOL("Lap Pool", "Endurance Lanes", "Laps"),
    SAUNA("Sauna", "Heat & Recovery", "Steam"),
    TANNING("Tanning Room", "Booths & Spray Tans", "Glow"),
    POSING("Posing Room", "Mirrors & Stage", "Gold")
}

@Serializable
enum class BuyAmount(val label: String, val count: Int) {
    X1("1x", 1),
    X10("10x", 10),
    MAX("Max", Int.MAX_VALUE)
}

@Serializable
enum class ClubTier(
    val displayName: String,
    val baseMultiplier: Double,
    val promotionGateCash: BigNum,
    val trophyShardReward: Int
) {
    COLLEGE_REC(
        displayName = "College Rec Center",
        baseMultiplier = 1.0,
        promotionGateCash = BigNum.of(250_000.0),
        trophyShardReward = 5
    ),
    PRO_FACILITY(
        displayName = "Pro Training Facility",
        baseMultiplier = 5.0,
        promotionGateCash = BigNum.of(25_000_000.0),
        trophyShardReward = 15
    ),
    METRO_CLUB(
        displayName = "Metro Athletic Club",
        baseMultiplier = 25.0,
        promotionGateCash = BigNum.of(2_500_000_000.0),
        trophyShardReward = 40
    ),
    APEX_MEGA_CLUB(
        displayName = "Apex Mega-Club",
        baseMultiplier = 100.0,
        promotionGateCash = BigNum.ZERO,
        trophyShardReward = 0
    );

    fun next(): ClubTier? = entries.getOrNull(ordinal + 1)
}

data class FloorDef(
    val id: Int,
    val zoneId: ZoneId,
    val name: String,
    val unlockCost: BigNum,
    val baseLevelCost: BigNum,
    val levelCostGrowth: Double,
    val baseCashPerCycle: BigNum,
    val baseCycleSeconds: Double,
    val baseTapCash: BigNum,
    val primaryZone: ZoneId,
    val primaryWeight: Double,
    val secondaryZone: ZoneId?,
    val secondaryWeight: Double
)

enum class RunUpgradeKind {
    CLUB_CASH,
    CYCLE_SPEED,
    TAP_POWER,
    CURRENCY_YIELD,
    COOLDOWN_SPEED
}

data class RunUpgradeDef(
    val id: String,
    val name: String,
    val description: String,
    val kind: RunUpgradeKind,
    val costZone: ZoneId,
    val baseCost: Double,
    val costGrowth: Double,
    val effectPerLevel: Double,
    val maxLevel: Int = 50
)

enum class PersistentKind {
    STARTING_CASH,
    CLUB_YIELD,
    TAP_POWER,
    CYCLE_SPEED,
    CURRENCY_YIELD,
    COOLDOWN_RECOVERY,
    STRENGTH_GAIN
}

data class PersistentUpgradeDef(
    val id: String,
    val name: String,
    val description: String,
    val kind: PersistentKind,
    val baseStrengthCost: Int,
    val costStep: Int,
    val effectPerLevel: Double,
    val maxLevel: Int = 25
)

data class GymBroDef(
    val id: String,
    val zoneId: ZoneId,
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
    val rateMultiplier: Double,
    val instantBurstCycles: Int = 0
)

enum class SupplementKind {
    SPEED_BOOST,
    CASH_BOOST,
    COOLDOWN_RESET
}

data class SupplementDef(
    val id: String,
    val name: String,
    val description: String,
    val kind: SupplementKind,
    val durationSeconds: Double,
    val multiplier: Double
)

enum class MachineRewardKind {
    CLUB_CASH,
    TAP_POWER,
    CYCLE_SPEED,
    CURRENCY_YIELD,
    COOLDOWN_SPEED
}

data class MachineDef(
    val rank: Int,
    val name: String,
    val subtitle: String,
    val maxLoad: BigNum,
    val armor: BigNum,
    val rewardKind: MachineRewardKind,
    val rewardBonus: Double,
    val rewardLabel: String,
    val shardReward: Int
)

object GameConfig {

    private val floorNamesByZone: Map<ZoneId, List<String>> = mapOf(
        ZoneId.LOCKER to listOf("Check-In Desk", "Main Lockers", "Recovery Showers"),
        ZoneId.BODYWEIGHT to listOf("Push-Ups Mat", "Sit-Ups Corner", "Pull-Up Rig"),
        ZoneId.CARDIO to listOf("Treadmills", "Rowing Ergometers", "Stair Climbers"),
        ZoneId.CYCLE to listOf("Warm-Up Spin", "Hill Climb", "Sprint Intervals"),
        ZoneId.DUMBBELL to listOf("Curl Racks", "Shoulder Press", "Farmers Walk"),
        ZoneId.BENCH to listOf("Flat Bench", "Incline Bench", "Decline Bench"),
        ZoneId.POWER_RACK to listOf("Back Squat Rack", "Deadlift Platform", "Overhead Press", "Barbell Rows"),
        ZoneId.CROSSFIT to listOf("Box Jumps", "Rope Climbs", "Turf Sleds"),
        ZoneId.YOGA to listOf("Mobility Flow", "Breathwork", "Core Balance"),
        ZoneId.POOL to listOf("Freestyle Lane", "Kickboard Drills", "Endurance Sets"),
        ZoneId.SAUNA to listOf("Cedar Benches", "Hot Stones", "Cold Plunge"),
        ZoneId.TANNING to listOf("Stand-Up Booth", "UV Lay-Down Bed", "Spray Tan Suite"),
        ZoneId.POSING to listOf("Mirror Wall", "Stage Spotlights", "Championship Stage")
    )

    val floors: List<FloorDef> = buildFloors()

    private fun buildFloors(): List<FloorDef> {
        val result = mutableListOf<FloorDef>()
        val zones = ZoneId.entries
        var idx = 0
        for (zIdx in zones.indices) {
            val zone = zones[zIdx]
            val nextZone = zones.getOrNull(zIdx + 1)
            val names = floorNamesByZone.getValue(zone)
            for (fIdx in names.indices) {
                val unlockCost = if (idx == 0) {
                    BigNum.ZERO
                } else {
                    BigNum.of(45.0 * 2.15.pow(idx - 1))
                }
                val baseLevelCost = BigNum.of(10.0 * 2.05.pow(idx))
                val baseCash = BigNum.of(4.0 * 1.92.pow(idx))
                val baseTap = BigNum.of(1.0 * 1.85.pow(idx))
                val cycleSec = 2.0 + (zIdx * 0.18) + (fIdx * 0.1)

                val (pZone, pWeight, sZone, sWeight) = when {
                    idx == 0 -> Quad(zone, 1.0, null, 0.0)
                    nextZone != null && names.size == 4 -> when (fIdx) {
                        0 -> Quad(zone, 0.80, nextZone, 0.20)
                        1 -> Quad(zone, 0.60, nextZone, 0.40)
                        2 -> Quad(zone, 0.40, nextZone, 0.60)
                        else -> Quad(zone, 0.20, nextZone, 0.80)
                    }
                    nextZone != null && fIdx == 0 -> Quad(zone, 0.80, nextZone, 0.20)
                    nextZone != null && fIdx == 1 -> Quad(zone, 0.50, nextZone, 0.50)
                    nextZone != null && fIdx == 2 -> Quad(zone, 0.20, nextZone, 0.80)
                    fIdx == 0 -> Quad(zone, 0.80, ZoneId.POWER_RACK, 0.20)
                    fIdx == 1 -> Quad(zone, 0.50, ZoneId.BENCH, 0.50)
                    else -> Quad(zone, 1.0, null, 0.0)
                }

                result += FloorDef(
                    id = idx,
                    zoneId = zone,
                    name = names[fIdx],
                    unlockCost = unlockCost,
                    baseLevelCost = baseLevelCost,
                    levelCostGrowth = 1.15,
                    baseCashPerCycle = baseCash,
                    baseCycleSeconds = cycleSec,
                    baseTapCash = baseTap,
                    primaryZone = pZone,
                    primaryWeight = pWeight,
                    secondaryZone = sZone,
                    secondaryWeight = sWeight
                )
                idx++
            }
        }
        return result
    }

    private data class Quad(
        val pZone: ZoneId,
        val pWeight: Double,
        val sZone: ZoneId?,
        val sWeight: Double
    )

    fun floorDef(id: Int): FloorDef = floors[id.coerceIn(0, floors.lastIndex)]

    val runUpgrades: List<RunUpgradeDef> = listOf(
        RunUpgradeDef(
            id = "run_cash_tow",
            name = "Fresh Towel Service",
            description = "+25% All-Club Cash per level",
            kind = RunUpgradeKind.CLUB_CASH,
            costZone = ZoneId.LOCKER,
            baseCost = 5.0,
            costGrowth = 1.45,
            effectPerLevel = 0.25
        ),
        RunUpgradeDef(
            id = "run_tap_rep",
            name = "Form & Tempo",
            description = "+40% Tap Power per level",
            kind = RunUpgradeKind.TAP_POWER,
            costZone = ZoneId.BODYWEIGHT,
            baseCost = 6.0,
            costGrowth = 1.45,
            effectPerLevel = 0.40
        ),
        RunUpgradeDef(
            id = "run_spd_sweat",
            name = "Cardio Conditioning",
            description = "+12% All-Floor Speed per level",
            kind = RunUpgradeKind.CYCLE_SPEED,
            costZone = ZoneId.CARDIO,
            baseCost = 6.0,
            costGrowth = 1.50,
            effectPerLevel = 0.12
        ),
        RunUpgradeDef(
            id = "run_yield_watts",
            name = "Dynamo Generators",
            description = "+25% Zone Currency Drops per level",
            kind = RunUpgradeKind.CURRENCY_YIELD,
            costZone = ZoneId.CYCLE,
            baseCost = 8.0,
            costGrowth = 1.50,
            effectPerLevel = 0.25
        ),
        RunUpgradeDef(
            id = "run_cash_grips",
            name = "Knurled Grips",
            description = "+35% All-Club Cash per level",
            kind = RunUpgradeKind.CLUB_CASH,
            costZone = ZoneId.DUMBBELL,
            baseCost = 10.0,
            costGrowth = 1.50,
            effectPerLevel = 0.35
        ),
        RunUpgradeDef(
            id = "run_tap_plates",
            name = "Calibrated Plates",
            description = "+50% Tap Power per level",
            kind = RunUpgradeKind.TAP_POWER,
            costZone = ZoneId.BENCH,
            baseCost = 10.0,
            costGrowth = 1.55,
            effectPerLevel = 0.50
        ),
        RunUpgradeDef(
            id = "run_spd_chalk",
            name = "Competition Chalk",
            description = "+15% All-Floor Speed per level",
            kind = RunUpgradeKind.CYCLE_SPEED,
            costZone = ZoneId.POWER_RACK,
            baseCost = 12.0,
            costGrowth = 1.55,
            effectPerLevel = 0.15
        ),
        RunUpgradeDef(
            id = "run_cd_focus",
            name = "Mind-Muscle Focus",
            description = "+15% Skill Cooldown Recovery per level",
            kind = RunUpgradeKind.COOLDOWN_SPEED,
            costZone = ZoneId.YOGA,
            baseCost = 12.0,
            costGrowth = 1.55,
            effectPerLevel = 0.15
        )
    )

    private val runUpgradeById = runUpgrades.associateBy { it.id }

    fun runUpgradeDef(id: String): RunUpgradeDef? = runUpgradeById[id]

    val persistentUpgrades: List<PersistentUpgradeDef> = listOf(
        PersistentUpgradeDef(
            id = "str_club_yield",
            name = "Iron Legacy",
            description = "+30% All-Club Cash per level (Permanent)",
            kind = PersistentKind.CLUB_YIELD,
            baseStrengthCost = 2,
            costStep = 2,
            effectPerLevel = 0.30
        ),
        PersistentUpgradeDef(
            id = "str_seed_cash",
            name = "Seed Capital",
            description = "Start every run with +$200 cash per level",
            kind = PersistentKind.STARTING_CASH,
            baseStrengthCost = 1,
            costStep = 1,
            effectPerLevel = 200.0
        ),
        PersistentUpgradeDef(
            id = "str_tap_power",
            name = "Explosive Reps",
            description = "+50% Tap Cash per level (Permanent)",
            kind = PersistentKind.TAP_POWER,
            baseStrengthCost = 2,
            costStep = 2,
            effectPerLevel = 0.50
        ),
        PersistentUpgradeDef(
            id = "str_cycle_speed",
            name = "Fast-Twitch Fiber",
            description = "+12% All-Floor Speed per level (Permanent)",
            kind = PersistentKind.CYCLE_SPEED,
            baseStrengthCost = 3,
            costStep = 3,
            effectPerLevel = 0.12,
            maxLevel = 20
        ),
        PersistentUpgradeDef(
            id = "str_currency_yield",
            name = "Zone Mastery",
            description = "+20% Zone Currency Drops per level (Permanent)",
            kind = PersistentKind.CURRENCY_YIELD,
            baseStrengthCost = 3,
            costStep = 3,
            effectPerLevel = 0.20,
            maxLevel = 20
        ),
        PersistentUpgradeDef(
            id = "str_cooldown",
            name = "Active Recovery",
            description = "+15% Skill Cooldown Speed per level",
            kind = PersistentKind.COOLDOWN_RECOVERY,
            baseStrengthCost = 3,
            costStep = 3,
            effectPerLevel = 0.15,
            maxLevel = 10
        ),
        PersistentUpgradeDef(
            id = "str_gain",
            name = "Hypertrophy Mastery",
            description = "+20% Strength earned on Prestige per level",
            kind = PersistentKind.STRENGTH_GAIN,
            baseStrengthCost = 4,
            costStep = 4,
            effectPerLevel = 0.20,
            maxLevel = 15
        )
    )

    private val persistentById = persistentUpgrades.associateBy { it.id }

    fun persistentDef(id: String): PersistentUpgradeDef? = persistentById[id]

    val gymBros: List<GymBroDef> = listOf(
        GymBroDef("bro_joe", ZoneId.LOCKER, "Janitor Joe", "Locker Captain", "FLOOR IS SPOTLESS!", BigNum.of(150.0), 1.25, 1.50),
        GymBroDef("bro_bw", ZoneId.BODYWEIGHT, "Average Joe", "Bodyweight Regular", "JUST SHOW UP!", BigNum.of(800.0), 1.25, 1.60),
        GymBroDef("bro_cardio", ZoneId.CARDIO, "Pace Setter Sam", "Cardio Pacer", "NO DAYS OFF!", BigNum.of(5_000.0), 1.30, 1.60),
        GymBroDef("bro_cycle", ZoneId.CYCLE, "Cadence Chloe", "Spin Lead", "CRANK THE DIAL!", BigNum.of(40_000.0), 1.30, 1.65),
        GymBroDef("bro_db", ZoneId.DUMBBELL, "Pump Pete", "Dumbbell Coach", "CHEST UP!", BigNum.of(350_000.0), 1.30, 1.70),
        GymBroDef("bro_bench", ZoneId.BENCH, "Spotter Sam", "Bench Specialist", "ALL YOU BRO!", BigNum.of(3_000_000.0), 1.35, 1.75),
        GymBroDef("bro_larry", ZoneId.POWER_RACK, "Big Lift Larry", "PR Spotter", "LIGHTWEIGHT BABY!", BigNum.of(25_000_000.0), 1.35, 1.85),
        GymBroDef("bro_cf", ZoneId.CROSSFIT, "WOD Maya", "CrossFit Coach", "ONE MORE REP!", BigNum.of(220_000_000.0), 1.40, 1.90),
        GymBroDef("bro_yoga", ZoneId.YOGA, "Zen Zara", "Mobility Coach", "BREATHE DEEP!", BigNum.of(1_800_000_000.0), 1.40, 2.00),
        GymBroDef("bro_pool", ZoneId.POOL, "Lifeguard Leo", "Swim Coach", "KEEP KICKING!", BigNum.of(15_000_000_000.0), 1.40, 2.10),
        GymBroDef("bro_sauna", ZoneId.SAUNA, "Steam Guru Gus", "Recovery Pro", "SWEAT IT OUT!", BigNum.of(120_000_000_000.0), 1.45, 2.20),
        GymBroDef("bro_tan", ZoneId.TANNING, "Bronzer Bella", "Prep Specialist", "STAGE READY!", BigNum.of(950_000_000_000.0), 1.45, 2.30),
        GymBroDef("bro_posing", ZoneId.POSING, "Posing Pro Victor", "Stage Legend", "HIT THE POSE!", BigNum.of(8_000_000_000_000.0), 1.50, 2.50)
    )

    private val broById = gymBros.associateBy { it.id }

    fun broDef(id: String): GymBroDef? = broById[id]

    val skills: List<SkillDef> = listOf(
        SkillDef(
            id = "pre_workout",
            name = "Pre-Workout Surge",
            description = "2x club cash for 15s",
            durationSeconds = 15.0,
            cooldownSeconds = 45.0,
            rateMultiplier = 2.0
        ),
        SkillDef(
            id = "pr_hype",
            name = "PR Hype",
            description = "3x club cash for 10s",
            durationSeconds = 10.0,
            cooldownSeconds = 75.0,
            rateMultiplier = 3.0
        ),
        SkillDef(
            id = "drop_set",
            name = "Drop Set",
            description = "Instantly complete 3 cycles in all unlocked floors",
            durationSeconds = 0.0,
            cooldownSeconds = 60.0,
            rateMultiplier = 1.0,
            instantBurstCycles = 3
        )
    )

    private val skillById = skills.associateBy { it.id }

    fun skillDef(id: String): SkillDef? = skillById[id]

    val supplements: List<SupplementDef> = listOf(
        SupplementDef(
            id = "supp_preworkout",
            name = "Pre-Workout Scoop",
            description = "2x All-Floor Speed for 60s",
            kind = SupplementKind.SPEED_BOOST,
            durationSeconds = 60.0,
            multiplier = 2.0
        ),
        SupplementDef(
            id = "supp_creatine",
            name = "Creatine Dose",
            description = "2x All-Club Cash for 60s",
            kind = SupplementKind.CASH_BOOST,
            durationSeconds = 60.0,
            multiplier = 2.0
        ),
        SupplementDef(
            id = "supp_electrolytes",
            name = "Electrolyte Mix",
            description = "Instantly refreshes 50% of all skill cooldowns",
            kind = SupplementKind.COOLDOWN_RESET,
            durationSeconds = 0.0,
            multiplier = 0.5
        )
    )

    private val supplementById = supplements.associateBy { it.id }

    fun supplementDef(id: String): SupplementDef? = supplementById[id]

    val machines: List<MachineDef> = buildMachines()

    private fun buildMachines(): List<MachineDef> {
        val specs = listOf(
            Triple("Leg Press", "45° Sled", MachineRewardKind.CLUB_CASH),
            Triple("Lat Pulldown", "Wide-Grip Stack", MachineRewardKind.TAP_POWER),
            Triple("Chest Press", "Converging Arms", MachineRewardKind.CURRENCY_YIELD),
            Triple("Seated Cable Row", "Low Pulley", MachineRewardKind.CYCLE_SPEED),
            Triple("Leg Extension", "Quad Isolator", MachineRewardKind.COOLDOWN_SPEED),
            Triple("Lying Leg Curl", "Hamstring Bench", MachineRewardKind.CLUB_CASH),
            Triple("Shoulder Press", "Overhead Stack", MachineRewardKind.TAP_POWER),
            Triple("Cable Crossover", "Dual Pulley Tower", MachineRewardKind.CURRENCY_YIELD),
            Triple("Smith Machine", "Guided Barbell", MachineRewardKind.CYCLE_SPEED),
            Triple("Pec Deck", "Butterfly Fly", MachineRewardKind.COOLDOWN_SPEED),
            Triple("Preacher Curl", "Arm Blaster", MachineRewardKind.CLUB_CASH),
            Triple("Tricep Dip Machine", "Weighted Lever", MachineRewardKind.TAP_POWER),
            Triple("Hack Squat", "Linear Bearing", MachineRewardKind.CURRENCY_YIELD),
            Triple("T-Bar Row", "Chest-Supported", MachineRewardKind.CYCLE_SPEED),
            Triple("Standing Calf Raise", "Heavy Yoke", MachineRewardKind.COOLDOWN_SPEED),
            Triple("Ab Crunch Machine", "Selectorized Core", MachineRewardKind.CLUB_CASH),
            Triple("Hip Thrust Machine", "Belt-Loaded", MachineRewardKind.TAP_POWER),
            Triple("Reverse Hyper", "Posterior Chain", MachineRewardKind.CURRENCY_YIELD),
            Triple("Belt Squat", "Pit Shark", MachineRewardKind.CYCLE_SPEED),
            Triple("Pendulum Squat", "Arc Lever", MachineRewardKind.COOLDOWN_SPEED),
            Triple("Viking Press", "Neutral-Grip", MachineRewardKind.CLUB_CASH),
            Triple("Iso-Lateral Chest", "Plate-Loaded", MachineRewardKind.TAP_POWER),
            Triple("Iso-Lateral Row", "Plate-Loaded", MachineRewardKind.CURRENCY_YIELD),
            Triple("Olympic Monolift", "Competition Rig", MachineRewardKind.CYCLE_SPEED),
            Triple("Titan Apex Rig", "World-Class Frame", MachineRewardKind.CLUB_CASH)
        )
        return specs.mapIndexed { rank, (name, subtitle, kind) ->
            val maxLoad = BigNum.of(450.0 * 3.1.pow(rank))
            val armor = BigNum.of(8.0 * 2.95.pow(rank))
            val (bonus, label) = when (kind) {
                MachineRewardKind.CLUB_CASH -> 0.25 to "+25% Club Cash"
                MachineRewardKind.TAP_POWER -> 0.30 to "+30% Tap Power"
                MachineRewardKind.CURRENCY_YIELD -> 0.20 to "+20% Zone Drops"
                MachineRewardKind.CYCLE_SPEED -> 0.15 to "+15% Floor Speed"
                MachineRewardKind.COOLDOWN_SPEED -> 0.15 to "+15% Cooldown Speed"
            }
            val shards = 2 + (rank / 2)
            MachineDef(
                rank = rank,
                name = name,
                subtitle = subtitle,
                maxLoad = maxLoad,
                armor = armor,
                rewardKind = kind,
                rewardBonus = bonus,
                rewardLabel = label,
                shardReward = shards
            )
        }
    }

    fun machineDef(rank: Int): MachineDef? = machines.getOrNull(rank)

    fun persistentCost(def: PersistentUpgradeDef, currentLevel: Int): Int =
        def.baseStrengthCost + (currentLevel * def.costStep)

    fun broStarCost(currentStars: Int): Int = 3 * (currentStars + 1)

    fun floorLevelCost(def: FloorDef, currentLevel: Int): BigNum =
        def.baseLevelCost * def.levelCostGrowth.pow((currentLevel - 1).coerceAtLeast(0))

    fun runUpgradeCost(def: RunUpgradeDef, currentLevel: Int): Double =
        (def.baseCost * def.costGrowth.pow(currentLevel.coerceAtLeast(0)))
}
