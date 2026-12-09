package com.nanami.koishi.feature.tools.date_time_calculator

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import com.nanami.klickui.components.foundation.KlickIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.overlays.KlickBottomDrawer
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.display.KlickEmptyState
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.lists.KlickListItem
import com.nanami.klickui.components.overlays.KlickDialogActions
import com.nanami.klickui.components.overlays.KlickModalDialog
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.controls.KlickSwitch
import com.nanami.klickui.components.navigation.KlickTabRow
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.controls.KlickTextField
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.components.display.KlickResultCard
import com.nanami.klickui.components.controls.KlickStepperInput
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.feature.tools.date_time_calculator.engine.DateOperation
import com.nanami.koishi.feature.tools.date_time_calculator.engine.DateTimeCalculatorEngine
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

private enum class DateTarget {
    INTERVAL_START,
    INTERVAL_END,
    ARITHMETIC_BASE,
    AGE_BIRTH,
    AGE_TARGET,
    TIME_ZONE
}

private enum class TimeTarget {
    INTERVAL_START,
    INTERVAL_END,
    ARITHMETIC_BASE,
    TIME_ZONE
}

@Composable
fun DateTimeCalculatorRoute(
    viewModel: DateTimeCalculatorViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DateTimeCalculatorScreen(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
fun DateTimeCalculatorScreen(
    uiState: DateTimeCalculatorUiState,
    onEvent: (DateTimeCalculatorUiEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    var dateTarget by remember { mutableStateOf<DateTarget?>(null) }
    var cachedDateTarget by remember { mutableStateOf<DateTarget?>(null) }
    var timeTarget by remember { mutableStateOf<TimeTarget?>(null) }
    var cachedTimeTarget by remember { mutableStateOf<TimeTarget?>(null) }
    var cachedTimeZoneTarget by remember { mutableStateOf<TimeZoneTarget?>(null) }

    if (dateTarget != null) cachedDateTarget = dateTarget
    if (timeTarget != null) cachedTimeTarget = timeTarget
    if (uiState.timeZonePickerTarget != null) cachedTimeZoneTarget = uiState.timeZonePickerTarget

    val tabLabels = DateTimeMode.entries.map { stringResource(it.labelRes) }

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.date_time_calculator_title),
                onNavigateBack = onBack,
                navigationDescription = stringResource(R.string.btn_back)
            )
        }
    ) { paddingValues ->
        AdaptiveContentWidth(
            maxWidth = 840.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterSm)
                ) {
                    KlickTabRow(
                        tabs = tabLabels,
                        selectedIndex = DateTimeMode.entries.indexOf(uiState.mode),
                        accent = KlickAccent.ElectricPurple,
                        onSelect = { index ->
                            onEvent(DateTimeCalculatorUiEvent.OnModeSelected(DateTimeMode.entries[index]))
                        }
                    )
                }

                uiState.inputErrorRes?.let { errorRes ->
                    KlickText(
                        text = stringResource(errorRes),
                        style = KlickTextStyle.BodyMedium,
                        color = colors.accents.coral,
                        modifier = Modifier.padding(horizontal = spacing.pageMargin, vertical = spacing.gutterSm)
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = spacing.pageMargin,
                        end = spacing.pageMargin,
                        top = spacing.gutterSm,
                        bottom = 32.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
                ) {
                    item(key = "content") {
                        when (uiState.mode) {
                            DateTimeMode.INTERVAL -> IntervalSection(
                                uiState = uiState,
                                onEvent = onEvent,
                                onPickDate = { dateTarget = it },
                                onPickTime = { timeTarget = it }
                            )
                            DateTimeMode.ARITHMETIC -> ArithmeticSection(
                                uiState = uiState,
                                onEvent = onEvent,
                                onPickDate = { dateTarget = it },
                                onPickTime = { timeTarget = it }
                            )
                            DateTimeMode.AGE -> AgeSection(
                                uiState = uiState,
                                onEvent = onEvent,
                                onPickDate = { dateTarget = it }
                            )
                            DateTimeMode.TIME_ZONE -> TimeZoneSection(
                                uiState = uiState,
                                onEvent = onEvent,
                                onPickDate = { dateTarget = it },
                                onPickTime = { timeTarget = it }
                            )
                        }
                    }
                }
            }
        }
    }

    cachedDateTarget?.let { target ->
        CalculatorDatePickerDialog(
            visible = dateTarget != null,
            initialDate = initialDate(target, uiState),
            onConfirm = { date ->
                onDateSelected(target, date, onEvent)
                dateTarget = null
            },
            onDismiss = { dateTarget = null }
        )
    }

    cachedTimeTarget?.let { target ->
        CalculatorTimePickerDialog(
            visible = timeTarget != null,
            initialTime = initialTime(target, uiState),
            onConfirm = { time ->
                onTimeSelected(target, time, onEvent)
                timeTarget = null
            },
            onDismiss = { timeTarget = null }
        )
    }

    cachedTimeZoneTarget?.let { target ->
        TimeZonePickerSheet(
            visible = uiState.timeZonePickerTarget != null,
            timeZoneIds = uiState.timeZoneIds,
            selectedZoneId = if (target == TimeZoneTarget.SOURCE) {
                uiState.timeZoneSourceId
            } else {
                uiState.timeZoneTargetId
            },
            onSelect = { zoneId ->
                val event = if (target == TimeZoneTarget.SOURCE) {
                    DateTimeCalculatorUiEvent.OnTimeZoneSourceChange(zoneId)
                } else {
                    DateTimeCalculatorUiEvent.OnTimeZoneTargetChange(zoneId)
                }
                onEvent(event)
                onEvent(DateTimeCalculatorUiEvent.OnDismissTimeZonePicker)
            },
            onDismiss = { onEvent(DateTimeCalculatorUiEvent.OnDismissTimeZonePicker) }
        )
    }
}

