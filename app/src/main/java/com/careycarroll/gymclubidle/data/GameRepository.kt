package com.careycarroll.gymclubidle.data

import android.content.Context
import com.careycarroll.gymclubidle.domain.GameState
import kotlinx.serialization.json.Json
import java.io.File

class GameRepository(context: Context) {

    private val saveFile = File(context.filesDir, "gym_club_save.json")

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun load(nowMs: Long = System.currentTimeMillis()): GameState {
        if (!saveFile.exists()) return GameState.initial(nowMs)
        return runCatching {
            val raw = saveFile.readText()
            json.decodeFromString(GameState.serializer(), raw)
        }.getOrElse {
            GameState.initial(nowMs)
        }
    }

    fun save(state: GameState) {
        runCatching {
            val raw = json.encodeToString(GameState.serializer(), state)
            saveFile.writeText(raw)
        }
    }
}
