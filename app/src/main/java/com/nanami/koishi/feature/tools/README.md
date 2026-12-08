# Feature Tools

本目录按工具拆分子包，每个工具独立维护自己的 UI、状态与处理逻辑。

## 目录约定

每个工具子包通常包含：

- `*Contract.kt`：UI 状态（`UiState`）与用户事件（`UiEvent`）
- `*ViewModel.kt`：状态管理与异步任务调度
- `*Screen.kt`：页面 Composable（使用 `KlickUI` 组件与 `LocalKoishiToastHost`）
- `components/`：仅当前工具使用的子组件或弹窗
- `engine/`：纯计算逻辑、协议实现、本地仓储或数据模型

现有子包：`bili_cover`、`bmi_calculator`、`color_picker`、`compass`、`currency_converter`、`date_time_calculator`、`decision_maker`、`grid_split`、`image_obfuscation`、`image_search`、`image_sketch`、`image_stitching`、`lan_transfer`、`meme_maker`、`mini_apps`、`mirage_tank`、`noise_meter`、`postal_code`、`prism_tank`、`qr_tool`、`ruler`、`spirit_level`、`text_apps`、`today_in_history`、`unit_converter`、`video_to_gif`、`watermark`、`worth_calculator`。

## 接入流程

1. 在 `app/src/main/res/values/` 与 `values-en/` 添加工具名称、描述与页面文案
2. 在 `core/data/repository/ToolRepository.kt` 注册 `ToolItem`
3. 如有仓储或 ViewModel，分别注册到 `core/di/FeatureModule.kt` 与 `core/di/ViewModelModule.kt`
4. 在 `navigation/Destinations.kt` 定义路由，并在 `navigation/KoishiNavHost.kt` 挂载页面入口
