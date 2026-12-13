package com.primortex.color.features.explore

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.primortex.color.R

@Composable
fun ExploreRoute(
    innerPadding: PaddingValues,
    onBack: (() -> Unit)? = null,
    onNavigate: (ExploreDestination) -> Unit
) {
    val viewModel: ExploreViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    ExploreScreen(
        uiState = uiState,
        innerPadding = innerPadding,
        onBack = onBack,
        onAction = { action ->
            when (action) {
                ExploreUiAction.OpenThemeSettings -> onNavigate(ExploreDestination.ThemeSettings)
                ExploreUiAction.OpenLanguageSettings -> onNavigate(ExploreDestination.LanguageSettings)
                ExploreUiAction.OpenCrosshairSettings -> onNavigate(ExploreDestination.CrosshairSettings)
                ExploreUiAction.OpenCopyright -> onNavigate(ExploreDestination.Copyright)
                ExploreUiAction.OpenPrivacy -> onNavigate(ExploreDestination.Privacy)
                ExploreUiAction.OpenTerms -> onNavigate(ExploreDestination.Terms)
                ExploreUiAction.OpenUsage -> onNavigate(ExploreDestination.Usage)
                ExploreUiAction.OpenFeedbackForm -> sendFeedbackEmail(context)

                ExploreUiAction.OpenRateUs -> openUrl(
                    context,
                    "https://play.google.com/store/apps/details?id=com.primortex.color",
                    openInApp = true
                )

                ExploreUiAction.ShareApp -> shareText(context)
            }
        }
    )
}

private fun openUrl(context: Context, url: String, openInApp: Boolean) {
    val uri = url.toUri()
    if (openInApp) {
        val customTabsIntent = CustomTabsIntent.Builder().build()
        customTabsIntent.launchUrl(context, uri)
    } else {
        val intent = Intent(Intent.ACTION_VIEW, uri)
        context.startActivity(intent)
    }
}

/** Developer contact address, the same one that the Play Store listing shows. */
private const val SUPPORT_EMAIL = "eugene.r.w.12@gmail.com"

/**
 * Opens an email draft in the mail app the user picks. The draft ends with the app version,
 * Android version and device model; the user sees them and can delete them before sending.
 */
private fun sendFeedbackEmail(context: Context) {
    val appVersion = context.packageManager.getPackageInfo(context.packageName, 0).versionName
    val details =
        "App $appVersion, Android ${Build.VERSION.RELEASE}, ${Build.MANUFACTURER} ${Build.MODEL}"
    val intent = Intent(Intent.ACTION_SENDTO, "mailto:".toUri()).apply {
        putExtra(Intent.EXTRA_EMAIL, arrayOf(SUPPORT_EMAIL))
        putExtra(Intent.EXTRA_SUBJECT, "Color Picker feedback")
        putExtra(Intent.EXTRA_TEXT, "\n\n\n$details")
    }
    // The chooser shows the system "no apps" message when the device has no mail app.
    context.startActivity(Intent.createChooser(intent, null))
}

private fun shareText(context: Context) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        val text = context.getString(
            R.string.share_app_text,
            "https://play.google.com/store/apps/details?id=com.primortex.color"
        )
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, null))
}
