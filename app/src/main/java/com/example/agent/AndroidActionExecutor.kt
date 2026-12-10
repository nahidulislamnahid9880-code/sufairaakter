package com.example.agent

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.data.model.AgentStepUi
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.net.URLEncoder
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ActionExecutionResult(
    val success: Boolean,
    val messageBn: String,
)

data class PermissionSnapshot(
    val microphoneGranted: Boolean,
    val writeSettingsGranted: Boolean,
    val setAlarmDeclared: Boolean = true,
)

class AndroidActionExecutor(private val context: Context) {

    private val knownAppPackages = mapOf(
        "facebook" to "com.facebook.katana",
        "ফেসবুক" to "com.facebook.katana",
        "youtube" to "com.google.android.youtube",
        "ইউটিউব" to "com.google.android.youtube",
        "whatsapp" to "com.whatsapp",
        "হোয়াটসঅ্যাপ" to "com.whatsapp",
        "হোয়াটসঅ্যাপ" to "com.whatsapp",
        "messenger" to "com.facebook.orca",
        "মেসেঞ্জার" to "com.facebook.orca",
        "chrome" to "com.android.chrome",
        "ক্রোম" to "com.android.chrome",
        "maps" to "com.google.android.apps.maps",
        "গুগল ম্যাপস" to "com.google.android.apps.maps",
        "ম্যাপস" to "com.google.android.apps.maps",
        "gmail" to "com.google.android.gm",
        "জিমেইল" to "com.google.android.gm",
    )

    fun getPermissionSnapshot(): PermissionSnapshot {
        val micGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        val writeSettings = Settings.System.canWrite(context)
        return PermissionSnapshot(
            microphoneGranted = micGranted,
            writeSettingsGranted = writeSettings,
        )
    }

