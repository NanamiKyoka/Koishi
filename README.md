<div align="center">

# Koishi

<p align="center">
  <img src="app/src/main/res/icon.png" alt="Koishi" width="128" height="128"/>
</p>

**基于 Kotlin 与 Jetpack Compose 的本地 Android 工具箱**

收录日常常用的图片、文件、文本、传感器、生活与计算工具，无需登录，打开即用。

[![Release](https://img.shields.io/github/v/release/NanamiKyoka/Koishi?include_prereleases&label=release)](https://github.com/NanamiKyoka/Koishi/releases)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue.svg)](LICENSE)

![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-KlickUI-4285F4?logo=jetpackcompose&logoColor=white)

[功能特性](#功能特性) · [工具一览](#工具一览) · [设计系统](#设计系统) · [下载安装](#下载安装) · [从源码构建](#从源码构建) · [项目结构](#项目结构)

</div>

---

## 简介

Koishi 大部分功能在设备本地完成，不上传用户数据；仅汇率、以图搜图、历史上的今天、邮编（海外查询及首次下载离线库）等联网工具会访问对应的第三方公开接口，其中部分服务支持自行填入本机保存的 API Key。

- 🎨 **10 套主题**：恋恋、动态取色（Monet）、Catppuccin、Nord、Tokyo Night、Gruvbox、Rosé Pine、Everforest、薰衣草、黑白
- 🌗 **明暗切换**：支持浅色、深色、跟随系统，以及深色模式下的 OLED 纯黑背景

## 界面预览

| ![浅色模式](/res/pic/light.jpg) | ![深色模式](/res/pic/dark.jpg) |
| :----------------------------------------------------------: | :----------------------------------------------------------: |
| 浅色模式 | 深色模式 |

## 功能特性

| 能力 | 说明 |
| --- | --- |
| 工具箱 | 分类浏览、关键词搜索、搜索历史与顶部最近使用快捷条 |
| 收藏 | 长按工具芯片或点击收藏图标，将常用工具收进收藏页 |
| 主题与外观 | 10 套预设配色 + Android 12+ 动态取色 + 纯黑模式，支持中英文切换 |
| 备份与同步 | 基于 Room 的统一配置与工具数据存储，支持 WebDAV 同步与本地导入导出 |
| 相册输出 | 导出图片按工具分目录写入 `Pictures/Koishi/<工具名>` |
| 崩溃页 | 独立进程展示异常堆栈与版本信息，支持一键复制日志 |

## 工具一览

### 图片应用

| 工具 | 简介 |
| --- | --- |
| 🖼️ **图片拼接** | 支持横向、纵向拼接与影视台词拼图，可调间距、背景色、去黑边与压缩 |
| 🔢 **多格切图** | 按方格或自定义行列切分图片，支持九宫格与批量保存 |
| 🌀 **图片混淆** | 基于番茄空间曲线（广义希尔伯特 + 黄金分割）、Logistic 混沌（PicEncrypt）与 MD5 置乱的无损混淆与还原 |
| 👻 **幻影坦克** | 基于 Alpha 通道合成白底与黑底双图，支持彩色模式、棋盘格空间调和与还原 |
| 🔆 **光棱坦克** | 通过亮度分层与斜纹交织隐藏图像，调高曝光即可显影，支持制作与还原 |
| 📱 **二维码工具** | 生成与美化二维码（点样式、颜色、Logo、背景图、边距），支持相机与相册扫码 |
| 🔍 **以图搜图** | 通过 SauceNAO、trace.moe 与 Google Lens 以图搜图，支持配置 SauceNAO API Key |
| 💧 **水印图** | 为图片平铺文字或图片水印，可调字体、颜色、旋转、缩放与间距 |
| ✏️ **图片素描** | 将照片转为铅笔素描线稿，可调模糊半径 |
| 🎞️ **视频转GIF** | 裁剪视频片段并调整分辨率与帧率，导出为 GIF |
| 📺 **B站封面获取** | 提取 B 站视频、专栏、图文与直播的原图封面 |
| 🩵 **表情包制作** | 在底图上叠加贴纸与文字，支持前景置顶遮罩（画笔/钢笔）与导出 |
| 🎨 **取色器** | 从图片中取色并放大微调，支持多格式复制与色值收藏 |
| 🗜️ **图片压缩** | 批量压缩与转换 JPEG、PNG、WebP，支持目标体积与清除 EXIF |
| 🧼 **EXIF 查看与清理** | 查看位置、设备与拍摄参数，支持单张及批量无损清除 EXIF |

> 🩵 表情包制作的柴郡贴纸素材不随安装包内置，首次使用时从仓库 `res/meme` 按需下载到本地。

### 文件应用

| 工具 | 简介 |
| --- | --- |
| 📡 **局域网快传** | 局域网内设备直连互传文件与文本，兼容 LocalSend v2.2 协议，支持 HTTPS/mTLS、SHA-256 校验与断点重试 |
| 🌐 **局域网网页快传** | 开启本地 HTTP 网页服务，同局域网设备用浏览器扫码即可互传文件，支持访问口令、流式下载与拖拽上传 |
| 📄 **PDF 工具** | 支持多图合成 PDF 与 PDF 逐页导出高清图片，可调页面规格与页码范围 |

### 文本应用

| 工具 | 简介 |
| --- | --- |
| 🧾 **JSON 格式化** | 校验、格式化与压缩 JSON，支持 2/4 空格缩进与大文件流式处理 |
| 🔤 **Base64 / URL 编解码** | 进行 Base64（标准 / URL-safe / padding）与 URL 编码解码 |
| #️⃣ **MD5 / SHA 哈希** | 计算文本与文件的 MD5、SHA-1、SHA-256 与 SHA-512 摘要 |
| 🔎 **正则提取替换** | 正则匹配提取与捕获组替换 |
| 🧹 **文本整理** | 大小写转换、按行去重、排序与字数统计 |
| 🆚 **文本对比** | 逐行对比两段文本的新增与删除差异 |
| 🔑 **随机密码生成器** | 按长度与字符集生成随机密码，显示熵与强度 |

### 设备应用

| 工具 | 简介 |
| --- | --- |
| 🧭 **指南针** | 显示方向、方位角与设备俯仰横滚角度，支持锁定读数 |
| 🫧 **水平仪** | 检测平面水平度与边角倾斜度，支持零点校准与锁定读数 |
| 🔊 **噪音测量** | 测量环境声压分贝并记录峰值与等效声级，支持校准偏移与计权切换 |
| 📟 **设备信息** | 查看系统构建、处理器频率、内存存储、电池、屏幕与传感器参数 |
| 🖥️ **屏幕检测** | 检测屏幕坏点烧屏、灰阶色阶、多点触控、实时刷新率与边缘对齐 |
| 🧲 **金属探测** | 实时监测三轴磁场强度与波形变化，支持阈值告警 |
| 🧩 **应用管理** | 浏览已安装应用详情、签名摘要，支持导出与分享 APK 安装包 |

### 生活应用

| 工具 | 简介 |
| --- | --- |
| 📅 **历史上的今天** | 按时间轴浏览当日历史事件与详情，支持配置 ShowAPI appKey |
| 🎲 **做个决定** | 转盘与摇签筒随机抽选，支持自定义主题、权重与 JSON 导入导出 |
| 📏 **尺子** | 屏幕直尺与相机量角器，支持按 ID-1 卡片校准尺寸 |

### 计算应用

| 工具 | 简介 |
| --- | --- |
| 💱 **汇率换算** | 多币种与贵金属汇率换算，支持同步最新汇率 |
| 🔄 **万能单位换算** | 支持长度、面积、质量、温度、数据等 13 类常用单位换算 |
| 🕒 **日期时间计算器** | 日期间隔、日期推算、年龄计算与时区换算 |
| ⚖️ **BMI 计算** | 计算 BMI 并记录历史变化趋势 |
| 💼 **工作性价比计算** | 结合薪资、工时、通勤与环境评估工作性价比 |

### 查询应用

| 工具 | 简介 |
| --- | --- |
| 📮 **邮编查询** | 双向查询邮政编码与地区，支持中国大陆离线库及多国邮编查询 |

### 其他应用

| 工具 | 简介 |
| --- | --- |
| 📦 **轻应用** | 收藏常用网页并在内置 WebView 中打开，支持桌面模式、拖动排序与数据清理 |

> 新增工具时在 `core/data/repository/ToolRepository.kt` 注册 `ToolItem`，并在 `navigation/Destinations.kt` 与 `navigation/KoishiNavHost.kt` 添加对应路由即可。

## 设计系统

界面组件与视觉令牌来自 `libs/KlickUI`，主题配置集中在 `core/designsystem`：

- **配色方案**：`AppTheme` 枚举映射 10 套主题，每套主题定义在 `core/designsystem/theme/colorscheme/`
- **动态取色**：Android 12+ 支持系统 Monet 取色
- **纯黑模式**：深色模式下可切换为 OLED 纯黑表面色

## 下载安装

前往 [Releases](https://github.com/NanamiKyoka/Koishi/releases) 下载 APK：

| 文件 | 说明 |
| --- | --- |
| `Koishi-v{版本号}.apk` | 正式签名包 |
| `app-debug.apk` | CI 构建的调试包（`applicationId` 带 `.debug` 后缀，可与正式包共存） |

- 系统要求：**Android 8.0（API 26）及以上**
- 首次安装需在系统设置中允许安装未知来源应用

## 从源码构建

### 环境要求

| 依赖 | 版本 |
| --- | --- |
| JDK | 17 及以上 |
| Android SDK | Platform 37（`compileSdk = 37`） |
| Android Gradle Plugin | 9.4.1 |
| Gradle | 9.6.1 |
| Kotlin | 2.4.21 |

### 克隆与构建

```bash
git clone --recursive https://github.com/NanamiKyoka/Koishi.git
cd Koishi

# 指向本机 Android SDK
echo "sdk.dir=/path/to/Android/Sdk" > local.properties

# 编译 Debug 包
./gradlew :app:assembleDebug

# 编译 Release 包（需先配置签名，见下）
./gradlew :app:assembleRelease
```

产物位于 `app/build/outputs/apk/`。

### 配置签名

Release 构建会读取项目根目录的 `keystore.properties`（已列入 `.gitignore`）。若文件不存在，Release 任务将产出未签名包：

```properties
storeFile=koishi.keystore
storePassword=你的密钥库口令
keyAlias=koishi
keyPassword=你的密钥口令
```

生成密钥库示例：

```bash
keytool -genkeypair -v -keystore koishi.keystore -alias koishi \
  -keyalg RSA -keysize 2048 -validity 36500
```

## 项目结构

```
Koishi/
├── app/
│   └── src/main/
│       ├── java/com/nanami/koishi/
│       │   ├── core/                  # 基础设施
│       │   │   ├── crash/             # 崩溃捕获与崩溃页
│       │   │   ├── data/              # Room 存储、缓存、备份同步、仓储
│       │   │   ├── designsystem/      # 主题、配色、自适应布局、Toast 宿主
│       │   │   ├── di/                # Koin 依赖注入模块
│       │   │   ├── image/             # 图片裁剪、预览、选图组件
│       │   │   ├── model/             # ToolItem / ToolCategory 模型
│       │   │   ├── sensor/            # 传感器辅助
│       │   │   └── util/              # 语言切换、相册目录等工具
│       │   ├── feature/
│       │   │   ├── home/              # 工具箱主页、搜索、一言、最近使用
│       │   │   ├── favorites/         # 收藏页
│       │   │   ├── settings/          # 设置页（外观 / 语言 / 工具可见性 / 备份 / 更新）
│       │   │   └── tools/             # 各独立工具子包
│       │   └── navigation/            # 路由定义、自适应导航壳层与 NavHost
│       └── res/                       # 字符串（values / values-en）、图标等资源
├── libs/KlickUI/                      # UI 组件库子模块
└── gradle/libs.versions.toml          # 依赖版本目录
```

### 主要依赖

`Kotlin` · `Jetpack Compose` · `KlickUI` · `Navigation Compose` · `Room` · `Koin` · `Coroutines / Flow` ·
`kotlinx.serialization` · `OkHttp` · `Ktor` · `BouncyCastle` · `Jsoup` · `Coil` · `material-kolor` ·
`qrcode-kotlin` · `ML Kit Barcode Scanning` · `CameraX` · `Media3` · `AndroidX Browser / WebKit`

## 开源协议

基于 [Apache License 2.0](LICENSE) 发布，可自由使用、修改与分发，请保留原始版权声明。

---

<div align="center">

Made with 🩵 by [NanamiKyoka](https://github.com/NanamiKyoka)

[项目主页](https://github.com/NanamiKyoka/Koishi) · [问题反馈](https://github.com/NanamiKyoka/Koishi/issues)

</div>
