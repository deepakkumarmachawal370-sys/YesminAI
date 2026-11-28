package com.yesmin.ai.core.coding

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/** Simple keyword, string, comment, and number highlighting. Not a full parser. */
object CodeHighlighter {

    private val keywords: Map<String, Set<String>> = mapOf(
        "kotlin" to setOf(
            "fun", "val", "var", "class", "object", "interface", "return", "if", "else", "when",
            "for", "while", "import", "package", "override", "suspend", "data", "sealed", "private",
            "public", "null", "true", "false", "is", "in", "try", "catch", "throw"
        ),
        "java" to setOf(
            "public", "private", "protected", "class", "interface", "return", "if", "else", "for",
            "while", "import", "package", "new", "static", "final", "void", "null", "true", "false",
            "try", "catch", "throw", "extends", "implements"
        ),
        "python" to setOf(
            "def", "class", "return", "if", "elif", "else", "for", "while", "import", "from", "as",
            "try", "except", "with", "lambda", "None", "True", "False", "in", "not", "and", "or",
            "pass", "raise", "yield"
        ),
        "javascript" to setOf(
            "function", "const", "let", "var", "return", "if", "else", "for", "while", "class",
            "import", "export", "from", "async", "await", "new", "this", "null", "true", "false",
            "try", "catch", "throw"
        ),
        "css" to setOf("important", "display", "flex", "grid", "position"),
        "html" to setOf("html", "head", "body", "div", "span", "script", "style")
    )

    private val colorKeyword = Color(0xFFC792EA)
    private val colorString = Color(0xFFC3E88D)
    private val colorComment = Color(0xFF6B7A99)
    private val colorNumber = Color(0xFFF78C6C)

    private val tokenRegex = Regex(
        """//.*|#.*|/\*[\s\S]*?\*/|"(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*'|\b\d+(?:\.\d+)?\b|\b[A-Za-z_]\w*\b"""
    )

    fun highlight(code: String, language: String): AnnotatedString = buildAnnotatedString {
        append(code)
        val words = keywords[language] ?: emptySet()
        for (match in tokenRegex.findAll(code)) {
            val token = match.value
            val color = when {
                token.startsWith("//") || token.startsWith("/*") -> colorComment
                token.startsWith("#") && language == "python" -> colorComment
                token.startsWith("\"") || token.startsWith("'") -> colorString
                token[0].isDigit() -> colorNumber
                token in words -> colorKeyword
                else -> null
            }
            if (color != null) {
                addStyle(SpanStyle(color = color), match.range.first, match.range.last + 1)
            }
        }
    }
}

class CodeVisualTransformation(private val language: String) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText =
        TransformedText(CodeHighlighter.highlight(text.text, language), OffsetMapping.Identity)
}
