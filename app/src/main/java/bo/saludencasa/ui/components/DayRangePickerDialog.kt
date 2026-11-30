package bo.saludencasa.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import bo.saludencasa.R
import bo.saludencasa.ui.theme.Spacing
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

// The date filter of the professional's history (HU-32) and of the administrator's registry
// (HU-33). Both days the person chooses count. The picker works in UTC midnight, so the
// conversion uses UTC in both directions, as the birth date of the profile does.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayRangePickerDialog(
    initialFirst: LocalDate?,
    initialLast: LocalDate?,
    onDismiss: () -> Unit,
    onApply: (first: LocalDate, last: LocalDate) -> Unit,
) {
    val state =
        rememberDateRangePickerState(
            initialSelectedStartDateMillis = initialFirst?.toUtcMillis(),
            initialSelectedEndDateMillis = initialLast?.toUtcMillis(),
        )

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.scale12),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close_date_picker))
                    }
                    val start = state.selectedStartDateMillis
                    val end = state.selectedEndDateMillis
                    TextButton(
                        onClick = {
                            if (start != null && end != null) onApply(start.toLocalDate(), end.toLocalDate())
                        },
                        enabled = start != null && end != null,
                    ) {
                        Text(text = stringResource(R.string.date_filter_apply))
                    }
                }
                // docs/decisions.md, 2026-11-28, HU-32, the calendar without its headline.
                DateRangePicker(
                    state = state,
                    headline = null,
                    showModeToggle = false,
                    title = {
                        Text(
                            text = stringResource(R.string.date_filter_picker_title),
                            modifier = Modifier.padding(start = Spacing.scale24, top = Spacing.scale16),
                        )
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private fun LocalDate.toUtcMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.toLocalDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
