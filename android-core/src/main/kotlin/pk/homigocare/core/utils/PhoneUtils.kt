package pk.homigocare.core.utils

/**
 * Pakistani mobile phone formatting & normalization utilities.
 */
object PhoneUtils {
    private val nonDigits = Regex("[^0-9]")

    fun normalizePkPhone(raw: String): String? {
        val digits = raw.replace(nonDigits, "")
        if (digits.length == 11 && digits.startsWith("03")) {
            return "+92${digits.substring(1)}"
        }
        if (digits.length == 10 && digits.startsWith("3")) {
            return "+92$digits"
        }
        if (digits.length == 12 && digits.startsWith("923")) {
            return "+$digits"
        }
        return null
    }

    fun formatInput03xx(raw: String): String {
        var digits = raw.replace(nonDigits, "")
        if (digits.startsWith("92") && digits.length >= 12) {
            digits = "0${digits.substring(2)}"
        } else if (digits.startsWith("3") && digits.length <= 10) {
            digits = "0$digits"
        }
        if (digits.length > 11) {
            digits = digits.substring(0, 11)
        }
        if (digits.length <= 4) return digits
        return "${digits.substring(0, 4)}-${digits.substring(4)}"
    }

    fun toDisplay(phoneE164: String): String {
        val normalized = normalizePkPhone(phoneE164) ?: return phoneE164
        val national = "0${normalized.substring(3)}"
        return "${national.substring(0, 4)}-${national.substring(4)}"
    }

    fun isDemoPhone(raw: String, whitelist: List<String> = emptyList()): Boolean {
        val normalized = normalizePkPhone(raw) ?: return false
        return whitelist.any { normalizePkPhone(it) == normalized }
    }

    fun isValidPkPhone(raw: String): Boolean = normalizePkPhone(raw) != null

    fun maskCnic(raw: String): String {
        val digits = raw.replace(nonDigits, "")
        if (digits.length < 4) return "*****"
        return "*****-*******-${digits.last()}"
    }
}
