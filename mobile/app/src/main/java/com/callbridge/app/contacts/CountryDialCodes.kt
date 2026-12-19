package com.callbridge.app.contacts

object CountryDialCodes {
    private val BY_ISO = mapOf(
        "us" to "1",
        "in" to "91",
        "gb" to "44",
        "ae" to "971",
        "sg" to "65",
        "au" to "61",
        "de" to "49",
    )

    fun of(iso: String?): String? =
        iso?.lowercase()?.let { BY_ISO[it] }
}
