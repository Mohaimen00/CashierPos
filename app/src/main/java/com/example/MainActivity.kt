package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.PosMainScreen
import com.example.ui.PosViewModel
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.EnglishStrings
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalIsArabic
import com.example.ui.theme.MyApplicationTheme
import com.example.util.BeamNotificationHelper

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.activity.viewModels

import androidx.compose.runtime.DisposableEffect

class MainActivity : ComponentActivity() {
    private val posViewModel: PosViewModel by viewModels()

    private val systemStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> posViewModel.onScreenOff()
                Intent.ACTION_SCREEN_ON -> posViewModel.onScreenOn()
                android.bluetooth.BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(
                        android.bluetooth.BluetoothAdapter.EXTRA_STATE,
                        android.bluetooth.BluetoothAdapter.ERROR
                    )
                    when (state) {
                        android.bluetooth.BluetoothAdapter.STATE_TURNING_OFF,
                        android.bluetooth.BluetoothAdapter.STATE_OFF -> {
                            posViewModel.onBluetoothDisabled()
                        }
                        android.bluetooth.BluetoothAdapter.STATE_ON -> {
                            posViewModel.onBluetoothEnabled()
                        }
                    }
                }
                android.net.wifi.WifiManager.WIFI_STATE_CHANGED_ACTION -> {
                    val wifiState = intent.getIntExtra(
                        android.net.wifi.WifiManager.EXTRA_WIFI_STATE,
                        android.net.wifi.WifiManager.WIFI_STATE_UNKNOWN
                    )
                    when (wifiState) {
                        android.net.wifi.WifiManager.WIFI_STATE_DISABLING,
                        android.net.wifi.WifiManager.WIFI_STATE_DISABLED -> {
                            posViewModel.onWifiDisabled()
                        }
                        android.net.wifi.WifiManager.WIFI_STATE_ENABLED -> {
                            posViewModel.onWifiEnabled()
                        }
                    }
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(android.bluetooth.BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(android.net.wifi.WifiManager.WIFI_STATE_CHANGED_ACTION)
        }
        registerReceiver(systemStateReceiver, filter)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            val rootState by posViewModel.rootState.collectAsStateWithLifecycle()
            val isLightMode = rootState.isLightMode
            val appLanguage = rootState.appLanguage
            val isArabic = appLanguage == AppLanguage.ARABIC

            DisposableEffect(isLightMode) {
                enableEdgeToEdge(
                    statusBarStyle = if (isLightMode) {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    } else {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isLightMode) {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    } else {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    }
                )
                onDispose {}
            }
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Ltr,
                LocalAppLanguage provides appLanguage,
                LocalIsArabic provides isArabic,
                LocalAppStrings provides if (isArabic) ArabicStrings else EnglishStrings
            ) {
                MyApplicationTheme(
                    themePreset = rootState.themePreset,
                    isLightMode = isLightMode,
                    isArabic = isArabic
                ) {
                    PosMainScreen(
                        viewModel = posViewModel
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        posViewModel.onScreenOn()
        posViewModel.checkForUpdatesIfDue()
        posViewModel.onAppResumedForPendingInstall(this)
        BeamNotificationHelper.setAppForegroundState(true, this)
        com.example.mesh.NearbyMeshManager.getInstance(this).setAppForegroundState(true)
        if (com.example.util.NearbyPermissionsHelper.isBluetoothEnabled(this)) {
            posViewModel.onBluetoothEnabled()
        } else {
            posViewModel.onBluetoothPanelDismissedWithoutEnabling()
        }
        if (com.example.util.NearbyPermissionsHelper.isWifiEnabled(this)) {
            posViewModel.onWifiEnabled()
        } else {
            posViewModel.onWifiPanelDismissedWithoutEnabling()
        }
    }

    override fun onPause() {
        super.onPause()
        BeamNotificationHelper.setAppForegroundState(false)
        com.example.mesh.NearbyMeshManager.getInstance(this).setAppForegroundState(false)
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(systemStateReceiver)
        } catch (_: Exception) {
        }
        com.example.util.ScanSoundPlayer.release()
    }
}
