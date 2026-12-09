package com.nanami.koishi.feature.tools.worth_calculator

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.History
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nanami.klickui.components.controls.KlickButton
import com.nanami.klickui.components.controls.KlickButtonVariant
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.feature.tools.worth_calculator.components.EducationAndExperienceSection
import com.nanami.koishi.feature.tools.worth_calculator.components.EnvironmentAndTeamSection
import com.nanami.koishi.feature.tools.worth_calculator.components.SalaryAndRegionSection
import com.nanami.koishi.feature.tools.worth_calculator.components.WorkScheduleSection
import com.nanami.koishi.feature.tools.worth_calculator.components.WorthFormulaDialog
import com.nanami.koishi.feature.tools.worth_calculator.components.WorthHistorySheet
import com.nanami.koishi.feature.tools.worth_calculator.components.WorthResultView
import com.nanami.koishi.feature.tools.worth_calculator.components.WorthSaveDialog
import kotlinx.coroutines.launch

@Composable
fun WorthCalculatorRoute(
    viewModel: WorthCalculatorViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val toastHost = LocalKoishiToastHost.current
    val coroutineScope = rememberCoroutineScope()

    val message = uiState.userMessageRes?.let { messageRes ->
        if (uiState.userMessageArgs.isEmpty()) {
            stringResource(messageRes)
        } else {
            stringResource(messageRes, *uiState.userMessageArgs.toTypedArray())
        }
    }

    LaunchedEffect(uiState.userMessageRes, message) {
        val currentRes = uiState.userMessageRes
        if (currentRes != null && message != null) {
            val tone = resolveWorthToastTone(currentRes)
            viewModel.onEvent(WorthCalculatorUiEvent.OnDismissMessage)
            coroutineScope.launch {
                toastHost?.showToast(message = message, tone = tone)
            }
        }
    }

    WorthCalculatorScreen(
        state = uiState,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
fun WorthCalculatorScreen(
    state: WorthCalculatorUiState,
    onEvent: (WorthCalculatorUiEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    var showSaveDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = state.currentScreen == WorthScreenMode.RESULT) {
        onEvent(WorthCalculatorUiEvent.OnNavigateBackToForm)
    }

    WorthFormulaDialog(
        visible = state.isFormulaDialogOpen,
        onDismiss = { onEvent(WorthCalculatorUiEvent.OnToggleFormulaDialog(false)) }
    )

    WorthSaveDialog(
        visible = showSaveDialog,
        initialTitle = stringResource(
            R.string.worth_record_default_title,
            "${state.selectedCountry.currencySymbol}${state.salaryInput}"
        ),
        onConfirm = { onEvent(WorthCalculatorUiEvent.OnSaveRecord(it)) },
        onDismiss = { showSaveDialog = false }
    )

    WorthHistorySheet(
        visible = state.isHistorySheetOpen,
        records = state.records,
        onSelectRecord = { onEvent(WorthCalculatorUiEvent.OnSelectRecord(it)) },
        onDeleteRecord = { onEvent(WorthCalculatorUiEvent.OnDeleteRecord(it)) },
        onClearAll = { onEvent(WorthCalculatorUiEvent.OnClearRecords) },
        onDismiss = { onEvent(WorthCalculatorUiEvent.OnToggleHistorySheet(false)) }
    )

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            val titleText = if (state.currentScreen == WorthScreenMode.RESULT) {
                state.activeDetailRecord?.title ?: stringResource(R.string.worth_result_title)
            } else {
                stringResource(R.string.tool_worth_calculator_name)
            }

            KlickTopBar(
                title = titleText,
                onNavigateBack = {
                    if (state.currentScreen == WorthScreenMode.RESULT) {
                        onEvent(WorthCalculatorUiEvent.OnNavigateBackToForm)
                    } else {
                        onBack()
                    }
                },
                navigationDescription = stringResource(R.string.btn_back),
                actions = {
                    if (state.currentScreen == WorthScreenMode.FORM) {
                        KlickIconButton(
                            icon = Icons.Rounded.History,
                            contentDescription = stringResource(R.string.worth_history_title),
                            onClick = { onEvent(WorthCalculatorUiEvent.OnToggleHistorySheet(true)) }
                        )
                        KlickIconButton(
                            icon = Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = stringResource(R.string.worth_formula_dialog_title),
                            onClick = { onEvent(WorthCalculatorUiEvent.OnToggleFormulaDialog(true)) }
                        )
                    } else {
                        val record = state.activeDetailRecord
                        if (record == null) {
                            KlickIconButton(
                                icon = Icons.Rounded.BookmarkAdd,
                                contentDescription = stringResource(R.string.worth_save_record),
                                backgroundColor = colors.accents.yellow,
                                onClick = { showSaveDialog = true }
                            )
                        } else {
                            KlickIconButton(
                                icon = Icons.Rounded.EditNote,
                                contentDescription = stringResource(R.string.worth_apply_to_form),
                                onClick = { onEvent(WorthCalculatorUiEvent.OnApplyRecord(record)) }
                            )
                            KlickIconButton(
                                icon = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.worth_delete),
                                iconTint = colors.accents.coral,
                                onClick = { onEvent(WorthCalculatorUiEvent.OnDeleteRecord(record.id)) }
                            )
                        }
                        KlickIconButton(
                            icon = Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = stringResource(R.string.worth_formula_dialog_title),
                            onClick = { onEvent(WorthCalculatorUiEvent.OnToggleFormulaDialog(true)) }
                        )
                    }
                }
            )
        },
        bottomBar = if (state.currentScreen == WorthScreenMode.FORM) {
            {
                KlickButton(
                    text = stringResource(R.string.worth_btn_calculate),
                    onClick = { onEvent(WorthCalculatorUiEvent.OnCalculate) },
                    variant = KlickButtonVariant.Primary,
                    leadingIcon = Icons.Rounded.Calculate,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            null
        }
    ) { paddingValues ->
        AdaptiveContentWidth(maxWidth = 1000.dp) {
            AnimatedContent(
                targetState = state.currentScreen,
                transitionSpec = {
                    if (targetState == WorthScreenMode.RESULT) {
                        (slideInHorizontally { it } + fadeIn()).togetherWith(slideOutHorizontally { -it } + fadeOut())
                    } else {
                        (slideInHorizontally { -it } + fadeIn()).togetherWith(slideOutHorizontally { it } + fadeOut())
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                label = "WorthScreenTransition"
            ) { screen ->
                when (screen) {
                    WorthScreenMode.FORM -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterMd),
                            verticalArrangement = Arrangement.spacedBy(spacing.gutterLg)
                        ) {
                            SalaryAndRegionSection(
                                state = state,
                                onEvent = onEvent
                            )

                            WorkScheduleSection(
                                state = state,
                                onEvent = onEvent
                            )

                            EnvironmentAndTeamSection(
                                state = state,
                                onEvent = onEvent
                            )

                            EducationAndExperienceSection(
                                state = state,
                                onEvent = onEvent
                            )

                            Spacer(modifier = Modifier.height(spacing.gutterLg))
                        }
                    }

                    WorthScreenMode.RESULT -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .navigationBarsPadding()
                        ) {
                            WorthResultView(
                                state = state,
                                onSaveClick = { showSaveDialog = true },
                                onApplyRecord = { onEvent(WorthCalculatorUiEvent.OnApplyRecord(it)) },
                                onBackToForm = { onEvent(WorthCalculatorUiEvent.OnNavigateBackToForm) }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun resolveWorthToastTone(messageRes: Int): KlickToastTone = when (messageRes) {
    R.string.worth_error_salary_empty -> KlickToastTone.Warning
    R.string.worth_record_saved,
    R.string.worth_apply_success,
    R.string.worth_record_deleted,
    R.string.worth_history_cleared -> KlickToastTone.Success
    else -> KlickToastTone.Default
}
