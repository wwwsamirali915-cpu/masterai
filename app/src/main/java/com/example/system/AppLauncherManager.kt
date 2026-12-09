package com.example.system

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

data class InstalledApp(
    val label: String,
    val packageName: String
)

class AppLauncherManager(private val context: Context) {

    private val knownAliases: Map<String, List<String>> = mapOf(
        "com.instagram.android" to listOf("instagram", "insta", "इंस्टाग्राम", "इंस्टा"),
        "com.facebook.katana" to listOf("facebook", "fb", "फेसबुक"),
        "com.whatsapp" to listOf("whatsapp", "whats app", "व्हाट्सएप", "वाट्सएप", "व्हाट्सऐप"),
        "com.google.android.youtube" to listOf("youtube", "yt", "यूट्यूब"),
        "com.google.android.googlequicksearchbox" to listOf("google", "गूगल"),
        "com.android.chrome" to listOf("chrome", "क्रोम", "browser", "ब्राउज़र"),
        "org.telegram.messenger" to listOf("telegram", "टेलीग्राम"),
        "com.snapchat.android" to listOf("snapchat", "स्नैपचैट"),
        "com.google.android.gm" to listOf("gmail", "mail", "जीमेल", "ईमेल"),
        "com.android.vending" to listOf("play store", "playstore", "प्ले स्टोर"),
        "com.android.settings" to listOf("settings", "सेटिंग", "सेटिंग्स"),
        "com.google.android.apps.photos" to listOf("gallery", "photos", "गैलरी", "फ़ोटो"),
        "com.google.android.dialer" to listOf("phone", "dialer", "फ़ोन", "डायलर"),
        "com.google.android.apps.messaging" to listOf("messages", "sms", "मैसेज", "एसएमएस"),
        "com.google.android.deskclock" to listOf("clock", "alarm", "अलार्म", "घड़ी")
    )

    private val hindiTransliterations: Map<String, String> = mapOf(
        "इंस्टाग्राम" to "instagram",
        "इंस्टा" to "instagram",
        "फेसबुक" to "facebook",
        "व्हाट्सएप" to "whatsapp",
        "वाट्सएप" to "whatsapp",
        "व्हाट्सऐप" to "whatsapp",
        "यूट्यूब" to "youtube",
        "गूगल" to "google",
        "क्रोम" to "chrome",
        "टेलीग्राम" to "telegram",
        "स्नैपचैट" to "snapchat",
        "जीमेल" to "gmail",
        "प्ले स्टोर" to "play store",
        "कैमरा" to "camera",
        "गैलरी" to "gallery",
        "सेटिंग्स" to "settings",
        "सेटिंग" to "settings",
        "फ़ोन" to "phone",
        "मैसेज" to "messages",
        "कैलकुलेटर" to "calculator",
        "मैप्स" to "maps",
        "स्पॉटिफाई" to "spotify"
    )

    fun getInstalledApps(): List<InstalledApp> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        return resolveInfos
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty()
                if (label.isEmpty()) return@mapNotNull null
                InstalledApp(label = label, packageName = pkg)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun findBestMatch(rawQuery: String, apps: List<InstalledApp> = getInstalledApps()): InstalledApp? {
        var query = rawQuery.trim().lowercase()
        hindiTransliterations.forEach { (hi, en) ->
            if (query.contains(hi)) {
                query = query.replace(hi, en)
            }
        }

        // 1. Check alias map against installed apps
        val aliasPkg = knownAliases.entries.firstOrNull { (_, aliases) ->
            aliases.any { alias -> query == alias || query.contains(alias) }
        }?.key
        if (aliasPkg != null) {
            apps.firstOrNull { it.packageName == aliasPkg }?.let { return it }
        }

        // 2. Exact label match
        apps.firstOrNull { it.label.lowercase() == query }?.let { return it }

        // 3. Partial contains match
        apps.firstOrNull { app ->
            val l = app.label.lowercase()
            l.contains(query) || query.contains(l)
        }?.let { return it }

        // 4. Token match
        val queryTokens = query.split(Regex("\\s+")).filter { it.length >= 3 }
        return apps.firstOrNull { app ->
            val l = app.label.lowercase()
            queryTokens.any { token -> l.contains(token) }
        }
    }

    fun launchApp(packageName: String): Boolean {
        return try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
                ?: return false
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
