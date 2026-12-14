package me.ammar.flick.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Screenshot
import androidx.compose.material.icons.outlined.Swipe
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.ammar.flick.engine.SyncState
import me.ammar.flick.model.PluginEntry
import me.ammar.flick.model.TriggerModel
import me.ammar.flick.shortcuts.FlickActionCatalog
import me.ammar.flick.shortcuts.ShortcutPublisher
import me.ammar.flick.ui.components.ActionTile
import me.ammar.flick.ui.components.DockActionButton
import me.ammar.flick.ui.components.DockItem
import me.ammar.flick.ui.components.FloatingDock
import me.ammar.flick.ui.components.GroupedCard
import me.ammar.flick.ui.components.HeroStatusCard
import me.ammar.flick.ui.components.SectionHeader
import me.ammar.flick.ui.components.SquircleIconBadge
import me.ammar.flick.ui.components.StatusPill
import me.ammar.flick.ui.components.WaveSlider
import me.ammar.flick.ui.theme.AppSize
import me.ammar.flick.ui.theme.FlickShapes
import me.ammar.flick.ui.theme.FlickTheme
import me.ammar.flick.ui.theme.GroupPosition
import me.ammar.flick.ui.theme.RelaySpacing
import me.ammar.flick.ui.theme.SignalAmber
import me.ammar.flick.ui.theme.SignalGreen
import me.ammar.flick.ui.theme.SignalRed
import me.ammar.flick.ui.theme.WordmarkStyle

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FlickTheme {
                MainScreen(viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshStatus()
        // Foreground is the safe moment to (re)publish launcher shortcuts without hitting
        // the background rate limit. No-op when the action list has not changed.
        ShortcutPublisher.refresh()
    }
}

@Composable
fun MainScreen(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableStateOf(0) }
    var editingTrigger by remember { mutableStateOf<TriggerModel?>(null) }
    var isAddingNewTrigger by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refreshStatus()
    }

    val dockItems = remember {
        listOf(
            DockItem("Home", Icons.Outlined.Bolt),
            DockItem("Zones", Icons.Outlined.Swipe),
            DockItem("Plugins", Icons.Outlined.Extension)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.systemBars)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            BrandBar(
                onRefresh = {
                    viewModel.refreshStatus()
                    ShortcutPublisher.refresh(force = true)
                }
            )

            AnimatedContent(
                targetState = selectedTab,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    (fadeIn(tween(220)) + scaleIn(initialScale = 0.96f)) togetherWith
                        (fadeOut(tween(140)) + scaleOut(targetScale = 1.02f))
                },
                label = "tabContent"
            ) { tab ->
                when (tab) {
                    0 -> DashboardTab(
                        state = state,
                        viewModel = viewModel,
                        onNavigateToZones = { selectedTab = 1 }
                    )

                    1 -> ZonesTab(
                        state = state,
                        onEdit = { editingTrigger = it },
                        onDelete = { viewModel.deleteTrigger(it.id) },
                        onAddNew = { isAddingNewTrigger = true },
                        onTest = { viewModel.testTrigger(it) },
                        onUpdatePullDistance = { viewModel.setPullDistanceDp(it) },
                        onUpdateHoldDuration = { viewModel.setHoldDurationMs(it) }
                    )

                    else -> PluginsTab(state = state, viewModel = viewModel)
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = RelaySpacing.l, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RelaySpacing.s)
        ) {
            FloatingDock(
                items = dockItems,
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
                modifier = Modifier.weight(1f)
            )
            DockActionButton(
                icon = when (selectedTab) {
                    0 -> Icons.Outlined.Screenshot
                    1 -> Icons.Outlined.Add
                    else -> Icons.Outlined.Refresh
                },
                contentDescription = when (selectedTab) {
                    0 -> "Test snip"
                    1 -> "Add zone"
                    else -> "Sync repository"
                },
                onClick = {
                    when (selectedTab) {
                        0 -> viewModel.testScreenshotWorkflow()
                        1 -> isAddingNewTrigger = true
                        else -> viewModel.syncRepo()
                    }
                }
            )
        }
    }

    if (editingTrigger != null || isAddingNewTrigger) {
        val triggerToEdit = editingTrigger ?: TriggerModel(
            id = "trigger-${System.currentTimeMillis() % 10000}",
            edge = "right",
            gesture = "swipe-hold",
            fromPct = 25,
            toPct = 65,
            thicknessPx = 28,
            script = state.installedPlugins.firstOrNull()?.id ?: "abdm-add-download"
        )

        TriggerEditorSheet(
            trigger = triggerToEdit,
            availablePlugins = state.installedPlugins,
            isNew = isAddingNewTrigger,
            onDismiss = {
                editingTrigger = null
                isAddingNewTrigger = false
            },
            onSave = { updated ->
                viewModel.addOrUpdateTrigger(updated)
                editingTrigger = null
                isAddingNewTrigger = false
            }
        )
    }
}

