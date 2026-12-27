package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.ui.window.DialogProperties
import com.example.core.CsvImportExport
import com.example.core.CsvParsedRow
import com.example.core.MoneyMath
import com.example.data.local.AccountEntity
import com.example.i18n.HisabStrings
import com.example.ui.HisabUiState
import com.example.ui.components.HisabText
import com.example.ui.components.HoldToConfirmButton
import com.example.ui.theme.LocalHisabExtraColors
import java.util.UUID

@Composable
internal fun SetPinDialog(
    strings: HisabStrings,
    hasExistingPin: Boolean,
    onDismiss: () -> Unit,
    onConfirmPin: (String) -> Unit,
) {
    val extra = LocalHisabExtraColors.current
    var pin by remember { mutableStateOf("") }
    var showValidationError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth(0.92f).widthIn(max = 460.dp),
        containerColor = extra.elevated,
        title = {
            HisabText(
                text = if (hasExistingPin) strings.changePin else strings.setPin,
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            OutlinedTextField(
                value = pin,
                onValueChange = { raw ->
                    pin = raw.filter { it.isDigit() }.take(4)
                    if (showValidationError && pin.length == 4) showValidationError = false
                },
                label = { HisabText(strings.appLockPin, style = MaterialTheme.typography.bodySmall) },
                singleLine = true,
                isError = showValidationError,
                supportingText = if (showValidationError) {
                    { HisabText(strings.pinFourDigitsError, style = MaterialTheme.typography.labelSmall, color = extra.expense) }
                } else null,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = ImeAction.Done,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_pin_input"),
            )
        },
        confirmButton = {
            TextButton(
                modifier = Modifier.testTag("settings_pin_save_button"),
                onClick = {
                    if (pin.length == 4) {
                        onConfirmPin(pin)
                        onDismiss()
                    } else {
                        showValidationError = true
                    }
                },
            ) {
                HisabText(strings.save, style = MaterialTheme.typography.labelLarge, color = extra.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                HisabText(strings.cancel, style = MaterialTheme.typography.labelLarge, color = extra.textSecondary)
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AddAccountDialog(
    strings: HisabStrings,
    defaultCurrency: String,
    onDismiss: () -> Unit,
    onSaveAccount: (AccountEntity) -> Unit,
) {
    val extra = LocalHisabExtraColors.current
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("BANK") }
    var openBal by remember { mutableStateOf("0") }
    var limitText by remember { mutableStateOf("0") }
    var showNameError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth(0.92f).widthIn(max = 460.dp),
        containerColor = extra.elevated,
        title = { HisabText(strings.addAccount, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (showNameError && it.isNotBlank()) showNameError = false
                    },
                    label = { HisabText(strings.accountName, style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    isError = showNameError,
                    supportingText = if (showNameError) {
                        { HisabText(strings.accountNameRequired, style = MaterialTheme.typography.labelSmall, color = extra.expense) }
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_account_name_input"),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("CASH", "BKASH", "NAGAD", "ROCKET", "BANK", "SAVINGS", "CREDIT_CARD").forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = { HisabText(t, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        )
                    }
                }
                OutlinedTextField(
                    value = openBal,
                    onValueChange = { openBal = it },
                    label = { HisabText(strings.openingBalance, style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (type == "CREDIT_CARD") {
                    OutlinedTextField(
                        value = limitText,
                        onValueChange = { limitText = it },
                        label = { HisabText(strings.creditLimit, style = MaterialTheme.typography.bodySmall) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                modifier = Modifier.testTag("save_account_button"),
                onClick = {
                    if (name.isBlank()) {
                        showNameError = true
                        return@TextButton
                    }
                    onSaveAccount(
                        AccountEntity(
                            id = "acc_${UUID.randomUUID().toString().take(8)}",
                            name = name.trim(),
                            accountType = type,
                            currency = defaultCurrency,
                            openingBalanceMinor = MoneyMath.parseToMinorUnits(openBal) ?: 0L,
                            creditLimitMinor = MoneyMath.parseToMinorUnits(limitText) ?: 0L,
                        )
                    )
                    onDismiss()
                },
            ) {
                HisabText(strings.save, style = MaterialTheme.typography.labelLarge, color = extra.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                HisabText(strings.cancel, style = MaterialTheme.typography.labelLarge, color = extra.textSecondary)
            }
        },
    )
}

@Composable
internal fun CsvImportDialog(
    state: HisabUiState,
    onDismiss: () -> Unit,
    onImportCsv: (List<CsvParsedRow>, String) -> Unit,
) {
    val s = state.strings
    val extra = LocalHisabExtraColors.current
    var csvText by remember { mutableStateOf("") }
    val existingSigs = remember(state.transactions) {
        state.transactions.map { "|${it.txType}|${it.amountMinor}|${it.description}" }.toSet()
    }
    val parsed = remember(csvText) {
        CsvImportExport.parseCsvRows(csvText, existingSigs, state.prefs.defaultCurrency)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth(0.92f).widthIn(max = 460.dp),
        containerColor = extra.elevated,
        title = { HisabText(s.csvImportCenter, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = csvText,
                    onValueChange = { csvText = it },
                    label = { HisabText(s.pasteCsvRows, style = MaterialTheme.typography.bodySmall) },
                    placeholder = { HisabText("Date,Type,Amount,Currency,Category,Description,Merchant", style = MaterialTheme.typography.bodySmall) },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
                HisabText(
                    text = "${s.importPreview}: ${parsed.size} (${parsed.count { it.isDuplicate }} ${s.duplicatesSkipped})",
                    style = MaterialTheme.typography.labelMedium,
                    color = extra.textSecondary,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = parsed.isNotEmpty(),
                onClick = {
                    val accId = state.accounts.firstOrNull()?.id ?: return@TextButton
                    onImportCsv(parsed, accId)
                    onDismiss()
                },
            ) {
                HisabText(s.importConfirm, style = MaterialTheme.typography.labelLarge, color = extra.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                HisabText(s.cancel, style = MaterialTheme.typography.labelLarge, color = extra.textSecondary)
            }
        },
    )
}

@Composable
internal fun DeleteDataConfirmDialog(
    strings: HisabStrings,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit,
) {
    val extra = LocalHisabExtraColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth(0.92f).widthIn(max = 460.dp),
        containerColor = extra.elevated,
        title = { HisabText(strings.deleteAccount, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column {
                HisabText(strings.deleteAccountConfirm, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(10.dp))
                HisabText(
                    text = strings.holdToConfirmHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = extra.textSecondary,
                )
                Spacer(Modifier.height(14.dp))
                HoldToConfirmButton(
                    text = strings.holdToDelete,
                    onConfirmed = onConfirmDelete,
                    testTag = "delete_all_hold_confirm_button",
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                HisabText(strings.cancel, style = MaterialTheme.typography.labelLarge, color = extra.textSecondary)
            }
        },
    )
}
