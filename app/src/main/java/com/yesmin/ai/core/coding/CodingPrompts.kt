package com.yesmin.ai.core.coding

enum class CodingMode(val label: String, val instruction: String) {
    GENERATE(
        "Code banao",
        "User ki requirement ke hisaab se working code likho. Code ko fenced block mein do, aur uske upar ek chhoti line mein samjhaao."
    ),
    EXPLAIN(
        "Code samjhao",
        "Diye gaye code ko simple Hinglish mein line-by-line samjhaao. Zaroori ho to chhota example do."
    ),
    DEBUG(
        "Error theek karo",
        "Error aur code dekh kar bataao ki galti kahan hai aur kyun hai. Fixed code fenced block mein do."
    ),
    TERMINAL(
        "Terminal command samjhao",
        "Diye gaye command ka matlab har part ke hisaab se samjhaao. Khatarnak command (jaise rm -rf ya sudo) ho to warning do. Command chalane ko mat kaho, sirf explain karo."
    ),
    GITHUB(
        "GitHub help",
        "Git ya GitHub workflow mein step-by-step madad karo. Commands ko bash fenced block mein do."
    ),
    PROJECT(
        "Project structure",
        "Project ka structure banao. Har file ke liye alag section banao: pehle heading '### relative/path/file.ext', phir uska code fenced block mein. File ka path absolute ya '..' wala nahi hona chahiye."
    )
}

enum class CodeLanguage(val label: String, val id: String) {
    KOTLIN("Kotlin", "kotlin"),
    JAVA("Java", "java"),
    PYTHON("Python", "python"),
    JAVASCRIPT("JavaScript", "javascript"),
    HTML("HTML", "html"),
    CSS("CSS", "css"),
    OTHER("Other", "text")
}

object CodingPrompts {

    fun system(mode: CodingMode, language: CodeLanguage): String =
        "Tum YESMIN ki coding assistant ho. Mode: ${mode.label}. Language: ${language.label}. " +
            "${mode.instruction} Beginner-friendly bhasha mein Hinglish mein samjhao. " +
            "Kabhi bhi code ko automatically chalane ki baat mat karo."
}
