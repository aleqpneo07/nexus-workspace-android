package dev.quintero.nexus.feature.usage

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.provider.Settings
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

data class CollectedUsageReport(
    val hasPermission: Boolean,
    val totalMinutes: Int,
    val apps: List<UsageAppStatItem>
)

object UsageSystemCollector {

    private val IGNORED_PACKAGES = setOf(
        "com.android.systemui",
        "com.miui.home",
        "com.google.android.apps.nexuslauncher",
        "com.sec.android.app.launcher",
        "com.android.launcher3",
        "android"
    )

    fun hasUsageAccessPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return if (mode == AppOpsManager.MODE_DEFAULT) {
            context.checkCallingOrSelfPermission(android.Manifest.permission.PACKAGE_USAGE_STATS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            mode == AppOpsManager.MODE_ALLOWED
        }
    }

    fun openUsageAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun collectForDate(
        context: Context,
        dateIso: String,
        rulesByPackage: Map<String, UsageAppRuleEntity>
    ): CollectedUsageReport {
        if (!hasUsageAccessPermission(context)) {
            return CollectedUsageReport(
                hasPermission = false,
                totalMinutes = 0,
                apps = emptyList()
            )
        }

        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return CollectedUsageReport(hasPermission = true, totalMinutes = 0, apps = emptyList())

        val zone = ZoneId.systemDefault()
        val parsedDate = runCatching { LocalDate.parse(dateIso) }.getOrElse { LocalDate.now() }
        val startMillis = parsedDate.atStartOfDay(zone).toInstant().toEpochMilli()
        val nowMillis = System.currentTimeMillis()
        val endOfDayMillis = parsedDate.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val endMillis = minOf(nowMillis, endOfDayMillis)
        if (endMillis <= startMillis) {
            return CollectedUsageReport(hasPermission = true, totalMinutes = 0, apps = emptyList())
        }

        val durationMapMs = linkedMapOf<String, Long>()
        val launchesMap = linkedMapOf<String, Int>()
        val activeStartMs = linkedMapOf<String, Long>()

        val events = runCatching { usm.queryEvents(startMillis, endMillis) }.getOrNull()
        if (events != null) {
            val evt = UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(evt)
                val pkg = evt.packageName ?: continue
                if (pkg in IGNORED_PACKAGES) continue

                when (evt.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED -> {
                        if (!activeStartMs.containsKey(pkg)) {
                            activeStartMs[pkg] = evt.timeStamp
                            launchesMap[pkg] = (launchesMap[pkg] ?: 0) + 1
                        }
                    }
                    UsageEvents.Event.ACTIVITY_PAUSED,
                    UsageEvents.Event.ACTIVITY_STOPPED -> {
                        val started = activeStartMs.remove(pkg)
                        if (started != null && evt.timeStamp > started) {
                            durationMapMs[pkg] = (durationMapMs[pkg] ?: 0L) + (evt.timeStamp - started)
                        }
                    }
                }
            }
            // Close any app still in foreground up to endMillis
            activeStartMs.forEach { (pkg, started) ->
                if (endMillis > started) {
                    durationMapMs[pkg] = (durationMapMs[pkg] ?: 0L) + (endMillis - started)
                }
            }
        }

        // Fallback to aggregate queryUsageStats if event log returned empty
        if (durationMapMs.isEmpty()) {
            val stats = runCatching {
                usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startMillis, endMillis)
            }.getOrDefault(emptyList())
            stats.forEach { st ->
                val pkg = st.packageName ?: return@forEach
                if (pkg in IGNORED_PACKAGES) return@forEach
                if (st.totalTimeInForeground >= 60_000L) {
                    durationMapMs[pkg] = maxOf(durationMapMs[pkg] ?: 0L, st.totalTimeInForeground)
                }
            }
        }

        val pm = context.packageManager
        val items = durationMapMs.entries
            .mapNotNull { (pkg, ms) ->
                val mins = (ms / 60_000.0).roundToInt()
                if (mins <= 0) return@mapNotNull null
                val rule = rulesByPackage[pkg]
                if (rule != null && !rule.isTracked) return@mapNotNull null
                val label = rule?.appLabel?.ifBlank { null } ?: resolveAppLabel(pm, pkg)
                val cat = rule?.categoryTag?.ifBlank { null } ?: UsageDomainHelper.classifyAppCategory(pkg, label)
                UsageAppStatItem(
                    packageName = pkg,
                    appLabel = label,
                    durationMinutes = mins,
                    launchesCount = launchesMap[pkg] ?: 0,
                    categoryTag = cat,
                    dailyLimitMinutes = rule?.dailyLimitMinutes ?: 0
                )
            }
            .sortedByDescending { it.durationMinutes }

        val totalMinutes = items.sumOf { it.durationMinutes }
        return CollectedUsageReport(
            hasPermission = true,
            totalMinutes = totalMinutes,
            apps = items
        )
    }

    private fun resolveAppLabel(pm: PackageManager, packageName: String): String {
        val fromPm = runCatching {
            val info = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(info).toString()
        }.getOrNull()?.trim()
        if (!fromPm.isNullOrBlank() && fromPm != packageName) return fromPm

        val segment = packageName.substringAfterLast('.').ifBlank { packageName }
        return segment.replaceFirstChar { it.uppercaseChar() }
    }
}
