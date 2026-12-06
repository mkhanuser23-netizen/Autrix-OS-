package com.autrix.ai

import com.autrix.BuildConfig
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Context fields the backend accepts. No location is ever sent. */
@Serializable
data class AssistantRequestContext(
    val driving: Boolean,
    val localTime: String,
    val weather: String? = null,
    val fuelPercent: Double? = null,
    val nowPlaying: String? = null,
)

class AssistantUnavailable(message: String) : Exception(message)

/** The AI provider, behind an interface so it can be swapped or faked. */
interface AssistantService {
    val configured: Boolean
    suspend fun ask(message: String, context: AssistantRequestContext): String
}

@Serializable private class AskBody(val message: String, val context: AssistantRequestContext)
@Serializable private class AskReply(val reply: String? = null, val error: String? = null)

private val AiJson = Json { ignoreUnknownKeys = true; explicitNulls = false }

/** Calls the AUTRIX backend, which holds the API key. */
@Singleton
class BackendAssistantService @Inject constructor() : AssistantService {
    private val base = BuildConfig.AUTRIX_BACKEND_URL.trimEnd('/')
    // HTTPS only: questions and context never travel in clear text.
    override val configured: Boolean get() = base.startsWith("https://")

    override suspend fun ask(message: String, context: AssistantRequestContext): String = withContext(Dispatchers.IO) {
        if (!configured) throw AssistantUnavailable("No assistant backend is set up.")
        val conn = URL("$base/v1/assistant").openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 8_000
            conn.readTimeout = 30_000
            conn.doOutput = true
            conn.setRequestProperty("content-type", "application/json")
            if (BuildConfig.AUTRIX_DEVICE_TOKEN.isNotEmpty()) conn.setRequestProperty("authorization", "Bearer ${BuildConfig.AUTRIX_DEVICE_TOKEN}")
            conn.outputStream.use { it.write(AiJson.encodeToString(AskBody.serializer(), AskBody(message.take(500), context)).toByteArray()) }
            val ok = conn.responseCode == 200
            val text = (if (ok) conn.inputStream else conn.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            val reply = runCatching { AiJson.decodeFromString(AskReply.serializer(), text) }.getOrNull()
            if (!ok || reply?.reply.isNullOrBlank()) {
                throw AssistantUnavailable(if (conn.responseCode == 429) "The assistant is busy. Try again in a minute." else "The assistant is unavailable right now.")
            }
            reply!!.reply!!
        } catch (e: AssistantUnavailable) {
            throw e
        } catch (e: Exception) {
            throw AssistantUnavailable("No connection to the assistant.")
        } finally {
            conn.disconnect()
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class AssistantModule {
    @Binds abstract fun bindAssistant(impl: BackendAssistantService): AssistantService
}
