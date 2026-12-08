package com.supakeyboard.neuralkey.ui.settings

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.supakeyboard.neuralkey.BuildConfig
import com.supakeyboard.neuralkey.NeuralKeyApplication
import com.supakeyboard.neuralkey.data.network.GeminiApiClient
import com.supakeyboard.neuralkey.data.preferences.AiProvider
import com.supakeyboard.neuralkey.data.preferences.KeyboardPreferences
import com.supakeyboard.neuralkey.data.preferences.SettingsBackupManager
import com.supakeyboard.neuralkey.data.update.AppUpdateInfo
import com.supakeyboard.neuralkey.data.update.GitHubReleaseUpdater
import com.supakeyboard.neuralkey.ime.clipboard.ScreenshotFinder
import com.supakeyboard.neuralkey.ime.haptics.HapticManager
import com.supakeyboard.neuralkey.ime.mvi.OneHandedMode
import com.supakeyboard.neuralkey.ime.theme.KeyboardThemes
import com.supakeyboard.neuralkey.ime.typing.CustomLanguageSpec
import com.supakeyboard.neuralkey.ime.typing.KeyboardLanguageCatalog
import com.supakeyboard.neuralkey.ime.typing.KeyboardLanguageSpec
import com.supakeyboard.neuralkey.ime.typing.KeyboardScriptLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsActivity : ComponentActivity() {

    private var requestedTab by mutableIntStateOf(0)
    private var focusLanguagesRequestId by mutableIntStateOf(0)

    private val micPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val msg = if (granted) {
            "Microphone enabled for voice typing!"
        } else {
            "Microphone permission is needed for voice typing."
        }
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        super.onCreate(savedInstanceState)

        handleNavigationIntent(intent)

        if (intent?.getBooleanExtra("REQUEST_MIC_PERMISSION", false) == true) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }

        setContent {
            val isDark = isSystemInDarkTheme()
            val colorScheme = when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && isDark -> dynamicDarkColorScheme(this)
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !isDark -> dynamicLightColorScheme(this)
                isDark -> darkColorScheme(
                    primary = Color(0xFFA8C7FA),
                    secondary = Color(0xFF7CACF8),
                    background = Color(0xFF131314),
                    surface = Color(0xFF1E1F20),
                    surfaceVariant = Color(0xFF2B2D30)
                )
                else -> lightColorScheme(
                    primary = Color(0xFF1A73E8),
                    secondary = Color(0xFF0B57D0),
                    background = Color(0xFFF6F8FC),
                    surface = Color(0xFFFFFFFF),
                    surfaceVariant = Color(0xFFE9EEF6)
                )
            }
            MaterialTheme(colorScheme = colorScheme) {
                CompanionDashboard(
                    initialTab = requestedTab,
                    focusLanguagesRequestId = focusLanguagesRequestId
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNavigationIntent(intent)
    }

    private fun handleNavigationIntent(intent: Intent?) {
        if (intent == null) return
        val tab = intent.getIntExtra(EXTRA_OPEN_TAB, -1)
        val focusLang = intent.getBooleanExtra(EXTRA_FOCUS_LANGUAGES, false)
        if (tab in 0..3) {
            requestedTab = tab
        } else if (focusLang) {
            requestedTab = 1
        }
        if (focusLang) {
            focusLanguagesRequestId++
        }
    }

    companion object {
        const val EXTRA_OPEN_TAB = "OPEN_TAB"
        const val EXTRA_FOCUS_LANGUAGES = "FOCUS_LANGUAGES"
    }
}

private data class DashboardTabItem(
    val index: Int,
    val label: String,
    val icon: ImageVector
)

