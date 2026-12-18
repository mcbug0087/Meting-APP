# Meting-APP

MetingPlayer：Kotlin + Jetpack Compose 编写的 Android 音乐播放器客户端，对接用户自建的 Meting API 服务。

- 应用源码与构建说明：[MetingPlayer/README.md](MetingPlayer/README.md)
- 接口契约（按源码核对）：[MetingPlayer/docs/api-contract.md](MetingPlayer/docs/api-contract.md)
- 持续集成：`.github/workflows/android.yml` 会在 push / PR 时自动执行 `assembleDebug` 与单元测试，并上传 Debug APK。

## 快速开始

```bash
cd MetingPlayer
./gradlew assembleDebug testDebugUnitTest
```

Debug APK 输出：`MetingPlayer/app/build/outputs/apk/debug/app-debug.apk`。

## 免责声明

本项目仅用于学习与技术研究，不提供任何音乐内容或 API 服务端，也不包含绕过版权保护、付费限制的功能。音频、封面、歌词均来自使用者自行配置的第三方服务及上游平台，版权归原平台与版权方所有。请勿用于商业用途，下载内容请在 24 小时内删除；使用产生的任何后果由使用者自行承担。
