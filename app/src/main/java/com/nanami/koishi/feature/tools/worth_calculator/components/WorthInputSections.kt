package com.nanami.koishi.feature.tools.worth_calculator.components

import androidx.compose.foundation.clickable
import com.nanami.koishi.core.designsystem.component.KoishiShadowSafeAnimatedVisibility
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Restaurant
import com.nanami.klickui.components.foundation.KlickIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.foundation.KlickDivider
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.controls.KlickSwitch
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.controls.KlickTextField
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.controls.KlickDropdown
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.worth_calculator.WorthCalculatorUiEvent
import com.nanami.koishi.feature.tools.worth_calculator.WorthCalculatorUiState
import com.nanami.koishi.feature.tools.worth_calculator.engine.CanteenQuality
import com.nanami.koishi.feature.tools.worth_calculator.engine.CityTier
import com.nanami.koishi.feature.tools.worth_calculator.engine.DegreeType
import com.nanami.koishi.feature.tools.worth_calculator.engine.JobStability
import com.nanami.koishi.feature.tools.worth_calculator.engine.LeadershipRelation
import com.nanami.koishi.feature.tools.worth_calculator.engine.SchoolTier
import com.nanami.koishi.feature.tools.worth_calculator.engine.ShuttleQuality
import com.nanami.koishi.feature.tools.worth_calculator.engine.TeamAtmosphere
import com.nanami.koishi.feature.tools.worth_calculator.engine.WorkEnvironment
import com.nanami.koishi.feature.tools.worth_calculator.engine.WorkYears
import com.nanami.koishi.feature.tools.worth_calculator.engine.WorthCountries

