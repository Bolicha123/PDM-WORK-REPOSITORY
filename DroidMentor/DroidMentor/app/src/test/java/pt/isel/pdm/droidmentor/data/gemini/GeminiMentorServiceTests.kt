package pt.isel.pdm.droidmentor.data.gemini

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import pt.isel.pdm.droidmentor.domain.MentorException
import pt.isel.pdm.droidmentor.domain.Message
import pt.isel.pdm.droidmentor.domain.Role
import pt.isel.pdm.droidmentor.services.fake.FakeSettingsRepository

/**
 * Tests the Gemini client without network, using Ktor's MockEngine:
 * the engine records each request and answers with a predefined response.
 */
class GeminiMentorServiceTests {

    private val apiKey = "AIzaTestKey123456"

    private val successBody = """
        {
          "candidates": [
            { "content": { "role": "model", "parts": [ { "text": "Usa " }, { "text": "um ViewModel." } ] },
              "finishReason": "STOP" }
          ]
        }
    """.trimIndent()

    private val requests = mutableListOf<HttpRequestData>()
    private val requestBodies = mutableListOf<JsonObject>()

    private fun service(
        key: String? = apiKey,
        handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ): GeminiMentorService {
        val engine = MockEngine { request ->
            requests += request
            requestBodies += GeminiJson.parseToJsonElement(request.body.toByteArray().decodeToString()).jsonObject
            handler(this, request)
        }
        return GeminiMentorService(createGeminiHttpClient(engine), FakeSettingsRepository(initialKey = key))
    }

    private fun MockRequestHandleScope.json(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        respond(
            content = body,
            status = status,
            headers = headersOf(HttpHeaders.ContentType, "application/json"),
        )

    private fun message(id: Long, role: Role, text: String) = Message(id, 1, role, text, 0)

    private val history = listOf(
        message(1, Role.USER, "Room ou DataStore?"),
        message(2, Role.MODEL, "Depende."),
        message(3, Role.USER, "Posso usar os dois?"),
    )

    @Test
    fun `sends the whole history with alternating roles, the persona and the API key`() = runTest {
        val sut = service { json(successBody) }

        sut.generateReply(history)

        val request = requests.single()
        assertEquals(HttpMethod.Post, request.method)
        assertTrue(request.url.toString().endsWith("/models/$GEMINI_MODEL:generateContent"))
        assertEquals(apiKey, request.headers["x-goog-api-key"])

        val body = requestBodies.single()
        val contents = body["contents"]!!.jsonArray
        assertEquals(listOf("user", "model", "user"), contents.map { it.jsonObject["role"]!!.jsonPrimitive.content })
        assertEquals(
            listOf("Room ou DataStore?", "Depende.", "Posso usar os dois?"),
            contents.map { it.jsonObject["parts"]!!.jsonArray[0].jsonObject["text"]!!.jsonPrimitive.content },
        )
        val persona = body["system_instruction"]!!.jsonObject["parts"]!!.jsonArray[0].jsonObject["text"]!!.jsonPrimitive.content
        assertTrue(persona.contains("Android"))
    }

    @Test
    fun `returns the text of the first candidate, joining its parts`() = runTest {
        val sut = service { json(successBody) }

        assertEquals("Usa um ViewModel.", sut.generateReply(history))
    }

    @Test
    fun `consecutive messages with the same role are merged so roles always alternate`() {
        val request = GeminiMentorService.buildRequest(
            listOf(
                message(1, Role.USER, "primeira (sem resposta)"),
                message(2, Role.USER, "segunda"),
            ),
        )

        assertEquals(1, request.contents.size)
        assertEquals(ROLE_USER, request.contents[0].role)
        assertEquals(listOf("primeira (sem resposta)", "segunda"), request.contents[0].parts.map { it.text })
    }

    @Test
    fun `without an API key no request is made`() = runTest {
        val sut = service(key = null) { json(successBody) }

        assertThrows<MentorException.NoApiKey> { sut.generateReply(history) }
        assertTrue(requests.isEmpty())
    }

    @Test
    fun `HTTP 429 becomes RateLimited`() = runTest {
        val sut = service {
            json("""{"error":{"code":429,"message":"Resource exhausted","status":"RESOURCE_EXHAUSTED"}}""", HttpStatusCode.TooManyRequests)
        }

        assertThrows<MentorException.RateLimited> { sut.generateReply(history) }
    }

    @Test
    fun `HTTP 500 becomes ServerError`() = runTest {
        val sut = service {
            json("""{"error":{"code":500,"message":"Internal error","status":"INTERNAL"}}""", HttpStatusCode.InternalServerError)
        }

        val error = assertThrows<MentorException.ServerError> { sut.generateReply(history) }
        assertEquals(500, error.statusCode)
    }

    @Test
    fun `HTTP 400 with API_KEY_INVALID becomes InvalidApiKey`() = runTest {
        val sut = service {
            json(
                """{"error":{"code":400,"message":"API key not valid. Please pass a valid API key.","status":"INVALID_ARGUMENT",
                   "details":[{"reason":"API_KEY_INVALID"}]}}""",
                HttpStatusCode.BadRequest,
            )
        }

        assertThrows<MentorException.InvalidApiKey> { sut.generateReply(history) }
    }

    @Test
    fun `HTTP 403 becomes InvalidApiKey`() = runTest {
        val sut = service {
            json("""{"error":{"code":403,"message":"Permission denied","status":"PERMISSION_DENIED"}}""", HttpStatusCode.Forbidden)
        }

        assertThrows<MentorException.InvalidApiKey> { sut.generateReply(history) }
    }

    @Test
    fun `a response without text becomes Unexpected`() = runTest {
        val sut = service { json("""{"candidates":[],"promptFeedback":{"blockReason":"SAFETY"}}""") }

        assertThrows<MentorException.Unexpected> { sut.generateReply(history) }
    }

    @Test
    fun `invalid JSON becomes Unexpected`() = runTest {
        val sut = service { json("this is not json") }

        assertThrows<MentorException.Unexpected> { sut.generateReply(history) }
    }

    private suspend inline fun <reified T : Throwable> assertThrows(block: suspend () -> Unit): T {
        try {
            block()
        } catch (e: Throwable) {
            if (e is T) return e
            fail("Expected ${T::class.simpleName} but got ${e::class.simpleName}: ${e.message}")
        }
        fail("Expected ${T::class.simpleName} but nothing was thrown")
        throw IllegalStateException("unreachable")
    }
}
