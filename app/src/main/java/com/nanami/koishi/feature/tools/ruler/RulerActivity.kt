package com.nanami.koishi.feature.tools.ruler

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.data.preferences.ThemePreferences
import com.nanami.koishi.core.designsystem.theme.KoishiTheme
import com.nanami.koishi.core.designsystem.theme.isDarkTheme
import com.nanami.koishi.core.util.LocaleHelper
import com.nanami.koishi.feature.tools.ruler.components.ProtractorView
import com.nanami.koishi.feature.tools.ruler.components.RulerBottomBar
import com.nanami.koishi.feature.tools.ruler.components.RulerCalibrationScreen
import com.nanami.koishi.feature.tools.ruler.components.StraightRulerView

class RulerActivity : ComponentActivity() {

    companion object {
        const val EXTRA_INITIAL_MODE = "extra_initial_mode"

        fun createIntent(context: Context, mode: RulerTargetMode): Intent {
            return Intent(context, RulerActivity::class.java).apply {
                putExtra(EXTRA_INITIAL_MODE, mode.name)
            }
        }
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.applyLocale(newBase))
    }

    private fun hideSystemStatusBar() {
        val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
        windowInsetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        windowInsetsController.hide(WindowInsetsCompat.Type.statusBars())
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemStatusBar()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideSystemStatusBar()

        val initialModeName = intent.getStringExtra(EXTRA_INITIAL_MODE)
        val initialMode = try {
            if (initialModeName != null) RulerTargetMode.valueOf(initialModeName) else RulerTargetMode.RULER
        } catch (e: Exception) {
            RulerTargetMode.RULER
        }

        setContent {
            val themeMode = ThemePreferences.themeMode(this)
            val appTheme = ThemePreferences.appTheme(this)
            val amoled = ThemePreferences.isAmoled(this)

            KoishiTheme(
                appTheme = appTheme,
                amoled = amoled,
                darkTheme = themeMode.isDarkTheme
            ) {
                val colors = KlickTheme.colors
                var currentMode by remember { mutableStateOf(initialMode) }
                var isCalibrating by remember { mutableStateOf(false) }

                BackHandler {
                    if (isCalibrating) {
                        isCalibrating = false
                    } else {
                        finish()
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.canvas)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                        ) {
                            when (currentMode) {
                                RulerTargetMode.RULER -> {
                                    StraightRulerView(
                                        onOpenCalibration = { isCalibrating = true },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                RulerTargetMode.PROTRACTOR -> {
                                    ProtractorView(
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }

                            KlickIconButton(
                                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.btn_back),
                                size = 40.dp,
                                shape = CircleShape,
                                backgroundColor = colors.surface,
                                onClick = { finish() },
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(start = 12.dp, top = 8.dp)
                            )
                        }

                        RulerBottomBar(
                            currentMode = currentMode,
                            onModeSelected = { currentMode = it }
                        )
                    }

                    if (isCalibrating) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(colors.canvas)
                        ) {
                            RulerCalibrationScreen(
                                onDismiss = { isCalibrating = false },
                                onCalibrationSaved = { isCalibrating = false }
                            )
                        }
                    }
                }
            }
        }
    }
}
