package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.ContentPost
import com.example.data.model.Experiment
import com.example.data.model.GrowthPlan
import com.example.data.model.PlanType
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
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

class MusicMatchRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Требуется вход через Google для доступа к облачному хранилищу.")
    }

    fun observeExperiments(userId: String): Flow<List<Experiment>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Несоответствие пользователя сессии." }
        val path = "users/$uid/experiments"
        emitAll(
            db.collection("users").document(uid).collection("experiments")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Experiment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePosts(userId: String): Flow<List<ContentPost>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Несоответствие пользователя сессии." }
        val path = "users/$uid/posts"
        emitAll(
            db.collection("users").document(uid).collection("posts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ContentPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePlans(userId: String): Flow<List<GrowthPlan>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Несоответствие пользователя сессии." }
        val path = "users/$uid/plans"
        emitAll(
            db.collection("users").document(uid).collection("plans")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GrowthPlan::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveExperiment(experiment: Experiment): Result<Unit> {
        val isUpdate = experiment.id.isNotBlank()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/experiments"
        return try {
            val uid = requireUserId()
            val cleanCode = experiment.code.trim().take(20).ifBlank { "#001" }
            val cleanTitle = experiment.title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Введите название эксперимента" }

            val collection = db.collection("users").document(uid).collection("experiments")
            val docRef = if (isUpdate) collection.document(experiment.id) else collection.document()
            docPath = docRef.path

            val baseFields = mutableMapOf<String, Any>(
                "code" to cleanCode,
                "title" to cleanTitle,
                "rubric" to experiment.rubricEnum.name,
                "platform" to experiment.platformEnum.name,
                "spotifyTasteMatch" to experiment.spotifyTasteMatch.coerceIn(0, 100),
                "genreSimilarity" to experiment.genreSimilarity.coerceIn(0, 100),
                "artistOverlap" to experiment.artistOverlap.coerceIn(0, 100),
                "listeningMood" to experiment.listeningMood.coerceIn(0, 100),
                "newMusicAffinity" to experiment.newMusicAffinity.coerceIn(0, 100),
                "eraPreference" to experiment.eraPreference.coerceIn(0, 100),
                "tempoPreference" to experiment.tempoPreference.coerceIn(0, 100),
                "discoveryBehavior" to experiment.discoveryBehavior.coerceIn(0, 100),
                "computedMatchScore" to experiment.computedMatchScore.coerceIn(0, 100),
                "sharedArtistsCount" to experiment.sharedArtistsCount.coerceIn(0, 500),
                "unexpectedMatch" to experiment.unexpectedMatch.trim().take(160),
                "recommendedTrack" to experiment.recommendedTrack.trim().take(160),
                "notes" to experiment.notes.trim().take(1000),
                "views" to experiment.views.coerceIn(0L, 100_000_000L),
                "likes" to experiment.likes.coerceIn(0L, 10_000_000L),
                "comments" to experiment.comments.coerceIn(0L, 1_000_000L),
                "participants" to experiment.participants.coerceIn(0L, 1_000_000L),
                "blendsCompleted" to experiment.blendsCompleted.coerceIn(0L, 1_000_000L),
                "shares" to experiment.shares.coerceIn(0L, 1_000_000L),
                "newFollowers" to experiment.newFollowers.coerceIn(0L, 1_000_000L),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (isUpdate) {
                docRef.update(baseFields).await()
            } else {
                baseFields["userId"] = uid
                baseFields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(baseFields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (isUpdate) OperationType.UPDATE else OperationType.CREATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun deleteExperiment(experimentId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/experiments/$experimentId"
        return try {
            val uid = requireUserId()
            require(experimentId.isNotBlank()) { "Некорректный ID эксперимента" }
            val docRef = db.collection("users").document(uid).collection("experiments").document(experimentId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun savePost(post: ContentPost): Result<Unit> {
        val isUpdate = post.id.isNotBlank()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/posts"
        return try {
            val uid = requireUserId()
            val cleanTitle = post.title.trim().take(140)
            val cleanBody = post.body.trim().take(4000)
            require(cleanTitle.isNotEmpty()) { "Введите заголовок поста" }
            require(cleanBody.isNotEmpty()) { "Введите текст поста" }

            val platformName = if (post.platformEnum.name == "OFFLINE") "THREADS" else post.platformEnum.name
            val collection = db.collection("users").document(uid).collection("posts")
            val docRef = if (isUpdate) collection.document(post.id) else collection.document()
            docPath = docRef.path

            val fields = mutableMapOf<String, Any>(
                "title" to cleanTitle,
                "body" to cleanBody,
                "rubric" to post.rubricEnum.name,
                "platform" to platformName,
                "status" to post.statusEnum.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (isUpdate) {
                docRef.update(fields).await()
            } else {
                fields["userId"] = uid
                fields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(fields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (isUpdate) OperationType.UPDATE else OperationType.CREATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/posts/$postId"
        return try {
            val uid = requireUserId()
            require(postId.isNotBlank()) { "Некорректный ID поста" }
            val docRef = db.collection("users").document(uid).collection("posts").document(postId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveGrowthPlan(
        planId: String,
        planType: PlanType,
        completedKeys: List<String>,
        targetRevenueKzt: Long,
        activeStage: Int,
        alreadyExists: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/plans/$planId"
        return try {
            val uid = requireUserId()
            require(planId.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) { "Недопустимый ID плана" }
            val safeKeys = completedKeys.map { it.trim().take(64) }.filter { it.isNotEmpty() }.distinct().take(30)
            val docRef = db.collection("users").document(uid).collection("plans").document(planId)
            docPath = docRef.path

            val updatePayload = mapOf(
                "completedKeys" to safeKeys,
                "targetRevenueKzt" to targetRevenueKzt.coerceIn(0L, 1_000_000_000L),
                "activeStage" to activeStage.coerceIn(1, 3),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (alreadyExists) {
                docRef.update(updatePayload).await()
            } else {
                val createPayload = updatePayload + mapOf(
                    "userId" to uid,
                    "planType" to planType.name,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (alreadyExists) OperationType.UPDATE else OperationType.CREATE,
                docPath
            )
            Result.failure(e)
        }
    }
}
