# 验证记录

验证日期：2026-11-25（用户时区）。

## 工程与构建

- Gradle Wrapper 固定 9.3.1；AGP 9.1.1；Compose + Fragment + MVVM。
- 最低 Android API 26，compileSdk / targetSdk 36。
- Debug APK：`app/build/outputs/apk/debug/app-debug.apk`。
- 首次构建因网络较慢需要下载 Compose/KSP 依赖。本次验证使用可选 Central 镜像，随后离线复核。

```sh
./gradlew assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug -PuseMavenMirror=true --offline
```

## 自动化验证

- 7 个 JVM 单元测试全部通过：月末日期锚点、闰年、跨年周周期、金额精度、非法金额、按月折算、CSV 转义。
- 4 项 Android instrumentation 测试全部通过：新增/编辑/处理/停用/启用/删除；表单校验及草稿恢复；中英文切换与持久化；手机及横屏双栏、搜索。
- 设备：Pixel 8 模拟器，Android 16 / API 36，1080 × 2400，旋转后 2400 × 1080。
- Lint 0 错误、15 个版本提示警告；剩余警告为固定 Gradle/AndroidX 版本以及 targetSdk 并非最新版本的提示。
- 验证过程修复了无障碍添加标签、保存提示跨页面重复，以及宽屏添加按钮遮挡详情的问题。

设备测试通过官方 instrumentation runner 直接运行。Gradle 的 UTP 测试平台依赖下载受网络影响；以下方式使用相同测试 APK，避开该下载环节：

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w com.delivery.bill.cue.test/androidx.test.runner.AndroidJUnitRunner
```

最终执行日志保存在 `docs/device-tests.txt`；单元测试与 Lint 报告位于 `app/build/reports`。

## 界面检查

自动捕获截图位于 `docs/screenshots/qa/`：首页、搜索、详情、编辑、设置、横屏列表与详情。

已查看实际渲染的手机首页、编辑页与横屏双栏，检查绿色/琥珀配色、文本换行、间距、操作区域、列表与详情布局。样式依据原 HTML 源码核对；未进行原 HTML 截图与原生截图的像素级比对。

## 语言

- 默认跟随系统；英文为基础资源，中文位于 `values-zh`。
- 设置支持跟随系统、English、简体中文，选择持久化。
- 用户填写的名称不翻译；金额币种沿用原型的 USD。
- 两种语言随包分发，切换不依赖联网下载资源。

## 仍需目标设备验收

- 真实 Pad、折叠屏及厂商铰链姿态；目前验证了模拟器手机/横屏双栏，已接入 WindowManager 折叠特征。
- 字体极限放大、各厂商暗色表现与后台省电策略。
- 系统实际通知送达时间；WorkManager 非精确闹钟，可能延迟。项目日期与提醒调度已实现，不应将定时触发视为精确送达保证。
