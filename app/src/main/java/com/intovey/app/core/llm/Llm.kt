package com.intovey.app.core.llm

import com.intovey.app.core.model.Message
import com.intovey.app.core.model.ProviderConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class Preset(val id: String, val label: String, val baseUrl: String, val model: String)

val PRESETS: List<Preset> = listOf(
    Preset("fake", "本地测试", "", ""),
    Preset("opencode-go", "OpenCode Go", "https://opencode.ai/inference/go/openai/v1", "deepseek-v4.1-flash"),
    Preset("opencode", "OpenCode 按量", "https://opencode.ai/inference/openai/v1", "deepseek-v4.1-flash"),
    Preset("deepseek", "DeepSeek", "https://api.deepseek.com/v1", "deepseek-chat"),
    Preset("kimi", "Kimi", "https://api.moonshot.cn/v1", "kimi-latest"),
    Preset("qwen", "通义千问", "https://dashscope.aliyuncs.com/compatible-mode/v1", "qwen-plus"),
    Preset("zhipu", "智谱 GLM", "https://open.bigmodel.cn/api/paas/v4", "glm-4-flash"),
    Preset("openrouter", "OpenRouter", "https://openrouter.ai/api/v1", "deepseek/deepseek-chat"),
    Preset("openai", "OpenAI", "https://api.openai.com/v1", "gpt-4o-mini"),
    Preset("custom", "自定义", "", ""),
)

fun presetById(id: String): Preset = PRESETS.firstOrNull { it.id == id } ?: PRESETS.last()

/** 把「档位 + 参数格式」翻译成实际请求字段；返回 null 表示不加任何思考参数 */
fun thinkingParams(level: String, format: String, modelId: String): Map<String, Any>? {
    if (level == "off" || level == "auto") return null
    val resolved = if (format == "auto") inferThinkingFormat(modelId) else format
    return when (resolved) {
        "effort" -> mapOf("reasoning_effort" to level)
        "thinking_type" -> mapOf("thinking" to mapOf("type" to "enabled"))
        "enable_thinking" -> mapOf(
            "enable_thinking" to true,
            "thinking_budget" to when (level) {
                "low" -> 1024
                "medium" -> 4096
                else -> 16384
            },
        )
        else -> null
    }
}

fun inferThinkingFormat(modelId: String): String {
    val m = modelId.lowercase()
    return when {
        m.contains("glm") || m.contains("kimi") || m.contains("moonshot") -> "thinking_type"
        m.contains("qwen") || m.contains("qwq") -> "enable_thinking"
        m.contains("o1") || m.contains("o3") || m.contains("o4") || m.contains("gpt-5") -> "effort"
        else -> "effort"
    }
}

/** 流里的一块：正文，或者模型的思考过程 */
data class StreamChunk(val text: String, val reasoning: Boolean = false)

interface ChatProvider {
    fun stream(
        profile: ProviderConfig,
        system: String,
        messages: List<Message>,
        thinking: String = "auto",
        thinkingFormat: String = "auto",
    ): Flow<StreamChunk>
}

class FakeProvider : ChatProvider {
    override fun stream(
        profile: ProviderConfig,
        system: String,
        messages: List<Message>,
        thinking: String,
        thinkingFormat: String,
    ): Flow<StreamChunk> = kotlinx.coroutines.flow.flow {
        val last = messages.lastOrNull { it.role == "user" }?.text.orEmpty()
        if (thinking != "off") {
            for (ch in "（本地测试）先想一下该怎么回这句。") {
                emit(StreamChunk(ch.toString(), reasoning = true))
                kotlinx.coroutines.delay(15)
            }
        }
        val reply = "（本地测试）我听见你说「$last」。接上真实模型后这里会是正常回复。"
        for (ch in reply) {
            emit(StreamChunk(ch.toString()))
            kotlinx.coroutines.delay(25)
        }
    }
}

private class ProviderError(val code: Int, message: String, val body: String) : IOException(message)

class OpenAiProvider(var sessionId: String = "") : ChatProvider {

    @Volatile
    private var currentCall: Call? = null

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .build()

