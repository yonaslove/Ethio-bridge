package et.ethiobridge.app.util

import org.junit.Assert.*
import org.junit.Test

class FormattersTest {

    @Test
    fun testFormatCurrency_validAmount() {
        val formatted = Formatters.formatCurrency(25000.0)
        assertTrue(formatted.contains("25,000"))
        assertTrue(formatted.startsWith("ETB"))
    }

    @Test
    fun testFormatCurrency_nullAmount_returnsNegotiable() {
        val formatted = Formatters.formatCurrency(null)
        assertEquals("Negotiable", formatted)
    }

    @Test
    fun testIsValidEthiopianPhone_validSafaricomAndEthioTelecom() {
        // Ethio Telecom (09...)
        assertTrue(Formatters.isValidEthiopianPhone("0911223344"))
        assertTrue(Formatters.isValidEthiopianPhone("+251911223344"))
        assertTrue(Formatters.isValidEthiopianPhone("+251 911 223 344"))

        // Safaricom Ethiopia (07...)
        assertTrue(Formatters.isValidEthiopianPhone("0711223344"))
        assertTrue(Formatters.isValidEthiopianPhone("+251711223344"))
    }

    @Test
    fun testIsValidEthiopianPhone_invalidNumbers() {
        assertFalse(Formatters.isValidEthiopianPhone("12345"))
        assertFalse(Formatters.isValidEthiopianPhone("0811223344")) // Invalid prefix
        assertFalse(Formatters.isValidEthiopianPhone("+14155552671")) // US number
        assertFalse(Formatters.isValidEthiopianPhone(""))
    }

    @Test
    fun testFormatEthiopianPhone_normalizesLocalZero() {
        val normalized = Formatters.formatEthiopianPhone("0911223344")
        assertEquals("+251 911223344", normalized)
    }

    @Test
    fun testFormatEthiopianPhone_normalizesInternational() {
        val normalized = Formatters.formatEthiopianPhone("+251911223344")
        assertEquals("+251 911223344", normalized)
    }
}
