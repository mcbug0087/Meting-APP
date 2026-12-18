# MetingPlayer

MetingPlayer 是一个基于 Kotlin + Jetpack Compose 的 Android 音乐播放器客户端，通过用户自建的 [Meting API](https://github.com/metowolf/MetingAPI) 兼容服务访问网易云、QQ 音乐、酷狗、酷我、百度、虾米等平台的公开接口。

- 包名：`com.mcbug087.metingplayer`
- 版本：1.0.0（versionCode 1）
- 最低系统：Android 8.0（API 26），目标 SDK 35

## 免责声明

本项目仅用于学习 Android 开发与 API 客户端实现，**不提供、不内置任何音乐内容或 API 服务端**，也不包含任何绕过版权保护、付费限制的功能。

- 所有音频、封面、歌词均来自用户自行配置的第三方 Meting 服务及其上游平台，版权归各平台与版权方所有。
- 使用本项目产生的任何后果（包括但不限于账号风险、版权纠纷、服务不可用）由使用者自行承担。
- 请勿将本项目用于商业用途或任何侵犯版权的行为，请在下载/试听后 24 小时内删除相关内容。
- 若你不同意上述条款，请立即停止使用并删除本应用。

## 功能

### 搜索与浏览
- 六个平台切换：网易云、QQ 音乐、酷狗、酷我、百度、虾米。
- 支持各平台提供的搜索类型（单曲 / 专辑 / 歌单 / 用户，视平台而定），分页加载。
- 搜索结果直接播放、加入队列、收藏、加入歌单或下载。
- 通过分享链接或歌单 ID 导入远端歌单并整单播放。

### 播放
- Media3 ExoPlayer + MediaSessionService，支持后台播放与系统媒体通知。
- 自定义通知栏：封面、歌名歌手、播放/暂停、上一首/下一首、进度、倍速显示。
- 播放队列：顺序 / 单曲循环 / 列表循环 / 随机播放。
- 倍速播放 0.5x – 2.0x（0.5 / 0.75 / 1.0 / 1.25 / 1.5 / 1.75 / 2.0），重启应用后保持。
- 音质自动降级：2000 → 320 → 192 → 128 kbps，当前档不可用时自动尝试下一档。
- 耳机拔出自动暂停；播放进度与队列持久化，重启后可恢复。

### 歌词
- 解析 LRC 歌词并跟随播放高亮滚动。
- 可选显示翻译歌词（若接口返回）。
- 歌词按 `lyric_id` 单独请求，可与音频 `url_id` 不同。

### 媒体库
- 收藏（本地 Room 持久化）、最近播放历史。
- 本地歌单：创建、重命名、删除、增删歌曲、排序播放。
- 下载：后台队列（WorkManager 串行执行）、断点续传（HTTP Range）、同时保存封面与歌词。
- 媒体库备份导出 / 导入（JSON，`version: 1`）。

### 设置
- API 地址（Base URL）、AUTH secret、默认平台、默认音质、封面尺寸。
- 深色模式、动态取色（Material You）、歌词翻译开关。
- 连接测试：验证地址是否可访问、返回是否符合 Meting 格式。

## 技术栈

| 分类 | 选型 |
| --- | --- |
| 语言 / UI | Kotlin 2.0.21、Jetpack Compose（Material 3，BOM 2024.12.01） |
| 架构 | 单 Activity + MVVM + Kotlin Flow，Hilt 依赖注入 |
| 播放 | Media3 ExoPlayer / MediaSession 1.5.1 |
| 网络 | Retrofit 2.11 + OkHttp 4.12 + kotlinx.serialization |
| 本地存储 | Room 2.6.1（收藏 / 历史 / 歌单 / 下载任务）、DataStore Preferences |
| 图片 | Coil 2.7 |
| 后台任务 | WorkManager 2.10 + Hilt Worker |
| 构建 | AGP 8.7.3、Gradle 8.11.1（Wrapper）、JDK 17、KSP |

## 构建

### 环境要求
- JDK 17
- Android SDK Platform 35 与 Build-Tools 35.0.0
- 无需额外配置签名，Debug 构建使用默认调试签名

### 本地构建

```bash
# 在仓库根目录
cd MetingPlayer

# Debug APK
./gradlew assembleDebug
# 输出：app/build/outputs/apk/debug/app-debug.apk

# 单元测试
./gradlew testDebugUnitTest
# 报告：app/build/reports/tests/testDebugUnitTest/index.html
```

首次构建前请确认 `local.properties` 指向本机 SDK，或设置环境变量 `ANDROID_HOME`：

```properties
sdk.dir=/path/to/Android/Sdk
```

### 持续集成

仓库内置 GitHub Actions 工作流 [`.github/workflows/android.yml`](../.github/workflows/android.yml)：

- 触发条件：push / pull request 到 `main`、`master`，以及手动 `workflow_dispatch`。
- 步骤：JDK 17 → Android SDK 35 → `./gradlew assembleDebug testDebugUnitTest`。
- 产物：Debug APK 与单元测试报告作为 Artifact 上传。

## 首次使用

1. 安装并打开应用，进入引导页（或「设置」页）。
2. 填写 **API 地址**：你自建的 Meting 服务根地址，例如 `https://meting.example.com/api`（必须以 `http://` 或 `https://` 开头）。
3. 若服务端启用了 `AUTH`，填写同一 secret；未启用则留空。
4. 点击「测试连接」，成功后会显示响应耗时与示例请求地址。
5. 选择默认平台与音质，返回首页开始搜索。

> 本应用不内置任何 API 地址与密钥，所有请求参数（`server` / `type` / `id` 等）严格按 Meting 规范拼接，详见 [docs/api-contract.md](docs/api-contract.md)。

## 项目结构

```
MetingPlayer/
├── app/src/main/java/com/mcbug087/metingplayer/
│   ├── data/
│   │   ├── remote/      # Meting API 客户端、URL 构造、AUTH 签名
│   │   ├── local/       # Room 实体/DAO、DataStore
│   │   ├── repository/  # 搜索、媒体库、歌词、下载、播放状态
│   │   ├── player/      # 播放服务、媒体源解析、歌曲编解码
│   │   └── download/    # WorkManager 下载调度与 Worker
│   ├── domain/
│   │   ├── model/       # Song、Platform、UserSettings 等
│   │   └── util/        # LRC 解析、音质降级、倍速、歌单 ID 提取
│   ├── di/              # Hilt 模块
│   └── ui/              # Compose 页面、组件、主题、导航
├── app/src/test/        # 单元测试（JUnit4）
└── docs/api-contract.md # 已核对的接口契约
```

## 已知限制

- 虾米音乐服务已停止运营，`server=xiami` 多数情况下无可用音源；应用保留该选项仅为与 Meting 服务端协议保持一致。
- 音源可用性完全取决于上游平台与你的 Meting 服务端版本；部分歌曲只会返回空响应（不可播放）。
- 应用的搜索类型选项以各平台实际能力为限，不做伪造。
- 未实现：账号登录、付费内容、均衡器、睡眠定时、桌面歌词。
- 仅针对手机竖屏设计，未适配平板 / 横屏布局。

## 相关文档

- [API 契约（docs/api-contract.md）](docs/api-contract.md)
- 上游服务端：[metowolf/MetingAPI](https://github.com/metowolf/MetingAPI)

## 许可

本项目仅供学习交流使用，未附带开源许可证；如需二次分发请先获得作者许可，并自行承担相关平台的服务条款与版权责任。