@Composable
private fun BrandBar(onRefresh: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = RelaySpacing.l, end = RelaySpacing.s, top = 10.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Flick",
                style = WordmarkStyle,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Edge gestures and extension host",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onRefresh) {
            Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = "Refresh status",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DashboardTab(
    state: MainUiState,
    viewModel: MainViewModel,
    onNavigateToZones: () -> Unit
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = RelaySpacing.l, end = RelaySpacing.l, top = 8.dp, bottom = 132.dp)
    ) {
        item {
            HeroStatusCard(
                enabled = state.isServiceMasterEnabled,
                accessibilityActive = state.isAccessibilityActive,
                zoneCount = state.triggers.size,
                pluginCount = state.installedPlugins.size,
                onToggle = { viewModel.toggleServiceMasterEnabled(it) }
            )

            Spacer(modifier = Modifier.height(RelaySpacing.xl))
            SectionHeader("Access and privileges")

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                StatusRow(
                    position = GroupPosition.First,
                    icon = Icons.Outlined.TouchApp,
                    polygon = MaterialShapes.Cookie9Sided,
                    title = "Accessibility service",
                    subtitle = if (state.isAccessibilityActive) "Monitoring every edge gesture zone" else "Tap to grant accessibility access",
                    pillLabel = if (state.isAccessibilityActive) "Granted" else "Disabled",
                    pillColor = if (state.isAccessibilityActive) SignalGreen else SignalRed,
                    accent = MaterialTheme.colorScheme.secondaryContainer,
                    accentContent = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = {
                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    }
                )

                StatusRow(
                    position = GroupPosition.Middle,
                    icon = Icons.Outlined.Terminal,
                    polygon = MaterialShapes.Pentagon,
                    title = "Shizuku shell",
                    subtitle = when {
                        state.hasShizukuPermission -> "Privileged shell ready for extensions"
                        state.isShizukuAvailable -> "Tap to authorize shell access"
                        else -> "Shizuku is not running"
                    },
                    pillLabel = when {
                        state.hasShizukuPermission -> "Authorized"
                        state.isShizukuAvailable -> "Request"
                        else -> "Offline"
                    },
                    pillColor = when {
                        state.hasShizukuPermission -> SignalGreen
                        state.isShizukuAvailable -> SignalAmber
                        else -> SignalRed
                    },
                    accent = MaterialTheme.colorScheme.tertiaryContainer,
                    accentContent = MaterialTheme.colorScheme.onTertiaryContainer,
                    onClick = {
                        if (state.isShizukuAvailable && !state.hasShizukuPermission) {
                            viewModel.requestShizukuPermission()
                        }
                    }
                )

                StatusRow(
                    position = GroupPosition.Last,
                    icon = Icons.Outlined.BatteryChargingFull,
                    polygon = MaterialShapes.Cookie12Sided,
                    title = "Battery exemption",
                    subtitle = if (state.isBatteryOptimizedIgnored) "Protected against Android LMK" else "Tap to exempt from battery restrictions",
                    pillLabel = if (state.isBatteryOptimizedIgnored) "Exempt" else "Standard",
                    pillColor = if (state.isBatteryOptimizedIgnored) SignalGreen else SignalAmber,
                    accent = MaterialTheme.colorScheme.primaryContainer,
                    accentContent = MaterialTheme.colorScheme.onPrimaryContainer,
                    onClick = {
                        if (!state.isBatteryOptimizedIgnored) {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                    Uri.parse("package:${context.packageName}")
                                )
                            )
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(RelaySpacing.xl))
            SectionHeader("Quick actions")

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionTile(
                    title = "Snip test",
                    subtitle = "Capture the screen in memory",
                    imageVector = Icons.Outlined.Screenshot,
                    onClick = { viewModel.testScreenshotWorkflow() },
                    modifier = Modifier.weight(1f),
                    polygon = MaterialShapes.Cookie4Sided
                )
                ActionTile(
                    title = "Zone editor",
                    subtitle = "${state.triggers.size} zones configured",
                    imageVector = Icons.Outlined.Swipe,
                    onClick = onNavigateToZones,
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    badgeColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    badgeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    polygon = MaterialShapes.Clover4Leaf
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            val shortcutCount = FlickActionCatalog.all(state.installedPlugins).size
            ActionTile(
                title = "System shortcuts",
                subtitle = "$shortcutCount actions exposed to launchers and panels",
                imageVector = Icons.Outlined.Extension,
                onClick = {
                    ShortcutPublisher.refresh(force = true)
                    Toast.makeText(context, "$shortcutCount shortcuts refreshed", Toast.LENGTH_SHORT).show()
                },
                horizontal = true,
                polygon = MaterialShapes.Pentagon
            )

            Spacer(modifier = Modifier.height(RelaySpacing.xl))
            SectionHeader("Snip timing")
            SnipTimingCard(state = state, onCommit = { viewModel.setCaptureDelayMs(it) })

            Spacer(modifier = Modifier.height(RelaySpacing.xl))
            SectionHeader("Recent dispatch")
            DispatchLog(state)
            Spacer(modifier = Modifier.height(RelaySpacing.xxl))
        }
    }
}

