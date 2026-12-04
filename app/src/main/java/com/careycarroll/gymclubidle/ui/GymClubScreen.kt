package com.careycarroll.gymclubidle.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.careycarroll.gymclubidle.domain.BuyAmount
import com.careycarroll.gymclubidle.domain.GameConfig
import com.careycarroll.gymclubidle.domain.GameEngine
import com.careycarroll.gymclubidle.domain.GameState
import com.careycarroll.gymclubidle.domain.ResourceType
import com.careycarroll.gymclubidle.domain.RoomId

@Composable
fun GymClubScreen(viewModel: GameViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val popups by viewModel.popups.collectAsStateWithLifecycle()
    val offlineSummary by viewModel.offlineSummary.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Upgrades", "Bros", "Skills", "Prestige", "Stats")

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
                    .weight(0.36f)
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
                        onSelectBuyAmount = viewModel::setBuyAmount,
                        onUpgradeRoom = viewModel::upgradeRoom,
                        onBuyUpgrade = viewModel::buyUpgrade
                    )
                    1 -> GymBrosTab(
                        state = state,
                        onRecruit = viewModel::recruitGymBro,
                        onStarUp = viewModel::starUpGymBro
                    )
                    2 -> SkillsTab(
                        state = state,
                        onTriggerSkill = viewModel::triggerSkill
                    )
                    3 -> PrestigeTab(
                        state = state,
                        onPrestige = viewModel::prestige,
                        onBuyPerk = viewModel::buyFranchisePerk,
                        onPromoteWorld = viewModel::promoteWorld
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
    val chalk = state.resources[ResourceType.CHALK] ?: 0
    val plates = state.resources[ResourceType.PLATES] ?: 0
    val protein = state.resources[ResourceType.PROTEIN] ?: 0
    val shards = state.resources[ResourceType.TROPHY_SHARDS] ?: 0

    Surface(
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                        text = "$${totalRate.format()}/sec • ${state.clubTier.displayName}",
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
                    Text(
                        text = "PR Cards: ${state.prCards}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Chalk: $chalk  •  Plates: $plates  •  Protein: $protein  •  Shards: $shards",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RoomSwitcherStrip(
    state: GameState,
    onSelectRoom: (RoomId) -> Unit,
    onUnlockRoom: (RoomId) -> Unit
) {
    var showAllRooms by remember { mutableStateOf(false) }

    val unlockedRooms = GameConfig.rooms.filter { state.rooms[it.id]?.unlocked == true }
    val activeIdx = unlockedRooms.indexOfFirst { it.id == state.activeRoom }.coerceAtLeast(0)
    val nextLocked = GameConfig.rooms.firstOrNull { state.rooms[it.id]?.unlocked != true }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = {
                if (unlockedRooms.size > 1) {
                    val prev = unlockedRooms[(activeIdx - 1 + unlockedRooms.size) % unlockedRooms.size]
                    onSelectRoom(prev.id)
                }
            },
            enabled = unlockedRooms.size > 1,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text("<")
        }

        OutlinedButton(
            onClick = { showAllRooms = true },
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text("Rooms (${unlockedRooms.size}/${GameConfig.rooms.size})")
        }

        OutlinedButton(
            onClick = {
                if (unlockedRooms.size > 1) {
                    val next = unlockedRooms[(activeIdx + 1) % unlockedRooms.size]
                    onSelectRoom(next.id)
                }
            },
            enabled = unlockedRooms.size > 1,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(">")
        }

        if (nextLocked != null) {
            val canUnlock = state.cash >= nextLocked.unlockCost
            Button(
                onClick = { onUnlockRoom(nextLocked.id) },
                enabled = canUnlock,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Unlock ${nextLocked.name} ($${nextLocked.unlockCost.format()})",
                    maxLines = 1
                )
            }
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }
    }

    if (showAllRooms) {
        AlertDialog(
            onDismissRequest = { showAllRooms = false },
            title = { Text("Club Rooms (${unlockedRooms.size}/${GameConfig.rooms.size})") },
            text = {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.heightIn(max = 360.dp)
                ) {
                    items(GameConfig.rooms, key = { it.id }) { def ->
                        val roomState = state.rooms[def.id]
                        val unlocked = roomState?.unlocked == true
                        val selected = state.activeRoom == def.id
                        val canUnlock = !unlocked && state.cash >= def.unlockCost

                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (unlocked) "${def.name} (Lv.${roomState?.level ?: 1})" else def.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (unlocked) {
                                            "$${GameEngine.roomRatePerSec(state, def.id).format()}/s"
                                        } else {
                                            "Locked • $${def.unlockCost.format()}"
                                        },
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                if (unlocked) {
                                    TextButton(
                                        onClick = {
                                            onSelectRoom(def.id)
                                            showAllRooms = false
                                        },
                                        enabled = !selected
                                    ) {
                                        Text(if (selected) "Active" else "Go")
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            onUnlockRoom(def.id)
                                            showAllRooms = false
                                        },
                                        enabled = canUnlock
                                    ) {
                                        Text("Unlock")
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAllRooms = false }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun UpgradesTab(
    state: GameState,
    onSelectBuyAmount: (BuyAmount) -> Unit,
    onUpgradeRoom: (RoomId) -> Unit,
    onBuyUpgrade: (String) -> Unit
) {
    val activeDef = GameConfig.roomDef(state.activeRoom)
    val activeState = state.rooms[state.activeRoom]
    val level = activeState?.level ?: 1
    val roomPreview = GameEngine.previewRoomUpgrade(state, activeDef.id)
    val canUpgradeRoom = roomPreview.levelsBought > 0

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Buy:", style = MaterialTheme.typography.labelMedium)
                BuyAmount.entries.forEach { amount ->
                    FilterChip(
                        selected = state.buyAmount == amount,
                        onClick = { onSelectBuyAmount(amount) },
                        label = { Text(amount.label) }
                    )
                }
            }
        }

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
                        val delta = roomPreview.levelsBought.coerceAtLeast(1)
                        Text(
                            text = "Lv.$level → ${level + delta} (+$delta)",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onUpgradeRoom(activeDef.id) },
                        enabled = canUpgradeRoom
                    ) {
                        Text("$${roomPreview.totalCost.format()}")
                    }
                }
            }
        }

        items(GameConfig.upgrades, key = { it.id }) { upg ->
            val currentLvl = state.upgrades[upg.id] ?: 0
            val maxed = currentLvl >= upg.maxLevel
            val preview = GameEngine.previewUpgradePurchase(state, upg.id)
            val canBuy = !maxed && preview.levelsBought > 0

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
                        val text = when {
                            maxed -> "MAX"
                            preview.levelsBought > 1 -> "+${preview.levelsBought} ($${preview.totalCost.format()})"
                            else -> "$${preview.totalCost.format()}"
                        }
                        Text(text)
                    }
                }
            }
        }
    }
}

