package com.example.decide.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.decide.decision.Decision
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.decisionsDataStore by preferencesDataStore(name = "decisions")
private val decisionsKey = stringPreferencesKey("decisions_json")

class DecisionStore(context: Context) {
    private val dataStore = context.applicationContext.decisionsDataStore
    private val json = Json {
        ignoreUnknownKeys = true
    }

    val decisions: Flow<List<Decision>> = dataStore.data
        .map { preferences ->
            decode(preferences[decisionsKey])
        }
        .catch {
            emit(emptyList())
        }

    suspend fun ensureDecision(title: String) {
        dataStore.edit { preferences ->
            val current = decode(preferences[decisionsKey])
            if (current.none { it.title == title }) {
                preferences[decisionsKey] = encode(current + Decision(title))
            }
        }
    }

    suspend fun upsert(decision: Decision) {
        dataStore.edit { preferences ->
            val current = decode(preferences[decisionsKey])
            val updated = if (current.any { it.title == decision.title }) {
                current.map { existing ->
                    if (existing.title == decision.title) decision else existing
                }
            } else {
                current + decision
            }
            preferences[decisionsKey] = encode(updated)
        }
    }

    suspend fun delete(title: String) {
        dataStore.edit { preferences ->
            val updated = decode(preferences[decisionsKey])
                .filterNot { it.title == title }
            preferences[decisionsKey] = encode(updated)
        }
    }

    private fun decode(value: String?): List<Decision> {
        if (value == null) return emptyList()
        return runCatching {
            json.decodeFromString<List<Decision>>(value)
        }.getOrDefault(emptyList())
    }

    private fun encode(decisions: List<Decision>): String {
        return json.encodeToString<List<Decision>>(decisions)
    }
}
