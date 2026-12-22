package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class AppLanguage(val label: String, val nativeLabel: String, val promptDirective: String) {
    HINGLISH(
        "Hinglish",
        "Hinglish",
        "Reply in natural, friendly Hinglish (Hindi written in English script, just like a smart Indian fintech friend). Keep financial terms like CIBIL, EMI, utilization, dispute clear."
    ),
    ENGLISH(
        "English",
        "English",
        "Reply in clear, plain, jargon-free Indian English using ₹ (INR) and RBI/CIBIL/Experian terminology."
    ),
    HINDI(
        "Hindi",
        "हिंदी",
        "उत्तर सरल, स्पष्ट देवनागरी हिंदी में दें। CIBIL, EMI और credit utilization जैसे शब्द आसानी से समझाएँ।"
    );

    companion object {
        fun safeValueOf(raw: String): AppLanguage =
            entries.firstOrNull { it.name == raw } ?: HINGLISH
    }
}

enum class AccountType(val label: String, val shortLabel: String, val revolving: Boolean) {
    CREDIT_CARD("Credit Card", "Card", true),
    PERSONAL_LOAN("Personal Loan", "Personal", false),
    HOME_LOAN("Home Loan", "Home", false),
    AUTO_LOAN("Auto Loan", "Auto", false),
    EDUCATION_LOAN("Education Loan", "Edu", false),
    BNPL("Pay Later / BNPL", "BNPL", true);

    companion object {
        fun safeValueOf(raw: String): AccountType =
            entries.firstOrNull { it.name == raw } ?: CREDIT_CARD
    }
}

enum class AccountStatus(val label: String) {
    ACTIVE("Active"),
    CLOSED("Closed"),
    OVERDUE("Overdue");

