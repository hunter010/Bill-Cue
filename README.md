# Bill Cue

基于 `subscription-bills-v1.html` 的原生 Android App，使用 Kotlin、单 Activity、Fragment、Jetpack Compose 和 MVVM。项目直接位于本目录，原始 HTML 保留不变。

## 构建与运行

- Gradle Wrapper **9.3.1**，Android Gradle Plugin **9.1.1**。
- 使用 AGP 内置 Kotlin 2.2.10、对应 Compose 编译插件及 KSP 2.3.5。
- JDK 17 或更高兼容版本；compileSdk / targetSdk 36，minSdk 26（Android 8.0）。
- Android Studio 打开当前目录。通过 SDK Manager 安装 Android SDK 36，并在未跟踪的 `local.properties` 配置 `sdk.dir`。

```sh
./gradlew assembleDebug
./gradlew testQaUnitTest lintDebug
./gradlew connectedQaAndroidTest
```

如果 Maven Central 连接超时，可临时加 `-PuseMavenMirror=true` 使用 Central 镜像；默认仍使用官方仓库。

Debug APK：`app/build/outputs/apk/debug/app-debug.apk`。

## 语言

首次启动默认跟随系统：中文系统使用简体中文，英文系统使用英文，未支持语言回退到英文。设置提供“跟随系统 / English / 简体中文”，手动选择会持久化。界面、表单校验和通知均已本地化；账单名称等用户数据不会翻译。AAB 关闭语言拆分，保证离线切换时两种语言资源都在包内。

## 功能

- 首页展示按周期折算的每月固定支出与最近到期项目；金额使用 USD，与原型一致。
- 全部项目支持名称/类型搜索，以及订阅、账单、停用筛选。
- 添加与编辑：可选金额、日期、每周/每月/每年/一次性周期、当天或提前 1/3/7 天提醒。
- 详情支持标记本期已处理、推进下次日期、停用/启用、确认删除。
- 标记已处理后，重复项目推进到今天之后的下一期；一次性项目结束并停用。它不代表真实付款。
- 月末、闰年使用原始日期锚点，例如 1 月 31 日 → 2 月末 → 3 月 31 日。
- Room 本地存储；无网络权限、银行连接或自动扣费；不预置虚构账单。
- 设备通知权限在首次保存需要提醒的项目时请求；拒绝仍可保存。
- WorkManager 在设备本地时间约 9:00 提醒，每个到期日期去重；修改/停用/删除同步调整后台任务。
- 设置支持系统通知管理、系统文件选择器导出 CSV、确认清空全部本地记录。
- CSV 保留币种并转义名称，避免表格公式注入。
- 随系统切换暗色；支持字体缩放和边到边布局。

## 架构

```text
MainActivity
  ├─ OverviewFragment（首页 / 全部列表）
  ├─ DetailFragment
  ├─ EditorFragment
  └─ SettingsFragment
       └─ Compose UI → BillViewModel → BillRepository → Room
                                             └─ ReminderScheduler → WorkManager
```

- Fragment 管理页面与生命周期。Compose 管理页面内部布局与组件。
- Activity 作用域 ViewModel 使用 StateFlow 输出数据；SavedStateHandle 保存选中项目、筛选、搜索和编辑草稿。
- 宽度小于 600dp：底部导航；600dp 起：侧边导航；840dp 起：首页/列表与详情并排显示。
- 双栏在同一 OverviewFragment 内共享状态，调整窗口不需要重新查询或复制业务数据。
- WindowManager 读取分隔式折叠特征，双栏布局按竖向铰链分隔；足够宽的横向折叠窗口按上下区域布局。
- 宽窄切换共享列表滚动状态；硬件折叠姿态仍需在目标机型上验收。

## 统计（UI 交互版）

主导航新增“统计”，沿用 Compose + Fragment + MVVM，并复用 Room 的项目数据流。

