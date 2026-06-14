package com.prytuladanyl.bookfinder.data.local

import com.prytuladanyl.bookfinder.data.network.NetworkModule
import com.squareup.moshi.Types
import org.junit.Assert.assertEquals
import org.junit.Test

class RecentSearchStoreTest {
    private val adapter = NetworkModule.moshi()
        .adapter<List<String>>(Types.newParameterizedType(List::class.java, String::class.java))

    @Test
    fun `query containing delimiter round trips through json`() {
        val encoded = RecentSearchStore.encodeQueries(listOf("war|peace"), adapter)

        assertEquals(listOf("war|peace"), RecentSearchStore.decodeQueries(encoded, adapter))
    }

    @Test
    fun `duplicate query moves to front ignoring case`() {
        val updated = RecentSearchStore.updateQueries(listOf("tolstoy", "frankenstein"), " Tolstoy ")

        assertEquals(listOf("Tolstoy", "frankenstein"), updated)
    }

    @Test
    fun `recent queries keeps max ten`() {
        val updated = (1..12).fold(emptyList<String>()) { current, index ->
            RecentSearchStore.updateQueries(current, "query $index")
        }

        assertEquals(10, updated.size)
        assertEquals("query 12", updated.first())
        assertEquals("query 3", updated.last())
    }
}
