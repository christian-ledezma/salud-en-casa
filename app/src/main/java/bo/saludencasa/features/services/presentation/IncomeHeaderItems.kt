package bo.saludencasa.features.services.presentation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import bo.saludencasa.R
import bo.saludencasa.core.util.formatBob
import bo.saludencasa.core.util.formatDayMonth
import bo.saludencasa.core.util.formatDayMonthYear
import bo.saludencasa.features.services.domain.model.DayRange
import bo.saludencasa.features.services.domain.model.Income
import bo.saludencasa.features.services.domain.model.IncomePeriod
import bo.saludencasa.features.services.domain.model.PaymentMark
import bo.saludencasa.ui.components.AmountLabelTone
import bo.saludencasa.ui.theme.SaludEnCasaTheme
import bo.saludencasa.ui.theme.Spacing
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

// docs/decisions.md, 2026-11-28, HU-32: the filter, the summary and the payment label of
// the professional's «Mis atenciones».
@Composable
internal fun PeriodFilter(
    header: IncomeHeader,
    onSelectPeriod: (IncomePeriod) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pickerOpen by rememberSaveable { mutableStateOf(false) }
    val locale = LocalConfiguration.current.locales[0]
    val custom = header.period as? IncomePeriod.Custom

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.scale8),
    ) {
        PeriodChip(
            label = stringResource(R.string.my_attentions_period_all),
            selected = header.period == IncomePeriod.All,
            onClick = { onSelectPeriod(IncomePeriod.All) },
        )
        PeriodChip(
            label = stringResource(R.string.my_attentions_period_this_month),
            selected = header.period == IncomePeriod.ThisMonth,
            onClick = { onSelectPeriod(IncomePeriod.ThisMonth) },
        )
        PeriodChip(
            label = stringResource(R.string.my_attentions_period_previous_month),
            selected = header.period == IncomePeriod.PreviousMonth,
            onClick = { onSelectPeriod(IncomePeriod.PreviousMonth) },
        )
        PeriodChip(
            label =
                custom?.let {
                    stringResource(
                        R.string.my_attentions_period_custom,
                        formatDayMonth(it.range.first, locale),
                        formatDayMonth(it.range.last, locale),
                    )
                } ?: stringResource(R.string.my_attentions_period_choose),
            selected = custom != null,
            onClick = { pickerOpen = true },
        )
    }

    if (pickerOpen) {
        RangePickerDialog(
            initial = custom?.range,
            onDismiss = { pickerOpen = false },
            onApply = { range ->
                pickerOpen = false
                onSelectPeriod(IncomePeriod.Custom(range))
            },
        )
    }
}

@Composable
private fun PeriodChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text = label) },
        leadingIcon =
            if (selected) {
                { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(Spacing.scale16)) }
            } else {
                null
            },
    )
}

