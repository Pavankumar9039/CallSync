package com.callbridge.app.contacts

data class ContactMatch(
    val names: List<String>,
    val contactIds: Set<Long>,
) {
    val isKnown: Boolean
        get() = names.isNotEmpty()

    val displayName: String
        get() = when (names.size) {
            0 -> ContactMatch.UNKNOWN
            1 -> names.first()
            else -> "${names.first()} (+${names.size - 1} more)"
        }

    companion object {
        const val UNKNOWN = "Unknown"
    }
}
