package com.example.passcard.ui.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.passcard.data.CloudSyncSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Owned by the unlocked vault session, never saved to disk or to an Activity bundle. */
class CloudOperationState(private val scope: CoroutineScope) {
    internal var stage by mutableStateOf<CloudOperationStage?>(null)
        private set
    var isRestoring by mutableStateOf(false)
        private set
    internal var lastCheck by mutableStateOf<CloudSyncSnapshot?>(null)
    internal val statusText = mutableStateOf("")
    internal val statusIsError = mutableStateOf(false)
    internal val statusWarnings = mutableStateOf(emptyList<String>())

    internal fun start(
        restore: Boolean,
        task: suspend ((CloudOperationStage) -> Unit) -> Unit
    ): Job? {
        if (!scope.isActive || stage != null) return null
        isRestoring = restore
        stage = CloudOperationStage.READING_LOCAL
        return scope.launch {
            try {
                task { stage = it }
            } finally {
                isRestoring = false
                stage = null
            }
        }
    }
}

internal enum class CloudOperationStage {
    AUTHENTICATING, CHECKING, READING_LOCAL, UPLOADING, DOWNLOADING, FINALIZING
}

internal enum class CloudOverviewAction {
    CONFIGURE, CHECK, REVIEW_CLOUD, HISTORY
}

internal fun cloudOverviewAction(
    configured: Boolean,
    checked: CloudSyncSnapshot?,
    checkpoint: Long
): CloudOverviewAction = when {
    !configured -> CloudOverviewAction.CONFIGURE
    checked == null -> CloudOverviewAction.CHECK
    checked.cloudHasData && (!checked.localHasData || checkpoint == 0L ||
        (checked.cloudVaultRevision ?: 0L) > checkpoint) -> CloudOverviewAction.REVIEW_CLOUD
    else -> CloudOverviewAction.HISTORY
}
