package com.example.secmon.detection

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import java.io.File

data class AppInfo(val name: String, val pkg: String, val version: String, val granted: Set<String>)

class Scanner(private val context: Context) {
    private val pm = context.packageManager

    fun scan(): List<Finding> = buildList {
        val su = listOf("/system/bin/su", "/system/xbin/su", "/sbin/su").any { File(it).exists() }
        if (su) add(Finding("su", Severity.High, "A su binary was found", "A root indicator, not proof. If you did not root this device, back up and reinstall official firmware."))
        listOf("com.topjohnwu.magisk", "me.weishu.kernelsu", "me.bmax.apatch").filter(::installed).forEach {
            add(Finding("root:$it", Severity.High, "Root manager installed: $it", "Remove it if you did not install it."))
        }
        if (Build.TAGS?.contains("test-keys") == true) add(Finding("keys", Severity.Medium, "System signed with test keys", "Common on custom or modified builds."))
        if (!context.getSystemService(KeyguardManager::class.java).isDeviceSecure) add(Finding("lock", Severity.High, "No screen lock", "Set a PIN or password in Settings."))
        if (global(Settings.Global.ADB_ENABLED)) add(Finding("adb", Severity.Medium, "USB debugging is on", "Turn it off when not developing."))
        if (global(Settings.Global.DEVELOPMENT_SETTINGS_ENABLED)) add(Finding("dev", Severity.Low, "Developer options are on", "Turn them off if unused."))
    }

    fun deviceInfo() = "${Build.MANUFACTURER} ${Build.MODEL}\nAndroid ${Build.VERSION.RELEASE}\nSecurity patch ${Build.VERSION.SECURITY_PATCH}\nPlay Protect: not checked, open the Play Store to view it"

    /** Launchable apps only, which avoids the restricted QUERY_ALL_PACKAGES permission. */
    fun apps(): List<AppInfo> {
        val launch = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(launch, 0).map { it.activityInfo.packageName }.distinct().mapNotNull { pkg ->
            runCatching {
                val p = pm.getPackageInfo(pkg, PackageManager.GET_PERMISSIONS)
                val granted = p.requestedPermissions.orEmpty().filterIndexed { i, _ ->
                    (p.requestedPermissionsFlags?.get(i) ?: 0) and android.content.pm.PackageInfo.REQUESTED_PERMISSION_GRANTED != 0
                }.toSet()
                AppInfo(p.applicationInfo?.loadLabel(pm).toString(), pkg, p.versionName ?: "unknown", granted)
            }.getOrNull()
        }.sortedBy { it.name.lowercase() }
    }

    private fun installed(pkg: String) = runCatching { pm.getPackageInfo(pkg, 0) }.isSuccess
    private fun global(key: String) = Settings.Global.getInt(context.contentResolver, key, 0) == 1
}
