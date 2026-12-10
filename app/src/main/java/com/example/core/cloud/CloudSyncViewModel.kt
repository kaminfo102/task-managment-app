package com.example.core.cloud

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.GoalEntity
import com.example.data.db.TaskEntity
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface CloudSyncUiState {
    data object Loading : CloudSyncUiState
    data class Ready(
        val profile: CloudUserProfile?,
        val cloudTaskCount: Int,
        val cloudGoalCount: Int,
    ) : CloudSyncUiState
    data class Error(val message: String) : CloudSyncUiState
}

class CloudSyncViewModel(
    private val repository: FirestoreSyncRepository,
    val currentUserId: String,
) : ViewModel() {

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    val cloudState: StateFlow<CloudSyncUiState> = combine(
        repository.observeUserProfile(currentUserId),
        repository.observeCloudTasks(currentUserId),
        repository.observeCloudGoals(currentUserId),
    ) { profile, tasks, goals ->
        CloudSyncUiState.Ready(
            profile = profile,
            cloudTaskCount = tasks.size,
            cloudGoalCount = goals.size,
        ) as CloudSyncUiState
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing cloud workspace", rootError)
            emit(CloudSyncUiState.Error(rootError.message ?: "Failed to sync cloud state"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = CloudSyncUiState.Loading,
        )

    fun syncToCloud(
        profile: CloudUserProfile,
        tasks: List<TaskEntity>,
        goals: List<GoalEntity>,
        onComplete: (Result<Int>) -> Unit,
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.syncWorkspaceToCloud(currentUserId, profile, tasks, goals)
            _isBusy.value = false
            onComplete(result)
        }
    }

    fun pullFromCloud(onComplete: (Result<CloudWorkspaceSnapshot>) -> Unit) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.pullCloudWorkspace(currentUserId)
            _isBusy.value = false
            onComplete(result)
        }
    }

    private companion object {
        const val TAG = "CloudSyncVM"
    }
}
