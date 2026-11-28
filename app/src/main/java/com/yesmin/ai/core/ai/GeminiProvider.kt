package com.yesmin.ai.core.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class GeminiException(message: String) : Exception(message)

class GeminiProvider(
    private val apiKey: String,
    private val model: String,
    private val temperature: Float
) : AiProvider {

    override val name: String = "Gemini"

    override suspend fun testConnection(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val reply = generate(
                listOf(ChatMessage(Role.USER, "Sirf ek shabd mein jawab do: hello")),
                "Chhota aur seedha jawab do."
            )
            if (reply.isBlank()) throw GeminiException("Gemini ne khaali jawab diya.")
            Unit
        }
    }

    override suspend fun generateReply(
        messages: List<ChatMessage>,
        systemPrompt: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching { generate(messages, systemPrompt) }
    }

    /** Lists Gemini models that support text generation. */
    suspend fun listModels(): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching { fetchModels() }
    }

    private fun generate(messages: List<ChatMessage>, systemPrompt: String): String {
        val contents = JSONArray()
        messages.forEach { msg ->
            contents.put(
                JSONObject()
                    .put("role", if (msg.role == Role.USER) "user" else "model")
                    .put("parts", JSONArray().put(JSONObject().put("text", msg.text)))
            )
        }

        val body = JSONObject()
            .put("contents", contents)
            .put("generationConfig", JSONObject().put("temperature", temperature.toDouble()))

        if (systemPrompt.isNotBlank()) {
            body.put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
            )
        }

        val json = request("$BASE_URL/models/$model:generateContent", "POST", body.toString())

        val parts = json.optJSONArray("candidates")
            ?.optJSONObject(0)
            ?.optJSONObject("content")
            ?.optJSONArray("parts")

        val text = buildString {
            if (parts != null) {
                for (i in 0 until parts.length()) {
                    append(parts.getJSONObject(i).optString("text"))
                }
            }
        }

        if (text.isBlank()) {
            throw GeminiException("Gemini ne khaali jawab diya. Safety filter ya model ki wajah se ho sakta hai.")
        }
        return text.trim()
    }

    private fun fetchModels(): List<String> {
        val json = request("$BASE_URL/models?pageSize=100", "GET", null)
        val arr = json.optJSONArray("models") ?: return emptyList()

        val result = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val item = arr.getJSONObject(i)
            val methods = item.optJSONArray("supportedGenerationMethods") ?: continue
            val supportsGenerate = (0 until methods.length()).any {
                methods.getString(it) == "generateContent"
            }
            val name = item.optString("name").removePrefix("models/")
            if (supportsGenerate && name.startsWith("gemini")) {
                result += name
            }
        }
        return result.sorted()
    }

    private fun request(url: String, method: String, body: String?): JSONObject {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method
            conn.connectTimeout = 15_000
            conn.readTimeout = 60_000
            conn.setRequestProperty("x-goog-api-key", apiKey)
            conn.setRequestProperty("Accept", "application/json")

            if (body != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()

            if (code !in 200..299) throw GeminiException(friendlyError(code))
            return JSONObject(raw)
        } finally {
            conn.disconnect()
        }
    }

    private fun friendlyError(code: Int): String = when (code) {
        400 -> "Request galat hai (400). Model ya settings check karein."
        401, 403 -> "API key galat hai ya is key ko permission nahi hai (code $code)."
        404 -> "Ye model nahi mila. Settings mein doosra model chunein."
        429 -> "Gemini ki limit khatam ho gayi (429). Thodi der baad try karein."
        in 500..599 -> "Google ke server mein problem hai. Thodi der baad try karein."
        else -> "Gemini ne error diya (code $code)."
    }

    companion object {
        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
    }
}
