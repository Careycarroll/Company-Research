package com.careycarroll.gymclubidle.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.careycarroll.gymclubidle.data.GameRepository
import com.careycarroll.gymclubidle.domain.BigNum
import com.careycarroll.gymclubidle.domain.BuyAmount
import com.careycarroll.gymclubidle.domain.GameEngine
import com.careycarroll.gymclubidle.domain.GameEvent
import com.careycarroll.gymclubidle.domain.GameState
import com.careycarroll.gymclubidle.domain.OfflineSummary
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class FloatingPopup(
    val id: Long,
    val text: String,
    val xFraction: Float,
    val yFraction: Float,
    val createdAtMs: Long,
    val isTap: Boolean
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GameRepository(application)

    private val _state = MutableStateFlow(GameState.initial(System.currentTimeMillis()))
    val state: StateFlow<GameState> = _state.asStateFlow()

    private val _popups = MutableStateFlow<List<FloatingPopup>>(emptyList())
    val popups: StateFlow<List<FloatingPopup>> = _popups.asStateFlow()

    private val _offlineSummary = MutableStateFlow<OfflineSummary?>(null)
    val offlineSummary: StateFlow<OfflineSummary?> = _offlineSummary.asStateFlow()

    private var nextPopupId = 1L
    private var lastSaveMs = System.currentTimeMillis()

    init {
        val now = System.currentTimeMillis()
        val loaded = repository.load(now)
        val offline = GameEngine.offlineProgress(loaded, now)
        _state.value = offline.state
        if (offline.elapsedSeconds >= 10.0 && offline.cashEarned > BigNum.ZERO) {
            _offlineSummary.value = offline
        }
        startLoop()
    }

    private fun startLoop() {
        viewModelScope.launch {
            while (isActive) {
                delay(100L)
                val now = System.currentTimeMillis()
                val current = _state.value
                val dt = ((now - current.lastTickMs).coerceIn(0L, 5_000L)) / 1000.0
                val result = GameEngine.tick(current, dt, now)
                _state.value = result.state
                emitEvents(result.events, now)
                prunePopups(now)

                if (now - lastSaveMs >= 5_000L) {
                    repository.save(result.state)
                    lastSaveMs = now
                }
            }
        }
    }

    fun tapActiveFloor(xFraction: Float = 0.5f, yFraction: Float = 0.45f) {
        val now = System.currentTimeMillis()
        val result = GameEngine.tapActiveFloor(_state.value)
        _state.value = result.state
        for (event in result.events) {
            when (event) {
                is GameEvent.Tapped -> {
                    addPopup("+$${event.cashEarned.format()}", xFraction, yFraction, now, isTap = true)
                }
                is GameEvent.FloorCompleted -> {
                    if (event.floorId == result.state.activeFloorId) {
                        addPopup("+$${event.cashEarned.format()} • +${event.reps} Rep", 0.5f, 0.35f, now, isTap = false)
                    }
                }
                is GameEvent.SupplementDropped -> {
                    addPopup("+1 ${event.name}!", 0.52f, 0.25f, now, isTap = false)
                }
                is GameEvent.MachineCleared -> {
                    addPopup("${event.name} Cleared! +${event.shardsEarned} Shards", 0.50f, 0.20f, now, isTap = false)
                }
            }
        }
    }

    fun attackMachine() {
        val now = System.currentTimeMillis()
        val result = GameEngine.attackMachine(_state.value)
        _state.value = result.state
        for (event in result.events) {
            if (event is GameEvent.MachineCleared) {
                addPopup("${event.name} Cleared! +${event.shardsEarned} Shards", 0.50f, 0.20f, now, isTap = false)
                saveNow()
            }
        }
    }

    fun selectFloor(floorId: Int) {
        _state.update { GameEngine.selectFloor(it, floorId) }
    }

    fun unlockFloor(floorId: Int) {
        _state.update { GameEngine.unlockFloor(it, floorId) }
        saveNow()
    }

    fun upgradeFloor(floorId: Int) {
        _state.update { GameEngine.upgradeFloor(it, floorId) }
    }

    fun buyRunUpgrade(upgradeId: String) {
        _state.update { GameEngine.buyRunUpgrade(it, upgradeId) }
    }

    fun buyPersistentUpgrade(perkId: String) {
        _state.update { GameEngine.buyPersistentUpgrade(it, perkId) }
        saveNow()
    }

    fun setBuyAmount(buyAmount: BuyAmount) {
        _state.update { GameEngine.setBuyAmount(it, buyAmount) }
    }

    fun recruitGymBro(broId: String) {
        _state.update { GameEngine.recruitGymBro(it, broId) }
        saveNow()
    }

    fun starUpGymBro(broId: String) {
        _state.update { GameEngine.starUpGymBro(it, broId) }
        saveNow()
    }

    fun triggerSkill(skillId: String) {
        _state.update { GameEngine.triggerSkill(it, skillId) }
    }

    fun useSupplement(supplementId: String) {
        _state.update { GameEngine.useSupplement(it, supplementId) }
    }

    fun prestige() {
        _state.update { GameEngine.prestige(it) }
        saveNow()
    }

    fun promoteWorld() {
        _state.update { GameEngine.promoteWorld(it) }
        saveNow()
    }

    fun dismissOfflineSummary() {
        _offlineSummary.value = null
    }

    fun saveNow() {
        val current = _state.value.copy(lastTickMs = System.currentTimeMillis())
        _state.value = current
        repository.save(current)
        lastSaveMs = current.lastTickMs
    }

    private fun emitEvents(events: List<GameEvent>, now: Long) {
        val active = _state.value.activeFloorId
        for (event in events) {
            when (event) {
                is GameEvent.FloorCompleted -> {
                    if (event.floorId == active) {
                        addPopup("+$${event.cashEarned.format()}", 0.52f, 0.32f, now, isTap = false)
                    }
                }
                is GameEvent.SupplementDropped -> {
                    addPopup("+1 ${event.name}!", 0.50f, 0.24f, now, isTap = false)
                }
                is GameEvent.MachineCleared -> {
                    addPopup("${event.name} Cleared! +${event.shardsEarned} Shards", 0.50f, 0.20f, now, isTap = false)
                    saveNow()
                }
                is GameEvent.Tapped -> Unit
            }
        }
    }

    private fun addPopup(
        text: String,
        xFraction: Float,
        yFraction: Float,
        now: Long,
        isTap: Boolean
    ) {
        val popup = FloatingPopup(
            id = nextPopupId++,
            text = text,
            xFraction = xFraction.coerceIn(0.15f, 0.85f),
            yFraction = yFraction.coerceIn(0.15f, 0.75f),
            createdAtMs = now,
            isTap = isTap
        )
        _popups.update { (it + popup).takeLast(12) }
    }

    private fun prunePopups(now: Long) {
        _popups.update { list -> list.filter { now - it.createdAtMs < 900L } }
    }
}
