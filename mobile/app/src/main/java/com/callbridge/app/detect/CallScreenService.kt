package com.callbridge.app.detect

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import android.telephony.TelephonyManager
import android.util.Log
import com.callbridge.app.CallBridgeApplication
import com.callbridge.app.contacts.ContactMatch
import com.callbridge.app.contacts.OnDeviceContactRepository
import com.callbridge.app.data.model.LiveCallRecord
import com.callbridge.app.data.runtime.AppRuntime
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CallScreenService : CallScreeningService() {

    override fun onScreenCall(callDetails: Call.Details) {
        val detectedAtMillis = System.currentTimeMillis()
        val handle = callDetails.handle
        val callerNumber = handle?.schemeSpecificPart?.takeIf { it.isNotBlank() }
        val screeningName = callDetails.callerDisplayName?.takeIf { it.isNotBlank() }
        val verificationStatus = verificationStatus(callDetails)
        val callState = when (callDetails.state) {
            Call.STATE_RINGING -> "RINGING"
            Call.STATE_ACTIVE -> "ACTIVE"
            Call.STATE_SELECT_PHONE_ACCOUNT -> "SELECT_PHONE_ACCOUNT"
            else -> callDetails.state.toString()
        }

        val summary = listOfNotNull(
            "detectedAt=$detectedAtMillis",
            "number=${callerNumber ?: "(unavailable)"}",
            "state=$callState",
            "verification=$verificationStatus",
        ).joinToString(prefix = TAG + " onScreenCall → ", separator = " ")

        Log.i(TAG, summary)

        respondToCall(callDetails, allowAllResponse())

        identifyCaller(callerNumber, screeningName, detectedAtMillis)
    }

    private fun identifyCaller(callerNumber: String?, screeningName: String?, detectedAtMillis: Long) {
        identificationScope.launch {
            val permissionHeld =
                checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
            val resolved = if (permissionHeld) {
                OnDeviceContactRepository(applicationContext)
                    .resolveName(callerNumber, regionIso())
            } else {
                ContactMatch(names = emptyList(), contactIds = emptySet())
            }
            val callerName = screeningName ?: resolved.displayName
            val identification = listOfNotNull(
                "detectedAt=$detectedAtMillis",
                "number=${callerNumber ?: "(unavailable)"}",
                "name=$callerName",
                "matches=${resolved.contactIds.size}",
                "source=${sourceOf(screeningName, resolved, permissionHeld)}",
            ).joinToString(prefix = TAG + " identification → ", separator = " ")

            Log.i(TAG, identification)
            CallScreenService.lastEvent = identification

            val matchSource = sourceOf(screeningName, resolved, permissionHeld)
            val application = applicationContext as? CallBridgeApplication
            if (application != null) {
                val eventId = UUID.randomUUID().toString()
                val roomStored = runCatching {
                    application.container.callEvents.recordScreening(
                        eventId = eventId,
                        callerNumber = callerNumber,
                        callerName = callerName,
                        eventTimestamp = detectedAtMillis,
                    )
                }.getOrDefault(false)
                val record = application.container.callTrail.addScreeningEvent(
                    callerNumber = callerNumber,
                    matchSource = matchSource,
                    callerName = callerName,
                    detectedAt = detectedAtMillis,
                )
                AppRuntime.onIncoming(
                    LiveCallRecord(
                        callId = record.id,
                        callerNumber = callerNumber,
                        callerName = callerName,
                        startedAt = detectedAtMillis,
                        subtitle = if (roomStored) "Screening event (stored)" else "Screening event (store rejected: duplicate)",
                    ),
                )
            }
        }
    }

    private fun sourceOf(screeningName: String?, resolved: ContactMatch, permissionHeld: Boolean): String =
        when {
            !permissionHeld -> "PERMISSION_DENIED"
            screeningName != null -> "telecom"
            resolved.isKnown -> "contacts"
            else -> "unknown"
        }

    private fun regionIso(): String? {
        val telephony = getSystemService(TelephonyManager::class.java) ?: return null
        return telephony.simCountryIso?.takeIf { it.isNotBlank() }
            ?: telephony.networkCountryIso?.takeIf { it.isNotBlank() }
    }

    private fun verificationStatus(details: Call.Details): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            return "N/A (pre-R)"
        }
        val status = details.callerNumberVerificationStatus
        return when (status) {
            VERIFICATION_UNVERIFIED -> "UNVERIFIED"
            VERIFICATION_FAILED -> "FAILED"
            VERIFICATION_PASSED -> "PASSED"
            else -> "UNKNOWN($status)"
        }
    }

    private fun allowAllResponse(): CallResponse =
        CallResponse.Builder()
            .setDisallowCall(false)
            .setRejectCall(false)
            .setSilenceCall(false)
            .setSkipCallLog(false)
            .setSkipNotification(false)
            .build()

    companion object {
        private const val TAG = "CallScreen"

        private const val VERIFICATION_UNVERIFIED = 0
        private const val VERIFICATION_FAILED = 1
        private const val VERIFICATION_PASSED = 2

        private val identificationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        var lastEvent: String? = null
            private set
    }
}
