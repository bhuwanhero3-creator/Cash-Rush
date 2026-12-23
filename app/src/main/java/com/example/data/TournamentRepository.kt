package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class TournamentRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in to continue.")

    private fun currentUserEmail(): String = auth.currentUser?.email.orEmpty()

    private fun currentUserPhone(): String = auth.currentUser?.phoneNumber.orEmpty()

    private fun currentUserDisplayName(): String =
        auth.currentUser?.displayName?.trim().takeIf { !it.isNullOrBlank() }?.take(60)
            ?: currentUserEmail().substringBefore("@").take(60).ifBlank {
                currentUserPhone().take(20).ifBlank { "Player" }
            }

    // --- ADMIN ACCESS CHECK ---

    suspend fun checkIsAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        if (user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified) {
            return true
        }
        return try {
            val snap = db.collection("admins").document(user.uid).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    // --- USER PROFILE ---

    suspend fun ensureUserProfile(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid)
        val pendingName = PendingAuthProfile.displayName
        val pendingPhone = PendingAuthProfile.phoneE164
        val pendingEsewa = PendingAuthProfile.esewaDigits
        return try {
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to pendingName.ifBlank { currentUserDisplayName() }.take(60),
                    "email" to currentUserEmail().take(120),
                    "phoneNumber" to currentUserPhone().ifBlank { pendingPhone }.take(20),
                    "freeFireName" to "",
                    "freeFireUid" to "",
                    "esewaId" to pendingEsewa.take(20),
                    "depositBalance" to 0L,
                    "winningBalance" to 0L,
                    "matchesPlayed" to 0L,
                    "totalWins" to 0L,
                    "totalKills" to 0L,
                    "banned" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>()
                val existingPhone = snap.getString("phoneNumber").orEmpty()
                val existingEsewa = snap.getString("esewaId").orEmpty()
                if (existingPhone.isBlank() && pendingPhone.isNotBlank()) {
                    updates["phoneNumber"] = pendingPhone.take(20)
                }
                if (existingEsewa.isBlank() && pendingEsewa.isNotBlank()) {
                    updates["esewaId"] = pendingEsewa.take(20)
                }
                if (updates.isNotEmpty()) {
                    updates["updatedAt"] = FieldValue.serverTimestamp()
                    docRef.update(updates).await()
                }
            }
            PendingAuthProfile.clear()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    suspend fun updatePlayerProfile(
        displayName: String,
        freeFireName: String,
        freeFireUid: String,
        esewaId: String
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(60)
            val cleanIgn = freeFireName.trim().take(40)
            val cleanFfUid = freeFireUid.trim().take(24)
            val cleanEsewa = esewaId.trim().take(20)
            require(cleanName.isNotEmpty()) { "Display name cannot be empty." }
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "displayName" to cleanName,
                    "freeFireName" to cleanIgn,
                    "freeFireUid" to cleanFfUid,
                    "esewaId" to cleanEsewa,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- APP SETTINGS (WHATSAPP & ESEWA CONFIG) ---

    fun observeAppSettings(): Flow<AppSettings> = flow {
        val uid = requireUserId()
        val path = "app_settings/config"
        emitAll(
            db.collection("app_settings").document("config")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: AppSettings()
                    } else {
                        AppSettings()
                    }
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    suspend fun saveAppSettings(settings: AppSettings): Result<Unit> {
        val docRef = db.collection("app_settings").document("config")
        return try {
            requireUserId()
            val whatsapp = settings.supportWhatsapp.trim().filter { it.isDigit() || it == '+' }.take(20)
            val esewaNum = settings.esewaMerchantNumber.trim().filter { it.isDigit() }.take(20)
            require(whatsapp.length >= 7) { "Enter a valid WhatsApp support number (7–20 digits)." }
            require(esewaNum.length >= 7) { "Enter a valid eSewa merchant number (7–20 digits)." }
            require(settings.esewaMerchantName.trim().isNotEmpty()) { "Merchant name is required." }
            require(settings.esewaMerchantCode.trim().isNotEmpty()) { "Merchant code is required." }

            val payload = mapOf(
                "supportWhatsapp" to whatsapp,
                "supportEmail" to settings.supportEmail.trim().take(120),
                "supportHours" to settings.supportHours.trim().take(80),
                "esewaMerchantNumber" to esewaNum,
                "esewaMerchantName" to settings.esewaMerchantName.trim().take(60),
                "esewaMerchantCode" to settings.esewaMerchantCode.trim().take(40),
                "esewaEnvironment" to settings.esewaEnvEnum.name,
                "esewaQrBase64" to settings.esewaQrBase64.take(400_000),
                "globalGameRules" to settings.globalGameRules.trim().take(1500),
                "minDeposit" to settings.minDeposit.coerceIn(10L, 50000L),
                "minWithdraw" to settings.minWithdraw.coerceIn(10L, 50000L),
                "announcementBanner" to settings.announcementBanner.trim().take(200),
                "maintenanceMode" to settings.maintenanceMode,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    // --- TOURNAMENTS ---

    fun observeTournaments(): Flow<List<Tournament>> = flow {
        val uid = requireUserId()
        val path = "tournaments"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Tournament::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.matchTimeMillis }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeJoinedMatches(userId: String): Flow<List<JoinedMatch>> = flow {
        val path = "users/$userId/joined_matches"
        emitAll(
            db.collection("users").document(userId).collection("joined_matches")
                .snapshots()
                .map { snap ->
                    snap.toObjects(JoinedMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun getRoomSecret(tournamentId: String): Result<RoomSecret?> {
        val path = "tournaments/$tournamentId/secrets/room"
        return try {
            requireUserId()
            val snap = db.collection("tournaments").document(tournamentId)
                .collection("secrets").document("room")
                .get()
                .await()
            if (!snap.exists()) Result.success(null)
            else Result.success(snap.toObject(RoomSecret::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun joinTournament(
        tournamentId: String,
        freeFireName: String,
        freeFireUid: String
    ): Result<Long> {
        val path = "tournaments/$tournamentId"
        return try {
            val uid = requireUserId()
            val cleanIgn = freeFireName.trim()
            val cleanFfUid = freeFireUid.trim()
            require(cleanIgn.length in 2..40) { "Enter your Free Fire IGN (2–40 chars)." }
            require(cleanFfUid.length in 4..24) { "Enter a valid Free Fire UID (4–24 digits)." }

            val tournamentRef = db.collection("tournaments").document(tournamentId)
            val userRef = db.collection("users").document(uid)
            val participantRef = tournamentRef.collection("participants").document(uid)
            val joinedMatchRef = userRef.collection("joined_matches").document(tournamentId)
            val txRef = db.collection("wallet_transactions").document()

            val assignedSlot = db.runTransaction { tx ->
                // 1. All reads first
                val tSnap = tx.get(tournamentRef)
                val uSnap = tx.get(userRef)
                val pSnap = tx.get(participantRef)

                if (!tSnap.exists()) throw IllegalStateException("Tournament room not found.")
                if (!uSnap.exists()) throw IllegalStateException("Player profile missing. Please refresh.")
                if (pSnap.exists()) throw IllegalStateException("You have already joined this room.")

                val status = tSnap.getString("status") ?: "OPEN"
                if (status != "OPEN") throw IllegalStateException("Registration is closed for this room.")

                val banned = uSnap.getBoolean("banned") ?: false
                if (banned) throw IllegalStateException("Your account is restricted. Contact support.")

                val maxSlots = tSnap.getLong("maxSlots") ?: 0L
                val filledSlots = tSnap.getLong("filledSlots") ?: 0L
                if (filledSlots >= maxSlots) throw IllegalStateException("This tournament room is already full.")

                val entryFee = tSnap.getLong("entryFee") ?: 0L
                val depositBal = uSnap.getLong("depositBalance") ?: 0L
                val winningBal = uSnap.getLong("winningBalance") ?: 0L
                val totalBal = depositBal + winningBal
                if (totalBal < entryFee) {
                    throw IllegalStateException("Insufficient balance (need Rs. $entryFee). Deposit via eSewa first.")
                }

                val fromDeposit = minOf(depositBal, entryFee)
                val fromWinning = entryFee - fromDeposit
                val newDeposit = depositBal - fromDeposit
                val newWinning = winningBal - fromWinning
                val newSlot = filledSlots + 1L
                val matchesPlayed = uSnap.getLong("matchesPlayed") ?: 0L

                val title = tSnap.getString("title").orEmpty().take(80)
                val mode = tSnap.getString("mode") ?: TournamentMode.FULL_MAP.name
                val mapName = tSnap.getString("mapName").orEmpty().take(40)
                val matchTimeLabel = tSnap.getString("matchTimeLabel").orEmpty().take(60)
                val displayName = uSnap.getString("displayName").orEmpty().take(60)

                // 2. All writes after reads
                tx.set(
                    participantRef,
                    mapOf(
                        "userId" to uid,
                        "tournamentId" to tournamentId,
                        "freeFireName" to cleanIgn,
                        "freeFireUid" to cleanFfUid,
                        "slotNumber" to newSlot,
                        "entryFeePaid" to entryFee,
                        "kills" to 0L,
                        "placement" to 0L,
                        "prizeWon" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    joinedMatchRef,
                    mapOf(
                        "userId" to uid,
                        "tournamentId" to tournamentId,
                        "tournamentTitle" to title,
                        "mode" to mode,
                        "mapName" to mapName,
                        "matchTimeLabel" to matchTimeLabel,
                        "entryFeePaid" to entryFee,
                        "freeFireName" to cleanIgn,
                        "freeFireUid" to cleanFfUid,
                        "slotNumber" to newSlot,
                        "kills" to 0L,
                        "prizeWon" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.update(
                    tournamentRef,
                    mapOf(
                        "filledSlots" to newSlot,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.update(
                    userRef,
                    mapOf(
                        "depositBalance" to newDeposit,
                        "winningBalance" to newWinning,
                        "matchesPlayed" to (matchesPlayed + 1L),
                        "lastActionTournamentId" to tournamentId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (entryFee > 0L) {
                    tx.set(
                        txRef,
                        mapOf(
                            "userId" to uid,
                            "userDisplayName" to displayName,
                            "type" to TxType.ENTRY_FEE.name,
                            "status" to TxStatus.APPROVED.name,
                            "amount" to entryFee,
                            "esewaId" to "",
                            "referenceCode" to "",
                            "tournamentId" to tournamentId,
                            "note" to "Joined $title (Slot #$newSlot)".take(240),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                newSlot
            }.await()

            Result.success(assignedSlot)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- WALLET TRANSACTIONS (PLAYER) ---

    fun observeUserTransactions(userId: String): Flow<List<WalletTransaction>> = flow {
        val path = "wallet_transactions"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun submitDepositRequest(
        amount: Long,
        esewaSenderId: String,
        referenceCode: String,
        minDeposit: Long
    ): Result<Unit> {
        val docRef = db.collection("wallet_transactions").document()
        return try {
            val uid = requireUserId()
            val cleanEsewa = esewaSenderId.trim().filter { it.isDigit() }
            val cleanRef = referenceCode.trim().take(80)
            require(amount >= maxOf(10L, minDeposit)) { "Minimum deposit is Rs. $minDeposit." }
            require(amount <= 100000L) { "Maximum single deposit is Rs. 100,000." }
            require(cleanEsewa.length in 7..20) { "Enter a valid eSewa mobile number (7–20 digits)." }
            require(cleanRef.length >= 4) { "Enter your eSewa Transaction / Reference Code." }

            docRef.set(
                mapOf(
                    "userId" to uid,
                    "userDisplayName" to currentUserDisplayName(),
                    "type" to TxType.DEPOSIT.name,
                    "status" to TxStatus.PENDING.name,
                    "amount" to amount,
                    "esewaId" to cleanEsewa,
                    "referenceCode" to cleanRef,
                    "tournamentId" to "",
                    "note" to "eSewa deposit awaiting verification",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun submitWithdrawRequest(
        amount: Long,
        esewaReceiverId: String,
        availableWinningBalance: Long,
        minWithdraw: Long
    ): Result<Unit> {
        val docRef = db.collection("wallet_transactions").document()
        return try {
            val uid = requireUserId()
            val cleanEsewa = esewaReceiverId.trim().filter { it.isDigit() }
            require(amount >= maxOf(10L, minWithdraw)) { "Minimum withdrawal is Rs. $minWithdraw." }
            require(amount <= availableWinningBalance) {
                "Insufficient winning balance (Rs. $availableWinningBalance available)."
            }
            require(cleanEsewa.length in 7..20) { "Enter a valid eSewa mobile number (7–20 digits)." }

            docRef.set(
                mapOf(
                    "userId" to uid,
                    "userDisplayName" to currentUserDisplayName(),
                    "type" to TxType.WITHDRAW.name,
                    "status" to TxStatus.PENDING.name,
                    "amount" to amount,
                    "esewaId" to cleanEsewa,
                    "referenceCode" to "",
                    "tournamentId" to "",
                    "note" to "eSewa payout request submitted",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- ADMIN STREAMS ---

    fun observeAllTransactionsAdmin(): Flow<List<WalletTransaction>> = flow {
        val uid = requireUserId()
        val path = "wallet_transactions"
        emitAll(
            db.collection(path)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAllUsersAdmin(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val path = "users"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.totalBalance }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeParticipantsAdmin(tournamentId: String): Flow<List<Participant>> = flow {
        val uid = requireUserId()
        val path = "tournaments/$tournamentId/participants"
        emitAll(
            db.collection("tournaments").document(tournamentId).collection("participants")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Participant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.slotNumber }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    // --- ADMIN TOURNAMENT MANAGEMENT ---

    suspend fun saveTournamentAdmin(tournament: Tournament, existingId: String?): Result<String> {
        val col = db.collection("tournaments")
        val docRef = if (existingId.isNullOrBlank()) col.document() else col.document(existingId)
        return try {
            val uid = requireUserId()
            val cleanTitle = tournament.title.trim().take(80)
            val cleanMap = tournament.mapName.trim().take(40)
            val cleanTime = tournament.matchTimeLabel.trim().take(60)
            require(cleanTitle.length >= 3) { "Title must be at least 3 characters." }
            require(cleanMap.length >= 2) { "Map name is required." }
            require(cleanTime.isNotEmpty()) { "Match time label is required." }
            require(tournament.maxSlots in 2L..100L) { "Max slots must be between 2 and 100." }

            if (existingId.isNullOrBlank()) {
                docRef.set(
                    mapOf(
                        "title" to cleanTitle,
                        "mode" to tournament.modeEnum.name,
                        "mapName" to cleanMap,
                        "teamType" to tournament.teamTypeEnum.name,
                        "entryFee" to tournament.entryFee.coerceIn(0L, 100000L),
                        "prizePool" to tournament.prizePool.coerceIn(0L, 1000000L),
                        "perKillPrize" to tournament.perKillPrize.coerceIn(0L, 100000L),
                        "maxSlots" to tournament.maxSlots,
                        "filledSlots" to 0L,
                        "status" to TournamentStatus.OPEN.name,
                        "matchTimeLabel" to cleanTime,
                        "matchTimeMillis" to tournament.matchTimeMillis.coerceAtLeast(0L),
                        "rulesText" to tournament.rulesText.trim().take(1000),
                        "roomReleased" to false,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "mode" to tournament.modeEnum.name,
                        "mapName" to cleanMap,
                        "teamType" to tournament.teamTypeEnum.name,
                        "entryFee" to tournament.entryFee.coerceIn(0L, 100000L),
                        "prizePool" to tournament.prizePool.coerceIn(0L, 1000000L),
                        "perKillPrize" to tournament.perKillPrize.coerceIn(0L, 100000L),
                        "maxSlots" to tournament.maxSlots.coerceAtLeast(tournament.filledSlots),
                        "status" to tournament.statusEnum.name,
                        "matchTimeLabel" to cleanTime,
                        "matchTimeMillis" to tournament.matchTimeMillis.coerceAtLeast(0L),
                        "rulesText" to tournament.rulesText.trim().take(1000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateTournamentStatusAdmin(tournamentId: String, status: TournamentStatus): Result<Unit> {
        val docRef = db.collection("tournaments").document(tournamentId)
        return try {
            requireUserId()
            docRef.update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun releaseRoomCredentialsAdmin(
        tournamentId: String,
        roomId: String,
        roomPassword: String,
        note: String
    ): Result<Unit> {
        val secretRef = db.collection("tournaments").document(tournamentId).collection("secrets").document("room")
        val tournamentRef = db.collection("tournaments").document(tournamentId)
        return try {
            requireUserId()
            val cleanRoomId = roomId.trim().take(40)
            val cleanPass = roomPassword.trim().take(40)
            require(cleanRoomId.isNotEmpty()) { "Room ID is required." }
            require(cleanPass.isNotEmpty()) { "Room password is required." }

            val batch = db.batch()
            batch.set(
                secretRef,
                mapOf(
                    "roomId" to cleanRoomId,
                    "roomPassword" to cleanPass,
                    "note" to note.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                tournamentRef,
                mapOf(
                    "roomReleased" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, secretRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteTournamentAdmin(tournamentId: String): Result<Unit> {
        val docRef = db.collection("tournaments").document(tournamentId)
        return try {
            requireUserId()
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // --- ADMIN WALLET APPROVALS & PRIZES ---

    suspend fun processTransactionAdmin(
        txId: String,
        approve: Boolean,
        adminNote: String
    ): Result<Unit> {
        val txRef = db.collection("wallet_transactions").document(txId)
        return try {
            requireUserId()
            val cleanNote = adminNote.trim().take(240)

            db.runTransaction { tx ->
                val txSnap = tx.get(txRef)
                if (!txSnap.exists()) throw IllegalStateException("Transaction not found.")
                val currentStatus = txSnap.getString("status") ?: "PENDING"
                if (currentStatus != TxStatus.PENDING.name) {
                    throw IllegalStateException("Request already $currentStatus.")
                }

                val targetUid = txSnap.getString("userId")
                    ?: throw IllegalStateException("User ID missing on transaction.")
                val amount = txSnap.getLong("amount") ?: 0L
                val type = txSnap.getString("type") ?: TxType.DEPOSIT.name
                val userRef = db.collection("users").document(targetUid)
                val userSnap = tx.get(userRef)

                if (!userSnap.exists()) throw IllegalStateException("Target player profile not found.")

                if (approve) {
                    if (type == TxType.DEPOSIT.name) {
                        val dep = userSnap.getLong("depositBalance") ?: 0L
                        tx.update(
                            userRef,
                            mapOf(
                                "depositBalance" to (dep + amount),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else if (type == TxType.WITHDRAW.name) {
                        val win = userSnap.getLong("winningBalance") ?: 0L
                        if (win < amount) {
                            throw IllegalStateException("Player winning balance (Rs. $win) is less than Rs. $amount.")
                        }
                        tx.update(
                            userRef,
                            mapOf(
                                "winningBalance" to (win - amount),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    tx.update(
                        txRef,
                        mapOf(
                            "status" to TxStatus.APPROVED.name,
                            "note" to cleanNote.ifBlank { "Approved by Admin" },
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.update(
                        txRef,
                        mapOf(
                            "status" to TxStatus.REJECTED.name,
                            "note" to cleanNote.ifBlank { "Rejected by Admin" },
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, txRef.path)
            Result.failure(e)
        }
    }

    suspend fun adjustUserWalletAdmin(
        targetUserId: String,
        targetDisplayName: String,
        isDepositWallet: Boolean,
        isCredit: Boolean,
        amount: Long,
        reason: String
    ): Result<Unit> {
        val userRef = db.collection("users").document(targetUserId)
        val txRef = db.collection("wallet_transactions").document()
        return try {
            requireUserId()
            require(amount > 0L) { "Amount must be greater than Rs. 0." }
            val cleanNote = reason.trim().take(240).ifBlank {
                if (isCredit) "Admin wallet credit" else "Admin wallet deduction"
            }

            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                if (!snap.exists()) throw IllegalStateException("Player not found.")

                val field = if (isDepositWallet) "depositBalance" else "winningBalance"
                val current = snap.getLong(field) ?: 0L
                val updated = if (isCredit) current + amount else current - amount
                if (updated < 0L) {
                    throw IllegalStateException("Cannot deduct Rs. $amount (current balance is Rs. $current).")
                }

                tx.update(
                    userRef,
                    mapOf(
                        field to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to targetUserId,
                        "userDisplayName" to targetDisplayName.take(60),
                        "type" to if (isCredit) TxType.ADMIN_CREDIT.name else TxType.ADMIN_DEBIT.name,
                        "status" to TxStatus.APPROVED.name,
                        "amount" to amount,
                        "esewaId" to "",
                        "referenceCode" to "",
                        "tournamentId" to "",
                        "note" to cleanNote,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleUserBanAdmin(targetUserId: String, banned: Boolean): Result<Unit> {
        val userRef = db.collection("users").document(targetUserId)
        return try {
            requireUserId()
            userRef.update(
                mapOf(
                    "banned" to banned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun awardParticipantResultAdmin(
        tournamentId: String,
        tournamentTitle: String,
        participantUid: String,
        participantIgn: String,
        kills: Long,
        placement: Long,
        prizeAmount: Long,
        isWinner: Boolean
    ): Result<Unit> {
        val pRef = db.collection("tournaments").document(tournamentId).collection("participants").document(participantUid)
        val joinedRef = db.collection("users").document(participantUid).collection("joined_matches").document(tournamentId)
        val userRef = db.collection("users").document(participantUid)
        val txRef = db.collection("wallet_transactions").document()
        return try {
            requireUserId()
            require(kills >= 0L && placement >= 0L && prizeAmount >= 0L) { "Invalid stats or prize value." }

            db.runTransaction { tx ->
                val pSnap = tx.get(pRef)
                val uSnap = tx.get(userRef)
                val jSnap = tx.get(joinedRef)
                if (!pSnap.exists() || !uSnap.exists()) throw IllegalStateException("Participant record missing.")

                val prevKills = pSnap.getLong("kills") ?: 0L
                val prevPrize = pSnap.getLong("prizeWon") ?: 0L
                val killDelta = kills - prevKills
                val prizeDelta = prizeAmount - prevPrize

                val currentWinBal = uSnap.getLong("winningBalance") ?: 0L
                val currentKills = uSnap.getLong("totalKills") ?: 0L
                val currentWins = uSnap.getLong("totalWins") ?: 0L

                val updatedWinBal = (currentWinBal + prizeDelta).coerceAtLeast(0L)
                val updatedKills = (currentKills + killDelta).coerceAtLeast(0L)
                val updatedWins = if (isWinner) currentWins + 1L else currentWins

                tx.update(
                    pRef,
                    mapOf(
                        "kills" to kills,
                        "placement" to placement,
                        "prizeWon" to prizeAmount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (jSnap.exists()) {
                    tx.update(
                        joinedRef,
                        mapOf(
                            "kills" to kills,
                            "prizeWon" to prizeAmount,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                tx.update(
                    userRef,
                    mapOf(
                        "winningBalance" to updatedWinBal,
                        "totalKills" to updatedKills,
                        "totalWins" to updatedWins,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (prizeDelta > 0L) {
                    tx.set(
                        txRef,
                        mapOf(
                            "userId" to participantUid,
                            "userDisplayName" to participantIgn.take(60),
                            "type" to TxType.PRIZE.name,
                            "status" to TxStatus.APPROVED.name,
                            "amount" to prizeDelta,
                            "esewaId" to "",
                            "referenceCode" to "",
                            "tournamentId" to tournamentId,
                            "note" to "Prize for $tournamentTitle ($kills kills)".take(240),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, pRef.path)
            Result.failure(e)
        }
    }

    private fun logStreamError(
        error: Throwable,
        op: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
