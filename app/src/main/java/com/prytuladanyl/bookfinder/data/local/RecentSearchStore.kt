package com.prytuladanyl.bookfinder.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.recentSearchDataStore by preferencesDataStore(name = "recent_searches")

interface RecentSearchDataSource {
    val recentSearches: Flow<List<String>>
    suspend fun add(query: String)
    suspend fun remove(query: String)
}

class RecentSearchStore(
    context: Context,
    moshi: Moshi,
) : RecentSearchDataSource {
    private val dataStore = context.recentSearchDataStore
    private val adapter = moshi.adapter<List<String>>(Types.newParameterizedType(List::class.java, String::class.java))

    override val recentSearches: Flow<List<String>> = dataStore.data.map { preferences ->
        decodeQueries(preferences[RecentQueries], adapter)
    }

    override suspend fun add(query: String) {
        val normalized = query.trim()
        if (normalized.isBlank()) return

        dataStore.edit { preferences ->
            val current = decodeQueries(preferences[RecentQueries], adapter)
            preferences[RecentQueries] = encodeQueries(updateQueries(current, normalized), adapter)
        }
    }

    override suspend fun remove(query: String) {
        val normalized = query.trim()
        if (normalized.isBlank()) return

        dataStore.edit { preferences ->
            val current = decodeQueries(preferences[RecentQueries], adapter)
            preferences[RecentQueries] = encodeQueries(
                current.filterNot { it.equals(normalized, ignoreCase = true) },
                adapter,
            )
        }
    }

    companion object {
        const val MaxRecentQueries = 10
        private val RecentQueries = stringPreferencesKey("recent_queries")

        fun updateQueries(current: List<String>, query: String): List<String> {
            val normalized = query.trim()
            if (normalized.isBlank()) return current

            return (listOf(normalized) + current.filterNot {
                it.equals(normalized, ignoreCase = true)
            }).take(MaxRecentQueries)
        }

        fun decodeQueries(rawValue: String?, adapter: com.squareup.moshi.JsonAdapter<List<String>>): List<String> =
            runCatching {
                adapter.fromJson(rawValue.orEmpty())
                    ?.map { it.trim() }
                    ?.filter { it.isNotBlank() }
                    .orEmpty()
            }.getOrDefault(emptyList())

        fun encodeQueries(queries: List<String>, adapter: com.squareup.moshi.JsonAdapter<List<String>>): String =
            adapter.toJson(queries.take(MaxRecentQueries))
    }
}
