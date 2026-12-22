package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Bureau
import com.example.data.CreditHealthSummary
import com.example.data.DetectedIssue
import com.example.data.DisputeCase
import com.example.data.DisputeStatus
import com.example.data.IssueType
import com.example.ui.AiGenState
import com.example.ui.components.StatusDotPill
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StatusExcellent
import com.example.ui.theme.StatusFair
import com.example.ui.theme.StatusPoor

@Composable
fun DisputesScreen(
    summary: CreditHealthSummary,
    disputes: List<DisputeCase>,
    draftState: AiGenState,
    onGenerateLetter: (String, String, Bureau, IssueType, String) -> Unit,
    onResetDraft: () -> Unit,
    onSaveDispute: (String, String, Bureau, IssueType, String) -> Unit,
    onAdvanceStatus: (DisputeCase) -> Unit,
    onDeleteDispute: (String) -> Unit
) {
    var showDraftSheet by remember { mutableStateOf(false) }
    var prefillIssue by remember { mutableStateOf<DetectedIssue?>(null) }
    var activeLetter by remember { mutableStateOf<DisputeCase?>(null) }

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Error Scanner & Disputes",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Draft CIBIL, Experian, Equifax & CRIF dispute letters with AI",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = {
                            prefillIssue = null
                            onResetDraft()
                            showDraftSheet = true
                        },
                        modifier = Modifier.testTag("new_dispute_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Draft")
                    }
                }
            }

            // Detected Errors Section
            item {
                Text(
                    text = "Auto-Detected Report Issues (${summary.detectedIssues.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            if (summary.detectedIssues.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = StatusExcellent,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("No report anomalies detected", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "You can still tap 'Draft' anytime to raise a custom bureau dispute.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                items(summary.detectedIssues, key = { "${it.accountId}_${it.issueType.name}" }) { issue ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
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
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = StatusPoor, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(issue.title, style = MaterialTheme.typography.titleSmall)
                                }
                                StatusDotPill(label = "+${issue.estimatedGain} pts", color = StatusExcellent)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = issue.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    prefillIssue = issue
                                    onResetDraft()
                                    showDraftSheet = true
                                },
                                modifier = Modifier.testTag("fix_issue_${issue.issueType.name}")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Draft AI Dispute Letter")
                            }
                        }
                    }
                }
            }

            // Filed Disputes Tracker
            item {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Dispute Tracker (${disputes.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            if (disputes.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.Gavel, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("No disputes saved yet", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Draft a letter above and save it here to track RBI 30-day resolution.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(disputes, key = { it.id }) { dsp ->
                    val statusColor = when (dsp.parsedStatus) {
                        DisputeStatus.DRAFT -> MaterialTheme.colorScheme.onSurfaceVariant
                        DisputeStatus.SUBMITTED -> StatusFair
                        DisputeStatus.UNDER_REVIEW -> MaterialTheme.colorScheme.primary
                        DisputeStatus.RESOLVED -> StatusExcellent
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${dsp.lenderName} · ${dsp.parsedBureau.label}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "${dsp.referenceCode} · ${dsp.parsedIssueType.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusDotPill(label = dsp.parsedStatus.label, color = statusColor)
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(onClick = { activeLetter = dsp }) {
                                    Text("View Letter")
                                }
                                if (dsp.parsedStatus != DisputeStatus.RESOLVED) {
                                    val nextLabel = when (dsp.parsedStatus) {
                                        DisputeStatus.DRAFT -> "Mark Submitted"
                                        DisputeStatus.SUBMITTED -> "In Review"
                                        DisputeStatus.UNDER_REVIEW -> "Resolved"
                                        DisputeStatus.RESOLVED -> ""
                                    }
                                    Button(onClick = { onAdvanceStatus(dsp) }) {
                                        Text(nextLabel)
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                IconButton(onClick = { onDeleteDispute(dsp.id) }) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "Delete dispute",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDraftSheet) {
        DisputeDraftSheet(
            prefill = prefillIssue,
            draftState = draftState,
            onGenerate = onGenerateLetter,
            onSave = { lender, bureau, issueType, letter ->
                onSaveDispute(prefillIssue?.accountId.orEmpty(), lender, bureau, issueType, letter)
                showDraftSheet = false
            },
            onDismiss = { showDraftSheet = false }
        )
    }

    activeLetter?.let { dsp ->
        LetterViewerSheet(
            dispute = dsp,
            onCopy = {
                clipboard.setText(AnnotatedString(dsp.letterText))
            },
            onShare = {
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Credit Report Dispute ${dsp.referenceCode} - ${dsp.lenderName}")
                    putExtra(Intent.EXTRA_TEXT, dsp.letterText)
                }
                context.startActivity(Intent.createChooser(sendIntent, "Share Dispute Letter"))
            },
            onDismiss = { activeLetter = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DisputeDraftSheet(
    prefill: DetectedIssue?,
    draftState: AiGenState,
    onGenerate: (String, String, Bureau, IssueType, String) -> Unit,
    onSave: (String, Bureau, IssueType, String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var lender by remember { mutableStateOf(prefill?.lenderName.orEmpty()) }
    var mask by remember { mutableStateOf("") }
    var bureau by remember { mutableStateOf(Bureau.CIBIL) }
    var issueType by remember { mutableStateOf(prefill?.issueType ?: IssueType.CLOSED_SHOWING_ACTIVE) }
    var extraDetails by remember { mutableStateOf(prefill?.description.orEmpty()) }

    val letterPreview = when (draftState) {
        is AiGenState.Streaming -> draftState.partialText
        is AiGenState.Success -> draftState.text
        else -> ""
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("AI Dispute Letter Studio", style = MaterialTheme.typography.headlineMedium)

            OutlinedTextField(
                value = lender,
                onValueChange = { lender = it },
                label = { Text("Bank / Lender Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = mask,
                onValueChange = { mask = it },
                label = { Text("Account Mask (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Text("Credit Bureau", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Bureau.entries.forEach { b ->
                    FilterChip(
                        selected = bureau == b,
                        onClick = { bureau = b },
                        label = { Text(b.name) }
                    )
                }
            }
            Text("Issue Type", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IssueType.entries.forEach { t ->
                    FilterChip(
                        selected = issueType == t,
                        onClick = { issueType = t },
                        label = { Text(t.label) }
                    )
                }
            }
            OutlinedTextField(
                value = extraDetails,
                onValueChange = { extraDetails = it },
                label = { Text("Details (NOC date, payment proof, etc.)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    onGenerate(
                        lender.ifBlank { "Bank / Lender" },
                        mask,
                        bureau,
                        issueType,
                        extraDetails
                    )
                },
                enabled = draftState !is AiGenState.Loading && draftState !is AiGenState.Streaming,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("generate_dispute_letter_button")
            ) {
                if (draftState is AiGenState.Loading || draftState is AiGenState.Streaming) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Drafting with AI...")
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Generate Formal Dispute Letter")
                }
            }

            if (draftState is AiGenState.Error) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = draftState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (letterPreview.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = letterPreview,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = MonoFontFamily,
                        modifier = Modifier.padding(14.dp)
                    )
                }
                Button(
                    onClick = {
                        onSave(lender.ifBlank { "Credit Bureau" }, bureau, issueType, letterPreview)
                    },
                    enabled = draftState is AiGenState.Success,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Save to Dispute Tracker")
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LetterViewerSheet(
    dispute: DisputeCase,
    onCopy: () -> Unit,
    onShare: () -> Unit,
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
            Text(dispute.lenderName, style = MaterialTheme.typography.headlineMedium)
            Text(
                "${dispute.referenceCode} · ${dispute.parsedBureau.label} · ${dispute.parsedStatus.label}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(14.dp)
            ) {
                Text(
                    text = dispute.letterText,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = MonoFontFamily
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCopy,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy")
                }
                Button(
                    onClick = onShare,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
