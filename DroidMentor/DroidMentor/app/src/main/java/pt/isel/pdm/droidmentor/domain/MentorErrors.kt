package pt.isel.pdm.droidmentor.domain

/**
 * Failures that can happen while asking the mentor for a reply.
 * Each one is shown to the user with its own message, so the app never crashes
 * because of an HTTP error or a network problem.
 */
sealed class MentorException(message: String, cause: Throwable? = null) : Exception(message, cause) {

    /** No Gemini API key was configured in the Settings screen. */
    class NoApiKey : MentorException("No Gemini API key configured")

    /** The API key was rejected by Gemini (HTTP 400 API_KEY_INVALID, 401 or 403). */
    class InvalidApiKey(detail: String) : MentorException("Invalid Gemini API key: $detail")

    /** Too many requests (HTTP 429 Too Many Requests / RESOURCE_EXHAUSTED). */
    class RateLimited : MentorException("Too many requests (HTTP 429)")

    /** The Gemini service failed (HTTP 5xx, e.g. 500 Internal Server Error or 503). */
    class ServerError(val statusCode: Int) : MentorException("Gemini server error (HTTP $statusCode)")

    /** The request could not reach Gemini (no connection, timeout, ...). */
    class Network(cause: Throwable) : MentorException("Network failure: ${cause.message}", cause)

    /** Any other unexpected answer (other HTTP codes, empty or blocked response, invalid JSON). */
    class Unexpected(detail: String) : MentorException(detail)
}
