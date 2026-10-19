package com.nanami.koishi.feature.tools.text_apps.password

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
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
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val copied = stringResource(R.string.text_tool_copied)

    val options = PasswordOptions(
        length = length,
        charsets = charsets,
        excludeAmbiguous = excludeAmbiguous,
        requireEachClass = requireEachClass
    )
    val issue = PasswordEngine.validate(options)
    val entropy = PasswordEngine.entropyBits(options).roundToInt()

    fun showMessage(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    LaunchedEffect(options, regenerateToken) {
        password = if (issue == null) {
            PasswordEngine.generate(options).getOrElse { "" }
        } else {
            ""
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TextToolTopBar(
                titleRes = R.string.tool_password_generator_name,
                onBack = onBack,
                actions = {
                    IconButton(
                        enabled = password.isNotEmpty(),
                        onClick = {
                            copyTextToClipboard(context, password)
                            showMessage(copied)
                        }
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = stringResource(R.string.text_tool_copy))
                    }
                    IconButton(
                        enabled = issue == null,
                        onClick = { regenerateToken++ }
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.text_password_regenerate))
                    }
                }
            )
        }
    ) { paddingValues ->
        AdaptiveContentWidth(maxWidth = 920.dp) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                PasswordResultCard(
                    password = password,
                    issue = issue,
                    entropyBits = entropy,
                    strength = PasswordEngine.strength(entropy.toDouble()),
                    onCopy = {
                        copyTextToClipboard(context, password)
                        showMessage(copied)
                    },
                    onRegenerate = { regenerateToken++ }
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.text_password_length),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "$length",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Slider(
                            value = length.toFloat(),
                            onValueChange = { length = it.roundToInt() },
                            valueRange = PasswordEngine.MIN_LENGTH.toFloat()..64f,
                            steps = 64 - PasswordEngine.MIN_LENGTH - 1
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PasswordCharset.entries.forEach { charset ->
                                FilterChip(
                                    selected = charset in charsets,
                                    onClick = {
                                        charsets = if (charset in charsets) charsets - charset else charsets + charset
                                    },
                                    label = { Text(stringResource(charset.labelRes)) }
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

                Text(
                    text = stringResource(R.string.text_password_local_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SelectionContainer(modifier = Modifier.weight(1f)) {
                    Text(
                        text = password.ifEmpty {
                            issue?.let { stringResource(it.messageRes) } ?: " "
                        },
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Monospace),
                        color = if (password.isEmpty()) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
                IconButton(enabled = password.isNotEmpty(), onClick = onCopy) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = stringResource(R.string.text_tool_copy))
                }
                IconButton(enabled = issue == null, onClick = onRegenerate) {
                    Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.text_password_regenerate))
                }
            }

            if (password.isNotEmpty()) {
                LinearProgressIndicator(
                    progress = { (entropyBits / 128f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.text_password_entropy, entropyBits),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(strength.labelRes),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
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
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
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
