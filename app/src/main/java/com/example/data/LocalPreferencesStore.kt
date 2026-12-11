package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.PendingOfflineMatch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "bai_viet_prefs")

class LocalPreferencesStore(private val context: Context) {
    private val appContext = context.applicationContext

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val OFFLINE_POINTS = longPreferencesKey("offline_points")
        val OFFLINE_WINS = longPreferencesKey("offline_wins")
        val OFFLINE_MATCHES = longPreferencesKey("offline_matches")
        val PENDING_SYNC_QUEUE = stringSetPreferencesKey("pending_sync_queue")
    }

    val languageFlow: Flow<String> = appContext.dataStore.data.map { prefs ->
        prefs[Keys.LANGUAGE] ?: "vi"
    }

    val notificationsEnabledFlow: Flow<Boolean> = appContext.dataStore.data.map { prefs ->
        prefs[Keys.NOTIFICATIONS_ENABLED] ?: true
    }

    val offlinePointsFlow: Flow<Long> = appContext.dataStore.data.map { prefs ->
        prefs[Keys.OFFLINE_POINTS] ?: 0L
    }

    val offlineWinsFlow: Flow<Long> = appContext.dataStore.data.map { prefs ->
        prefs[Keys.OFFLINE_WINS] ?: 0L
    }

    val offlineMatchesFlow: Flow<Long> = appContext.dataStore.data.map { prefs ->
        prefs[Keys.OFFLINE_MATCHES] ?: 0L
    }

    val pendingSyncCountFlow: Flow<Int> = appContext.dataStore.data.map { prefs ->
        (prefs[Keys.PENDING_SYNC_QUEUE] ?: emptySet()).size
    }

    suspend fun setLanguage(lang: String) {
        val normalized = if (lang == "en") "en" else "vi"
        appContext.dataStore.edit { it[Keys.LANGUAGE] = normalized }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        appContext.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun recordOfflineStats(won: Boolean, pointsDelta: Long) {
        appContext.dataStore.edit { prefs ->
            prefs[Keys.OFFLINE_POINTS] = (prefs[Keys.OFFLINE_POINTS] ?: 0L) + pointsDelta
            prefs[Keys.OFFLINE_MATCHES] = (prefs[Keys.OFFLINE_MATCHES] ?: 0L) + 1L
            if (won) {
                prefs[Keys.OFFLINE_WINS] = (prefs[Keys.OFFLINE_WINS] ?: 0L) + 1L
            }
        }
    }

    suspend fun enqueuePendingMatch(match: PendingOfflineMatch) {
        if (match.userId.isBlank()) return
        val recordId = UUID.randomUUID().toString()
        val encoded = listOf(
            recordId,
            match.gameType,
            match.difficulty,
            match.won.toString(),
            match.pointsDelta.toString(),
            match.opponentNames.joinToString(",").replace("|", " "),
            match.summaryNote.replace("|", " "),
            match.roundsPlayed.toString(),
            match.durationSeconds.toString(),
            match.userId.replace("|", ""),
        ).joinToString("|")

        appContext.dataStore.edit { prefs ->
            val current = prefs[Keys.PENDING_SYNC_QUEUE] ?: emptySet()
            prefs[Keys.PENDING_SYNC_QUEUE] = current + encoded
        }
    }

    suspend fun getPendingMatches(): List<Pair<String, PendingOfflineMatch>> {
        val rawSet = appContext.dataStore.data.first()[Keys.PENDING_SYNC_QUEUE] ?: emptySet()
        return rawSet.mapNotNull { raw ->
            val parts = raw.split("|")
            if (parts.size < 9) return@mapNotNull null
            val match = PendingOfflineMatch(
                userId = parts.getOrNull(9).orEmpty(),
                gameType = parts[1],
                difficulty = parts[2],
                won = parts[3].toBooleanStrictOrNull() ?: false,
                pointsDelta = parts[4].toLongOrNull() ?: 0L,
                opponentNames = parts[5].split(",").filter { it.isNotBlank() },
                summaryNote = parts[6],
                roundsPlayed = parts[7].toLongOrNull() ?: 1L,
                durationSeconds = parts[8].toLongOrNull() ?: 0L,
            )
            raw to match
        }
    }

    suspend fun removePendingMatch(rawEntry: String) {
        appContext.dataStore.edit { prefs ->
            val current = prefs[Keys.PENDING_SYNC_QUEUE] ?: emptySet()
            prefs[Keys.PENDING_SYNC_QUEUE] = current - rawEntry
        }
    }
}
