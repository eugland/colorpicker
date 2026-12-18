package com.primortex.color.service

import android.app.Activity
import android.content.Context
import androidx.room.Room
import com.primortex.color.analytics.AnalyticsTracker
import com.primortex.color.app.PickedColor
import com.primortex.color.service.recentpicks.SavedPickEntity
import com.primortex.color.testing.NoAnalytics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * The Google Play rating request: once, after a save that brings the saved colors to 3 or more.
 * "Asked" is the stored flag; Google Play itself decides whether a dialog shows.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class ReviewPrompterUnitTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val prefs = context.getSharedPreferences("review_prompt", Context.MODE_PRIVATE)
    private val activity: Activity = Robolectric.buildActivity(Activity::class.java).get()
    private lateinit var db: AppDatabase
    private var job: Job? = null

    @Before
    fun setUp() {
        prefs.edit().clear().commit()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    }

    @After
    fun tearDown() {
        job?.cancel()
    }

    @Test
    fun loadingThreeSavedColorsAtStart_doesNotAsk_butTheNextSaveDoes() {
        runBlocking { (1..3).forEach { db.recentPicksDao().upsertSaved(SavedPickEntity(argb = it, name = "C$it", updatedAt = it.toLong())) } }
        val picks = newPicks()
        start(picks)

        waitUntil { picks.saved.value.size == 3 }
        Thread.sleep(WAIT_LONGER_THAN_THE_DELAY_MS)
        assertFalse(asked())

        picks.addSaved(color(4))
        waitUntil(timeoutMs = 5000) { asked() }
    }

    @Test
    fun theFirstAndSecondSave_doNotAsk_theThirdDoes() {
        val picks = newPicks()
        start(picks)

        // One save at a time, so the prompter sees each step: 1, then 2.
        picks.addSaved(color(1))
        waitUntil { picks.saved.value.size == 1 }
        picks.addSaved(color(2))
        waitUntil { picks.saved.value.size == 2 }
        Thread.sleep(WAIT_LONGER_THAN_THE_DELAY_MS)
        assertFalse(asked())

        picks.addSaved(color(3))
        waitUntil(timeoutMs = 5000) { asked() }
    }

    @Test
    fun removingAColor_doesNotAsk() {
        runBlocking { (1..4).forEach { db.recentPicksDao().upsertSaved(SavedPickEntity(argb = it, name = "C$it", updatedAt = it.toLong())) } }
        val picks = newPicks()
        start(picks)
        waitUntil { picks.saved.value.size == 4 }

        picks.removeSaved(4)
        waitUntil { picks.saved.value.size == 3 }
        Thread.sleep(WAIT_LONGER_THAN_THE_DELAY_MS)

        assertFalse(asked())
    }

    @Test
    fun afterAskingOnce_itNeverWaitsOrAsksAgain() {
        prefs.edit().putBoolean("asked_v1", true).commit()

        // Returns at once instead of waiting for a save; without the flag this would time out.
        runBlocking { withTimeout(1000) { ReviewPrompter(context, newPicks()).promptAfterSave(activity) } }
    }

    private fun newPicks() = RecentPicksService(context, AnalyticsTracker(NoAnalytics), ColorService(emptyList()), db)

    private fun start(picks: RecentPicksService) {
        job = CoroutineScope(Dispatchers.Default).launch { ReviewPrompter(context, picks).promptAfterSave(activity) }
    }

    private fun asked() = prefs.getBoolean("asked_v1", false)

    private fun color(i: Int) = PickedColor(argb = i, name = "C$i")

    private fun waitUntil(timeoutMs: Long = 3000, condition: () -> Boolean) {
        val start = System.currentTimeMillis()
        while (!condition()) {
            if (System.currentTimeMillis() - start > timeoutMs) throw AssertionError("Timed out waiting for condition")
            Thread.sleep(25)
        }
    }

    private companion object {
        // ReviewPrompter waits 1.5 s after the save before it asks.
        const val WAIT_LONGER_THAN_THE_DELAY_MS = 2000L
    }
}
