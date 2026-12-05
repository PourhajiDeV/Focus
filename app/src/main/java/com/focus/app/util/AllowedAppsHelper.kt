package com.focus.app.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Telephony
import android.telecom.TelecomManager

data class LaunchableAppInfo(
    val packageName: String,
    val appName: String
)

object AllowedAppsHelper {

    private val knownSystemCommunicationPackages = setOf(
        "com.android.phone",
        "com.android.server.telecom",
        "com.android.incallui",
        "com.android.dialer",
        "com.android.contacts",
        "com.android.emergency",
        "com.android.mms",
        "com.android.messaging",
        // Huawei / Honor EMUI, HarmonyOS & MagicOS
        "com.huawei.contacts",
        "com.huawei.incallui",
        "com.huawei.himessage",
        "com.huawei.message",
        "com.hihonor.contacts",
        "com.hihonor.incallui",
        "com.hihonor.mms",
        // Google / Samsung / Xiaomi standard packages
        "com.google.android.dialer",
        "com.google.android.apps.messaging",
        "com.samsung.android.dialer",
        "com.samsung.android.incallui",
        "com.samsung.android.messaging",
        "com.miui.contacts",
        "com.android.mms.service"
    )

    private val ignoredSystemUiPackages = setOf(
        "com.android.systemui",
        "android"
    )

    fun getAllowedPackages(
        context: Context,
        extraAllowedPackages: Set<String> = emptySet()
    ): Set<String> {
        val allowed = HashSet<String>()
        allowed.add(context.packageName)
        allowed.addAll(knownSystemCommunicationPackages)
        allowed.addAll(ignoredSystemUiPackages)
        allowed.addAll(extraAllowedPackages)

        val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
        telecom?.defaultDialerPackage?.takeIf { it.isNotBlank() }?.let { allowed.add(it) }

        runCatching { Telephony.Sms.getDefaultSmsPackage(context) }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?.let { allowed.add(it) }

        val pm = context.packageManager

        val dialIntent = Intent(Intent.ACTION_DIAL)
        pm.queryIntentActivities(dialIntent, PackageManager.MATCH_DEFAULT_ONLY)
            .forEach { info ->
                info.activityInfo?.packageName?.let { allowed.add(it) }
            }

        val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"))
        pm.queryIntentActivities(smsIntent, PackageManager.MATCH_DEFAULT_ONLY)
            .forEach { info ->
                info.activityInfo?.packageName?.let { allowed.add(it) }
            }

        return allowed
    }

    fun getLaunchableApps(context: Context): List<LaunchableAppInfo> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val baseAllowed = getAllowedPackages(context, emptySet())
        val seen = HashSet<String>()
        val list = mutableListOf<LaunchableAppInfo>()

        pm.queryIntentActivities(mainIntent, 0).forEach { resolveInfo ->
            val pkg = resolveInfo.activityInfo?.packageName ?: return@forEach
            if (pkg == context.packageName || baseAllowed.contains(pkg) || !seen.add(pkg)) {
                return@forEach
            }
            val label = resolveInfo.loadLabel(pm)?.toString()?.trim().orEmpty()
            if (label.isNotBlank()) {
                list.add(LaunchableAppInfo(packageName = pkg, appName = label))
            }
        }

        return list.sortedBy { it.appName.lowercase() }
    }

    fun openPackage(context: Context, packageName: String): Boolean {
        val launch = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(launch) }.isSuccess
    }

    fun openDefaultPhone(context: Context): Boolean {
        val pm = context.packageManager
        val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
        val dialerPkg = telecom?.defaultDialerPackage

        if (!dialerPkg.isNullOrBlank()) {
            val launch = pm.getLaunchIntentForPackage(dialerPkg)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                return runCatching { context.startActivity(launch) }.isSuccess
            }
        }

        val dialIntent = Intent(Intent.ACTION_DIAL).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(dialIntent) }.isSuccess
    }

    fun openDefaultSms(context: Context): Boolean {
        val pm = context.packageManager
        val smsPkg = runCatching { Telephony.Sms.getDefaultSmsPackage(context) }.getOrNull()

        if (!smsPkg.isNullOrBlank()) {
            val launch = pm.getLaunchIntentForPackage(smsPkg)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                return runCatching { context.startActivity(launch) }.isSuccess
            }
        }

        val categoryIntent = Intent.makeMainSelectorActivity(
            Intent.ACTION_MAIN,
            Intent.CATEGORY_APP_MESSAGING
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(categoryIntent) }.isSuccess) {
            return true
        }

        val fallback = Intent(Intent.ACTION_VIEW, Uri.parse("sms:")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(fallback) }.isSuccess
    }
}
