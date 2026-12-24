package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.BluetoothConnected
import androidx.compose.material.icons.outlined.BluetoothDisabled
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.hid.BluetoothUiState
import com.example.hid.HidConnectionState
import com.example.hid.PairedDeviceInfo
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusAlert
import com.example.ui.theme.StatusConnected
import com.example.ui.theme.StatusConnecting
import com.example.ui.theme.StatusWaiting
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.StudioTextMuted
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BluetoothSheet(
    btState: BluetoothUiState,
    onDismiss: () -> Unit,
    onRequestPermissions: () -> Unit,
    onRequestEnableBluetooth: () -> Unit,
    onRequestDiscoverable: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onStartHid: () -> Unit,
    onStopHid: () -> Unit,
    onConnectDevice: (String) -> Unit,
    onDisconnectHost: () -> Unit,
    onRefresh: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioSurface,
        contentColor = StudioTextPrimary,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(StudioBorder)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.bt_sheet_title),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.bt_sheet_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = StudioTextSecondary
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("bt_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Refresh Bluetooth status",
                        tint = StudioTextSecondary
                    )
                }
            }

            // Live Status Card
            val (statusColor, statusTitle, statusIcon) = when (btState.connectionState) {
                HidConnectionState.CONNECTED -> Triple(
                    StatusConnected,
                    "${stringResource(R.string.bt_connected_to_prefix)} ${btState.connectedDeviceName ?: "Host"}",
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
                    Icons.Outlined.BluetoothDisabled
                )
                HidConnectionState.PERMISSION_NEEDED -> Triple(
                    StatusWaiting,
                    stringResource(R.string.bt_status_permission_needed),
                    Icons.Outlined.Bluetooth
                )
                HidConnectionState.UNSUPPORTED_API -> Triple(
                    StatusAlert,
                    stringResource(R.string.bt_status_unsupported_api),
                    Icons.Outlined.BluetoothDisabled
                )
                HidConnectionState.NO_BLUETOOTH_RADIO -> Triple(
                    StatusAlert,
                    stringResource(R.string.bt_status_no_radio),
                    Icons.Outlined.BluetoothDisabled
                )
                HidConnectionState.IDLE -> Triple(
                    StudioTextMuted,
                    stringResource(R.string.bt_status_disconnected),
                    Icons.Outlined.Bluetooth
                )
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = StudioSurfaceHigh,
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(statusColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = statusTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = StudioTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = btState.lastEventMessage
                                    ?: "Report ID 1 · Boot HID Keyboard",
                                style = MaterialTheme.typography.bodyMedium,
                                color = StudioTextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Contextual notice for unsupported/permission/off states
                    val noticeText = when (btState.connectionState) {
                        HidConnectionState.NO_BLUETOOTH_RADIO -> stringResource(R.string.bt_no_radio_notice)
                        HidConnectionState.UNSUPPORTED_API -> stringResource(R.string.bt_unsupported_api_notice)
                        HidConnectionState.PERMISSION_NEEDED -> stringResource(R.string.bt_permission_notice)
                        HidConnectionState.BLUETOOTH_OFF -> stringResource(R.string.bt_off_notice)
                        else -> null
                    }
                    if (noticeText != null) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(16.dp)
                            )
                            Text(
                                text = noticeText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = StudioTextSecondary
                            )
                        }
                    }

                    // Live HID Telemetry Pill
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, StudioBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.bt_last_report).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioTextMuted
                            )
                            Text(
                                text = btState.lastReportHex,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = if (btState.isKeyHeld) StatusConnected else StudioTextPrimary,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            // Primary Action Buttons based on Bluetooth state
            when (btState.connectionState) {
                HidConnectionState.PERMISSION_NEEDED -> {
                    Button(
                        onClick = onRequestPermissions,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("bt_grant_permission_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(stringResource(R.string.action_grant_permissions))
                    }
                }
                HidConnectionState.BLUETOOTH_OFF -> {
                    Button(
                        onClick = onRequestEnableBluetooth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("bt_enable_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(stringResource(R.string.action_turn_on_bt))
                    }
                }
                HidConnectionState.IDLE -> {
                    Button(
                        onClick = onStartHid,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("bt_start_hid_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(stringResource(R.string.action_start_hid))
                    }
                }
                HidConnectionState.WAITING_FOR_HOST, HidConnectionState.CONNECTED, HidConnectionState.CONNECTING -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onRequestDiscoverable,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("bt_discoverable_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Visibility,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_make_discoverable))
                        }

                        OutlinedButton(
                            onClick = if (btState.connectionState == HidConnectionState.CONNECTED) {
                                onDisconnectHost
                            } else {
                                onStopHid
                            },
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("bt_stop_or_disconnect_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, StudioBorder)
                        ) {
                            Text(
                                text = if (btState.connectionState == HidConnectionState.CONNECTED) {
                                    stringResource(R.string.action_disconnect)
                                } else {
                                    "Stop"
                                },
                                color = StudioTextPrimary
                            )
                        }
                    }
                }
                else -> Unit
            }

            // Paired Devices Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.bt_paired_devices),
                    style = MaterialTheme.typography.titleMedium
                )
                OutlinedButton(
                    onClick = onOpenBluetoothSettings,
                    modifier = Modifier.testTag("bt_open_settings_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, StudioBorder),
                    contentPadding = ButtonDefaults.ContentPadding
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_open_bt_settings),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            if (btState.pairedDevices.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StudioSurfaceHigh.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, StudioBorder)
                ) {
                    Text(
                        text = stringResource(R.string.bt_no_paired_devices),
                        style = MaterialTheme.typography.bodyMedium,
                        color = StudioTextSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    btState.pairedDevices.forEach { device ->
                        PairedDeviceRow(
                            device = device,
                            onConnect = { onConnectDevice(device.address) },
                            onDisconnect = onDisconnectHost
                        )
                    }
                }
            }

            HorizontalDivider(color = StudioBorder)

            // Quick Pairing Guide
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.bt_guide_title),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = stringResource(R.string.bt_guide_step_1),
                    style = MaterialTheme.typography.bodyMedium,
                    color = StudioTextSecondary
                )
                Text(
                    text = stringResource(R.string.bt_guide_step_2),
                    style = MaterialTheme.typography.bodyMedium,
                    color = StudioTextSecondary
                )
                Text(
                    text = stringResource(R.string.bt_guide_step_3),
                    style = MaterialTheme.typography.bodyMedium,
                    color = StudioTextSecondary
                )
            }
        }
    }
}

@Composable
private fun PairedDeviceRow(
    device: PairedDeviceInfo,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = StudioSurfaceHigh,
        border = BorderStroke(
            width = 1.dp,
            color = if (device.isConnected) StatusConnected.copy(alpha = 0.6f) else StudioBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Computer,
                contentDescription = null,
                tint = if (device.isConnected) StatusConnected else StudioTextSecondary,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = StudioTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = device.address,
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioTextMuted
                )
            }
            if (device.isConnected) {
                OutlinedButton(
                    onClick = onDisconnect,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, StatusConnected.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = stringResource(R.string.action_disconnect),
                        style = MaterialTheme.typography.labelMedium,
                        color = StatusConnected
                    )
                }
            } else {
                Button(
                    onClick = onConnect,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.action_connect),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}