    fun getInstalledAppHints(): List<String> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(mainIntent, 0)
            }
        }.getOrDefault(emptyList())

        return resolved
            .mapNotNull { it.loadLabel(pm)?.toString()?.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(30)
    }

    fun executeStep(step: AgentStepUi): ActionExecutionResult {
        return when (step.toolName) {
            "open_app" -> openApp(step.arguments.str("app_name"))
            "open_settings" -> openSettings(step.arguments.str("setting_type") ?: "general")
            "web_search" -> searchInternet(step.arguments.str("query"))
            "open_url" -> openWebsite(step.arguments.str("url"))
            "dial_number" -> openDialer(step.arguments.str("phone_number"))
            "prepare_sms" -> prepareSms(
                phoneNumber = step.arguments.str("phone_number"),
                body = step.arguments.str("message").orEmpty(),
            )
            "set_alarm" -> setAlarm(
                hour = step.arguments.int("hour") ?: 7,
                minute = step.arguments.int("minute") ?: 0,
                label = step.arguments.str("label") ?: "সুফাইরা অ্যালার্ম",
            )
            "set_timer" -> setTimer(
                seconds = step.arguments.int("seconds") ?: 60,
                label = step.arguments.str("label") ?: "সুফাইরা টাইমার",
            )
            "create_reminder" -> createReminder(
                title = step.arguments.str("title") ?: "সুফাইরা রিমাইন্ডার",
                minutesFromNow = step.arguments.int("minutes_from_now"),
                notes = step.arguments.str("notes"),
            )
            "get_datetime" -> readCurrentDateTime(step.arguments.str("mode") ?: "both")
            "adjust_device_setting" -> adjustDeviceSetting(step.arguments.str("setting").orEmpty())
            "ask_clarification" -> ActionExecutionResult(
                success = true,
                messageBn = step.arguments.str("question_bn") ?: "অনুগ্রহ করে বিস্তারিত বলুন।",
            )
            else -> ActionExecutionResult(
                success = false,
                messageBn = "দুঃখিত, '${step.toolName}' কাজটি অ্যান্ড্রয়েডে সমর্থিত নয়।",
            )
        }
    }

    private fun openApp(rawName: String?): ActionExecutionResult {
        val name = rawName?.trim().orEmpty()
        if (name.isEmpty()) {
            return ActionExecutionResult(false, "কোন অ্যাপ খুলতে হবে তা উল্লেখ করা হয়নি।")
        }
        val lower = name.lowercase(Locale.ROOT)
        if (lower.contains("setting") || lower.contains("সেটিং")) {
            return openSettings("general")
        }

        val pm = context.packageManager
        val knownPkg = knownAppPackages[lower]
        if (knownPkg != null) {
            val launchIntent = pm.getLaunchIntentForPackage(knownPkg)
            if (launchIntent != null) {
                return startIntent(launchIntent, "$name অ্যাপ খোলা হয়েছে।")
            }
        }

        // Dynamic lookup across launcher activities
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(mainIntent, 0)
            }
        }.getOrDefault(emptyList())

        val matched = apps.firstOrNull { info ->
            val label = info.loadLabel(pm).toString().lowercase(Locale.ROOT)
            label == lower || label.contains(lower) || lower.contains(label)
        }
        if (matched != null) {
            val launchIntent = pm.getLaunchIntentForPackage(matched.activityInfo.packageName)
            if (launchIntent != null) {
                val appLabel = matched.loadLabel(pm).toString()
                return startIntent(launchIntent, "$appLabel অ্যাপ খোলা হয়েছে।")
            }
        }

        return ActionExecutionResult(
            success = false,
            messageBn = "আপনার ফোনে '$name' অ্যাপটি ইনস্টল করা অবস্থায় পাওয়া যায়নি।",
        )
    }

    private fun openSettings(settingType: String): ActionExecutionResult {
        val action = when (settingType.lowercase(Locale.ROOT)) {
            "wifi" -> Settings.ACTION_WIFI_SETTINGS
            "bluetooth" -> Settings.ACTION_BLUETOOTH_SETTINGS
            "display" -> Settings.ACTION_DISPLAY_SETTINGS
            "sound" -> Settings.ACTION_SOUND_SETTINGS
            "battery" -> Settings.ACTION_BATTERY_SAVER_SETTINGS
            "location" -> Settings.ACTION_LOCATION_SOURCE_SETTINGS
            "app_details" -> Settings.ACTION_APPLICATION_DETAILS_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }
        val intent = Intent(action).apply {
            if (action == Settings.ACTION_APPLICATION_DETAILS_SETTINGS) {
                data = Uri.fromParts("package", context.packageName, null)
            }
        }
        return startIntent(intent, "অ্যান্ড্রয়েড সেটিংস খোলা হয়েছে।")
    }

    private fun searchInternet(rawQuery: String?): ActionExecutionResult {
        val query = rawQuery?.trim().orEmpty()
        if (query.isEmpty()) {
            return ActionExecutionResult(false, "সার্চ করার জন্য কোনো বিষয় পাওয়া যায়নি।")
        }
        val encoded = URLEncoder.encode(query, "UTF-8")
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$encoded"))
        return startIntent(intent, "'$query' লিখে ইন্টারনেটে সার্চ খোলা হয়েছে।")
    }

    private fun openWebsite(rawUrl: String?): ActionExecutionResult {
        val candidate = rawUrl?.trim().orEmpty()
        if (candidate.isEmpty()) {
            return ActionExecutionResult(false, "ওয়েবসাইটের ঠিকানা পাওয়া যায়নি।")
        }
        val normalized = if (candidate.startsWith("http://") || candidate.startsWith("https://")) {
            candidate
        } else {
            "https://$candidate"
        }
        val parsed = runCatching { Uri.parse(normalized) }.getOrNull()
        val scheme = parsed?.scheme?.lowercase(Locale.ROOT)
        if (parsed == null || (scheme != "https" && scheme != "http")) {
            return ActionExecutionResult(false, "নিরাপত্তার কারণে এই লিংকটি খোলা সম্ভব নয়।")
        }
        return startIntent(Intent(Intent.ACTION_VIEW, parsed), "$normalized ওয়েবসাইট খোলা হয়েছে।")
    }

    private fun openDialer(rawNumber: String?): ActionExecutionResult {
        val number = rawNumber?.trim().orEmpty()
        if (number.isEmpty()) {
            return ActionExecutionResult(false, "ফোন নম্বর পাওয়া যায়নি।")
        }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(number)}"))
        return startIntent(
            intent,
            "$number নম্বরটি ডায়ালারে প্রস্তুত করা হয়েছে। কল দিতে ডায়াল বাটনে চাপুন।",
        )
    }

    private fun prepareSms(phoneNumber: String?, body: String): ActionExecutionResult {
        val number = phoneNumber?.trim().orEmpty()
        if (number.isEmpty()) {
            return ActionExecutionResult(false, "এসএমএস পাঠানোর জন্য প্রাপকের নম্বর পাওয়া যায়নি।")
        }
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(number)}")).apply {
            putExtra("sms_body", body)
        }
        return startIntent(
            intent,
            "$number নম্বরে মেসেজ পাঠানোর জন্য মেসেজিং অ্যাপে ড্রাফট প্রস্তুত করা হয়েছে।",
        )
    }

    private fun setAlarm(hour: Int, minute: Int, label: String): ActionExecutionResult {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
            putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        return startIntent(
            intent,
            String.format(Locale.US, "%02d:%02d সময়ের জন্য অ্যালার্ম সেট করার স্ক্রিন খোলা হয়েছে।", hour, minute),
        )
    }

    private fun setTimer(seconds: Int, label: String): ActionExecutionResult {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds.coerceAtLeast(1))
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        return startIntent(intent, "$seconds সেকেন্ডের টাইমার প্রস্তুত করা হয়েছে।")
    }

    private fun createReminder(title: String, minutesFromNow: Int?, notes: String?): ActionExecutionResult {
        val nowMillis = System.currentTimeMillis()
        val startMillis = nowMillis + (minutesFromNow?.coerceAtLeast(1) ?: 30) * 60_000L
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
            if (!notes.isNullOrBlank()) {
                putExtra(CalendarContract.Events.DESCRIPTION, notes)
            }
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, startMillis + 30 * 60_000L)
        }
        return startIntent(intent, "'$title' রিমাইন্ডার যোগ করার জন্য ক্যালেন্ডার খোলা হয়েছে।")
    }

    private fun readCurrentDateTime(mode: String): ActionExecutionResult {
        val now = ZonedDateTime.now()
        val bnLocale = Locale.Builder().setLanguage("bn").setRegion("BD").build()
        val dateText = now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", bnLocale))
        val timeText = now.format(DateTimeFormatter.ofPattern("h:mm a", bnLocale))
        val msg = when (mode) {
            "date" -> "আজকের তারিখ হলো $dateText।"
            "time" -> "এখন সময় $timeText।"
            else -> "আজ $dateText এবং এখন সময় $timeText।"
        }
        return ActionExecutionResult(true, msg)
    }

    private fun adjustDeviceSetting(setting: String): ActionExecutionResult {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        return when (setting) {
            "volume_up" -> {
                audioManager?.adjustStreamVolume(
                    AudioManager.STREAM_MUSIC,
                    AudioManager.ADJUST_RAISE,
                    AudioManager.FLAG_SHOW_UI,
                )
                ActionExecutionResult(true, "মিডিয়া ভলিউম বাড়ানো হয়েছে।")
            }
            "volume_down" -> {
                audioManager?.adjustStreamVolume(
                    AudioManager.STREAM_MUSIC,
                    AudioManager.ADJUST_LOWER,
                    AudioManager.FLAG_SHOW_UI,
                )
                ActionExecutionResult(true, "মিডিয়া ভলিউম কমানো হয়েছে।")
            }
            "volume_mute" -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startIntent(Intent(Settings.Panel.ACTION_VOLUME), "ভলিউম নিয়ন্ত্রণ প্যানেল খোলা হয়েছে।")
                } else {
                    audioManager?.adjustStreamVolume(
                        AudioManager.STREAM_MUSIC,
                        AudioManager.ADJUST_MUTE,
                        AudioManager.FLAG_SHOW_UI,
                    )
                    ActionExecutionResult(true, "মিডিয়া সাউন্ড মিউট করা হয়েছে।")
                }
            }
            "brightness_panel" -> {
                if (Settings.System.canWrite(context)) {
                    startIntent(Intent(Settings.ACTION_DISPLAY_SETTINGS), "ডিসপ্লে ও ব্রাইটনেস সেটিংস খোলা হয়েছে।")
                } else {
                    val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                        data = Uri.parse("package:${context.packageName}")
                    }
                    startIntent(
                        intent,
                        "ব্রাইটনেস পরিবর্তনের জন্য সিস্টেম সেটিংস পরিবর্তনের অনুমতি প্রয়োজন। অনুমতি স্ক্রিন খোলা হয়েছে।",
                    )
                }
            }
            "flashlight_on", "flashlight_off" -> toggleFlashlight(enable = setting == "flashlight_on")
            "wifi_panel" -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startIntent(
                        Intent(Settings.Panel.ACTION_WIFI),
                        "অ্যান্ড্রয়েডের নিরাপত্তানীতির কারণে সরাসরি সুইচ না বদলে আপনার জন্য ওয়াই-ফাই প্যানেল খুলে দেওয়া হয়েছে।",
                    )
                } else {
                    openSettings("wifi")
                }
            }
            "internet_panel" -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startIntent(
                        Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY),
                        "আপনার জন্য ইন্টারনেট কানেক্টিভিটি প্যানেল খোলা হয়েছে।",
                    )
                } else {
                    openSettings("wifi")
                }
            }
            else -> ActionExecutionResult(false, "এই ডিভাইস সেটিংসটি স্বয়ংক্রিয়ভাবে পরিবর্তন করার অনুমতি নেই।")
        }
    }

    private fun toggleFlashlight(enable: Boolean): ActionExecutionResult {
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            ?: return ActionExecutionResult(false, "ফ্ল্যাশলাইট হার্ডওয়্যার পাওয়া যায়নি।")

        return runCatching {
            val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            if (cameraId == null) {
                ActionExecutionResult(false, "এই ডিভাইসে ফ্ল্যাশলাইট সমর্থিত নয়।")
            } else {
                cameraManager.setTorchMode(cameraId, enable)
                ActionExecutionResult(
                    true,
                    if (enable) "ফ্ল্যাশলাইট চালু করা হয়েছে।" else "ফ্ল্যাশলাইট বন্ধ করা হয়েছে।",
                )
            }
        }.getOrElse { err ->
            ActionExecutionResult(
                false,
                "ফ্ল্যাশলাইট নিয়ন্ত্রণ করা যায়নি: ${err.localizedMessage ?: "হার্ডওয়্যার ব্যস্ত"}",
            )
        }
    }

    private fun startIntent(intent: Intent, successMessageBn: String): ActionExecutionResult {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            val resolved = intent.resolveActivity(context.packageManager)
            if (resolved == null) {
                ActionExecutionResult(
                    success = false,
                    messageBn = "এই কাজটি করার মতো কোনো অ্যাপ আপনার ফোনে পাওয়া যায়নি।",
                )
            } else {
                context.startActivity(intent)
                ActionExecutionResult(true, successMessageBn)
            }
        }.getOrElse { err ->
            ActionExecutionResult(
                success = false,
                messageBn = "কাজটি শুরু করতে ব্যর্থ হয়েছে: ${err.localizedMessage ?: "অনুমতি বা অ্যাপ ত্রুটি"}",
            )
        }
    }

    private fun Map<String, JsonElement>.str(key: String): String? =
        this[key]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }

    private fun Map<String, JsonElement>.int(key: String): Int? =
        this[key]?.jsonPrimitive?.intOrNull
}
