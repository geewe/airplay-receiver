# AirPlay Receiver — tvOS 中文 UI 定制版（Android TV 盒子）

> 基于开源项目 [jqssun/android-airplay-server](https://github.com/jqssun/android-airplay-server)（UxPlay 内核，**GPLv3**）的电视盒子定制版：**只重写 UI / 主题 / 中文文案**，协议引擎（`service/`、`renderer/`、`bridge/`、`jniLibs/*.so`）保持上游。当前版本号 `v0.0.37`（包名 `io.github.jqssun.airplay`）。

把 Android 电视盒子变成 **AirPlay 2 接收器**：支持 iPhone / iPad / Mac 的**屏幕镜像**、**音频推送**（含封面、歌词行标题、进度）与 **AirPlay 视频**。

## 界面截图（实机 1280×720）

| 01 默认页 · 等待投屏 | 05 设置页 |
|---|---|
| ![等待投屏](docs/screenshots/airplay-idle.png) | ![设置](docs/screenshots/airplay-settings.png) |

各界面设计稿（`ui-mockup` 毛玻璃 5 屏设计，02 音乐 / 03 视频 / 04 镜像 / 05 设置）：

| 02 音乐播放页 | 03 视频播放页 |
|---|---|
| ![02 音乐](docs/screenshots/design-02-music.png) | ![03 视频](docs/screenshots/design-03-video.png) |

| 04 屏幕镜像页 | 05 设置页 |
|---|---|
| ![04 镜像](docs/screenshots/design-04-mirror.png) | ![05 设置](docs/screenshots/design-05-settings.png) |

## 界面与功能（本定制版）

- **Compose 毛玻璃 tvOS 风 UI**，按 1280×720 设计像素等比适配（`CompositionLocalProvider(LocalDensity provides Density(swPx/1280f, fontScale=1f))`）：
  - **01 等待投屏（默认页）**：玻璃占位封面 + 「等待投屏」标题 + 说明 + 功能 pill + 置灰进度/控制键；确定键打开设置
  - **02 音乐播放页**：封面 + NOW PLAYING + 歌词标题（独立小组件 `TvTrackTitle`，单行固定高度、长句自动缩字号）+ `歌手 · 专辑` + `来自 iPhone · 音乐` pill + 渐变进度条 `mm:ss / -mm:ss` + 五键控制 + 底部按键提示
  - **03 AirPlay 视频**：全屏视频 + 控制条（沿用并换肤）
  - **04 屏幕镜像页**：预览卡（LIVE 标 / PiP / 全屏按钮）+ 设备信息 + 延迟/分辨率/已连接时长统计卡 + 红色「停止镜像」+ 底部提示（默认不自动全屏，`AUTO_FULLSCREEN` 默认 false）
  - **05 设置页**：AirPlay 接收开关、服务状态、设备名称、开机自动启动、连接的设备、使用帮助
- **性能优化**：iPhone 汽水音乐等 App 把每句歌词作为 `title` 元数据频繁推送 → 服务端 `onMetadata/onProgress` title-only 更新直接跳过 MediaSession/通知/DACP 重建，其余重活（`mediaSession.setMetadata`、带大图 `notify`、`refresh`）用主线程 `postDelayed` 合并；`onCoverArt` 解码移出 native 线程
- **与设置 App（`geewe/apple-tv-settings`）联动**：
  - `ControlReceiver`：`CONTROL_START` / `CONTROL_STOP` / `CONTROL_SET_NAME`（受 `android.permission.DUMP` 保护）
  - 只读 `StatusProvider`：`content://io.github.jqssun.airplay.status`（列 `json`：`running / connections / serverName / title / artist / album / playing / audioOnly / mirroring / videoPlayback / port`）
  - `SettingsReceiver` 广播设置；`BootReceiver` 开机自启（`boot_auto_start` 默认 true）
- 上游特性全部保留：H.264/H.265 镜像、AAC-ELD/LC + ALAC 音频、HLS 视频、PiP、PIN 码、调试信息、媒体通知等

## 构建

```bash
./build_apk.sh
# 输出 TvBoxAirPlayReceiver.apk（约 8.3MB）
```

- 工具链：Gradle 9.8.1 + AGP 9.4.1，`compileSdk/targetSdk = 36`（SDK 只有 android-36 时需用 36 常量替代 `ACCESS_LOCAL_NETWORK` / `CINNAMON_BUN`）
- 本机系统代理 `192.168.2.24:7890` 会让 dl.google.com 超时 → `gradle.properties` 已设 `systemProp.http.nonProxyHosts=*`
- native 子模块为空：`app/src/main/jniLibs/armeabi-v7a/*.so` 为上游预编译库（已随仓库提供），并已移除 CMake 配置
- 签名：需使用与设备上已装版本一致的 keystore（仓库不含 `.jks`）；换签名需先 `pm uninstall` 再装，然后广播 `SettingsReceiver` 恢复 `server_name`

## 下载

- **APK**：见本仓库 [Releases](../../releases)（`TvBoxAirPlayReceiver.apk`，v0.0.37）
- 配套设置 App：[geewe/apple-tv-settings](https://github.com/geewe/apple-tv-settings)

## 许可

本项目继承上游 **GPL-3.0** 许可（见 [LICENSE](LICENSE)），内核为 [UxPlay](https://github.com/FDH2/UxPlay)。修改/再分发请遵守 GPLv3。

---

## 上游原始 README（jqssun/android-airplay-server）

# AirPlay Receiver for Android

[![Stars](https://img.shields.io/github/stars/jqssun/android-airplay-server)](https://github.com/jqssun/android-airplay-server)
[![GitHub](https://img.shields.io/github/downloads/jqssun/android-airplay-server/total?label=GitHub&logo=GitHub)](https://github.com/jqssun/android-airplay-server/releases)
[![license](https://img.shields.io/badge/License-GPLv3-blue.svg)](https://github.com/jqssun/android-airplay-server/blob/main/LICENSE)
[![build](https://img.shields.io/github/actions/workflow/status/jqssun/android-airplay-server/apk.yml?label=build)](https://github.com/jqssun/android-airplay-server/actions/workflows/apk.yml)
[![release](https://img.shields.io/github/v/release/jqssun/android-airplay-server)](https://github.com/jqssun/android-airplay-server/releases)

A fully featured free and open-source implementation of AirPlay for Android that turns your device into an AirPlay-compatible display and speaker, based on [UxPlay](https://github.com/FDH2/UxPlay). It is the first open-source AirPlay 2 receiver for Android and Android TV, and works with iOS/iPadOS, macOS devices as well as other sender implementations.

[<img height="48" alt="Get it on Google Play" src="https://jqssun.github.io/images/badges/google-play-store.svg">](https://play.google.com/store/apps/details?id=io.github.jqssun.airplay)
[<img height="48" alt="Get it on F-Droid" src="https://jqssun.github.io/images/badges/fdroid.svg">](https://f-droid.org/packages/io.github.jqssun.airplay)
[<img height="48" alt="Get it on GitHub" src="https://jqssun.github.io/images/badges/github.svg">](https://github.com/jqssun/android-airplay-server/releases/latest)

<video loop src='https://github.com/user-attachments/assets/79ed7c0c-0102-43cc-8816-4f00ce6a4199' alt="demo" width="200" style="display: block; margin: auto;"></video>

## Compatibility

- Android 7.0+, including Android TV
- AirPlay devices on the same subnet, including iOS/iPadOS, macOS devices, or other sender implementations

## Features

- Screen mirroring with H.264 and H.265 (HEVC) video decoding
- Audio streaming with AAC-ELD, AAC-LC and ALAC audio decoding
- Video playback with support for HLS, downloads, and remote controls
- Music playback with track information, cover art, and remote controls
- Support for Android TV with directional pad navigation and seeking controls
- Support for Picture-in-Picture, automatic resolution and mode switching
- Optional PIN authentication
- Video resolution, overscan, and frame rate control
- Audio latency control and support for software decoder fallback
- Debug overlay with real-time statistics (FPS, bitrate, codec, resolution, frame count, audio volume, etc.)
- Android native media session integration with notification controls
- Wired secondary display for macOS/iPadOS devices over USB tethering

> [!WARNING]
> DRM content (e.g. from the Apple TV application) is not supported.

## Configure from ADB

On devices without a display, settings can also be changed over ADB. The receiver is protected by `android.permission.DUMP` so regular installed apps cannot change them. Values are passed as text using `--es`. Using `adb shell`:

```bash
export KEY="server_name" VALUE="Speaker"
am broadcast -n io.github.jqssun.airplay/.SettingsReceiver -a io.github.jqssun.airplay.SET_SETTING --es key "$KEY" --es value "$VALUE"
```

To list all settings with their current values as JSON:

```bash
am start -n io.github.jqssun.airplay/.MainActivity
am broadcast -n io.github.jqssun.airplay/.SettingsReceiver -a io.github.jqssun.airplay.LIST_SETTINGS
```

## Implementation

This application uses the C-based [UxPlay](https://github.com/FDH2/UxPlay) library to implement the AirPlay/RAOP protocol, with a JNI bridge to the Android application layer. Audio can be decoded via MediaCodec or a software ALAC decoder, while mirroring video is decoded via MediaCodec and rendered to a SurfaceView. HLS sessions are served through a local playlist proxy.

When using USB tethering, the Android device can act as a reliable secondary display over a wired connection. Apple devices natively support USB tethering over CDC-NCM, so on Android devices that default to RNDIS, you may need to switch to CDC-NCM over ADB:

```bash
adb shell settings put global tether_force_usb_functions 1
```

```mermaid
flowchart LR
    AppleDevice["Apple Device (Sender)"]
    UxPlay["UxPlay (C/JNI)<br/>RAOP + mDNS<br/>FairPlay + HLS"]
    AndroidApp["Android (Receiver)<br/>MediaCodec + AudioTrack<br/>ExoPlayer (HLS)"]

    AppleDevice -- "RAOP / HLS" --> UxPlay
    UxPlay --> AndroidApp
```

CMake is used for native C/C++ components under [`app/src/main/cpp`](app/src/main/cpp). Submodules must be initialized before building. 

```bash
git submodule update --init --recursive
./gradlew assembleDebug
```

Check out the [CI](https://github.com/jqssun/android-airplay-server/blob/main/.github/workflows/apk.yml) for more details on reproducible builds.

## Credits

- [UxPlay](https://github.com/FDH2/UxPlay) for the AirPlay/RAOP server implementation
- [FFmpeg](https://ffmpeg.org) for the lossless audio decoder
- [Next Player](https://github.com/anilbeesetti/nextplayer) for the video player

---

Disclaimer: This project is not affiliated with Apple Inc.
