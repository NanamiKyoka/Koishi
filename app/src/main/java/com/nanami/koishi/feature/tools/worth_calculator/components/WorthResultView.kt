package com.nanami.koishi.feature.tools.worth_calculator.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.foundation.KlickDivider
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.display.KlickKeyValueRow
import com.nanami.klickui.components.display.KlickKeyValueTable
import com.nanami.klickui.components.display.KlickResultCard
import com.nanami.klickui.components.display.KlickStatCard
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.worth_calculator.WorthCalculatorUiState
import com.nanami.koishi.feature.tools.worth_calculator.engine.WorthAssessmentLevel
import com.nanami.koishi.feature.tools.worth_calculator.engine.WorthRecord
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WorthResultView(
    state: WorthCalculatorUiState,
    onSaveClick: () -> Unit,
    onApplyRecord: (WorthRecord) -> Unit,
    onBackToForm: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val record = state.activeDetailRecord
    val result = state.result

    val score = record?.score ?: (result?.score ?: 0.0)
    val assessment = if (record != null) {
        WorthAssessmentLevel.entries.find { it.id == record.assessmentId } ?: WorthAssessmentLevel.AVERAGE
    } else {
        result?.assessment ?: WorthAssessmentLevel.AVERAGE
    }

    val currency = if (record != null) {
        record.salaryText.firstOrNull { !it.isDigit() && it != '.' }?.toString() ?: "¥"
    } else {
        state.selectedCountry.currencySymbol
    }

    val dailySalaryText = record?.dailySalaryText ?: "$currency${String.format(Locale.US, "%.1f", result?.dailySalary ?: 0.0)}"
    val workingDaysText = record?.workingDaysText?.takeIf { it.isNotBlank() }?.let { raw ->
        if (raw.all(Char::isDigit)) stringResource(R.string.worth_days_format, raw) else raw
    } ?: stringResource(
        R.string.worth_days_format,
        String.format(Locale.US, "%.0f", result?.workingDaysPerYear ?: 0.0)
    )
    val effectiveHoursText = record?.effectiveHoursText?.ifBlank { null }
        ?: "${String.format(Locale.US, "%.1f", result?.effectiveDailyHours ?: 0.0)} h"

    val envFactor = record?.environmentFactor ?: (result?.environmentFactor ?: 1.0)
    val eduFactor = record?.educationFactor ?: (result?.educationFactor ?: 1.0)
    val expMultiplier = record?.experienceMultiplier ?: (result?.experienceMultiplier ?: 1.0)
    val adviceList = record?.adviceList ?: (result?.adviceList ?: emptyList())
    val salaryDisplay = record?.salaryText ?: "$currency${state.salaryInput}"

    val dateFormat = remember { SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()) }
    val recordTimeText = remember(record?.timestamp) {
        record?.timestamp?.let { dateFormat.format(Date(it)) }
    }

    val assessmentAccent = assessment.toKlickAccent()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(spacing.pageMargin),
        verticalArrangement = Arrangement.spacedBy(spacing.gutterLg)
    ) {
        if (record != null) {
            KlickSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = KlickTheme.shapes.medium,
                backgroundColor = colors.surface,
                borderColor = colors.outline,
                contentPadding = PaddingValues(horizontal = spacing.gutterLg, vertical = spacing.gutterMd)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KlickText(
                        text = record.title,
                        style = KlickTextStyle.TitleMedium,
                        color = colors.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    recordTimeText?.let {
                        KlickText(
                            text = stringResource(R.string.worth_record_time_format, it),
                            style = KlickTextStyle.LabelSmall,
                            muted = true
                        )
                    }
                }
            }
        }

        KlickStatCard(
            title = stringResource(R.string.worth_score_title),
            value = String.format(Locale.US, "%.2f", score),
            subtitle = "${stringResource(assessment.summaryRes)} · ${stringResource(R.string.worth_input_salary)}: $salaryDisplay",
            trendLabel = stringResource(assessment.titleRes),
            trendAccent = assessmentAccent,
            icon = Icons.Rounded.Functions,
            accent = assessmentAccent,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            KlickStatCard(
                title = stringResource(R.string.worth_metric_daily_salary),
                value = dailySalaryText,
                icon = Icons.Rounded.Payments,
                accent = KlickAccent.Mint,
                modifier = Modifier.weight(1f)
            )
            KlickStatCard(
                title = stringResource(R.string.worth_metric_annual_days),
                value = workingDaysText,
                icon = Icons.Rounded.CalendarMonth,
                accent = KlickAccent.Blue,
                modifier = Modifier.weight(1f)
            )
        }

        KlickKeyValueTable(
            title = stringResource(R.string.worth_factors_breakdown),
            rows = listOf(
                KlickKeyValueRow(
                    key = stringResource(R.string.worth_metric_effective_hours),
                    value = effectiveHoursText
                ),
                KlickKeyValueRow(
                    key = stringResource(R.string.worth_factor_env),
                    value = "${String.format(Locale.US, "%.2f", envFactor)}x"
                ),
                KlickKeyValueRow(
                    key = stringResource(R.string.worth_factor_edu),
                    value = "${String.format(Locale.US, "%.2f", eduFactor)}x"
                ),
                KlickKeyValueRow(
                    key = stringResource(R.string.worth_factor_exp),
                    value = "${String.format(Locale.US, "%.2f", expMultiplier)}x"
                )
            )
        )

        if (adviceList.isNotEmpty()) {
            KlickResultCard(
                title = stringResource(R.string.worth_analysis_advice_title)
            ) {
                adviceList.forEachIndexed { index, adviceRes ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = spacing.gutterXs),
                        horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(colors.accents.electricPurple)
                                .border(1.dp, colors.outline, CircleShape)
                        )
                        KlickText(
                            text = stringResource(adviceRes),
                            style = KlickTextStyle.BodyMedium,
                            color = colors.onSurface
                        )
                    }
                    if (index < adviceList.lastIndex) {
                        KlickDivider(
                            thickness = 1.dp,
                            color = colors.outline.copy(alpha = 0.16f)
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
        ) {
            if (record == null) {
                KlickButton(
                    text = stringResource(R.string.worth_save_record),
                    onClick = onSaveClick,
                    variant = KlickButtonVariant.Primary,
                    leadingIcon = Icons.Rounded.BookmarkAdd,
                    modifier = Modifier.fillMaxWidth()
                )
                KlickButton(
                    text = stringResource(R.string.worth_recalculate),
                    onClick = onBackToForm,
                    variant = KlickButtonVariant.Surface,
                    leadingIcon = Icons.Rounded.Tune,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                KlickButton(
                    text = stringResource(R.string.worth_apply_to_form),
                    onClick = { onApplyRecord(record) },
                    variant = KlickButtonVariant.Primary,
                    leadingIcon = Icons.Rounded.EditNote,
                    modifier = Modifier.fillMaxWidth()
                )
                KlickButton(
                    text = stringResource(R.string.worth_back_to_form),
                    onClick = onBackToForm,
                    variant = KlickButtonVariant.Surface,
                    leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(modifier = Modifier.height(spacing.gutterLg))
    }
}

fun WorthAssessmentLevel.toKlickAccent(): KlickAccent = when (this) {
    WorthAssessmentLevel.TERRIBLE,
    WorthAssessmentLevel.POOR -> KlickAccent.Coral

    WorthAssessmentLevel.AVERAGE -> KlickAccent.Yellow
    WorthAssessmentLevel.GOOD -> KlickAccent.Blue
    WorthAssessmentLevel.GREAT -> KlickAccent.Mint
    WorthAssessmentLevel.EXCELLENT,
    WorthAssessmentLevel.PERFECT -> KlickAccent.ElectricPurple
}
