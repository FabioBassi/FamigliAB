package com.fabiobassi.famigliab.wear.sync

import android.util.Log
import com.fabiobassi.famigliab.wearsync.WearSyncPaths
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
        var latestJson: String? = null

        for (event in dataEvents) {
            if (event.type == DataEvent.TYPE_CHANGED &&
                event.dataItem.uri.path == WearSyncPaths.DATA_SNAPSHOT_PATH
            ) {
                val json = DataMapItem.fromDataItem(event.dataItem).dataMap
                    .getString(WearSyncPaths.KEY_SNAPSHOT_JSON)
                if (!json.isNullOrBlank()) {
                    latestJson = json
                }
            }
        }

        val payload = latestJson ?: return
        val localStore = WearLocalStore(applicationContext)
        serviceScope.launch {
            val changed = localStore.saveSnapshotJson(payload)
            if (changed) {
                Log.d(TAG, "Cached updated snapshot from phone (${payload.length} bytes)")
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
