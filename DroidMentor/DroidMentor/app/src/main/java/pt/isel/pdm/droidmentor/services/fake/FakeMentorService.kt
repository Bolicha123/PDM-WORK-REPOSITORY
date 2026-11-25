package pt.isel.pdm.droidmentor.services.fake

import kotlinx.coroutines.delay
import pt.isel.pdm.droidmentor.domain.Message
import pt.isel.pdm.droidmentor.domain.Role
import pt.isel.pdm.droidmentor.services.MentorService
import java.io.IOException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * Simulated mentor, used in tests and previews (the app uses the Gemini API since milestone 3).
 *
 * - Waits [replyDelay] to simulate network latency (so the "typing" state can be seen).
 * - Answers with canned Android tips, chosen by the number of user messages in the history.
 * - Fails with an [IOException] when the question contains [FAILURE_TRIGGER],
 *   which allows demonstrating the error handling in the UI.
 */
class FakeMentorService(
    private val replyDelay: Duration = 1500.milliseconds,
) : MentorService {

    override suspend fun generateReply(history: List<Message>): String {
        delay(replyDelay)

        val question = history.lastOrNull { it.role == Role.USER }?.text.orEmpty()
        if (question.contains(FAILURE_TRIGGER, ignoreCase = true)) {
            throw IOException("Simulated network failure")
        }

        val userMessages = history.count { it.role == Role.USER }
        val tip = TIPS[(userMessages - 1).coerceAtLeast(0) % TIPS.size]
        return "(Resposta simulada) $tip"
    }

    companion object {
        /** Include this text in a question to force a simulated failure. */
        const val FAILURE_TRIGGER = "#erro"

        private val TIPS = listOf(
            "Mantém as Activities finas: o estado vive no ViewModel e a UI apenas o observa.",
            "Usa coroutines com viewModelScope para trabalho assíncrono; são canceladas quando o ViewModel é destruído.",
            "Expõe o estado como StateFlow imutável e altera-o apenas dentro do ViewModel.",
            "Separa a UI dos dados com repositórios; facilita testes e permite trocar implementações.",
            "Testa os ViewModels com implementações fake dos serviços em vez de depender da rede.",
        )
    }
}
