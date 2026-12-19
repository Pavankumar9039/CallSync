package com.callbridge.app.contacts

object CallerNumberCandidates {

    private const val MIN_DIGITS = 4
    private const val MAX_E164_DIGITS = 15

    fun build(rawCallerNumber: String, regionDialCode: String?): List<String> {
        val cleaned = rawCallerNumber.filter { it.isDigit() || it == '+' }
        val hadPlus = cleaned.startsWith('+')
        val digits = cleaned.filter { it.isDigit() }

        if (hadPlus) {
            return if (digits.length in MIN_DIGITS..MAX_E164_DIGITS) listOf("+${digits}") else emptyList()
        }

        val national = if (digits.startsWith("0") && digits.length > MIN_DIGITS) {
            digits.substring(1)
        } else {
            digits
        }
        if (national.length !in MIN_DIGITS..MAX_E164_DIGITS) {
            return emptyList()
        }

        val candidates = LinkedHashSet<String>()
        candidates += national
        if (regionDialCode != null && national.length <= MAX_E164_DIGITS - regionDialCode.length) {
            candidates += "+${regionDialCode}${national}"
        }
        return candidates.toList()
    }
}
