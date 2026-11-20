package pt.isel.pdm.droidmentor.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTests {

    @Test
    fun `titleFrom keeps short messages unchanged`() {
        assertEquals("Room ou DataStore?", titleFrom("Room ou DataStore?"))
    }

    @Test
    fun `titleFrom joins lines and collapses spaces`() {
        assertEquals("Como uso o Room?", titleFrom("  Como   uso\no Room?  "))
    }

    @Test
    fun `titleFrom truncates long messages with an ellipsis`() {
        val title = titleFrom("a".repeat(100))
        assertEquals(MAX_TITLE_LENGTH, title.length)
        assertTrue(title.endsWith("…"))
    }

    @Test
    fun `maskApiKey shows only the first and last four characters`() {
        assertEquals("AIza••••abcd", maskApiKey("AIzaSyD1234567890abcd"))
    }

    @Test
    fun `maskApiKey hides short keys completely`() {
        assertEquals("••••••••", maskApiKey("12345"))
    }
}
