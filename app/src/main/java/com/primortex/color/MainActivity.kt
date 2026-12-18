package com.primortex.color

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.primortex.color.analytics.AnalyticsTracker
import com.primortex.color.app.ColorApp
import com.primortex.color.app.LaunchRequest
import com.primortex.color.app.StartupViewModel
import com.primortex.color.i18n.LanguageCache
import com.primortex.color.i18n.LocaleManagerBridge
import com.primortex.color.i18n.LocaleUtil
import com.primortex.color.data.enums.ThemeMode
import com.primortex.color.service.ReviewPrompter
import com.primortex.color.service.SeedService
import com.primortex.color.service.SettingsService
import com.primortex.color.ui.theme.ColorTheme
import com.primortex.color.ui.components.AnimatedSplashHost
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val startupViewModel: StartupViewModel by viewModels()
    @Inject
    lateinit var settingsService: SettingsService
    @Inject
    lateinit var analyticsTracker: AnalyticsTracker
    @Inject
    lateinit var seedService: SeedService
    @Inject
    lateinit var reviewPrompter: ReviewPrompter

    /** The screen that a share or a launcher shortcut asked for; null when there is none. */
    private val launchRequest = MutableStateFlow<LaunchRequest?>(null)

    override fun attachBaseContext(newBase: Context) {
        val cachedTag = LanguageCache.get(newBase)
        val systemLocales = LocaleManagerBridge.getApplicationLocales(newBase)
        val systemTag = if (systemLocales.isEmpty) null else systemLocales[0]?.toLanguageTag()
        // From Android 13 the platform owns the per-app language and the user can change it
        // in system settings, so it wins over the cache. Older versions have only the cache.
        val tag =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) systemTag else cachedTag

        if (tag != cachedTag) {
            LanguageCache.set(newBase, tag)
        }

        super.attachBaseContext(LocaleUtil.wrap(newBase, tag))
    }

    /** Whether status and navigation bar icons are dark; chosen by [ColorApp] per screen. */
    private var darkBarIcons = false

    private fun applyBarIconStyle() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = darkBarIcons
            isAppearanceLightNavigationBars = darkBarIcons
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        splashScreen.setOnExitAnimationListener { splashProvider ->
            splashProvider.remove()
            // Removing the splash screen resets the bar icons to the XML theme's values.
            applyBarIconStyle()
        }
        enableEdgeToEdge()
        // A language change can recreate the activity before the request is handled,
        // so a request that is still pending is read from the intent again.
        if (savedInstanceState == null || savedInstanceState.getBoolean(STATE_LAUNCH_REQUEST_PENDING)) {
            launchRequest.value = LaunchRequest.from(intent)
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                reviewPrompter.promptAfterSave(this@MainActivity)
            }
        }
        setContent {
            LaunchedEffect(Unit) {
                seedService.seedOnInit()
            }
            val themeMode by settingsService.themeMode.collectAsStateWithLifecycle()
            val startupReady by startupViewModel.isReady.collectAsStateWithLifecycle()
            val pendingLaunchRequest by launchRequest.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val darkTheme by remember {
                derivedStateOf {
                    when (themeMode) {
                        ThemeMode.DARK -> true
                        ThemeMode.LIGHT -> false
                        ThemeMode.SYSTEM -> systemDark
                    }
                }
            }

            ColorTheme(darkTheme = darkTheme) {
                AnimatedSplashHost(showContent = startupReady) {
                    ColorApp(
                        settingsService = settingsService,
                        launchRequest = pendingLaunchRequest,
                        onLaunchRequestHandled = { launchRequest.value = null },
                        // From Android 13 the system rebuilds the activity for the new language.
                        onLanguageChanged = {
                            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) recreate()
                        },
                        onBarIconStyle = { dark ->
                            darkBarIcons = dark
                            applyBarIconStyle()
                        },
                        onScreenViewed = { screenName, screenClass ->
                            analyticsTracker.logScreenView(screenName, screenClass)
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        LaunchRequest.from(intent)?.let { launchRequest.value = it }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_LAUNCH_REQUEST_PENDING, launchRequest.value != null)
    }

    private companion object {
        const val STATE_LAUNCH_REQUEST_PENDING = "launch_request_pending"
    }
}


