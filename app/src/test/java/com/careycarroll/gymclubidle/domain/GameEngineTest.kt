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
    fun `recruiting gym bro boosts room rate`() {
        val base = GameState.initial()
        val baseRate = GameEngine.roomRatePerSec(base, RoomId.LOCKER)
        val bro = GameConfig.gymBros.first { it.roomId == RoomId.LOCKER }

        val funded = base.copy(cash = bro.recruitCost)
        val recruited = GameEngine.recruitGymBro(funded, bro.id)
        val boostedRate = GameEngine.roomRatePerSec(recruited, RoomId.LOCKER)

        assertTrue(recruited.rooms[RoomId.LOCKER]?.broRecruited == true)
        assertTrue(boostedRate > baseRate)
    }

    @Test
    fun `active skill multiplies revenue and decays cooldown`() {
        val state = GameState.initial()
        val baseRate = GameEngine.totalRatePerSec(state)
        val skilled = GameEngine.triggerSkill(state, "pre_workout")
        val boostedRate = GameEngine.totalRatePerSec(skilled)

        assertEquals(baseRate.toDouble() * 2.0, boostedRate.toDouble(), 1e-6)

        val afterExpiry = GameEngine.tick(skilled, dtSeconds = 20.0).state
        assertEquals(0.0, afterExpiry.skills["pre_workout"]?.activeRemainingSec ?: -1.0, 1e-6)
        assertFalse((afterExpiry.skills["pre_workout"]?.cooldownRemainingSec ?: 0.0) <= 0.0)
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
}