// The picker works in UTC midnight, so the conversion uses UTC in both directions, as
// the birth date of the profile does.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RangePickerDialog(
    initial: DayRange?,
    onDismiss: () -> Unit,
    onApply: (DayRange) -> Unit,
) {
    val state =
        rememberDateRangePickerState(
            initialSelectedStartDateMillis = initial?.first?.toUtcMillis(),
            initialSelectedEndDateMillis = initial?.last?.toUtcMillis(),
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
                            if (start != null && end != null) {
                                onApply(DayRange(start.toLocalDate(), end.toLocalDate()))
                            }
                        },
                        enabled = start != null && end != null,
                    ) {
                        Text(text = stringResource(R.string.my_attentions_period_apply))
                    }
                }
                // docs/decisions.md, 2026-11-28, HU-32, the calendar without its headline.
                DateRangePicker(
                    state = state,
                    headline = null,
                    showModeToggle = false,
                    title = {
                        Text(
                            text = stringResource(R.string.my_attentions_period_picker_title),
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

@Composable
internal fun IncomeSummaryCard(
    header: IncomeHeader,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val days = header.days
    val title =
        if (days == null) {
            stringResource(R.string.my_attentions_income_all_title)
        } else {
            stringResource(
                R.string.my_attentions_income_range_title,
                if (days.first.year == days.last.year) {
                    formatDayMonth(days.first, locale)
                } else {
                    formatDayMonthYear(days.first, locale)
                },
                formatDayMonthYear(days.last, locale),
            )
        }

    val onContainer = MaterialTheme.colorScheme.onSecondaryContainer
    // docs/decisions.md, 2026-11-28, HU-32: the fill sets the summary apart from the cards, and
    // on it the deep green keeps the contrast of normal text that the card's green does not.
    val collected = SaludEnCasaTheme.statusColors.onPositiveContainer

    Card(
        modifier = modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = onContainer,
            ),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.cardPadding),
            verticalArrangement = Arrangement.spacedBy(Spacing.scale8),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.scale8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_payments),
                    contentDescription = null,
                    tint = onContainer,
                    modifier = Modifier.size(Spacing.scale20),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = onContainer,
                    modifier = Modifier.weight(1f),
                )
            }
            IncomeFigure(
                label = stringResource(R.string.attention_payment_mark_collected),
                value = formatBob(header.income.collectedBob, locale),
                color = collected,
                labelColor = collected,
            )
            IncomeFigure(
                label = stringResource(R.string.attention_payment_mark_to_collect),
                value = formatBob(header.income.toCollectBob, locale),
                color = onContainer,
                labelColor = onContainer,
            )
            Text(
                text = stringResource(R.string.my_attentions_income_note),
                style = MaterialTheme.typography.bodySmall,
                color = onContainer,
            )
        }
    }
}

// The figure drops below its label when both do not fit on one line, at 200 % on 320 dp.
@Composable
private fun IncomeFigure(
    label: String,
    value: String,
    color: Color,
    labelColor: Color,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.labelLarge, color = labelColor)
        Text(text = value, style = MaterialTheme.typography.titleLarge, color = color)
    }
}

@Composable
internal fun EmptyInRange(
    onShowAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(top = Spacing.scale8),
        verticalArrangement = Arrangement.spacedBy(Spacing.scale8),
    ) {
        Text(
            text = stringResource(R.string.my_attentions_empty_in_range_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = stringResource(R.string.my_attentions_empty_in_range_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(onClick = onShowAll, modifier = Modifier.fillMaxWidth()) {
            Text(text = stringResource(R.string.my_attentions_show_all))
        }
    }
}

@StringRes
internal fun PaymentMark.labelRes(): Int? =
    when (this) {
        PaymentMark.COLLECTED -> R.string.attention_payment_mark_collected
        PaymentMark.TO_COLLECT -> R.string.attention_payment_mark_to_collect
        PaymentMark.TO_CONFIRM -> R.string.attention_payment_mark_to_confirm
        PaymentMark.IN_REVIEW -> R.string.attention_payment_mark_in_review
        PaymentMark.NOT_PAID -> R.string.attention_payment_mark_not_paid
        PaymentMark.NONE -> null
    }

internal fun PaymentMark.labelTone(): AmountLabelTone =
    when (this) {
        PaymentMark.COLLECTED -> {
            AmountLabelTone.POSITIVE
        }

        PaymentMark.NOT_PAID -> {
            AmountLabelTone.NEGATIVE
        }

        PaymentMark.TO_COLLECT,
        PaymentMark.TO_CONFIRM,
        PaymentMark.IN_REVIEW,
        PaymentMark.NONE,
        -> {
            AmountLabelTone.NEUTRAL
        }
    }

internal val previewIncome =
    IncomeHeader(
        period = IncomePeriod.All,
        days = null,
        income =
            Income(
                collectedBob = BigDecimal("175.00"),
                toCollectBob = BigDecimal("55.00"),
            ),
    )
