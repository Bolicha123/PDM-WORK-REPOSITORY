package pt.isel.pdm.droidmentor.data.gemini

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * Request and response bodies of the Gemini `generateContent` endpoint (REST, JSON).
 * Docs: https://ai.google.dev/api/generate-content
 *
 * Request example:
 * {
 *   "system_instruction": { "parts": [ { "text": "You are a senior Android mentor..." } ] },
 *   "contents": [
 *     { "role": "user",  "parts": [ { "text": "Room or DataStore?" } ] },
 *     { "role": "model", "parts": [ { "text": "It depends..." } ] },
 *     { "role": "user",  "parts": [ { "text": "Can I use both?" } ] }
 *   ]
 * }
 */

/** Value of [Content.role] for messages written by the user. */
const val ROLE_USER = "user"

/** Value of [Content.role] for messages written by the model (the mentor). */
const val ROLE_MODEL = "model"

@Serializable
data class GenerateContentRequest(
    /** The whole conversation, alternating user and model turns (stateless API). */
    val contents: List<Content>,
    /** The mentor persona. */
    @SerialName("system_instruction")
    val systemInstruction: Content? = null,
)

@Serializable
data class Content(
    /** [ROLE_USER] or [ROLE_MODEL]. Omitted in the system instruction. */
    val role: String? = null,
    val parts: List<Part> = emptyList(),
)

@Serializable
data class Part(
    val text: String? = null,
)

@Serializable
data class GenerateContentResponse(
    val candidates: List<Candidate> = emptyList(),
    val promptFeedback: PromptFeedback? = null,
)

@Serializable
data class Candidate(
    val content: Content? = null,
    val finishReason: String? = null,
)

@Serializable
data class PromptFeedback(
    /** Present when the prompt was blocked (e.g. SAFETY). */
    val blockReason: String? = null,
)

/** Body returned by Gemini when the request fails (HTTP 4xx / 5xx). */
@Serializable
data class GeminiErrorResponse(
    val error: GeminiError? = null,
)

@Serializable
data class GeminiError(
    val code: Int = 0,
    val message: String = "",
    val status: String = "",
)