- 分类：全部、账单、订阅。
- 快捷时间：近 3 周（含今天共 21 天）、近 3 月、近 1 年、近 3 年；月份、年份按日历回退。自定义时间包含开始和结束当天，开始晚于结束时禁止应用。
- 项目：读取数据库全部项目（包括停用项目）供选择；显示类型和周期，同名项目按 ID 分开；也可手动输入名称，忽略大小写做包含匹配。
- 筛选分为编辑和已应用状态。应用后更新结果区域；可重置。条件通过 SavedStateHandle 保存，导航返回及 Activity 重建后保留。
- 单项行可展开所选期间的明细预览，再进入原有项目详情。
- 手机纵向滚动；宽屏为筛选/结果双栏；支持中英文及系统暗色。

**本阶段只实现统计 UI 与筛选交互。** 当前每期金额、名称及匹配项目数来自数据库。区间总额使用“—”，明确标记为统计预览，尚未接入历史费用流水、区间金额计算或费用趋势；匹配数量不是期间实际扣费次数。未对现有数据库做迁移。

统计截图在 `docs/screenshots/qa/statistics-*.png`，验证记录见 `docs/statistics-verification.md`。

## 提醒边界

WorkManager 是可持久化、非精确的后台任务：系统省电、强行停止、厂商后台限制可能延迟通知。已过期项目留在列表中待用户确认；不会补发过期通知。标记处理后才推进下一期，避免把用户未确认的扣费自动视为已处理。周期性任务与应用恢复会重新核对时间安排。

所有停用和删除只影响本工具，不取消服务商订阅。卸载会删除本地数据；需要备份时请先导出 CSV。

## 测试

`BillingTest` 覆盖金额校验与精度、月末锚点、闰年、周周期跨年、按月折算。
`BillFlowTest` 覆盖新增→编辑→处理→停用→启用→删除，以及表单校验与 Activity 重建后草稿恢复。

语言切换及重建后的持久化由 `LanguageTest` 覆盖；`VisualSmokeTest` 检查手机页面、搜索和横屏双栏，并生成截图。

实际执行结果见 `verification.md`。

## 隔离设备测试

设备测试使用 `qa` 构建类型，测试包为 `com.delivery.bill.cue.qa`，与日常安装的 `com.delivery.bill.cue` 数据目录分开。测试会创建和清理 QA 包内的专用测试数据。

```sh
./gradlew assembleQa assembleQaAndroidTest
adb install -r app/build/outputs/apk/qa/app-qa.apk
adb install -r app/build/outputs/apk/androidTest/qa/app-qa-androidTest.apk
adb shell am instrument -w com.delivery.bill.cue.qa.test/androidx.test.runner.AndroidJUnitRunner
```

## Notification inbox

The home bell shows the unread count and opens all saved Bill Cue reminders, newest first. Opening a notification marks it as read. Individual deletion and confirmed Clear all also dismiss matching system alerts without changing future reminder settings.

Reminders retain a snapshot of the project name, amount, currency and due date. They remain readable after project changes or deletion. Due reminders are saved in the inbox even when system notification permission is off. Deleted occurrences are not regenerated. Room migration 1 -> 2 preserves existing bills. Previously dismissed notifications from older app versions cannot be recovered.

See `docs/notifications-verification.md` for validation.

## Retained demo data

The simulator's main Bill Cue app retains 4 bills marked `(Demo)` and 3 demo notifications, including 2 unread. Demo bills have system reminders disabled. The isolated test app is named Bill Cue QA; automated test cleanup cannot touch the main app's demo data.

Only Debug includes the following adb-shell fixture receiver, protected by the platform DUMP permission. Release does not contain it. The receiver fills missing fixed IDs without deleting or overwriting existing rows. Repeating the command does not create duplicates:

```sh
adb shell am broadcast --include-stopped-packages -n com.delivery.bill.cue/com.delivery.bill.cue.debug.DemoDataReceiver
```
