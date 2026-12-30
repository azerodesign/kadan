package com.azerostudio.kadan

import com.azerostudio.kadan.ui.theme.mirrorTheme

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.net.Uri
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.azerostudio.kadan.ui.theme.ThemeMode
import com.azerostudio.kadan.ui.theme.ThemePreferences
import com.azerostudio.kadan.widget.KadanWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.azerostudio.kadan.data.KadanDatabase
import com.azerostudio.kadan.data.CustomCategoryRepository
import com.azerostudio.kadan.data.NoteRepository
import com.azerostudio.kadan.data.TaskRepository
import com.azerostudio.kadan.focus.ACTION_OPEN_SESSION
import com.azerostudio.kadan.focus.isFocusAccessibilityEnabled
import com.azerostudio.kadan.notifications.NotificationHelper
import com.azerostudio.kadan.notifications.ReminderScheduler
import com.azerostudio.kadan.ui.KadanViewModel
import com.azerostudio.kadan.ui.StreakPreferences
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.azerostudio.kadan.ui.EmberWelcome
import com.azerostudio.kadan.ui.HomeScreen
import com.azerostudio.kadan.ui.KadanSplash
import com.azerostudio.kadan.ui.theme.KadanTheme

/*
 * MainActivity — the single activity of Kadan v1.4.
 *
 * v1.2 additions (kept in v1.3/v1.4): theme mode is read from DataStore (ThemePreferences)
 * and resolved here, and every task save/remove also refreshes the
 * Hari Ini home widget so the widget never shows stale counts.
 *
 * The welcome flow is exclusive to new installs. Android permissions
 * stay contextual on Home, task creation and Focus.
 *
 * Capture from a notification: the PR nudge PendingIntent launches this
 * activity with EXTRA_OPEN_CAPTURE=true and a pre-selected category.
 * onNewIntent forwards that to the ViewModel so the sheet opens even if
 * the app was already running (launchMode=singleTop).
 */
class MainActivity : ComponentActivity() {
    override fun onUserInteraction() {
        super.onUserInteraction()
        com.azerostudio.kadan.community.Telemetry.used(this)
    }


    private var exactAlarmGranted by mutableStateOf(true)
    private var permissionRefresh by mutableIntStateOf(0)
    private var accessSetupComplete by mutableStateOf(false)
    private var showReleaseNotes by mutableStateOf(false)
    private var updatePageRequest by mutableIntStateOf(0)
    // Splash v2.1.1: hanya cold start biasa. Dibuka dari notifikasi
    // (capture/knote/fokus/sesi) = langsung ke tujuan, tanpa splash.
    private var showSplash by mutableStateOf(true)

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { permissionRefresh++ }

    private val viewModel: KadanViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val database = KadanDatabase.get(applicationContext)
                val repository = TaskRepository(database.taskDao())
                return KadanViewModel(
                    repository = repository,
                    noteRepository = NoteRepository(database.noteDao()),
                    customCategoryRepository = CustomCategoryRepository(database.customCategoryDao()),
                    onTaskSaved = { task ->
                        val exact = ReminderScheduler.scheduleDue(applicationContext, task)
                        KadanWidgetProvider.requestUpdate(applicationContext)
                        exact
                    },
                    onTaskRemoved = { taskId ->
                        ReminderScheduler.cancelDue(applicationContext, taskId)
                        KadanWidgetProvider.requestUpdate(applicationContext)
                    },
                    onTaskSnoozed = { task, minutes ->
                        ReminderScheduler.snooze(applicationContext, task, minutes)
                    },
                    onNoteReminderChanged = { note ->
                        ReminderScheduler.scheduleNoteReminder(applicationContext, note)
                    },
                    onTaskCompleted = {
                        // Scope sendiri: catatan ledger tidak boleh
                        // batal hanya karena activity sedang ditutup.
                        CoroutineScope(Dispatchers.IO).launch {
                            StreakPreferences.recordCompletion(applicationContext)
                            KadanWidgetProvider.requestUpdate(applicationContext)
                        }
                    }
                ) as T
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // SplashScreen API: harus sebelum super.onCreate/setContent.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        val setup = getSharedPreferences("kadan_access_setup", MODE_PRIVATE)
        val install = packageManager.getPackageInfo(packageName, 0)
        accessSetupComplete = setup.getBoolean("complete", false) ||
            (!setup.contains("welcome_step") && install.lastUpdateTime > install.firstInstallTime)
        showReleaseNotes = getSharedPreferences("kadan_release_notes", MODE_PRIVATE)
            .getString("seen_version", null) != BuildConfig.VERSION_NAME
        exactAlarmGranted = ReminderScheduler.canScheduleExactAlarms(this)
        if (savedInstanceState != null || intent?.action == ACTION_OPEN_SESSION ||
            intent?.getBooleanExtra(NotificationHelper.EXTRA_OPEN_NOTES, false) == true ||
            intent?.getBooleanExtra(NotificationHelper.EXTRA_OPEN_CAPTURE, false) == true ||
            intent?.getBooleanExtra(NotificationHelper.EXTRA_OPEN_FOCUS, false) == true ||
            intent?.getBooleanExtra(NotificationHelper.EXTRA_OPEN_STREAKS, false) == true ||
            intent?.getBooleanExtra(EXTRA_OPEN_UPDATES, false) == true
        ) {
            showSplash = false
        }
        handleIncomingIntent(intent)

