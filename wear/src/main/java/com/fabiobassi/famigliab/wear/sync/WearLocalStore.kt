package com.fabiobassi.famigliab.wear.sync

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.fabiobassi.famigliab.wearsync.PendingWearAction
import com.fabiobassi.famigliab.wearsync.WearSyncJson
import com.fabiobassi.famigliab.wearsync.WearSyncSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.wearDataStore: DataStore<Preferences> by preferencesDataStore(name = "famigliab_wear_cache")

/**
 * Lightweight local cache storing the latest pre-computed snapshot received from the phone
 * and any outgoing actions waiting for phone reconnection. Never recomputes domain data.
 */
class WearLocalStore(private val context: Context) {

    private val snapshotKey = stringPreferencesKey("cached_snapshot_json")
    private val pendingActionsKey = stringPreferencesKey("pending_actions_json")

    val snapshotFlow: Flow<WearSyncSnapshot> = context.wearDataStore.data
        .map { prefs ->
            val raw = prefs[snapshotKey]
            if (raw.isNullOrBlank()) {
                WearSyncSnapshot()
            } else {
                runCatching { WearSyncJson.decodeFromString<WearSyncSnapshot>(raw) }
                    .getOrDefault(WearSyncSnapshot())
            }
        }
        .flowOn(Dispatchers.Default)

    val pendingActionsFlow: Flow<List<PendingWearAction>> = context.wearDataStore.data
        .map { prefs ->
            val raw = prefs[pendingActionsKey]
            if (raw.isNullOrBlank()) {
                emptyList()
            } else {
                runCatching { WearSyncJson.decodeFromString<List<PendingWearAction>>(raw) }
                    .getOrDefault(emptyList())
            }
        }
        .flowOn(Dispatchers.Default)

    suspend fun saveSnapshot(snapshot: WearSyncSnapshot) = withContext(Dispatchers.IO) {
        val json = WearSyncJson.encodeToString(snapshot)
        context.wearDataStore.edit { prefs ->
            prefs[snapshotKey] = json
        }
    }

    suspend fun enqueueAction(action: PendingWearAction) = withContext(Dispatchers.IO) {
        context.wearDataStore.edit { prefs ->
            val current = prefs[pendingActionsKey]?.let { raw ->
                runCatching { WearSyncJson.decodeFromString<List<PendingWearAction>>(raw) }.getOrNull()
            } ?: emptyList()
            if (current.none { it.id == action.id }) {
                prefs[pendingActionsKey] = WearSyncJson.encodeToString(current + action)
            }
        }
    }

    suspend fun removeAction(actionId: String) = withContext(Dispatchers.IO) {
        context.wearDataStore.edit { prefs ->
            val current = prefs[pendingActionsKey]?.let { raw ->
                runCatching { WearSyncJson.decodeFromString<List<PendingWearAction>>(raw) }.getOrNull()
            } ?: emptyList()
            prefs[pendingActionsKey] = WearSyncJson.encodeToString(current.filterNot { it.id == actionId })
        }
    }

    suspend fun getPendingActions(): List<PendingWearAction> = pendingActionsFlow.first()
}
