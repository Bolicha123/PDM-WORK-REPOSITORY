package pt.isel.pdm.droidmentor.domain

/**
 * A conversation with the mentor.
 * @property updatedAt instant (epoch millis) of the last message, used to sort the history.
 */
data class Conversation(
    val id: Long,
    val title: String,
    val updatedAt: Long,
)

/**
 * Author of a message. Matches the roles used by the Gemini API (`user` / `model`).
 */
enum class Role { USER, MODEL }

/**
 * A single message of a conversation.
 */
data class Message(
    val id: Long,
    val conversationId: Long,
    val role: Role,
    val text: String,
    val timestamp: Long,
)

const val MAX_TITLE_LENGTH = 40

/**
 * Builds a conversation title from its first message: a single line, at most [MAX_TITLE_LENGTH] chars.
 * Example: "Como   uso\no Room?" -> "Como uso o Room?"
 */
fun titleFrom(firstMessage: String): String {
    val singleLine = firstMessage.trim().replace(Regex("\\s+"), " ")
    return if (singleLine.length <= MAX_TITLE_LENGTH) singleLine
    else singleLine.take(MAX_TITLE_LENGTH - 1).trimEnd() + "…"
}

/**
 * Hides an API key so it can be shown on screen.
 * Example: "AIzaSyD1234567890abcd" -> "AIza••••abcd"
 */
fun maskApiKey(key: String): String =
    if (key.length <= 8) "••••••••"
    else key.take(4) + "••••" + key.takeLast(4)
