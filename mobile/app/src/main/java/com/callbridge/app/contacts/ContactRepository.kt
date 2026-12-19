package com.callbridge.app.contacts

interface ContactRepository {
    fun resolveName(callerNumber: String?, regionIso: String?): ContactMatch
}
