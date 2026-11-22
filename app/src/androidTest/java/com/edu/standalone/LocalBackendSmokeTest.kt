package com.edu.standalone

import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.edu.standalone.sync.SyncEngine
import com.edu.standalone.sync.retrofit.RetrofitRemoteStore
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Opt-in smoke check for the configured local backend; updates the demo app's cache. */
class LocalBackendSmokeTest {
    @Test
    fun manualSyncRunsDespiteBackgroundBackoff() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("backendSmoke") == "true")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val started = System.currentTimeMillis()
        val id = SyncRepository.syncNow(context)
        val manager = WorkManager.getInstance(context)
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20)
        var info = manager.getWorkInfoById(id).get(5, TimeUnit.SECONDS)
        while (info?.state?.isFinished != true && System.nanoTime() < deadline) {
            Thread.sleep(100)
            info = manager.getWorkInfoById(id).get(5, TimeUnit.SECONDS)
        }
        assertEquals(WorkInfo.State.SUCCEEDED, info?.state)
        val key = SyncRepository.session(context).key
        assertTrue(context.getSharedPreferences("sync", 0).getLong("lastSync:$key", 0) >= started)
    }

    @Test
    fun configuredBackendDownloadsTasks() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("backendSmoke") == "true")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val session = SyncRepository.session(context)
        SyncEngine(session.local, RetrofitRemoteStore(session.endpoint), session.clientId)
            .synchronize()
        assertTrue(session.local.getCursor() > 0)
    }
}
