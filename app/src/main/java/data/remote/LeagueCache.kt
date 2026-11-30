
package com.example.onestopfootball.data.remote

import android.content.Context

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex

// ============================================
// CACHE DATA MODEL
// ============================================

data class LeagueCacheEntry<T>(
    val data: T,
    val savedAt: Long
) {

    fun isFresh(ttlMillis: Long): Boolean {

        return System.currentTimeMillis() - savedAt < ttlMillis
    }
}

// ============================================
// LEAGUE CACHE MANAGER
// ============================================

object LeagueCache {

    private const val PREFS_NAME = "one_stop_football_league_cache"

    private val gson = Gson()

    // Cache expiration
    const val STANDINGS_TTL_MS =
        12 * 60 * 60 * 1000L

    const val PLAYER_STATS_TTL_MS =
        6 * 60 * 60 * 1000L

    // Gson types
    private val standingsType =
        object : TypeToken<List<List<LeagueStanding>>>() {}.type

    private val playersType =
        object : TypeToken<List<LeagueTopPlayer>>() {}.type

    private fun preferences(context: Context) =
        context.applicationContext.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

    // ========================================
    // GENERIC READ CACHE
    // ========================================

    private fun <T> readCache(
        context: Context,
        key: String,
        type: java.lang.reflect.Type
    ): LeagueCacheEntry<T>? {

        val prefs = preferences(context)

        val json = prefs.getString(key, null)
            ?: return null

        val savedAt = prefs.getLong(
            "${key}_saved_at",
            0L
        )

        if (savedAt == 0L) {
            return null
        }

        return try {

            val data = gson.fromJson<T>(
                json,
                type
            ) ?: return null

            LeagueCacheEntry(
                data = data,
                savedAt = savedAt
            )

        } catch (e: Exception) {

            null
        }
    }

    // ========================================
    // GENERIC SAVE CACHE
    // ========================================

    private fun saveCache(
        context: Context,
        key: String,
        data: Any
    ) {

        val currentTime = System.currentTimeMillis()

        preferences(context)
            .edit()
            .putString(
                key,
                gson.toJson(data)
            )
            .putLong(
                "${key}_saved_at",
                currentTime
            )
            .apply()
    }

    // ========================================
    // CACHE KEYS
    // ========================================

    private fun standingsKey(
        leagueId: Int,
        season: Int
    ) = "standings_${leagueId}_${season}"

    private fun scorersKey(
        leagueId: Int,
        season: Int
    ) = "scorers_${leagueId}_${season}"

    private fun assistsKey(
        leagueId: Int,
        season: Int
    ) = "assists_${leagueId}_${season}"

    // ========================================
    // STANDINGS CACHE
    // ========================================

    fun getStandings(
        context: Context,
        leagueId: Int,
        season: Int
    ): LeagueCacheEntry<List<List<LeagueStanding>>>? {

        return readCache(
            context,
            standingsKey(leagueId, season),
            standingsType
        )
    }

    fun saveStandings(
        context: Context,
        leagueId: Int,
        season: Int,
        data: List<List<LeagueStanding>>
    ) {

        saveCache(
            context,
            standingsKey(leagueId, season),
            data
        )
    }

    // ========================================
    // TOP SCORERS CACHE
    // ========================================

    fun getTopScorers(
        context: Context,
        leagueId: Int,
        season: Int
    ): LeagueCacheEntry<List<LeagueTopPlayer>>? {

        return readCache(
            context,
            scorersKey(leagueId, season),
            playersType
        )
    }

    fun saveTopScorers(
        context: Context,
        leagueId: Int,
        season: Int,
        data: List<LeagueTopPlayer>
    ) {

        saveCache(
            context,
            scorersKey(leagueId, season),
            data
        )
    }

    // ========================================
    // TOP ASSISTS CACHE
    // ========================================

    fun getTopAssists(
        context: Context,
        leagueId: Int,
        season: Int
    ): LeagueCacheEntry<List<LeagueTopPlayer>>? {

        return readCache(
            context,
            assistsKey(leagueId, season),
            playersType
        )
    }

    fun saveTopAssists(
        context: Context,
        leagueId: Int,
        season: Int,
        data: List<LeagueTopPlayer>
    ) {

        saveCache(
            context,
            assistsKey(leagueId, season),
            data
        )
    }
}

// ============================================
// API REQUEST RATE LIMITER
// ============================================

object LeagueRequestGate {

    private const val MIN_REQUEST_INTERVAL = 7000L

    private val mutex = Mutex()

    private var lastRequestAt = 0L

    suspend fun waitTurn() {

        mutex.lock()

        try {

            val elapsed =
                System.currentTimeMillis() - lastRequestAt

            val waitTime = (
                    MIN_REQUEST_INTERVAL - elapsed
                    ).coerceAtLeast(0L)

            if (waitTime > 0) {
                delay(waitTime)
            }

            lastRequestAt = System.currentTimeMillis()

        } finally {

            mutex.unlock()
        }
    }
}
