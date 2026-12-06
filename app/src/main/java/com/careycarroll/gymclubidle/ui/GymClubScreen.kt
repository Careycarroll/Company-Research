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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.careycarroll.gymclubidle.domain.BuyAmount
import com.careycarroll.gymclubidle.domain.GameConfig
import com.careycarroll.gymclubidle.domain.GameEngine
import com.careycarroll.gymclubidle.domain.GameState
import com.careycarroll.gymclubidle.domain.ZoneId
import kotlin.math.ceil

private enum class MenuSheet(val label: String, val icon: ImageVector) {
    UPGRADES("Upgrades", Icons.Default.Upgrade),
    BROS("Bros", Icons.Default.Group),
    MACHINES("Machines", Icons.Default.FitnessCenter),
    BOOSTS("Boosts", Icons.Default.Bolt),
    PRESTIGE("Prestige", Icons.Default.MilitaryTech),
    STATS("Stats", Icons.Default.Assessment)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GymClubScreen(viewModel: GameViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val popups by viewModel.popups.collectAsStateWithLifecycle()
    val offlineSummary by viewModel.offlineSummary.collectAsStateWithLifecycle()

    var activeSheet by remember { mutableStateOf<MenuSheet?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    Scaffold(
        bottomBar = {
            NavigationBar {
                MenuSheet.entries.forEach { sheet ->
                    NavigationBarItem(
                        selected = activeSheet == sheet,
                        onClick = { activeSheet = if (activeSheet == sheet) null else sheet },
                        icon = { Icon(sheet.icon, contentDescription = sheet.label) },
                        label = { Text(sheet.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        alwaysShowLabel = true
                    )
                }
            }
        }
    ) { innerPadding ->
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
                onTapStage = { xf, yf -> viewModel.tapActiveFloor(xf, yf) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )

            Spacer(modifier = Modifier.height(8.dp))

            FloorSwitcherBar(
                state = state,
                onSelectFloor = viewModel::selectFloor,
                onUnlockFloor = viewModel::unlockFloor
            )

            Spacer(modifier = Modifier.height(6.dp))

            QuickSkillStrip(
                state = state,
                onTriggerSkill = viewModel::triggerSkill
            )
        }
    }

    activeSheet?.let { sheet ->
        ModalBottomSheet(
            onDismissRequest = { activeSheet = null },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 260.dp, max = 460.dp)
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = sheet.label,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { activeSheet = null }) {
                        Text("Done")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                when (sheet) {
                    MenuSheet.UPGRADES -> UpgradesTab(
                        state = state,
                        onSelectBuyAmount = viewModel::setBuyAmount,
                        onUpgradeFloor = viewModel::upgradeFloor,
                        onBuyRunUpgrade = viewModel::buyRunUpgrade
                    )
                    MenuSheet.BROS -> GymBrosTab(
                        state = state,
                        onRecruit = viewModel::recruitGymBro,
                        onStarUp = viewModel::starUpGymBro
                    )
                    MenuSheet.MACHINES -> MachinesTab(
                        state = state,
                        onAttackMachine = viewModel::attackMachine
                    )
                    MenuSheet.BOOSTS -> BoostsTab(
                        state = state,
                        onTriggerSkill = viewModel::triggerSkill,
                        onUseSupplement = viewModel::useSupplement
                    )
                    MenuSheet.PRESTIGE -> PrestigeTab(
                        state = state,
                        onPrestige = viewModel::prestige,
                        onBuyPersistent = viewModel::buyPersistentUpgrade,
                        onPromoteWorld = viewModel::promoteWorld
                    )
                    MenuSheet.STATS -> StatsTab(state = state)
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
    val activeDef = GameConfig.floorDef(state.activeFloorId)
    val primaryAmt = (state.zoneCurrencies[activeDef.primaryZone] ?: 0.0).toInt()
    val secondaryLine = activeDef.secondaryZone?.let { sec ->
        " • ${sec.currencyName}: ${(state.zoneCurrencies[sec] ?: 0.0).toInt()}"
    } ?: ""

    Surface(
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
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
                    text = "STR: ${state.strength} • Shards: ${state.trophyShards}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = "${activeDef.primaryZone.currencyName}: $primaryAmt$secondaryLine",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun QuickSkillStrip(
    state: GameState,
    onTriggerSkill: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        GameConfig.skills.forEach { skill ->
            val s = state.skills[skill.id]
            val activeSec = s?.activeRemainingSec ?: 0.0
            val cdSec = s?.cooldownRemainingSec ?: 0.0
            val ready = activeSec <= 0.0 && cdSec <= 0.0
            val shortName = when (skill.id) {
                "pre_workout" -> "Surge"
                "pr_hype" -> "PR Hype"
                else -> "Drop Set"
            }
            val label = when {
                activeSec > 0.0 -> "$shortName ${activeSec.toInt()}s"
                cdSec > 0.0 -> "$shortName ${cdSec.toInt()}s"
                else -> shortName
            }
            FilledTonalButton(
                onClick = { onTriggerSkill(skill.id) },
                enabled = ready,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
            ) {
                Text(label, maxLines = 1, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun FloorSwitcherBar(
    state: GameState,
    onSelectFloor: (Int) -> Unit,
    onUnlockFloor: (Int) -> Unit
) {
    var showAllFloors by remember { mutableStateOf(false) }

    val unlockedFloors = GameConfig.floors.filter { state.floors[it.id]?.unlocked == true }
    val activeIdx = unlockedFloors.indexOfFirst { it.id == state.activeFloorId }.coerceAtLeast(0)
    val nextLocked = GameConfig.floors.firstOrNull { state.floors[it.id]?.unlocked != true }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = {
                if (unlockedFloors.size > 1) {
                    val prev = unlockedFloors[(activeIdx - 1 + unlockedFloors.size) % unlockedFloors.size]
                    onSelectFloor(prev.id)
                }
            },
            enabled = unlockedFloors.size > 1,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text("<")
        }

        OutlinedButton(
            onClick = { showAllFloors = true },
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text("Floors (${unlockedFloors.size}/${GameConfig.floors.size})")
        }

        OutlinedButton(
            onClick = {
                if (unlockedFloors.size > 1) {
                    val next = unlockedFloors[(activeIdx + 1) % unlockedFloors.size]
                    onSelectFloor(next.id)
                }
            },
            enabled = unlockedFloors.size > 1,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(">")
        }

        if (nextLocked != null) {
            val canUnlock = state.cash >= nextLocked.unlockCost
            Button(
                onClick = { onUnlockFloor(nextLocked.id) },
                enabled = canUnlock,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Unlock ${nextLocked.name} ($${nextLocked.unlockCost.format()})",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }
    }

    if (showAllFloors) {
        AlertDialog(
            onDismissRequest = { showAllFloors = false },
            title = { Text("Zones & Floors (${unlockedFloors.size}/${GameConfig.floors.size})") },
            text = {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.heightIn(max = 380.dp)
                ) {
                    items(GameConfig.floors, key = { it.id }) { def ->
                        val floorState = state.floors[def.id]
                        val unlocked = floorState?.unlocked == true
                        val selected = state.activeFloorId == def.id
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
                                        text = "${def.zoneId.displayName}: ${def.name}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (unlocked) {
                                            "Lv.${floorState?.level ?: 1} • $${GameEngine.floorRatePerSec(state, def.id).format()}/s"
                                        } else {
                                            "Locked • $${def.unlockCost.format()}"
                                        },
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                if (unlocked) {
                                    TextButton(
                                        onClick = {
                                            onSelectFloor(def.id)
                                            showAllFloors = false
                                        },
                                        enabled = !selected
                                    ) {
                                        Text(if (selected) "Active" else "Go")
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            onUnlockFloor(def.id)
                                            showAllFloors = false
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
                TextButton(onClick = { showAllFloors = false }) {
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
    onUpgradeFloor: (Int) -> Unit,
    onBuyRunUpgrade: (String) -> Unit
) {
    val activeDef = GameConfig.floorDef(state.activeFloorId)
    val activeState = state.floors[state.activeFloorId]
    val level = activeState?.level ?: 1
    val floorPreview = GameEngine.previewFloorUpgrade(state, activeDef.id)
    val canUpgradeFloor = floorPreview.levelsBought > 0

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Floor Buy:", style = MaterialTheme.typography.labelMedium)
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
                        val delta = floorPreview.levelsBought.coerceAtLeast(1)
                        Text(
                            text = "Lv.$level → ${level + delta} (+$delta)",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onUpgradeFloor(activeDef.id) },
                        enabled = canUpgradeFloor
                    ) {
                        Text("$${floorPreview.totalCost.format()}")
                    }
                }
            }
        }

        item {
            Text(
                text = "Run Universal Upgrades (Zone Currencies)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }

        items(GameConfig.runUpgrades, key = { it.id }) { upg ->
            val currentLvl = state.runUpgrades[upg.id] ?: 0
            val maxed = currentLvl >= upg.maxLevel
            val cost = ceil(GameConfig.runUpgradeCost(upg, currentLvl)).toInt()
            val available = (state.zoneCurrencies[upg.costZone] ?: 0.0).toInt()
            val canBuy = !maxed && available >= cost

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
                            text = "${upg.description} • Have $available ${upg.costZone.currencyName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onBuyRunUpgrade(upg.id) },
                        enabled = canBuy
                    ) {
                        Text(if (maxed) "MAX" else "$cost ${upg.costZone.currencyName}")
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
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        items(GameConfig.gymBros, key = { it.id }) { bro ->
            val zoneUnlocked = GameConfig.floors.any { it.zoneId == bro.zoneId && state.floors[it.id]?.unlocked == true }
            val recruited = bro.id in state.recruitedBros
            val canRecruit = zoneUnlocked && !recruited && state.cash >= bro.recruitCost
            val stars = state.broStars[bro.id] ?: 0
            val starCost = GameConfig.broStarCost(stars)
            val canStarUp = recruited && state.strength >= starCost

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
                            text = "${bro.zoneId.displayName}: ${bro.speedMultiplier}x spd, ${bro.yieldMultiplier}x cash",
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
                            Text("★+1 ($starCost STR)")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BoostsTab(
    state: GameState,
    onTriggerSkill: (String) -> Unit,
    onUseSupplement: (String) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Text(
                text = "Active Skills",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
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

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Supplements (Temp Consumable Boosts)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
        items(GameConfig.supplements, key = { it.id }) { supp ->
            val count = state.supplements[supp.id] ?: 0
            val activeSec = state.activeSupplements[supp.id] ?: 0.0

            Card {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${supp.name} (x$count)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (activeSec > 0.0) "${supp.description} • ${activeSec.toInt()}s left" else supp.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onUseSupplement(supp.id) },
                        enabled = count > 0
                    ) {
                        Text("Use")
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
    onBuyPersistent: (String) -> Unit,
    onPromoteWorld: () -> Unit
) {
    val previewStr = GameEngine.prestigePreviewStrength(state)
    val nextTier = state.clubTier.next()
    val canPromote = GameEngine.canPromoteWorld(state)

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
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
                        text = "Reset floors & run upgrades for +$previewStr Strength (Run: $${state.runCashEarned.format()}).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onPrestige,
                        enabled = previewStr > 0
                    ) {
                        Text(if (previewStr > 0) "Prestige (+$previewStr STR)" else "Earn $2.50 K this run")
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
                        val highest = GameEngine.highestFloorUnlocked(state) + 1
                        val totalFloors = GameConfig.floors.size
                        Text(
                            text = "Next: ${nextTier.displayName} (${nextTier.baseMultiplier.toInt()}x) • +${state.clubTier.trophyShardReward} Shards",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Gate: Floor $highest/$totalFloors & $${state.worldCashEarned.format()} / $${gate.format()}",
                            style = MaterialTheme.typography.labelSmall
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
                            Text("Promote to ${nextTier.displayName}")
                        }
                    } else {
                        Text("Max Club Tier Reached!", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item {
            Text(
                text = "Persistent Universal Upgrades (STR: ${state.strength})",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }

        items(GameConfig.persistentUpgrades, key = { it.id }) { perk ->
            val currentLvl = state.persistentUpgrades[perk.id] ?: 0
            val maxed = currentLvl >= perk.maxLevel
            val cost = GameConfig.persistentCost(perk, currentLvl)
            val canBuy = !maxed && state.strength >= cost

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
                        onClick = { onBuyPersistent(perk.id) },
                        enabled = canBuy
                    ) {
                        Text(if (maxed) "MAX" else "$cost STR")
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
        contentPadding = PaddingValues(bottom = 24.dp)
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
                    Text("Prestiges: ${state.prestigeCount} • Strength: ${state.strength} • Shards: ${state.trophyShards}")
                }
            }
        }
        item {
            Card {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Zone Currencies",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    ZoneId.entries.forEach { zone ->
                        val amt = (state.zoneCurrencies[zone] ?: 0.0).toInt()
                        if (amt > 0) {
                            Text("${zone.displayName} (${zone.currencyName}): $amt")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MachinesTab(
    state: GameState,
    onAttackMachine: () -> Unit
) {
    val activeMachine = GameConfig.machineDef(state.machineRank)
    val tapDamage = GameEngine.machineRawTapDamage(state)
    val dps = GameEngine.machineDps(state)

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            if (activeMachine != null) {
                val progress = (state.machineLoadRemaining.toDouble() / activeMachine.maxLoad.toDouble())
                    .toFloat().coerceIn(0f, 1f)
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Machine #${activeMachine.rank + 1}: ${activeMachine.name} (${activeMachine.subtitle})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Reward: ${activeMachine.rewardLabel} + ${activeMachine.shardReward} Shards",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Load: ${state.machineLoadRemaining.format()} / ${activeMachine.maxLoad.format()} • Armor: ${activeMachine.armor.format()}",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            text = "Tap Force: ${tapDamage.format()} • Bro DPS: ${dps.format()}/s",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = onAttackMachine,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Lift / Strike Machine!")
                        }
                    }
                }
            } else {
                Card {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "All Machines Cleared!",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text("You conquered every machine in the club!")
                    }
                }
            }
        }

        val cleared = GameConfig.machines.filter { it.rank < state.machineRank }
        if (cleared.isNotEmpty()) {
            item {
                Text(
                    text = "Cleared Machines (Permanent Buffs)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            items(cleared, key = { it.rank }) { machine ->
                Card {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "#${machine.rank + 1} ${machine.name}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = machine.rewardLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
