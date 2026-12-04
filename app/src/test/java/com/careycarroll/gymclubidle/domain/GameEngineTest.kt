package com.careycarroll.gymclubidle.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    @Test
    fun `config defines 13 zones, 13 bros, and 40 floors with weighted drops`() {
        assertEquals(13, ZoneId.entries.size)
        assertEquals(13, GameConfig.gymBros.size)
        assertEquals(40, GameConfig.floors.size)

        val f0 = GameConfig.floorDef(0)
        assertEquals(1.0, f0.primaryWeight, 1e-6)

        val f3 = GameConfig.floorDef(3)
        assertEquals(0.80, f3.primaryWeight, 1e-6)
        assertEquals(0.20, f3.secondaryWeight, 1e-6)

        val f4 = GameConfig.floorDef(4)
        assertEquals(0.50, f4.primaryWeight, 1e-6)
        assertEquals(0.50, f4.secondaryWeight, 1e-6)

        val f5 = GameConfig.floorDef(5)
        assertEquals(0.20, f5.primaryWeight, 1e-6)
        assertEquals(0.80, f5.secondaryWeight, 1e-6)
    }

    @Test
    fun `tick advances cycle and awards weighted zone currencies`() {
        val initial = GameState.initial(nowMs = 1_000L)
            .copy(floors = GameState.defaultFloors().toMutableMap().apply {
                put(4, FloorState(unlocked = true, level = 1))
            })
        val f4 = GameConfig.floorDef(4)

        val result = GameEngine.tick(initial, dtSeconds = f4.baseCycleSeconds, nowMs = 3_000L)
        assertTrue(result.state.cash > BigNum.ZERO)
        assertEquals(0.50, result.state.zoneCurrencies[f4.primaryZone] ?: 0.0, 1e-6)
        assertEquals(0.50, result.state.zoneCurrencies[f4.secondaryZone] ?: 0.0, 1e-6)
    }

    @Test
    fun `tap awards cash and advances cycle`() {
        val initial = GameState.initial()
        val result = GameEngine.tapActiveFloor(initial)
        assertTrue(result.state.cash > BigNum.ZERO)
        assertEquals(1L, result.state.totalReps)
        assertEquals(0.25, result.state.floors[0]?.cycleProgress ?: 0.0, 1e-6)
    }

    @Test
    fun `unlock floor deducts cost and switches active floor`() {
        val f1Cost = GameConfig.floorDef(1).unlockCost
        val funded = GameState.initial().copy(cash = f1Cost + BigNum.of(10.0))

        val next = GameEngine.unlockFloor(funded, 1)
        assertTrue(next.floors[1]?.unlocked == true)
        assertEquals(1, next.activeFloorId)
        assertEquals(10.0, next.cash.toDouble(), 1e-6)
    }

    @Test
    fun `run universal upgrade spends zone currency and boosts club cash`() {
        val base = GameState.initial().copy(zoneCurrencies = mapOf(ZoneId.LOCKER to 10.0))
        val baseRate = GameEngine.totalRatePerSec(base)

        val upgraded = GameEngine.buyRunUpgrade(base, "run_cash_tow")
        assertEquals(1, upgraded.runUpgrades["run_cash_tow"])
        assertEquals(5.0, upgraded.zoneCurrencies[ZoneId.LOCKER] ?: 0.0, 1e-6)
        assertTrue(GameEngine.totalRatePerSec(upgraded) > baseRate)
    }

    @Test
    fun `recruiting and starring up gym bro boosts zone floor rate`() {
        val base = GameState.initial()
        val baseRate = GameEngine.floorRatePerSec(base, 0)
        val bro = GameConfig.gymBros.first { it.zoneId == ZoneId.LOCKER }

        val funded = base.copy(cash = bro.recruitCost, strength = 5)
        val recruited = GameEngine.recruitGymBro(funded, bro.id)
        val boostedRate = GameEngine.floorRatePerSec(recruited, 0)
        assertTrue(bro.id in recruited.recruitedBros)
        assertTrue(boostedRate > baseRate)

        val starred = GameEngine.starUpGymBro(recruited, bro.id)
        assertEquals(1, starred.broStars[bro.id])
        assertEquals(2, starred.strength)
        assertTrue(GameEngine.floorRatePerSec(starred, 0) > boostedRate)
    }

    @Test
    fun `supplements boost speed and cash temporarily and decay over time`() {
        val base = GameState.initial()
        val baseRate = GameEngine.totalRatePerSec(base)

        val boosted = GameEngine.useSupplement(base, "supp_creatine")
        assertEquals(baseRate.toDouble() * 2.0, GameEngine.totalRatePerSec(boosted).toDouble(), 1e-6)
        assertEquals(0, boosted.supplements["supp_creatine"])

        val expired = GameEngine.tick(boosted, dtSeconds = 65.0).state
        assertFalse("supp_creatine" in expired.activeSupplements)
    }

    @Test
    fun `bulk buy 10x and max purchase multiple floor levels`() {
        val funded = GameState.initial().copy(cash = BigNum.of(500.0))
        val preview10 = GameEngine.previewFloorUpgrade(funded, 0, BuyAmount.X10)
        assertEquals(10, preview10.levelsBought)

        val previewMax = GameEngine.previewFloorUpgrade(funded, 0, BuyAmount.MAX)
        assertTrue(previewMax.levelsBought > preview10.levelsBought)

        val upgraded = GameEngine.upgradeFloor(funded, 0, BuyAmount.MAX)
        assertEquals(1 + previewMax.levelsBought, upgraded.floors[0]?.level)
    }

    @Test
    fun `tier 1 prestige awards strength, scales with floor depth, and keeps recruited bros`() {
        val baseReady = GameState.initial().copy(
            cash = BigNum.of(10_000.0),
            runCashEarned = BigNum.of(10_000.0),
            worldCashEarned = BigNum.of(10_000.0),
            recruitedBros = setOf("bro_joe"),
            persistentUpgrades = mapOf("str_seed_cash" to 2),
            supplements = mapOf("supp_preworkout" to 3)
        )
        val shallowPreview = GameEngine.prestigePreviewStrength(baseReady)

        val deepReady = baseReady.copy(
            floors = baseReady.floors.toMutableMap().apply {
                put(10, FloorState(unlocked = true, level = 1))
            }
        )
        val deepPreview = GameEngine.prestigePreviewStrength(deepReady)
        assertTrue(deepPreview > shallowPreview)

        val prestiged = GameEngine.prestige(deepReady)
        assertEquals(1, prestiged.prestigeCount)
        assertEquals(deepPreview, prestiged.strength)
        assertEquals(BigNum.ZERO, prestiged.runCashEarned)
        assertEquals(400.0, prestiged.cash.toDouble(), 1e-6)
        assertTrue("bro_joe" in prestiged.recruitedBros)
        assertEquals(3, prestiged.supplements["supp_preworkout"])
    }

    @Test
    fun `tier 2 world promotion requires floor 40 and cash gate and preserves bros, shards, stars, and supplements`() {
        val gate = ClubTier.COLLEGE_REC.promotionGateCash
        val notAtTopFloor = GameState.initial().copy(
            worldCashEarned = gate,
            strength = 12,
            recruitedBros = setOf("bro_joe"),
            broStars = mapOf("bro_joe" to 2),
            supplements = mapOf("supp_creatine" to 4)
        )
        assertFalse(GameEngine.canPromoteWorld(notAtTopFloor))

        val ready = notAtTopFloor.copy(
            floors = notAtTopFloor.floors.toMutableMap().apply {
                put(GameConfig.floors.lastIndex, FloorState(unlocked = true, level = 1))
            }
        )
        assertTrue(GameEngine.canPromoteWorld(ready))

        val promoted = GameEngine.promoteWorld(ready)
        assertEquals(ClubTier.PRO_FACILITY, promoted.clubTier)
        assertEquals(0, promoted.strength)
        assertEquals(ClubTier.COLLEGE_REC.trophyShardReward, promoted.trophyShards)
        assertTrue("bro_joe" in promoted.recruitedBros)
        assertEquals(2, promoted.broStars["bro_joe"])
        assertEquals(4, promoted.supplements["supp_creatine"])
    }

    @Test
    fun `economy simulation reaches prestige within 15 simulated minutes`() {
        var state = GameState.initial()
        for (sec in 1..900) {
            state = GameEngine.tick(state, 1.0, sec * 1000L).state
            for (floor in GameConfig.floors) {
                if (state.floors[floor.id]?.unlocked == false && state.cash >= floor.unlockCost) {
                    state = GameEngine.unlockFloor(state, floor.id)
                }
            }
            state = GameEngine.upgradeFloor(state, state.activeFloorId, BuyAmount.X1)
            for (upg in GameConfig.runUpgrades) {
                state = GameEngine.buyRunUpgrade(state, upg.id)
            }
        }
        assertTrue(
            "Expected prestige strength >= 1 after 15 min, runCash=${state.runCashEarned.format()}",
            GameEngine.prestigePreviewStrength(state) >= 1
        )
        assertTrue((state.zoneCurrencies[ZoneId.LOCKER] ?: 0.0) > 0.0)
    }

    @Test
    fun `attacking and clearing machine awards shards, permanent buff, and persists across prestige`() {
        val m0 = GameConfig.machineDef(0)!!
        val state = GameState.initial()
        val baseClubMult = GameEngine.clubMultiplier(state)

        val hit = GameEngine.attackMachine(state).state
        assertTrue(hit.machineLoadRemaining < m0.maxLoad)

        // Finish off Machine #1
        var current = hit
        var guard = 0
        while (current.machineRank == 0 && guard < 100) {
            current = GameEngine.attackMachine(current).state
            guard++
        }
        assertEquals(1, current.machineRank)
        assertEquals(m0.shardReward, current.trophyShards)
        assertEquals(GameConfig.machineDef(1)!!.maxLoad, current.machineLoadRemaining)
        assertTrue(GameEngine.clubMultiplier(current) > baseClubMult)

        // Machine progress persists across Tier 1 Prestige
        val readyToPrestige = current.copy(runCashEarned = BigNum.of(10_000.0))
        val prestiged = GameEngine.prestige(readyToPrestige)
        assertEquals(1, prestiged.machineRank)
        assertEquals(GameConfig.machineDef(1)!!.maxLoad, prestiged.machineLoadRemaining)
    }
}