@Composable
private fun IntervalSection(
    uiState: DateTimeCalculatorUiState,
    onEvent: (DateTimeCalculatorUiEvent) -> Unit,
    onPickDate: (DateTarget) -> Unit,
    onPickTime: (TimeTarget) -> Unit
) {
    val spacing = KlickTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)) {
        InputCard {
            DateField(
                label = stringResource(R.string.date_time_calculator_start_date),
                value = uiState.intervalStartDate,
                onClick = { onPickDate(DateTarget.INTERVAL_START) }
            )
            DateField(
                label = stringResource(R.string.date_time_calculator_end_date),
                value = uiState.intervalEndDate,
                onClick = { onPickDate(DateTarget.INTERVAL_END) }
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                KlickText(
                    text = stringResource(R.string.date_time_calculator_include_time),
                    style = KlickTextStyle.TitleMedium
                )
                KlickSwitch(
                    checked = uiState.intervalIncludeTime,
                    onCheckedChange = {
                        onEvent(DateTimeCalculatorUiEvent.OnIntervalIncludeTimeChange(it))
                    },
                    checkedAccent = KlickAccent.ElectricPurple
                )
            }
            if (uiState.intervalIncludeTime) {
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd)) {
                    TimeField(
                        label = stringResource(R.string.date_time_calculator_start_date),
                        value = uiState.intervalStartTime,
                        onClick = { onPickTime(TimeTarget.INTERVAL_START) },
                        modifier = Modifier.weight(1f)
                    )
                    TimeField(
                        label = stringResource(R.string.date_time_calculator_end_date),
                        value = uiState.intervalEndTime,
                        onClick = { onPickTime(TimeTarget.INTERVAL_END) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (uiState.intervalPeriodText.isNotEmpty()) {
            KlickResultCard(title = stringResource(R.string.date_time_calculator_interval_result_title)) {
                KlickText(
                    text = uiState.intervalPeriodText,
                    style = KlickTextStyle.HeadlineMedium,
                    fontFamily = FontFamily.Monospace,
                    fontFeatureSettings = "tnum"
                )
                Spacer(modifier = Modifier.height(6.dp))
                KlickText(
                    text = uiState.intervalTotalText,
                    style = KlickTextStyle.BodyMedium,
                    muted = true
                )
                if (uiState.intervalWarning.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    KlickText(
                        text = uiState.intervalWarning,
                        style = KlickTextStyle.BodyMedium,
                        color = KlickTheme.colors.accents.coral
                    )
                }
            }
        }
    }
}

@Composable
private fun ArithmeticSection(
    uiState: DateTimeCalculatorUiState,
    onEvent: (DateTimeCalculatorUiEvent) -> Unit,
    onPickDate: (DateTarget) -> Unit,
    onPickTime: (TimeTarget) -> Unit
) {
    val spacing = KlickTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)) {
        InputCard {
            DateField(
                label = stringResource(R.string.date_time_calculator_base_date),
                value = uiState.arithmeticBaseDate,
                onClick = { onPickDate(DateTarget.ARITHMETIC_BASE) }
            )
            TimeField(
                label = stringResource(R.string.date_time_calculator_time),
                value = uiState.arithmeticBaseTime,
                onClick = { onPickTime(TimeTarget.ARITHMETIC_BASE) }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)) {
                KlickChip(
                    label = stringResource(R.string.date_time_calculator_operation_add),
                    selected = uiState.arithmeticOperation == DateOperation.ADD,
                    selectedAccent = KlickAccent.ElectricPurple,
                    onClick = {
                        onEvent(DateTimeCalculatorUiEvent.OnArithmeticOperationChange(DateOperation.ADD))
                    }
                )
                KlickChip(
                    label = stringResource(R.string.date_time_calculator_operation_subtract),
                    selected = uiState.arithmeticOperation == DateOperation.SUBTRACT,
                    selectedAccent = KlickAccent.ElectricPurple,
                    onClick = {
                        onEvent(DateTimeCalculatorUiEvent.OnArithmeticOperationChange(DateOperation.SUBTRACT))
                    }
                )
            }
            ArithmeticFieldRow(
                leftField = ArithmeticField.YEARS,
                leftValue = uiState.arithmeticYears,
                rightField = ArithmeticField.MONTHS,
                rightValue = uiState.arithmeticMonths,
                onEvent = onEvent
            )
            ArithmeticFieldRow(
                leftField = ArithmeticField.WEEKS,
                leftValue = uiState.arithmeticWeeks,
                rightField = ArithmeticField.DAYS,
                rightValue = uiState.arithmeticDays,
                onEvent = onEvent
            )
            ArithmeticFieldRow(
                leftField = ArithmeticField.HOURS,
                leftValue = uiState.arithmeticHours,
                rightField = ArithmeticField.MINUTES,
                rightValue = uiState.arithmeticMinutes,
                onEvent = onEvent
            )
        }

        if (uiState.arithmeticDateText.isNotEmpty()) {
            KlickResultCard(title = stringResource(R.string.date_time_calculator_arithmetic_result_title)) {
                KlickText(
                    text = if (uiState.arithmeticTimeText.isNotEmpty()) {
                        "${uiState.arithmeticDateText} ${uiState.arithmeticTimeText}"
                    } else {
                        uiState.arithmeticDateText
                    },
                    style = KlickTextStyle.HeadlineMedium,
                    fontFamily = FontFamily.Monospace,
                    fontFeatureSettings = "tnum"
                )
                Spacer(modifier = Modifier.height(6.dp))
                KlickText(
                    text = uiState.arithmeticWeekdayText,
                    style = KlickTextStyle.BodyMedium,
                    muted = true
                )
            }
        }
    }
}