@Composable
private fun StatusRow(
    position: GroupPosition,
    icon: ImageVector,
    polygon: RoundedPolygon,
    title: String,
    subtitle: String,
    pillLabel: String,
    pillColor: Color,
    accent: Color,
    accentContent: Color,
    onClick: () -> Unit
) {
    GroupedCard(position = position, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SquircleIconBadge(
                imageVector = icon,
                contentDescription = null,
                containerColor = accent,
                contentColor = accentContent,
                polygon = polygon
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(label = pillLabel, dotColor = pillColor)
        }
    }
}

@Composable
private fun SnipTimingCard(state: MainUiState, onCommit: (Int) -> Unit) {
    var delayValue by remember(state.captureDelayMs) {
        mutableFloatStateOf(state.captureDelayMs.toFloat())
    }

    GroupedCard(position = GroupPosition.Single) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Panel close delay",
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${delayValue.toInt()} ms",
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "How long the shutter waits so a launcher panel can finish closing.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(RelaySpacing.xs))
            WaveSlider(
                value = delayValue,
                onValueChange = { delayValue = it },
                valueRange = 0f..1200f,
                onValueChangeFinished = { onCommit(delayValue.toInt()) }
            )
            Text(
                text = "Zero is instant, which keeps the notification shade in the frame. Raise it only if a panel app keeps ending up in the snip.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DispatchLog(state: MainUiState) {
    if (state.recentLogs.isEmpty()) {
        GroupedCard(position = GroupPosition.Single) {
            Text(
                text = "No gestures fired yet. Swipe inward from a configured zone to trigger an action.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val logs = state.recentLogs.take(5)
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        logs.forEachIndexed { index, log ->
            val position = when {
                logs.size == 1 -> GroupPosition.Single
                index == 0 -> GroupPosition.First
                index == logs.size - 1 -> GroupPosition.Last
                else -> GroupPosition.Middle
            }
            GroupedCard(position = position) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SquircleIconBadge(
                        imageVector = Icons.Outlined.Bolt,
                        contentDescription = null,
                        size = AppSize.BadgeSmall,
                        iconSize = AppSize.IconSmall,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.primary,
                        polygon = MaterialShapes.Cookie6Sided
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${log.edge.uppercase()} edge, ${log.gesture}",
                            style = MaterialTheme.typography.titleSmallEmphasized,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${log.script}: ${log.outcome}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ZonesTab(
    state: MainUiState,
    onEdit: (TriggerModel) -> Unit,
    onDelete: (TriggerModel) -> Unit,
    onAddNew: () -> Unit,
    onTest: (TriggerModel) -> Unit,
    onUpdatePullDistance: (Int) -> Unit,
    onUpdateHoldDuration: (Long) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = RelaySpacing.l, end = RelaySpacing.l, top = 8.dp, bottom = 132.dp)
    ) {
        item {
            SectionHeader("Zone map")
            DeviceSchematicCard(triggers = state.triggers)

            Spacer(modifier = Modifier.height(RelaySpacing.xl))
            SectionHeader("Reach and timing")
            ReachCard(
                pullDistanceDp = state.pullDistanceDp,
                holdDurationMs = state.holdDurationMs,
                onUpdatePullDistance = onUpdatePullDistance,
                onUpdateHoldDuration = onUpdateHoldDuration
            )

            Spacer(modifier = Modifier.height(RelaySpacing.xl))
            SectionHeader("Active zones") {
                TextButton(onClick = onAddNew) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add zone", style = MaterialTheme.typography.labelLargeEmphasized)
                }
            }

            if (state.triggers.isEmpty()) {
                GroupedCard(position = GroupPosition.Single) {
                    Text(
                        text = "No trigger zones configured. Add one to bind an edge gesture to an extension.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    state.triggers.forEachIndexed { index, trigger ->
                        val position = when {
                            state.triggers.size == 1 -> GroupPosition.Single
                            index == 0 -> GroupPosition.First
                            index == state.triggers.size - 1 -> GroupPosition.Last
                            else -> GroupPosition.Middle
                        }
                        TriggerRow(
                            trigger = trigger,
                            position = position,
                            onEdit = { onEdit(trigger) },
                            onDelete = { onDelete(trigger) },
                            onTest = { onTest(trigger) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(RelaySpacing.xl))
            GroupedCard(position = GroupPosition.Single) {
                Text(
                    text = "Zones stay invisible outside this app. Only a deliberate inward pull fires, so short stationary touches never collide with system back gestures.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(RelaySpacing.xxl))
        }
    }
}

@Composable
private fun ReachCard(
    pullDistanceDp: Int,
    holdDurationMs: Long,
    onUpdatePullDistance: (Int) -> Unit,
    onUpdateHoldDuration: (Long) -> Unit
) {
    var distance by remember(pullDistanceDp) { mutableFloatStateOf(pullDistanceDp.toFloat()) }
    var hold by remember(holdDurationMs) { mutableFloatStateOf(holdDurationMs.toFloat()) }

    GroupedCard(position = GroupPosition.Single) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Inward reach",
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${distance.toInt()} dp",
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = "How far into the screen the finger travels. Lower values suit tablets.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            WaveSlider(
                value = distance,
                onValueChange = { distance = it },
                valueRange = 18f..80f,
                onValueChangeFinished = { onUpdatePullDistance(distance.toInt()) }
            )

            Spacer(modifier = Modifier.height(RelaySpacing.xs))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Hold delay",
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${hold.toInt()} ms",
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = "How long the gesture is held after the inward pull before it commits.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            WaveSlider(
                value = hold,
                onValueChange = { hold = it },
                valueRange = 300f..2000f,
                onValueChangeFinished = { onUpdateHoldDuration(hold.toLong()) }
            )
        }
    }
}

@Composable
private fun DeviceSchematicCard(triggers: List<TriggerModel>) {
    val surface = MaterialTheme.colorScheme.surfaceContainer
    val screen = MaterialTheme.colorScheme.surfaceContainerLowest
    val outline = MaterialTheme.colorScheme.outlineVariant
    val accentPrimary = MaterialTheme.colorScheme.primary
    val accentTertiary = MaterialTheme.colorScheme.tertiary

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = FlickShapes.Device,
        color = surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(244.dp)
                .padding(18.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val phoneWidth = 148.dp.toPx()
                val phoneHeight = 208.dp.toPx()
                val left = (size.width - phoneWidth) / 2f
                val top = (size.height - phoneHeight) / 2f
                val corner = CornerRadius(26.dp.toPx())

                drawRoundRect(
                    color = screen,
                    topLeft = Offset(left, top),
                    size = Size(phoneWidth, phoneHeight),
                    cornerRadius = corner
                )
                drawRoundRect(
                    color = outline,
                    topLeft = Offset(left, top),
                    size = Size(phoneWidth, phoneHeight),
                    cornerRadius = corner,
                    style = Stroke(width = 1.5.dp.toPx())
                )

                val bar = 7.dp.toPx()
                triggers.forEachIndexed { index, trigger ->
                    val from = (trigger.fromPct / 100f).coerceIn(0f, 1f)
                    val to = (trigger.toPct / 100f).coerceIn(0f, 1f)
                    val span = (to - from).coerceAtLeast(0.04f)
                    val color = if (index % 2 == 0) accentPrimary else accentTertiary
                    when (trigger.edge.lowercase()) {
                        "right" -> drawRoundRect(
                            color = color,
                            topLeft = Offset(left + phoneWidth - bar, top + phoneHeight * from),
                            size = Size(bar, phoneHeight * span),
                            cornerRadius = CornerRadius(bar / 2f)
                        )

                        "left" -> drawRoundRect(
                            color = color,
                            topLeft = Offset(left, top + phoneHeight * from),
                            size = Size(bar, phoneHeight * span),
                            cornerRadius = CornerRadius(bar / 2f)
                        )

                        "bottom" -> drawRoundRect(
                            color = color,
                            topLeft = Offset(left + phoneWidth * from, top + phoneHeight - bar),
                            size = Size(phoneWidth * span, bar),
                            cornerRadius = CornerRadius(bar / 2f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TriggerRow(
    trigger: TriggerModel,
    position: GroupPosition,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTest: () -> Unit
) {
    GroupedCard(position = position) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SquircleIconBadge(
                imageVector = Icons.Outlined.Swipe,
                contentDescription = null,
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                polygon = MaterialShapes.Gem
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${trigger.edge.replaceFirstChar { it.uppercase() }} edge, ${trigger.fromPct} to ${trigger.toPct} percent",
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${trigger.gesture} to ${trigger.script}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Touch band ${trigger.thicknessPx} dp",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = onTest,
                shapes = ButtonDefaults.shapes(shape = FlickShapes.Pill, pressedShape = FlickShapes.ExtraSmall),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Test", style = MaterialTheme.typography.labelLargeEmphasized)
            }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Edit zone",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "Delete zone",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun PluginsTab(state: MainUiState, viewModel: MainViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = RelaySpacing.l, end = RelaySpacing.l, top = 8.dp, bottom = 132.dp)
    ) {
        item {
            SectionHeader("Local repository")
            GroupedCard(position = GroupPosition.Single) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SquircleIconBadge(
                        imageVector = Icons.Outlined.Code,
                        contentDescription = null,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        polygon = MaterialShapes.Arch
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "127.0.0.1:8090",
                            style = MaterialTheme.typography.titleMediumEmphasized
                        )
                        Text(
                            text = "Served by scripts/serve-repo.sh",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    when (state.syncState) {
                        is SyncState.Syncing -> LoadingIndicator(
                            modifier = Modifier.size(28.dp),
                            color = MaterialTheme.colorScheme.primary
                        )

                        is SyncState.Success -> StatusPill(label = "Synced", dotColor = SignalGreen)
                        is SyncState.Error -> StatusPill(label = "Failed", dotColor = SignalRed)
                        SyncState.Idle -> StatusPill(label = "Ready", dotColor = SignalGreen)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = { viewModel.syncRepo() },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shapes = ButtonDefaults.shapes(shape = FlickShapes.Pill, pressedShape = FlickShapes.ExtraSmall)
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sync repository", style = MaterialTheme.typography.labelLargeEmphasized)
                }
            }

            Spacer(modifier = Modifier.height(RelaySpacing.xl))
            SectionHeader("Installed extensions")

            if (state.installedPlugins.isEmpty()) {
                GroupedCard(position = GroupPosition.Single) {
                    Text(
                        text = "No extensions installed yet. Sync the repository to pull the JavaScript plugins from localhost.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    state.installedPlugins.forEachIndexed { index, plugin ->
                        val position = when {
                            state.installedPlugins.size == 1 -> GroupPosition.Single
                            index == 0 -> GroupPosition.First
                            index == state.installedPlugins.size - 1 -> GroupPosition.Last
                            else -> GroupPosition.Middle
                        }
                        PluginRow(plugin = plugin, position = position)
                    }
                }
            }

            Spacer(modifier = Modifier.height(RelaySpacing.xl))

            GroupedCard(position = GroupPosition.Single) {
                Text(
                    text = "Drop any plugin into repo/extensions/ and sync it. It appears in the zone editor as soon as the hash verifies.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(RelaySpacing.xxl))
        }
    }
}

@Composable
private fun PluginRow(plugin: PluginEntry, position: GroupPosition) {
    GroupedCard(position = position) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SquircleIconBadge(
                imageVector = Icons.Outlined.Extension,
                contentDescription = null,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                polygon = MaterialShapes.Clover8Leaf
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = plugin.name,
                    style = MaterialTheme.typography.titleMediumEmphasized
                )
                Text(
                    text = "v${plugin.version}, api ${plugin.api}, ${plugin.id}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(label = "Verified", dotColor = SignalGreen)
        }
    }
}

@Composable
private fun TriggerEditorSheet(
    trigger: TriggerModel,
    availablePlugins: List<PluginEntry>,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (TriggerModel) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = FlickShapes.SheetTop,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        TriggerEditorContent(
            trigger = trigger,
            availablePlugins = availablePlugins,
            isNew = isNew,
            onDismiss = onDismiss,
            onSave = onSave
        )
    }
}

@Composable
private fun TriggerEditorContent(
    trigger: TriggerModel,
    availablePlugins: List<PluginEntry>,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (TriggerModel) -> Unit
) {
    var edge by remember { mutableStateOf(trigger.edge) }
    var gesture by remember { mutableStateOf(trigger.gesture) }
    var script by remember { mutableStateOf(trigger.script) }
    var fromPct by remember { mutableFloatStateOf(trigger.fromPct.toFloat()) }
    var toPct by remember { mutableFloatStateOf(trigger.toPct.toFloat()) }
    var thickness by remember { mutableFloatStateOf(trigger.thicknessPx.toFloat()) }

    val edges = listOf("right", "left", "bottom")
    val gestures = listOf("swipe-hold", "swipe-in", "swipe-up")
    val actionOptions = remember(availablePlugins) {
        val base = mutableListOf("abdm-add-download", "snip-to-clipboard", "ask-lastchat", "floating-toolbox")
        availablePlugins.forEach { plugin ->
            if (!base.contains(plugin.id)) base.add(plugin.id)
        }
        base
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(start = RelaySpacing.xl, end = RelaySpacing.xl, bottom = 28.dp)
    ) {
        Text(
            text = if (isNew) "New trigger zone" else "Edit trigger zone",
            style = MaterialTheme.typography.headlineSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Bind one edge gesture to one extension.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(RelaySpacing.l))

        Text("Screen edge", style = MaterialTheme.typography.labelLargeEmphasized)
        Spacer(modifier = Modifier.height(RelaySpacing.xs))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            edges.forEachIndexed { index, value ->
                SegmentedButton(
                    selected = edge == value,
                    onClick = { edge = value },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = edges.size)
                ) {
                    Text(
                        text = value.replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(RelaySpacing.l))

        Text("Gesture", style = MaterialTheme.typography.labelLargeEmphasized)
        Spacer(modifier = Modifier.height(RelaySpacing.xs))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            gestures.forEachIndexed { index, value ->
                val label = when (value) {
                    "swipe-hold" -> "Swipe hold"
                    "swipe-in" -> "Swipe in"
                    else -> "Swipe up"
                }
                SegmentedButton(
                    selected = gesture == value,
                    onClick = { gesture = value },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = gestures.size)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(RelaySpacing.l))

        Text("Extension", style = MaterialTheme.typography.labelLargeEmphasized)
        Spacer(modifier = Modifier.height(RelaySpacing.xs))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            actionOptions.forEach { action ->
                val selected = script == action
                Surface(
                    onClick = { script = action },
                    modifier = Modifier.fillMaxWidth(),
                    shape = FlickShapes.Small,
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = actionLabel(action),
                            style = if (selected) MaterialTheme.typography.titleSmallEmphasized else MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f)
                        )
                        if (selected) {
                            StatusPill(
                                label = "Selected",
                                dotColor = SignalGreen,
                                containerColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f),
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(RelaySpacing.l))

        SliderField(
            label = "Start position",
            valueText = "${fromPct.toInt()} percent",
            value = fromPct,
            valueRange = 0f..90f,
            onValueChange = { fromPct = minOf(it, toPct - 10f) },
            onFinished = {}
        )
        SliderField(
            label = "End position",
            valueText = "${toPct.toInt()} percent",
            value = toPct,
            valueRange = 10f..100f,
            onValueChange = { toPct = maxOf(it, fromPct + 10f) },
            onFinished = {}
        )
        SliderField(
            label = "Touch band thickness",
            valueText = "${thickness.toInt()} dp",
            value = thickness,
            valueRange = 16f..48f,
            onValueChange = { thickness = it },
            onFinished = {}
        )

        Spacer(modifier = Modifier.height(RelaySpacing.m))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.weight(1f).height(52.dp),
                shape = FlickShapes.Pill
            ) {
                Text("Cancel", style = MaterialTheme.typography.labelLargeEmphasized)
            }
            Button(
                onClick = {
                    onSave(
                        trigger.copy(
                            edge = edge,
                            gesture = gesture,
                            script = script,
                            fromPct = fromPct.toInt(),
                            toPct = toPct.toInt(),
                            thicknessPx = thickness.toInt()
                        )
                    )
                },
                modifier = Modifier.weight(1f).height(52.dp),
                shapes = ButtonDefaults.shapes(shape = FlickShapes.Pill, pressedShape = FlickShapes.ExtraSmall)
            ) {
                Text("Save zone", style = MaterialTheme.typography.labelLargeEmphasized)
            }
        }
    }
}

@Composable
private fun SliderField(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onFinished: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmallEmphasized,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = valueText,
            style = MaterialTheme.typography.labelMediumEmphasized,
            color = MaterialTheme.colorScheme.primary
        )
    }
    WaveSlider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        onValueChangeFinished = { onFinished(value) }
    )
}

private fun actionLabel(action: String): String = when (action) {
    "abdm-add-download" -> "AB Download Manager, add download"
    "snip-to-clipboard" -> "Snip screenshot to clipboard"
    "ask-lastchat" -> "Ask LastChat with the selected text"
    "floating-toolbox" -> "Floating on-screen toolbox"
    else -> action
}
