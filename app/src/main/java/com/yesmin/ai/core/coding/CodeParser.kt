package com.yesmin.ai.core.coding

data class CodeBlock(val language: String, val code: String)

data class ProjectFile(val path: String, val code: String)

/** Pulls code out of Gemini's markdown answer. */
object CodeParser {

    private val fenceRegex = Regex("```([\\w+#.-]*)\\n([\\s\\S]*?)```")

    private val fileRegex = Regex(
        """(?m)^#{1,4}\s*`?([^\n`]+?)`?\s*\n+```[\w+#.-]*\n([\s\S]*?)```"""
    )

    fun codeBlocks(text: String): List<CodeBlock> =
        fenceRegex.findAll(text).map { match ->
            CodeBlock(
                language = match.groupValues[1].ifBlank { "text" },
                code = match.groupValues[2].trimEnd()
            )
        }.toList()

    /** Finds '### path/file.ext' headings followed by a code block. */
    fun projectFiles(text: String): List<ProjectFile> =
        fileRegex.findAll(text).map { match ->
            ProjectFile(
                path = match.groupValues[1].trim(),
                code = match.groupValues[2].trimEnd()
            )
        }.filter { it.path.contains('.') }.toList()
}