    companion object {
        fun safeValueOf(raw: String): AccountStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class Bureau(val label: String) {
    CIBIL("TransUnion CIBIL"),
    EXPERIAN("Experian"),
    EQUIFAX("Equifax"),
    CRIF("CRIF High Mark");

    companion object {
        fun safeValueOf(raw: String): Bureau =
            entries.firstOrNull { it.name == raw } ?: CIBIL
    }
}

enum class IssueType(val label: String, val impactPoints: Int) {
    CLOSED_SHOWING_ACTIVE("Closed Loan Showing Active", 38),
    DUPLICATE_ACCOUNT("Duplicate Entry", 42),
    WRONG_OVERDUE("Incorrect Overdue Status", 55),
    MICRO_BALANCE("Unpaid Micro-Balance", 18),
    HIGH_LIMIT_ERROR("Wrong Credit Limit Reported", 22),
    UNAUTHORIZED_ACCOUNT("Unrecognized / Ghost Account", 65),
    OTHER("Other Report Error", 15);

    companion object {
        fun safeValueOf(raw: String): IssueType =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class DisputeStatus(val label: String) {
    DRAFT("Draft"),
    SUBMITTED("Submitted"),
    UNDER_REVIEW("Under Review"),
    RESOLVED("Resolved");

    companion object {
        fun safeValueOf(raw: String): DisputeStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val panMasked: String = "",
    val preferredLanguage: String = AppLanguage.HINGLISH.name,
    val targetScore: Long = 780L,
    val sampleSeeded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CreditAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val lenderName: String = "",
    val accountMask: String = "",
    val accountType: String = AccountType.CREDIT_CARD.name,
    val status: String = AccountStatus.ACTIVE.name,
    val reportedStatus: String = AccountStatus.ACTIVE.name,
    val balance: Long = 0L,
    val creditLimit: Long = 0L,
    val emiAmount: Long = 0L,
    val dueDayOfMonth: Long = 10L,
    val openedYear: Long = 2023L,
    val onTimePayments: Long = 0L,
    val missedPayments: Long = 0L,
    val paidThisMonth: Boolean = false,
    val hasErrorFlag: Boolean = false,
    val errorNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: AccountType get() = AccountType.safeValueOf(accountType)
    val parsedStatus: AccountStatus get() = AccountStatus.safeValueOf(status)
    val parsedReportedStatus: AccountStatus get() = AccountStatus.safeValueOf(reportedStatus)
    val utilizationPct: Int
        get() = if (creditLimit > 0L) ((balance.toDouble() / creditLimit.toDouble()) * 100.0).roundToInt().coerceIn(0, 100) else 0
}

@Keep
@IgnoreExtraProperties
data class DisputeCase(
    @DocumentId val id: String = "",
    val userId: String = "",
    val accountId: String = "",
    val lenderName: String = "",
    val bureau: String = Bureau.CIBIL.name,
    val issueType: String = IssueType.OTHER.name,
    val referenceCode: String = "",
    val letterText: String = "",
    val status: String = DisputeStatus.DRAFT.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedBureau: Bureau get() = Bureau.safeValueOf(bureau)
    val parsedIssueType: IssueType get() = IssueType.safeValueOf(issueType)
    val parsedStatus: DisputeStatus get() = DisputeStatus.safeValueOf(status)
}

@Keep
@IgnoreExtraProperties
data class ScoreSnapshot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val score: Long = 720L,
    val monthLabel: String = "",
    val utilizationPct: Long = 0L,
    @ServerTimestamp val recordedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdvisorMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sender: String = "USER",
    val text: String = "",
    val language: String = AppLanguage.HINGLISH.name,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class CreditFactor(
    val title: String,
    val subtitle: String,
    val valueText: String,
    val rating: String,
    val scoreRatio: Float, // 0f..1f
    val weightLabel: String,
    val tip: String
)

data class DetectedIssue(
    val accountId: String,
    val lenderName: String,
    val issueType: IssueType,
    val title: String,
    val description: String,
    val estimatedGain: Int
)

data class CreditHealthSummary(
    val score: Int,
    val bandLabel: String,
    val totalDebt: Long,
    val totalRevolvingLimit: Long,
    val totalRevolvingBalance: Long,
    val utilizationPct: Int,
    val monthlyEmiTotal: Long,
    val activeAccounts: Int,
    val closedAccounts: Int,
    val overdueAccounts: Int,
    val onTimePaymentPct: Int,
    val avgAgeYears: Int,
    val factors: List<CreditFactor>,
    val detectedIssues: List<DetectedIssue>
)

object CreditScoreEngine {

    fun calculate(accounts: List<CreditAccount>): CreditHealthSummary {
        if (accounts.isEmpty()) {
            return CreditHealthSummary(
                score = 0,
                bandLabel = "No Report Yet",
                totalDebt = 0L,
                totalRevolvingLimit = 0L,
                totalRevolvingBalance = 0L,
                utilizationPct = 0,
                monthlyEmiTotal = 0L,
                activeAccounts = 0,
                closedAccounts = 0,
                overdueAccounts = 0,
                onTimePaymentPct = 100,
                avgAgeYears = 0,
                factors = emptyList(),
                detectedIssues = emptyList()
            )
        }

        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val active = accounts.filter { it.parsedStatus != AccountStatus.CLOSED }
        val closed = accounts.filter { it.parsedStatus == AccountStatus.CLOSED }
        val overdue = accounts.filter {
            it.parsedStatus == AccountStatus.OVERDUE || it.parsedReportedStatus == AccountStatus.OVERDUE
        }

        val revolving = active.filter { it.parsedType.revolving }
        val totalRevLimit = revolving.sumOf { it.creditLimit.coerceAtLeast(0L) }
        val totalRevBal = revolving.sumOf { it.balance.coerceAtLeast(0L) }
        val utilPct = if (totalRevLimit > 0L) {
            ((totalRevBal.toDouble() / totalRevLimit.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
        } else 0

        val totalDebt = active.sumOf { it.balance.coerceAtLeast(0L) }
        val monthlyEmi = active.filter { !it.paidThisMonth }.sumOf { it.emiAmount.coerceAtLeast(0L) }

        val onTimeTotal = accounts.sumOf { it.onTimePayments.coerceAtLeast(0L) }
        val missedTotal = accounts.sumOf { it.missedPayments.coerceAtLeast(0L) }
        val paymentTotal = onTimeTotal + missedTotal
        val onTimePct = if (paymentTotal > 0L) {
            ((onTimeTotal.toDouble() / paymentTotal.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
        } else 100

        val avgAge = accounts.map { (currentYear - it.openedYear.toInt()).coerceAtLeast(0) }.average().roundToInt()
        val distinctTypes = accounts.map { it.parsedType }.distinct().size
        val issues = detectIssues(accounts)

        // Weighted CIBIL-style scoring model (300 to 900)
        val paymentRatio = (onTimePct / 100f - overdue.size * 0.14f).coerceIn(0f, 1f)
        val utilRatio = when {
            utilPct <= 10 -> 1.0f
            utilPct <= 30 -> 0.88f - ((utilPct - 10) * 0.008f)
            utilPct <= 50 -> 0.72f - ((utilPct - 30) * 0.014f)
            utilPct <= 75 -> 0.44f - ((utilPct - 50) * 0.01f)
            else -> 0.15f
        }.coerceIn(0f, 1f)
        val ageRatio = (avgAge / 7f).coerceIn(0.25f, 1f)
        val mixRatio = (distinctTypes / 3f).coerceIn(0.35f, 1f)
        val cleanRatio = (1f - issues.size * 0.18f).coerceIn(0.2f, 1f)

        val weighted = paymentRatio * 0.35f +
            utilRatio * 0.30f +
            ageRatio * 0.15f +
            mixRatio * 0.10f +
            cleanRatio * 0.10f

        val finalScore = (300 + (weighted * 600f).roundToInt()).coerceIn(300, 900)
        val band = scoreBand(finalScore)

        val factors = listOf(
            CreditFactor(
                title = "Payment History",
                subtitle = "$onTimeTotal on-time · $missedTotal missed",
                valueText = "$onTimePct%",
                rating = when {
                    onTimePct >= 98 && overdue.isEmpty() -> "Excellent"
                    onTimePct >= 90 -> "Good"
                    else -> "High Impact"
                },
                scoreRatio = paymentRatio,
                weightLabel = "35% weight",
                tip = if (overdue.isNotEmpty()) "Clear overdue accounts first to stop monthly score drops."
                else "Keep paying every EMI & card bill before its due date."
            ),
            CreditFactor(
                title = "Credit Utilization",
                subtitle = "${formatInr(totalRevBal)} of ${formatInr(totalRevLimit)}",
                valueText = "$utilPct%",
                rating = when {
                    utilPct <= 30 -> "Healthy"
                    utilPct <= 50 -> "Moderate"
                    else -> "Too High"
                },
                scoreRatio = utilRatio,
                weightLabel = "30% weight",
                tip = if (utilPct > 30) "Bring card usage under 30% for the fastest score jump."
                else "Great job keeping card utilization under 30%."
            ),
            CreditFactor(
                title = "Credit Age",
                subtitle = "Average account history",
                valueText = "${avgAge}y",
                rating = when {
                    avgAge >= 5 -> "Strong"
                    avgAge >= 2 -> "Growing"
                    else -> "New"
                },
                scoreRatio = ageRatio,
                weightLabel = "15% weight",
                tip = "Avoid closing your oldest lifetime-free credit card."
            ),
            CreditFactor(
                title = "Credit Mix",
                subtitle = "$distinctTypes account type(s)",
                valueText = "$distinctTypes/4",
                rating = if (distinctTypes >= 3) "Balanced" else "Fair",
                scoreRatio = mixRatio,
                weightLabel = "10% weight",
                tip = "A healthy mix of secured/unsecured loans & cards helps."
            ),
            CreditFactor(
                title = "Report Accuracy",
                subtitle = if (issues.isEmpty()) "No anomalies found" else "${issues.size} issue(s) flagged",
                valueText = if (issues.isEmpty()) "Clean" else "${issues.size}",
                rating = if (issues.isEmpty()) "Verified" else "Action Needed",
                scoreRatio = cleanRatio,
                weightLabel = "10% weight",
                tip = if (issues.isNotEmpty()) "File disputes for flagged errors to unlock quick gains."
                else "All tracked tradelines look clean and consistent."
            )
        )

        return CreditHealthSummary(
            score = finalScore,
            bandLabel = band,
            totalDebt = totalDebt,
            totalRevolvingLimit = totalRevLimit,
            totalRevolvingBalance = totalRevBal,
            utilizationPct = utilPct,
            monthlyEmiTotal = monthlyEmi,
            activeAccounts = active.size,
            closedAccounts = closed.size,
            overdueAccounts = overdue.size,
            onTimePaymentPct = onTimePct,
            avgAgeYears = avgAge,
            factors = factors,
            detectedIssues = issues
        )
    }

    fun detectIssues(accounts: List<CreditAccount>): List<DetectedIssue> {
        val issues = mutableListOf<DetectedIssue>()
        val seenKeys = mutableMapOf<String, CreditAccount>()

        accounts.forEach { acc ->
            // 1. Closed account still reported as ACTIVE on bureau
            if (acc.parsedStatus == AccountStatus.CLOSED && acc.parsedReportedStatus == AccountStatus.ACTIVE) {
                issues += DetectedIssue(
                    accountId = acc.id,
                    lenderName = acc.lenderName,
                    issueType = IssueType.CLOSED_SHOWING_ACTIVE,
                    title = "${acc.lenderName} closed loan shows ACTIVE",
                    description = "You closed this account, but the bureau still reports it open. Raising a dispute can recover ~38 points.",
                    estimatedGain = IssueType.CLOSED_SHOWING_ACTIVE.impactPoints
                )
            }
            // 2. Reported overdue mismatch or active overdue
            if (acc.parsedStatus != AccountStatus.OVERDUE && acc.parsedReportedStatus == AccountStatus.OVERDUE) {
                issues += DetectedIssue(
                    accountId = acc.id,
                    lenderName = acc.lenderName,
                    issueType = IssueType.WRONG_OVERDUE,
                    title = "${acc.lenderName} wrongly marked OVERDUE",
                    description = "Bureau shows overdue even though account isn't overdue. File a dispute with payment proof.",
                    estimatedGain = IssueType.WRONG_OVERDUE.impactPoints
                )
            }
            // 3. Unpaid micro-balance dragging score
            if (acc.parsedStatus != AccountStatus.CLOSED && acc.balance in 1L..1500L && acc.missedPayments > 0L) {
                issues += DetectedIssue(
                    accountId = acc.id,
                    lenderName = acc.lenderName,
                    issueType = IssueType.MICRO_BALANCE,
                    title = "Micro-balance ${formatInr(acc.balance)} on ${acc.lenderName}",
                    description = "Small leftover fees/dues keep reporting as missed. Pay & request NOC closure.",
                    estimatedGain = IssueType.MICRO_BALANCE.impactPoints
                )
            }
            // 4. User-flagged custom error
            if (acc.hasErrorFlag) {
                issues += DetectedIssue(
                    accountId = acc.id,
                    lenderName = acc.lenderName,
                    issueType = if (acc.errorNote.contains("limit", ignoreCase = true)) IssueType.HIGH_LIMIT_ERROR else IssueType.OTHER,
                    title = "Flagged error on ${acc.lenderName}",
                    description = acc.errorNote.ifBlank { "Manually flagged for bureau verification." },
                    estimatedGain = 22
                )
            }
            // 5. Duplicate entry detection
            val dedupKey = "${acc.lenderName.lowercase(Locale.ROOT).trim()}|${acc.accountType}|${acc.accountMask.trim()}"
            if (acc.accountMask.isNotBlank() && seenKeys.containsKey(dedupKey)) {
                issues += DetectedIssue(
                    accountId = acc.id,
                    lenderName = acc.lenderName,
                    issueType = IssueType.DUPLICATE_ACCOUNT,
                    title = "Possible duplicate ${acc.lenderName} entry",
                    description = "Matching mask ${acc.accountMask} appears more than once in your tracked report.",
                    estimatedGain = IssueType.DUPLICATE_ACCOUNT.impactPoints
                )
            } else {
                seenKeys[dedupKey] = acc
            }
        }
        return issues
    }

    fun simulateScore(
        current: CreditHealthSummary,
        targetUtilPct: Int,
        clearOverdue: Boolean,
        resolveDisputes: Boolean
    ): Int {
        if (current.score == 0) return 0
        var delta = 0
        val utilDiff = current.utilizationPct - targetUtilPct
        if (utilDiff > 0) {
            delta += (utilDiff * 0.95).roundToInt().coerceAtMost(58)
        } else {
            delta += (utilDiff * 0.8).roundToInt().coerceAtLeast(-50)
        }
        if (clearOverdue && current.overdueAccounts > 0) {
            delta += min(current.overdueAccounts * 32, 65)
        }
        if (resolveDisputes && current.detectedIssues.isNotEmpty()) {
            delta += min(current.detectedIssues.sumOf { it.estimatedGain } / 2, 52)
        }
        return max(300, min(900, current.score + delta))
    }

    fun scoreBand(score: Int): String = when {
        score >= 780 -> "Excellent"
        score >= 720 -> "Good"
        score >= 650 -> "Fair"
        score >= 300 -> "Needs Work"
        else -> "No Report"
    }

    fun formatInr(amount: Long): String {
        val locale = Locale("en", "IN")
        val formatter = NumberFormat.getCurrencyInstance(locale)
        formatter.maximumFractionDigits = 0
        return formatter.format(amount)
    }

    fun buildProfileSummaryContext(profile: UserProfile?, summary: CreditHealthSummary, accounts: List<CreditAccount>): String {
        val lines = mutableListOf<String>()
        lines += "User: ${profile?.displayName?.ifBlank { "Customer" } ?: "Customer"}"
        lines += "Calculated Credit Score: ${summary.score}/900 (${summary.bandLabel}), Target: ${profile?.targetScore ?: 780}"
        lines += "Total Active Debt: ${formatInr(summary.totalDebt)}, Monthly Pending EMI: ${formatInr(summary.monthlyEmiTotal)}"
        lines += "Revolving Card Utilization: ${summary.utilizationPct}% (${formatInr(summary.totalRevolvingBalance)} / ${formatInr(summary.totalRevolvingLimit)})"
        lines += "On-time payment rate: ${summary.onTimePaymentPct}%, Overdue accounts: ${summary.overdueAccounts}"
        if (accounts.isNotEmpty()) {
            lines += "Accounts:"
            accounts.take(10).forEach { a ->
                lines += "- ${a.lenderName} (${a.parsedType.label}, ${a.accountMask}): status=${a.status}, reportedStatus=${a.reportedStatus}, bal=${formatInr(a.balance)}, limit=${formatInr(a.creditLimit)}, EMI=${formatInr(a.emiAmount)}, dueDay=${a.dueDayOfMonth}, paidThisMonth=${a.paidThisMonth}, errorFlag=${a.hasErrorFlag} ${a.errorNote}"
            }
        }
        if (summary.detectedIssues.isNotEmpty()) {
            lines += "Auto-detected issues:"
            summary.detectedIssues.forEach { i ->
                lines += "- ${i.title} (est +${i.estimatedGain} pts): ${i.description}"
            }
        }
        return lines.joinToString("\n")
    }
}
