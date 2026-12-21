package com.melendez.caelum

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.ui.NavDisplay
import com.google.firebase.messaging.FirebaseMessaging
import com.melendez.caelum.colour.LocalTonalPalettes
import com.melendez.caelum.colour.TonalPalettes.Companion.toTonalPalettes
import com.melendez.caelum.ui.components.AppLockGate
import com.melendez.caelum.ui.components.Haptics.tap
import com.melendez.caelum.ui.components.LocalActivity
import com.melendez.caelum.ui.components.LocalDarkTheme
import com.melendez.caelum.ui.components.LocalDynamicColorSwitch
import com.melendez.caelum.ui.components.LocalHapticsEnabled
import com.melendez.caelum.ui.components.LocalPaletteStyleIndex
import com.melendez.caelum.ui.components.LocalScreenType
import com.melendez.caelum.ui.components.LocalSeedColor
import com.melendez.caelum.ui.components.SecureScreen
import com.melendez.caelum.ui.components.rememberEnabledHaptics
import com.melendez.caelum.ui.navigation.BackDirection
import com.melendez.caelum.ui.navigation.LocalCurrentSceneKey
import com.melendez.caelum.ui.navigation.Navigator
import com.melendez.caelum.ui.navigation.fadeThrough
import com.melendez.caelum.ui.navigation.inactiveSceneInputLock
import com.melendez.caelum.ui.navigation.rememberNavigationState
import com.melendez.caelum.ui.navigation.rememberOuterForwardTransition
import com.melendez.caelum.ui.navigation.rememberOuterPopTransition
import com.melendez.caelum.ui.navigation.rememberOuterPredictivePopTransition
import com.melendez.caelum.ui.navigation.rememberScreenWidthBackOwner
import com.melendez.caelum.ui.navigation.toEntries
import com.melendez.caelum.ui.screens.Detail
import com.melendez.caelum.ui.screens.Guide
import com.melendez.caelum.ui.screens.Prophets
import com.melendez.caelum.ui.screens.Screens
import com.melendez.caelum.ui.screens.Signin
import com.melendez.caelum.ui.screens.about.About
import com.melendez.caelum.ui.screens.about.Credits
import com.melendez.caelum.ui.screens.add.DRP
import com.melendez.caelum.ui.screens.add.Inputting
import com.melendez.caelum.ui.screens.main.MainScreen
import com.melendez.caelum.ui.screens.settings.Biometric
import com.melendez.caelum.ui.screens.settings.General
import com.melendez.caelum.ui.screens.settings.LlmSettings
import com.melendez.caelum.ui.screens.settings.Privacy
import com.melendez.caelum.ui.screens.settings.Settings
import com.melendez.caelum.ui.screens.settings.appearance.Appearance
import com.melendez.caelum.ui.screens.settings.appearance.Language
import com.melendez.caelum.ui.theme.CaelumTheme
import com.melendez.caelum.ui.theme.DEFAULT_SEED_COLOR
import com.melendez.caelum.ui.viewmodel.ExamViewModel
import com.melendez.caelum.util.biometric.AppLockState
import com.melendez.caelum.util.biometric.ProtectedScreen
import com.melendez.caelum.util.biometric.toProtectedScreenSet
import com.melendez.caelum.util.getUnifiedSizeClass
import com.melendez.caelum.util.notification.ChatNotifier
import com.melendez.caelum.util.notification.PushNotifier
import com.melendez.caelum.util.notification.PushPreferences
import com.melendez.caelum.util.settings.DarkThemePreference
import com.melendez.caelum.util.settings.PreferenceUtil
import com.melendez.caelum.util.settings.paletteStyles
import kotlinx.coroutines.flow.first

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
class MainActivity : AppCompatActivity() {
    private val TAG = "Melendez"

    /** Session a notification asked to open, consumed by the Compose navigation below */
    private val openChatRequest = mutableStateOf<Long?>(null)