@Composable
fun CompanionDashboard(
    initialTab: Int = 0,
    focusLanguagesRequestId: Int = 0
) {
    val context = LocalContext.current
    val app = NeuralKeyApplication.instance
    val preferences = app.keyboardPreferences
    val secureKeyStorage = app.secureKeyStorage
    val repository = app.openRouterRepository
    val keyMemoryStore = app.keyMemoryStore

    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    LaunchedEffect(initialTab, focusLanguagesRequestId) {
        if (focusLanguagesRequestId > 0 || initialTab != 0) {
            selectedTab = initialTab.coerceIn(0, 3)
        }
    }
    var isEnabled by remember { mutableStateOf(checkIsImeEnabled(context)) }
    var isSelected by remember { mutableStateOf(checkIsImeSelected(context)) }
    var hasGeminiKey by remember { mutableStateOf(secureKeyStorage.hasGeminiApiKey()) }
    val companionScope = rememberCoroutineScope()

    var pendingUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var isDownloadingUpdate by remember { mutableStateOf(false) }
    var updateDownloadProgress by remember { mutableStateOf(0f) }
    var updateDialogError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (!Build.FINGERPRINT.contains("robolectric", ignoreCase = true)) {
            GitHubReleaseUpdater.checkForUpdate(BuildConfig.VERSION_NAME)
                .onSuccess { info ->
                    if (info != null) {
                        pendingUpdate = info
                        showUpdateDialog = true
                    }
                }
        }
    }

    fun checkUpdatesManually() {
        if (isCheckingUpdate) return
        companionScope.launch {
            isCheckingUpdate = true
            updateDialogError = null
            GitHubReleaseUpdater.checkForUpdate(BuildConfig.VERSION_NAME)
                .onSuccess { info ->
                    if (info != null) {
                        pendingUpdate = info
                        showUpdateDialog = true
                    } else {
                        Toast.makeText(
                            context,
                            "Ai Keyboard v${BuildConfig.VERSION_NAME} is up to date.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
                .onFailure { err ->
                    Toast.makeText(
                        context,
                        err.message ?: "Could not reach GitHub Releases.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            isCheckingUpdate = false
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isEnabled = checkIsImeEnabled(context)
                isSelected = checkIsImeSelected(context)
                hasGeminiKey = secureKeyStorage.hasGeminiApiKey()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val tabs = remember {
        listOf(
            DashboardTabItem(0, "Home", Icons.Default.Home),
            DashboardTabItem(1, "Typing", Icons.Default.Keyboard),
            DashboardTabItem(2, "Gemini AI", Icons.Default.AutoAwesome),
            DashboardTabItem(3, "Themes", Icons.Default.Palette)
        )
    }

    val isReady = isEnabled && isSelected
    val statusColor = if (isReady) Color(0xFF1E8E3E) else Color(0xFFE37400)
    val cs = MaterialTheme.colorScheme

    Scaffold(
        containerColor = cs.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cs.surface)
                    .statusBarsPadding()
                    .padding(top = 12.dp, start = 16.dp, end = 16.dp, bottom = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Ai Keyboard",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(cs.primary.copy(alpha = 0.14f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Gemini",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.primary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Smart Keyboard & Writing Assistant",
                            fontSize = 12.sp,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier
                            .testTag("ime_status_pill")
                            .clip(RoundedCornerShape(20.dp))
                            .background(statusColor.copy(alpha = 0.13f))
                            .border(1.dp, statusColor.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                            .clickable { selectedTab = 0 }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(statusColor)
                        )
                        Text(
                            text = if (isReady) "Active" else "Setup Needed",
                            color = statusColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 4 Clean Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(cs.surfaceVariant.copy(alpha = 0.65f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tabs.forEach { tab ->
                        val selected = selectedTab == tab.index
                        val pillBg by animateColorAsState(
                            targetValue = if (selected) cs.primary else Color.Transparent,
                            animationSpec = tween(200),
                            label = "tabBg"
                        )
                        val contentCol by animateColorAsState(
                            targetValue = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                            animationSpec = tween(200),
                            label = "tabContent"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_tab_${tab.index}")
                                .clip(RoundedCornerShape(10.dp))
                                .background(pillBg)
                                .clickable { selectedTab = tab.index }
                                .padding(vertical = 7.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = contentCol,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = tab.label,
                                color = contentCol,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding()
        ) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                },
                label = "tabTransition"
            ) { tabIndex ->
                when (tabIndex) {
                    0 -> HomeSetupTab(
                        app = app,
                        isEnabled = isEnabled,
                        isSelected = isSelected,
                        hasGeminiKey = hasGeminiKey,
                        isCheckingUpdate = isCheckingUpdate,
                        onCheckForUpdate = { checkUpdatesManually() },
                        onGeminiKeyChanged = { hasGeminiKey = secureKeyStorage.hasGeminiApiKey() },
                        onRefreshImeStatus = {
                            isEnabled = checkIsImeEnabled(context)
                            isSelected = checkIsImeSelected(context)
                        }
                    )
                    1 -> TypingPreferencesTab(
                        app = app,
                        preferences = preferences,
                        keyMemoryStore = keyMemoryStore,
                        focusLanguagesRequestId = focusLanguagesRequestId
                    )
                    2 -> GeminiAiAndTonesTab(
                        repository = repository,
                        preferences = preferences,
                        secureKeyStorage = secureKeyStorage
                    )
                    3 -> ThemesTab(preferences = preferences)
                }
            }
        }
    }

    val activeUpdate = pendingUpdate
    if (showUpdateDialog && activeUpdate != null) {
        AlertDialog(
            onDismissRequest = {
                if (!isDownloadingUpdate) showUpdateDialog = false
            },
            title = {
                Text(
                    text = "Update Available (${activeUpdate.versionTag})",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = activeUpdate.releaseTitle,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.primary
                    )
                    Text(
                        text = activeUpdate.releaseNotes.take(650),
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = cs.onSurfaceVariant
                    )
                    if (isDownloadingUpdate) {
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { updateDownloadProgress.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Downloading APK... ${(updateDownloadProgress * 100).toInt()}%",
                            fontSize = 12.sp,
                            color = cs.primary
                        )
                    }
                    if (updateDialogError != null) {
                        Text(
                            text = updateDialogError.orEmpty(),
                            fontSize = 12.sp,
                            color = Color(0xFFD93025)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isDownloadingUpdate,
                    onClick = {
                        val apkUrl = activeUpdate.apkDownloadUrl
                        if (apkUrl == null) {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(activeUpdate.htmlUrl))
                            )
                            showUpdateDialog = false
                            return@Button
                        }
                        companionScope.launch {
                            isDownloadingUpdate = true
                            updateDownloadProgress = 0f
                            updateDialogError = null
                            GitHubReleaseUpdater.downloadApk(context, apkUrl) { p ->
                                updateDownloadProgress = p
                            }.onSuccess { apkFile ->
                                isDownloadingUpdate = false
                                showUpdateDialog = false
                                GitHubReleaseUpdater.launchApkInstaller(context, apkFile)
                            }.onFailure { err ->
                                isDownloadingUpdate = false
                                updateDialogError = err.message ?: "Download failed."
                            }
                        }
                    }
                ) {
                    Text(if (activeUpdate.apkDownloadUrl != null) "Update Now" else "Open GitHub")
                }
            },
            dismissButton = {
                if (!isDownloadingUpdate) {
                    TextButton(onClick = { showUpdateDialog = false }) {
                        Text("Later")
                    }
                }
            }
        )
    }
}

@Composable
private fun HomeSetupTab(
    app: NeuralKeyApplication,
    isEnabled: Boolean,
    isSelected: Boolean,
    hasGeminiKey: Boolean,
    isCheckingUpdate: Boolean,
    onCheckForUpdate: () -> Unit,
    onGeminiKeyChanged: () -> Unit,
    onRefreshImeStatus: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme
    val secureKeyStorage = app.secureKeyStorage
    val repository = app.openRouterRepository

    var geminiKeyInput by remember { mutableStateOf(secureKeyStorage.getGeminiApiKey().orEmpty()) }
    var isValidating by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var waitingForGoogleKey by remember { mutableStateOf(false) }
    var testText by remember { mutableStateOf("") }

    fun validateAndSaveGeminiKey(rawKey: String, autoDetected: Boolean = false) {
        val cleaned = rawKey.trim()
        if (cleaned.isBlank()) {
            statusMessage = "Paste your Gemini API key first."
            isError = true
            return
        }
        scope.launch {
            isValidating = true
            statusMessage = if (autoDetected) "Found your Google key in clipboard — verifying..." else "Verifying with Google Gemini..."
            isError = false
            val res = repository.validateGeminiKey(cleaned)
            isValidating = false
            res.onSuccess { liveModels ->
                runCatching {
                    secureKeyStorage.saveGeminiApiKey(cleaned)
                    app.keyboardPreferences.setAiProvider(AiProvider.GEMINI_DIRECT)
                    val bestModel = liveModels.firstOrNull()
                    if (!bestModel.isNullOrBlank()) {
                        app.keyboardPreferences.setGeminiModelId(bestModel)
                    }
                }.onSuccess {
                    geminiKeyInput = cleaned
                    onGeminiKeyChanged()
                    val picked = liveModels.firstOrNull() ?: GeminiApiClient.DEFAULT_MODEL_ID
                    statusMessage = "Connected to Google Gemini ($picked)! Ready for Fix Grammar & Tone."
                    isError = false
                    Toast.makeText(context, "Google Gemini connected!", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    statusMessage = err.message ?: "Could not store key securely."
                    isError = true
                }
            }.onFailure { err ->
                statusMessage = err.message ?: "Google rejected this key. Please check and try again."
                isError = true
            }
        }
    }

    // Auto-detect copied AIza... key when user returns from Google AI Studio sign-in
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, waitingForGoogleKey) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && waitingForGoogleKey) {
                waitingForGoogleKey = false
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                val clipText = cm?.primaryClip?.getItemAt(0)?.text?.toString()?.trim().orEmpty()
                if (GeminiApiClient.looksLikeGoogleApiKey(clipText)) {
                    validateAndSaveGeminiKey(clipText, autoDetected = true)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Google Drive Backup / Restore via Android's native Storage Access Framework (includes Google Drive)
    val backupExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                SettingsBackupManager.exportToUri(context, uri, app)
                    .onSuccess { count ->
                        val msg = if (count > 0) "Backup saved ($count custom prompts included)!" else "Settings & preferences backed up!"
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                    }
                    .onFailure { err ->
                        Toast.makeText(context, "Backup failed: ${err.message}", Toast.LENGTH_LONG).show()
                    }
            }
        }
    }

    val backupRestoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                SettingsBackupManager.restoreFromUri(context, uri, app)
                    .onSuccess { count ->
                        Toast.makeText(context, "Settings restored ($count custom prompts imported)!", Toast.LENGTH_LONG).show()
                    }
                    .onFailure { err ->
                        Toast.makeText(context, "Restore failed: ${err.message}", Toast.LENGTH_LONG).show()
                    }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_list")
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 0. Try Keyboard Playground
        item {
            var testText by remember { mutableStateOf("") }
            SectionCard {
                Text(
                    text = "Try Keyboard",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = testText,
                    onValueChange = { testText = it },
                    placeholder = { Text("Tap here to test typing, themes & shortcuts...") },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        // 1. Friendly 3-Step Setup
        item {
            SectionCard {
                Text(
                    text = "Setup",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Enable the keyboard, set it as active, and turn on autofill.",
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    color = cs.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                WizardStepItem(
                    stepNumber = 1,
                    title = "Enable Keyboard",
                    isCompleted = isEnabled,
                    actionLabel = "Enable",
                    onAction = {
                        context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                        onRefreshImeStatus()
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
                WizardStepItem(
                    stepNumber = 2,
                    title = "Set as Active",
                    isCompleted = isSelected,
                    actionLabel = "Select",
                    onAction = {
                        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                        imm?.showInputMethodPicker()
                        onRefreshImeStatus()
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
                val autofillEnabled = remember {
                    runCatching {
                        context.getSystemService(android.view.autofill.AutofillManager::class.java)
                            ?.hasEnabledAutofillServices() == true
                    }.getOrDefault(false)
                }
                WizardStepItem(
                    stepNumber = 3,
                    title = "Password Autofill",
                    isCompleted = autofillEnabled,
                    actionLabel = "Configure",
                    onAction = {
                        val autofillIntent = Intent(Settings.ACTION_REQUEST_SET_AUTOFILL_SERVICE).apply {
                            data = Uri.parse("package:${context.packageName}")
                        }
                        runCatching { context.startActivity(autofillIntent) }
                            .onFailure {
                                runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
                            }
                    }
                )
            }
        }

        // 2. Connect Google Gemini AI
        item {
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Gemini API Key",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    if (hasGeminiKey) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF166534))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Connected",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Sign in to Google AI Studio to get a free API key.",
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    color = cs.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        waitingForGoogleKey = true
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey"))
                        runCatching { context.startActivity(intent) }
                            .onFailure {
                                Toast.makeText(context, "Open https://aistudio.google.com/apikey in your browser", Toast.LENGTH_LONG).show()
                            }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Get Free Gemini Key",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = geminiKeyInput,
                    onValueChange = { geminiKeyInput = it },
                    label = { Text("Google Gemini Key (AIza...)", fontSize = 12.sp) },
                    placeholder = { Text("Paste key or tap Paste below", fontSize = 13.sp) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            val clip = cm?.primaryClip?.getItemAt(0)?.text?.toString()?.trim().orEmpty()
                            if (clip.isBlank()) {
                                Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                            } else {
                                geminiKeyInput = clip
                                validateAndSaveGeminiKey(clip)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Paste", fontSize = 13.sp, maxLines = 1, softWrap = false)
                    }

                    Button(
                        onClick = { validateAndSaveGeminiKey(geminiKeyInput) },
                        enabled = !isValidating,
                        modifier = Modifier.weight(1.2f)
                    ) {
                        if (isValidating) {
                            CircularProgressIndicator(
                                color = cs.onPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Text("Save Key", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }

                    if (hasGeminiKey) {
                        IconButton(
                            onClick = {
                                secureKeyStorage.clearGeminiApiKey()
                                geminiKeyInput = ""
                                statusMessage = "Gemini key removed."
                                isError = false
                                onGeminiKeyChanged()
                            }
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove Key", tint = Color(0xFFD93025))
                        }
                    }
                }

                statusMessage?.let { msg ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = msg,
                        color = if (isError) Color(0xFFD93025) else Color(0xFF1E8E3E),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Note: A plain Google Drive login only unlocks Drive storage, not Gemini AI. Using your Google AI Studio key keeps Gemini free and private directly from your phone.",
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = cs.onSurfaceVariant
                )
            }
        }

        // 3. Google Drive Backup & Restore (via Native Android Picker)
        item {
            SectionCard {
                Text(
                    text = "Google Drive Backup",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Save or restore your theme, typing preferences, and custom AI tones directly to Google Drive using Android's file picker (your API keys are never exported).",
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = cs.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { backupExportLauncher.launch("ai-keyboard-backup.json") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save to Drive", fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = { backupRestoreLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Restore", fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        // 4. Personal Text Shortcuts / Snippets
        item {
            val snippets: Map<String, String> by app.keyboardPreferences.personalSnippets.collectAsState(initial = emptyMap())
            var newTrigger by remember { mutableStateOf("") }
            var newExpansion by remember { mutableStateOf("") }
            SectionCard {
                Text(
                    text = "Text Shortcuts",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Type a shortcut (e.g. @@) and press Space to expand it automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newTrigger,
                        onValueChange = { newTrigger = it },
                        label = { Text("Shortcut") },
                        singleLine = true,
                        modifier = Modifier.weight(0.38f)
                    )
                    OutlinedTextField(
                        value = newExpansion,
                        onValueChange = { newExpansion = it },
                        label = { Text("Expands to") },
                        singleLine = true,
                        modifier = Modifier.weight(0.62f)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = {
                        val t = newTrigger.trim()
                        val e = newExpansion.trim()
                        if (t.isNotEmpty() && e.isNotEmpty()) {
                            scope.launch { app.keyboardPreferences.setPersonalSnippets(snippets + (t to e)) }
                            newTrigger = ""
                            newExpansion = ""
                        }
                    },
                    enabled = newTrigger.isNotBlank() && newExpansion.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Add Shortcut")
                }
                if (snippets.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    snippets.entries.forEach { (k, v) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "$k → $v",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = {
                                scope.launch { app.keyboardPreferences.setPersonalSnippets(snippets - k) }
                            }) {
                                Text("Remove", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        // App Auto-Updater (GitHub Releases)
        item {
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("App Updates", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                        Text(
                            text = "Installed: v${BuildConfig.VERSION_NAME} • GitHub Releases",
                            fontSize = 12.sp,
                            color = cs.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        enabled = !isCheckingUpdate,
                        onClick = onCheckForUpdate
                    ) {
                        if (isCheckingUpdate) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Checking...", fontSize = 12.sp)
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Check Update", fontSize = 12.sp, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        // 4. Try It Right Now Sandbox
        item {
            SectionCard {
                Text(
                    text = "Try Your Keyboard Here",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Tap a sample below, then tap inside the box and press '✓ Fix Grammar' or '🎭 Tone' on the keyboard bar.",
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = cs.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "Fix grammar" to "hi i am late today becaus traffic was really bad sorry about that",
                        "Make polite" to "send me the file asap i need it now",
                        "Make casual" to "I would like to inquire whether you are available for dinner this evening."
                    ).forEach { (label, sample) ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(cs.surfaceVariant)
                                .clickable { testText = sample }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = cs.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = testText,
                    onValueChange = { testText = it },
                    placeholder = { Text("Tap here to test typing, emojis, and AI...", fontSize = 13.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TypingPreferencesTab(
    app: NeuralKeyApplication,
    preferences: KeyboardPreferences,
    keyMemoryStore: com.supakeyboard.neuralkey.ime.typing.KeyMemoryStore,
    focusLanguagesRequestId: Int = 0
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val view = LocalView.current
    val cs = MaterialTheme.colorScheme
    val hapticManager = remember { HapticManager.getInstance(context) }
    val listState = rememberLazyListState()

    LaunchedEffect(focusLanguagesRequestId) {
        if (focusLanguagesRequestId > 0) {
            listState.animateScrollToItem(1)
        }
    }

    val showNumberRow by preferences.showNumberRow.collectAsState(initial = false)
    val showEmojiKey by preferences.showEmojiKey.collectAsState(initial = true)
    val autoCapitalizeEnabled by preferences.autoCapitalizeEnabled.collectAsState(initial = true)
    val showKeyBorders by preferences.showKeyBorders.collectAsState(initial = true)
    val showKeyPreviewPopup by preferences.showKeyPreviewPopup.collectAsState(initial = true)
    val doubleSpacePeriodEnabled by preferences.doubleSpacePeriodEnabled.collectAsState(initial = true)
    val isFloatingMode by preferences.isFloatingMode.collectAsState(initial = false)
    val keyboardHeightScale by preferences.keyboardHeightScale.collectAsState(initial = 1.0f)
    val suggestionsEnabled by preferences.suggestionsEnabled.collectAsState(initial = true)
    val autoCorrectionEnabled by preferences.autoCorrectionEnabled.collectAsState(initial = true)
    val keyMemoryEnabled by preferences.keyMemoryEnabled.collectAsState(initial = true)
    val nextWordEnabled by preferences.nextWordPredictionEnabled.collectAsState(initial = true)
    val glideTypingEnabled by preferences.glideTypingEnabled.collectAsState(initial = true)
    val oneHandedMode by preferences.oneHandedMode.collectAsState(initial = OneHandedMode.OFF)
    val splitOnFold by preferences.splitKeyboardOnFold.collectAsState(initial = true)
    val hapticEnabled by preferences.hapticFeedbackEnabled.collectAsState(initial = true)
    val hapticIntensity by preferences.hapticIntensity.collectAsState(initial = 70)
    val soundEnabled by preferences.soundFeedbackEnabled.collectAsState(initial = false)
    val screenshotPasteEnabled by preferences.screenshotPasteEnabled.collectAsState(initial = false)
    val activeLanguageCode by preferences.activeLanguageCode.collectAsState(initial = "en")
    val secondaryLanguageCode by preferences.secondaryLanguageCode.collectAsState(initial = null)
    val enabledLanguageCodes by preferences.enabledLanguageCodes.collectAsState(initial = setOf("en"))
    val customLanguages by preferences.customLanguages.collectAsState(initial = emptyList())
    val bilingualEnabled by preferences.bilingualSuggestionsEnabled.collectAsState(initial = true)

    LaunchedEffect(customLanguages) {
        app.dictionaryManager.setCustomLanguages(customLanguages)
    }

    var packRefreshTick by remember { mutableIntStateOf(0) }
    var downloadingLangCode by remember { mutableStateOf<String?>(null) }
    var isUpdatingAllPacks by remember { mutableStateOf(false) }
    var dictStatusMessage by remember { mutableStateOf<String?>(null) }
    var showAddLanguageDialog by remember { mutableStateOf(false) }

    val screenshotPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        scope.launch { preferences.setScreenshotPasteEnabled(granted) }
    }

    val learnedCount by keyMemoryStore.learnedWordCount.collectAsState()
    val topLearnedWords by keyMemoryStore.topLearnedWords.collectAsState()
    var customWordInput by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("typing_list")
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Layout Preferences (Gboard style)
        item {
            SectionCard {
                Text("Keyboard Layout", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                Spacer(modifier = Modifier.height(6.dp))

                ModernToggleRow(
                    title = "Number row",
                    subtitle = "Always show 1–0 above the top letter row",
                    checked = showNumberRow,
                    onCheckedChange = { scope.launch { preferences.setShowNumberRow(it) } }
                )
                ModernToggleRow(
                    title = "Key borders",
                    subtitle = "Show pill borders around each letter key",
                    checked = showKeyBorders,
                    onCheckedChange = { scope.launch { preferences.setShowKeyBorders(it) } }
                )
                ModernToggleRow(
                    title = "Key press popup",
                    subtitle = "Show enlarged letter bubble above keys as you tap",
                    checked = showKeyPreviewPopup,
                    onCheckedChange = { scope.launch { preferences.setShowKeyPreviewPopup(it) } }
                )
                ModernToggleRow(
                    title = "Auto-capitalization",
                    subtitle = "Capitalize the first word of each sentence",
                    checked = autoCapitalizeEnabled,
                    onCheckedChange = { scope.launch { preferences.setAutoCapitalizeEnabled(it) } }
                )
                ModernToggleRow(
                    title = "Double-space period",
                    subtitle = "Tap spacebar twice quickly to insert a period and space",
                    checked = doubleSpacePeriodEnabled,
                    onCheckedChange = { scope.launch { preferences.setDoubleSpacePeriodEnabled(it) } }
                )
                ModernToggleRow(
                    title = "Floating keyboard",
                    subtitle = "Float and drag the keyboard anywhere on your screen",
                    checked = isFloatingMode,
                    onCheckedChange = { scope.launch { preferences.setFloatingMode(it) } }
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Keyboard height", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = cs.onSurface)
                        Text("${kotlin.math.round(keyboardHeightScale * 100).toInt()}% (also resizable inside keyboard)", fontSize = 11.5.sp, color = cs.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = { scope.launch { preferences.setKeyboardHeightScale(1.0f) } }) {
                        Text("Reset", fontSize = 12.sp)
                    }
                }
                ModernToggleRow(
                    title = "Show emoji switch key",
                    subtitle = "Place the 😊 button next to the spacebar",
                    checked = showEmojiKey,
                    onCheckedChange = { scope.launch { preferences.setShowEmojiKey(it) } }
                )
                ModernToggleRow(
                    title = "Glide typing (swipe to type)",
                    subtitle = "Slide across letters to type full words offline",
                    checked = glideTypingEnabled,
                    onCheckedChange = { scope.launch { preferences.setGlideTypingEnabled(it) } }
                )
                ModernToggleRow(
                    title = "Show suggestion strip",
                    subtitle = "Word suggestions and next-word predictions",
                    checked = suggestionsEnabled,
                    onCheckedChange = { scope.launch { preferences.setSuggestionsEnabled(it) } }
                )
                ModernToggleRow(
                    title = "Auto-correction",
                    subtitle = "Fix typos on spacebar (press Backspace to undo)",
                    checked = autoCorrectionEnabled,
                    onCheckedChange = { scope.launch { preferences.setAutoCorrectionEnabled(it) } }
                )
                ModernToggleRow(
                    title = "Next-word predictions",
                    subtitle = "Suggest the next word after pressing Space",
                    checked = nextWordEnabled,
                    onCheckedChange = { scope.launch { preferences.setNextWordPredictionEnabled(it) } }
                )
            }
        }

        // Selectable & Downloadable Languages / Dictionaries
        item {
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Text(
                            text = "Languages & Dictionaries",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface
                        )
                        Text(
                            text = "Add languages to switch on your spacebar and download offline 40k word packs.",
                            fontSize = 12.sp,
                            color = cs.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { showAddLanguageDialog = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("add_language_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                ModernToggleRow(
                    title = "Bilingual suggestions",
                    subtitle = "Predict words across your other enabled languages without switching manually",
                    checked = bilingualEnabled,
                    onCheckedChange = { scope.launch { preferences.setBilingualSuggestionsEnabled(it) } }
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        enabled = !isUpdatingAllPacks && downloadingLangCode == null,
                        onClick = {
                            scope.launch {
                                isUpdatingAllPacks = true
                                dictStatusMessage = "Updating downloaded dictionaries..."
                                app.dictionaryManager.updateAllDownloadedPacks()
                                    .onSuccess { count ->
                                        packRefreshTick++
                                        dictStatusMessage = if (count > 0) {
                                            "Updated $count language dictionary pack(s)."
                                        } else {
                                            "All downloaded packs are up to date."
                                        }
                                    }
                                    .onFailure { err ->
                                        dictStatusMessage = err.message ?: "Dictionary update failed."
                                    }
                                isUpdatingAllPacks = false
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        if (isUpdatingAllPacks) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Updating...", fontSize = 12.sp)
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Update Downloaded Packs", fontSize = 12.sp, maxLines = 1, softWrap = false)
                        }
                    }
                }
                if (dictStatusMessage != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = dictStatusMessage.orEmpty(),
                        fontSize = 12.sp,
                        color = cs.primary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                val allLanguages = remember(customLanguages) {
                    KeyboardLanguageCatalog.allLanguages(customLanguages)
                }
                val activeLangSpec = remember(activeLanguageCode, allLanguages) {
                    allLanguages.firstOrNull { it.code.equals(activeLanguageCode, ignoreCase = true) } ?: allLanguages.first()
                }
                val secondaryLangSpec = remember(secondaryLanguageCode, activeLanguageCode, allLanguages) {
                    secondaryLanguageCode
                        ?.takeIf { it.isNotBlank() && !it.equals(activeLanguageCode, ignoreCase = true) }
                        ?.let { sec -> allLanguages.firstOrNull { it.code.equals(sec, ignoreCase = true) } }
                }
                val enabledOthers = remember(allLanguages, enabledLanguageCodes, activeLanguageCode) {
                    allLanguages.filter {
                        (it.code in enabledLanguageCodes || it.code == "en") &&
                            !it.code.equals(activeLanguageCode, ignoreCase = true)
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(cs.surfaceVariant.copy(alpha = 0.55f))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Mix up to 2 languages",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSurface
                        )
                        Text(
                            text = if (secondaryLangSpec != null) {
                                "${activeLangSpec.flag} ${activeLangSpec.code.uppercase()} + ${secondaryLangSpec.flag} ${secondaryLangSpec.code.uppercase()}"
                            } else {
                                "${activeLangSpec.flag} ${activeLangSpec.code.uppercase()} only"
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.primary
                        )
                    }
                    Text(
                        text = "Type two languages together (e.g. English + Malay) without switching.",
                        fontSize = 11.sp,
                        color = cs.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val singleSelected = secondaryLangSpec == null
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (singleSelected) cs.primary else cs.surface)
                                .border(1.dp, if (singleSelected) cs.primary else cs.outline.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                                .clickable { scope.launch { preferences.setSecondaryLanguageCode(null) } }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "Single only",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (singleSelected) cs.onPrimary else cs.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        if (enabledOthers.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(cs.surface)
                                    .border(1.dp, cs.primary.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                    .clickable { showAddLanguageDialog = true }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "+ Pick 2nd language",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.primary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        } else {
                            enabledOthers.forEach { other ->
                                val isMixed = secondaryLangSpec?.code.equals(other.code, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isMixed) cs.primary else cs.surface)
                                        .border(1.dp, if (isMixed) cs.primary else cs.outline.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                                        .clickable {
                                            scope.launch {
                                                preferences.setSecondaryLanguageCode(if (isMixed) null else other.code)
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "${other.flag} + ${other.displayName}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isMixed) cs.onPrimary else cs.onSurface,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                val orderedLanguages = remember(allLanguages, enabledLanguageCodes) {
                    val enabled = allLanguages.filter { it.code in enabledLanguageCodes || it.code == "en" }
                    val disabled = allLanguages.filter { it.code != "en" && it.code !in enabledLanguageCodes }
                    enabled + disabled
                }
                val downloadedSnapshot = remember(packRefreshTick, allLanguages) {
                    allLanguages.associate {
                        it.code to app.dictionaryManager.isPackDownloaded(it.code)
                    }
                }
                orderedLanguages.forEach { spec ->
                    val isEnabledLang = spec.code == "en" || enabledLanguageCodes.contains(spec.code)
                    val isActiveLang = activeLanguageCode == spec.code
                    val isDownloaded = downloadedSnapshot[spec.code] == true
                    val isBusy = downloadingLangCode == spec.code

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                scope.launch {
                                    if (isEnabledLang) {
                                        preferences.setActiveLanguageCode(spec.code)
                                    } else {
                                        preferences.enableLanguage(spec.code)
                                        dictStatusMessage = "Added ${spec.displayName}!"
                                    }
                                }
                            }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(spec.flag, fontSize = 20.sp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = spec.displayName,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = cs.onSurface
                                )
                                if (isActiveLang) {
                                    Text(
                                        text = "ACTIVE",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.primary
                                    )
                                } else if (secondaryLangSpec?.code.equals(spec.code, ignoreCase = true)) {
                                    Text(
                                        text = "MIXED",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.primary
                                    )
                                } else if (spec.isCustom) {
                                    Text(
                                        text = "CUSTOM",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.secondary
                                    )
                                }
                            }
                            Text(
                                text = buildString {
                                    append(spec.nativeName)
                                    append(" • ")
                                    append(
                                        when {
                                            spec.code == "en" -> "Built-in 100k+"
                                            isDownloaded -> "Offline pack ready"
                                            spec.isCustom -> "Custom (${spec.code})"
                                            else -> "Starter words (download 40k)"
                                        }
                                    )
                                },
                                fontSize = 11.sp,
                                color = cs.onSurfaceVariant
                            )
                        }
                        if (spec.isCustom) {
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        preferences.removeCustomLanguage(spec.code)
                                        dictStatusMessage = "Removed ${spec.displayName}."
                                    }
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Remove ${spec.displayName}",
                                    tint = Color(0xFFD93025),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        if (spec.code != "en" && (!spec.isCustom || spec.code.length == 2)) {
                            OutlinedButton(
                                enabled = !isBusy && !isUpdatingAllPacks,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp),
                                onClick = {
                                    scope.launch {
                                        downloadingLangCode = spec.code
                                        dictStatusMessage = "Downloading ${spec.displayName} dictionary..."
                                        app.dictionaryManager.downloadLanguagePack(spec.code)
                                            .onSuccess { count ->
                                                preferences.enableLanguage(spec.code)
                                                packRefreshTick++
                                                dictStatusMessage = "${spec.displayName}: downloaded $count words offline!"
                                            }
                                            .onFailure { err ->
                                                dictStatusMessage = "${spec.displayName}: ${err.message ?: "Download failed"}"
                                            }
                                        downloadingLangCode = null
                                    }
                                }
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(13.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(
                                        imageVector = if (isDownloaded) Icons.Default.Refresh else Icons.Default.CloudDownload,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isDownloaded) "Update" else "Download",
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Switch(
                            checked = isEnabledLang,
                            enabled = spec.code != "en",
                            modifier = Modifier.testTag("lang_switch_${spec.code}"),
                            onCheckedChange = {
                                scope.launch { preferences.toggleEnabledLanguage(spec.code) }
                            }
                        )
                    }
                }
            }
        }

        // Personal Dictionary / Key Memory
        item {
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Personal Dictionary", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(cs.primary.copy(alpha = 0.14f))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "$learnedCount Learned",
                            color = cs.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                ModernToggleRow(
                    title = "Learn words I type",
                    subtitle = "Remember names & favorite words offline on your phone",
                    checked = keyMemoryEnabled,
                    onCheckedChange = { scope.launch { preferences.setKeyMemoryEnabled(it) } }
                )

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customWordInput,
                        onValueChange = { customWordInput = it },
                        placeholder = { Text("Add a word or name", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (customWordInput.isNotBlank()) {
                                app.teachCustomWord(customWordInput)
                                Toast.makeText(context, "Added '${customWordInput.trim()}'", Toast.LENGTH_SHORT).show()
                                customWordInput = ""
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Teach", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }

                AnimatedVisibility(visible = topLearnedWords.isNotEmpty()) {
                    Column {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("RECENTLY LEARNED", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant)
                            Text(
                                text = "Clear",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFD93025),
                                modifier = Modifier.clickable {
                                    app.clearKeyMemory()
                                    Toast.makeText(context, "Cleared learned words", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            topLearnedWords.take(15).forEach { (word, count) ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(cs.surfaceVariant)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("$word ×$count", fontSize = 11.sp, color = cs.onSurface)
                                }
                            }
                        }
                    }
                }
            }
        }

        // One-handed & Sound/Haptics
        item {
            SectionCard {
                Text("One-Handed & Feedback", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        OneHandedMode.LEFT to "◀ Left",
                        OneHandedMode.OFF to "⤢ Full",
                        OneHandedMode.RIGHT to "Right ▶"
                    ).forEach { (mode, label) ->
                        val selected = oneHandedMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) cs.primary.copy(alpha = 0.16f) else cs.surfaceVariant)
                                .border(
                                    width = if (selected) 1.5.dp else 0.dp,
                                    color = if (selected) cs.primary else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { scope.launch { preferences.setOneHandedMode(mode) } }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) cs.primary else cs.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                ModernToggleRow(
                    title = "Split keyboard on foldables & tablets",
                    subtitle = "Split keys for comfortable two-thumb typing on wide screens",
                    checked = splitOnFold,
                    onCheckedChange = { scope.launch { preferences.setSplitKeyboardOnFold(it) } }
                )
                ModernToggleRow(
                    title = "Haptic vibration on keypress",
                    subtitle = "Gentle tactile tap as you type",
                    checked = hapticEnabled,
                    onCheckedChange = { scope.launch { preferences.setHapticFeedbackEnabled(it) } }
                )
                AnimatedVisibility(visible = hapticEnabled) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Vibration strength", fontSize = 12.sp, color = cs.onSurfaceVariant)
                            Text("$hapticIntensity%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = cs.primary)
                        }
                        Slider(
                            value = hapticIntensity.toFloat(),
                            onValueChange = {
                                val next = it.toInt()
                                scope.launch { preferences.setHapticIntensity(next) }
                                hapticManager.performKeyTap(view, true, next)
                            },
                            valueRange = 1f..100f
                        )
                    }
                }
                ModernToggleRow(
                    title = "Sound on keypress",
                    subtitle = "Soft click sound while typing",
                    checked = soundEnabled,
                    onCheckedChange = { scope.launch { preferences.setSoundFeedbackEnabled(it) } }
                )
                ModernToggleRow(
                    title = "Offer recent screenshot paste",
                    subtitle = "One-tap chip to paste the screenshot you just took",
                    checked = screenshotPasteEnabled && ScreenshotFinder.hasPermission(context),
                    onCheckedChange = { enable ->
                        if (!enable) {
                            scope.launch { preferences.setScreenshotPasteEnabled(false) }
                        } else if (ScreenshotFinder.hasPermission(context)) {
                            scope.launch { preferences.setScreenshotPasteEnabled(true) }
                        } else {
                            screenshotPermissionLauncher.launch(ScreenshotFinder.requiredPermission())
                        }
                    }
                )
            }
        }
    }

    if (showAddLanguageDialog) {
        val existingCatalog = remember(customLanguages) {
            KeyboardLanguageCatalog.allLanguages(customLanguages)
        }
        AddLanguageDialog(
            allLanguages = existingCatalog,
            enabledCodes = enabledLanguageCodes,
            activeLanguageCode = activeLanguageCode,
            onDismiss = { showAddLanguageDialog = false },
            onSelectCatalogLanguage = { spec, mixWithActive ->
                scope.launch {
                    preferences.enableLanguage(spec.code)
                    if (mixWithActive && !spec.code.equals(activeLanguageCode, ignoreCase = true)) {
                        preferences.setSecondaryLanguageCode(spec.code)
                        dictStatusMessage = "Added & mixed: ${activeLanguageCode.uppercase()} + ${spec.displayName}!"
                    } else {
                        dictStatusMessage = "Added ${spec.displayName}!"
                    }
                }
                showAddLanguageDialog = false
            },
            onCreateCustomLanguage = { name, nativeName, code, layout, mixWithActive ->
                val cleanName = name.trim()
                val generatedCode = code.trim().lowercase(java.util.Locale.ROOT)
                    .ifBlank { cleanName.lowercase(java.util.Locale.ROOT).replace(Regex("[^a-z0-9]"), "").take(6) }
                if (cleanName.isNotBlank() && generatedCode.isNotBlank() && generatedCode != "en") {
                    scope.launch {
                        preferences.addCustomLanguage(
                            CustomLanguageSpec(
                                code = generatedCode,
                                displayName = cleanName,
                                nativeName = nativeName.trim().ifBlank { cleanName },
                                flag = "🌐",
                                layout = layout
                            )
                        )
                        if (mixWithActive && !generatedCode.equals(activeLanguageCode, ignoreCase = true)) {
                            preferences.setSecondaryLanguageCode(generatedCode)
                        }
                        dictStatusMessage = "Added custom language $cleanName ($generatedCode)!"
                    }
                    showAddLanguageDialog = false
                }
            }
        )
    }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddLanguageDialog(
    allLanguages: List<KeyboardLanguageSpec>,
    enabledCodes: Set<String>,
    activeLanguageCode: String,
    onDismiss: () -> Unit,
    onSelectCatalogLanguage: (KeyboardLanguageSpec, Boolean) -> Unit,
    onCreateCustomLanguage: (name: String, nativeName: String, code: String, layout: KeyboardScriptLayout, mixWithActive: Boolean) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var searchQuery by remember { mutableStateOf("") }
    var mixWithActive by remember { mutableStateOf(true) }
    var showCustomForm by remember { mutableStateOf(false) }
    var customName by remember { mutableStateOf("") }
    var customNative by remember { mutableStateOf("") }
    var customCode by remember { mutableStateOf("") }
    var customLayout by remember { mutableStateOf(KeyboardScriptLayout.QWERTY) }

    val filteredLanguages = remember(allLanguages, searchQuery) {
        val q = searchQuery.trim().lowercase(java.util.Locale.ROOT)
        if (q.isEmpty()) {
            allLanguages.filter { it.code != "en" }
        } else {
            allLanguages.filter { spec ->
                val malayAliasMatch = spec.code == "ms" && (q == "my" || q.contains("malay") || q.contains("melayu"))
                spec.code != "en" && (
                    malayAliasMatch ||
                        spec.displayName.lowercase(java.util.Locale.ROOT).contains(q) ||
                        spec.nativeName.lowercase(java.util.Locale.ROOT).contains(q) ||
                        spec.code.lowercase(java.util.Locale.ROOT).contains(q)
                    )
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f))
            .clickable { onDismiss() }
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {},
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = cs.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (showCustomForm) "Create Custom Language" else "Add Language",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface
                )
                if (!showCustomForm) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search (e.g. Malay, my, Slovak, Arabic...)", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_language_search")
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { mixWithActive = !mixWithActive }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Mix with ${activeLanguageCode.uppercase()} (2-language mode)",
                            fontSize = 12.sp,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(checked = mixWithActive, onCheckedChange = { mixWithActive = it })
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        filteredLanguages.forEach { spec ->
                            val alreadyEnabled = spec.code in enabledCodes
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("add_lang_option_${spec.code}")
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(cs.surfaceVariant.copy(alpha = 0.5f))
                                    .clickable { onSelectCatalogLanguage(spec, mixWithActive) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(spec.flag, fontSize = 18.sp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(spec.displayName, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = cs.onSurface)
                                    Text("${spec.nativeName} (${spec.code})", fontSize = 11.sp, color = cs.onSurfaceVariant)
                                }
                                Text(
                                    text = if (alreadyEnabled) "Mix" else "Add",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.primary
                                )
                            }
                        }
                    }
                    TextButton(
                        onClick = { showCustomForm = true },
                        modifier = Modifier.testTag("open_custom_language_form")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Can't find it? Add Custom Language", fontSize = 12.sp)
                    }
                } else {
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it },
                        label = { Text("Language Name (e.g. Javanese)", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_lang_name_input")
                    )
                    OutlinedTextField(
                        value = customNative,
                        onValueChange = { customNative = it },
                        label = { Text("Native Name (optional)", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = customCode,
                        onValueChange = { customCode = it },
                        label = { Text("Language Code (e.g. jv)", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_lang_code_input")
                    )
                    Text("Keyboard Layout", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        KeyboardScriptLayout.entries.forEach { layout ->
                            val selected = customLayout == layout
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) cs.primary else cs.surfaceVariant)
                                    .clickable { customLayout = layout }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = layout.name,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) cs.onPrimary else cs.onSurface
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = {
                        if (showCustomForm) showCustomForm = false else onDismiss()
                    }) {
                        Text(if (showCustomForm) "Back" else "Close")
                    }
                    if (showCustomForm) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            enabled = customName.isNotBlank(),
                            onClick = {
                                onCreateCustomLanguage(customName, customNative, customCode, customLayout, mixWithActive)
                            },
                            modifier = Modifier.testTag("save_custom_language_button")
                        ) {
                            Text("Save Language")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GeminiAiAndTonesTab(
    repository: com.supakeyboard.neuralkey.data.repository.OpenRouterRepository,
    preferences: KeyboardPreferences,
    secureKeyStorage: com.supakeyboard.neuralkey.data.security.SecureKeyStorage
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme

    val aiProvider by preferences.aiProvider.collectAsState(initial = AiProvider.GEMINI_DIRECT)
    val geminiModelId by preferences.geminiModelId.collectAsState(initial = GeminiApiClient.DEFAULT_MODEL_ID)
    val userPrompts by repository.userPrompts.collectAsState(initial = emptyList())
    val customPrompts = remember(userPrompts) { userPrompts.filter { !it.isBuiltIn } }

    var newTitle by remember { mutableStateOf("") }
    var newInstruction by remember { mutableStateOf("") }
    var showAdvancedOpenRouter by remember { mutableStateOf(aiProvider == AiProvider.OPENROUTER) }
    var openRouterKeyInput by remember { mutableStateOf(secureKeyStorage.getApiKey().orEmpty()) }

    val geminiClient = remember { GeminiApiClient() }
    var chatMessages by remember { mutableStateOf<List<com.supakeyboard.neuralkey.data.network.GeminiChatTurn>>(emptyList()) }
    var chatInput by remember { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var attachedBase64 by remember { mutableStateOf<String?>(null) }
    var isChatStreaming by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val bmp = android.graphics.BitmapFactory.decodeStream(stream)
                        if (bmp != null) {
                            val baos = java.io.ByteArrayOutputStream()
                            bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, baos)
                            val b64 = android.util.Base64.encodeToString(baos.toByteArray(), android.util.Base64.NO_WRAP)
                            withContext(Dispatchers.Main) {
                                attachedBitmap = bmp
                                attachedBase64 = b64
                            }
                        }
                    }
                }
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bmp ->
        if (bmp != null) {
            scope.launch(Dispatchers.IO) {
                val baos = java.io.ByteArrayOutputStream()
                bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, baos)
                val b64 = android.util.Base64.encodeToString(baos.toByteArray(), android.util.Base64.NO_WRAP)
                withContext(Dispatchers.Main) {
                    attachedBitmap = bmp
                    attachedBase64 = b64
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 0. Chat with Gemini (Multimodal: Text + Photo from File / Camera)
        item {
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Chat with Gemini", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                    if (chatMessages.isNotEmpty()) {
                        TextButton(onClick = { chatMessages = emptyList() }) {
                            Text("Clear", fontSize = 12.sp)
                        }
                    }
                }
                Text(
                    text = "Ask questions or attach a photo from your files or camera.",
                    fontSize = 12.sp,
                    color = cs.onSurfaceVariant
                )
                if (chatMessages.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(cs.surfaceVariant.copy(alpha = 0.45f))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        chatMessages.forEach { msg ->
                            val isUser = msg.role == "user"
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
                            ) {
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isUser) cs.primary else cs.surface)
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    if (msg.base64Image != null) {
                                        Text(
                                            text = "[Photo attached]",
                                            fontSize = 11.sp,
                                            color = if (isUser) cs.onPrimary.copy(alpha = 0.8f) else cs.primary
                                        )
                                    }
                                    if (msg.text.isNotBlank()) {
                                        Text(
                                            text = msg.text,
                                            fontSize = 13.sp,
                                            color = if (isUser) cs.onPrimary else cs.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (attachedBitmap != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Photo attached", fontSize = 12.sp, color = cs.primary, modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            attachedBitmap = null
                            attachedBase64 = null
                        }) {
                            Text("Remove", fontSize = 12.sp)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = chatInput,
                    onValueChange = { chatInput = it },
                    placeholder = { Text("Ask Gemini anything...") },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { photoPickerLauncher.launch("image/*") },
                        enabled = !isChatStreaming
                    ) {
                        Text("File", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { cameraLauncher.launch(null) },
                        enabled = !isChatStreaming
                    ) {
                        Text("Camera", fontSize = 12.sp)
                    }
                    Button(
                        onClick = {
                            val key = secureKeyStorage.getGeminiApiKey().orEmpty()
                            if (key.isBlank()) {
                                Toast.makeText(context, "Connect your Gemini key on Home first", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            val textToSend = chatInput.trim().ifEmpty { if (attachedBase64 != null) "Describe this photo." else "" }
                            if (textToSend.isEmpty()) return@Button
                            val userTurn = com.supakeyboard.neuralkey.data.network.GeminiChatTurn(
                                role = "user",
                                text = textToSend,
                                base64Image = attachedBase64
                            )
                            val updatedHistory = chatMessages + userTurn
                            chatMessages = updatedHistory + com.supakeyboard.neuralkey.data.network.GeminiChatTurn(role = "model", text = "...")
                            chatInput = ""
                            attachedBitmap = null
                            attachedBase64 = null
                            isChatStreaming = true
                            scope.launch {
                                val sb = StringBuilder()
                                runCatching {
                                    geminiClient.streamMultimodalChat(geminiModelId, updatedHistory, key).collect { chunk ->
                                        sb.append(chunk)
                                        chatMessages = updatedHistory + com.supakeyboard.neuralkey.data.network.GeminiChatTurn(
                                            role = "model",
                                            text = sb.toString()
                                        )
                                    }
                                }.onFailure { err ->
                                    chatMessages = updatedHistory + com.supakeyboard.neuralkey.data.network.GeminiChatTurn(
                                        role = "model",
                                        text = "Error: ${err.message ?: "Request failed"}"
                                    )
                                }
                                isChatStreaming = false
                            }
                        },
                        enabled = !isChatStreaming && (chatInput.isNotBlank() || attachedBase64 != null),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isChatStreaming) "Sending..." else "Send", fontSize = 12.sp)
                    }
                }
            }
        }

        // 1. Choose Gemini Speed & Quality
        item {
            SectionCard {
                Text("Google Gemini Model", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Used automatically for Fix Grammar, Change Tone, and Voice-to-Text.",
                    fontSize = 12.sp,
                    color = cs.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))

                GeminiApiClient.CURATED_MODELS.forEach { model ->
                    val selected = aiProvider == AiProvider.GEMINI_DIRECT && geminiModelId == model.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) cs.primary.copy(alpha = 0.1f) else cs.surfaceVariant.copy(alpha = 0.5f))
                            .clickable {
                                scope.launch {
                                    preferences.setAiProvider(AiProvider.GEMINI_DIRECT)
                                    preferences.setGeminiModelId(model.id)
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = {
                                scope.launch {
                                    preferences.setAiProvider(AiProvider.GEMINI_DIRECT)
                                    preferences.setGeminiModelId(model.id)
                                }
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(model.displayName, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(cs.primary.copy(alpha = 0.14f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(model.badge, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = cs.primary)
                                }
                            }
                            Text(model.description, fontSize = 11.5.sp, color = cs.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // 2. Create Custom Tone / AI Button
        item {
            SectionCard {
                Text("Custom Tone or AI Action", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Add your own one-tap rewrite style (appears in AI Studio on the keyboard).",
                    fontSize = 12.sp,
                    color = cs.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    label = { Text("Button Name (e.g. 'Reply to Boss')", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = newInstruction,
                    onValueChange = { newInstruction = it },
                    label = { Text("Instruction for Gemini", fontSize = 12.sp) },
                    placeholder = { Text("e.g. Rewrite clearly and politely in 2 sentences.", fontSize = 12.sp) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        if (newTitle.isNotBlank() && newInstruction.isNotBlank()) {
                            scope.launch {
                                repository.insertUserPrompt(newTitle.trim(), newInstruction.trim())
                                newTitle = ""
                                newInstruction = ""
                                Toast.makeText(context, "Added custom AI action!", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Custom Action", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }

                if (customPrompts.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    customPrompts.forEach { prompt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(cs.surfaceVariant.copy(alpha = 0.5f))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(prompt.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                                Text(prompt.promptInstruction, fontSize = 11.sp, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { scope.launch { repository.deleteUserPrompt(prompt.id) } }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFD93025), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // 3. Optional Advanced OpenRouter Fallback
        item {
            SectionCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showAdvancedOpenRouter = !showAdvancedOpenRouter },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Advanced: OpenRouter (Optional)", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                        Text(
                            text = if (aiProvider == AiProvider.OPENROUTER) "Currently active instead of Direct Gemini" else "Tap to configure OpenRouter models",
                            fontSize = 11.5.sp,
                            color = cs.onSurfaceVariant
                        )
                    }
                    Text(if (showAdvancedOpenRouter) "Hide" else "Show", color = cs.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                AnimatedVisibility(visible = showAdvancedOpenRouter, enter = expandVertically(), exit = shrinkVertically()) {
                    Column(modifier = Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = openRouterKeyInput,
                            onValueChange = { openRouterKeyInput = it },
                            label = { Text("OpenRouter API Key (sk-or-v1-...)", fontSize = 12.sp) },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (openRouterKeyInput.isNotBlank()) {
                                        runCatching {
                                            secureKeyStorage.saveApiKey(openRouterKeyInput)
                                            scope.launch { preferences.setAiProvider(AiProvider.OPENROUTER) }
                                        }.onSuccess {
                                            Toast.makeText(context, "Switched to OpenRouter!", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Use OpenRouter", fontSize = 12.sp, maxLines = 1, softWrap = false)
                            }
                            if (aiProvider == AiProvider.OPENROUTER) {
                                OutlinedButton(
                                    onClick = { scope.launch { preferences.setAiProvider(AiProvider.GEMINI_DIRECT) } },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Back to Gemini", fontSize = 12.sp, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemesTab(preferences: KeyboardPreferences) {
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme
    val selectedThemeId by preferences.selectedTheme.collectAsState(initial = "SYSTEM_DYNAMIC")
    val selectedKeypadStyle by preferences.keypadStyle.collectAsState(initial = com.supakeyboard.neuralkey.data.preferences.KeypadStyle.ROUNDED)
    val selectedSoundStyle by preferences.keypadSoundStyle.collectAsState(initial = com.supakeyboard.neuralkey.data.preferences.KeypadSoundStyle.SYSTEM)
    val activeTheme = remember(selectedThemeId) { KeyboardThemes.getTheme(selectedThemeId) }

    var themeCategoryFilter by remember { mutableStateOf("All") }
    var lastTappedMockKey by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(lastTappedMockKey) {
        if (lastTappedMockKey != null) {
            delay(180)
            lastTappedMockKey = null
        }
    }

    val filteredThemes = remember(themeCategoryFilter) {
        when (themeCategoryFilter) {
            "Google Style" -> KeyboardThemes.allThemes.filter {
                it.id in setOf("SYSTEM_DYNAMIC", "GBOARD_LIGHT", "GBOARD_DARK")
            }
            "Light" -> KeyboardThemes.allThemes.filter { !it.isDark }
            "Dark" -> KeyboardThemes.allThemes.filter { it.isDark }
            else -> KeyboardThemes.allThemes
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard {
                Text(
                    text = "Keypad Style",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    com.supakeyboard.neuralkey.data.preferences.KeypadStyle.entries.forEach { style ->
                        val selected = style == selectedKeypadStyle
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) cs.primary else cs.surfaceVariant)
                                .clickable { scope.launch { preferences.setKeypadStyle(style) } }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = style.label,
                                fontSize = 11.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Key Sound Effect",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    com.supakeyboard.neuralkey.data.preferences.KeypadSoundStyle.entries.forEach { sound ->
                        val selected = sound == selectedSoundStyle
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) cs.primary else cs.surfaceVariant)
                                .clickable { scope.launch { preferences.setKeypadSoundStyle(sound) } }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = sound.label,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
        item {
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${KeyboardThemes.allThemes.size} Keyboard Themes",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface
                    )
                    Text(
                        text = "${activeTheme.emoji} ${activeTheme.name}",
                        color = cs.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Interactive Gboard-style Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(activeTheme.backgroundBrush)
                        .border(1.dp, activeTheme.keyBorderColor, RoundedCornerShape(14.dp))
                        .padding(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(activeTheme.commandBarBg)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("✨", fontSize = 12.sp)
                            Text("✓ Fix Grammar", color = activeTheme.accentPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Text("🎭 Tone", color = activeTheme.keyTextColor, fontSize = 11.sp)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P").forEach { ch ->
                                val pressed = lastTappedMockKey == ch
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (pressed) activeTheme.keyPressedBgColor else activeTheme.keyBgColor)
                                        .clickable { lastTappedMockKey = ch },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(ch, color = activeTheme.keyTextColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("All", "Google Style", "Light", "Dark").forEach { cat ->
                        val selected = themeCategoryFilter == cat
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) cs.primary else cs.surfaceVariant)
                                .clickable { themeCategoryFilter = cat }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = cat,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        items(filteredThemes, key = { it.id }) { theme ->
            val selected = selectedThemeId.equals(theme.id, ignoreCase = true)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(cs.surface)
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) cs.primary else cs.surfaceVariant,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable { scope.launch { preferences.setSelectedTheme(theme.id) } }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(theme.backgroundBrush)
                        .border(1.dp, theme.keyBorderColor, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(theme.emoji, fontSize = 20.sp)
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(theme.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                    Text(theme.description, fontSize = 11.5.sp, color = cs.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }

                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(cs.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Check, contentDescription = "Selected", tint = cs.onPrimary, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val cs = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cs.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
private fun ModernToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = cs.onSurface)
            Text(subtitle, fontSize = 11.5.sp, lineHeight = 16.sp, color = cs.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun WizardStepItem(
    stepNumber: Int,
    title: String,
    isCompleted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val doneColor = Color(0xFF1E8E3E)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(cs.surfaceVariant.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (isCompleted) doneColor else cs.primary),
            contentAlignment = Alignment.Center
        ) {
            if (isCompleted) {
                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            } else {
                Text("$stepNumber", color = cs.onPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = cs.onSurface,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Button(
            onClick = onAction,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isCompleted) Color(0xFF166534) else cs.primary,
                contentColor = if (isCompleted) Color.White else cs.onPrimary
            ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(
                text = if (isCompleted) "Done" else actionLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

private fun checkIsImeEnabled(context: Context): Boolean {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return false
    return imm.enabledInputMethodList.any { it.packageName == context.packageName }
}

private fun checkIsImeSelected(context: Context): Boolean {
    val defaultIme = Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
    return defaultIme?.startsWith(context.packageName) == true
}
