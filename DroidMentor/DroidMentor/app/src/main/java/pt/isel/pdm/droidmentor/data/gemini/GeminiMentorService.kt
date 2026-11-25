package pt.isel.pdm.droidmentor.data.gemini

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.serialization.SerializationException
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import pt.isel.pdm.droidmentor.domain.MentorException
import pt.isel.pdm.droidmentor.domain.Message
import pt.isel.pdm.droidmentor.domain.Role
import pt.isel.pdm.droidmentor.services.MentorService
import pt.isel.pdm.droidmentor.services.SettingsRepository
import java.io.IOException

/** Gemini model used by the mentor. The "-latest" alias always points to the current Flash model. */
const val GEMINI_MODEL = "gemini-3.5-flash-lite"

const val GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta"

/** JSON configuration shared by the client and the tests. */
val GeminiJson = Json {
    // Gemini returns many fields the app does not use
    ignoreUnknownKeys = true
    // Fields with default values (e.g. a null role in system_instruction) are not sent
    encodeDefaults = false
}

/**
 * Creates the Ktor client used to talk to Gemini.
 * The [engine] is a parameter so tests can use Ktor's MockEngine instead of the network.
 */
fun createGeminiHttpClient(engine: HttpClientEngine): HttpClient = HttpClient(engine) {
    install(ContentNegotiation) {
        json(GeminiJson)
    }
    install(HttpTimeout) {
        requestTimeoutMillis = 60_000
        connectTimeoutMillis = 15_000
    }
    // HTTP errors are handled by GeminiMentorService (no exceptions thrown by Ktor)
    expectSuccess = false
}

/**
 * [MentorService] backed by the Gemini REST API (`generateContent`), using the stateless variant:
 * every request carries the whole conversation, alternating user and model turns,
 * plus the mentor persona as `system_instruction`. No server-side session IDs are used.
 */
class GeminiMentorService(
    private val client: HttpClient,
    private val settings: SettingsRepository,
    private val model: String = GEMINI_MODEL,
    private val baseUrl: String = GEMINI_BASE_URL,
) : MentorService {

    override suspend fun generateReply(history: List<Message>): String {
        val apiKey = settings.apiKey.first()
        if (apiKey.isNullOrBlank()) throw MentorException.NoApiKey()

        val request = buildRequest(history)

        val response = try {
            client.post("$baseUrl/models/$model:generateContent") {
                header("x-goog-api-key", apiKey)
                contentType(ContentType.Application.Json)
                setBody(request)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            // No connection, DNS failure, timeout (HttpRequestTimeoutException is an IOException), ...
            throw MentorException.Network(e)
        } catch (e: Exception) {
            // Any other failure while sending the request is treated as a network problem
            throw MentorException.Network(e)
        }

        val status = response.status.value
        if (status !in 200..299) {
            // Shown in Logcat (search for "DroidMentor") to help diagnose API errors
            println("DroidMentor: Gemini HTTP $status -> ${response.bodyAsText()}")
        }

        return when (status) {
            in 200..299 -> extractReply(response)
            400 -> {
                val body = response.bodyAsText()
                if ("API_KEY_INVALID" in body || "API key not valid" in body) {
                    throw MentorException.InvalidApiKey(errorMessage(body))
                }
                throw MentorException.Unexpected("HTTP 400: ${errorMessage(body)}")
            }
            401, 403 -> throw MentorException.InvalidApiKey(errorMessage(response.bodyAsText()))
            429 -> throw MentorException.RateLimited()
            in 500..599 -> throw MentorException.ServerError(status)
            else -> throw MentorException.Unexpected("HTTP $status: ${errorMessage(response.bodyAsText())}")
        }
    }

    private suspend fun extractReply(response: HttpResponse): String {
        val body = try {
            response.body<GenerateContentResponse>()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Ktor wraps JSON errors in JsonConvertException; any parsing failure ends up here
            throw MentorException.Unexpected("Invalid response from Gemini: ${e.message}")
        }

        val text = body.candidates.firstOrNull()
            ?.content
            ?.parts
            ?.mapNotNull { it.text }
            ?.joinToString(separator = "")
            ?.trim()

        if (text.isNullOrEmpty()) {
            val reason = body.promptFeedback?.blockReason
                ?: body.candidates.firstOrNull()?.finishReason
                ?: "empty response"
            throw MentorException.Unexpected("Gemini returned no text ($reason)")
        }
        return text
    }

    private fun errorMessage(body: String): String =
        try {
            GeminiJson.decodeFromString<GeminiErrorResponse>(body).error?.message?.takeIf { it.isNotBlank() } ?: body
        } catch (e: SerializationException) {
            body
        } catch (e: IllegalArgumentException) {
            body
        }

    companion object {
        /**
         * Converts the conversation into the `generateContent` request.
         *
         * Consecutive messages with the same role (e.g. a user message whose reply failed, followed by
         * a new user message) are merged into a single turn, so roles always alternate user/model.
         */
        fun buildRequest(history: List<Message>): GenerateContentRequest {
            val contents = mutableListOf<Content>()
            for (message in history) {
                val role = if (message.role == Role.USER) ROLE_USER else ROLE_MODEL
                val part = Part(text = message.text)
                val last = contents.lastOrNull()
                if (last != null && last.role == role) {
                    contents[contents.lastIndex] = last.copy(parts = last.parts + part)
                } else {
                    contents += Content(role = role, parts = listOf(part))
                }
            }
            return GenerateContentRequest(
                contents = contents,
                systemInstruction = Content(parts = listOf(Part(text = MENTOR_PERSONA.trim()))),
            )
        }
    }
}
