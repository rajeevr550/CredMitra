package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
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
import java.util.Locale
import kotlin.random.Random

class CredMitraRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access CredMitra.")

    private fun logFlowError(error: Throwable, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: (error as? Exception)
        if (root != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(root, OperationType.LIST, path)
        }
    }

    fun observeProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logFlowError(error, path, uid)
                    throw error
                }
        )
    }

    fun observeAccounts(): Flow<List<CreditAccount>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/accounts"
        emitAll(
            db.collection("users").document(uid).collection("accounts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CreditAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logFlowError(error, path, uid)
                    throw error
                }
        )
    }

    fun observeDisputes(): Flow<List<DisputeCase>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/disputes"
        emitAll(
            db.collection("users").document(uid).collection("disputes")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DisputeCase::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logFlowError(error, path, uid)
                    throw error
                }
        )
    }

    fun observeScoreHistory(): Flow<List<ScoreSnapshot>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/scoreHistory"
        emitAll(
            db.collection("users").document(uid).collection("scoreHistory")
                .orderBy("recordedAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ScoreSnapshot::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logFlowError(error, path, uid)
                    throw error
                }
        )
    }

    fun observeChatMessages(): Flow<List<AdvisorMessage>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/chatMessages"
        emitAll(
            db.collection("users").document(uid).collection("chatMessages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdvisorMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logFlowError(error, path, uid)
                    throw error
                }
        )
    }

    suspend fun ensureProfile(displayNameFallback: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = displayNameFallback.trim().take(80).ifBlank { "CredMitra User" }
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "panMasked" to "XXXXX4821X",
                    "preferredLanguage" to AppLanguage.HINGLISH.name,
                    "targetScore" to 780L,
                    "sampleSeeded" to false,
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

    suspend fun updateProfile(
        displayName: String,
        panMasked: String,
        preferredLanguage: AppLanguage,
        targetScore: Int
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val safeName = displayName.trim().take(80).ifBlank { "CredMitra User" }
            val safePan = panMasked.trim().uppercase(Locale.ROOT).take(16)
            val safeTarget = targetScore.coerceIn(300, 900).toLong()
            docRef.update(
                mapOf(
                    "displayName" to safeName,
                    "panMasked" to safePan,
                    "preferredLanguage" to preferredLanguage.name,
                    "targetScore" to safeTarget,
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

    suspend fun saveAccount(account: CreditAccount, existingId: String? = null): Result<Unit> {
        var path = "users/accounts"
        return try {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("accounts")
            val docRef = if (existingId.isNullOrBlank()) col.document() else col.document(existingId)
            path = docRef.path
            val safeLender = account.lenderName.trim().take(80)
            require(safeLender.isNotEmpty()) { "Lender name is required." }

            if (existingId.isNullOrBlank()) {
                val payload = mapOf(
                    "userId" to uid,
                    "lenderName" to safeLender,
                    "accountMask" to account.accountMask.trim().take(24),
                    "accountType" to AccountType.safeValueOf(account.accountType).name,
                    "status" to AccountStatus.safeValueOf(account.status).name,
                    "reportedStatus" to AccountStatus.safeValueOf(account.reportedStatus).name,
                    "balance" to account.balance.coerceIn(0L, 100_000_000L),
                    "creditLimit" to account.creditLimit.coerceIn(0L, 100_000_000L),
                    "emiAmount" to account.emiAmount.coerceIn(0L, 10_000_000L),
                    "dueDayOfMonth" to account.dueDayOfMonth.coerceIn(1L, 31L),
                    "openedYear" to account.openedYear.coerceIn(1990L, 2030L),
                    "onTimePayments" to account.onTimePayments.coerceIn(0L, 600L),
                    "missedPayments" to account.missedPayments.coerceIn(0L, 200L),
                    "paidThisMonth" to account.paidThisMonth,
                    "hasErrorFlag" to account.hasErrorFlag,
                    "errorNote" to account.errorNote.trim().take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "lenderName" to safeLender,
                        "accountMask" to account.accountMask.trim().take(24),
                        "accountType" to AccountType.safeValueOf(account.accountType).name,
                        "status" to AccountStatus.safeValueOf(account.status).name,
                        "reportedStatus" to AccountStatus.safeValueOf(account.reportedStatus).name,
                        "balance" to account.balance.coerceIn(0L, 100_000_000L),
                        "creditLimit" to account.creditLimit.coerceIn(0L, 100_000_000L),
                        "emiAmount" to account.emiAmount.coerceIn(0L, 10_000_000L),
                        "dueDayOfMonth" to account.dueDayOfMonth.coerceIn(1L, 31L),
                        "openedYear" to account.openedYear.coerceIn(1990L, 2030L),
                        "onTimePayments" to account.onTimePayments.coerceIn(0L, 600L),
                        "missedPayments" to account.missedPayments.coerceIn(0L, 200L),
                        "paidThisMonth" to account.paidThisMonth,
                        "hasErrorFlag" to account.hasErrorFlag,
                        "errorNote" to account.errorNote.trim().take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAccountPaid(account: CreditAccount): Result<Unit> {
        var path = "users/accounts/${account.id}"
        return try {
            val uid = requireUserId()
            require(account.id.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("accounts").document(account.id)
            path = docRef.path
            val newBal = (account.balance - account.emiAmount).coerceAtLeast(0L)
            val newStatus = if (account.parsedStatus == AccountStatus.OVERDUE) AccountStatus.ACTIVE.name else account.status
            val newReported = if (account.parsedReportedStatus == AccountStatus.OVERDUE && newStatus == AccountStatus.ACTIVE.name) {
                AccountStatus.ACTIVE.name
            } else account.reportedStatus
            docRef.update(
                mapOf(
                    "paidThisMonth" to true,
                    "onTimePayments" to (account.onTimePayments + 1L).coerceAtMost(600L),
                    "balance" to newBal,
                    "status" to newStatus,
                    "reportedStatus" to newReported,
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

    suspend fun deleteAccount(accountId: String): Result<Unit> {
        var path = "users/accounts/$accountId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("accounts").document(accountId)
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

    suspend fun createDispute(
        accountId: String,
        lenderName: String,
        bureau: Bureau,
        issueType: IssueType,
        letterText: String
    ): Result<Unit> {
        var path = "users/disputes"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("disputes").document()
            path = docRef.path
            val refCode = "CM-DSP-${Random.nextInt(1000, 9999)}"
            val payload = mapOf(
                "userId" to uid,
                "accountId" to accountId.take(128),
                "lenderName" to lenderName.trim().take(80).ifBlank { "Credit Bureau" },
                "bureau" to bureau.name,
                "issueType" to issueType.name,
                "referenceCode" to refCode,
                "letterText" to letterText.trim().take(6000).ifBlank { "Dispute request pending details." },
                "status" to DisputeStatus.DRAFT.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDisputeStatus(disputeId: String, newStatus: DisputeStatus): Result<Unit> {
        var path = "users/disputes/$disputeId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("disputes").document(disputeId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "status" to newStatus.name,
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

    suspend fun deleteDispute(disputeId: String): Result<Unit> {
        var path = "users/disputes/$disputeId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("disputes").document(disputeId)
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

    suspend fun addScoreSnapshot(score: Int, monthLabel: String, utilizationPct: Int): Result<Unit> {
        var path = "users/scoreHistory"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("scoreHistory").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "score" to score.coerceIn(300, 900).toLong(),
                    "monthLabel" to monthLabel.trim().take(16).ifBlank { "Now" },
                    "utilizationPct" to utilizationPct.coerceIn(0, 100).toLong(),
                    "recordedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addChatMessage(sender: String, text: String, language: AppLanguage): Result<Unit> {
        var path = "users/chatMessages"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("chatMessages").document()
            path = docRef.path
            val safeText = text.trim().take(8000)
            require(safeText.isNotEmpty())
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "sender" to if (sender == "ASSISTANT") "ASSISTANT" else "USER",
                    "text" to safeText,
                    "language" to language.name,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearChatMessages(messages: List<AdvisorMessage>): Result<Unit> {
        var path = "users/chatMessages"
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            val col = db.collection("users").document(uid).collection("chatMessages")
            path = col.path
            messages.forEach { msg ->
                if (msg.id.isNotBlank()) batch.delete(col.document(msg.id))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Populates a realistic Indian credit portfolio ONLY when explicitly tapped by the user
     * so they can explore Oolka-style error scanning, AI advice, and score simulation immediately.
     */
    suspend fun loadSampleIndianPortfolio(): Result<Unit> {
        var path = "users/accounts"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val accountsCol = userRef.collection("accounts")
            val historyCol = userRef.collection("scoreHistory")
            path = accountsCol.path

            val samples = listOf(
                mapOf(
                    "userId" to uid,
                    "lenderName" to "HDFC Regalia Credit Card",
                    "accountMask" to "•••• 4821",
                    "accountType" to AccountType.CREDIT_CARD.name,
                    "status" to AccountStatus.ACTIVE.name,
                    "reportedStatus" to AccountStatus.ACTIVE.name,
                    "balance" to 64000L,
                    "creditLimit" to 150000L,
                    "emiAmount" to 6400L,
                    "dueDayOfMonth" to 18L,
                    "openedYear" to 2020L,
                    "onTimePayments" to 38L,
                    "missedPayments" to 0L,
                    "paidThisMonth" to false,
                    "hasErrorFlag" to false,
                    "errorNote" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                mapOf(
                    "userId" to uid,
                    "lenderName" to "Axis Personal Loan",
                    "accountMask" to "•••• 9042",
                    "accountType" to AccountType.PERSONAL_LOAN.name,
                    "status" to AccountStatus.CLOSED.name,
                    "reportedStatus" to AccountStatus.ACTIVE.name, // Deliberate mismatch for error scanner
                    "balance" to 0L,
                    "creditLimit" to 300000L,
                    "emiAmount" to 0L,
                    "dueDayOfMonth" to 5L,
                    "openedYear" to 2021L,
                    "onTimePayments" to 24L,
                    "missedPayments" to 0L,
                    "paidThisMonth" to true,
                    "hasErrorFlag" to true,
                    "errorNote" to "Loan closed with NOC in Jan 2026 but bureau still shows Active.",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                mapOf(
                    "userId" to uid,
                    "lenderName" to "ICICI Amazon Pay Card",
                    "accountMask" to "•••• 1173",
                    "accountType" to AccountType.CREDIT_CARD.name,
                    "status" to AccountStatus.ACTIVE.name,
                    "reportedStatus" to AccountStatus.ACTIVE.name,
                    "balance" to 28500L,
                    "creditLimit" to 80000L,
                    "emiAmount" to 2850L,
                    "dueDayOfMonth" to 26L,
                    "openedYear" to 2022L,
                    "onTimePayments" to 29L,
                    "missedPayments" to 1L,
                    "paidThisMonth" to false,
                    "hasErrorFlag" to false,
                    "errorNote" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                mapOf(
                    "userId" to uid,
                    "lenderName" to "SBI Auto Loan",
                    "accountMask" to "•••• 6630",
                    "accountType" to AccountType.AUTO_LOAN.name,
                    "status" to AccountStatus.ACTIVE.name,
                    "reportedStatus" to AccountStatus.ACTIVE.name,
                    "balance" to 315000L,
                    "creditLimit" to 600000L,
                    "emiAmount" to 12800L,
                    "dueDayOfMonth" to 10L,
                    "openedYear" to 2023L,
                    "onTimePayments" to 20L,
                    "missedPayments" to 0L,
                    "paidThisMonth" to true,
                    "hasErrorFlag" to false,
                    "errorNote" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                mapOf(
                    "userId" to uid,
                    "lenderName" to "Lazypay BNPL",
                    "accountMask" to "•••• 3309",
                    "accountType" to AccountType.BNPL.name,
                    "status" to AccountStatus.ACTIVE.name,
                    "reportedStatus" to AccountStatus.ACTIVE.name,
                    "balance" to 850L,
                    "creditLimit" to 25000L,
                    "emiAmount" to 850L,
                    "dueDayOfMonth" to 22L,
                    "openedYear" to 2024L,
                    "onTimePayments" to 8L,
                    "missedPayments" to 1L,
                    "paidThisMonth" to false,
                    "hasErrorFlag" to false,
                    "errorNote" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val historySamples = listOf(
                Triple("Jul 26", 698L, 48L),
                Triple("Aug 26", 706L, 44L),
                Triple("Sep 26", 714L, 42L),
                Triple("Oct 26", 722L, 39L),
                Triple("Nov 26", 731L, 37L),
                Triple("Dec 26", 740L, 36L)
            )

            val batch = db.batch()
            samples.forEach { payload ->
                batch.set(accountsCol.document(), payload)
            }
            historySamples.forEach { (month, score, util) ->
                batch.set(
                    historyCol.document(),
                    mapOf(
                        "userId" to uid,
                        "score" to score,
                        "monthLabel" to month,
                        "utilizationPct" to util,
                        "recordedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(
                userRef,
                mapOf(
                    "sampleSeeded" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
