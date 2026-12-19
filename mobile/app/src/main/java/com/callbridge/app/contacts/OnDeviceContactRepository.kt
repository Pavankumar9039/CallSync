package com.callbridge.app.contacts

import android.Manifest
import android.content.ContentResolver
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract

class OnDeviceContactRepository(context: Context) : ContactRepository {

    private val appContext = context.applicationContext

    override fun resolveName(callerNumber: String?, regionIso: String?): ContactMatch {
        if (callerNumber.isNullOrBlank()) {
            return ContactMatch(emptyList(), emptySet())
        }
        if (appContext.checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            return ContactMatch(emptyList(), emptySet())
        }

        val resolver = appContext.contentResolver
        val regionDialCode = CountryDialCodes.of(regionIso)
        val names = LinkedHashSet<String>()
        val ids = HashSet<Long>()

        for (candidate in CallerNumberCandidates.build(callerNumber, regionDialCode)) {
            queryContact(resolver, candidate, names, ids)
            if (names.isNotEmpty()) break
        }

        return ContactMatch(names.toList(), ids)
    }

    private fun queryContact(resolver: ContentResolver, candidate: String, names: LinkedHashSet<String>, ids: HashSet<Long>) {
        val filterUri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(candidate),
        )
        resolver.query(filterUri, PROJECTION, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndexOrThrow(ContactsContract.PhoneLookup.DISPLAY_NAME)
            val idIndex = cursor.getColumnIndexOrThrow(ContactsContract.PhoneLookup._ID)
            while (cursor.moveToNext()) {
                cursor.getString(nameIndex)?.trim()?.takeIf { it.isNotEmpty() }?.let { names += it }
                val contactId = cursor.getLong(idIndex)
                if (contactId > 0) ids += contactId
            }
        }
    }

    private companion object {
        val PROJECTION = arrayOf(
            ContactsContract.PhoneLookup._ID,
            ContactsContract.PhoneLookup.DISPLAY_NAME,
        )
    }
}
