package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AdvisorMessage
import com.example.data.AppLanguage
import com.example.ui.AiGenState
import com.example.ui.components.LanguageSelectorBar

@Composable
fun AdvisorScreen(
    messages: List<AdvisorMessage>,
    chatAiState: AiGenState,
    recoveryPlanState: AiGenState,
    language: AppLanguage,
    pendingPrompt: String?,
    onConsumePendingPrompt: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onGenerateRecoveryPlan: () -> Unit,
    onResetRecoveryPlan: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    var showPlanSheet by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(pendingPrompt) {
        if (!pendingPrompt.isNullOrBlank()) {
            onSendMessage(pendingPrompt)
            onConsumePendingPrompt()
        }
    }

    LaunchedEffect(messages.size, chatAiState) {
        val target = messages.size + if (chatAiState is AiGenState.Streaming || chatAiState is AiGenState.Loading) 1 else 0
        if (target > 0) {
            listState.animateScrollToItem((target - 1).coerceAtLeast(0))
        }
    }

    val quickPrompts = remember(language) {
        when (language) {
            AppLanguage.HINDI -> listOf(
                "मेरा CIBIL स्कोर 750+ कैसे करें?",
                "क्रेडिट यूटिलाइजेशन क्या होता है?",
                "बंद लोन अभी भी एक्टिव दिख रहा है",
                "EMI लेट होने से स्कोर कितना गिरता है?"
            )
            AppLanguage.ENGLISH -> listOf(
                "How do I reach 780+ quickly?",
                "Why is my utilization hurting me?",
                "Closed loan still shows active",
                "How to negotiate late fee waiver?"
            )
            AppLanguage.HINGLISH -> listOf(
                "Mera CIBIL score 780+ kaise hoga?",
                "Kaunsa card bill pehle clear karoon?",
                "Closed loan active dikh raha hai",
                "EMI bounce hone se kya impact hoga?"
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(10.dp))
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_advisor_avatar),
                        contentDescription = "CredMitra AI avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("CredMitra AI Expert", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Live advice grounded in your accounts",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onClearChat,
                    enabled = messages.isNotEmpty()
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear chat")
                }
            }

            Spacer(Modifier.height(10.dp))

            // Language toggle + 90-day plan button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LanguageSelectorBar(selected = language, onSelect = onSelectLanguage)
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = {
                        onResetRecoveryPlan()
                        showPlanSheet = true
                        onGenerateRecoveryPlan()
                    },
                    modifier = Modifier.testTag("recovery_plan_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("90d Plan")
                }
            }

            Spacer(Modifier.height(10.dp))

            // Messages List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (messages.isEmpty() && chatAiState is AiGenState.Idle) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Text(
                                    text = when (language) {
                                        AppLanguage.HINDI -> "नमस्ते! मैं आपका CredMitra AI क्रेडिट एक्सपर्ट हूँ।"
                                        AppLanguage.ENGLISH -> "Hi! I'm your CredMitra AI credit expert."
                                        AppLanguage.HINGLISH -> "Namaste! Main aapka CredMitra AI credit expert hoon."
                                    },
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Ask about CIBIL score improvement, EMI planning, card utilization, settlement letters, or bureau error disputes — in Hinglish, Hindi, or English.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    ChatBubble(isUser = msg.sender == "USER", text = msg.text)
                }

                when (chatAiState) {
                    is AiGenState.Loading -> {
                        item(key = "ai_loading") {
                            Row(
                                modifier = Modifier.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Analyzing your credit profile...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    is AiGenState.Streaming -> {
                        item(key = "ai_streaming") {
                            ChatBubble(isUser = false, text = chatAiState.partialText)
                        }
                    }
                    is AiGenState.Error -> {
                        item(key = "ai_error") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = chatAiState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                    else -> Unit
                }
            }

            // Quick prompts
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickPrompts.forEach { q ->
                    AssistChip(
                        onClick = { onSendMessage(q) },
                        label = { Text(q, style = MaterialTheme.typography.bodySmall) }
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // Composer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            when (language) {
                                AppLanguage.HINDI -> "अपना सवाल लिखें..."
                                AppLanguage.ENGLISH -> "Ask about your credit score..."
                                AppLanguage.HINGLISH -> "Apna CIBIL ya EMI sawal poochein..."
                            }
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("advisor_input")
                )
                Spacer(Modifier.width(8.dp))
                FilledIconButton(
                    onClick = {
                        val text = inputText.trim()
                        if (text.isNotEmpty()) {
                            onSendMessage(text)
                            inputText = ""
                        }
                    },
                    enabled = inputText.isNotBlank() && chatAiState !is AiGenState.Loading && chatAiState !is AiGenState.Streaming,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("advisor_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send message")
                }
            }
        }
    }

    if (showPlanSheet) {
        RecoveryPlanSheet(
            planState = recoveryPlanState,
            onRegenerate = onGenerateRecoveryPlan,
            onDismiss = { showPlanSheet = false }
        )
    }
}

@Composable
private fun ChatBubble(isUser: Boolean, text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            tonalElevation = if (isUser) 0.dp else 2.dp,
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecoveryPlanSheet(
    planState: AiGenState,
    onRegenerate: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("90-Day Score Recovery Plan", style = MaterialTheme.typography.headlineMedium)
            when (planState) {
                is AiGenState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(10.dp))
                            Text("Building your tailored 90-day roadmap...")
                        }
                    }
                }
                is AiGenState.Streaming -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(planState.partialText, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
                    }
                }
                is AiGenState.Success -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(planState.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
                    }
                }
                is AiGenState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(planState.message, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(12.dp))
                    }
                }
                else -> Unit
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onRegenerate,
                    enabled = planState !is AiGenState.Loading && planState !is AiGenState.Streaming,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Refresh")
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Close")
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