@Composable
private fun AgeSection(
    uiState: DateTimeCalculatorUiState,
    onEvent: (DateTimeCalculatorUiEvent) -> Unit,
    onPickDate: (DateTarget) -> Unit
) {
    val spacing = KlickTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)) {
        InputCard {
            DateField(
                label = stringResource(R.string.date_time_calculator_birth_date),
                value = uiState.ageBirthDate,
                onClick = { onPickDate(DateTarget.AGE_BIRTH) }
            )
            DateField(
                label = stringResource(R.string.date_time_calculator_target_date),
                value = uiState.ageTargetDate,
                onClick = { onPickDate(DateTarget.AGE_TARGET) }
            )
            KlickButton(
                text = stringResource(R.string.date_time_calculator_today),
                variant = KlickButtonVariant.Ghost,
                borderWidth = 1.dp,
                onClick = {
                    onEvent(DateTimeCalculatorUiEvent.OnAgeTargetDateChange(LocalDate.now().toString()))
                }
            )
        }

        if (uiState.ageText.isNotEmpty()) {
            KlickResultCard(title = stringResource(R.string.date_time_calculator_age_result_title)) {
                KlickText(
                    text = uiState.ageText,
                    style = KlickTextStyle.HeadlineMedium
                )
                Spacer(modifier = Modifier.height(6.dp))
                KlickText(
                    text = uiState.ageTotalDaysText,
                    style = KlickTextStyle.BodyMedium,
                    muted = true
                )
                Spacer(modifier = Modifier.height(4.dp))
                KlickText(
                    text = uiState.ageNextBirthdayText,
                    style = KlickTextStyle.BodyMedium
                )
                KlickText(
                    text = uiState.ageCountdownText,
                    style = KlickTextStyle.LabelLarge,
                    color = KlickTheme.colors.accents.electricPurple
                )
            }
        }
    }
}

