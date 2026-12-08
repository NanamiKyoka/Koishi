package com.nanami.koishi.feature.tools.text_apps.password

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.KlickChip
import com.nanami.klickui.components.KlickIconButton
import com.nanami.klickui.components.KlickProgressBar
import com.nanami.klickui.components.KlickScaffold
import com.nanami.klickui.components.KlickStatusBadge
import com.nanami.klickui.components.KlickSurface
import com.nanami.klickui.components.KlickSwitch
import com.nanami.klickui.components.KlickText
import com.nanami.klickui.components.KlickTextStyle
import com.nanami.klickui.components.KlickToastTone
import com.nanami.klickui.components.composite.KlickLabeledSlider
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.toast.LocalKoishiToastHost
import com.nanami.koishi.feature.tools.text_apps.common.TextToolTopBar
import com.nanami.koishi.feature.tools.text_apps.common.copyTextToClipboard
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PasswordRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var length by rememberSaveable { mutableIntStateOf(16) }
    var charsets by rememberSaveable { mutableStateOf(PasswordCharset.entries.toSet()) }
    var excludeAmbiguous by rememberSaveable { mutableStateOf(false) }
    var requireEachClass by rememberSaveable { mutableStateOf(true) }
    var password by remember { mutableStateOf("") }
    var regenerateToken by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    val toastHost = LocalKoishiToastHost.current
    val scope = rememberCoroutineScope()
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val copied = stringResource(R.string.text_tool_copied)

    val options = PasswordOptions(
        length = length,
        charsets = charsets,
        excludeAmbiguous = excludeAmbiguous,
        requireEachClass = requireEachClass
    )
    val issue = PasswordEngine.validate(options)
    val entropy = PasswordEngine.entropyBits(options).roundToInt()

    fun showMessage(message: String, tone: KlickToastTone = KlickToastTone.Default) {
        scope.launch { toastHost?.showToast(message = message, tone = tone) }
    }

    LaunchedEffect(options, regenerateToken) {
        password = if (issue == null) {
            PasswordEngine.generate(options).getOrElse { "" }
        } else {
            ""
        }
    }

    KlickScaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        topBar = {
            TextToolTopBar(
                titleRes = R.string.tool_password_generator_name,
                onBack = onBack,
                actions = {
                    KlickIconButton(
                        icon = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.text_tool_copy),
                        enabled = password.isNotEmpty(),
                        onClick = {
                            copyTextToClipboard(context, password)
                            showMessage(copied, KlickToastTone.Success)
                        }
                    )
                    KlickIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.text_password_regenerate),
                        enabled = issue == null,
                        onClick = { regenerateToken++ }
                    )
                }
            )
        }
    ) { paddingValues ->
        AdaptiveContentWidth(
            maxWidth = 920.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.pageMargin, vertical = spacing.gutterMd),
                verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)
            ) {
                PasswordResultCard(
                    password = password,
                    issue = issue,
                    entropyBits = entropy,
                    strength = PasswordEngine.strength(entropy.toDouble()),
                    onCopy = {
                        copyTextToClipboard(context, password)
                        showMessage(copied, KlickToastTone.Success)
                    },
                    onRegenerate = { regenerateToken++ }
                )

                KlickSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = KlickTheme.shapes.large,
                    backgroundColor = colors.surface,
                    contentPadding = PaddingValues(spacing.gutterLg)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)) {
                        KlickLabeledSlider(
                            label = stringResource(R.string.text_password_length),
                            value = length.toFloat(),
                            onValueChange = { length = it.roundToInt() },
                            valueRange = PasswordEngine.MIN_LENGTH.toFloat()..64f,
                            steps = 64 - PasswordEngine.MIN_LENGTH - 1,
                            valueFormatter = { it.roundToInt().toString() },
                            accent = KlickAccent.Yellow
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(spacing.gutterSm),
                            verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
                        ) {
                            PasswordCharset.entries.forEach { charset ->
                                KlickChip(
                                    label = stringResource(charset.labelRes),
                                    selected = charset in charsets,
                                    selectedAccent = KlickAccent.Yellow,
                                    onClick = {
                                        charsets = if (charset in charsets) charsets - charset else charsets + charset
                                    }
                                )
                            }
                        }

                        ToggleRow(
                            title = stringResource(R.string.text_password_exclude_ambiguous),
                            subtitle = stringResource(R.string.text_password_exclude_ambiguous_desc),
                            checked = excludeAmbiguous,
                            onCheckedChange = { excludeAmbiguous = it }
                        )

                        ToggleRow(
                            title = stringResource(R.string.text_password_require_each_class),
                            checked = requireEachClass,
                            onCheckedChange = { requireEachClass = it }
                        )
                    }
                }

                KlickText(
                    text = stringResource(R.string.text_password_local_note),
                    style = KlickTextStyle.LabelSmall,
                    muted = true
                )
            }
        }
    }
}

