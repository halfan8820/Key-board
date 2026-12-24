package com.example

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.hid.BluetoothHidManager
import com.example.ui.KeyDeckScreen
import com.example.ui.KeyDeckViewModel
import com.example.ui.theme.KeyDeckTheme

class MainActivity : ComponentActivity() {

    private val viewModel: KeyDeckViewModel by viewModels {
        val app = application as KeyDeckApp
        KeyDeckViewModel.Factory(
            keyRepository = app.keyRepository,
            bluetoothHidManager = app.bluetoothHidManager
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb())
        )

        setContent {
            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) {
                viewModel.onPermissionsResult()
            }

            val enableBtLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) {
                viewModel.refreshBluetooth()
            }

            val discoverableLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) {
                viewModel.refreshBluetooth()
            }

            KeyDeckTheme {
                KeyDeckScreen(
                    viewModel = viewModel,
                    onRequestPermissions = {
                        val permissions = BluetoothHidManager.requiredRuntimePermissions()
                        if (permissions.isNotEmpty()) {
                            permissionLauncher.launch(permissions)
                        } else {
                            viewModel.refreshBluetooth()
                        }
                    },
                    onRequestEnableBluetooth = {
                        val intent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
                        runCatching { enableBtLauncher.launch(intent) }
                            .onFailure {
                                runCatching { startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
                            }
                    },
                    onRequestDiscoverable = {
                        val intent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
                            putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 120)
                        }
                        runCatching { discoverableLauncher.launch(intent) }
                            .onFailure {
                                runCatching { startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
                            }
                    },
                    onOpenBluetoothSettings = {
                        runCatching { startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshBluetooth()
    }

    override fun onPause() {
        viewModel.releaseActiveKey()
        super.onPause()
    }
}