@Composable
private fun TimeZoneSection(
    uiState: DateTimeCalculatorUiState,
    onEvent: (DateTimeCalculatorUiEvent) -> Unit,
    onPickDate: (DateTarget) -> Unit,
    onPickTime: (TimeTarget) -> Unit
) {
    val spacing = KlickTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)) {
        InputCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TimeZoneField(
                    label = stringResource(R.string.date_time_calculator_timezone_source),
                    zoneId = uiState.timeZoneSourceId,
                    onClick = { onEvent(DateTimeCalculatorUiEvent.OnOpenTimeZonePicker(TimeZoneTarget.SOURCE)) },
                    modifier = Modifier.weight(1f)
                )
                KlickIconButton(
                    icon = Icons.Rounded.SwapHoriz,
                    contentDescription = stringResource(R.string.date_time_calculator_swap_timezone),
                    backgroundColor = KlickTheme.colors.accents.yellow,
                    onClick = { onEvent(DateTimeCalculatorUiEvent.OnSwapTimeZones) }
                )
                TimeZoneField(
                    label = stringResource(R.string.date_time_calculator_timezone_target),
                    zoneId = uiState.timeZoneTargetId,
                    onClick = { onEvent(DateTimeCalculatorUiEvent.OnOpenTimeZonePicker(TimeZoneTarget.TARGET)) },
                    modifier = Modifier.weight(1f)
                )
            }
            DateField(
                label = stringResource(R.string.date_time_calculator_date),
                value = uiState.timeZoneDate,
                onClick = { onPickDate(DateTarget.TIME_ZONE) }
            )
            TimeField(
                label = stringResource(R.string.date_time_calculator_time),
                value = uiState.timeZoneTime,
                onClick = { onPickTime(TimeTarget.TIME_ZONE) }
            )
        }

        if (uiState.timeZoneResultTimeText.isNotEmpty()) {
            KlickResultCard(title = stringResource(R.string.date_time_calculator_timezone_result_title)) {
                KlickText(
                    text = "${uiState.timeZoneResultDateText} ${uiState.timeZoneResultTimeText}",
                    style = KlickTextStyle.HeadlineMedium,
                    fontFamily = FontFamily.Monospace,
                    fontFeatureSettings = "tnum"
                )
                Spacer(modifier = Modifier.height(6.dp))
                KlickText(
                    text = uiState.timeZoneTargetId,
                    style = KlickTextStyle.BodyMedium,
                    muted = true
                )
                Spacer(modifier = Modifier.height(4.dp))
                KlickText(
                    text = uiState.timeZoneOffsetText,
                    style = KlickTextStyle.BodyMedium
                )
                KlickText(
                    text = uiState.timeZoneDayChangeText,
                    style = KlickTextStyle.BodyMedium
                )
            }
        }
    }
}

