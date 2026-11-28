package com.yesmin.ai.core.control

import android.content.Context
import android.content.Intent

/** Finds and opens apps that have a launcher icon. Uses only public Android APIs. */
class AppLauncher(private val context: Context) {

    data class AppInfo(val label: String, val packageName: String)

    fun installedApps(): List<AppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .map { AppInfo(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun findApp(query: String): AppInfo? {
        val q = query.lowercase().trim()
        if (q.isEmpty()) return null
        val apps = installedApps()
        return apps.firstOrNull { it.label.lowercase() == q }
            ?: apps.firstOrNull { it.label.lowercase().contains(q) }
            ?: apps.firstOrNull { it.label.length >= 3 && q.contains(it.label.lowercase()) }
    }

    fun launch(app: AppInfo): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(app.packageName)
            ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return true
    }
}
