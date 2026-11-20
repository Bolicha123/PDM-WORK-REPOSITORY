package pt.isel.pdm.droidmentor.services

import pt.isel.pdm.droidmentor.domain.Message

/**
 * Obtains replies from the mentor (the LLM).
 *
 * The service is stateless: each call receives the whole conversation [history],
 * alternating user and model messages, exactly as the Gemini `generateContent` endpoint expects.
 * No server-side session is used.
 *
 * Milestone 2: fake with canned answers. Milestone 3: Ktor client for the Gemini API.
 */
interface MentorService {

    /**
     * Returns the mentor's reply to the conversation.
     * The last message of [history] is the user's question.
     * @throws Exception if the reply could not be obtained.
     */
    suspend fun generateReply(history: List<Message>): String
}
