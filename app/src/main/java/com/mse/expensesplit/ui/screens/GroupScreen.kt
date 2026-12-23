package com.mse.expensesplit.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.mse.expensesplit.data.Expense
import com.mse.expensesplit.data.Group
import com.mse.expensesplit.data.GroupStore
import com.mse.expensesplit.data.SettlementCalculator
import com.mse.expensesplit.ui.components.NumberInput
import com.mse.expensesplit.ui.components.PrimaryButton
import com.mse.expensesplit.ui.components.SecondaryButton
import com.mse.expensesplit.ui.components.SelectInput
import com.mse.expensesplit.ui.components.TextInput
import com.mse.expensesplit.ui.theme.Dimens
import java.util.Locale

private const val ERROR_TITLE = "Enter an expense title."
private const val ERROR_AMOUNT = "Enter a whole amount greater than zero."
private const val ERROR_PAYER = "Select who paid."
private const val ERROR_PARTICIPANTS = "Select at least one participant."
private const val ERROR_MEMBER = "Enter a name to add a member."

/**
 * One open group: its members, expenses, and settlement result showing
 * who should pay whom. Opened by tapping a group row on the home list.
 */
@Composable
fun GroupScreen(
    groupId: String,
    onBack: () -> Unit = {}
) {
    val group = GroupStore.groupById(groupId)

    if (group == null) {
        Scaffold(
            topBar = { GroupTopBar(title = "Group", onBack = onBack) }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("Group not found", style = MaterialTheme.typography.bodyLarge)
            }
        }
        return
    }

    var showReceipt by rememberSaveable(groupId) {
        mutableStateOf(group.expenses.isNotEmpty())
    }

    if (showReceipt) {
        ReceiptScreen(
            group = group,
            onBack = onBack,
            onAddExpense = { showReceipt = false }
        )
    } else {
        AddExpenseScreen(
            group = group,
            onBack = onBack,
            onShowReceipt = { showReceipt = true },
            onSaved = { showReceipt = true }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GroupTopBar(
    title: String,
    onBack: () -> Unit,
    action: (@Composable () -> Unit)? = null
) {
    TopAppBar(
        title = {
            Text(text = title, style = MaterialTheme.typography.titleLarge)
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back"
                )
            }
        },
        actions = { action?.invoke() },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
            actionIconContentColor = MaterialTheme.colorScheme.primary
        )
    )
}

@Composable
private fun AddExpenseScreen(
    group: Group,
    onBack: () -> Unit,
    onShowReceipt: () -> Unit,
    onSaved: () -> Unit
) {
    Scaffold(
        topBar = {
            GroupTopBar(
                title = "Add expense",
                onBack = onBack,
                action = {
                    TextButton(onClick = onShowReceipt) {
                        Text(text = "Receipt")
                    }
                }
            )
        }
    ) { padding ->
        AddExpenseForm(
            group = group,
            onSaved = onSaved,
            modifier = Modifier.padding(padding)
        )
    }
}