@Composable
private fun GymBrosTab(
    state: GameState,
    onRecruit: (String) -> Unit,
    onStarUp: (String) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        items(GameConfig.gymBros, key = { it.id }) { bro ->
            val roomUnlocked = state.rooms[bro.roomId]?.unlocked == true
            val recruited = state.rooms[bro.roomId]?.broRecruited == true
            val canRecruit = roomUnlocked && !recruited && state.cash >= bro.recruitCost
            val stars = state.broStars[bro.id] ?: 0
            val starCost = GameConfig.broStarCost(stars)
            val availableRes = state.resources[bro.starResource] ?: 0
            val canStarUp = recruited && availableRes >= starCost

            Card {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${bro.name} • ★$stars",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${GameConfig.roomDef(bro.roomId).name}: ${bro.speedMultiplier}x spd, ${bro.yieldMultiplier}x cash",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    if (!recruited) {
                        Button(
                            onClick = { onRecruit(bro.id) },
                            enabled = canRecruit
                        ) {
                            Text("$${bro.recruitCost.format()}")
                        }
                    } else {
                        Button(
                            onClick = { onStarUp(bro.id) },
                            enabled = canStarUp
                        ) {
                            Text("★+1 ($starCost ${bro.starResource.label})")
                        }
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
private fun PrestigeTab(
    state: GameState,
    onPrestige: () -> Unit,
    onBuyPerk: (String) -> Unit,
    onPromoteWorld: () -> Unit
) {
    val previewCards = GameEngine.prestigePreviewCards(state)
    val nextTier = state.clubTier.next()
    val canPromote = GameEngine.canPromoteWorld(state)

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Tier 1: Training Block Reset",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Reset rooms & upgrades to earn +$previewCards PR Cards (Run earned: $${state.runCashEarned.format()}).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onPrestige,
                        enabled = previewCards > 0
                    ) {
                        Text(if (previewCards > 0) "Prestige (+$previewCards PR Cards)" else "Earn $2.50 K this run")
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                )
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Tier 2: Club Tier (${state.clubTier.displayName} • ${state.clubTier.baseMultiplier.toInt()}x)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (nextTier != null) {
                        val gate = state.clubTier.promotionGateCash
                        val progress = (state.worldCashEarned.toDouble() / gate.toDouble()).toFloat().coerceIn(0f, 1f)
                        Text(
                            text = "Next: ${nextTier.displayName} (${nextTier.baseMultiplier.toInt()}x) • Reward: +${state.clubTier.trophyShardReward} Trophy Shards",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = onPromoteWorld,
                            enabled = canPromote
                        ) {
                            Text("Promote ($${state.worldCashEarned.format()} / $${gate.format()})")
                        }
                    } else {
                        Text("Max Club Tier Reached!", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        items(GameConfig.franchisePerks, key = { it.id }) { perk ->
            val currentLvl = state.franchisePerks[perk.id] ?: 0
            val maxed = currentLvl >= perk.maxLevel
            val cost = GameConfig.perkCardCost(perk, currentLvl)
            val canBuy = !maxed && state.prCards >= cost

            Card {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${perk.name} (Lv.$currentLvl)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = perk.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onBuyPerk(perk.id) },
                        enabled = canBuy
                    ) {
                        Text(if (maxed) "MAX" else "$cost Cards")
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
                    Text("Club Tier: ${state.clubTier.displayName} (${state.clubTier.baseMultiplier.toInt()}x)")
                    Text("Run Cash Earned: $${state.runCashEarned.format()}")
                    Text("World Cash Earned: $${state.worldCashEarned.format()}")
                    Text("Lifetime Cash Earned: $${state.totalCashEarned.format()}")
                    Text("Total Reps Logged: ${state.totalReps}")
                    Text("Club Multiplier: ${"%.2f".format(GameEngine.clubMultiplier(state))}x")
                    Text("Training Block Prestiges: ${state.prestigeCount} (PR Cards: ${state.prCards})")
                }
            }
        }
    }
}
