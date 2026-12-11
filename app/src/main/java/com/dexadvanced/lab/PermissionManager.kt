package com.dexadvanced.lab

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.dexadvanced.notifications.ActivityNotifications

internal data class PermissionSnapshot(
    val notifications: Boolean,
    val installPackages: Boolean,
    val overlay: Boolean,
    val bluetoothConnect: Boolean,
)

internal object PermissionManager {
    fun inspect(context: Context): PermissionSnapshot {
        val bt = if (Build.VERSION.SDK_INT >= 31) {
            context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else true
        return PermissionSnapshot(
            notifications = ActivityNotifications.enabled(context),
            installPackages = context.packageManager.canRequestPackageInstalls(),
            overlay = Settings.canDrawOverlays(context),
            bluetoothConnect = bt,
        )
    }

    fun openInstallPackagesSettings(activity: Activity) {
        activity.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${activity.packageName}"))
        )
    }

    fun openOverlaySettings(activity: Activity) {
        activity.startActivity(
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${activity.packageName}"))
        )
    }

    fun openNotificationSettings(activity: Activity) {
        activity.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, activity.packageName)
        )
    }

    fun openAppDetails(activity: Activity) {
        activity.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${activity.packageName}"))
        )
    }
}
