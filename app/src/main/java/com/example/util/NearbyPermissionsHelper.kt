package com.example.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

object NearbyPermissionsHelper {

    fun getRequiredNearbyPermissions(): Array<String> {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                arrayOf(
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.BLUETOOTH_ADVERTISE,
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.NEARBY_WIFI_DEVICES,
                    Manifest.permission.POST_NOTIFICATIONS
                )
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                arrayOf(
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.BLUETOOTH_ADVERTISE,
                    Manifest.permission.BLUETOOTH_CONNECT
                )
            }
            else -> {
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            }
        }
    }

    fun getCoreRadioPermissions(): Array<String> {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                arrayOf(
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.BLUETOOTH_ADVERTISE,
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.NEARBY_WIFI_DEVICES
                )
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                arrayOf(
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.BLUETOOTH_ADVERTISE,
                    Manifest.permission.BLUETOOTH_CONNECT
                )
            }
            else -> {
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            }
        }
    }

    fun hasRequiredNearbyPermissions(context: Context): Boolean {
        val permissions = getCoreRadioPermissions()
        return permissions.all { perm ->
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun getBluetoothAdapter(context: Context): android.bluetooth.BluetoothAdapter? {
        return try {
            val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? android.bluetooth.BluetoothManager
            btManager?.adapter
        } catch (_: Throwable) {
            null
        }
    }

    fun isBluetoothEnabled(context: Context): Boolean {
        return try {
            getBluetoothAdapter(context)?.isEnabled == true
        } catch (_: Throwable) {
            false
        }
    }

    fun enableBluetoothDirectly(context: Context): Boolean {
        return try {
            val adapter = getBluetoothAdapter(context) ?: return false
            if (adapter.isEnabled) return true
            // adapter.enable() is supported on API <= 32 or privileged apps, returns true if enable process started
            @Suppress("DEPRECATION")
            adapter.enable()
        } catch (_: Throwable) {
            false
        }
    }

    fun getWifiManager(context: Context): android.net.wifi.WifiManager? {
        return try {
            context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
        } catch (_: Throwable) {
            null
        }
    }

    fun isWifiEnabled(context: Context): Boolean {
        return try {
            getWifiManager(context)?.isWifiEnabled == true
        } catch (_: Throwable) {
            false
        }
    }

    private tailrec fun Context.findActivity(): android.app.Activity? = when (this) {
        is android.app.Activity -> this
        is android.content.ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    fun enableWifiDirectly(context: Context): Boolean {
        return try {
            val wifiManager = getWifiManager(context) ?: return false
            if (wifiManager.isWifiEnabled) return true

            val activity = context.findActivity()

            // Android 10+ (API 29+): Use the modern non-blocking system slice panel (Settings.Panel.ACTION_WIFI)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                try {
                    val panelIntent = android.content.Intent(android.provider.Settings.Panel.ACTION_WIFI)
                    if (activity != null) {
                        activity.startActivity(panelIntent)
                    } else {
                        panelIntent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(panelIntent)
                    }
                } catch (_: Throwable) {
                    try {
                        val wifiSettingsIntent = android.content.Intent(android.provider.Settings.ACTION_WIFI_SETTINGS)
                        if (activity != null) {
                            activity.startActivity(wifiSettingsIntent)
                        } else {
                            wifiSettingsIntent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(wifiSettingsIntent)
                        }
                    } catch (_: Throwable) {
                    }
                }
                false
            } else {
                @Suppress("DEPRECATION")
                val started = wifiManager.setWifiEnabled(true)
                started || wifiManager.isWifiEnabled
            }
        } catch (_: Throwable) {
            false
        }
    }
}
