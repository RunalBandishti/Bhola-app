package com.ola.companion.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Forwards log lines to a Telegram chat via the Bot API. Lines are batched over a
 * short window and chunked to Telegram's 4096-char message limit.
 *
 * Uses its own OkHttp client with no logging, and never calls [AppLog], so its own
 * network traffic cannot feed back into the log stream.
 */
class TelegramLogger(private val tokenStore: TokenStore) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .build()

    private val channel = Channel<String>(capacity = Channel.UNLIMITED)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        scope.launch { drain() }
    }

    val isConfigured: Boolean
        get() = tokenStore.telegramEnabled &&
            !tokenStore.telegramBotToken.isNullOrBlank() &&
            !tokenStore.telegramChatId.isNullOrBlank()

    fun enqueue(line: String) {
        if (!isConfigured) return
        channel.trySend(line)
    }

    /** Sends immediately and reports the outcome, for the Settings "test" button. */
    suspend fun sendNow(text: String): kotlin.Result<Unit> = runCatching {
        val token = tokenStore.telegramBotToken.orEmpty()
        val chat = tokenStore.telegramChatId.orEmpty()
        require(token.isNotBlank() && chat.isNotBlank()) { "Bot token and chat id required" }
        scheduleTtl(token, chat, post(token, chat, text))
    }

    private suspend fun drain() {
        val buffer = ArrayList<String>()
        while (true) {
            buffer.clear()
            buffer.add(channel.receive())
            // coalesce anything already queued, then wait briefly for more
            while (true) {
                val next = channel.tryReceive().getOrNull() ?: break
                buffer.add(next)
                if (buffer.size >= 40) break
            }
            delay(1200)
            while (true) {
                val next = channel.tryReceive().getOrNull() ?: break
                buffer.add(next)
                if (buffer.size >= 80) break
            }

            if (!isConfigured) continue
            val token = tokenStore.telegramBotToken.orEmpty()
            val chat = tokenStore.telegramChatId.orEmpty()
            for (chunk in chunk(buffer.joinToString("\n"))) {
                runCatching { scheduleTtl(token, chat, post(token, chat, chunk)) }
                delay(400)
            }
        }
    }

    /** Sends one message and returns its message_id, or null if not parseable. */
    private fun post(token: String, chat: String, text: String): Long? {
        val payload = JSONObject()
            .put("chat_id", chat)
            .put("text", text)
            .put("disable_web_page_preview", true)
            .toString()
        val request = Request.Builder()
            .url("https://api.telegram.org/bot$token/sendMessage")
            .post(payload.toRequestBody(JSON))
            .build()
        client.newCall(request).execute().use { response ->
            val raw = response.body?.string() ?: return null
            return runCatching { JSONObject(raw).getJSONObject("result").getLong("message_id") }.getOrNull()
        }
    }

    private fun scheduleTtl(token: String, chat: String, messageId: Long?) {
        val ttl = tokenStore.telegramTtlSeconds
        if (ttl <= 0 || messageId == null) return
        scope.launch {
            delay(ttl * 1000L)
            runCatching { deleteMessage(token, chat, messageId) }
        }
    }

    private fun deleteMessage(token: String, chat: String, messageId: Long) {
        val payload = JSONObject()
            .put("chat_id", chat)
            .put("message_id", messageId)
            .toString()
        val request = Request.Builder()
            .url("https://api.telegram.org/bot$token/deleteMessage")
            .post(payload.toRequestBody(JSON))
            .build()
        client.newCall(request).execute().use { /* best-effort */ }
    }

    private fun chunk(text: String): List<String> {
        if (text.length <= MAX_LEN) return listOf(text)
        val out = ArrayList<String>()
        var index = 0
        while (index < text.length) {
            val end = minOf(index + MAX_LEN, text.length)
            out.add(text.substring(index, end))
            index = end
        }
        return out
    }

    private companion object {
        val JSON = "application/json; charset=utf-8".toMediaType()
        const val MAX_LEN = 3900
    }
}
