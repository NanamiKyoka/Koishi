package com.nanami.koishi.core.di

import com.nanami.koishi.feature.home.HomeViewModel
import com.nanami.koishi.feature.home.poetry.PoetryViewModel
import com.nanami.koishi.feature.settings.SettingsViewModel
import com.nanami.koishi.feature.tools.app_manager.AppManagerViewModel
import com.nanami.koishi.feature.tools.bili_cover.BiliCoverViewModel
import com.nanami.koishi.feature.tools.bmi_calculator.BmiCalculatorViewModel
import com.nanami.koishi.feature.tools.color_picker.ColorPickerViewModel
import com.nanami.koishi.feature.tools.compass.CompassViewModel
import com.nanami.koishi.feature.tools.currency_converter.CurrencyConverterViewModel
import com.nanami.koishi.feature.tools.date_time_calculator.DateTimeCalculatorViewModel
import com.nanami.koishi.feature.tools.unit_converter.UnitConverterViewModel
import com.nanami.koishi.feature.tools.decision_maker.DecisionMakerViewModel
import com.nanami.koishi.feature.tools.device_info.DeviceInfoViewModel
import com.nanami.koishi.feature.tools.exif_cleaner.ExifCleanerViewModel
import com.nanami.koishi.feature.tools.fake_detail.FakeDetailViewModel
import com.nanami.koishi.feature.tools.grid_split.GridSplitViewModel
import com.nanami.koishi.feature.tools.image_compress.ImageCompressViewModel
import com.nanami.koishi.feature.tools.image_obfuscation.ImageObfuscationViewModel
import com.nanami.koishi.feature.tools.image_search.ImageSearchViewModel
import com.nanami.koishi.feature.tools.image_sketch.ImageSketchViewModel
import com.nanami.koishi.feature.tools.image_stitching.ImageStitchingViewModel
import com.nanami.koishi.feature.tools.lan_transfer.LanTransferViewModel
import com.nanami.koishi.feature.tools.meme_maker.MemeMakerViewModel
import com.nanami.koishi.feature.tools.metal_detector.MetalDetectorViewModel
import com.nanami.koishi.feature.tools.mini_apps.MiniAppsViewModel
import com.nanami.koishi.feature.tools.mirage_tank.MirageTankViewModel
import com.nanami.koishi.feature.tools.noise_meter.NoiseMeterViewModel
import com.nanami.koishi.feature.tools.pdf_tool.PdfToolViewModel
import com.nanami.koishi.feature.tools.spirit_level.SpiritLevelViewModel
import com.nanami.koishi.feature.tools.postal_code.PostalCodeViewModel
import com.nanami.koishi.feature.tools.prism_tank.PrismTankViewModel
import com.nanami.koishi.feature.tools.qr_tool.QrToolViewModel
import com.nanami.koishi.feature.tools.screen_test.ScreenTestViewModel
import com.nanami.koishi.feature.tools.today_in_history.TodayInHistoryViewModel
import com.nanami.koishi.feature.tools.video_to_gif.VideoToGifViewModel
import com.nanami.koishi.feature.tools.watermark.WatermarkViewModel
import com.nanami.koishi.feature.tools.web_share.WebShareViewModel
import com.nanami.koishi.feature.tools.worth_calculator.WorthCalculatorViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val viewModelModule = module {

    viewModel { HomeViewModel(get(), get(), get(), get(), get(), get(), get()) }
    viewModel { PoetryViewModel(get(), get()) }
    viewModel { SettingsViewModel(get(), get(), get(), get(), get()) }

    viewModel { BiliCoverViewModel(get(), get()) }
    viewModel { BmiCalculatorViewModel(get(), get()) }
    viewModel { ColorPickerViewModel(get(), get()) }
    viewModel { CurrencyConverterViewModel(get(), get()) }
    viewModel { UnitConverterViewModel(get(), get()) }
    viewModel { DateTimeCalculatorViewModel(get(), get()) }
    viewModel { DecisionMakerViewModel(get(), get(), get()) }
    viewModel { GridSplitViewModel(get()) }
    viewModel { ImageCompressViewModel(get()) }
    viewModel { ExifCleanerViewModel(get()) }
    viewModel { FakeDetailViewModel(get(), get()) }
    viewModel { ImageObfuscationViewModel(get()) }
    viewModel { ImageSearchViewModel(get(), get()) }
    viewModel { ImageSketchViewModel(get()) }
    viewModel { ImageStitchingViewModel(get()) }
    viewModel { MemeMakerViewModel(get(), get(), get()) }
    viewModel { MiniAppsViewModel(get(), get()) }
    viewModel { MirageTankViewModel(get(), get()) }
    viewModel { PrismTankViewModel(get(), get()) }
    viewModel { CompassViewModel(get(), get()) }
    viewModel { SpiritLevelViewModel(get(), get(), get()) }
    viewModel { NoiseMeterViewModel(get(), get(), get()) }
    viewModel { DeviceInfoViewModel(get(), get()) }
    viewModel { ScreenTestViewModel(get()) }
    viewModel { MetalDetectorViewModel(get(), get()) }
    viewModel { AppManagerViewModel(get()) }
    viewModel { PostalCodeViewModel(get(), get(), get(), get()) }
    viewModel { QrToolViewModel(get()) }
    viewModel { TodayInHistoryViewModel(get(), get(), get()) }
    viewModel { VideoToGifViewModel(get(), get()) }
    viewModel { PdfToolViewModel(get()) }
    viewModel { WatermarkViewModel(get()) }
    viewModel { WorthCalculatorViewModel(get()) }
    viewModel { LanTransferViewModel(get(), get()) }
    viewModel { WebShareViewModel(get(), get()) }
}
