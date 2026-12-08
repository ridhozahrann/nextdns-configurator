package id.ridhozahrann.nextdns.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.core.i18n.AppStrings
import id.ridhozahrann.nextdns.core.i18n.LocalStrings
import id.ridhozahrann.nextdns.core.storage.StoredAccountSummary
import kotlinx.coroutines.launch

private const val ACCOUNT_MIN_API_KEY_LENGTH = 16

fun accountDisplayLabel(
    account: StoredAccountSummary,
    index: Int,
    totalCount: Int,
    strings: AppStrings,
): String {
    if (account.label.isNotBlank()) return account.label
    if (totalCount <= 1) return strings.defaultAccountLabel
    return "${strings.accountLabelPrefix} ${index + 1}"
}

@Composable
fun AddAccountDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (label: String, apiKey: String, onError: (String) -> Unit, onSuccess: () -> Unit) -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val strings = LocalStrings.current
    val coroutineScope = rememberCoroutineScope()

    var labelInput by remember { mutableStateOf("") }
    var apiKeyInput by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun submit() {
        val cleanedKey = apiKeyInput.filterNot { it.isWhitespace() }
        if (cleanedKey.length < ACCOUNT_MIN_API_KEY_LENGTH) {
            errorMessage = strings.authApiKeyTooShort
            return
        }
        errorMessage = null
        apiKeyInput = cleanedKey
        onConfirm(
            labelInput.trim(),
            cleanedKey,
            { err -> errorMessage = err },
            { onDismiss() },
        )
    }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text(strings.addAccountTitle) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = strings.addAccountSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                TextButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://my.nextdns.io/account")),
                            )
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.openNextDnsAccount,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }

                OutlinedTextField(
                    value = labelInput,
                    onValueChange = {
                        labelInput = it.filterNot { ch -> ch == '\n' || ch == '\r' }.take(32)
                        errorMessage = null
                    },
                    label = {
                        Text(
                            text = strings.accountLabelOptionalField,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    placeholder = {
                        Text(
                            text = strings.accountLabelPlaceholder,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    singleLine = true,
                    enabled = !isBusy,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = {
                        apiKeyInput = it.filterNot { ch -> ch == '\n' || ch == '\r' }
                        errorMessage = null
                    },
                    label = {
                        Text(
                            text = strings.apiKeyLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    placeholder = {
                        Text(
                            text = strings.apiKeyPlaceholder,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                        )
                    },
                    trailingIcon = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(end = 2.dp),
                        ) {
                            IconButton(
                                enabled = !isBusy,
                                onClick = {
                                    coroutineScope.launch {
                                        val clipEntry = clipboard.getClipEntry()
                                        val pasted = clipEntry?.clipData
                                            ?.takeIf { it.itemCount > 0 }
                                            ?.getItemAt(0)
                                            ?.coerceToText(context)
                                            ?.toString()
                                            ?.filterNot { it.isWhitespace() }
                                            .orEmpty()
                                        if (pasted.isNotEmpty()) {
                                            apiKeyInput = pasted
                                            errorMessage = null
                                        }
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentPaste,
                                    contentDescription = strings.pasteApiKeyDesc,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(onClick = { showKey = !showKey }) {
                                Icon(
                                    imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showKey) strings.hideKeyDesc else strings.showKeyDesc,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    },
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    enabled = !isBusy,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (apiKeyInput.isNotBlank() && !isBusy) {
                                submit()
                            }
                        },
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                errorMessage?.let { msg ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { submit() },
                enabled = apiKeyInput.isNotBlank() && !isBusy,
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.connecting)
                } else {
                    Text(strings.addAccountAction)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy,
            ) {
                Text(strings.cancel)
            }
        },
    )
}

@Composable
fun RenameAccountDialog(
    initialLabel: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (label: String, onError: (String) -> Unit, onSuccess: () -> Unit) -> Unit,
) {
    val strings = LocalStrings.current
    var labelInput by remember(initialLabel) { mutableStateOf(initialLabel) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text(strings.renameAccountTitle) },
        text = {
            OutlinedTextField(
                value = labelInput,
                onValueChange = {
                    labelInput = it.filterNot { ch -> ch == '\n' || ch == '\r' }.take(32)
                    errorMessage = null
                },
                label = { Text(strings.accountLabelField) },
                placeholder = { Text(strings.accountLabelPlaceholder) },
                isError = errorMessage != null,
                supportingText = errorMessage?.let { err -> { Text(err) } },
                singleLine = true,
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = labelInput.trim()
                    if (trimmed.isEmpty()) {
                        errorMessage = strings.accountLabelEmptyError
                    } else {
                        onConfirm(
                            trimmed,
                            { err -> errorMessage = err },
                            { onDismiss() },
                        )
                    }
                },
                enabled = !isBusy,
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy,
            ) {
                Text(strings.cancel)
            }
        },
    )
}

@Composable
fun RemoveAccountConfirmDialog(
    accountLabel: String,
    isLastAccount: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val strings = LocalStrings.current
    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text("${strings.removeAccountTitle} ($accountLabel)") },
        text = {
            Text(
                if (isLastAccount) strings.removeLastAccountMessage else strings.removeAccountMessage,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) {
                Text(if (isLastAccount) strings.logoutConfirm else strings.delete)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy,
            ) {
                Text(strings.cancel)
            }
        },
    )
}
