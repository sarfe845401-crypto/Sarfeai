package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val SARFE_ADMIN_EMAIL = "sarfealam.mmm77@gmail.com"

enum class AppRoute(val route: String, val label: String, val shortLabel: String) {
    HOME("home", "Home", "Home"),
    CHAT("chat", "AI Chat", "Chat"),
    PHONE("phone", "Phone Control", "Phone"),
    SOCIAL("social", "Social Assistant", "Social"),
    MUSIC("music", "Music", "Music"),
    HISTORY("history", "History", "History"),
    SETTINGS("settings", "Settings", "Settings"),
    LICENSE("license", "License", "License")
}

enum class AssistantLanguage(val code: String, val displayName: String, val localeTag: String) {
    HINGLISH("hinglish", "Hinglish", "en-IN"),
    HINDI("hi", "हिंदी (Hindi)", "hi-IN"),
    ENGLISH("en", "English", "en-US");

    companion object {
        fun fromCode(code: String?): AssistantLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: HINGLISH
    }
}

enum class AssistantActionType {
    NONE,
    CALL_CONTACT,
    SEND_SMS,
    OPEN_APP,
    OPEN_SOCIAL,
    PLAY_MUSIC,
    PAUSE_MUSIC,
    NEXT_TRACK,
    PREV_TRACK,
    ADJUST_VOLUME,
    BATTERY_STATUS,
    DEVICE_INFO,
    OPEN_SETTINGS,
    DRAFT_POST,
    DRAFT_COMMENT;

    companion object {
        fun fromRaw(raw: String?): AssistantActionType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

enum class VoiceState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    ERROR
}

enum class SocialPlatform(
    val displayName: String,
    val packageName: String,
    val searchUrlPrefix: String,
    val homeUrl: String
) {
    INSTAGRAM("Instagram", "com.instagram.android", "https://www.instagram.com/", "https://www.instagram.com/"),
    FACEBOOK("Facebook", "com.facebook.katana", "https://www.facebook.com/search/top?q=", "https://www.facebook.com/"),
    YOUTUBE("YouTube", "com.google.android.youtube", "https://www.youtube.com/results?search_query=", "https://www.youtube.com/"),
    X("X (Twitter)", "com.twitter.android", "https://x.com/search?q=", "https://x.com/")
}

data class PendingAction(
    val type: AssistantActionType,
    val title: String,
    val description: String,
    val target: String = "",
    val message: String = "",
    val platform: String = "",
    val phoneNumber: String = "",
    val packageName: String = "",
    val requiresConfirmation: Boolean = true
)

data class StructuredAiResponse(
    val replyText: String,
    val language: String,
    val actionType: AssistantActionType,
    val target: String,
    val message: String,
    val platform: String,
    val requiresConfirmation: Boolean
)

data class ContactItem(
    val id: String,
    val name: String,
    val phoneNumber: String
)

data class InstalledAppItem(
    val label: String,
    val packageName: String,
    val category: String = "App"
)

data class DeviceTelemetry(
    val batteryPercent: Int = 0,
    val charging: Boolean = false,
    val batteryTempC: Float = 0f,
    val deviceModel: String = "",
    val manufacturer: String = "",
    val androidVersion: String = "",
    val sdkInt: Int = 0,
    val totalRamGb: Float = 0f,
    val freeStorageGb: Float = 0f,
    val musicVolume: Int = 0,
    val maxMusicVolume: Int = 15,
    val isOnline: Boolean = true
)

data class VoiceOption(
    val id: String,
    val displayName: String,
    val locale: String
)

// --- Firestore Data Models (All @Keep, @IgnoreExtraProperties, @DocumentId, default values) ---

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "User",
    val language: String = "hinglish",
    val voicePreference: String = "",
    val speechRate: Double = 1.0,
    val continuousMode: Boolean = false,
    val customPreferences: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val text: String = "",
    val language: String = "hinglish",
    val actionSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActivityLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val actionType: String = "INFO",
    val target: String = "",
    val status: String = "LAUNCHED",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LicenseBinding(
    @DocumentId val id: String = "",
    val userId: String = "",
    val licenseKeyHash: String = "",
    val planName: String = "",
    val status: String = "REVOKED",
    val deviceHash: String = "",
    val maxDevices: Long = 1L,
    val expiresAt: Timestamp? = null,
    @ServerTimestamp val activatedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LicenseRecord(
    @DocumentId val id: String = "",
    val planName: String = "Sarfe AI Pro",
    val status: String = "ACTIVE",
    val maxDevices: Long = 1L,
    val boundDevices: List<String> = emptyList(),
    val expiresAt: Timestamp? = null,
    val issuedBy: String = "",
    val label: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
