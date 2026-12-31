package com.fabiobassi.famigliab.wearsync

import android.util.Log
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class PhoneWearableListenerService : WearableListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onMessageReceived(messageEvent: MessageEvent) {
        super.onMessageReceived(messageEvent)
        val path = messageEvent.path
        val payload = messageEvent.data.decodeToString()
        Log.d(TAG, "Received Wear message on $path")

        serviceScope.launch {
            runCatching {
                when (path) {
                    WearSyncPaths.MSG_REQUEST_SYNC -> {
                        WearSyncManager.pushSnapshot(applicationContext)
                    }
                    WearSyncPaths.MSG_ADD_PAYMENT -> {
                        val req = WearSyncJson.decodeFromString<AddPaymentRequest>(payload)
                        WearSyncManager.handleAddPayment(applicationContext, req)
                    }
                    WearSyncPaths.MSG_ADD_POOP -> {
                        val req = WearSyncJson.decodeFromString<AddPoopRequest>(payload)
                        WearSyncManager.handleAddPoop(applicationContext, req)
                    }
                    WearSyncPaths.MSG_UPDATE_CHR_KM -> {
                        val req = WearSyncJson.decodeFromString<UpdateChrKmRequest>(payload)
                        WearSyncManager.handleUpdateChrKm(applicationContext, req)
                    }
                }
            }.onFailure { e ->
                Log.e(TAG, "Failed handling Wear message on $path", e)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    companion object {
        private const val TAG = "PhoneWearListener"
    }
}