    override fun stream(
        profile: ProviderConfig,
        system: String,
        messages: List<Message>,
        thinking: String,
        thinkingFormat: String,
    ): Flow<StreamChunk> = channelFlow {
        val extra = thinkingParams(thinking, thinkingFormat, profile.model)

        suspend fun run(withThinking: Boolean) {
            val payload = JSONObject().apply {
                put("model", profile.model)
                put("stream", true)
                put(
                    "messages",
                    JSONArray().apply {
                        if (system.isNotBlank()) put(JSONObject().put("role", "system").put("content", system))
                        messages.filter { !it.error && it.text.isNotBlank() }.forEach { m ->
                            put(JSONObject().put("role", m.role).put("content", m.text))
                        }
                    },
                )
                if (withThinking && extra != null) {
                    extra.forEach { (k, v) -> put(k, v) }
                }
            }

            val builder = Request.Builder()
                .url(profile.baseUrl.trimEnd('/') + "/chat/completions")
                .addHeader("Authorization", "Bearer " + profile.apiKey.trim())
                .addHeader("Content-Type", "application/json")
                .addHeader("User-Agent", "IntoVey/0.4 (Android)")
                .post(payload.toString().toRequestBody(JSON_MEDIA))
            if (sessionId.isNotBlank()) builder.addHeader("x-opencode-session", sessionId)

            val call = client.newCall(builder.build())
            currentCall = call
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    throw ProviderError(response.code, humanError(response.code, body), body)
                }
                val source = response.body?.source() ?: throw IOException("响应为空")
                while (true) {
                    val line = source.readUtf8Line() ?: break
                    if (line.isEmpty() || !line.startsWith("data:")) continue
                    val data = line.substring(5).trim()
                    if (data == "[DONE]") break
                    val (content, reason) = runCatching {
                        val choice = JSONObject(data).optJSONArray("choices")?.optJSONObject(0)
                        val d = choice?.optJSONObject("delta")
                        // 各家字段名不一样：DeepSeek/OpenCode 用 reasoning_content，
                        // OpenRouter 用 reasoning，还有些端点是 thinking
                        val r = d?.optString("reasoning_content").orEmpty()
                            .ifBlank { d?.optString("reasoning").orEmpty() }
                            .ifBlank { d?.optString("thinking").orEmpty() }
                        d?.optString("content").orEmpty() to r
                    }.getOrDefault("" to "")
                    if (reason.isNotEmpty()) send(StreamChunk(reason, reasoning = true))
                    if (content.isNotEmpty()) send(StreamChunk(content))
                }
            }
        }

        launch(Dispatchers.IO) {
            try {
                if (extra == null) {
                    run(false)
                } else {
                    try {
                        run(true)
                    } catch (e: ProviderError) {
                        // 有些端点不认识 reasoning_effort / thinking，400 时去掉参数再试一次
                        val lower = e.body.lowercase()
                        val looksUnsupported = e.code == 400 &&
                            (lower.contains("reason") || lower.contains("thinking") || lower.contains("effort"))
                        if (!looksUnsupported) throw e
                        run(false)
                        send(StreamChunk("\n\n（这个模型不吃「思考」参数，已按自动发送）"))
                    }
                }
                close()
            } catch (t: Throwable) {
                close(t)
            }
        }

        awaitClose { currentCall?.cancel() }
    }

    /** 拉取这个 key 能用的模型列表 */
    suspend fun listModels(profile: ProviderConfig): List<String> = kotlinx.coroutines.withContext(Dispatchers.IO) {
        val builder = Request.Builder()
            .url(profile.baseUrl.trimEnd('/') + "/models")
            .addHeader("Authorization", "Bearer " + profile.apiKey.trim())
            .addHeader("User-Agent", "IntoVey/0.4 (Android)")
            .get()
        if (sessionId.isNotBlank()) builder.addHeader("x-opencode-session", sessionId)
        client.newCall(builder.build()).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IOException(humanError(response.code, body))
            val data = JSONObject(body).optJSONArray("data") ?: JSONArray()
            buildList {
                for (i in 0 until data.length()) {
                    val id = data.optJSONObject(i)?.optString("id").orEmpty()
                    if (id.isNotBlank()) add(id)
                }
            }
        }
    }

    private fun humanError(code: Int, body: String): String {
        val detail = runCatching {
            val obj = JSONObject(body)
            val err = obj.optJSONObject("error") ?: obj
            err.optString("message").ifBlank { err.optString("type") }
        }.getOrDefault("").ifBlank { body.take(200) }
        val hint = when (code) {
            400 -> "请求被拒绝"
            401 -> "key 无效或没填"
            403 -> "没有权限或余额不足"
            404 -> "地址或模型名不对"
            429 -> "请求太频繁 / 额度用完"
            else -> "请求失败"
        }
        return "HTTP $code · $hint\n$detail"
    }

    private companion object {
        val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    }
}