@Composable
private fun ArithmeticFieldRow(
    leftField: ArithmeticField,
    leftValue: String,
    rightField: ArithmeticField,
    rightValue: String,
    onEvent: (DateTimeCalculatorUiEvent) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(KlickTheme.spacing.gutterMd)) {
        ArithmeticField(
            field = leftField,
            value = leftValue,
            onEvent = onEvent,
            modifier = Modifier.weight(1f)
        )
        ArithmeticField(
            field = rightField,
            value = rightValue,
            onEvent = onEvent,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ArithmeticField(
    field: ArithmeticField,
    value: String,
    onEvent: (DateTimeCalculatorUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    KlickTextField(
        value = value,
        onValueChange = { onEvent(DateTimeCalculatorUiEvent.OnArithmeticValueChange(field, it)) },
        modifier = modifier,
        label = arithmeticFieldLabel(field),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
    )
}

@Composable
private fun arithmeticFieldLabel(field: ArithmeticField): String = stringResource(
    when (field) {
        ArithmeticField.YEARS -> R.string.date_time_calculator_unit_years
        ArithmeticField.MONTHS -> R.string.date_time_calculator_unit_months
        ArithmeticField.WEEKS -> R.string.date_time_calculator_unit_weeks
        ArithmeticField.DAYS -> R.string.date_time_calculator_unit_days
        ArithmeticField.HOURS -> R.string.date_time_calculator_unit_hours
        ArithmeticField.MINUTES -> R.string.date_time_calculator_unit_minutes
    }
)

@Composable
private fun InputCard(content: @Composable ColumnScope.() -> Unit) {
    KlickSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = KlickTheme.colors.surface,
        contentPadding = PaddingValues(KlickTheme.spacing.gutterLg)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(KlickTheme.spacing.gutterMd),
            content = content
        )
    }
}

@Composable
private fun DateField(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    KlickSurface(
        modifier = modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.medium,
        backgroundColor = KlickTheme.colors.canvas,
        shadowEnabled = false,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                KlickText(
                    text = label,
                    style = KlickTextStyle.LabelSmall,
                    muted = true
                )
                KlickText(
                    text = formattedDate(value),
                    style = KlickTextStyle.TitleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            KlickIcon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = stringResource(R.string.date_time_calculator_select_date)
            )
        }
    }
}

@Composable
private fun TimeField(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    KlickSurface(
        modifier = modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.medium,
        backgroundColor = KlickTheme.colors.canvas,
        shadowEnabled = false,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                KlickText(
                    text = label,
                    style = KlickTextStyle.LabelSmall,
                    muted = true
                )
                KlickText(
                    text = value,
                    style = KlickTextStyle.TitleMedium,
                    fontFamily = FontFamily.Monospace,
                    fontFeatureSettings = "tnum"
                )
            }
            KlickIcon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = stringResource(R.string.date_time_calculator_select_time)
            )
        }
    }
}

