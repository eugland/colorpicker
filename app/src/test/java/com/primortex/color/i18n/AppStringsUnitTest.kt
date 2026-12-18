package com.primortex.color.i18n

import android.app.LocaleManager
import android.content.Context
import android.os.LocaleList
import com.primortex.color.R
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.Locale

/** Strings outside Compose resources follow the language chosen in the app, not only the phone's. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class AppStringsUnitTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val defaultLocale = Locale.getDefault()
    private val appContextField = AppStrings::class.java.getDeclaredField("appContext").apply { isAccessible = true }
    private var contextBefore: Any? = null

    @Before
    fun setUp() {
        // AppStrings keeps the first context it gets for the whole process; give it this test's
        // and put the old one back afterwards, so later test classes see what they saw before.
        contextBefore = appContextField.get(AppStrings)
        appContextField.set(AppStrings, context)
        AppStrings.clear()
        LanguageCache.set(context, null)
    }

    @After
    fun tearDown() {
        LanguageCache.set(context, null)
        appContextField.set(AppStrings, contextBefore)
        AppStrings.clear()
        // LocaleUtil.wrap changes the default locale of the process.
        Locale.setDefault(defaultLocale)
    }

    @Test
    fun withoutAChosenLanguage_thePhoneLanguageIsUsed() {
        assertEquals("Copied HEX", AppStrings.get(R.string.hex_copied))
    }

    @Test
    fun formatArguments_areFilledIn_andEachValueIsCachedOnItsOwn() {
        assertEquals("Red already in palette", AppStrings.get(R.string.photo_already_in_palette, "Red"))
        assertEquals("Blue already in palette", AppStrings.get(R.string.photo_already_in_palette, "Blue"))
    }

    @Test
    fun theLanguageChosenInTheApp_isUsed_andAChangeIsNotHiddenByTheCache() {
        assertEquals("Copied HEX", AppStrings.get(R.string.hex_copied))

        LanguageCache.set(context, "de")

        assertEquals("HEX kopiert", AppStrings.get(R.string.hex_copied))
        assertEquals("Rot ist bereits in der Palette", AppStrings.get(R.string.photo_already_in_palette, "Rot"))

        LanguageCache.set(context, null)

        assertEquals("Copied HEX", AppStrings.get(R.string.hex_copied))
    }

    @Test
    fun withoutTheCache_thePerAppLanguageOfAndroidIsUsed() {
        context.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags("de")
        try {
            assertEquals("HEX kopiert", AppStrings.get(R.string.hex_copied))
        } finally {
            context.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.getEmptyLocaleList()
        }
    }

    @Test
    fun theLanguageChosenInTheApp_winsOverThePerAppLanguageOfAndroid() {
        context.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags("es")
        try {
            LanguageCache.set(context, "de")

            assertEquals("HEX kopiert", AppStrings.get(R.string.hex_copied))
        } finally {
            context.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.getEmptyLocaleList()
        }
    }

    @Test
    @Config(qualifiers = "de")
    fun thePhoneLanguage_isUsedWhenNothingWasChosen() {
        assertEquals("HEX kopiert", AppStrings.get(R.string.hex_copied))
    }
}
