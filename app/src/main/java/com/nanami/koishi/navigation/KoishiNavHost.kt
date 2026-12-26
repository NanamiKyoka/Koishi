package com.nanami.koishi.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.nanami.klickui.theme.KlickMotion
import kotlin.math.roundToInt
import org.koin.androidx.compose.koinViewModel
import com.nanami.koishi.feature.home.HomeRoute
import com.nanami.koishi.feature.home.HomeViewModel
import com.nanami.koishi.feature.home.poetry.PoetryViewModel
import com.nanami.koishi.feature.settings.SettingsViewModel
import com.nanami.koishi.feature.tools.app_manager.AppManagerRoute
import com.nanami.koishi.feature.tools.app_manager.AppManagerViewModel
import com.nanami.koishi.feature.tools.compass.CompassRoute
import com.nanami.koishi.feature.tools.compass.CompassViewModel
import com.nanami.koishi.feature.tools.spirit_level.SpiritLevelRoute
import com.nanami.koishi.feature.tools.spirit_level.SpiritLevelViewModel
import com.nanami.koishi.feature.tools.color_picker.ColorPickerRoute
import com.nanami.koishi.feature.tools.color_picker.ColorPickerViewModel
import com.nanami.koishi.feature.tools.date_time_calculator.DateTimeCalculatorRoute
import com.nanami.koishi.feature.tools.date_time_calculator.DateTimeCalculatorViewModel
import com.nanami.koishi.feature.tools.decision_maker.DecisionMakerRoute
import com.nanami.koishi.feature.tools.decision_maker.DecisionMakerViewModel
import com.nanami.koishi.feature.tools.device_info.DeviceInfoRoute
import com.nanami.koishi.feature.tools.device_info.DeviceInfoViewModel
import com.nanami.koishi.feature.tools.exif_cleaner.ExifCleanerRoute
import com.nanami.koishi.feature.tools.exif_cleaner.ExifCleanerViewModel
import com.nanami.koishi.feature.tools.fake_detail.FakeDetailRoute as FakeDetailToolRoute
import com.nanami.koishi.feature.tools.fake_detail.FakeDetailViewModel
import com.nanami.koishi.feature.tools.grid_split.GridSplitRoute
import com.nanami.koishi.feature.tools.grid_split.GridSplitViewModel
import com.nanami.koishi.feature.tools.image_compress.ImageCompressRoute
import com.nanami.koishi.feature.tools.image_compress.ImageCompressViewModel
import com.nanami.koishi.feature.tools.image_obfuscation.ImageObfuscationRoute
import com.nanami.koishi.feature.tools.image_obfuscation.ImageObfuscationViewModel
import com.nanami.koishi.feature.tools.image_sketch.ImageSketchRoute
import com.nanami.koishi.feature.tools.image_sketch.ImageSketchViewModel
import com.nanami.koishi.feature.tools.lan_transfer.LanTransferEngine
import com.nanami.koishi.feature.tools.lan_transfer.LanTransferRoute
import com.nanami.koishi.feature.tools.lan_transfer.LanTransferShareStore
import com.nanami.koishi.feature.tools.lan_transfer.LanTransferViewModel
import com.nanami.koishi.feature.tools.metal_detector.MetalDetectorRoute
import com.nanami.koishi.feature.tools.metal_detector.MetalDetectorViewModel
import com.nanami.koishi.feature.tools.mirage_tank.MirageTankRoute
import com.nanami.koishi.feature.tools.mirage_tank.MirageTankViewModel
import com.nanami.koishi.feature.tools.mini_apps.MiniAppsRoute
import com.nanami.koishi.feature.tools.mini_apps.MiniAppsViewModel
import com.nanami.koishi.feature.tools.pdf_tool.PdfToolRoute
import com.nanami.koishi.feature.tools.pdf_tool.PdfToolViewModel
import com.nanami.koishi.feature.tools.postal_code.PostalCodeRoute
import com.nanami.koishi.feature.tools.prism_tank.PrismTankRoute
import com.nanami.koishi.feature.tools.prism_tank.PrismTankViewModel
import com.nanami.koishi.feature.tools.postal_code.PostalCodeViewModel
import com.nanami.koishi.feature.tools.qr_tool.QrToolRoute
import com.nanami.koishi.feature.tools.qr_tool.QrToolViewModel
import com.nanami.koishi.feature.tools.screen_test.ScreenTestRoute
import com.nanami.koishi.feature.tools.screen_test.ScreenTestViewModel
import com.nanami.koishi.feature.tools.text_apps.encoding.EncodingRoute
import com.nanami.koishi.feature.tools.text_apps.hash.HashRoute
import com.nanami.koishi.feature.tools.text_apps.regex.RegexRoute
import com.nanami.koishi.feature.tools.text_apps.text_process.TextProcessRoute
import com.nanami.koishi.feature.tools.text_apps.diff.DiffRoute
import com.nanami.koishi.feature.tools.text_apps.json.JsonFormatterRoute
import com.nanami.koishi.feature.tools.text_apps.json.JsonShareStore
import com.nanami.koishi.feature.tools.text_apps.password.PasswordRoute
import com.nanami.koishi.feature.tools.today_in_history.TodayInHistoryRoute
import com.nanami.koishi.feature.tools.today_in_history.TodayInHistoryViewModel
import com.nanami.koishi.feature.tools.unit_converter.UnitConverterRoute
import com.nanami.koishi.feature.tools.unit_converter.UnitConverterViewModel
import com.nanami.koishi.feature.tools.watermark.WatermarkRoute
import com.nanami.koishi.feature.tools.watermark.WatermarkViewModel
import com.nanami.koishi.feature.tools.web_share.WebShareRoute
import com.nanami.koishi.feature.tools.web_share.WebShareViewModel