@Composable
fun SalaryAndRegionSection(
    state: WorthCalculatorUiState,
    onEvent: (WorthCalculatorUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val context = LocalContext.current
    var countryExpanded by remember { mutableStateOf(false) }

    KlickSurface(
        modifier = modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        contentPadding = PaddingValues(spacing.gutterLg)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            SectionTitle(title = stringResource(R.string.worth_section_salary_region))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd),
                verticalAlignment = Alignment.Top
            ) {
                KlickTextField(
                    value = state.salaryInput,
                    onValueChange = { onEvent(WorthCalculatorUiEvent.OnSalaryChange(it)) },
                    label = stringResource(R.string.worth_input_salary),
                    leadingIcon = {
                        KlickText(
                            text = state.selectedCountry.currencySymbol,
                            style = KlickTextStyle.LabelMedium,
                            muted = true
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )

                KlickDropdown(
                    options = WorthCountries.supportedCountries,
                    selectedOption = state.selectedCountry,
                    onOptionSelected = { onEvent(WorthCalculatorUiEvent.OnCountryChange(it)) },
                    optionLabel = { country ->
                        "${context.getString(country.nameRes)} (${country.currencySymbol} · PPP ${country.pppFactor})"
                    },
                    label = stringResource(R.string.worth_input_country),
                    accent = KlickAccent.ElectricPurple,
                    expanded = countryExpanded,
                    onExpandedChange = { countryExpanded = it },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun WorkScheduleSection(
    state: WorthCalculatorUiState,
    onEvent: (WorthCalculatorUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickSurface(
        modifier = modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        contentPadding = PaddingValues(spacing.gutterLg)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            SectionTitle(title = stringResource(R.string.worth_section_schedule))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterMd)
            ) {
                ScheduleNumberField(
                    value = state.workDaysPerWeek,
                    onValueChange = { onEvent(WorthCalculatorUiEvent.OnWorkDaysChange(it)) },
                    label = stringResource(R.string.worth_input_work_days),
                    unit = stringResource(R.string.worth_unit_day_per_week),
                    modifier = Modifier.weight(1f)
                )

                ScheduleNumberField(
                    value = state.wfhDaysPerWeek,
                    onValueChange = { onEvent(WorthCalculatorUiEvent.OnWfhDaysChange(it)) },
                    label = stringResource(R.string.worth_input_wfh_days),
                    unit = stringResource(R.string.worth_unit_day_per_week),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                ScheduleNumberField(
                    value = state.annualLeave,
                    onValueChange = { onEvent(WorthCalculatorUiEvent.OnAnnualLeaveChange(it)) },
                    label = stringResource(R.string.worth_input_annual_leave),
                    unit = stringResource(R.string.worth_unit_day),
                    modifier = Modifier.weight(1f)
                )

                ScheduleNumberField(
                    value = state.publicHolidays,
                    onValueChange = { onEvent(WorthCalculatorUiEvent.OnPublicHolidaysChange(it)) },
                    label = stringResource(R.string.worth_input_public_holidays),
                    unit = stringResource(R.string.worth_unit_day),
                    modifier = Modifier.weight(1f)
                )

                ScheduleNumberField(
                    value = state.paidSickLeave,
                    onValueChange = { onEvent(WorthCalculatorUiEvent.OnPaidSickLeaveChange(it)) },
                    label = stringResource(R.string.worth_input_paid_sick_leave),
                    unit = stringResource(R.string.worth_unit_day),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                ScheduleNumberField(
                    value = state.workHours,
                    onValueChange = { onEvent(WorthCalculatorUiEvent.OnWorkHoursChange(it)) },
                    label = stringResource(R.string.worth_input_daily_work_hours),
                    unit = "h",
                    modifier = Modifier.weight(1f)
                )

                ScheduleNumberField(
                    value = state.commuteHours,
                    onValueChange = { onEvent(WorthCalculatorUiEvent.OnCommuteHoursChange(it)) },
                    label = stringResource(R.string.worth_input_daily_commute),
                    unit = "h",
                    modifier = Modifier.weight(1f)
                )

                ScheduleNumberField(
                    value = state.restTime,
                    onValueChange = { onEvent(WorthCalculatorUiEvent.OnRestTimeChange(it)) },
                    label = stringResource(R.string.worth_input_daily_rest),
                    unit = "h",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ScheduleNumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    unit: String,
    modifier: Modifier = Modifier
) {
    KlickTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        trailingIcon = {
            KlickText(
                text = unit,
                style = KlickTextStyle.LabelSmall,
                muted = true
            )
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EnvironmentAndTeamSection(
    state: WorthCalculatorUiState,
    onEvent: (WorthCalculatorUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickSurface(
        modifier = modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        contentPadding = PaddingValues(spacing.gutterLg)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            SectionTitle(title = stringResource(R.string.worth_section_environment_team))

            SubItemTitle(title = stringResource(R.string.worth_label_job_stability))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                JobStability.entries.forEach { item ->
                    KlickChip(
                        label = stringResource(item.labelRes),
                        selected = state.jobStability == item,
                        selectedAccent = KlickAccent.ElectricPurple,
                        onClick = { onEvent(WorthCalculatorUiEvent.OnJobStabilityChange(item)) }
                    )
                }
            }

            SubItemTitle(title = stringResource(R.string.worth_label_city_tier))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                CityTier.entries.forEach { item ->
                    KlickChip(
                        label = stringResource(item.labelRes),
                        selected = state.cityTier == item,
                        selectedAccent = KlickAccent.ElectricPurple,
                        onClick = { onEvent(WorthCalculatorUiEvent.OnCityTierChange(item)) }
                    )
                }
            }

            SubItemTitle(title = stringResource(R.string.worth_label_work_environment))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                WorkEnvironment.entries.forEach { item ->
                    KlickChip(
                        label = stringResource(item.labelRes),
                        selected = state.workEnvironment == item,
                        selectedAccent = KlickAccent.ElectricPurple,
                        onClick = { onEvent(WorthCalculatorUiEvent.OnWorkEnvironmentChange(item)) }
                    )
                }
            }

            SubItemTitle(title = stringResource(R.string.worth_label_leadership))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                LeadershipRelation.entries.forEach { item ->
                    KlickChip(
                        label = stringResource(item.labelRes),
                        selected = state.leadership == item,
                        selectedAccent = KlickAccent.ElectricPurple,
                        onClick = { onEvent(WorthCalculatorUiEvent.OnLeadershipChange(item)) }
                    )
                }
            }

            SubItemTitle(title = stringResource(R.string.worth_label_teamwork))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                TeamAtmosphere.entries.forEach { item ->
                    KlickChip(
                        label = stringResource(item.labelRes),
                        selected = state.teamwork == item,
                        selectedAccent = KlickAccent.ElectricPurple,
                        onClick = { onEvent(WorthCalculatorUiEvent.OnTeamworkChange(item)) }
                    )
                }
            }

            KlickDivider(
                thickness = 1.dp,
                color = colors.outline.copy(alpha = 0.2f)
            )

            WorthSwitchRow(
                icon = Icons.Rounded.Home,
                label = stringResource(R.string.worth_label_hometown),
                checked = state.isHometown,
                onCheckedChange = { onEvent(WorthCalculatorUiEvent.OnIsHometownChange(it)) }
            )

            WorthSwitchRow(
                icon = Icons.Rounded.DirectionsBus,
                label = stringResource(R.string.worth_label_shuttle),
                checked = state.hasShuttle,
                onCheckedChange = { onEvent(WorthCalculatorUiEvent.OnHasShuttleChange(it)) }
            )

            KoishiShadowSafeAnimatedVisibility(visible = state.hasShuttle) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                    verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                ) {
                    ShuttleQuality.entries.forEach { item ->
                        KlickChip(
                            label = stringResource(item.labelRes),
                            selected = state.shuttleQuality == item,
                            selectedAccent = KlickAccent.Mint,
                            onClick = { onEvent(WorthCalculatorUiEvent.OnShuttleQualityChange(item)) }
                        )
                    }
                }
            }

            WorthSwitchRow(
                icon = Icons.Rounded.Restaurant,
                label = stringResource(R.string.worth_label_canteen),
                checked = state.hasCanteen,
                onCheckedChange = { onEvent(WorthCalculatorUiEvent.OnHasCanteenChange(it)) }
            )

            KoishiShadowSafeAnimatedVisibility(visible = state.hasCanteen) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                    verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                ) {
                    CanteenQuality.entries.forEach { item ->
                        KlickChip(
                            label = stringResource(item.labelRes),
                            selected = state.canteenQuality == item,
                            selectedAccent = KlickAccent.Mint,
                            onClick = { onEvent(WorthCalculatorUiEvent.OnCanteenQualityChange(item)) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorthSwitchRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onCheckedChange(!checked) }
            )
            .padding(vertical = spacing.gutterXs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm)
        ) {
            KlickIcon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.onSurface,
                modifier = Modifier.size(20.dp)
            )
            KlickText(
                text = label,
                style = KlickTextStyle.BodyMedium,
                color = colors.onSurface
            )
        }
        KlickSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            checkedAccent = KlickAccent.ElectricPurple
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EducationAndExperienceSection(
    state: WorthCalculatorUiState,
    onEvent: (WorthCalculatorUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing

    KlickSurface(
        modifier = modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        borderColor = colors.outline,
        contentPadding = PaddingValues(spacing.gutterLg)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
        ) {
            SectionTitle(title = stringResource(R.string.worth_section_education_experience))

            SubItemTitle(title = stringResource(R.string.worth_label_degree_type))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                DegreeType.entries.forEach { item ->
                    KlickChip(
                        label = stringResource(item.labelRes),
                        selected = state.degreeType == item,
                        selectedAccent = KlickAccent.ElectricPurple,
                        onClick = { onEvent(WorthCalculatorUiEvent.OnDegreeTypeChange(item)) }
                    )
                }
            }

            if (state.degreeType != DegreeType.BELOW_BACHELOR) {
                SubItemTitle(
                    title = if (state.degreeType == DegreeType.BACHELOR) {
                        stringResource(R.string.worth_label_school_tier_bachelor)
                    } else {
                        stringResource(R.string.worth_label_school_tier_postgrad)
                    }
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                    verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                ) {
                    SchoolTier.entries.forEach { item ->
                        val labelRes = if (state.degreeType == DegreeType.BACHELOR) {
                            item.bachelorLabelRes
                        } else {
                            item.postgradLabelRes
                        }
                        KlickChip(
                            label = stringResource(labelRes),
                            selected = state.schoolTier == item,
                            selectedAccent = KlickAccent.ElectricPurple,
                            onClick = { onEvent(WorthCalculatorUiEvent.OnSchoolTierChange(item)) }
                        )
                    }
                }
            }

            if (state.degreeType == DegreeType.MASTERS) {
                SubItemTitle(title = stringResource(R.string.worth_label_bachelor_tier))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                    verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                ) {
                    SchoolTier.entries.forEach { item ->
                        KlickChip(
                            label = stringResource(item.bachelorLabelRes),
                            selected = state.bachelorTier == item,
                            selectedAccent = KlickAccent.ElectricPurple,
                            onClick = { onEvent(WorthCalculatorUiEvent.OnBachelorTierChange(item)) }
                        )
                    }
                }
            }

            SubItemTitle(title = stringResource(R.string.worth_label_work_years))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
            ) {
                WorkYears.entries.forEach { item ->
                    KlickChip(
                        label = stringResource(item.labelRes),
                        selected = state.workYears == item,
                        selectedAccent = KlickAccent.ElectricPurple,
                        onClick = { onEvent(WorthCalculatorUiEvent.OnWorkYearsChange(item)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    KlickText(
        text = title,
        style = KlickTextStyle.TitleMedium,
        color = KlickTheme.colors.onSurface
    )
}

@Composable
private fun SubItemTitle(title: String) {
    KlickText(
        text = title,
        style = KlickTextStyle.LabelMedium,
        muted = true
    )
}