@Composable
private fun PasswordResultCard(
    password: String,
    issue: PasswordIssue?,
    entropyBits: Int,
    strength: PasswordStrength,
    onCopy: () -> Unit,
    onRegenerate: () -> Unit
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val strengthAccent = when (strength) {
        PasswordStrength.WEAK -> KlickAccent.Coral
        PasswordStrength.FAIR -> KlickAccent.Yellow
        PasswordStrength.GOOD -> KlickAccent.Blue
        PasswordStrength.STRONG,
        PasswordStrength.EXCELLENT -> KlickAccent.Mint
    }

    KlickSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        contentPadding = PaddingValues(spacing.gutterLg)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.gutterMd)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SelectionContainer(modifier = Modifier.weight(1f)) {
                    KlickText(
                        text = password.ifEmpty {
                            issue?.let { stringResource(it.messageRes) } ?: " "
                        },
                        style = KlickTextStyle.HeadlineMedium,
                        fontFamily = FontFamily.Monospace,
                        muted = password.isEmpty()
                    )
                }
                Spacer(modifier = Modifier.width(spacing.gutterSm))
                KlickIconButton(
                    icon = Icons.Rounded.ContentCopy,
                    contentDescription = stringResource(R.string.text_tool_copy),
                    enabled = password.isNotEmpty(),
                    size = 36.dp,
                    iconSize = 18.dp,
                    backgroundColor = colors.canvas,
                    onClick = onCopy
                )
                Spacer(modifier = Modifier.width(spacing.gutterXs))
                KlickIconButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.text_password_regenerate),
                    enabled = issue == null,
                    size = 36.dp,
                    iconSize = 18.dp,
                    backgroundColor = colors.accentYellow,
                    onClick = onRegenerate
                )
            }

            if (password.isNotEmpty()) {
                KlickProgressBar(
                    progress = (entropyBits / 128f).coerceIn(0f, 1f),
                    accent = strengthAccent
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KlickText(
                        text = stringResource(R.string.text_password_entropy, entropyBits),
                        style = KlickTextStyle.LabelSmall,
                        muted = true
                    )
                    KlickStatusBadge(
                        text = stringResource(strength.labelRes),
                        accent = strengthAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            KlickText(text = title, style = KlickTextStyle.BodyMedium)
            if (subtitle != null) {
                KlickText(
                    text = subtitle,
                    style = KlickTextStyle.LabelSmall,
                    muted = true
                )
            }
        }
        Spacer(modifier = Modifier.width(KlickTheme.spacing.gutterSm))
        KlickSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            checkedAccent = KlickAccent.Yellow
        )
    }
}

private val PasswordCharset.labelRes: Int
    @StringRes get() = when (this) {
        PasswordCharset.UPPERCASE -> R.string.text_password_uppercase
        PasswordCharset.LOWERCASE -> R.string.text_password_lowercase
        PasswordCharset.DIGITS -> R.string.text_password_digits
        PasswordCharset.SYMBOLS -> R.string.text_password_symbols
    }

private val PasswordStrength.labelRes: Int
    @StringRes get() = when (this) {
        PasswordStrength.WEAK -> R.string.text_password_strength_weak
        PasswordStrength.FAIR -> R.string.text_password_strength_fair
        PasswordStrength.GOOD -> R.string.text_password_strength_good
        PasswordStrength.STRONG -> R.string.text_password_strength_strong
        PasswordStrength.EXCELLENT -> R.string.text_password_strength_excellent
    }

private val PasswordIssue.messageRes: Int
    @StringRes get() = when (this) {
        PasswordIssue.NO_CHARSET -> R.string.text_password_no_charset
    }
