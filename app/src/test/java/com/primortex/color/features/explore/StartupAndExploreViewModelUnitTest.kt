package com.primortex.color.features.explore

import android.content.Context
import com.primortex.color.analytics.AnalyticsTracker
import com.primortex.color.app.StartupViewModel
import com.primortex.color.data.enums.CrosshairShape
import com.primortex.color.data.enums.CrosshairSize
import com.primortex.color.data.enums.PickerSensitivity
import com.primortex.color.data.enums.ThemeMode
import com.primortex.color.service.ColorCatalogCoordinator
import com.primortex.color.service.ColorCatalogImportService
import com.primortex.color.service.ColorCatalogRepository
import com.primortex.color.service.ColorService
import com.primortex.color.service.SettingsService
import com.primortex.color.testing.NoAnalytics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class StartupAndExploreViewModelUnitTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private var job: Job? = null

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() {
        job?.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun startup_isNotReadyBeforeItsTasks_andReadyAfter() {
        val dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        val vm = StartupViewModel()

        assertFalse(vm.isReady.value)
        dispatcher.scheduler.advanceUntilIdle()
        assertTrue(vm.isReady.value)
    }

    @Test
    fun explore_showsTheCurrentSettings_andFollowsChanges() {
        val colorService = ColorService(emptyList())
        val settings = SettingsService(
            context = context,
            colorCatalogCoordinator = ColorCatalogCoordinator(
                ColorCatalogRepository(context, ColorCatalogImportService()),
                colorService
            ),
            analyticsTracker = AnalyticsTracker(NoAnalytics)
        )
        // SettingsService reads the stored values in the background; a setter called before that
        // ends would be overwritten. Its last step loads the catalog a second time (the first load
        // is the coordinator's own), so a second catalog version means the values are in.
        waitUntil { colorService.catalogVersion.value >= 2 }
        val vm = ExploreViewModel(settings)
        job = CoroutineScope(Dispatchers.Unconfined).launch { vm.uiState.collect { } }

        assertEquals(
            ExploreUiState(
                themeMode = settings.themeMode.value,
                appLanguage = settings.appLanguage.value,
                crosshairSize = settings.crosshairSize.value,
                crosshairShape = settings.crosshairShape.value,
                crosshairSensitivity = settings.pickerSensitivity.value
            ),
            vm.uiState.value
        )

        // The settings store is shared by all tests in the process. These are the values that
        // SettingsServiceUnitTest stores too, and the language is left alone, so no other test
        // sees a new value.
        val language = settings.appLanguage.value
        settings.setThemeMode(ThemeMode.DARK)
        settings.setCrosshairSize(CrosshairSize.Large)
        settings.setCrosshairShape(CrosshairShape.Cross)
        settings.setPickerSensitivity(PickerSensitivity.High)

        val expected = ExploreUiState(
            themeMode = ThemeMode.DARK,
            appLanguage = language,
            crosshairSize = CrosshairSize.Large,
            crosshairShape = CrosshairShape.Cross,
            crosshairSensitivity = PickerSensitivity.High
        )
        waitUntil { vm.uiState.value == expected }
    }

    private fun waitUntil(timeoutMs: Long = 3000, condition: () -> Boolean) {
        val start = System.currentTimeMillis()
        while (!condition()) {
            if (System.currentTimeMillis() - start > timeoutMs) throw AssertionError("Timed out waiting for condition")
            Thread.sleep(25)
        }
    }
}