@Composable
private fun TimeZoneField(
    label: String,
    zoneId: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    KlickSurface(
        modifier = modifier,
        shape = KlickTheme.shapes.medium,
        backgroundColor = KlickTheme.colors.canvas,
        shadowEnabled = false,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            KlickText(
                text = label,
                style = KlickTextStyle.LabelSmall,
                muted = true
            )
            KlickText(
                text = zoneId,
                style = KlickTextStyle.TitleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CalculatorDatePickerDialog(
    visible: Boolean,
    initialDate: LocalDate,
    onConfirm: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    var selectedDate by remember(visible, initialDate) { mutableStateOf(initialDate) }
    var displayedMonth by remember(visible, initialDate) { mutableStateOf(YearMonth.from(initialDate)) }

    KlickModalDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = selectedDate.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)),
        actions = KlickDialogActions(
            confirmText = stringResource(R.string.dialog_confirm),
            dismissText = stringResource(R.string.dialog_cancel),
            confirmAccent = KlickAccent.ElectricPurple,
            onConfirm = { onConfirm(selectedDate) },
        )
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)) {
            KlickStepperInput(
                value = displayedMonth.year,
                onValueChange = { year ->
                    displayedMonth = YearMonth.of(year.coerceIn(1900, 2100), displayedMonth.monthValue)
                    val maxDay = displayedMonth.lengthOfMonth()
                    selectedDate = LocalDate.of(displayedMonth.year, displayedMonth.monthValue, selectedDate.dayOfMonth.coerceAtMost(maxDay))
                },
                valueRange = 1900..2100
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                KlickIconButton(
                    icon = Icons.Rounded.ChevronLeft,
                    contentDescription = null,
                    size = 34.dp,
                    iconSize = 18.dp,
                    onClick = { displayedMonth = displayedMonth.minusMonths(1) }
                )
                KlickText(
                    text = displayedMonth.format(DateTimeFormatter.ofPattern("yyyy / MM", locale)),
                    style = KlickTextStyle.TitleMedium,
                    fontFamily = FontFamily.Monospace
                )
                KlickIconButton(
                    icon = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    size = 34.dp,
                    iconSize = 18.dp,
                    onClick = { displayedMonth = displayedMonth.plusMonths(1) }
                )
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                DayOfWeek.entries.forEach { dayOfWeek ->
                    KlickText(
                        text = dayOfWeek.getDisplayName(TextStyle.NARROW, locale),
                        style = KlickTextStyle.LabelSmall,
                        muted = true,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            val firstDayOffset = displayedMonth.atDay(1).dayOfWeek.value - 1
            val daysInMonth = displayedMonth.lengthOfMonth()
            val totalCells = ((firstDayOffset + daysInMonth + 6) / 7) * 7
            val rows = totalCells / 7

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(rows) { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        repeat(7) { dayOfWeekIndex ->
                            val cellIndex = week * 7 + dayOfWeekIndex
                            val dayNumber = cellIndex - firstDayOffset + 1
                            if (dayNumber in 1..daysInMonth) {
                                val cellDate = displayedMonth.atDay(dayNumber)
                                val isSelected = cellDate == selectedDate
                                KlickSurface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp),
                                    shape = CircleShape,
                                    backgroundColor = if (isSelected) colors.accents.electricPurple else colors.canvas,
                                    borderWidth = if (isSelected) KlickTheme.elevation.borderWidth else 0.dp,
                                    shadowEnabled = isSelected,
                                    onClick = { selectedDate = cellDate },
                                    contentAlignment = Alignment.Center
                                ) {
                                    KlickText(
                                        text = dayNumber.toString(),
                                        style = KlickTextStyle.LabelMedium,
                                        color = if (isSelected) colors.contentColorFor(colors.accents.electricPurple) else colors.onSurface,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalculatorTimePickerDialog(
    visible: Boolean,
    initialTime: LocalTime,
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit
) {
    var hour by remember(visible, initialTime) { mutableIntStateOf(initialTime.hour) }
    var minute by remember(visible, initialTime) { mutableIntStateOf(initialTime.minute) }

    KlickModalDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.date_time_calculator_select_time),
        actions = KlickDialogActions(
            confirmText = stringResource(R.string.dialog_confirm),
            dismissText = stringResource(R.string.dialog_cancel),
            confirmAccent = KlickAccent.ElectricPurple,
            onConfirm = { onConfirm(LocalTime.of(hour, minute)) },
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(KlickTheme.spacing.gutterMd),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            KlickText(
                text = String.format(Locale.US, "%02d:%02d", hour, minute),
                style = KlickTextStyle.HeadlineLarge,
                fontFamily = FontFamily.Monospace,
                fontFeatureSettings = "tnum"
            )
            KlickStepperInput(
                value = hour,
                onValueChange = { hour = it },
                valueRange = 0..23,
                label = stringResource(R.string.date_time_calculator_unit_hours)
            )
            KlickStepperInput(
                value = minute,
                onValueChange = { minute = it },
                valueRange = 0..59,
                label = stringResource(R.string.date_time_calculator_unit_minutes)
            )
        }
    }
}

@Composable
private fun TimeZonePickerSheet(
    visible: Boolean,
    timeZoneIds: List<String>,
    selectedZoneId: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember(visible) { mutableStateOf("") }
    val filteredIds = remember(timeZoneIds, query) {
        if (query.isBlank()) {
            timeZoneIds
        } else {
            timeZoneIds.filter { it.contains(query, ignoreCase = true) }
        }
    }

    KlickBottomDrawer(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.date_time_calculator_select_timezone)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp),
            verticalArrangement = Arrangement.spacedBy(KlickTheme.spacing.gutterSm)
        ) {
            KlickTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = stringResource(R.string.date_time_calculator_search_timezone),
                leadingIcon = {
                    KlickIcon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                singleLine = true
            )
            if (filteredIds.isEmpty()) {
                KlickEmptyState(
                    subtitle = stringResource(R.string.date_time_calculator_no_timezone),
                    accent = KlickAccent.ElectricPurple,
                    bordered = false
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    contentPadding = PaddingValues(
                        end = KlickTheme.elevation.shadowOffset,
                        bottom = KlickTheme.spacing.gutterMd
                    ),
                    verticalArrangement = Arrangement.spacedBy(KlickTheme.spacing.gutterSm)
                ) {
                    items(filteredIds, key = { it }) { zoneId ->
                        val selected = zoneId == selectedZoneId
                        KlickListItem(
                            headline = zoneId,
                            supportingText = zoneOffsetLabel(zoneId),
                            selected = selected,
                            accent = KlickAccent.ElectricPurple,
                            trailing = if (selected) {
                                {
                                    KlickIcon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            } else {
                                null
                            },
                            onClick = { onSelect(zoneId) }
                        )
                    }
                }
            }
        }
    }
}

private fun initialDate(target: DateTarget, state: DateTimeCalculatorUiState): LocalDate {
    val value = when (target) {
        DateTarget.INTERVAL_START -> state.intervalStartDate
        DateTarget.INTERVAL_END -> state.intervalEndDate
        DateTarget.ARITHMETIC_BASE -> state.arithmeticBaseDate
        DateTarget.AGE_BIRTH -> state.ageBirthDate
        DateTarget.AGE_TARGET -> state.ageTargetDate
        DateTarget.TIME_ZONE -> state.timeZoneDate
    }
    return DateTimeCalculatorEngine.parseDate(value) ?: LocalDate.now()
}

private fun initialTime(target: TimeTarget, state: DateTimeCalculatorUiState): LocalTime {
    val value = when (target) {
        TimeTarget.INTERVAL_START -> state.intervalStartTime
        TimeTarget.INTERVAL_END -> state.intervalEndTime
        TimeTarget.ARITHMETIC_BASE -> state.arithmeticBaseTime
        TimeTarget.TIME_ZONE -> state.timeZoneTime
    }
    return DateTimeCalculatorEngine.parseTime(value) ?: LocalTime.MIDNIGHT
}

private fun onDateSelected(
    target: DateTarget,
    date: LocalDate,
    onEvent: (DateTimeCalculatorUiEvent) -> Unit
) {
    val event = when (target) {
        DateTarget.INTERVAL_START -> DateTimeCalculatorUiEvent.OnIntervalStartDateChange(date.toString())
        DateTarget.INTERVAL_END -> DateTimeCalculatorUiEvent.OnIntervalEndDateChange(date.toString())
        DateTarget.ARITHMETIC_BASE -> DateTimeCalculatorUiEvent.OnArithmeticBaseDateChange(date.toString())
        DateTarget.AGE_BIRTH -> DateTimeCalculatorUiEvent.OnAgeBirthDateChange(date.toString())
        DateTarget.AGE_TARGET -> DateTimeCalculatorUiEvent.OnAgeTargetDateChange(date.toString())
        DateTarget.TIME_ZONE -> DateTimeCalculatorUiEvent.OnTimeZoneDateChange(date.toString())
    }
    onEvent(event)
}

private fun onTimeSelected(
    target: TimeTarget,
    time: LocalTime,
    onEvent: (DateTimeCalculatorUiEvent) -> Unit
) {
    val text = time.format(DateTimeFormatter.ofPattern("HH:mm"))
    val event = when (target) {
        TimeTarget.INTERVAL_START -> DateTimeCalculatorUiEvent.OnIntervalStartTimeChange(text)
        TimeTarget.INTERVAL_END -> DateTimeCalculatorUiEvent.OnIntervalEndTimeChange(text)
        TimeTarget.ARITHMETIC_BASE -> DateTimeCalculatorUiEvent.OnArithmeticBaseTimeChange(text)
        TimeTarget.TIME_ZONE -> DateTimeCalculatorUiEvent.OnTimeZoneTimeChange(text)
    }
    onEvent(event)
}

@Composable
private fun formattedDate(value: String): String {
    val date = DateTimeCalculatorEngine.parseDate(value) ?: return value.ifBlank { "—" }
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    return date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
}

@Composable
private fun zoneOffsetLabel(zoneId: String): String {
    val offset = runCatching {
        ZoneId.of(zoneId).rules.getOffset(Instant.now())
    }.getOrNull() ?: ZoneOffset.UTC
    val id = offset.id
    val text = if (id == "Z") "+00:00" else id
    return stringResource(R.string.date_time_calculator_timezone_offset_format, text)
}
