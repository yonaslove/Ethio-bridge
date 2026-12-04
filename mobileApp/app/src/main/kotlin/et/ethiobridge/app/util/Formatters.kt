package et.ethiobridge.app.util

import java.text.NumberFormat
import java.util.Locale

object Formatters {
    fun formatCurrency(amount: Double?, currency: String = "ETB"): String {
        if (amount == null) return "Negotiable"
        val formatter = NumberFormat.getNumberInstance(Locale.US)
        formatter.maximumFractionDigits = 2
        return "$currency ${formatter.format(amount)}"
    }

    fun isValidEthiopianPhone(phone: String): Boolean {
        val clean = phone.replace(" ", "").replace("-", "")
        return clean.matches(Regex("^(\\+251|0)(9|7)\\d{8}$"))
    }

    fun formatEthiopianPhone(phone: String): String {
        val clean = phone.replace(" ", "").replace("-", "")
        return when {
            clean.startsWith("0") -> "+251 " + clean.substring(1)
            clean.startsWith("+251") -> "+251 " + clean.substring(4)
            else -> phone
        }
    }
}