@Composable
private fun AddExpenseForm(
    group: Group,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier
) {
    var title by rememberSaveable { mutableStateOf("") }
    var amountText by rememberSaveable { mutableStateOf("") }
    var payerId by rememberSaveable { mutableStateOf<String?>(null) }
    var participantIds by rememberSaveable { mutableStateOf(listOf<String>()) }
    var memberName by rememberSaveable { mutableStateOf("") }

    var titleError by rememberSaveable { mutableStateOf<String?>(null) }
    var amountError by rememberSaveable { mutableStateOf<String?>(null) }
    var payerError by rememberSaveable { mutableStateOf<String?>(null) }
    var participantsError by rememberSaveable { mutableStateOf<String?>(null) }
    var memberError by rememberSaveable { mutableStateOf<String?>(null) }

    val selectedPayerName = group.members.firstOrNull { it.id == payerId }?.name
    val scrollState = rememberScrollState()

    fun addMember() {
        val trimmedName = memberName.trim()
        if (trimmedName.isEmpty()) {
            memberError = ERROR_MEMBER
        } else {
            GroupStore.addMember(group.id, trimmedName)
            memberName = ""
            memberError = null
        }
    }

    fun saveExpense() {
        val trimmedTitle = title.trim()
        val newTitleError = if (trimmedTitle.isEmpty()) ERROR_TITLE else null

        val amount = normalizeDigits(amountText).toLongOrNull()?.takeIf { it > 0L }
        val newAmountError = if (amount == null) ERROR_AMOUNT else null

        val payer = group.members.firstOrNull { it.id == payerId }
        val newPayerError = if (payer == null) ERROR_PAYER else null

        val selectedParticipants = group.members
            .map { it.id }
            .filter { it in participantIds }
        val newParticipantsError = if (selectedParticipants.isEmpty()) ERROR_PARTICIPANTS else null

        // "Save expense" only validates the four expense fields; member errors stay untouched.
        titleError = newTitleError
        amountError = newAmountError
        payerError = newPayerError
        participantsError = newParticipantsError

        if (newTitleError == null && amount != null && payer != null && newParticipantsError == null) {
            GroupStore.addExpense(
                groupId = group.id,
                expense = Expense(
                    title = trimmedTitle,
                    amount = amount,
                    paidById = payer.id,
                    participantIds = selectedParticipants
                )
            )
            title = ""
            amountText = ""
            payerId = null
            participantIds = emptyList()
            memberName = ""
            titleError = null
            amountError = null
            payerError = null
            participantsError = null
            memberError = null
            onSaved()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = Dimens.ScreenPadding)
                .padding(top = Dimens.spacingMd, bottom = Dimens.spacingLg),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
        ) {
            Text(
                text = group.name,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs)) {
                TextInput(
                    label = "Expense title",
                    value = title,
                    onValueChange = {
                        title = it
                        titleError = null
                    }
                )
                InlineError(text = titleError, alignToLabel = true)
            }

            Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs)) {
                NumberInput(
                    label = "Amount (tomans)",
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        amountError = null
                    }
                )
                InlineError(text = amountError, alignToLabel = true)
            }

            Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs)) {
                SelectInput(
                    label = "Payer",
                    options = group.members.map { it.name },
                    selectedOption = selectedPayerName ?: "Select a payer",
                    onOptionSelected = { selectedName ->
                        payerId = group.members.firstOrNull { it.name == selectedName }?.id
                        payerError = null
                    }
                )
                InlineError(text = payerError, alignToLabel = true)
            }

            Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs)) {
                Text(
                    text = "Split among",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Split equally among selected members.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column {
                group.members.forEach { member ->
                    val checked = member.id in participantIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                participantIds = if (checked) {
                                    participantIds - member.id
                                } else {
                                    participantIds + member.id
                                }
                                participantsError = null
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { nowChecked ->
                                participantIds = if (nowChecked) {
                                    participantIds + member.id
                                } else {
                                    participantIds - member.id
                                }
                                participantsError = null
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = MaterialTheme.colorScheme.primary,
                                checkmarkColor = MaterialTheme.colorScheme.onPrimary,
                                uncheckedColor = if (participantsError != null) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        )
                        Text(
                            text = member.name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (participantsError != null) {
                Text(
                    text = participantsError.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs)
                ) {
                    TextInput(
                        label = "Member name",
                        value = memberName,
                        onValueChange = {
                            memberName = it
                            memberError = null
                        }
                    )
                    InlineError(text = memberError, alignToLabel = true)
                }
                SecondaryButton(
                    text = "Add member",
                    onClick = { addMember() },
                    modifier = Modifier.padding(top = Dimens.spacingXs)
                )
            }
        }

        Surface(color = MaterialTheme.colorScheme.surface) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Dimens.ScreenPadding)
            ) {
                PrimaryButton(
                    text = "Save expense",
                    onClick = { saveExpense() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ReceiptScreen(
    group: Group,
    onBack: () -> Unit,
    onAddExpense: () -> Unit
) {
    Scaffold(
        topBar = { GroupTopBar(title = "Receipt", onBack = onBack) },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Dimens.ScreenPadding)
                ) {
                    PrimaryButton(
                        text = "Add expense",
                        onClick = onAddExpense,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    ) { padding ->
        ReceiptContent(group = group, modifier = Modifier.padding(padding))
    }
}

@Composable
private fun ReceiptContent(
    group: Group,
    modifier: Modifier = Modifier
) {
    val total = group.expenses.sumOf { it.amount }
    val transfers = SettlementCalculator.calculateTransfers(group.members, group.expenses)
    val namesById = group.members.associate { it.id to it.name }
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = Dimens.ScreenPadding)
            .padding(top = Dimens.spacingMd, bottom = Dimens.spacingLg),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingLg)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Dimens.spacingMd),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs)
            ) {
                Text(text = group.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Total spent",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${formatAmount(total)} tomans",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)) {
            Text(
                text = "Expenses",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (group.expenses.isEmpty()) {
                StatusCard("No expenses yet. Add the first expense to see who pays whom.")
            } else {
                group.expenses.forEach { expense ->
                    val payerName = namesById[expense.paidById] ?: "Unknown"
                    val participantCount = expense.participantIds.size
                    val participantLabel = if (participantCount == 1) "participant" else "participants"

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Dimens.RowHeight)
                                .padding(
                                    horizontal = Dimens.spacingSm + Dimens.spacingXs,
                                    vertical = Dimens.spacingSm
                                ),
                            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = expense.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Paid by $payerName · $participantCount $participantLabel",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${formatAmount(expense.amount)} tomans",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)) {
            Text(
                text = "Who pays whom",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Payments that settle all balances.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            when {
                group.expenses.isEmpty() -> {
                    StatusCard("No payments to settle yet.")
                }

                transfers.isEmpty() -> {
                    StatusCard("All settled up — no payments needed.")
                }

                else -> {
                    transfers.forEach { transfer ->
                        val fromName = namesById[transfer.fromId] ?: "Unknown"
                        val toName = namesById[transfer.toId] ?: "Unknown"

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = Dimens.spacingSm + Dimens.spacingXs,
                                        vertical = Dimens.spacingSm + Dimens.spacingXs
                                    ),
                                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$fromName pays $toName",
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${formatAmount(transfer.amount)} tomans",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusCard(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Text(
            text = text,
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.spacingMd),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun InlineError(
    text: String?,
    alignToLabel: Boolean
) {
    if (text != null) {
        Text(
            text = text,
            modifier = if (alignToLabel) {
                Modifier.padding(start = Dimens.spacingMd)
            } else {
                Modifier
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.error
        )
    }
}

private fun normalizeDigits(input: String): String = buildString(input.length) {
    for (ch in input) {
        when (ch) {
            in '۰'..'۹' -> append('0' + (ch - '۰'))
            in '٠'..'٩' -> append('0' + (ch - '٠'))
            else -> append(ch)
        }
    }
}

private fun formatAmount(amount: Long): String = String.format(Locale.US, "%,d", amount)
