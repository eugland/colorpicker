package com.primortex.color.service

import android.content.Context
import android.util.Log
import com.primortex.color.analytics.AnalyticsTracker
import com.primortex.color.app.PickedColor
import com.primortex.color.service.recentpicks.RecentPickHistoryEntity
import com.primortex.color.service.recentpicks.SavedPickEntity
import com.primortex.color.service.recentpicks.toPickedColor
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicLong

@Singleton
class RecentPicksService @Inject constructor(
    @ApplicationContext context: Context,
    private val analyticsTracker: AnalyticsTracker,
    private val colorService: ColorService,
    appDatabase: AppDatabase
) {
    private companion object {
        const val MAX = 100
        const val PREFS_NAME = "recent_picks_flags"
        const val PREF_KEY_FIRST_PICK_LOGGED = "first_pick_logged_v1"
        const val PREF_KEY_FIRST_SAVE_LOGGED = "first_saved_logged_v1"
    }

    private val appContext = context.applicationContext
    // One write at a time, in call order: two quick picks must not swap places in the history.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))

    // One write at a time, from start to end. Every Room call suspends, and without the lock the
    // next write could run in the middle of this one (an unsave reads, then deletes).
    private val writeLock = Mutex()

    private fun write(block: suspend () -> Unit) {
        scope.launch { writeLock.withLock { block() } }
    }
    private val dao = appDatabase.recentPicksDao()
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val timestampCounter = AtomicLong(System.currentTimeMillis())

    val history: StateFlow<List<PickedColor>> = dao.observeHistory(MAX)
        .combine(colorService.catalogVersion) { rows, _ -> rows.map { colorService.localized(it.toPickedColor()) } }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val saved: StateFlow<List<PickedColor>> = dao.observeSaved(MAX)
        .combine(colorService.catalogVersion) { rows, _ -> rows.map { colorService.localized(it.toPickedColor()) } }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    private var firstPickLogged = false
    private var firstSavedLogged = false

    init {
        firstPickLogged = prefs.getBoolean(PREF_KEY_FIRST_PICK_LOGGED, false)
        firstSavedLogged = prefs.getBoolean(PREF_KEY_FIRST_SAVE_LOGGED, false)
        Log.d("RecentPicksService", "Recent picks Room flow initialized")
    }

    fun addPick(pick: PickedColor, source: String = "unknown") {
        analyticsTracker.logColorPicked(pick, source)
        if (!firstPickLogged) {
            analyticsTracker.logFirstColorPick(pick)
            firstPickLogged = true
            prefs.edit().putBoolean(PREF_KEY_FIRST_PICK_LOGGED, true).apply()
        }
        write {
            dao.upsertHistory(
                RecentPickHistoryEntity(argb = pick.argb, name = pick.name, updatedAt = nextTimestamp())
            )
            dao.trimHistory(MAX)
        }
    }

    fun clear() {
        analyticsTracker.logRecentsCleared()
        write { dao.clearHistory() }
    }

    fun clearSaved() {
        analyticsTracker.logSavedCleared()
        write { dao.clearSaved() }
    }

    fun addSaved(pick: PickedColor) {
        write {
            dao.upsertSaved(
                SavedPickEntity(argb = pick.argb, name = pick.name, updatedAt = nextTimestamp())
            )
            dao.trimSaved(MAX)
            analyticsTracker.logColorSaved(pick, action = "saved")
            if (!firstSavedLogged) {
                analyticsTracker.logFirstColorSaved(pick)
                firstSavedLogged = true
                prefs.edit().putBoolean(PREF_KEY_FIRST_SAVE_LOGGED, true).apply()
            }
        }
    }

    fun removeSaved(argb: Int) {
        write {
            val removed = dao.getSavedByArgb(argb)?.toPickedColor()
            dao.deleteSavedByArgb(argb)
            removed?.let { analyticsTracker.logColorSaved(it, action = "removed") }
        }
    }

    fun toggleSaved(pick: PickedColor, isCurrentlySaved: Boolean) {
        write {
            if (isCurrentlySaved) {
                dao.deleteSavedByArgb(pick.argb)
                analyticsTracker.logColorSaved(pick, action = "removed")
            } else {
                dao.upsertSaved(
                    SavedPickEntity(argb = pick.argb, name = pick.name, updatedAt = nextTimestamp())
                )
                dao.trimSaved(MAX)
                analyticsTracker.logColorSaved(pick, action = "saved")
                if (!firstSavedLogged) {
                    analyticsTracker.logFirstColorSaved(pick)
                    firstSavedLogged = true
                    prefs.edit().putBoolean(PREF_KEY_FIRST_SAVE_LOGGED, true).apply()
                }
            }
        }
    }

    suspend fun seedHistoryIfEmpty(picks: List<PickedColor>) {
        if (dao.loadHistory(MAX).isEmpty() && picks.isNotEmpty()) {
            val now = nextTimestamp()
            val entities = picks.mapIndexed { index, pick ->
                RecentPickHistoryEntity(argb = pick.argb, name = pick.name, updatedAt = now - index)
            }
            dao.insertHistory(entities)
            dao.trimHistory(MAX)
        }
    }

    suspend fun seedSavedIfEmpty(picks: List<PickedColor>) {
        if (dao.loadSaved(MAX).isEmpty() && picks.isNotEmpty()) {
            val now = nextTimestamp()
            val entities = picks.mapIndexed { index, pick ->
                SavedPickEntity(argb = pick.argb, name = pick.name, updatedAt = now - index)
            }
            dao.insertSaved(entities)
            dao.trimSaved(MAX)
        }
    }

    private fun nextTimestamp(): Long {
        val now = System.currentTimeMillis()
        return timestampCounter.updateAndGet { previous ->
            if (now > previous) now else previous + 1
        }
    }
}
