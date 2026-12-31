package com.fabiobassi.famigliab.wear.sync

import android.util.Log
import com.fabiobassi.famigliab.wearsync.WearSyncJson
import com.fabiobassi.famigliab.wearsync.WearSyncPaths
import com.fabiobassi.famigliab.wearsync.WearSyncSnapshot
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class WatchWearableListenerService : WearableListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        super.onDataChanged(dataEvents)
        val localStore = WearLocalStore(applicationContext)
        val snapshots = mutableListOf<WearSyncSnapshot>()

        for (event in dataEvents) {
            if (event.type == DataEvent.TYPE_CHANGED &&
                event.dataItem.uri.path == WearSyncPaths.DATA_SNAPSHOT_PATH
            ) {
                val dataMap = DataMapItem.fromDataItem(event.dataItem).dataMap
                val json = dataMap.getString(WearSyncPaths.KEY_SNAPSHOT_JSON)
                if (!json.isNullOrBlank()) {
                    runCatching { WearSyncJson.decodeFromString<WearSyncSnapshot>(json) }
                        .onSuccess { snapshots.add(it) }
                        .onFailure { Log.e(TAG, "Failed decoding snapshot JSON", it) }
                }
            }
        }

        if (snapshots.isNotEmpty()) {
            val latest = snapshots.last()
            serviceScope.launch {
                localStore.saveSnapshot(latest)
                Log.d(TAG, "Cached updated snapshot from phone (${latest.updatedAtMillis})")
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    companion object {
        private const val TAG = "WatchWearListener"
    }
}