@Composable
fun KoishiNavHost(
    settingsViewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
 ) {
    val homeViewModel: HomeViewModel = koinViewModel()
    val homeUiState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val isHomeDestination = currentBackStackEntry?.destination?.hasRoute<HomeRoute>() != false

    LaunchedEffect(Unit) {
        if (JsonShareStore.hasPending()) {
            navController.navigate(JsonFormatterRoute) { launchSingleTop = true }
        }
        JsonShareStore.events.collect {
            navController.navigate(JsonFormatterRoute) { launchSingleTop = true }
        }
    }

    LaunchedEffect(Unit) {
        if (LanTransferShareStore.hasPending()) {
            org.koin.core.context.GlobalContext.get().get<LanTransferEngine>()
                .addSharedFiles(LanTransferShareStore.consume())
            navController.navigate(LanTransferRoute) { launchSingleTop = true }
        }
        LanTransferShareStore.events.collect {
            org.koin.core.context.GlobalContext.get().get<LanTransferEngine>()
                .addSharedFiles(LanTransferShareStore.consume())
            navController.navigate(LanTransferRoute) { launchSingleTop = true }
        }
    }

    KoishiAdaptiveShell(
        selectedTab = homeUiState.currentTab,
        showBottomNavigation = isHomeDestination,
        onSelectTab = { tab ->
            homeViewModel.onEvent(com.nanami.koishi.feature.home.HomeUiEvent.OnSelectTab(tab))
            if (!isHomeDestination) {
                val popped = navController.popBackStack<HomeRoute>(inclusive = false)
                if (!popped && navController.currentBackStackEntry?.destination?.hasRoute<HomeRoute>() != true) {
                    navController.navigate(HomeRoute) {
                        launchSingleTop = true
                        popUpTo<HomeRoute> { inclusive = false }
                    }
                }
            }
        },
        modifier = modifier,
    ) { shellPadding ->
        NavHost(
            navController = navController,
            startDestination = HomeRoute,
            modifier = Modifier.fillMaxSize(),
            enterTransition = {
                slideInHorizontally(
                    animationSpec = KlickMotion.pageEnterSpec(),
                    initialOffsetX = { fullWidth -> (fullWidth * 0.18f).roundToInt() },
                ) + fadeIn(
                    animationSpec = tween(durationMillis = 160, easing = KlickMotion.StandardEasing),
                )
            },
            exitTransition = {
                slideOutHorizontally(
                    animationSpec = KlickMotion.pageEnterSpec(),
                    targetOffsetX = { fullWidth -> -(fullWidth * 0.08f).roundToInt() },
                ) + fadeOut(
                    animationSpec = tween(durationMillis = 160, easing = KlickMotion.StandardEasing),
                    targetAlpha = 0.88f,
                )
            },
            popEnterTransition = {
                slideInHorizontally(
                    animationSpec = KlickMotion.pageExitSpec(),
                    initialOffsetX = { fullWidth -> -(fullWidth * 0.08f).roundToInt() },
                ) + fadeIn(
                    animationSpec = tween(durationMillis = 150, easing = KlickMotion.StandardEasing),
                    initialAlpha = 0.88f,
                )
            },
            popExitTransition = {
                slideOutHorizontally(
                    animationSpec = KlickMotion.pageExitSpec(),
                    targetOffsetX = { fullWidth -> (fullWidth * 0.18f).roundToInt() },
                ) + fadeOut(
                    animationSpec = tween(durationMillis = 140, easing = KlickMotion.StandardEasing),
                )
            },
        ) {
            composable<HomeRoute> {
                val poetryViewModel: PoetryViewModel = koinViewModel()
                HomeRoute(
                    viewModel = homeViewModel,
                    poetryViewModel = poetryViewModel,
                    settingsViewModel = settingsViewModel,
                    contentPadding = shellPadding,
                    onNavigateToTool = { tool ->
                        homeViewModel.recordToolUsage(tool.id)
                        when (tool.id) {
                            "image_stitching" -> navController.safeNavigate(ImageStitchingRoute)
                            "image_search" -> navController.safeNavigate(ImageSearchRoute)
                            "grid_split" -> navController.safeNavigate(GridSplitRoute)
                            "image_obfuscation" -> navController.safeNavigate(ImageObfuscationRoute)
                            "mirage_tank" -> navController.safeNavigate(MirageTankRoute)
                            "prism_tank" -> navController.safeNavigate(PrismTankRoute)
                            "qr_code" -> navController.safeNavigate(QrToolRoute)
                            "watermark" -> navController.safeNavigate(WatermarkRoute)
                            "image_sketch" -> navController.safeNavigate(ImageSketchRoute)
                            "image_compress" -> navController.safeNavigate(ImageCompressRoute)
                            "exif_cleaner" -> navController.safeNavigate(ExifCleanerRoute)
                            "fake_detail" -> navController.safeNavigate(FakeDetailRoute)
                            "lan_transfer" -> navController.safeNavigate(LanTransferRoute)
                            "web_share" -> navController.safeNavigate(WebShareRoute)
                            "pdf_tool" -> navController.safeNavigate(PdfToolRoute)
                            "today_in_history" -> navController.safeNavigate(TodayInHistoryRoute)
                            "decision_maker" -> navController.safeNavigate(DecisionMakerRoute)
                            "ruler" -> navController.safeNavigate(RulerRoute)
                            "currency_converter" -> navController.safeNavigate(CurrencyConverterRoute)
                            "unit_converter" -> navController.safeNavigate(UnitConverterRoute)
                            "date_time_calculator" -> navController.safeNavigate(DateTimeCalculatorRoute)
                            "bmi_calculator" -> navController.safeNavigate(BmiCalculatorRoute)
                            "worth_calculator" -> navController.safeNavigate(WorthCalculatorRoute)
                            "postal_code" -> navController.safeNavigate(PostalCodeRoute)
                            "video_to_gif" -> navController.safeNavigate(VideoToGifRoute)
                            "bili_cover" -> navController.safeNavigate(BiliCoverRoute)
                            "meme_maker" -> navController.safeNavigate(MemeMakerRoute)
                            "color_picker" -> navController.safeNavigate(ColorPickerRoute)
                            "mini_apps" -> navController.safeNavigate(MiniAppsRoute)
                            "json_formatter" -> navController.safeNavigate(JsonFormatterRoute)
                            "text_encoding" -> navController.safeNavigate(EncodingRoute)
                            "text_hash" -> navController.safeNavigate(HashRoute)
                            "regex_tool" -> navController.safeNavigate(RegexRoute)
                            "text_process" -> navController.safeNavigate(TextProcessRoute)
                            "text_diff" -> navController.safeNavigate(TextDiffRoute)
                            "password_generator" -> navController.safeNavigate(PasswordGeneratorRoute)
                            "compass" -> navController.safeNavigate(CompassRoute)
                            "spirit_level" -> navController.safeNavigate(SpiritLevelRoute)
                            "noise_meter" -> navController.safeNavigate(NoiseMeterRoute)
                            "device_info" -> navController.safeNavigate(DeviceInfoRoute)
                            "screen_test" -> navController.safeNavigate(ScreenTestRoute)
                            "metal_detector" -> navController.safeNavigate(MetalDetectorRoute)
                            "app_manager" -> navController.safeNavigate(AppManagerRoute)
                        }
                    }
                )
            }

            composable<ImageSearchRoute> { backStackEntry ->
                val imageSearchViewModel: com.nanami.koishi.feature.tools.image_search.ImageSearchViewModel = koinViewModel()
                com.nanami.koishi.feature.tools.image_search.ImageSearchRoute(
                    viewModel = imageSearchViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<ImageStitchingRoute> { backStackEntry ->
                val stitchingViewModel: com.nanami.koishi.feature.tools.image_stitching.ImageStitchingViewModel = koinViewModel()
                com.nanami.koishi.feature.tools.image_stitching.ImageStitchingRoute(
                    viewModel = stitchingViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<GridSplitRoute> { backStackEntry ->
                val gridSplitViewModel: GridSplitViewModel = koinViewModel()
                GridSplitRoute(
                    viewModel = gridSplitViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<ImageObfuscationRoute> { backStackEntry ->
                val obfuscationViewModel: ImageObfuscationViewModel = koinViewModel()
                ImageObfuscationRoute(
                    viewModel = obfuscationViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<MirageTankRoute> { backStackEntry ->
                val mirageTankViewModel: MirageTankViewModel = koinViewModel()
                MirageTankRoute(
                    viewModel = mirageTankViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<PrismTankRoute> { backStackEntry ->
                val prismTankViewModel: PrismTankViewModel = koinViewModel()
                PrismTankRoute(
                    viewModel = prismTankViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<QrToolRoute> { backStackEntry ->
                val qrToolViewModel: QrToolViewModel = koinViewModel()
                QrToolRoute(
                    viewModel = qrToolViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<WatermarkRoute> { backStackEntry ->
                val watermarkViewModel: WatermarkViewModel = koinViewModel()
                WatermarkRoute(
                    viewModel = watermarkViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<ImageSketchRoute> { backStackEntry ->
                val imageSketchViewModel: ImageSketchViewModel = koinViewModel()
                ImageSketchRoute(
                    viewModel = imageSketchViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<ImageCompressRoute> { backStackEntry ->
                val imageCompressViewModel: ImageCompressViewModel = koinViewModel()
                ImageCompressRoute(
                    viewModel = imageCompressViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<ExifCleanerRoute> { backStackEntry ->
                val exifCleanerViewModel: ExifCleanerViewModel = koinViewModel()
                ExifCleanerRoute(
                    viewModel = exifCleanerViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<LanTransferRoute> { backStackEntry ->
                val lanTransferViewModel: LanTransferViewModel = koinViewModel()
                LanTransferRoute(
                    viewModel = lanTransferViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<WebShareRoute> { backStackEntry ->
                val webShareViewModel: WebShareViewModel = koinViewModel()
                WebShareRoute(
                    viewModel = webShareViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<PdfToolRoute> { backStackEntry ->
                val pdfToolViewModel: PdfToolViewModel = koinViewModel()
                PdfToolRoute(
                    viewModel = pdfToolViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<TodayInHistoryRoute> { backStackEntry ->
                val historyViewModel: TodayInHistoryViewModel = koinViewModel()
                TodayInHistoryRoute(
                    viewModel = historyViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<DecisionMakerRoute> { backStackEntry ->
                val decisionViewModel: DecisionMakerViewModel = koinViewModel()
                DecisionMakerRoute(
                    viewModel = decisionViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<RulerRoute> { backStackEntry ->
                val context = androidx.compose.ui.platform.LocalContext.current
                com.nanami.koishi.feature.tools.ruler.RulerSelectionScreen(
                    onBack = { navController.safePopBackStack(backStackEntry) },
                    onSelectMode = { mode ->
                        val intent = com.nanami.koishi.feature.tools.ruler.RulerActivity.createIntent(context, mode)
                        context.startActivity(intent)
                    }
                )
            }

            composable<CurrencyConverterRoute> { backStackEntry ->
                val currencyConverterViewModel: com.nanami.koishi.feature.tools.currency_converter.CurrencyConverterViewModel = koinViewModel()
                com.nanami.koishi.feature.tools.currency_converter.CurrencyConverterRoute(
                    viewModel = currencyConverterViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<UnitConverterRoute> { backStackEntry ->
                val unitConverterViewModel: UnitConverterViewModel = koinViewModel()
                UnitConverterRoute(
                    viewModel = unitConverterViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<DateTimeCalculatorRoute> { backStackEntry ->
                val dateTimeCalculatorViewModel: DateTimeCalculatorViewModel = koinViewModel()
                DateTimeCalculatorRoute(
                    viewModel = dateTimeCalculatorViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<BmiCalculatorRoute> { backStackEntry ->
                val bmiCalculatorViewModel: com.nanami.koishi.feature.tools.bmi_calculator.BmiCalculatorViewModel = koinViewModel()
                com.nanami.koishi.feature.tools.bmi_calculator.BmiCalculatorRoute(
                    viewModel = bmiCalculatorViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<PostalCodeRoute> { backStackEntry ->
                val postalCodeViewModel: PostalCodeViewModel = koinViewModel()
                PostalCodeRoute(
                    viewModel = postalCodeViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<VideoToGifRoute> { backStackEntry ->
                val videoToGifViewModel: com.nanami.koishi.feature.tools.video_to_gif.VideoToGifViewModel = koinViewModel()
                com.nanami.koishi.feature.tools.video_to_gif.VideoToGifRoute(
                    viewModel = videoToGifViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<BiliCoverRoute> { backStackEntry ->
                val biliCoverViewModel: com.nanami.koishi.feature.tools.bili_cover.BiliCoverViewModel = koinViewModel()
                com.nanami.koishi.feature.tools.bili_cover.BiliCoverRoute(
                    viewModel = biliCoverViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<MemeMakerRoute> { backStackEntry ->
                val memeMakerViewModel: com.nanami.koishi.feature.tools.meme_maker.MemeMakerViewModel = koinViewModel()
                com.nanami.koishi.feature.tools.meme_maker.MemeMakerRoute(
                    viewModel = memeMakerViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<MiniAppsRoute> { backStackEntry ->
                val miniAppsViewModel: MiniAppsViewModel = koinViewModel()
                MiniAppsRoute(
                    viewModel = miniAppsViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<ColorPickerRoute> { backStackEntry ->
                val colorPickerViewModel: ColorPickerViewModel = koinViewModel()
                ColorPickerRoute(
                    viewModel = colorPickerViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<WorthCalculatorRoute> { backStackEntry ->
                val worthCalculatorViewModel: com.nanami.koishi.feature.tools.worth_calculator.WorthCalculatorViewModel = koinViewModel()
                com.nanami.koishi.feature.tools.worth_calculator.WorthCalculatorRoute(
                    viewModel = worthCalculatorViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }
            composable<JsonFormatterRoute> { backStackEntry ->
                JsonFormatterRoute(
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<EncodingRoute> { backStackEntry ->
                EncodingRoute(
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<HashRoute> { backStackEntry ->
                HashRoute(
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<RegexRoute> { backStackEntry ->
                RegexRoute(
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<TextProcessRoute> { backStackEntry ->
                TextProcessRoute(
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<TextDiffRoute> { backStackEntry ->
                DiffRoute(
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<PasswordGeneratorRoute> { backStackEntry ->
                PasswordRoute(
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<CompassRoute> { backStackEntry ->
                val compassViewModel: CompassViewModel = koinViewModel()
                CompassRoute(
                    viewModel = compassViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<SpiritLevelRoute> { backStackEntry ->
                val spiritLevelViewModel: SpiritLevelViewModel = koinViewModel()
                SpiritLevelRoute(
                    viewModel = spiritLevelViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<NoiseMeterRoute> { backStackEntry ->
                val noiseMeterViewModel: com.nanami.koishi.feature.tools.noise_meter.NoiseMeterViewModel = koinViewModel()
                com.nanami.koishi.feature.tools.noise_meter.NoiseMeterRoute(
                    viewModel = noiseMeterViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<DeviceInfoRoute> { backStackEntry ->
                val deviceInfoViewModel: DeviceInfoViewModel = koinViewModel()
                DeviceInfoRoute(
                    viewModel = deviceInfoViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<ScreenTestRoute> { backStackEntry ->
                val screenTestViewModel: ScreenTestViewModel = koinViewModel()
                ScreenTestRoute(
                    viewModel = screenTestViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<MetalDetectorRoute> { backStackEntry ->
                val metalDetectorViewModel: MetalDetectorViewModel = koinViewModel()
                MetalDetectorRoute(
                    viewModel = metalDetectorViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<AppManagerRoute> { backStackEntry ->
                val appManagerViewModel: AppManagerViewModel = koinViewModel()
                AppManagerRoute(
                    viewModel = appManagerViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }

            composable<FakeDetailRoute> { backStackEntry ->
                val fakeDetailViewModel: FakeDetailViewModel = koinViewModel()
                FakeDetailToolRoute(
                    viewModel = fakeDetailViewModel,
                    onBack = { navController.safePopBackStack(backStackEntry) }
                )
            }
        }
    }
}

private fun NavHostController.safeNavigate(route: Any) {
    if (currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) {
        navigate(route) { launchSingleTop = true }
    }
}

private fun NavHostController.safePopBackStack(fromEntry: NavBackStackEntry) {
    if (fromEntry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) && previousBackStackEntry != null) {
        popBackStack()
    }
}
