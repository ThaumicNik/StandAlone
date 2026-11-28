package com.edu.standalone

import com.edu.standalone.sync.local.SyncClient
import org.json.JSONObject

/** Called inside Session.access so reading the latest record and replacing it are serialized. */
internal fun updateTask(
    client: SyncClient,
    id: String,
    original: String,
    title: String,
    address: String,
    time: String,
    missingTaskMessage: String
) {
    val latest = JSONObject(requireNotNull(client.get("task:$id")) { missingTaskMessage })
    val base = JSONObject(original)
    // v1 still sends a whole record; this protects untouched fields from a stale local editor.
    mapOf("title" to title, "address" to address, "time" to time).forEach { (field, value) ->
        if (value != base.optString(field)) {
            latest.put(field, value.trim())
        }
    }
    client.set("task:$id", latest.toString())
}
