package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AccountStatus
import com.example.data.AccountType
import com.example.data.CreditAccount
import com.example.data.CreditHealthSummary
import com.example.data.CreditScoreEngine
import com.example.ui.components.StatusDotPill
import com.example.ui.components.scoreBandColor
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StatusExcellent
import com.example.ui.theme.StatusFair
import com.example.ui.theme.StatusPoor
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountsScreen(
    accounts: List<CreditAccount>,
    summary: CreditHealthSummary,
    onSaveAccount: (CreditAccount, String?) -> Unit,
    onMarkPaid: (CreditAccount) -> Unit,
    onDeleteAccount: (String) -> Unit,
    onLoadSample: () -> Unit
) {
    var editingAccount by remember { mutableStateOf<CreditAccount?>(null) }
    var showAccountSheet by remember { mutableStateOf(false) }
    var showSimulatorSheet by remember { mutableStateOf(false) }
    var filterMode by remember { mutableStateOf("ALL") }

    val filtered = remember(accounts, filterMode) {
        when (filterMode) {
            "CARDS" -> accounts.filter { it.parsedType.revolving }
            "LOANS" -> accounts.filter { !it.parsedType.revolving }
            "ISSUES" -> accounts.filter { it.hasErrorFlag || it.status != it.reportedStatus || it.parsedStatus == AccountStatus.OVERDUE }
            else -> accounts
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Loans & Credit Cards",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${summary.activeAccounts} Active · ${summary.closedAccounts} Closed",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = { showSimulatorSheet = true },
                        enabled = accounts.isNotEmpty(),
                        modifier = Modifier.testTag("open_simulator_button")
                    ) {
                        Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Simulator")
                    }
                }
            }

            // Summary strip
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SummaryMetric("Total Balance", CreditScoreEngine.formatInr(summary.totalDebt))
                        SummaryMetric("Card Limit", CreditScoreEngine.formatInr(summary.totalRevolvingLimit))
                        SummaryMetric("Utilization", "${summary.utilizationPct}%")
                    }
                }
            }

            // Filter chips
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("ALL" to "All", "CARDS" to "Cards & BNPL", "LOANS" to "Loans", "ISSUES" to "Flagged").forEach { (key, label) ->
                        FilterChip(
                            selected = filterMode == key,
                            onClick = { filterMode = key },
                            label = { Text(label) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CreditCard,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text("No matching accounts", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Tap + to add your credit card or loan, or load a sample portfolio.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (accounts.isEmpty()) {
                                Spacer(Modifier.height(14.dp))
                                Button(onClick = onLoadSample) {
                                    Text("Load Sample Report")
                                }
                            }
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { acc ->
                    AccountDetailCard(
                        account = acc,
                        onEdit = {
                            editingAccount = acc
                            showAccountSheet = true
                        },
                        onDelete = { onDeleteAccount(acc.id) },
                        onMarkPaid = { onMarkPaid(acc) }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingAccount = null
                showAccountSheet = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 92.dp)
                .testTag("add_account_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add loan or credit card")
        }
    }

    if (showAccountSheet) {
        AccountEditorSheet(
            existing = editingAccount,
            onDismiss = { showAccountSheet = false },
            onSave = { updated ->
                onSaveAccount(updated, editingAccount?.id?.takeIf { it.isNotBlank() })
                showAccountSheet = false
            }
        )
    }

    if (showSimulatorSheet) {
        ScoreSimulatorSheet(
            summary = summary,
            onDismiss = { showSimulatorSheet = false }
        )
    }
}

@Composable
private fun SummaryMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun AccountDetailCard(
    account: CreditAccount,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onMarkPaid: () -> Unit
) {
    val hasMismatch = account.status != account.reportedStatus
    val statusColor = when (account.parsedStatus) {
        AccountStatus.ACTIVE -> StatusExcellent
        AccountStatus.CLOSED -> MaterialTheme.colorScheme.onSurfaceVariant
        AccountStatus.OVERDUE -> StatusPoor
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (account.parsedType.revolving) Icons.Rounded.CreditCard else Icons.Rounded.AccountBalance,
                        contentDescription = account.parsedType.label,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = account.lenderName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${account.parsedType.shortLabel} · ${account.accountMask.ifBlank { "No mask" }} · Since ${account.openedYear}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusDotPill(label = account.parsedStatus.label, color = statusColor)
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Balance", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        CreditScoreEngine.formatInr(account.balance),
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column {
                    Text("Limit / Loan", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        CreditScoreEngine.formatInr(account.creditLimit),
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("EMI / Due", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        if (account.emiAmount > 0L) "${CreditScoreEngine.formatInr(account.emiAmount)} (${account.dueDayOfMonth}th)" else "—",
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (account.parsedType.revolving && account.creditLimit > 0L && account.parsedStatus != AccountStatus.CLOSED) {
                Spacer(Modifier.height(10.dp))
                val util = account.utilizationPct
                val barColor = when {
                    util <= 30 -> StatusExcellent
                    util <= 50 -> StatusFair
                    else -> StatusPoor
                }
                LinearProgressIndicator(
                    progress = { (util / 100f).coerceIn(0.03f, 1f) },
                    color = barColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }

            if (hasMismatch || account.hasErrorFlag) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = StatusPoor, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (hasMismatch) {
                            "Bureau mismatch: Actual ${account.parsedStatus.label}, Reported ${account.parsedReportedStatus.label}"
                        } else {
                            account.errorNote.ifBlank { "Error flagged for dispute" }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (account.parsedStatus != AccountStatus.CLOSED && !account.paidThisMonth && account.emiAmount > 0L) {
                    OutlinedButton(onClick = onMarkPaid) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pay EMI")
                    }
                } else {
                    Text(
                        text = if (account.paidThisMonth) "Paid this month" else "${account.onTimePayments} on-time payments",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusExcellent
                    )
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit account", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = "Delete account",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountEditorSheet(
    existing: CreditAccount?,
    onDismiss: () -> Unit,
    onSave: (CreditAccount) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var lender by remember { mutableStateOf(existing?.lenderName.orEmpty()) }
    var mask by remember { mutableStateOf(existing?.accountMask.orEmpty()) }
    var type by remember { mutableStateOf(existing?.parsedType ?: AccountType.CREDIT_CARD) }
    var status by remember { mutableStateOf(existing?.parsedStatus ?: AccountStatus.ACTIVE) }
    var reportedStatus by remember { mutableStateOf(existing?.parsedReportedStatus ?: AccountStatus.ACTIVE) }
    var balance by remember { mutableStateOf(existing?.balance?.toString() ?: "") }
    var limit by remember { mutableStateOf(existing?.creditLimit?.toString() ?: "") }
    var emi by remember { mutableStateOf(existing?.emiAmount?.toString() ?: "") }
    var dueDay by remember { mutableStateOf(existing?.dueDayOfMonth?.toString() ?: "10") }
    var openedYear by remember { mutableStateOf(existing?.openedYear?.toString() ?: "2023") }
    var hasErrorFlag by remember { mutableStateOf(existing?.hasErrorFlag ?: false) }
    var errorNote by remember { mutableStateOf(existing?.errorNote.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existing == null) "Add Loan or Credit Card" else "Edit Account",
                style = MaterialTheme.typography.headlineMedium
            )
            OutlinedTextField(
                value = lender,
                onValueChange = { lender = it },
                label = { Text("Bank / Lender Name (e.g. HDFC Bank)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("account_lender_input")
            )
            OutlinedTextField(
                value = mask,
                onValueChange = { mask = it },
                label = { Text("Last 4 digits (e.g. •••• 4821)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Text("Account Type", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AccountType.entries.forEach { t ->
                    FilterChip(
                        selected = type == t,
                        onClick = { type = t },
                        label = { Text(t.shortLabel) }
                    )
                }
            }
            Text("Your Actual Status", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AccountStatus.entries.forEach { s ->
                    FilterChip(
                        selected = status == s,
                        onClick = { status = s },
                        label = { Text(s.label) }
                    )
                }
            }
            Text("Bureau Reported Status (Spot Mismatch)", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AccountStatus.entries.forEach { s ->
                    FilterChip(
                        selected = reportedStatus == s,
                        onClick = { reportedStatus = s },
                        label = { Text(s.label) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = balance,
                    onValueChange = { balance = it.filter(Char::isDigit) },
                    label = { Text("Balance (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = limit,
                    onValueChange = { limit = it.filter(Char::isDigit) },
                    label = { Text("Limit / Loan (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = emi,
                    onValueChange = { emi = it.filter(Char::isDigit) },
                    label = { Text("Monthly EMI (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = dueDay,
                    onValueChange = { dueDay = it.filter(Char::isDigit) },
                    label = { Text("Due Day (1–31)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = openedYear,
                onValueChange = { openedYear = it.filter(Char::isDigit) },
                label = { Text("Opened Year (e.g. 2022)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Flag an error on this account", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = hasErrorFlag, onCheckedChange = { hasErrorFlag = it })
            }
            if (hasErrorFlag) {
                OutlinedTextField(
                    value = errorNote,
                    onValueChange = { errorNote = it },
                    label = { Text("Describe bureau error") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (validationError != null) {
                Text(validationError.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = {
                    if (lender.isBlank()) {
                        validationError = "Please enter the bank or lender name."
                        return@Button
                    }
                    onSave(
                        CreditAccount(
                            lenderName = lender.trim(),
                            accountMask = mask.trim(),
                            accountType = type.name,
                            status = status.name,
                            reportedStatus = reportedStatus.name,
                            balance = balance.toLongOrNull() ?: 0L,
                            creditLimit = limit.toLongOrNull() ?: 0L,
                            emiAmount = emi.toLongOrNull() ?: 0L,
                            dueDayOfMonth = (dueDay.toLongOrNull() ?: 10L).coerceIn(1L, 31L),
                            openedYear = (openedYear.toLongOrNull() ?: 2023L).coerceIn(1990L, 2030L),
                            onTimePayments = existing?.onTimePayments ?: 12L,
                            missedPayments = existing?.missedPayments ?: 0L,
                            paidThisMonth = existing?.paidThisMonth ?: false,
                            hasErrorFlag = hasErrorFlag,
                            errorNote = if (hasErrorFlag) errorNote.trim() else ""
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_account_button")
            ) {
                Text(if (existing == null) "Save Account" else "Update Account")
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScoreSimulatorSheet(
    summary: CreditHealthSummary,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var targetUtil by remember { mutableFloatStateOf(summary.utilizationPct.toFloat()) }
    var clearOverdue by remember { mutableStateOf(false) }
    var resolveDisputes by remember { mutableStateOf(false) }

    val projected = CreditScoreEngine.simulateScore(
        current = summary,
        targetUtilPct = targetUtil.roundToInt(),
        clearOverdue = clearOverdue,
        resolveDisputes = resolveDisputes
    )
    val delta = projected - summary.score

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Credit Score Simulator", style = MaterialTheme.typography.headlineMedium)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Projected Score", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = projected.toString(),
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 40.sp,
                            color = scoreBandColor(projected)
                        )
                    }
                    StatusDotPill(
                        label = if (delta >= 0) "+$delta pts" else "$delta pts",
                        color = if (delta >= 0) StatusExcellent else StatusPoor
                    )
                }
            }
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Target Card Utilization", style = MaterialTheme.typography.titleSmall)
                    Text("${targetUtil.roundToInt()}%", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = targetUtil,
                    onValueChange = { targetUtil = it },
                    valueRange = 0f..90f
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = summary.overdueAccounts > 0) { clearOverdue = !clearOverdue }
            ) {
                Checkbox(
                    checked = clearOverdue,
                    onCheckedChange = { clearOverdue = it },
                    enabled = summary.overdueAccounts > 0
                )
                Text("Clear overdue accounts (${summary.overdueAccounts} found)")
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = summary.detectedIssues.isNotEmpty()) { resolveDisputes = !resolveDisputes }
            ) {
                Checkbox(
                    checked = resolveDisputes,
                    onCheckedChange = { resolveDisputes = it },
                    enabled = summary.detectedIssues.isNotEmpty()
                )
                Text("Resolve flagged bureau disputes (${summary.detectedIssues.size} found)")
            }
            Text(
                text = "Estimates are directional simulations based on typical Indian credit scoring weights.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Done")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
