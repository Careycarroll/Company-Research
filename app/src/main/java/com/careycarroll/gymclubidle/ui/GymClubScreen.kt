package com.careycarroll.gymclubidle.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.careycarroll.gymclubidle.domain.GameConfig
import com.careycarroll.gymclubidle.domain.GameEngine
import com.careycarroll.gymclubidle.domain.GameState
import com.careycarroll.gymclubidle.domain.RoomId

@Composable
fun GymClubScreen(viewModel: GameViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val popups by viewModel.popups.collectAsStateWithLifecycle()
    val offlineSummary by viewModel.offlineSummary.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Upgrades", "Gym Bros", "Skills", "Stats")

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            ClubHudHeader(state)

            Spacer(modifier = Modifier.height(8.dp))

            RoomStageCanvas(
                state = state,
                popups = popups,
                onTapStage = { xf, yf -> viewModel.tapActiveRoom(xf, yf) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.38f)
            )

            Spacer(modifier = Modifier.height(8.dp))

            RoomSwitcherStrip(
                state = state,
                onSelectRoom = viewModel::selectRoom,
                onUnlockRoom = viewModel::unlockRoom
            )

            Spacer(modifier = Modifier.height(6.dp))

            TabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title, maxLines = 1) }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.54f)
                    .padding(top = 8.dp)
            ) {
                when (selectedTab) {
                    0 -> UpgradesTab(
                        state = state,
                        onUpgradeRoom = viewModel::upgradeRoom,
                        onBuyUpgrade = viewModel::buyUpgrade
                    )
                    1 -> GymBrosTab(
                        state = state,
                        onRecruit = viewModel::recruitGymBro
                    )
                    2 -> SkillsTab(
                        state = state,
                        onTriggerSkill = viewModel::triggerSkill
                    )
                    else -> StatsTab(state = state)
                }
            }
        }
    }

    offlineSummary?.let { summary ->
        AlertDialog(
            onDismissRequest = viewModel::dismissOfflineSummary,
            title = { Text("Welcome Back!") },
            text = {
                val mins = (summary.elapsedSeconds / 60.0).toInt().coerceAtLeast(1)
                Text("Your club trained for $mins min while you were away and earned $${summary.cashEarned.format()}.")
            },
            confirmButton = {
                TextButton(onClick = viewModel::dismissOfflineSummary) {
                    Text("Collect")
                }
            }
        )
    }
}

@Composable
private fun ClubHudHeader(state: GameState) {
    val totalRate = GameEngine.totalRatePerSec(state)
    Surface(
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "$${state.cash.format()}",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "$${totalRate.format()}/sec",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${state.totalReps} Reps",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                val unlockedCount = state.rooms.values.count { it.unlocked }
                Text(
                    text = "$unlockedCount / ${GameConfig.rooms.size} Rooms",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RoomSwitcherStrip(
    state: GameState,
    onSelectRoom: (RoomId) -> Unit,
    onUnlockRoom: (RoomId) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 2.dp)
    ) {
        items(GameConfig.rooms, key = { it.id }) { def ->
            val roomState = state.rooms[def.id]
            val unlocked = roomState?.unlocked == true
            val selected = state.activeRoom == def.id
            val canUnlock = !unlocked && state.cash >= def.unlockCost

            if (unlocked) {
                val rate = GameEngine.roomRatePerSec(state, def.id)
                FilterChip(
                    selected = selected,
                    onClick = { onSelectRoom(def.id) },
                    label = {
                        Text("${def.name} ($${rate.format()}/s)")
                    }
                )
            } else {
                OutlinedButton(
                    onClick = { onUnlockRoom(def.id) },
                    enabled = canUnlock
                ) {
                    Text("Unlock ${def.name} ($${def.unlockCost.format()})")
                }
            }
        }
    }
}

@Composable
private fun UpgradesTab(
    state: GameState,
    onUpgradeRoom: (RoomId) -> Unit,
    onBuyUpgrade: (String) -> Unit
) {
    val activeDef = GameConfig.roomDef(state.activeRoom)
    val activeState = state.rooms[state.activeRoom]
    val level = activeState?.level ?: 1
    val roomCost = GameConfig.roomLevelCost(activeDef, level)
    val canUpgradeRoom = state.cash >= roomCost

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Level Up ${activeDef.name}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Level $level → ${level + 1} (Increases cycle & tap yield)",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onUpgradeRoom(activeDef.id) },
                        enabled = canUpgradeRoom
                    ) {
                        Text("$${roomCost.format()}")
                    }
                }
            }
        }

        items(GameConfig.upgrades, key = { it.id }) { upg ->
            val currentLvl = state.upgrades[upg.id] ?: 0
            val maxed = currentLvl >= upg.maxLevel
            val cost = GameConfig.upgradeCost(upg, currentLvl)
            val roomUnlocked = state.rooms[upg.roomId]?.unlocked == true
            val canBuy = roomUnlocked && !maxed && state.cash >= cost

            Card {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${upg.name} (Lv.$currentLvl)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = upg.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onBuyUpgrade(upg.id) },
                        enabled = canBuy
                    ) {
                        Text(if (maxed) "MAX" else "$${cost.format()}")
                    }
                }
            }
        }
    }
}

@Composable
private fun GymBrosTab(
    state: GameState,
    onRecruit: (String) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        items(GameConfig.gymBros, key = { it.id }) { bro ->
            val roomUnlocked = state.rooms[bro.roomId]?.unlocked == true
            val recruited = state.rooms[bro.roomId]?.broRecruited == true
            val canRecruit = roomUnlocked && !recruited && state.cash >= bro.recruitCost

            Card {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${bro.name} • ${bro.role}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${GameConfig.roomDef(bro.roomId).name}: ${bro.speedMultiplier}x speed, ${bro.yieldMultiplier}x cash",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onRecruit(bro.id) },
                        enabled = canRecruit
                    ) {
                        Text(if (recruited) "Hired" else "$${bro.recruitCost.format()}")
                    }
                }
            }
        }
    }
}

@Composable
private fun SkillsTab(
    state: GameState,
    onTriggerSkill: (String) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        items(GameConfig.skills, key = { it.id }) { skill ->
            val s = state.skills[skill.id]
            val activeSec = s?.activeRemainingSec ?: 0.0
            val cdSec = s?.cooldownRemainingSec ?: 0.0
            val ready = activeSec <= 0.0 && cdSec <= 0.0

            Card {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = skill.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = skill.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onTriggerSkill(skill.id) },
                        enabled = ready
                    ) {
                        val label = when {
                            activeSec > 0.0 -> "${activeSec.toInt()}s ON"
                            cdSec > 0.0 -> "${cdSec.toInt()}s CD"
                            else -> "Activate"
                        }
                        Text(label)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsTab(state: GameState) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            Card {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Club Analytics",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Total Cash Earned: $${state.totalCashEarned.format()}")
                    Text("Total Reps Logged: ${state.totalReps}")
                    Text("Club Multiplier: ${"%.2f".format(GameEngine.clubMultiplier(state))}x")
                    Text("Franchise Prestiges: ${state.prestigeCount} (PR Cards: ${state.prCards})")
                }
            }
        }
    }
}
