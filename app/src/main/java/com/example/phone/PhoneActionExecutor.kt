package com.example.phone

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import android.provider.ContactsContract
import android.provider.Settings
import android.view.KeyEvent
import com.example.data.ContactItem
import com.example.data.DeviceTelemetry
import com.example.data.InstalledAppItem
import com.example.data.SocialPlatform

class PhoneActionExecutor(private val context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    fun readDeviceTelemetry(): DeviceTelemetry {
        val batteryIntent = runCatching {
            appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt() else 0
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0

        val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val totalRamGb = memInfo.totalMem / (1024f * 1024f * 1024f)

        val statFs = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
        val freeStorageGb = statFs?.let { (it.availableBlocksLong * it.blockSizeLong) / (1024f * 1024f * 1024f) } ?: 0f

        val musicVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)

        return DeviceTelemetry(
            batteryPercent = batteryPct,
            charging = isCharging,
            batteryTempC = tempTenths / 10f,
            deviceModel = Build.MODEL.orEmpty(),
            manufacturer = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() },
            androidVersion = Build.VERSION.RELEASE.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT,
            totalRamGb = totalRamGb,
            freeStorageGb = freeStorageGb,
            musicVolume = musicVol,
            maxMusicVolume = maxVol,
            isOnline = isNetworkAvailable()
        )
    }

    fun isNetworkAvailable(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun searchContacts(query: String): Result<List<ContactItem>> {
        val hasPerm = appContext.checkSelfPermission(android.Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED
        if (!hasPerm) {
            return Result.failure(SecurityException("Contacts permission is required to search contacts."))
        }
        return runCatching {
            val results = mutableListOf<ContactItem>()
            val selection = if (query.isNotBlank()) {
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?"
            } else null
            val args = if (query.isNotBlank()) arrayOf("%${query.trim()}%") else null
            appContext.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                selection,
                args,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val seen = mutableSetOf<String>()
                while (cursor.moveToNext() && results.size < 40) {
                    val name = cursor.getString(nameIdx).orEmpty()
                    val num = cursor.getString(numIdx).orEmpty()
                    val key = "$name|$num"
                    if (num.isNotBlank() && seen.add(key)) {
                        results.add(ContactItem(cursor.getString(idIdx).orEmpty(), name, num))
                    }
                }
            }
            results
        }
    }

    fun openDialer(phoneNumber: String): Result<String> {
        val clean = phoneNumber.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
        if (clean.isBlank()) {
            return Result.failure(IllegalArgumentException("No valid phone number provided."))
        }
        return launchIntent(
            Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")),
            "Opened phone dialer for $clean"
        )
    }

    fun composeSms(phoneNumber: String, message: String): Result<String> {
        val clean = phoneNumber.filter { it.isDigit() || it == '+' }
        val uri = if (clean.isNotBlank()) Uri.parse("smsto:$clean") else Uri.parse("smsto:")
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            putExtra("sms_body", message)
        }
        return launchIntent(intent, "Opened SMS composer with draft message")
    }

    fun sendMediaKey(keyCode: Int, label: String): Result<String> {
        return runCatching {
            val downTime = SystemClock.uptimeMillis()
            val down = KeyEvent(downTime, downTime, KeyEvent.ACTION_DOWN, keyCode, 0)
            val up = KeyEvent(downTime, downTime + 40L, KeyEvent.ACTION_UP, keyCode, 0)
            audioManager.dispatchMediaKeyEvent(down)
            audioManager.dispatchMediaKeyEvent(up)
            "Sent media command: $label"
        }
    }

    fun setMusicVolume(level: Int): Result<Int> = runCatching {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val clamped = level.coerceIn(0, max)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, clamped, 0)
        clamped
    }

    fun listInstalledApps(): List<InstalledAppItem> {
        val pm = appContext.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val musicPackages = setOf(
            "com.spotify.music",
            "com.google.android.apps.youtube.music",
            "com.jio.media.jiobeats",
            "com.bsbportal.music",
            "com.apple.android.music"
        )
        val socialPackages = SocialPlatform.entries.map { it.packageName }.toSet() + "com.whatsapp"

        return runCatching {
            pm.queryIntentActivities(mainIntent, 0)
                .mapNotNull { info ->
                    val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                    if (pkg == appContext.packageName) return@mapNotNull null
                    val label = info.loadLabel(pm).toString()
                    val cat = when (pkg) {
                        in musicPackages -> "Music"
                        in socialPackages -> "Social"
                        else -> "App"
                    }
                    InstalledAppItem(label = label, packageName = pkg, category = cat)
                }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase() }
        }.getOrDefault(emptyList())
    }

    fun launchAppByPackage(packageName: String, friendlyName: String = packageName): Result<String> {
        val intent = appContext.packageManager.getLaunchIntentForPackage(packageName)
            ?: return Result.failure(IllegalStateException("$friendlyName is not installed on this device."))
        return launchIntent(intent, "Launched $friendlyName")
    }

    fun launchAppByName(nameQuery: String): Result<String> {
        val normalized = nameQuery.trim().lowercase()
        val match = listInstalledApps().firstOrNull {
            it.label.lowercase().contains(normalized) || it.packageName.lowercase().contains(normalized)
        }
        if (match != null) {
            return launchAppByPackage(match.packageName, match.label)
        }
        // Fallback known packages via <queries>
        val known = mapOf(
            "youtube" to "com.google.android.youtube",
            "spotify" to "com.spotify.music",
            "youtube music" to "com.google.android.apps.youtube.music",
            "yt music" to "com.google.android.apps.youtube.music",
            "instagram" to "com.instagram.android",
            "facebook" to "com.facebook.katana",
            "whatsapp" to "com.whatsapp",
            "twitter" to "com.twitter.android",
            "x" to "com.twitter.android",
            "jiosaavn" to "com.jio.media.jiobeats",
            "wynk" to "com.bsbportal.music"
        )
        val pkg = known.entries.firstOrNull { normalized.contains(it.key) }?.value
        if (pkg != null) {
            return launchAppByPackage(pkg, nameQuery)
        }
        return Result.failure(IllegalStateException("App \"$nameQuery\" is not installed on this device."))
    }

    fun openSystemSetting(settingName: String): Result<String> {
        val key = settingName.lowercase()
        val (action, label) = when {
            key.contains("wifi") || key.contains("wi-fi") -> Settings.ACTION_WIFI_SETTINGS to "Wi-Fi Settings"
            key.contains("blue") -> Settings.ACTION_BLUETOOTH_SETTINGS to "Bluetooth Settings"
            key.contains("display") || key.contains("bright") -> Settings.ACTION_DISPLAY_SETTINGS to "Display Settings"
            key.contains("sound") || key.contains("vol") -> Settings.ACTION_SOUND_SETTINGS to "Sound Settings"
            key.contains("batt") -> Settings.ACTION_BATTERY_SAVER_SETTINGS to "Battery Settings"
            key.contains("access") -> Settings.ACTION_ACCESSIBILITY_SETTINGS to "Accessibility Settings"
            key.contains("app") || key.contains("perm") -> {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", appContext.packageName, null)
                }
                return launchIntent(intent, "Opened App Permissions Settings")
            }
            else -> Settings.ACTION_SETTINGS to "Android Settings"
        }
        return launchIntent(Intent(action), "Opened $label")
    }

    fun openSocialPlatform(platform: SocialPlatform, searchQuery: String = ""): Result<String> {
        return if (searchQuery.isNotBlank()) {
            val encoded = Uri.encode(searchQuery.trim())
            val url = "${platform.searchUrlPrefix}$encoded"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            launchIntent(intent, "Opened ${platform.displayName} search for \"$searchQuery\"")
        } else {
            val appRes = launchAppByPackage(platform.packageName, platform.displayName)
            if (appRes.isSuccess) appRes
            else launchIntent(Intent(Intent.ACTION_VIEW, Uri.parse(platform.homeUrl)), "Opened ${platform.displayName} in browser")
        }
    }

    fun shareDraftToSocial(
        platform: SocialPlatform,
        draftText: String,
        mediaUri: Uri? = null
    ): Result<String> {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            if (mediaUri != null) {
                type = "image/*"
                putExtra(Intent.EXTRA_STREAM, mediaUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } else {
                type = "text/plain"
            }
            putExtra(Intent.EXTRA_TEXT, draftText)
            setPackage(platform.packageName)
        }
        val direct = launchIntent(shareIntent, "Opened ${platform.displayName} share sheet")
        if (direct.isSuccess) return direct
        // Graceful fallback to Android system chooser
        val fallback = Intent(Intent.ACTION_SEND).apply {
            if (mediaUri != null) {
                type = "image/*"
                putExtra(Intent.EXTRA_STREAM, mediaUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } else {
                type = "text/plain"
            }
            putExtra(Intent.EXTRA_TEXT, draftText)
        }
        return launchIntent(Intent.createChooser(fallback, "Share via ${platform.displayName}"), "Opened Android share chooser")
    }

    private fun launchIntent(intent: Intent, successMessage: String): Result<String> = runCatching {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        appContext.startActivity(intent)
        successMessage
    }
}
