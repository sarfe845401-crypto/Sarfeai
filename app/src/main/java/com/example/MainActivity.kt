package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dangerous
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.performSignOut
import com.example.data.AppRoute
import com.example.data.SarfeRepository
import com.example.data.UiState
import com.example.security.configureAppCheck
import com.example.ui.SarfeViewModel
import com.example.ui.components.ActionConfirmationDialog
import com.example.ui.components.PermissionRationaleDialog
import com.example.ui.components.StatusPill
import com.example.ui.screens.AuthWelcomeScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LicenseGateScreen
import com.example.ui.screens.LicenseScreen
import com.example.ui.screens.MusicScreen
import com.example.ui.screens.PhoneControlScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SocialScreen
import com.example.ui.theme.CoralStop
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SarfeAITheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE setContent or ViewModels
        configureAppCheck(this, intent)

        // STEP 2: Enable edge-to-edge rendering
        enableEdgeToEdge()

        // STEP 3: Render Compose UI
        setContent {
            SarfeAITheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SarfeRoot()
                }
            }
        }
    }
}

@Composable
private fun SarfeRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthWelcomeScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            val viewModel: SarfeViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val dbId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(dbId)
                        SarfeViewModel(
                            app = app,
                            repository = SarfeRepository(db),
                            currentUserId = user.uid,
                            currentUserEmail = user.email.orEmpty(),
                            currentUserDisplayName = user.displayName.orEmpty()
                        )
                    }
                }
            )
            AuthenticatedSarfeApp(viewModel = viewModel)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedSarfeApp(viewModel: SarfeViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val licenseState by viewModel.licenseState.collectAsStateWithLifecycle()
    val pendingAction by viewModel.pendingAction.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val errorBanner by viewModel.errorBanner.collectAsStateWithLifecycle()

    var currentRoute by remember { mutableStateOf(AppRoute.HOME) }
    var showMicRationale by remember { mutableStateOf(false) }
    var showContactsRationale by remember { mutableStateOf(false) }
    var listenFromChatAfterGrant by remember { mutableStateOf(false) }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.startVoiceCommand(fromChat = listenFromChatAfterGrant)
    }
    val contactsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.searchContacts("")
    }

    val requestMic: (Boolean) -> Unit = { fromChat ->
        listenFromChatAfterGrant = fromChat
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (hasPerm) viewModel.startVoiceCommand(fromChat = fromChat)
        else showMicRationale = true
    }

    val requestContacts: () -> Unit = {
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED
        if (!hasPerm) showContactsRationale = true
    }

    val onSignOut: () -> Unit = {
        viewModel.stopAllAutomation()
        performSignOut(credentialManager, scope)
    }

    // 1. License Gate Check
    when (val ls = licenseState) {
        is UiState.Loading, is UiState.Idle -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBlack),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(color = ElectricBlue)
                    Text("Verifying Sarfe AI license…", style = MaterialTheme.typography.bodyMedium)
                }
            }
            return
        }
        is UiState.Error -> {
            LicenseGateScreen(viewModel = viewModel, onSignOut = onSignOut)
            return
        }
        is UiState.Success -> {
            if (!viewModel.isLicenseActive(ls.data)) {
                LicenseGateScreen(viewModel = viewModel, onSignOut = onSignOut)
                return
            }
        }
    }

    // 2. BackHandler returns secondary tabs to Home
    if (currentRoute != AppRoute.HOME) {
        BackHandler { currentRoute = AppRoute.HOME }
    }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val primaryTabs = listOf(
        AppRoute.HOME,
        AppRoute.CHAT,
        AppRoute.PHONE,
        AppRoute.SOCIAL,
        AppRoute.MUSIC
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet(
                    drawerContainerColor = ObsidianSurface,
                    drawerContentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        StatusPill(label = "LICENSE ACTIVE", color = EmeraldOnline)
                        Spacer(Modifier.height(10.dp))
                        Text("SARFE AI", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Developed by SARFE ALAM",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider(color = ObsidianBorder)
                    Spacer(Modifier.height(8.dp))
                    AppRoute.entries.forEach { dest ->
                        NavigationDrawerItem(
                            icon = { Icon(routeIcon(dest), contentDescription = null) },
                            label = { Text(dest.label) },
                            selected = currentRoute == dest,
                            onClick = {
                                currentRoute = dest
                                scope.launch { drawerState.close() }
                            },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = ElectricBlue.copy(alpha = 0.16f),
                                selectedIconColor = ElectricBlue,
                                selectedTextColor = ElectricBlue
                            ),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (isExpanded) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        Spacer(Modifier.height(12.dp))
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = "Sarfe AI", tint = ElectricBlue)
                        Spacer(Modifier.height(16.dp))
                        AppRoute.entries.forEach { dest ->
                            NavigationRailItem(
                                selected = currentRoute == dest,
                                onClick = { currentRoute = dest },
                                icon = { Icon(routeIcon(dest), contentDescription = dest.label) },
                                label = { Text(dest.shortLabel) }
                            )
                        }
                    }
                }

                Scaffold(
                    containerColor = ObsidianBlack,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    topBar = {
                        TopAppBar(
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = if (currentRoute == AppRoute.HOME) "SARFE AI" else currentRoute.label,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            },
                            navigationIcon = {
                                if (!isExpanded) {
                                    IconButton(
                                        onClick = { scope.launch { drawerState.open() } },
                                        modifier = Modifier.testTag("open_menu_button")
                                    ) {
                                        Icon(Icons.Rounded.Menu, contentDescription = "Open menu")
                                    }
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { viewModel.stopAllAutomation() },
                                    modifier = Modifier.testTag("topbar_stop_all_button")
                                ) {
                                    Icon(Icons.Rounded.Dangerous, contentDescription = "Stop all automation", tint = CoralStop)
                                }
                                IconButton(onClick = { currentRoute = AppRoute.SETTINGS }) {
                                    Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = ElectricBlue)
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = ObsidianBlack.copy(alpha = 0.92f)
                            )
                        )
                    },
                    bottomBar = {
                        if (!isExpanded) {
                            NavigationBar(
                                containerColor = ObsidianSurface,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                primaryTabs.forEach { tab ->
                                    NavigationBarItem(
                                        selected = currentRoute == tab,
                                        onClick = { currentRoute = tab },
                                        icon = { Icon(routeIcon(tab), contentDescription = tab.label) },
                                        label = { Text(tab.shortLabel) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = ElectricBlue,
                                            selectedTextColor = ElectricBlue,
                                            indicatorColor = ElectricBlue.copy(alpha = 0.16f)
                                        ),
                                        modifier = Modifier.testTag("nav_${tab.route}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(ObsidianBlack, Color(0xFF080D1F), ObsidianBlack)
                                )
                            )
                            .padding(innerPadding)
                    ) {
                        // Transient status/error banners
                        if (!errorBanner.isNullOrBlank()) {
                            BannerBar(errorBanner.orEmpty(), CoralStop) { viewModel.clearBanners() }
                        } else if (!statusBanner.isNullOrBlank()) {
                            BannerBar(statusBanner.orEmpty(), EmeraldOnline) { viewModel.clearBanners() }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            when (currentRoute) {
                                AppRoute.HOME -> HomeScreen(
                                    viewModel = viewModel,
                                    onRequestMicAndListen = { requestMic(false) },
                                    onNavigate = { currentRoute = it }
                                )
                                AppRoute.CHAT -> ChatScreen(
                                    viewModel = viewModel,
                                    onRequestMicAndListen = { requestMic(true) }
                                )
                                AppRoute.PHONE -> PhoneControlScreen(
                                    viewModel = viewModel,
                                    onRequestContactsPermission = requestContacts
                                )
                                AppRoute.SOCIAL -> SocialScreen(viewModel = viewModel)
                                AppRoute.MUSIC -> MusicScreen(viewModel = viewModel)
                                AppRoute.HISTORY -> HistoryScreen(viewModel = viewModel)
                                AppRoute.SETTINGS -> SettingsScreen(
                                    viewModel = viewModel,
                                    onRequestMicPermission = { requestMic(false) },
                                    onRequestContactsPermission = requestContacts,
                                    onSignOut = onSignOut
                                )
                                AppRoute.LICENSE -> LicenseScreen(viewModel = viewModel)
                            }
                        }
                    }
                }
            }
        }
    }

    // Confirmation Dialog for Consequential Actions (Calls, SMS, Draft Share)
    pendingAction?.let { act ->
        ActionConfirmationDialog(
            action = act,
            onConfirm = { viewModel.confirmPendingAction() },
            onDismiss = { viewModel.cancelPendingAction() }
        )
    }

    if (showMicRationale) {
        PermissionRationaleDialog(
            title = "Microphone Access",
            reason = "Sarfe AI uses your microphone only when you tap the orb or mic button to transcribe Hindi, English, or Hinglish voice commands.",
            onAllow = {
                showMicRationale = false
                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            onDismiss = { showMicRationale = false }
        )
    }

    if (showContactsRationale) {
        PermissionRationaleDialog(
            title = "Contacts Access",
            reason = "Sarfe AI reads contacts solely to help you find a recipient before opening the Android dialer or SMS composer with your confirmation.",
            onAllow = {
                showContactsRationale = false
                contactsLauncher.launch(Manifest.permission.READ_CONTACTS)
            },
            onDismiss = { showContactsRationale = false }
        )
    }
}

@Composable
private fun BannerBar(message: String, color: Color, onDismiss: () -> Unit) {
    Surface(
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = color,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = color, modifier = Modifier.size(18.dp))
            }
        }
    }
}

private fun routeIcon(route: AppRoute): ImageVector = when (route) {
    AppRoute.HOME -> Icons.Rounded.Home
    AppRoute.CHAT -> Icons.AutoMirrored.Rounded.Chat
    AppRoute.PHONE -> Icons.Rounded.PhoneAndroid
    AppRoute.SOCIAL -> Icons.Rounded.Share
    AppRoute.MUSIC -> Icons.Rounded.MusicNote
    AppRoute.HISTORY -> Icons.Rounded.History
    AppRoute.SETTINGS -> Icons.Rounded.Settings
    AppRoute.LICENSE -> Icons.Rounded.VerifiedUser
}
