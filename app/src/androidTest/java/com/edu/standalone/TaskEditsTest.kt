package com.edu.standalone

import androidx.test.platform.app.InstrumentationRegistry
import com.edu.standalone.sync.OperationType
import com.edu.standalone.sync.SyncEngine
import com.edu.standalone.sync.jvm.FileLocalStore
import com.edu.standalone.sync.local.InMemoryLocalStore
import com.edu.standalone.sync.local.LocalStore
import com.edu.standalone.sync.local.SyncClient
import com.edu.standalone.sync.remote.InMemoryRemoteStore
import java.io.File
import java.util.UUID
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class TaskEditsTest {
    private fun client(store: LocalStore, id: String = "editor") = SyncClient(
        store,
        id,
        { UUID.randomUUID().toString() },
        { 1L }
    )

    @Test
    fun editingPreservesLatestStatusUnknownFieldsAndUnchangedAddress() {
        val store = InMemoryLocalStore()
        val client = client(store)
        val original = """{"title":"Old","address":"Street 1","time":"09:00","status":"open"}"""
        client.set("task:one", original)
        client.set(
            "task:one",
            JSONObject(original)
                .put("status", "in_progress")
                .put("address", "Street 2")
                .put("extra", "keep")
                .toString()
        )
        updateTask(client, "one", original, " New title ", "Street 1", "2026-11-26 10:00", "Missing")
        val updated = JSONObject(client.get("task:one")!!)
        assertEquals("New title", updated.getString("title"))
        assertEquals("Street 2", updated.getString("address"))
        assertEquals("in_progress", updated.getString("status"))
        assertEquals("keep", updated.getString("extra"))
        assertEquals("2026-11-26 10:00", updated.getString("time"))
        assertEquals(setOf("task:one"), store.getEntityIds())
        assertEquals(3, store.getPendingOperations(client.clientId).size)
    }

    @Test
    fun taskDeletedDuringEditingIsNotRecreated() {
        val store = InMemoryLocalStore()
        val client = client(store)
        val original = """{"title":"Old"}"""
        client.set("task:one", original)
        client.del("task:one")
        assertThrows(IllegalArgumentException::class.java) {
            updateTask(client, "one", original, "Changed", "", "", "Missing")
        }
        assertNull(client.get("task:one"))
        assertEquals(2, store.getOperations().size)
    }

    @Test
    fun offlineEditAndDeletionSurviveReopenAndReachAnotherClient() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.cacheDir, "task-edits-${UUID.randomUUID()}").also { it.mkdirs() }
        try {
            val file = File(directory, "local.bin")
            val remote = InMemoryRemoteStore()
            val local = FileLocalStore(file)
            val client = client(local)
            val original = """{"title":"Old","status":"open"}"""
            client.set("task:one", original)
            SyncEngine(local, remote, client.clientId).synchronize()
            updateTask(client, "one", original, "Updated", "", "", "Missing")

            val reopened = FileLocalStore(file)
            assertEquals("Updated", JSONObject(reopened.get("task:one")!!).getString("title"))
            assertEquals(1, reopened.getPendingOperations(client.clientId).size)
            SyncEngine(reopened, remote, client.clientId).synchronize()
            val other = InMemoryLocalStore()
            SyncEngine(other, remote, "other").synchronize()
            assertEquals("Updated", JSONObject(other.get("task:one")!!).getString("title"))

            client(reopened).del("task:one")
            val afterDelete = FileLocalStore(file)
            assertNull(afterDelete.get("task:one"))
            assertEquals(OperationType.DEL, afterDelete.getPendingOperations(client.clientId).single().type)
            SyncEngine(afterDelete, remote, client.clientId).synchronize()
            SyncEngine(other, remote, "other").synchronize()
            assertNull(other.get("task:one"))
        } finally {
            directory.deleteRecursively()
        }
    }
}
