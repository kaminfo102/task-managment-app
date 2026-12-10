package com.example.core.cloud

import android.content.Context
import com.example.R
import com.example.data.db.GoalEntity
import com.example.data.db.TaskEntity
import com.example.data.db.TaskStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class CloudWorkspaceSnapshot(
    val profile: CloudUserProfile?,
    val tasks: List<CloudTask>,
    val goals: List<CloudGoal>,
)

class FirestoreSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val validIdRegex = Regex("^[a-zA-Z0-9_\\-]{1,128}$")

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")
    }

    private fun isValidDocId(id: String): Boolean = validIdRegex.matches(id)

    fun observeUserProfile(userId: String): Flow<CloudUserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch for profile stream." }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            CloudUserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeCloudTasks(userId: String): Flow<List<CloudTask>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch for tasks stream." }
        val path = "users/$userId/tasks"
        emitAll(
            db.collection("users").document(userId).collection("tasks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudTask::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCloudGoals(userId: String): Flow<List<CloudGoal>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch for goals stream." }
        val path = "users/$userId/goals"
        emitAll(
            db.collection("users").document(userId).collection("goals")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudGoal::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertUserProfile(userId: String, profile: CloudUserProfile): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            require(isValidDocId(userId)) { "Invalid user document ID." }
            val ref = db.collection("users").document(userId)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(profile.toUpdateMap()).await()
            } else {
                ref.set(profile.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncWorkspaceToCloud(
        userId: String,
        profile: CloudUserProfile,
        tasks: List<TaskEntity>,
        goals: List<GoalEntity>,
    ): Result<Int> {
        var currentPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            require(isValidDocId(userId)) { "Invalid user document ID." }

            // 1. Sync user profile
            upsertUserProfile(userId, profile).getOrThrow()

            val userRef = db.collection("users").document(userId)
            val existingGoalIds = userRef.collection("goals").get().await()
                .documents.mapTo(hashSetOf()) { it.id }
            val existingTaskIds = userRef.collection("tasks").get().await()
                .documents.mapTo(hashSetOf()) { it.id }

            var syncedCount = 0

            // 2. Sync goals
            goals.filter { isValidDocId(it.id) }.forEach { goal ->
                val ref = userRef.collection("goals").document(goal.id)
                currentPath = ref.path
                val model = CloudGoal.fromLocal(goal, uid)
                if (goal.id in existingGoalIds) {
                    ref.update(model.toUpdateMap()).await()
                } else {
                    ref.set(model.toCreateMap(uid)).await()
                }
                syncedCount++
            }

            // 3. Sync active/in-progress/completed/archived tasks
            tasks.filter { isValidDocId(it.id) && it.status != TaskStatus.TRASHED }.forEach { task ->
                val ref = userRef.collection("tasks").document(task.id)
                currentPath = ref.path
                val model = CloudTask.fromLocal(task, uid)
                if (task.id in existingTaskIds) {
                    ref.update(model.toUpdateMap()).await()
                } else {
                    ref.set(model.toCreateMap(uid)).await()
                }
                syncedCount++
            }

            Result.success(syncedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun pullCloudWorkspace(userId: String): Result<CloudWorkspaceSnapshot> {
        val basePath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
            val userRef = db.collection("users").document(userId)

            val profileSnap = userRef.get().await()
            val profile = if (profileSnap.exists()) {
                profileSnap.toObject(
                    CloudUserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
            } else null

            val goalDocs = userRef.collection("goals").get().await().toObjects(
                CloudGoal::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            val taskDocs = userRef.collection("tasks").get().await().toObjects(
                CloudTask::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )

            Result.success(
                CloudWorkspaceSnapshot(
                    profile = profile,
                    tasks = taskDocs,
                    goals = goalDocs,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, basePath)
            Result.failure(e)
        }
    }
}
