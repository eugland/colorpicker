package com.primortex.color.service

import android.app.Activity
import android.content.Context
import com.google.android.play.core.ktx.launchReview
import com.google.android.play.core.ktx.requestReview
import com.google.android.play.core.review.ReviewManagerFactory
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

/**
 * Asks for a Google Play rating one time, after the user saves a color and has at least
 * [MIN_SAVED_COLORS] saved colors. Google Play decides if the dialog really shows.
 */
@Singleton
class ReviewPrompter @Inject constructor(
    @ApplicationContext context: Context,
    private val recentPicksService: RecentPicksService
) {
    private companion object {
        const val MIN_SAVED_COLORS = 3
        const val PREFS_NAME = "review_prompt"
        const val PREF_KEY_ASKED = "asked_v1"
        const val DELAY_AFTER_SAVE_MS = 1_500L
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Suspends until the moment to ask, then starts the Google Play review flow. */
    suspend fun promptAfterSave(activity: Activity) {
        if (prefs.getBoolean(PREF_KEY_ASKED, false)) return

        // A save adds exactly one color. The first load from the database adds many at once
        // and must not start the prompt.
        var previousCount: Int? = null
        recentPicksService.saved.first { saved ->
            val savedOneMore = previousCount?.let { saved.size == it + 1 } == true
            previousCount = saved.size
            savedOneMore && saved.size >= MIN_SAVED_COLORS
        }

        // Let the "saved" message show first.
        delay(DELAY_AFTER_SAVE_MS)
        prefs.edit().putBoolean(PREF_KEY_ASKED, true).apply()
        runCatching {
            val manager = ReviewManagerFactory.create(activity)
            manager.launchReview(activity, manager.requestReview())
        }
    }
}
