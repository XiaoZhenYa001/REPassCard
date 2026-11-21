package com.example.passcard.ui.screens

import android.content.Context
import android.content.ContextWrapper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.passcard.util.AutoUploadFrequency
import com.example.passcard.util.CloudConnection
import com.example.passcard.util.PreferencesManager
import com.example.passcard.util.SyncSecurityMode
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CloudConnectionPreferencesTest {
    @Test
    fun replacingTheVerifiedConnectionDisablesBackgroundUploadsAndResetsItsCheckpoint() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val store = "cloud_connection_test_${UUID.randomUUID()}"
        val context = object : ContextWrapper(app) {
            override fun getSharedPreferences(name: String?, mode: Int) =
                app.getSharedPreferences(store, mode)
        }
        val manager = PreferencesManager(context)
        try {
            val original = CloudConnection(endpoint = "https://storage.example", bucket = "old",
                accessKey = "synthetic-access", secretKey = "synthetic-secret")
            assertFalse(manager.hasVerifiedCloudConnection)
            assertTrue(manager.saveVerifiedCloudConnection(original))
            assertTrue(manager.hasVerifiedCloudConnection)
            manager.recordCloudSync(5, 100, "checkpoint")
            manager.syncSecurityMode = SyncSecurityMode.CONVENIENCE
            manager.autoUploadFrequency = AutoUploadFrequency.DAILY

            val draft = original.copy(bucket = "new", objectPrefix = "nested/").normalized()
            assertEquals(original, manager.readCloudConnection())
            assertEquals(AutoUploadFrequency.DAILY, manager.autoUploadFrequency)
            assertFalse(manager.saveVerifiedCloudConnection(original))
            assertTrue(manager.saveVerifiedCloudConnection(draft))
            assertEquals(draft, manager.readCloudConnection())
            assertEquals(AutoUploadFrequency.OFF, manager.autoUploadFrequency)
            assertEquals(5L, manager.vaultRevision)
            assertEquals(0L, manager.lastSyncedCloudVaultRevision)
            assertEquals(0L, manager.lastLocalSyncAt)
        } finally {
            app.deleteSharedPreferences(store)
        }
    }
}