    /** Exam an exam reminder asked to open, consumed by the Compose navigation below */
    private val openExamRequest = mutableStateOf<Long?>(null)

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            Log.d(TAG, "Notification permission has been granted")
        } else {
            Log.d(TAG, "Notification permission denied")
        }
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                Log.d(TAG, "Notification permission has been granted")
            } else {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.isNavigationBarContrastEnforced = false

        askNotificationPermission()
        consumeChatIntent(intent)
        consumeExamIntent(intent)
        registerForPush()

        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            val screenType = getUnifiedSizeClass(
                windowHeightSizeClass = windowSizeClass.heightSizeClass,
                windowWidthSizeClass = windowSizeClass.widthSizeClass
            )
            val viewModelPreferenceUtil: PreferenceUtil = viewModel()
            val examViewModel: ExamViewModel = viewModel()


            // Collect settings and update loading state
            val settings =
                viewModelPreferenceUtil.settings.collectAsStateWithLifecycle(initialValue = null).value

            val isSystemInDarkTheme = isSystemInDarkTheme()
            // Current dark theme settings that should be used
            val darkThemePreference = settings?.let { (val darkThemeValue, val contrastLevel) ->
                DarkThemePreference(
                    darkThemeValue = darkThemeValue,
                    contrastLevel = contrastLevel
                )
            } ?: DarkThemePreference()
            val isDarkTheme = darkThemePreference.isDarkTheme(isSystemInDarkTheme)

            rememberScreenWidthBackOwner(
                parentOwner = this@MainActivity,
                onExit = { finish() },
                predictiveBackEnabled = settings?.predictiveBackEnabled ?: true
            )

            // Setting the CompositionLocalProvider to Provide Theme Parameters
            val seedColor = settings?.themeColor?.takeIf { it != 0 } ?: DEFAULT_SEED_COLOR
            val paletteStyleIndex = (settings?.paletteStyleIndex ?: 0)
                .coerceIn(paletteStyles.indices)
            val tonalPalettes = remember(seedColor, paletteStyleIndex) {
                Color(seedColor).toTonalPalettes(paletteStyles[paletteStyleIndex])
            }
            CompositionLocalProvider(
                LocalActivity provides this,
                LocalDarkTheme provides darkThemePreference,
                LocalSeedColor provides seedColor,
                LocalDynamicColorSwitch provides (settings?.isDynamicColorEnabled ?: false),
                LocalPaletteStyleIndex provides paletteStyleIndex,
                LocalScreenType provides screenType,
                LocalHapticsEnabled provides (settings?.hapticsEnabled ?: true),
                LocalTonalPalettes provides tonalPalettes
            ) {
                CaelumTheme(
                    darkTheme = isDarkTheme,
                    contrastLevel = darkThemePreference.contrastLevel
                ) {
                    Surface(modifier = Modifier.fillMaxSize()) {

                        if (settings != null) {
                            val biometricLockEnabled = settings.biometricLockEnabled
                            val protectedScreens = settings.protectedScreens.toProtectedScreenSet()
                            // The background observer reads the timeout outside composition
                            LaunchedEffect(settings.lockTimeoutMinutes) {
                                AppLockState.lockTimeoutMs =
                                    settings.lockTimeoutMinutes * 60L * 1000L
                            }
                            val topLevelRoutes = remember {
                                setOf(
                                    Screens.Main,
                                    Screens.Settings,
                                    Screens.General,
                                    Screens.Appearance,
                                    Screens.Language,
                                    Screens.About,
                                    Screens.Signin,
                                    Screens.Prophets(),
                                    Screens.LlmSettings,
                                    Screens.Privacy,
                                    Screens.Biometric,
                                    Screens.Credits,
                                    Screens.Guide
                                )
                            }
                            val topLevelKeys = remember(topLevelRoutes) {
                                topLevelRoutes.map { it.toString() }.toSet()
                            }
                            val backDirection = remember { BackDirection() }
                            val motionScheme = MaterialTheme.motionScheme
                            val forwardTransition =
                                rememberOuterForwardTransition(topLevelKeys, backDirection)
                            val popTransition = rememberOuterPopTransition(
                                topLevelKeys = topLevelKeys,
                                direction = backDirection,
                                predictiveBackEnabled = settings.predictiveBackEnabled
                            )
                            val predictivePopTransition = rememberOuterPredictivePopTransition(
                                topLevelKeys = topLevelKeys,
                                direction = backDirection,
                                predictiveBackEnabled = settings.predictiveBackEnabled
                            )
                            AnimatedContent(
                                targetState = settings.isFirstLogin,
                                transitionSpec = { fadeThrough(motionScheme) },
                                label = "OnboardingTransition"
                            ) { isFirstLogin ->
                                val navigationState = rememberNavigationState(
                                    startRoute = if (isFirstLogin) Screens.Guide else Screens.Main,
                                    topLevelRoutes = topLevelRoutes
                                )
                                val haptics = rememberEnabledHaptics()
                                val navigator = remember(navigationState, haptics) {
                                    Navigator(navigationState) { haptics?.tap() }
                                }
                                val openChatSessionId = openChatRequest.value
                                LaunchedEffect(openChatSessionId) {
                                    val sessionId = openChatSessionId ?: return@LaunchedEffect
                                    navigator.navigate(Screens.Prophets(sessionId = sessionId))
                                    openChatRequest.value = null
                                }
                                val openExamId = openExamRequest.value
                                LaunchedEffect(openExamId) {
                                    val examId = openExamId ?: return@LaunchedEffect
                                    // The exam may have been deleted since the push was sent
                                    val exists =
                                        examViewModel.examWithScores(examId).first() != null
                                    if (exists) navigator.navigate(Screens.Detail(examId = examId))
                                    openExamRequest.value = null
                                }
                                val entryProvider = entryProvider {
                                    entry<Screens.Guide> { Guide(navigator = navigator) }
                                    entry<Screens.Main> { MainScreen(navigator = navigator) }
                                    entry<Screens.Appearance> { Appearance(navigator = navigator) }
                                    entry<Screens.Settings> { Settings(navigator = navigator) }
                                    entry<Screens.General> { General(navigator = navigator) }
                                    entry<Screens.Language> { Language(navigator = navigator) }
                                    entry<Screens.DRP> { key ->
                                        DRP(
                                            navigator = navigator,
                                            examId = key.examId,
                                            startDate = key.startDate,
                                            endDate = key.endDate
                                        )
                                    }
                                    entry<Screens.Inputting> { key ->
                                        Inputting(
                                            navigator = navigator,
                                            startDate = key.startDate,
                                            endDate = key.endDate,
                                            examId = key.examId
                                        )
                                    }
                                    entry<Screens.About> { About(navigator = navigator) }
                                    entry<Screens.Signin> { Signin(navigator = navigator) }
                                    entry<Screens.Detail> { key ->
                                        SecureScreen(
                                            enabled = settings.secureFlagEnabled &&
                                                    ProtectedScreen.DETAIL in protectedScreens,
                                        ) {
                                            AppLockGate(
                                                biometricLockEnabled = biometricLockEnabled &&
                                                        ProtectedScreen.DETAIL in protectedScreens,
                                                onCancel = { navigator.goBack() },
                                            ) {
                                                Detail(navigator = navigator, examId = key.examId)
                                            }
                                        }
                                    }
                                    entry<Screens.Prophets> { key ->
                                        SecureScreen(
                                            enabled = settings.secureFlagEnabled &&
                                                    ProtectedScreen.PROPHETS in protectedScreens,
                                        ) {
                                            AppLockGate(
                                                biometricLockEnabled = biometricLockEnabled &&
                                                        ProtectedScreen.PROPHETS in protectedScreens,
                                                onCancel = { navigator.goBack() },
                                            ) {
                                                Prophets(
                                                    navigator = navigator,
                                                    examId = key.examId,
                                                    sessionId = key.sessionId
                                                )
                                            }
                                        }
                                    }
                                    entry<Screens.LlmSettings> { LlmSettings(navigator = navigator) }
                                    entry<Screens.Privacy> { Privacy(navigator = navigator) }
                                    entry<Screens.Biometric> { Biometric(navigator = navigator) }
                                    entry<Screens.Credits> { Credits(navigator = navigator) }
                                }
                                val entries = navigationState.toEntries(entryProvider)
                                val inputLock = remember { inactiveSceneInputLock() }
                                CompositionLocalProvider(LocalCurrentSceneKey provides entries.lastOrNull()?.contentKey) {
                                    NavDisplay(
                                        entries = entries,
                                        onBack = { navigator.goBack() },
                                        transitionSpec = forwardTransition,
                                        popTransitionSpec = popTransition,
                                        predictivePopTransitionSpec = predictivePopTransition,
                                        sceneStrategies = remember { listOf(DialogSceneStrategy()) },
                                        sceneDecoratorStrategies = remember { listOf(inputLock) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeChatIntent(intent)
        consumeExamIntent(intent)
    }

    /** Reads the "open this conversation" request carried by a reply notification */
    private fun consumeChatIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(ChatNotifier.EXTRA_OPEN_CHAT, false) != true) return
        openChatRequest.value = intent.getLongExtra(ChatNotifier.EXTRA_SESSION_ID, 0L)
        intent.removeExtra(ChatNotifier.EXTRA_OPEN_CHAT)
    }

    /** Reads the "open this exam" request carried by an exam reminder */
    private fun consumeExamIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(PushNotifier.EXTRA_OPEN_EXAM, false) != true) return
        openExamRequest.value = intent.getLongExtra(PushNotifier.EXTRA_EXAM_ID, 0L)
            .takeIf { it > 0L }
        intent.removeExtra(PushNotifier.EXTRA_OPEN_EXAM)
        intent.removeExtra(PushNotifier.EXTRA_EXAM_ID)
    }

    /** Stores the registration token; the service also receives it when Firebase refreshes it */
    private fun registerForPush() {
        try {
            val messaging = FirebaseMessaging.getInstance()
            @Suppress("DEPRECATION")
            messaging.token.addOnCompleteListener { task ->
                val token = if (task.isSuccessful) task.result else null
                if (!token.isNullOrBlank()) {
                    PushPreferences.saveToken(this, token)
                    if (BuildConfig.DEBUG) Log.d(TAG, "Push token: $token")
                    return@addOnCompleteListener
                }
                // A project that enables the installation-id registration mode rejects getToken(),
                // and then delivers the token through onRegistered instead
                messaging.register().addOnFailureListener { error ->
                    Log.w(TAG, "Push registration failed", error)
                }
            }
        } catch (_: IllegalStateException) {
            Log.d(TAG, "Firebase Messaging is not configured, skipping registration")
        }
    }
}
