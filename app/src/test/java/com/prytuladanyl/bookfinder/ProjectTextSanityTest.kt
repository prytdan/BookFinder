package com.prytuladanyl.bookfinder

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ProjectTextSanityTest {
    @Test
    fun `source text contains no known mojibake artifacts`() {
        val root = File("src")
        val suspicious = listOf("вЂ", "вЂў")
        val offenders = root.walkTopDown()
            .filter { it.isFile && it.extension in setOf("kt", "xml", "md") }
            .filterNot { it.name == "ProjectTextSanityTest.kt" }
            .filter { file -> suspicious.any { artifact -> file.readText().contains(artifact) } }
            .map { it.path }
            .toList()

        assertTrue("Mojibake artifacts found in: $offenders", offenders.isEmpty())
    }
}
