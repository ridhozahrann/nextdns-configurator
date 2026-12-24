package id.ridhozahrann.nextdns.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.core.i18n.AppStrings
import id.ridhozahrann.nextdns.data.model.RecreationWindow
import java.util.Locale
import kotlin.math.roundToInt

internal data class PendingConfirm(
    val title: String,
    val message: String,
    val confirmLabel: String,
    val isDestructive: Boolean,
    val onConfirm: () -> Unit,
)

internal data class DayDescriptor(
    val key: String,
    val labelEn: String,
    val labelId: String,
)

internal val WEEK_DAYS = listOf(
    DayDescriptor("monday", "Monday", "Senin"),
    DayDescriptor("tuesday", "Tuesday", "Selasa"),
    DayDescriptor("wednesday", "Wednesday", "Rabu"),
    DayDescriptor("thursday", "Thursday", "Kamis"),
    DayDescriptor("friday", "Friday", "Jumat"),
    DayDescriptor("saturday", "Saturday", "Sabtu"),
    DayDescriptor("sunday", "Sunday", "Minggu"),
)

internal val WEEKDAY_KEYS = listOf("monday", "tuesday", "wednesday", "thursday", "friday")
internal val WEEKEND_KEYS = listOf("saturday", "sunday")

internal val COMMON_TIMEZONES = listOf(
    "Asia/Jakarta",
    "Asia/Makassar",
    "Asia/Jayapura",
    "Asia/Singapore",
    "UTC",
    "Europe/London",
    "Europe/Berlin",
    "America/New_York",
    "America/Los_Angeles",
    "Asia/Tokyo",
    "Australia/Sydney",
)

internal val RETENTION_OPTIONS = listOf(
    3600, 21600, 86400, 604800, 2592000, 7776000, 15552000, 31536000, 63072000,
)

internal val LOCATION_OPTIONS = listOf("ch", "eu", "us")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun <T> LogMetadataDropdown(
    label: String,
    currentDisplay: String,
    options: List<Pair<T, String>>,
    enabled: Boolean = true,
    onSelect: (T) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded && enabled,
        onExpandedChange = { if (enabled) expanded = it },
    ) {
        OutlinedTextField(
            value = currentDisplay,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded && enabled) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(
            expanded = expanded && enabled,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { (value, display) ->
                DropdownMenuItem(
                    text = { Text(display) },
                    onClick = {
                        onSelect(value)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
internal fun RecreationTimeDialog(
    dayLabel: String,
    current: RecreationWindow?,
    strings: AppStrings,
    onSave: (RecreationWindow?) -> Unit,
    onCopyToWeekdays: ((RecreationWindow) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    fun parseHalfHourSlot(raw: String?, fallbackSlot: Int, isEnd: Boolean): Int {
        if (raw.isNullOrBlank()) return fallbackSlot
        val parts = raw.trim().split(":")
        val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 24) ?: return fallbackSlot
        val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        if (h == 24) return if (isEnd) 48 else 0
        val slot = ((h * 60 + m) / 30.0).roundToInt().coerceIn(0, 48)
        return if (isEnd && slot == 0) 48 else slot.coerceIn(if (isEnd) 1 else 0, if (isEnd) 48 else 47)
    }

    var startSlot by remember(dayLabel, current) {
        mutableIntStateOf(parseHalfHourSlot(current?.start, fallbackSlot = 32, isEnd = false))
    }
    var endSlot by remember(dayLabel, current) {
        mutableIntStateOf(parseHalfHourSlot(current?.end, fallbackSlot = 40, isEnd = true))
    }
    val hasError = (startSlot % 48) == (endSlot % 48)

    fun formatDisplay(slot: Int, isEnd: Boolean): String {
        if (isEnd && slot == 48) return strings.recreationMidnightLabel
        val norm = slot % 48
        val h = norm / 2
        val m = if (norm % 2 == 0) 0 else 30
        return String.format(Locale.ROOT, "%02d:%02d", h, m)
    }

    fun formatApi(slot: Int): String {
        val norm = slot % 48
        val h = norm / 2
        val m = if (norm % 2 == 0) 0 else 30
        return String.format(Locale.ROOT, "%02d:%02d:00", h, m)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.recreationDialogTitlePrefix} $dayLabel") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${strings.recreationStartPrefix}: ${formatDisplay(startSlot, isEnd = false)}", fontFamily = FontFamily.Monospace)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = { startSlot = (startSlot + 47) % 48 }) { Text("-30m") }
                        TextButton(onClick = { startSlot = (startSlot + 1) % 48 }) { Text("+30m") }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${strings.recreationEndPrefix}: ${formatDisplay(endSlot, isEnd = true)}", fontFamily = FontFamily.Monospace)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = { endSlot = if (endSlot <= 1) 48 else endSlot - 1 }) { Text("-30m") }
                        TextButton(onClick = { endSlot = if (endSlot >= 48) 1 else endSlot + 1 }) { Text("+30m") }
                    }
                }
                if (hasError) {
                    Text(
                        text = strings.recreationSameTimeError,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onCopyToWeekdays != null) {
                        TextButton(
                            onClick = { onCopyToWeekdays(RecreationWindow(formatApi(startSlot), formatApi(endSlot))) },
                            enabled = !hasError,
                        ) {
                            Text(strings.recreationCopyWeekdays)
                        }
                    } else {
                        Spacer(modifier = Modifier.size(1.dp))
                    }
                    if (current != null) {
                        TextButton(
                            onClick = { onSave(null) },
                        ) {
                            Text(strings.delete, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(RecreationWindow(formatApi(startSlot), formatApi(endSlot))) },
                enabled = !hasError,
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        },
    )
}