        enableEdgeToEdge()
        setContent {
            val refresh = permissionRefresh
            val notificationsGranted = androidx.compose.runtime.remember(refresh) {
                (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
                    NotificationManagerCompat.from(this).areNotificationsEnabled()
            }
            val accessibilityGranted = androidx.compose.runtime.remember(refresh) {
                isFocusAccessibilityEnabled(this)
            }
            val themeMode = androidx.compose.runtime.remember { ThemePreferences.themeModeFlow(applicationContext) }
                .collectAsState(initial = null).value ?: return@setContent
            val reduceMotion = androidx.compose.runtime.remember { ThemePreferences.reduceMotionFlow(applicationContext) }
                .collectAsState(initial = null).value?.let { it || !android.animation.ValueAnimator.areAnimatorsEnabled() } ?: return@setContent
            androidx.compose.runtime.LaunchedEffect(themeMode, reduceMotion, isSystemInDarkTheme()) {
                applicationContext.mirrorTheme(themeMode, reduceMotion)
            }
            val darkTheme = when (themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK, ThemeMode.MONOCHROME -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            androidx.compose.runtime.LaunchedEffect(darkTheme) {
                androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
            KadanTheme(darkTheme = darkTheme, monochrome = themeMode == ThemeMode.MONOCHROME) {
              Box(Modifier.fillMaxSize()) {
                if (!accessSetupComplete) {
                    EmberWelcome(
                        setup, themeMode, reduceMotion,
                        onTheme = { lifecycleScope.launch { ThemePreferences.setThemeMode(applicationContext, it) } },
                        onMotion = { lifecycleScope.launch { ThemePreferences.setReduceMotion(applicationContext, it) } },
                        onFinish = { goal ->
                            getSharedPreferences("kadan_release_notes", MODE_PRIVATE).edit()
                                .putString("seen_version", BuildConfig.VERSION_NAME).apply()
                            showReleaseNotes = false
                            setup.edit().putBoolean("complete", true).remove("welcome_step").apply()
                            if (intent.action == Intent.ACTION_MAIN) {
                                when (goal) {
                                    "Knote" -> viewModel.requestNotes()
                                    "Fokus" -> viewModel.requestFocusScreen()
                                }
                            }
                            accessSetupComplete = true
                        }
                    )
                } else {
                    HomeScreen(
                        viewModel = viewModel,
                        onOpenExactAlarmSettings = {
                            ReminderScheduler.openExactAlarmSettings(this@MainActivity)
                        },
                        onOpenNotificationSettings = {
                            if (Build.VERSION.SDK_INT >= 33 && !setup.getBoolean("notification_requested", false) &&
                                ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            ) {
                                setup.edit().putBoolean("notification_requested", true).apply()
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
                            }
                        },
                        exactAlarmGranted = exactAlarmGranted,
                        notificationsGranted = notificationsGranted,
                        accessibilityGranted = accessibilityGranted,
                        onOpenAccessibilitySettings = {
                            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                        },
                        themeMode = themeMode,
                        darkTheme = darkTheme,
                        showReleaseNotes = showReleaseNotes,
                        updatePageRequest = updatePageRequest,
                        onThemeModeChange = { mode ->
                            lifecycleScope.launch {
                                ThemePreferences.setThemeMode(applicationContext, mode)
                            }
                        },
                        onDismissReleaseNotes = {
                            getSharedPreferences("kadan_release_notes", MODE_PRIVATE).edit()
                                .putString("seen_version", BuildConfig.VERSION_NAME).apply()
                            showReleaseNotes = false
                        }
                    )
                }
                if (showSplash) {
                    KadanSplash(reduceMotion = reduceMotion) { showSplash = false }
                }
              }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        com.azerostudio.kadan.update.checkUpdatesOnOpen(this)
        // Re-check on return from the system alarm settings screen, so
        // the banner disappears without requiring an app restart.
        exactAlarmGranted = ReminderScheduler.canScheduleExactAlarms(this)
        permissionRefresh++
        KadanWidgetProvider.requestUpdate(this)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(EXTRA_OPEN_UPDATES, false)) {
            updatePageRequest++
            intent.removeExtra(EXTRA_OPEN_UPDATES)
        }
        if (intent.action == ACTION_OPEN_SESSION) viewModel.requestFocusScreen()
        if (intent.getBooleanExtra(NotificationHelper.EXTRA_OPEN_NOTES, false)) {
            viewModel.requestNotes()
        }
        if (intent.getBooleanExtra(NotificationHelper.EXTRA_OPEN_STREAKS, false)) {
            viewModel.requestStreaks()
        }
        if (intent.getBooleanExtra(NotificationHelper.EXTRA_OPEN_CAPTURE, false)) {
            val category = intent.getStringExtra("kadan_capture_category") ?: "PR"
            viewModel.openCapture(category)
        }
        if (intent.getBooleanExtra(NotificationHelper.EXTRA_OPEN_FOCUS, false)) {
            val taskId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_ID, -1L)
            if (taskId != -1L) {
                viewModel.openFocusSession(taskId)
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_UPDATES = "com.azerostudio.kadan.OPEN_UPDATES"
    }
}
