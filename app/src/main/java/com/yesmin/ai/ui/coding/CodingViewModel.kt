package com.yesmin.ai.ui.coding

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yesmin.ai.core.ai.ChatMessage
import com.yesmin.ai.core.ai.GeminiException
import com.yesmin.ai.core.ai.GeminiProvider
import com.yesmin.ai.core.ai.Role
import com.yesmin.ai.core.coding.CodeBlock
import com.yesmin.ai.core.coding.CodeLanguage
import com.yesmin.ai.core.coding.CodeParser
import com.yesmin.ai.core.coding.CodingMode
import com.yesmin.ai.core.coding.CodingPrompts
import com.yesmin.ai.core.coding.ProjectStore
import com.yesmin.ai.data.prefs.AiSettingsStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class CodingViewModel(application: Application) : AndroidViewModel(application) {

    private val aiStore = AiSettingsStore(application)
    private val projectStore = ProjectStore(application)

    private val _mode = MutableStateFlow(CodingMode.GENERATE)
    val mode: StateFlow<CodingMode> = _mode.asStateFlow()

    private val _language = MutableStateFlow(CodeLanguage.KOTLIN)
    val language: StateFlow<CodeLanguage> = _language.asStateFlow()

    private val _input = MutableStateFlow("")
    val input: StateFlow<String> = _input.asStateFlow()

    private val _output = MutableStateFlow("")
    val output: StateFlow<String> = _output.asStateFlow()

    private val _blocks = MutableStateFlow<List<CodeBlock>>(emptyList())
    val blocks: StateFlow<List<CodeBlock>> = _blocks.asStateFlow()

    private val _editor = MutableStateFlow("")
    val editor: StateFlow<String> = _editor.asStateFlow()

    private val _projectName = MutableStateFlow("my-project")
    val projectName: StateFlow<String> = _projectName.asStateFlow()

    private val _filePath = MutableStateFlow("main.kt")
    val filePath: StateFlow<String> = _filePath.asStateFlow()

    private val _projects = MutableStateFlow<List<String>>(emptyList())
    val projects: StateFlow<List<String>> = _projects.asStateFlow()

    private val _files = MutableStateFlow<List<String>>(emptyList())
    val files: StateFlow<List<String>> = _files.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _status = MutableStateFlow("")
    val status: StateFlow<String> = _status.asStateFlow()

    init {
        refreshProjects()
    }

    fun setMode(value: CodingMode) { _mode.value = value }
    fun setLanguage(value: CodeLanguage) { _language.value = value }
    fun setInput(value: String) { _input.value = value }
    fun setEditor(value: String) { _editor.value = value }
    fun setProjectName(value: String) { _projectName.value = value }
    fun setFilePath(value: String) { _filePath.value = value }

    /** Sends the request to Gemini with a coding-only system prompt. Nothing is executed. */
    fun run() {
        val text = _input.value.trim()
        if (text.isEmpty()) {
            _status.value = "Pehle kuch likhein."
            return
        }

        viewModelScope.launch {
            val settings = aiStore.settings.first()
            val apiKey = aiStore.readApiKey()

            if (apiKey.isNullOrBlank()) {
                _status.value = "Pehle Settings mein Gemini API key save karein."
                return@launch
            }
            if (settings.model.isBlank()) {
                _status.value = "Settings mein Gemini model chunein."
                return@launch
            }

            _busy.value = true
            _status.value = "Gemini soch raha hai..."
            _output.value = ""
            _blocks.value = emptyList()

            val system = CodingPrompts.system(_mode.value, _language.value)
            val result = GeminiProvider(apiKey, settings.model, 0.3f)
                .generateReply(listOf(ChatMessage(Role.USER, text)), system)

            result
                .onSuccess { reply ->
                    _output.value = reply
                    _blocks.value = CodeParser.codeBlocks(reply)
                    _status.value = "Jawab aa gaya."
                }
                .onFailure { _status.value = errorText(it) }

            _busy.value = false
        }
    }

    fun openBlockInEditor(block: CodeBlock) {
        _editor.value = block.code
        _status.value = "Code editor mein aa gaya."
    }

    fun saveEditor() {
        val project = projectStore.safeName(_projectName.value)
        if (project == null) {
            _status.value = "Project ka naam sahi nahi hai."
            return
        }
        val path = _filePath.value.trim()
        if (projectStore.saveFile(project, path, _editor.value)) {
            _status.value = "Save ho gaya: $project/$path"
            refreshFiles(project)
        } else {
            _status.value = "File ka path sahi nahi hai (jaise src/Main.kt use karein)."
        }
    }

    /** Saves every file from a PROJECT answer (### path heading + code block). */
    fun saveProjectFiles() {
        val project = projectStore.safeName(_projectName.value)
        if (project == null) {
            _status.value = "Project ka naam sahi nahi hai."
            return
        }
        val files = CodeParser.projectFiles(_output.value)
        if (files.isEmpty()) {
            _status.value = "Jawab mein files ka format nahi mila. Dobara 'Project structure' mode mein try karein."
            return
        }
        val saved = files.count { projectStore.saveFile(project, it.path, it.code) }
        _status.value = "$saved/${files.size} files save ho gayin."
        refreshFiles(project)
    }

    fun selectProject(name: String) {
        _projectName.value = name
        refreshFiles(name)
    }

    fun openFile(project: String, path: String) {
        val content = projectStore.readFile(project, path)
        if (content == null) {
            _status.value = "File nahi mili: $path"
            return
        }
        _editor.value = content
        _filePath.value = path
        _projectName.value = project
        _status.value = "File khul gayi: $path"
    }

    fun deleteProject(name: String) {
        if (projectStore.deleteProject(name)) {
            _status.value = "Project hata diya: $name"
            _files.value = emptyList()
            refreshProjects()
        } else {
            _status.value = "Project hataya nahi ja saka."
        }
    }

    private fun refreshProjects() {
        _projects.value = projectStore.projects()
    }

    private fun refreshFiles(project: String) {
        _files.value = projectStore.files(project)
        refreshProjects()
    }

    private fun errorText(t: Throwable): String =
        if (t is GeminiException) {
            t.message ?: "Gemini mein error aaya."
        } else {
            "Internet ya network mein problem hai. Connection check karein."
        }
}
