package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.BluetoothConnected
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.hid.BluetoothUiState
import com.example.hid.HidConnectionState
import com.example.ui.components.BluetoothSheet
import com.example.ui.components.GiantKeyButton
import com.example.ui.components.KeyDeckSheet
import com.example.ui.components.KeyEditorSheet
import com.example.ui.theme.StatusAlert
import com.example.ui.theme.StatusConnected
import com.example.ui.theme.StatusConnecting
import com.example.ui.theme.StatusWaiting
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCanvas
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.StudioTextMuted
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.accentForKey
import kotlinx.coroutines.launch

@Composable
fun KeyDeckScreen(
    viewModel: KeyDeckViewModel,
    onRequestPermissions: () -> Unit,
    onRequestEnableBluetooth: () -> Unit,
    onRequestDiscoverable: () -> Unit,
    onOpenBluetoothSettings: () -> Unit
) {
    val keys by viewModel.keys.collectAsStateWithLifecycle()
    val btState by viewModel.bluetoothState.collectAsStateWithLifecycle()
    val activeSheet by viewModel.activeSheet.collectAsStateWithLifecycle()
    val isFocusMode by viewModel.isFocusMode.collectAsStateWithLifecycle()
    val jumpToKeyId by viewModel.jumpToKeyId.collectAsStateWithLifecycle()

    val coroutineScope = rememberCoroutineScope()

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { keys.size.coerceAtLeast(1) }
    )

    // Exit Focus Mode on system back button
    BackHandler(enabled = isFocusMode) {
        viewModel.setFocusMode(false)
    }

    // Jump to newly saved/selected key when requested
    LaunchedEffect(jumpToKeyId, keys) {
        val targetId = jumpToKeyId ?: return@LaunchedEffect
        val targetIndex = keys.indexOfFirst { it.id == targetId }
        if (targetIndex >= 0) {
            pagerState.animateScrollToPage(targetIndex)
            viewModel.consumeJumpTarget()
        }
    }

    // Release any held key when page changes mid-touch
    LaunchedEffect(pagerState.currentPage) {
        viewModel.releaseActiveKey()
    }

    val safeIndex = pagerState.currentPage.coerceIn(0, (keys.size - 1).coerceAtLeast(0))
    val currentKey = keys.getOrNull(safeIndex)
    val currentAccent = currentKey?.let { accentForKey(it.colorKey) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioCanvas)
            .drawBehind {
                // Subtle industrial dot matrix studio desk backdrop
                val spacing = 28.dp.toPx()
                val radius = 1.dp.toPx()
                val dotColor = Color.White.copy(alpha = 0.04f)
                var x = spacing / 2f
                while (x < size.width) {
                    var y = spacing / 2f
                    while (y < size.height) {
                        drawCircle(dotColor, radius, Offset(x, y))
                        y += spacing
                    }
                    x += spacing
                }
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Minimal HUD
            AnimatedVisibility(
                visible = !isFocusMode,
                enter = fadeIn(tween(180)) + slideInVertically { -it / 2 },
                exit = fadeOut(tween(160)) + slideOutVertically { -it / 2 }
            ) {
                TopHudBar(
                    btState = btState,
                    onBluetoothClick = viewModel::openBluetoothSheet,
                    onEditClick = { currentKey?.let(viewModel::openEditKeyEditor) },
                    onDeckClick = viewModel::openDeckManager,
                    onFocusClick = viewModel::toggleFocusMode
                )
            }

            // Center Full-Screen Swipeable Keycap Stage
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (keys.isNotEmpty()) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("key_pager"),
                        contentPadding = PaddingValues(
                            horizontal = if (isFocusMode) 10.dp else 18.dp,
                            vertical = if (isFocusMode) 10.dp else 6.dp
                        ),
                        pageSpacing = 16.dp
                    ) { pageIndex ->
                        val item = keys[pageIndex]
                        GiantKeyButton(
                            keyItem = item,
                            isConnected = btState.connectionState == HidConnectionState.CONNECTED,
                            isFocusMode = isFocusMode,
                            onPressDown = { viewModel.pressKeyDown(item) },
                            onRelease = { viewModel.releaseActiveKey() }
                        )
                    }
                }

                // Floating Exit Focus Mode Pill in top-right corner when in full-screen Focus Mode
                androidx.compose.animation.AnimatedVisibility(
                    visible = isFocusMode,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(120)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(20.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = StudioSurface.copy(alpha = 0.88f),
                        border = BorderStroke(
                            1.dp,
                            currentAccent?.primary?.copy(alpha = 0.5f) ?: StudioBorder
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .clickable { viewModel.setFocusMode(false) }
                            .testTag("exit_focus_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FullscreenExit,
                                contentDescription = stringResource(R.string.action_exit_focus),
                                tint = StudioTextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.action_exit_focus),
                                style = MaterialTheme.typography.labelMedium,
                                color = StudioTextPrimary
                            )
                        }
                    }
                }
            }

            // Bottom Swipe Navigation Strip
            AnimatedVisibility(
                visible = !isFocusMode,
                enter = fadeIn(tween(180)) + slideInVertically { it / 2 },
                exit = fadeOut(tween(160)) + slideOutVertically { it / 2 }
            ) {
                BottomPagerBar(
                    keysCount = keys.size,
                    currentIndex = safeIndex,
                    activeColor = currentAccent?.primary ?: MaterialTheme.colorScheme.primary,
                    onPrevious = {
                        if (safeIndex > 0) {
                            coroutineScope.launch { pagerState.animateScrollToPage(safeIndex - 1) }
                        }
                    },
                    onNext = {
                        if (safeIndex < keys.lastIndex) {
                            coroutineScope.launch { pagerState.animateScrollToPage(safeIndex + 1) }
                        }
                    },
                    onAddKey = viewModel::openNewKeyEditor
                )
            }
        }
    }

    // Modal Sheets
    when (val sheet = activeSheet) {
        ActiveSheet.Bluetooth -> {
            BluetoothSheet(
                btState = btState,
                onDismiss = viewModel::dismissSheet,
                onRequestPermissions = onRequestPermissions,
                onRequestEnableBluetooth = onRequestEnableBluetooth,
                onRequestDiscoverable = onRequestDiscoverable,
                onOpenBluetoothSettings = onOpenBluetoothSettings,
                onStartHid = viewModel::startHidService,
                onStopHid = viewModel::stopHidService,
                onConnectDevice = viewModel::connectToDevice,
                onDisconnectHost = viewModel::disconnectHost,
                onRefresh = viewModel::refreshBluetooth
            )
        }
        ActiveSheet.DeckManager -> {
            KeyDeckSheet(
                keys = keys,
                activeIndex = safeIndex,
                onDismiss = viewModel::dismissSheet,
                onSelectKey = { index, _ ->
                    viewModel.dismissSheet()
                    coroutineScope.launch { pagerState.animateScrollToPage(index) }
                },
                onEditKey = { item -> viewModel.openEditKeyEditor(item) },
                onAddKey = viewModel::openNewKeyEditor,
                onMoveKey = { index, delta -> viewModel.moveKeyOrder(index, delta) },
                onAddVideoPack = viewModel::addVideoEditorPack
            )
        }
        is ActiveSheet.KeyEditor -> {
            KeyEditorSheet(
                keyToEdit = sheet.keyToEdit,
                canDelete = keys.size > 1,
                onDismiss = viewModel::dismissSheet,
                onSave = { label, subtitle, mods, code, colorKey ->
                    viewModel.saveKey(sheet.keyToEdit, label, subtitle, mods, code, colorKey)
                },
                onDelete = viewModel::deleteKey
            )
        }
        ActiveSheet.None -> Unit
    }
}

