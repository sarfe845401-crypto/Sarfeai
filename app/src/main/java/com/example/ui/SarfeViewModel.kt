package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import android.view.KeyEvent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.SarfeAiEngine
import com.example.data.ActivityLog
import com.example.data.AssistantActionType
import com.example.data.AssistantLanguage
import com.example.data.ChatMessage
import com.example.data.ContactItem
import com.example.data.DeviceTelemetry
import com.example.data.InstalledAppItem
import com.example.data.LicenseBinding
import com.example.data.LicenseRecord
import com.example.data.PendingAction
import com.example.data.SARFE_ADMIN_EMAIL
import com.example.data.SarfeRepository
import com.example.data.SocialPlatform
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VoiceOption
import com.example.data.VoiceState
import com.example.phone.PhoneActionExecutor
import com.example.security.CryptoUtils
import com.example.voice.VoiceEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Date

private const val TAG = "SarfeViewModel"
private const val STOP_TIMEOUT_MS = 5000L

class SarfeViewModel(
    private val app: Application,
    private val repository: SarfeRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    val currentUserDisplayName: String
) : ViewModel() {

    private val aiEngine = SarfeAiEngine()
    val voiceEngine = VoiceEngine(app)
    val phoneExecutor = PhoneActionExecutor(app)
    val deviceHash: String = CryptoUtils.computeDeviceHash(app)
    val isVerifiedAdmin: Boolean =
        (Firebase.auth.currentUser?.isEmailVerified == true) &&
            currentUserEmail.equals(SARFE_ADMIN_EMAIL, ignoreCase = true)

    private var activeAiJob: Job? = null

    // --- Firestore Real-Time Streams (Two-Tier Error Unwrapping) ---

    val userProfileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { emit(handleStreamError(it, "Failed to load profile")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val messagesState: StateFlow<UiState<List<ChatMessage>>> = repository.observeMessages(currentUserId)
        .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
        .catch { emit(handleStreamError(it, "Failed to load chat history")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val activityLogsState: StateFlow<UiState<List<ActivityLog>>> = repository.observeActivityLogs(currentUserId)
        .map<List<ActivityLog>, UiState<List<ActivityLog>>> { UiState.Success(it) }
        .catch { emit(handleStreamError(it, "Failed to load activity log")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val licenseState: StateFlow<UiState<LicenseBinding?>> = repository.observeActiveLicense(currentUserId)
        .map<LicenseBinding?, UiState<LicenseBinding?>> { UiState.Success(it) }
        .catch { emit(handleStreamError(it, "Failed to check license status")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val adminLicensesState: StateFlow<UiState<List<LicenseRecord>>> = repository.observeAdminLicenses(currentUserId)
        .map<List<LicenseRecord>, UiState<List<LicenseRecord>>> { UiState.Success(it) }
        .catch { emit(handleStreamError(it, "Failed to load issued licenses")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Idle)

    // --- Interactive UI States ---

    private val _voiceState = MutableStateFlow(VoiceState.IDLE)
    val voiceState: StateFlow<VoiceState> = _voiceState.asStateFlow()

    val isListening: StateFlow<Boolean> = voiceEngine.isListening
    val isSpeaking: StateFlow<Boolean> = voiceEngine.isSpeaking
    val rmsLevel: StateFlow<Float> = voiceEngine.rmsLevel
    val partialTranscript: StateFlow<String> = voiceEngine.partialTranscript
    val availableVoices: StateFlow<List<VoiceOption>> = voiceEngine.availableVoices
    val voiceError: StateFlow<String?> = voiceEngine.lastError

    private val _streamingReply = MutableStateFlow("")
    val streamingReply: StateFlow<String> = _streamingReply.asStateFlow()

    private val _lastAssistantReply = MutableStateFlow(
        "Namaste! Main SARFE AI hoon. Kaise madad karoon?"
    )
    val lastAssistantReply: StateFlow<String> = _lastAssistantReply.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    private val _pendingAction = MutableStateFlow<PendingAction?>(null)
    val pendingAction: StateFlow<PendingAction?> = _pendingAction.asStateFlow()

    private val _telemetry = MutableStateFlow(phoneExecutor.readDeviceTelemetry())
    val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

    private val _contacts = MutableStateFlow<List<ContactItem>>(emptyList())
    val contacts: StateFlow<List<ContactItem>> = _contacts.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppItem>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppItem>> = _installedApps.asStateFlow()

    private val _socialDraft = MutableStateFlow("")
    val socialDraft: StateFlow<String> = _socialDraft.asStateFlow()

    private val _socialDraftLoading = MutableStateFlow(false)
    val socialDraftLoading: StateFlow<Boolean> = _socialDraftLoading.asStateFlow()

    private val _licenseActionLoading = MutableStateFlow(false)
    val licenseActionLoading: StateFlow<Boolean> = _licenseActionLoading.asStateFlow()

    private val _licenseFeedback = MutableStateFlow<String?>(null)
    val licenseFeedback: StateFlow<String?> = _licenseFeedback.asStateFlow()

    private val _lastIssuedKey = MutableStateFlow<String?>(null)
    val lastIssuedKey: StateFlow<String?> = _lastIssuedKey.asStateFlow()

    private val _automationHalted = MutableStateFlow(false)
    val automationHalted: StateFlow<Boolean> = _automationHalted.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, currentUserDisplayName)
        }
        refreshTelemetry()
        refreshInstalledApps()
        observeVoiceFlags()
    }

    private fun observeVoiceFlags() {
        viewModelScope.launch {
            voiceEngine.isListening.collect { listening ->
                if (listening) _voiceState.value = VoiceState.LISTENING
                else if (_voiceState.value == VoiceState.LISTENING) _voiceState.value = VoiceState.IDLE
            }
        }
        viewModelScope.launch {
            voiceEngine.isSpeaking.collect { speaking ->
                if (speaking) _voiceState.value = VoiceState.SPEAKING
                else if (_voiceState.value == VoiceState.SPEAKING) _voiceState.value = VoiceState.IDLE
            }
        }
        viewModelScope.launch {
            voiceEngine.lastError.collect { err ->
                if (!err.isNullOrBlank()) {
                    _errorBanner.value = err
                    _voiceState.value = VoiceState.ERROR
                }
            }
        }
    }

    private fun handleStreamError(error: Throwable, fallback: String): UiState.Error {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, fallback, root)
        return UiState.Error(root.localizedMessage ?: fallback)
    }

    fun currentProfile(): UserProfile =
        (userProfileState.value as? UiState.Success)?.data ?: UserProfile(
            userId = currentUserId,
            displayName = currentUserDisplayName.ifBlank { "Sarfe User" }
        )

    fun currentLanguage(): AssistantLanguage =
        AssistantLanguage.fromCode(currentProfile().language)

    fun isLicenseActive(binding: LicenseBinding?): Boolean {
        if (binding == null) return false
        val expires = binding.expiresAt?.toDate() ?: return false
        return binding.status == "ACTIVE" &&
            expires.after(Date()) &&
            binding.deviceHash == deviceHash
    }

    fun refreshTelemetry() {
        _telemetry.value = phoneExecutor.readDeviceTelemetry()
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _installedApps.value = phoneExecutor.listInstalledApps()
        }
    }

    fun clearBanners() {
        _statusBanner.value = null
        _errorBanner.value = null
        voiceEngine.clearError()
        if (_voiceState.value == VoiceState.ERROR) _voiceState.value = VoiceState.IDLE
    }

    fun clearLicenseFeedback() {
        _licenseFeedback.value = null
    }

    // --- License Operations ---

    fun activateLicense(key: String) {
        viewModelScope.launch {
            _licenseActionLoading.value = true
            _licenseFeedback.value = null
            val res = repository.activateLicense(currentUserId, key, deviceHash)
            _licenseActionLoading.value = false
            res.onSuccess { binding ->
                _licenseFeedback.value = "Activated ${binding.planName} on this device."
                repository.logActivity(
                    currentUserId, "LICENSE_ACTIVATE", binding.planName,
                    "CONFIRMED", "Device ${CryptoUtils.shortHash(deviceHash)} bound securely."
                )
            }.onFailure { err ->
                _licenseFeedback.value = err.localizedMessage ?: "License activation failed."
            }
        }
    }

    fun verifyActiveLicense() {
        val current = (licenseState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _licenseActionLoading.value = true
            val res = repository.verifyExistingLicense(currentUserId, current, deviceHash)
            _licenseActionLoading.value = false
            res.onSuccess { status ->
                _licenseFeedback.value = "Server verification complete: $status"
            }.onFailure { err ->
                _licenseFeedback.value = err.localizedMessage ?: "Could not reach license server."
            }
        }
    }

    fun issueLicenseKeyAsAdmin(planName: String, validDays: Int, maxDevices: Int, label: String) {
        val newKey = CryptoUtils.generateFormattedLicenseKey()
        viewModelScope.launch {
            _licenseActionLoading.value = true
            val res = repository.issueLicenseAsAdmin(newKey, planName, validDays, maxDevices, label)
            _licenseActionLoading.value = false
            res.onSuccess { issued ->
                _lastIssuedKey.value = issued
                _licenseFeedback.value = "Issued license key: $issued"
                repository.logActivity(
                    currentUserId, "LICENSE_ISSUE", planName,
                    "CONFIRMED", "Issued $validDays-day license ($maxDevices device(s))."
                )
            }.onFailure { err ->
                _licenseFeedback.value = err.localizedMessage ?: "Failed to issue license."
            }
        }
    }

    fun toggleLicenseStatusAsAdmin(keyHash: String, newStatus: String) {
        viewModelScope.launch {
            val res = repository.setLicenseStatusAsAdmin(keyHash, newStatus)
            res.onSuccess {
                _statusBanner.value = "License status updated to $newStatus."
            }.onFailure { err ->
                _errorBanner.value = err.localizedMessage ?: "Unable to update license status."
            }
        }
    }

    // --- Voice & Command Brain ---

    fun startVoiceCommand(fromChat: Boolean = false) {
        _automationHalted.value = false
        voiceEngine.clearError()
        val lang = currentLanguage()
        voiceEngine.startListening(lang) { transcript ->
            if (fromChat) sendChatMessage(transcript, speakReply = true)
            else runSmartCommand(transcript)
        }
    }

    fun interruptAndSpeak() {
        _automationHalted.value = false
        activeAiJob?.cancel()
        voiceEngine.interruptAndListen(currentLanguage()) { transcript ->
            runSmartCommand(transcript)
        }
    }

    fun stopSpeaking() {
        voiceEngine.stopSpeaking()
    }

    fun stopAllAutomation() {
        _automationHalted.value = true
        activeAiJob?.cancel()
        activeAiJob = null
        voiceEngine.stopAll()
        _pendingAction.value = null
        _streamingReply.value = ""
        _voiceState.value = VoiceState.IDLE
        _statusBanner.value = "All assistant voice & pending actions stopped."
        viewModelScope.launch {
            repository.logActivity(
                currentUserId, "STOP_ALL", "Assistant",
                "STOPPED", "Emergency stop halted speech, listening, and pending actions."
            )
        }
    }

    fun runSmartCommand(commandText: String) {
        val text = commandText.trim()
        if (text.isEmpty()) return
        if (!phoneExecutor.isNetworkAvailable()) {
            _errorBanner.value = "No internet connection. Please reconnect to use Sarfe AI."
            return
        }
        _automationHalted.value = false
        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            clearBanners()
            _voiceState.value = VoiceState.THINKING
            refreshTelemetry()
            val profile = currentProfile()
            val lang = AssistantLanguage.fromCode(profile.language)
            repository.addMessage(currentUserId, "user", text, lang.code)

            try {
                val res = aiEngine.parseAndRespond(
                    userCommand = text,
                    language = lang,
                    customPreferences = profile.customPreferences,
                    deviceSummary = telemetrySummary()
                )
                _lastAssistantReply.value = res.replyText
                val actionNote = if (res.actionType != AssistantActionType.NONE) {
                    "${res.actionType.name}${if (res.target.isNotBlank()) ": ${res.target}" else ""}"
                } else null
                repository.addMessage(currentUserId, "assistant", res.replyText, res.language, actionNote)

                handleStructuredAction(res.actionType, res.target, res.message, res.platform, res.requiresConfirmation)

                val continuous = profile.continuousMode
                voiceEngine.speak(
                    text = res.replyText,
                    language = AssistantLanguage.fromCode(res.language),
                    voiceId = profile.voicePreference,
                    speed = profile.speechRate.toFloat(),
                    onDone = {
                        if (continuous && !_automationHalted.value && _pendingAction.value == null) {
                            viewModelScope.launch { startVoiceCommand(fromChat = false) }
                        }
                    }
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Smart command timed out", e)
                _errorBanner.value = "Sarfe AI timed out. Please try again."
                _voiceState.value = VoiceState.ERROR
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Smart command failed", e)
                _errorBanner.value = e.localizedMessage ?: "Sarfe AI encountered an error."
                _voiceState.value = VoiceState.ERROR
            }
        }
    }

    fun sendChatMessage(prompt: String, speakReply: Boolean = false) {
        val text = prompt.trim()
        if (text.isEmpty()) return
        if (!phoneExecutor.isNetworkAvailable()) {
            _errorBanner.value = "No internet connection. Please check your network."
            return
        }
        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            clearBanners()
            _voiceState.value = VoiceState.THINKING
            _streamingReply.value = ""
            refreshTelemetry()
            val profile = currentProfile()
            val lang = AssistantLanguage.fromCode(profile.language)
            val existingHistory = (messagesState.value as? UiState.Success)?.data.orEmpty()
            repository.addMessage(currentUserId, "user", text, lang.code)

            try {
                var finalReply = ""
                aiEngine.streamChat(
                    history = existingHistory,
                    userPrompt = text,
                    language = lang,
                    customPreferences = profile.customPreferences,
                    deviceSummary = telemetrySummary()
                ).collect { partial ->
                    finalReply = partial
                    _streamingReply.value = partial
                }
                _streamingReply.value = ""
                _lastAssistantReply.value = finalReply
                repository.addMessage(currentUserId, "assistant", finalReply, lang.code)
                if (speakReply) {
                    voiceEngine.speak(finalReply, lang, profile.voicePreference, profile.speechRate.toFloat())
                } else {
                    _voiceState.value = VoiceState.IDLE
                }
            } catch (e: TimeoutCancellationException) {
                _streamingReply.value = ""
                _errorBanner.value = "AI response timed out. Please try again."
                _voiceState.value = VoiceState.ERROR
            } catch (e: CancellationException) {
                _streamingReply.value = ""
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat streaming failed", e)
                _streamingReply.value = ""
                _errorBanner.value = e.localizedMessage ?: "Failed to get AI response."
                _voiceState.value = VoiceState.ERROR
            }
        }
    }

    private fun handleStructuredAction(
        type: AssistantActionType,
        target: String,
        message: String,
        platform: String,
        requiresConfirmation: Boolean
    ) {
        when (type) {
            AssistantActionType.NONE -> Unit
            AssistantActionType.BATTERY_STATUS -> {
                refreshTelemetry()
                val t = _telemetry.value
                _statusBanner.value = "Battery: ${t.batteryPercent}% (${if (t.charging) "Charging" else "On battery"}, ${t.batteryTempC}°C)"
            }
            AssistantActionType.DEVICE_INFO -> {
                refreshTelemetry()
                val t = _telemetry.value
                _statusBanner.value = "${t.manufacturer} ${t.deviceModel} · Android ${t.androidVersion}"
            }
            AssistantActionType.PLAY_MUSIC -> sendMediaCommand(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, "Play/Pause")
            AssistantActionType.PAUSE_MUSIC -> sendMediaCommand(KeyEvent.KEYCODE_MEDIA_PAUSE, "Pause")
            AssistantActionType.NEXT_TRACK -> sendMediaCommand(KeyEvent.KEYCODE_MEDIA_NEXT, "Next Track")
            AssistantActionType.PREV_TRACK -> sendMediaCommand(KeyEvent.KEYCODE_MEDIA_PREVIOUS, "Previous Track")
            AssistantActionType.ADJUST_VOLUME -> {
                val cur = _telemetry.value.musicVolume
                val next = if (target.contains("down", true) || target.contains("kam", true)) cur - 2 else cur + 2
                setMusicVolume(next)
            }
            AssistantActionType.OPEN_SETTINGS -> openSetting(target.ifBlank { "general" })
            AssistantActionType.OPEN_APP -> {
                val appTarget = target.ifBlank { platform }
                if (appTarget.isNotBlank()) launchAppByName(appTarget)
            }
            AssistantActionType.OPEN_SOCIAL -> {
                val social = resolveSocialPlatform(platform.ifBlank { target })
                openSocialPlatform(social, if (target.equals(social.displayName, true)) "" else target)
            }
            AssistantActionType.CALL_CONTACT -> {
                val matched = _contacts.value.firstOrNull {
                    target.isNotBlank() && it.name.contains(target, ignoreCase = true)
                }
                val num = matched?.phoneNumber ?: target.filter { it.isDigit() || it == '+' }
                _pendingAction.value = PendingAction(
                    type = type,
                    title = "Confirm Phone Call",
                    description = "Sarfe AI will open your phone dialer so you can place this call safely.",
                    target = matched?.name ?: target.ifBlank { "Contact" },
                    phoneNumber = num,
                    requiresConfirmation = true
                )
            }
            AssistantActionType.SEND_SMS -> {
                val matched = _contacts.value.firstOrNull {
                    target.isNotBlank() && it.name.contains(target, ignoreCase = true)
                }
                val num = matched?.phoneNumber ?: target.filter { it.isDigit() || it == '+' }
                _pendingAction.value = PendingAction(
                    type = type,
                    title = "Confirm SMS Draft",
                    description = "Review recipient and message before opening your SMS app.",
                    target = matched?.name ?: target.ifBlank { "Recipient" },
                    phoneNumber = num,
                    message = message,
                    requiresConfirmation = true
                )
            }
            AssistantActionType.DRAFT_POST, AssistantActionType.DRAFT_COMMENT -> {
                val social = resolveSocialPlatform(platform.ifBlank { target })
                _socialDraft.value = message
                if (requiresConfirmation && message.isNotBlank()) {
                    _pendingAction.value = PendingAction(
                        type = type,
                        title = "Confirm Social Draft",
                        description = "Review your draft before opening ${social.displayName} share sheet.",
                        target = social.displayName,
                        platform = social.name,
                        message = message,
                        requiresConfirmation = true
                    )
                }
            }
        }
    }

    fun confirmPendingAction() {
        val action = _pendingAction.value ?: return
        _pendingAction.value = null
        val result: Result<String> = when (action.type) {
            AssistantActionType.CALL_CONTACT -> {
                if (action.phoneNumber.isBlank()) {
                    Result.failure(IllegalArgumentException("Please select a contact or enter a phone number first."))
                } else {
                    phoneExecutor.openDialer(action.phoneNumber)
                }
            }
            AssistantActionType.SEND_SMS -> phoneExecutor.composeSms(action.phoneNumber, action.message)
            AssistantActionType.OPEN_APP -> phoneExecutor.launchAppByPackage(action.packageName, action.target)
            AssistantActionType.DRAFT_POST, AssistantActionType.DRAFT_COMMENT -> {
                val p = runCatching { SocialPlatform.valueOf(action.platform) }.getOrDefault(SocialPlatform.INSTAGRAM)
                phoneExecutor.shareDraftToSocial(p, action.message)
            }
            else -> Result.success("Confirmed")
        }
        result.onSuccess { msg ->
            _statusBanner.value = msg
            viewModelScope.launch {
                repository.logActivity(currentUserId, action.type.name, action.target, "CONFIRMED", msg)
            }
        }.onFailure { err ->
            val msg = err.localizedMessage ?: "Action could not be launched."
            _errorBanner.value = msg
            viewModelScope.launch {
                repository.logActivity(currentUserId, action.type.name, action.target, "FAILED", msg)
            }
        }
    }

    fun cancelPendingAction() {
        val action = _pendingAction.value ?: return
        _pendingAction.value = null
        viewModelScope.launch {
            repository.logActivity(
                currentUserId, action.type.name, action.target,
                "CANCELLED", "Cancelled by user before execution."
            )
        }
    }

    // --- Direct Phone, Music & Social Actions ---

    fun searchContacts(query: String) {
        val res = phoneExecutor.searchContacts(query)
        res.onSuccess { _contacts.value = it }
            .onFailure { _errorBanner.value = it.localizedMessage ?: "Contacts permission required." }
    }

    fun requestCallConfirmation(name: String, phoneNumber: String) {
        _pendingAction.value = PendingAction(
            type = AssistantActionType.CALL_CONTACT,
            title = "Confirm Call",
            description = "Open the Android dialer with this number? No hidden calls are ever placed.",
            target = name,
            phoneNumber = phoneNumber
        )
    }

    fun requestSmsConfirmation(recipient: String, phoneNumber: String, message: String) {
        _pendingAction.value = PendingAction(
            type = AssistantActionType.SEND_SMS,
            title = "Confirm SMS",
            description = "Open your default SMS app with this prefilled message?",
            target = recipient,
            phoneNumber = phoneNumber,
            message = message
        )
    }

    fun launchApp(appItem: InstalledAppItem) {
        phoneExecutor.launchAppByPackage(appItem.packageName, appItem.label)
            .onSuccess { msg ->
                _statusBanner.value = msg
                viewModelScope.launch {
                    repository.logActivity(currentUserId, "OPEN_APP", appItem.label, "LAUNCHED", msg)
                }
            }
            .onFailure { err ->
                _errorBanner.value = err.localizedMessage ?: "Failed to launch app."
            }
    }

    fun launchAppByName(name: String) {
        phoneExecutor.launchAppByName(name)
            .onSuccess { msg ->
                _statusBanner.value = msg
                viewModelScope.launch {
                    repository.logActivity(currentUserId, "OPEN_APP", name, "LAUNCHED", msg)
                }
            }
            .onFailure { err ->
                val msg = err.localizedMessage ?: "$name is not installed."
                _errorBanner.value = msg
                viewModelScope.launch {
                    repository.logActivity(currentUserId, "OPEN_APP", name, "FAILED", msg)
                }
            }
    }

    fun openSetting(settingKey: String) {
        phoneExecutor.openSystemSetting(settingKey)
            .onSuccess { msg ->
                _statusBanner.value = msg
                viewModelScope.launch {
                    repository.logActivity(currentUserId, "OPEN_SETTINGS", settingKey, "LAUNCHED", msg)
                }
            }
            .onFailure { _errorBanner.value = it.localizedMessage ?: "Unable to open setting." }
    }

    fun sendMediaCommand(keyCode: Int, label: String) {
        phoneExecutor.sendMediaKey(keyCode, label)
            .onSuccess { msg ->
                _statusBanner.value = msg
                viewModelScope.launch {
                    repository.logActivity(currentUserId, "MEDIA_CONTROL", label, "LAUNCHED", msg)
                }
            }
            .onFailure { _errorBanner.value = it.localizedMessage ?: "Media control failed." }
    }

    fun setMusicVolume(level: Int) {
        phoneExecutor.setMusicVolume(level).onSuccess { newLevel ->
            _telemetry.value = _telemetry.value.copy(musicVolume = newLevel)
        }
    }

    fun openSocialPlatform(platform: SocialPlatform, query: String = "") {
        phoneExecutor.openSocialPlatform(platform, query)
            .onSuccess { msg ->
                _statusBanner.value = msg
                viewModelScope.launch {
                    repository.logActivity(currentUserId, "OPEN_SOCIAL", platform.displayName, "LAUNCHED", msg)
                }
            }
            .onFailure { _errorBanner.value = it.localizedMessage ?: "Could not open ${platform.displayName}." }
    }

    fun generateSocialDraft(platform: SocialPlatform, draftType: String, topic: String) {
        if (topic.isBlank()) {
            _errorBanner.value = "Please enter a topic for your draft."
            return
        }
        viewModelScope.launch {
            _socialDraftLoading.value = true
            try {
                val text = aiEngine.generateSocialDraft(platform.displayName, draftType, topic, currentLanguage())
                _socialDraft.value = text
                repository.logActivity(
                    currentUserId, "DRAFT_$draftType", platform.displayName,
                    "CONFIRMED", "Generated $draftType draft via Gemini."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorBanner.value = e.localizedMessage ?: "Failed to generate draft."
            } finally {
                _socialDraftLoading.value = false
            }
        }
    }

    fun updateSocialDraft(newText: String) {
        _socialDraft.value = newText
    }

    fun shareSocialDraft(platform: SocialPlatform, mediaUri: Uri?) {
        val text = _socialDraft.value.trim()
        if (text.isEmpty() && mediaUri == null) {
            _errorBanner.value = "Write or generate a draft first."
            return
        }
        phoneExecutor.shareDraftToSocial(platform, text, mediaUri)
            .onSuccess { msg ->
                _statusBanner.value = msg
                viewModelScope.launch {
                    repository.logActivity(currentUserId, "SHARE_SOCIAL", platform.displayName, "LAUNCHED", msg)
                }
            }
            .onFailure { _errorBanner.value = it.localizedMessage ?: "Failed to share draft." }
    }

    // --- Settings & History ---

    fun savePreferences(
        displayName: String,
        language: AssistantLanguage,
        voicePreference: String,
        speechRate: Double,
        continuousMode: Boolean,
        customPreferences: String
    ) {
        viewModelScope.launch {
            val res = repository.updatePreferences(
                currentUserId, displayName, language, voicePreference, speechRate, continuousMode, customPreferences
            )
            res.onSuccess {
                _statusBanner.value = "Preferences saved to cloud profile."
            }.onFailure {
                _errorBanner.value = it.localizedMessage ?: "Failed to save preferences."
            }
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            repository.clearMessages(currentUserId)
                .onSuccess { _statusBanner.value = "Conversation history cleared." }
                .onFailure { _errorBanner.value = it.localizedMessage ?: "Failed to clear history." }
        }
    }

    fun clearActivityLogs() {
        viewModelScope.launch {
            repository.clearActivityLogs(currentUserId)
                .onSuccess { _statusBanner.value = "Activity log cleared." }
                .onFailure { _errorBanner.value = it.localizedMessage ?: "Failed to clear log." }
        }
    }

    private fun telemetrySummary(): String {
        val t = _telemetry.value
        return "Battery ${t.batteryPercent}% (${if (t.charging) "charging" else "not charging"}), " +
            "${t.manufacturer} ${t.deviceModel}, Android ${t.androidVersion}, " +
            "Volume ${t.musicVolume}/${t.maxMusicVolume}, RAM ${"%.1f".format(t.totalRamGb)}GB, " +
            "Free storage ${"%.1f".format(t.freeStorageGb)}GB."
    }

    private fun resolveSocialPlatform(raw: String): SocialPlatform {
        val low = raw.lowercase()
        return when {
            low.contains("insta") -> SocialPlatform.INSTAGRAM
            low.contains("face") || low.contains("fb") -> SocialPlatform.FACEBOOK
            low.contains("you") || low.contains("yt") -> SocialPlatform.YOUTUBE
            low.contains("twit") || low == "x" -> SocialPlatform.X
            else -> SocialPlatform.YOUTUBE
        }
    }

    override fun onCleared() {
        super.onCleared()
        activeAiJob?.cancel()
        voiceEngine.release()
    }
}
