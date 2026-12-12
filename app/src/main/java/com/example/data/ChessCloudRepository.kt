package com.example.data

import android.content.Context
import com.example.R
import com.example.chess.ChessPosition
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import java.security.SecureRandom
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

/**
 * Cloud sync repository backed by the provisioned named Enterprise Firestore database.
 * Strictly mirrors firestore.rules schemas, field limits, and immutability invariants.
 */
class ChessCloudRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("يجب تسجيل الدخول بحساب Google قبل المزامنة السحابية.")
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId"
        emitAll(
            userDoc(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeSavedGames(userId: String): Flow<List<SavedGame>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/saved_games"
        emitAll(
            userDoc(userId).collection("saved_games")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SavedGame::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePuzzleProgress(userId: String): Flow<List<PuzzleProgress>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/puzzle_progress"
        emitAll(
            userDoc(userId).collection("puzzle_progress")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PuzzleProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeBookmarkedOpenings(userId: String): Flow<List<BookmarkedOpening>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/bookmarked_openings"
        emitAll(
            userDoc(userId).collection("bookmarked_openings")
                .snapshots()
                .map { snap ->
                    snap.toObjects(BookmarkedOpening::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(defaultName: String): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val docRef = userDoc(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = defaultName.trim().ifEmpty { "لاعب الشطرنج" }.take(60)
                val payload = mapOf(
                    "displayName" to safeName,
                    "puzzleRating" to 1200L,
                    "puzzlesSolvedCount" to 0L,
                    "puzzleStreak" to 0L,
                    "gamesPlayed" to 0L,
                    "gamesWon" to 0L,
                    "preferredBoardTheme" to "WALNUT",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateBoardTheme(themeId: String): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val validTheme = if (themeId in setOf("WALNUT", "EMERALD", "MIDNIGHT")) themeId else "WALNUT"
            userDoc(uid).update(
                mapOf(
                    "preferredBoardTheme" to validTheme,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordGameOutcome(won: Boolean): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val updates = mutableMapOf<String, Any>(
                "gamesPlayed" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (won) {
                updates["gamesWon"] = FieldValue.increment(1L)
            }
            userDoc(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveGameToCloud(
        title: String,
        whitePlayer: String,
        blackPlayer: String,
        result: String,
        difficultyLevel: Int,
        pgnMoves: List<String>,
        finalFen: String,
        notes: String? = null
    ): Result<String> {
        var path = "users/unknown/saved_games"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection("saved_games")
            val docRef = col.document()
            path = docRef.path

            val safeResult = if (result in setOf("WHITE_WIN", "BLACK_WIN", "DRAW", "IN_PROGRESS")) {
                result
            } else "IN_PROGRESS"

            val rawPayload = mapOf<String, Any?>(
                "title" to title.trim().ifEmpty { "مباراة محفوظة" }.take(120),
                "whitePlayer" to whitePlayer.trim().ifEmpty { "الأبيض" }.take(60),
                "blackPlayer" to blackPlayer.trim().ifEmpty { "الأسود" }.take(60),
                "result" to safeResult,
                "difficultyLevel" to difficultyLevel.coerceIn(1, 6).toLong(),
                "pgnMoves" to pgnMoves.take(300),
                "finalFen" to finalFen.trim().take(120),
                "notes" to notes?.trim()?.take(1000)?.takeIf { it.isNotEmpty() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            @Suppress("UNCHECKED_CAST")
            val payload = rawPayload.filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSavedGame(gameId: String): Result<Unit> {
        var path = "users/unknown/saved_games/$gameId"
        return try {
            val uid = requireUserId()
            require(gameId.isNotBlank()) { "Game ID must not be blank" }
            val docRef = userDoc(uid).collection("saved_games").document(gameId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun recordPuzzleAttempt(
        puzzleId: String,
        solved: Boolean,
        elapsedSeconds: Long,
        newRating: Long,
        newStreak: Long,
        incrementSolvedCount: Boolean
    ): Result<Unit> {
        var path = "users/unknown/puzzle_progress/$puzzleId"
        return try {
            val uid = requireUserId()
            require(puzzleId.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) { "Invalid puzzleId" }
            val puzRef = userDoc(uid).collection("puzzle_progress").document(puzzleId)
            path = puzRef.path
            val existing = puzRef.get().await()
            val safeSeconds = elapsedSeconds.coerceIn(0L, 86400L)

            if (existing.exists()) {
                val prevAttempts = (existing.getLong("attempts") ?: 0L).coerceAtMost(9999L)
                val prevSolved = existing.getBoolean("solved") ?: false
                val prevBest = existing.getLong("bestTimeSeconds") ?: 0L
                val bestTime = when {
                    !solved -> prevBest
                    prevBest == 0L -> safeSeconds
                    else -> minOf(prevBest, safeSeconds)
                }
                puzRef.update(
                    mapOf(
                        "solved" to (prevSolved || solved),
                        "attempts" to (prevAttempts + 1L),
                        "bestTimeSeconds" to bestTime,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                puzRef.set(
                    mapOf(
                        "puzzleId" to puzzleId,
                        "solved" to solved,
                        "attempts" to 1L,
                        "bestTimeSeconds" to if (solved) safeSeconds else 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Update aggregate profile stats
            path = "users/$uid"
            val profileUpdates = mutableMapOf<String, Any>(
                "puzzleRating" to newRating.coerceIn(400L, 3500L),
                "puzzleStreak" to newStreak.coerceIn(0L, 100000L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (incrementSolvedCount) {
                profileUpdates["puzzlesSolvedCount"] = FieldValue.increment(1L)
            }
            userDoc(uid).update(profileUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleBookmarkOpening(
        openingId: String,
        ecoCode: String,
        openingName: String,
        currentlyBookmarked: Boolean,
        personalNote: String? = null
    ): Result<Unit> {
        var path = "users/unknown/bookmarked_openings/$openingId"
        return try {
            val uid = requireUserId()
            require(openingId.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) { "Invalid openingId" }
            val docRef = userDoc(uid).collection("bookmarked_openings").document(openingId)
            path = docRef.path
            if (currentlyBookmarked) {
                docRef.delete().await()
            } else {
                val raw = mapOf<String, Any?>(
                    "ecoCode" to ecoCode.trim().take(10),
                    "openingName" to openingName.trim().take(100),
                    "personalNote" to personalNote?.trim()?.take(500)?.takeIf { it.isNotEmpty() },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                @Suppress("UNCHECKED_CAST")
                val payload = raw.filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOpeningNote(openingId: String, note: String): Result<Unit> {
        var path = "users/unknown/bookmarked_openings/$openingId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("bookmarked_openings").document(openingId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "personalNote" to note.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ==================== REAL-TIME MULTIPLAYER ROOMS ====================

    private fun matchRoomDoc(roomCode: String) = db.collection("match_rooms").document(roomCode)

    private fun generateRandomRoomCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        return buildString(6) {
            repeat(6) {
                append(alphabet[random.nextInt(alphabet.length)])
            }
        }
    }

    fun observeMatchRoom(roomCode: String): Flow<MatchRoom?> = flow {
        val code = roomCode.trim().uppercase()
        require(code.matches(ROOM_CODE_REGEX)) { "Invalid room code" }
        val path = "match_rooms/$code"
        emitAll(
            matchRoomDoc(code)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(MatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser != null) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createMatchRoom(hostDisplayName: String): Result<String> {
        var path = "match_rooms/new"
        return try {
            val uid = requireUserId()
            val safeName = hostDisplayName.trim().ifEmpty { "لاعب الشطرنج" }.take(60)
            var chosenCode: String? = null

            repeat(5) {
                val candidate = generateRandomRoomCode()
                val snap = matchRoomDoc(candidate).get().await()
                if (!snap.exists()) {
                    chosenCode = candidate
                    return@repeat
                }
            }
            val code = chosenCode ?: throw IllegalStateException("تعذّر توليد كود غرفة فريد، حاول مجدداً.")
            val docRef = matchRoomDoc(code)
            path = docRef.path

            val payload = mapOf(
                "roomCode" to code,
                "hostUid" to uid,
                "hostName" to safeName,
                "status" to "WAITING",
                "currentFen" to ChessPosition.initial().toFen(),
                "pgnMoves" to emptyList<String>(),
                "uciMoves" to emptyList<String>(),
                "turnColor" to "WHITE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinMatchRoom(rawCode: String, guestDisplayName: String): Result<String> {
        val code = rawCode.trim().uppercase()
        val path = "match_rooms/$code"
        return try {
            val uid = requireUserId()
            if (!code.matches(ROOM_CODE_REGEX)) {
                return Result.failure(IllegalArgumentException("أدخل كود غرفة صحيح مكوّن من 6 أحرف أو أرقام."))
            }
            val docRef = matchRoomDoc(code)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("الغرفة ($code) غير موجودة، تحقق من الكود."))
            }
            val hostUid = snap.getString("hostUid")
            val existingGuestUid = snap.getString("guestUid")
            val status = snap.getString("status") ?: "ABANDONED"

            // Already a participant — allow rejoining seamlessly
            if (hostUid == uid || existingGuestUid == uid) {
                return Result.success(code)
            }
            if (status != "WAITING") {
                return Result.failure(IllegalStateException("هذه الغرفة ممتلئة أو انتهت مباراتها بالفعل."))
            }

            val safeName = guestDisplayName.trim().ifEmpty { "صديق الشطرنج" }.take(60)
            docRef.update(
                mapOf(
                    "guestUid" to uid,
                    "guestName" to safeName,
                    "status" to "PLAYING",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitMatchRoomMove(
        roomCode: String,
        nextFen: String,
        nextPgnMoves: List<String>,
        nextUciMoves: List<String>,
        lastMoveUci: String,
        nextTurnColor: String,
        nextStatus: String,
        winnerUid: String?
    ): Result<Unit> {
        val code = roomCode.trim().uppercase()
        val path = "match_rooms/$code"
        return try {
            requireUserId()
            val raw = mapOf<String, Any?>(
                "currentFen" to nextFen.trim().take(120),
                "pgnMoves" to nextPgnMoves.take(300),
                "uciMoves" to nextUciMoves.take(300),
                "lastMoveUci" to lastMoveUci.take(5),
                "turnColor" to nextTurnColor,
                "status" to nextStatus,
                "winnerUid" to winnerUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            @Suppress("UNCHECKED_CAST")
            val payload = raw.filterValues { it != null } as Map<String, Any>
            matchRoomDoc(code).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun resignOrCloseMatchRoom(room: MatchRoom): Result<Unit> {
        val code = room.roomCode.trim().uppercase()
        val path = "match_rooms/$code"
        return try {
            val uid = requireUserId()
            val docRef = matchRoomDoc(code)
            if (room.status == "WAITING" && room.hostUid == uid) {
                docRef.delete().await()
            } else if (room.status == "PLAYING") {
                val isHost = room.hostUid == uid
                val nextStatus = if (isHost) "BLACK_WIN" else "WHITE_WIN"
                val winner = if (isHost) room.guestUid else room.hostUid
                val raw = mapOf<String, Any?>(
                    "status" to nextStatus,
                    "winnerUid" to winner,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                @Suppress("UNCHECKED_CAST")
                val payload = raw.filterValues { it != null } as Map<String, Any>
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    companion object {
        private val ROOM_CODE_REGEX = Regex("^[A-Z2-9]{6}$")
    }
}