@Composable
private fun TopHudBar(
    btState: BluetoothUiState,
    onBluetoothClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeckClick: () -> Unit,
    onFocusClick: () -> Unit
) {
    val (dotColor, statusText, icon) = when (btState.connectionState) {
        HidConnectionState.CONNECTED -> Triple(
            StatusConnected,
            btState.connectedDeviceName ?: stringResource(R.string.bt_status_connected),
            Icons.Outlined.BluetoothConnected
        )
        HidConnectionState.CONNECTING -> Triple(
            StatusConnecting,
            stringResource(R.string.bt_status_connecting),
            Icons.Outlined.Bluetooth
        )
        HidConnectionState.WAITING_FOR_HOST -> Triple(
            StatusWaiting,
            stringResource(R.string.bt_status_waiting),
            Icons.Outlined.Bluetooth
        )
        HidConnectionState.REGISTERING -> Triple(
            StatusConnecting,
            stringResource(R.string.bt_status_registering),
            Icons.Outlined.Bluetooth
        )
        HidConnectionState.BLUETOOTH_OFF -> Triple(
            StatusAlert,
            stringResource(R.string.bt_status_off),
            Icons.Outlined.Bluetooth
        )
        HidConnectionState.PERMISSION_NEEDED -> Triple(
            StatusWaiting,
            stringResource(R.string.bt_status_permission_needed),
            Icons.Outlined.Bluetooth
        )
        HidConnectionState.UNSUPPORTED_API -> Triple(
            StatusAlert,
            stringResource(R.string.bt_status_unsupported_api),
            Icons.Outlined.Bluetooth
        )
        HidConnectionState.NO_BLUETOOTH_RADIO -> Triple(
            StatusAlert,
            stringResource(R.string.bt_status_no_radio),
            Icons.Outlined.Bluetooth
        )
        HidConnectionState.IDLE -> Triple(
            StudioTextMuted,
            stringResource(R.string.action_bluetooth_setup),
            Icons.Outlined.Bluetooth
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Bluetooth Status Pill
        Surface(
            shape = CircleShape,
            color = StudioSurfaceHigh,
            border = BorderStroke(1.dp, dotColor.copy(alpha = 0.5f)),
            modifier = Modifier
                .height(48.dp)
                .widthIn(max = 200.dp)
                .clickable(onClick = onBluetoothClick)
                .testTag("bt_status_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Icon(
                    imageVector = icon,
                    contentDescription = stringResource(R.string.cd_bt_status),
                    tint = StudioTextPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    color = StudioTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Action Icons (unsized IconButtons -> 48.dp touch targets guaranteed)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onEditClick,
                modifier = Modifier.testTag("hud_edit_key_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = stringResource(R.string.action_edit_key),
                    tint = StudioTextSecondary
                )
            }
            IconButton(
                onClick = onDeckClick,
                modifier = Modifier.testTag("hud_deck_grid_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.GridView,
                    contentDescription = stringResource(R.string.action_all_keys),
                    tint = StudioTextSecondary
                )
            }
            IconButton(
                onClick = onFocusClick,
                modifier = Modifier.testTag("hud_focus_mode_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Fullscreen,
                    contentDescription = stringResource(R.string.action_focus_mode),
                    tint = StudioTextSecondary
                )
            }
        }
    }
}

@Composable
private fun BottomPagerBar(
    keysCount: Int,
    currentIndex: Int,
    activeColor: Color,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onAddKey: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onPrevious,
            enabled = currentIndex > 0,
            modifier = Modifier.testTag("pager_prev_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.cd_previous_key),
                tint = if (currentIndex > 0) StudioTextPrimary else StudioTextMuted.copy(alpha = 0.35f)
            )
        }

        // Page Dots + Counter
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val displayDots = keysCount.coerceAtMost(8)
                repeat(displayDots) { idx ->
                    val isSelected = if (keysCount <= 8) {
                        idx == currentIndex
                    } else {
                        val mapped = (currentIndex * (displayDots - 1)) / (keysCount - 1).coerceAtLeast(1)
                        idx == mapped
                    }
                    Box(
                        modifier = Modifier
                            .width(if (isSelected) 22.dp else 7.dp)
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) activeColor else StudioBorder)
                    )
                }
            }
            Text(
                text = if (keysCount > 0) "${currentIndex + 1} / $keysCount · ${stringResource(R.string.hint_swipe_more)}" else "",
                style = MaterialTheme.typography.labelSmall,
                color = StudioTextMuted
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onNext,
                enabled = currentIndex < keysCount - 1,
                modifier = Modifier.testTag("pager_next_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.cd_next_key),
                    tint = if (currentIndex < keysCount - 1) StudioTextPrimary else StudioTextMuted.copy(alpha = 0.35f)
                )
            }

            Spacer(modifier = Modifier.width(2.dp))

            Surface(
                shape = CircleShape,
                color = activeColor.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, activeColor.copy(alpha = 0.65f)),
                modifier = Modifier
                    .size(48.dp)
                    .clickable(onClick = onAddKey)
                    .testTag("bottom_add_key_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.action_add_key),
                        tint = activeColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
