package com.fabiobassi.famigliab.wear.sync

import android.content.Context
import android.util.Log
import com.fabiobassi.famigliab.wearsync.AddPaymentRequest
import com.fabiobassi.famigliab.wearsync.AddPoopRequest
import com.fabiobassi.famigliab.wearsync.PendingWearAction
import com.fabiobassi.famigliab.wearsync.UpdateChrKmRequest
import com.fabiobassi.famigliab.wearsync.WearSyncJson
import com.fabiobassi.famigliab.wearsync.WearSyncPaths
import com.fabiobassi.famigliab.wearsync.WearSyncSnapshot
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID

enum class SyncDeliveryResult {
    SYNCED,
    QUEUED_OFFLINE,
}

/**
 * Thin Wearable Data Layer transport client running on [Dispatchers.IO].
 * All business logic, aggregation, sorting, and formatting happen on the phone.
 */
class WearSyncClient(
    context: Context,
    private val localStore: WearLocalStore,
) {
    private val appContext = context.applicationContext
    private val dataClient by lazy { Wearable.getDataClient(appContext) }
    private val messageClient by lazy { Wearable.getMessageClient(appContext) }
    private val nodeClient by lazy { Wearable.getNodeClient(appContext) }
    private val capabilityClient by lazy { Wearable.getCapabilityClient(appContext) }

    suspend fun findPhoneNodeId(): String? = withContext(Dispatchers.IO) {
        val capableNode = runCatching {
            val info = capabilityClient
                .getCapability(WearSyncPaths.CAPABILITY_PHONE_APP, CapabilityClient.FILTER_REACHABLE)
                .await()
            info.nodes.firstOrNull { it.isNearby } ?: info.nodes.firstOrNull()
        }.getOrNull()

        if (capableNode != null) return@withContext capableNode.id

        runCatching {
            val nodes = nodeClient.connectedNodes.await()
            nodes.firstOrNull { it.isNearby } ?: nodes.firstOrNull()
        }.getOrNull()?.id
    }

    suspend fun pullCachedDataItem(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val items = dataClient.dataItems.await()
            var updated = false
            try {
                for (item in items) {
                    if (item.uri.path == WearSyncPaths.DATA_SNAPSHOT_PATH) {
                        val json = DataMapItem.fromDataItem(item).dataMap
                            .getString(WearSyncPaths.KEY_SNAPSHOT_JSON)
                        if (!json.isNullOrBlank()) {
                            val snapshot = WearSyncJson.decodeFromString<WearSyncSnapshot>(json)
                            localStore.saveSnapshot(snapshot)
                            updated = true
                        }
                    }
                }
            } finally {
                items.release()
            }
            updated
        }.onFailure { e ->
            Log.w(TAG, "Unable to read cached DataItems", e)
        }.getOrDefault(false)
    }

    suspend fun flushPendingActions(): Int = withContext(Dispatchers.IO) {
        val nodeId = findPhoneNodeId() ?: return@withContext 0
        val pending = localStore.getPendingActions()
        var flushed = 0
        for (action in pending) {
            val sent = runCatching {
                messageClient.sendMessage(nodeId, action.path, action.payloadJson.toByteArray()).await()
                true
            }.getOrDefault(false)
            if (sent) {
                localStore.removeAction(action.id)
                flushed++
            }
        }
        flushed
    }

    suspend fun requestSyncFromPhone(): Boolean = withContext(Dispatchers.IO) {
        pullCachedDataItem()
        flushPendingActions()
        val nodeId = findPhoneNodeId() ?: return@withContext false
        runCatching {
            messageClient.sendMessage(nodeId, WearSyncPaths.MSG_REQUEST_SYNC, ByteArray(0)).await()
            true
        }.onFailure { e ->
            Log.w(TAG, "Failed requesting sync from phone", e)
        }.getOrDefault(false)
    }

    private suspend fun sendOrQueue(
        path: String,
        payloadJson: String,
        actionId: String = UUID.randomUUID().toString(),
    ): SyncDeliveryResult = withContext(Dispatchers.IO) {
        val nodeId = findPhoneNodeId()
        if (nodeId != null) {
            val sent = runCatching {
                messageClient.sendMessage(nodeId, path, payloadJson.toByteArray()).await()
                true
            }.getOrDefault(false)
            if (sent) {
                return@withContext SyncDeliveryResult.SYNCED
            }
        }
        localStore.enqueueAction(
            PendingWearAction(
                id = actionId,
                path = path,
                payloadJson = payloadJson,
                createdAtMillis = System.currentTimeMillis(),
            )
        )
        SyncDeliveryResult.QUEUED_OFFLINE
    }

    suspend fun addPayment(request: AddPaymentRequest): SyncDeliveryResult =
        sendOrQueue(
            path = WearSyncPaths.MSG_ADD_PAYMENT,
            payloadJson = WearSyncJson.encodeToString(request),
            actionId = request.id,
        )

    suspend fun addPoop(request: AddPoopRequest): SyncDeliveryResult =
        sendOrQueue(
            path = WearSyncPaths.MSG_ADD_POOP,
            payloadJson = WearSyncJson.encodeToString(request),
        )

    suspend fun updateChrKm(request: UpdateChrKmRequest): SyncDeliveryResult =
        sendOrQueue(
            path = WearSyncPaths.MSG_UPDATE_CHR_KM,
            payloadJson = WearSyncJson.encodeToString(request),
        )

    companion object {
        private const val TAG = "WearSyncClient"
    }
}
