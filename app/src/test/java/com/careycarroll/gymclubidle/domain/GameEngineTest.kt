package com.careycarroll.gymclubidle.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    @Test
    fun `tick advances cycle and awards cash on completion`() {
        val initial = GameState.initial(nowMs = 1_000L)
        val lockerDef = GameConfig.roomDef(RoomId.LOCKER)

        val result = GameEngine.tick(initial, dtSeconds = lockerDef.baseCycleSeconds, nowMs = 3_000L)
        assertEquals(lockerDef.baseCashPerCycle.toDouble(), result.state.cash.toDouble(), 1e-6)
        assertEquals(1L, result.state.totalReps)
        assertTrue(result.events.any { it is GameEvent.RoomCompleted && it.roomId == RoomId.LOCKER })
    }

    @Test
    fun `tap awards cash and advances cycle`() {
        val initial = GameState.initial()
        val result = GameEngine.tapActiveRoom(initial)
        assertTrue(result.state.cash > BigNum.ZERO)
        assertEquals(1L, result.state.totalReps)
        assertEquals(0.25, result.state.rooms[RoomId.LOCKER]?.cycleProgress ?: 0.0, 1e-6)
    }

    @Test
    fun `unlock room deducts cost and switches active room`() {
        val cardioCost = GameConfig.roomDef(RoomId.CARDIO).unlockCost
        val funded = GameState.initial().copy(cash = cardioCost + BigNum.of(10.0))

        val next = GameEngine.unlockRoom(funded, RoomId.CARDIO)
        assertTrue(next.rooms[RoomId.CARDIO]?.unlocked == true)
        assertEquals(RoomId.CARDIO, next.activeRoom)
        assertEquals(10.0, next.cash.toDouble(), 1e-6)
    }

    @Test
    fun `recruiting and starring up gym bro boosts room rate`() {
        val base = GameState.initial()
        val baseRate = GameEngine.roomRatePerSec(base, RoomId.LOCKER)
        val bro = GameConfig.gymBros.first { it.roomId == RoomId.LOCKER }

        val funded = base.copy(
            cash = bro.recruitCost,
            resources = mapOf(bro.starResource to 10)
        )
        val recruited = GameEngine.recruitGymBro(funded, bro.id)
        val boostedRate = GameEngine.roomRatePerSec(recruited, RoomId.LOCKER)
        assertTrue(recruited.rooms[RoomId.LOCKER]?.broRecruited == true)
        assertTrue(boostedRate > baseRate)

        val starred = GameEngine.starUpGymBro(recruited, bro.id)
        assertEquals(1, starred.broStars[bro.id])
        assertEquals(5, starred.resources[bro.starResource])
        assertTrue(GameEngine.roomRatePerSec(starred, RoomId.LOCKER) > boostedRate)
    }

    @Test
    fun `active skill multiplies revenue and drop set bursts cycles`() {
        val state = GameState.initial()
        val baseRate = GameEngine.totalRatePerSec(state)
        val skilled = GameEngine.triggerSkill(state, "pre_workout")
        val boostedRate = GameEngine.totalRatePerSec(skilled)

        assertEquals(baseRate.toDouble() * 2.0, boostedRate.toDouble(), 1e-6)

        val afterExpiry = GameEngine.tick(skilled, dtSeconds = 20.0).state
        assertEquals(0.0, afterExpiry.skills["pre_workout"]?.activeRemainingSec ?: -1.0, 1e-6)
        assertFalse((afterExpiry.skills["pre_workout"]?.cooldownRemainingSec ?: 0.0) <= 0.0)

        val bursted = GameEngine.triggerSkill(state, "drop_set")
        assertEquals(3L, bursted.totalReps)
        assertTrue(bursted.cash > BigNum.ZERO)
    }

    @Test
    fun `bulk buy 10x and max purchase multiple room levels`() {
        val funded = GameState.initial().copy(cash = BigNum.of(500.0))
        val preview10 = GameEngine.previewRoomUpgrade(funded, RoomId.LOCKER, BuyAmount.X10)
        assertEquals(10, preview10.levelsBought)

        val previewMax = GameEngine.previewRoomUpgrade(funded, RoomId.LOCKER, BuyAmount.MAX)
        assertTrue(previewMax.levelsBought > preview10.levelsBought)

        val upgraded = GameEngine.upgradeRoom(funded, RoomId.LOCKER, BuyAmount.MAX)
        assertEquals(1 + previewMax.levelsBought, upgraded.rooms[RoomId.LOCKER]?.level)
    }

    @Test
    fun `tier 1 prestige awards pr cards and applies seed cash perk`() {
        val ready = GameState.initial().copy(
            cash = BigNum.of(10_000.0),
            runCashEarned = BigNum.of(10_000.0),
            worldCashEarned = BigNum.of(10_000.0),
            franchisePerks = mapOf("perk_seed_cash" to 2)
        )
        val preview = GameEngine.prestigePreviewCards(ready)
        assertTrue(preview >= 1)

        val prestiged = GameEngine.prestige(ready)
        assertEquals(1, prestiged.prestigeCount)
        assertEquals(preview, prestiged.prCards)
        assertEquals(BigNum.ZERO, prestiged.runCashEarned)
        assertEquals(300.0, prestiged.cash.toDouble(), 1e-6)
        assertEquals(RoomId.LOCKER, prestiged.activeRoom)
    }

    @Test
    fun `tier 2 world promotion advances club tier and preserves shards and bro stars`() {
        val gate = ClubTier.COLLEGE_REC.promotionGateCash
        val ready = GameState.initial().copy(
            worldCashEarned = gate,
            prCards = 12,
            broStars = mapOf("bro_joe" to 2)
        )
        assertTrue(GameEngine.canPromoteWorld(ready))

        val promoted = GameEngine.promoteWorld(ready)
        assertEquals(ClubTier.PRO_FACILITY, promoted.clubTier)
        assertEquals(0, promoted.prCards)
        assertEquals(ClubTier.COLLEGE_REC.trophyShardReward, promoted.resources[ResourceType.TROPHY_SHARDS])
        assertEquals(2, promoted.broStars["bro_joe"])
    }

    @Test
    fun `offline progress caps at maxOfflineSeconds`() {
        val state = GameState.initial(nowMs = 1_000L)
        val summary = GameEngine.offlineProgress(
            state = state,
            nowMs = 1_000L + 24 * 3600 * 1000L,
            maxOfflineSeconds = 3600.0
        )
        assertEquals(3600.0, summary.elapsedSeconds, 1e-6)
        assertTrue(summary.cashEarned > BigNum.ZERO)
    }

    @Test
    fun `economy simulation reaches prestige within 15 simulated minutes`() {
        var state = GameState.initial()
        // Simulate 900 seconds in 1s ticks with greedy room/upgrade purchasing
        for (sec in 1..900) {
            state = GameEngine.tick(state, 1.0, sec * 1000L).state
            for (room in GameConfig.rooms) {
                if (state.rooms[room.id]?.unlocked == false && state.cash >= room.unlockCost) {
                    state = GameEngine.unlockRoom(state, room.id)
                }
            }
            state = GameEngine.upgradeRoom(state, state.activeRoom, BuyAmount.X1)
            for (upg in GameConfig.upgrades) {
                state = GameEngine.buyUpgrade(state, upg.id, BuyAmount.X1)
            }
        }
        assertTrue(
            "Expected runCashEarned >= 2500 after 15 min, was ${state.runCashEarned.format()}",
            GameEngine.prestigePreviewCards(state) >= 1
        )
        assertTrue((state.resources[ResourceType.CHALK] ?: 0) > 0)
    }
}
