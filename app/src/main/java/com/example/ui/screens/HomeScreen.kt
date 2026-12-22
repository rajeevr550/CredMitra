package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AccountStatus
import com.example.data.AppLanguage
import com.example.data.CreditAccount
import com.example.data.CreditHealthSummary
import com.example.data.CreditScoreEngine
import com.example.data.ScoreSnapshot
import com.example.data.UserProfile
import com.example.ui.components.CreditFactorCard
import com.example.ui.components.CreditScoreGauge
import com.example.ui.components.ScoreTrendChart
import com.example.ui.components.StatusDotPill
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StatusExcellent
import com.example.ui.theme.StatusFair
import com.example.ui.theme.StatusPoor

@Composable
fun HomeScreen(
    profile: UserProfile?,
    accounts: List<CreditAccount>,
    summary: CreditHealthSummary,
    scoreHistory: List<ScoreSnapshot>,
    language: AppLanguage,
    isBusy: Boolean,
    onOpenProfile: () -> Unit,
    onLoadSample: () -> Unit,
    onNavigateAccounts: () -> Unit,
    onNavigateDisputes: () -> Unit,
    onNavigateAdvisorWithPrompt: (String) -> Unit,
    onMarkPaid: (CreditAccount) -> Unit,
    onSaveSnapshot: () -> Unit
) {
    val upcomingBills = accounts.filter {
        it.parsedStatus != AccountStatus.CLOSED && !it.paidThisMonth && it.emiAmount > 0L
    }.sortedBy { it.dueDayOfMonth }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (language) {
                                AppLanguage.HINDI -> "नमस्ते, ${profile?.displayName?.substringBefore(" ") ?: "दोस्त"}"
                                else -> "Namaste, ${profile?.displayName?.substringBefore(" ") ?: "Friend"}"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "PAN ${profile?.panMasked?.ifBlank { "XXXXX4821X" } ?: "XXXXX4821X"} · ${language.nativeLabel} Mode",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onOpenProfile,
                        modifier = Modifier.testTag("profile_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = "Profile & settings",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            // Hero Score Card
            item {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color(0xFF063B2C),
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF04291E),
                                        Color(0xFF065640),
                                        Color(0xFF0A6E52)
                                    )
                                )
                            )
                            .padding(horizontal = 20.dp, vertical = 18.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "CREDMITRA SCORE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFA7F3D0),
                                    letterSpacing = 1.1.sp
                                )
                                if (summary.score >= 300) {
                                    TextButton(
                                        onClick = onSaveSnapshot,
                                        modifier = Modifier.testTag("save_snapshot_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Save,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "Log Score",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }

                            CreditScoreGauge(
                                score = summary.score,
                                targetScore = (profile?.targetScore ?: 780L).toInt(),
                                bandLabel = summary.bandLabel
                            )

                            if (accounts.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.White.copy(alpha = 0.10f))
                                        .padding(vertical = 12.dp, horizontal = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    HeroStat("Utilization", "${summary.utilizationPct}%")
                                    HeroStat("On-Time", "${summary.onTimePaymentPct}%")
                                    HeroStat("Active Debt", CreditScoreEngine.formatInr(summary.totalDebt))
                                }
                            }
                        }
                    }
                }
            }

            // Empty First-Run Onboarding Card
            if (accounts.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Start Your Credit Health Check",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Add your own loans & credit cards, or load a sample Indian credit report to explore AI advice, error scanning & disputes immediately.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = onLoadSample,
                                enabled = !isBusy,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("load_sample_button")
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Load Sample Credit Report")
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = onNavigateAccounts,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("add_own_account_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Add My Own Loan / Card")
                            }
                        }
                    }
                }
            }

            // Quick Actions Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        icon = Icons.Rounded.AutoAwesome,
                        label = "Ask AI",
                        container = MaterialTheme.colorScheme.primaryContainer,
                        content = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = {
                            val q = if (language == AppLanguage.HINDI) {
                                "मेरा क्रेडिट स्कोर बढ़ाने के लिए सबसे ज़रूरी 3 कदम बताओ।"
                            } else {
                                "Mera credit score jaldi badhane ke liye top 3 practical steps batao."
                            }
                            onNavigateAdvisorWithPrompt(q)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_ask_ai")
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.Gavel,
                        label = if (summary.detectedIssues.isNotEmpty()) "${summary.detectedIssues.size} Errors" else "Disputes",
                        container = if (summary.detectedIssues.isNotEmpty()) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        content = if (summary.detectedIssues.isNotEmpty()) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface,
                        onClick = onNavigateDisputes,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_disputes")
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.Speed,
                        label = "Simulate",
                        container = MaterialTheme.colorScheme.tertiaryContainer,
                        content = MaterialTheme.colorScheme.onTertiaryContainer,
                        onClick = onNavigateAccounts,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_simulate")
                    )
                }
            }

            // AI Expert Banner Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onNavigateAdvisorWithPrompt(
                                "Analyze my credit report in simple words and tell me which account is hurting my score most."
                            )
                        }
                        .testTag("ai_summary_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_advisor_avatar),
                            contentDescription = "CredMitra AI advisor avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CredMitra AI Diagnosis",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when {
                                    summary.detectedIssues.isNotEmpty() ->
                                        "${summary.detectedIssues.size} report error(s) found! Fixing them can boost your score."
                                    summary.utilizationPct > 30 ->
                                        "Card utilization is ${summary.utilizationPct}%. Bring it under 30% for a faster jump."
                                    accounts.isNotEmpty() ->
                                        "Healthy profile! Tap for your custom 90-day 800+ roadmap."
                                    else ->
                                        "Tap to ask any CIBIL, EMI, loan settlement, or credit card question."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Error Alert Banner if issues exist
            if (summary.detectedIssues.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onNavigateDisputes)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = "Errors detected",
                                tint = StatusPoor,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${summary.detectedIssues.size} Bureau Error(s) Detected",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = "Potential recovery: up to +${summary.detectedIssues.sumOf { it.estimatedGain }.coerceAtMost(85)} pts · Draft Dispute →",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }

            // Upcoming EMI Reminders
            if (upcomingBills.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Upcoming EMIs & Bills",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        StatusDotPill(
                            label = CreditScoreEngine.formatInr(summary.monthlyEmiTotal),
                            color = StatusFair
                        )
                    }
                }
                items(upcomingBills, key = { "due_${it.id}" }) { acc ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = acc.lenderName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Due ${acc.dueDayOfMonth}th · ${CreditScoreEngine.formatInr(acc.emiAmount)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            FilledTonalButton(
                                onClick = { onMarkPaid(acc) },
                                modifier = Modifier.testTag("mark_paid_${acc.id}")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Mark Paid")
                            }
                        }
                    }
                }
            }

            // Score Trend Chart
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Score Trend",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (scoreHistory.size >= 2) {
                                val diff = scoreHistory.last().score - scoreHistory.first().score
                                StatusDotPill(
                                    label = if (diff >= 0) "+$diff pts" else "$diff pts",
                                    color = if (diff >= 0) StatusExcellent else StatusPoor
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        ScoreTrendChart(snapshots = scoreHistory)
                    }
                }
            }

            // Credit Health Factors
            if (summary.factors.isNotEmpty()) {
                item {
                    Text(
                        text = "Credit Health Breakdown",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                items(summary.factors, key = { it.title }) { factor ->
                    CreditFactorCard(
                        factor = factor,
                        onAskAi = {
                            onNavigateAdvisorWithPrompt(
                                "Explain my '${factor.title}' (${factor.valueText} - ${factor.rating}) and how to improve it."
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = Color.White
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.75f),
            fontSize = 11.sp
        )
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    container: Color,
    content: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = container,
        modifier = modifier
            .height(74.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = content,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = content,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
