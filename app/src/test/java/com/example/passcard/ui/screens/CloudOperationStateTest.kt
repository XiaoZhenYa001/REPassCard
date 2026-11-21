package com.example.passcard.ui.screens

import com.example.passcard.data.CloudSyncSnapshot
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudOperationStateTest {
    @Test
    fun onlyOneConfirmedJobRunsAndLockCancelsTheSessionJob() = runBlocking {
        val sessionScope = CoroutineScope(coroutineContext + SupervisorJob(coroutineContext[Job]))
        try {
            val state = CloudOperationState(sessionScope)
            val started = CompletableDeferred<Unit>()
            val blocked = CompletableDeferred<Unit>()
            val task = requireNotNull(state.start(restore = true) { stage ->
                stage(CloudOperationStage.DOWNLOADING)
                started.complete(Unit)
                blocked.await()
            })

            assertTrue(state.isRestoring)
            started.await()
            assertEquals(CloudOperationStage.DOWNLOADING, state.stage)
            assertNull(state.start(restore = false) { error("Overlapping backup") })
            sessionScope.cancel()
            task.join()
            assertTrue(task.isCancelled)
            assertFalse(state.isRestoring)
            assertNull(state.stage)
        } finally {
            sessionScope.cancel()
        }
    }

    @Test
    fun overviewDirectsTheUserToTheNextAvailableAction() {
        val remote = CloudSyncSnapshot(2, 4, true, 3, 5, true)
        assertEquals(CloudOverviewAction.CONFIGURE, cloudOverviewAction(false, null, 0))
        assertEquals(CloudOverviewAction.CHECK, cloudOverviewAction(true, null, 0))
        assertEquals(CloudOverviewAction.REVIEW_CLOUD, cloudOverviewAction(true, remote, 4))
        assertEquals(CloudOverviewAction.REVIEW_CLOUD, cloudOverviewAction(true, remote.copy(localHasData = false), 5))
        assertEquals(CloudOverviewAction.HISTORY, cloudOverviewAction(true, remote, 5))
    }
}
