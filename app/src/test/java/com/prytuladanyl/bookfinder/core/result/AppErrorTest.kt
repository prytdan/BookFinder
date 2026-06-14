package com.prytuladanyl.bookfinder.core.result

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class AppErrorTest {
    @Test
    fun `network error hides low level host details`() {
        val message = AppError.Network(
            """Unable to resolve host "gutendex.com": No address associated with hostname""",
        ).toUserMessage()

        assertEquals(
            "Could not connect to the book catalogue. Check your internet connection and try again.",
            message,
        )
        assertFalse(message.contains("gutendex.com"))
        assertFalse(message.contains("Unable to resolve host"))
    }

    @Test
    fun `download error hides connectivity details`() {
        val message = AppError.Download(
            """Unable to resolve host "gutenberg.org": No address associated with hostname""",
        ).toUserMessage()

        assertEquals("Could not download the book file.", message)
        assertFalse(message.contains("gutenberg.org"))
        assertFalse(message.contains("Unable to resolve host"))
    }
}
