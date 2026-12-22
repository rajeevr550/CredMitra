package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "AiCreditRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class AiCreditRepository {

    private fun buildSystemPrompt(): Content = content {
        text(
            """
            You are CredMitra AI, an expert Indian credit score, CIBIL/Experian report dispute, and EMI management advisor.
            Guidelines:
            - Be warm, concise, actionable, and trustworthy.
            - Always give concrete step-by-step advice grounded in the user's real portfolio summary when provided.
            - Mention RBI guidelines (e.g., 30-day bureau dispute resolution window) accurately where helpful.
            - Never ask for or repeat raw PAN numbers, CVVs, or OTPs.
            - Format answers cleanly with short paragraphs and simple bullet points (no heavy markdown tables).
            """.trimIndent()
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = buildSystemPrompt()
        )

    private val primaryModel by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; falling back to gemini-3.5-flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun streamAdvisorReply(
        userMessage: String,
        history: List<AdvisorMessage>,
        portfolioContext: String,
        language: AppLanguage,
        onPartial: (String) -> Unit
    ): String {
        val chatHistory = history.takeLast(8).map { msg ->
            content(role = if (msg.sender == "ASSISTANT") "model" else "user") {
                text(msg.text)
            }
        }
        val contextualPrompt = """
            Language instruction: ${language.promptDirective}
            
            User's live credit portfolio snapshot:
            $portfolioContext
            
            User question:
            $userMessage
        """.trimIndent()

        return runWithFallback { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(contextualPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartial(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun streamDisputeLetter(
        userName: String,
        panMasked: String,
        lenderName: String,
        accountMask: String,
        bureau: Bureau,
        issueType: IssueType,
        extraDetails: String,
        language: AppLanguage,
        onPartial: (String) -> Unit
    ): String {
        val prompt = """
            Draft a formal, professional, bureau-accepted credit report dispute email addressed to the Grievance Redressal Officer of ${bureau.label} (and copy to $lenderName).
            Language: Write the formal letter in English so credit bureaus accept it directly, and add a 2-line summary tip at the bottom in ${language.label}.
            
            Details:
            - Complainant Name: ${userName.ifBlank { "Account Holder" }}
            - Masked PAN: ${panMasked.ifBlank { "XXXXX0000X" }}
            - Lender / Bank: $lenderName
            - Account Mask: ${accountMask.ifBlank { "As per bureau report" }}
            - Dispute Issue: ${issueType.label}
            - Additional Context: ${extraDetails.ifBlank { "Request immediate investigation and correction under RBI Master Directions (30-day resolution window)." }}
            
            Include placeholders for [Date], [Bureau Report Control Number], and [Registered Mobile / Email].
            Keep the tone polite, firm, and ready to copy-paste and send immediately.
        """.trimIndent()

        return runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartial(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun streamRecoveryPlan(
        portfolioContext: String,
        targetScore: Int,
        language: AppLanguage,
        onPartial: (String) -> Unit
    ): String {
        val prompt = """
            ${language.promptDirective}
            
            Create a crisp, practical 90-Day Credit Score Recovery Plan to reach $targetScore/900 based on this live snapshot:
            $portfolioContext
            
            Structure clearly into:
            1. Next 7 Days (Quick Wins)
            2. Day 8–30 (Utilization & Disputes)
            3. Day 31–90 (Habit & Mix Optimization)
            Keep it concise (under 250 words) with realistic estimated point impact.
        """.trimIndent()

        return runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartial(buffer.toString())
                }
            }
            buffer.toString()
        }
    }
}
