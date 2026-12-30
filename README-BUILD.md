# 墨染江湖 1.1.6 — 宿主兼容性候选版

状态：已用指定工具链构建并同签名覆盖安装；和平精英真实 UI 测试仍显示启动失败，尚未修复验收。不得将本包描述为已验证可用。

本轮恢复原 Demo 的桥接类、attachBaseContext 与 onCreate 调用顺序，补回内部 CloneDispatchService，UI 启动统一调用 ShadowSpaceHost.createAndLaunch(pkg,user)。原 Demo 的 ProbeActivity 与未注册的 EarlyInitProvider 仅放在 reference/，不会进入交付 APK；不包含自动启动其他应用的调试逻辑。主题只设在 MainActivity，保留代理组件的原始继承行为。

本地工程和原安装 APK 已备份于 /root/workspace/moran-backups/20261218-120054/。本轮未清除应用数据、未卸载或修改原 ShadowDemo。

界面直接接入 AndroidLiquidGlass 2.0.2 的 Compose 组件：
`LiquidBottomTabs`、`LiquidBottomTab`、`LiquidButton`、`LiquidToggle`、`LiquidSlider`。

底层分身功能继续使用现有 `shadow-space-sdk.aar` 与五个 ARM64 原生库；原 Java 版工程与安装包保留。

## 构建

服务器已安装 Android SDK 35、JDK 21 以及用户提供的 Gradle 9.6.1 和兼容的 Gradle 8.13。

```bash
export ANDROID_HOME=/opt/android-sdk
cd /root/Moran.mjRDuRhQ/v116
/opt/gradle-8.13/bin/gradle --offline --console=plain assembleDebug
```

当前构建脚本使用 Android Gradle Plugin 8.13.2，必须搭配 Gradle 8.13。
Gradle 9.6.1 已实测：系统移除了 AGP 8 使用的 `InternalProblems` API，必须先升级到支持 Gradle 9 的 AGP 9.x 才能使用。

## 签名

`app/build.gradle` 的 debug 签名读取工程根目录 `moran.jks`。
同包名覆盖安装需使用服务器上此前生成并用于 1.0.x / 1.1.x 的 `moran.jks`（测试签名，密码 `android`，别名 `debug`）。
源码包不附带私钥。

## SDK 说明

`app/libs/shadow-space-sdk.original.aar` 与 `shadow-space-sdk.aar` 均与原 Demo SDK 逐字节相同（SHA-256：9a2ff4b690ff994e7409b79e8f27aeeb65c06e32b0d97a9e071793affebb895e）。实际依赖 original.aar 与预编译 shadow-host.jar；未修改 SDK class header。shadow-host.jar 的 javap 方法指令已与原 Host 源码重编译结果核对一致。原 SDK ClientConfig 的版本标签与默认接口方法不兼容是编译工具链问题，不能因此替换运行时 SDK。

五个核心 arm64 SO 与 NSR 已和成功 APK 逐字节核验一致；Compose 额外携带的 libandroidx.graphics.path.so 不计入这五个核心库。

待继续验证的明确差异：候选为 debuggable 包；Compose 依赖合并引入 androidx.startup.InitializationProvider（原成功 APK 无此 provider）。这两项尚无因果证据，不能宣布为根因。

## Compose 兼容

原 UI 基于 Kotlin Multiplatform + 较新的 Compose。此工程为单平台 Android，使用 Kotlin 2.0.21 + Compose 1.7.0，
保留了原版组件和折射/模糊/透镜实现，仅对少量新平台 API 做了等价适配（如 `toColorLong` 改用 Android `Color.pack`、`graphicsLayer(colorFilter)` 使用 draw layer 兼容实现）。
