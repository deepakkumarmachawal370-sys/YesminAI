package com.yesmin.ai.core.coding

import org.junit.Assert.assertEquals
import org.junit.Test

class CodeParserTest {

    private val sample = """
        Yeh rahi file:
        ### app/Main.kt
        ```kotlin
        fun main() {}
        ```
    """.trimIndent()

    @Test
    fun extractsCodeBlocks() {
        val blocks = CodeParser.codeBlocks(sample)
        assertEquals(1, blocks.size)
        assertEquals("kotlin", blocks[0].language)
        assertEquals("fun main() {}", blocks[0].code)
    }

    @Test
    fun extractsProjectFilesFromHeadings() {
        val files = CodeParser.projectFiles(sample)
        assertEquals(1, files.size)
        assertEquals("app/Main.kt", files[0].path)
        assertEquals("fun main() {}", files[0].code)
    }
}
