package com.yesmin.ai.core.coding

import android.content.Context
import java.io.File

/**
 * Saves projects only inside the app's private storage.
 * File paths are checked so nothing can escape the project folder.
 */
class ProjectStore(context: Context) {

    private val root = File(context.filesDir, "projects").apply { mkdirs() }

    fun safeName(name: String): String? {
        val cleaned = name.trim().replace(Regex("[^A-Za-z0-9._-]"), "_")
        return cleaned.takeIf { it.isNotBlank() && it != "." && it != ".." }
    }

    fun projects(): List<String> =
        root.listFiles()?.filter { it.isDirectory }?.map { it.name }?.sorted().orEmpty()

    fun files(project: String): List<String> {
        val dir = projectDir(project) ?: return emptyList()
        if (!dir.isDirectory) return emptyList()
        return dir.walkTopDown()
            .filter { it.isFile }
            .map { it.relativeTo(dir).path.replace('\\', '/') }
            .sorted()
            .toList()
    }

    fun saveFile(project: String, relativePath: String, content: String): Boolean {
        val target = safeFile(project, relativePath) ?: return false
        target.parentFile?.mkdirs()
        target.writeText(content)
        return true
    }

    fun readFile(project: String, relativePath: String): String? {
        val target = safeFile(project, relativePath) ?: return null
        return if (target.isFile) target.readText() else null
    }

    fun deleteProject(project: String): Boolean {
        val dir = projectDir(project) ?: return false
        return !dir.exists() || dir.deleteRecursively()
    }

    private fun projectDir(project: String): File? = safeName(project)?.let { File(root, it) }

    private fun safeFile(project: String, relativePath: String): File? {
        val dir = projectDir(project) ?: return null
        val parts = relativePath.split('/', '\\').map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.isEmpty() || parts.any { it == "." || it == ".." }) return null
        val target = File(dir, parts.joinToString(File.separator)).canonicalFile
        val base = dir.canonicalPath + File.separator
        return if (target.path.startsWith(base)) target else null
    }
}
