<img src="docs/banner.svg" width="430" alt="dotExpc">

一个聚合了你所有快递和出库码的APP

## 主要功能

- 基于Miuix的现代化UI界面
- 高度优化的软件包体积和缓存管理
- 完善的个性化定制
- 一站式取件码管理
- 聚合两大主流驿站系统身份码，快捷展码出库
- 所有页面均来自官方，保证数据安全

## 特别提醒

本项目为Vibe Coding产物，仅供作者自用，代码质量较差。如有需要请自行重构或修改

### 本机开发设备测试规则

- 在本机开发并连接 adb 设备时，先用 `adb shell getprop ro.product.model` 判断型号：若设备型号为 **PLQ110**，只允许执行 `adb install` 安装操作，**严禁执行任何点击、滑动、按键输入或 `monkey` 启动测试**（只能安装或仅报告已安装）。
- 其它非 PLQ110 测试设备可在用户明确允许范围内进行交互测试。

### 文档修改规则

- 后续不得在没有用户明确说明的情况下对 `README.md` 作出任何修改（包括增删改内容、格式化等）。

## 使用须知

1. 本软件为免费开源软件，您可以免费使用所有功能并在Apache License 2.0的许可下查看和使用源代码
2. 我们尊重您的隐私，您的取件码只保存在本机，不会上传到任何第三方的API端点
3. 本软件为第三方自制软件，与淘宝、拼多多、菜鸟、京东、抖音无任何关联或从属关系
4. 本软件不保存任何登录信息。身份码入口只是跳转到对应官方 App 的快捷方式，身份码由官方 App 自行生成与展示，本软件不读取或破解任何商业接口和数据源
5. 本软件使用了GitHub的代码托管和发行能力，软件内附带的检查更新功能会连接至GitHub获取数据。若您有安全顾虑请勿使用相关功能
6. 软件通过短信读取近期的新取件码，所有数据均不离开本机，应用内只保存识别出的取件码信息和用于去重的加密摘要
7. 本软件使用"一言"API获取主页一言，启用相关功能即代表您同意API提供者对您信息的处理

## 工作方式

### 身份码

本应用不再通过 WebView 展示身份码，也不保存任何登录信息。

首页不再有额外的身份码入口。身份码快捷入口在悬浮底栏的右侧：一颗带快递盒图标的 Miuix 普通 FloatingActionButton（圆形、主题主色、默认阴影，终末地皮肤下仍为信号黄切角方块），点击后在其上方展开一块灰色底板的托盘（连续曲率圆角矩形，用 AndroidLiquidGlass 的 `RoundedRectangle` 连续曲率形状；主题灰面 `surfaceContainerHighest`，终末地皮肤为 `chip` 灰；右缘与按钮对齐），露出淘宝、拼多多、菜鸟、京东、抖音的官方 App 图标（`IdentityApp` 枚举顺序）；点托盘外空白处收起。开启「液态玻璃底栏」时，收起态的按钮与展开的托盘改用 AndroidLiquidGlass 的玻璃样式（与底栏共用 backdrop，vibrancy + 模糊 + 透镜折射；托盘为半透明灰色），与胶囊底栏同材质。
点一下只会把您交给对应的官方 App 打开它的身份码页；身份码只在官方 App 中打开，不再用浏览器兜底。身份码由官方 App 自己生成与展示，本软件不读取、不显示、不保存任何码值。

图标来自 App Store 网页版的官方应用图标。

身份码入口会读取本机安装的官方 App 列表（Android 11+ 首次使用该功能时申请「应用列表」权限）：已安装的官方 App 才显示图标，一个都没安装时底栏右侧的身份码入口整体隐藏；若拒绝该权限，则默认显示全部入口，点击时尝试打开并在每次使用时提示「已尝试打开 请确认已安装该应用」。

打开身份码的深链统一附加 `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TOP`（做法参考 [pickupcode](https://github.com/MashiroJKB/pickupcode) 的 DeepLink 启动逻辑）：官方 App 已在后台运行时，会清掉其路由页上方的旧页面并把深链重新交给路由页处理，从而重新按 `h5Url` 直达身份码页面，而不是只把旧任务切到前台。淘宝用 `taobao://…tbopen/index.html?h5Url=<官方身份码 H5>`；菜鸟身份码用 `tbopen://…?h5Url=<官方菜鸟身份码 H5>` 由淘宝 App 承载（失败才退回菜鸟 App 首页）；拼多多用 `pinduoduo://com.xunmeng.pinduoduo/mdkd/package`，并保留带 `tab=ID_CODE` 的旧入口；京东用 `openapp.jdmobile://virtual?params=…url=…convenient-h5.jd.com/identityCode…`（包名 `com.jingdong.app.mall`，失败退京东订单列表 `des=orderlist` 再退京东首页）；抖音没有单独公开的身份码页，用 `snssdk1128://ecom_order_list` 直达抖音商城订单列表（包名 `com.ss.android.ugc.aweme`），极速版用 `snssdk2329://ecom_order_list`（包名 `com.ss.android.ugc.aweme.lite`，也兼容以正版 scheme 拉起极速版），再退 `snssdk1128://wallet` 与 App 首页。深链都拉不起来时才退回对应官方 App 的首页；不指定包名的兜底深链只有在系统解析结果确实是该官方 App（拼多多 / 京东 / 抖音或极速版）时才启动。`<queries>` 也声明了京东、抖音、抖音极速版的包名与 `openapp.jdmobile` / `snssdk1128` / `snssdk2329` scheme。

### 快捷返回（PiP 画中画 / Android 16 Live 通知，用户可二选一）

通过本应用打开身份码时，本应用会借助 Android 原生的画中画（PiP）功能缩成一个小窗浮在官方 App 上方。
小窗用启动器图标的蓝底铺满，中央是应用图标的快递盒和「点击返回」；返回使用系统画中画自带的「全屏」按钮（Android 12 起单击小窗即可看到），应用不再额外注册画中画动作按钮。
小窗默认按 9:16 的竖向比例出现，这是系统支持下接近最小的默认尺寸；用户仍可双指缩放或在系统里调整。
每次点击身份码快捷入口都会重新走一遍打开对应第三方 App 的流程，同一进程内可以反复使用（Android 12+ 使用系统「自动进入画中画」：应用先在前台打开官方 App，由系统在任务切换时自动缩窗，因此不会被 Android 15/16 的后台启动限制拦截；Android 8.0–11 仍先显式进入画中画再跳转）。
用「关闭」按钮或把画中画拖入关闭区域关掉小窗后，再次从桌面打开应用，身份码快捷入口仍然照常可用；从快捷入口以外的方式离开应用（例如按 Home 键）不会自动进入画中画。

快捷返回有两种模式，用户在「选项 → 行为 → 快捷返回」里自由选用（`AppSettings.quickReturnMode` / `QuickReturnMode`：默认 `PIP`（画中画），或 `LIVE_NOTIFICATION`（Live 通知）；偏好键 `quick_return_mode`，`QuickReturn.currentMode(context)` 直接读 SharedPreferences 以跨 `AppSettings` 实例实时生效）：
- **PiP 模式（默认）**：`QuickReturnPip` 保持原有行为——只取决于系统 PiP 支持与应用 PiP 权限，被系统关闭画中画权限或设备不支持时直接打开官方 App。
- **Live 通知模式（Android 16 / API 36+，Google 官方 Live Updates）**：依据官方文档《Create live update notifications》（https://developer.android.com/develop/ui/views/notifications/live-update）与官方 `android/platform-samples` 实现，代码在 `app/src/main/kotlin/com/dotexpc/app/pip/QuickReturnLiveNotification.kt`（由 `QuickReturn.openWithQuickReturn` 按所选模式分流；`IdentityLauncher.openIdentityCode` 统一走 `QuickReturn`）：
  - 权限：Manifest 声明非运行时权限 `POST_PROMOTED_NOTIFICATIONS` 与 Android 13+ 运行时权限 `POST_NOTIFICATIONS`；用 `NotificationManagerCompat.canPostPromotedNotifications()` 与 `areNotificationsEnabled()` 检查。
  - 通知样式：`NotificationCompat` + `NotificationCompat.BigTextStyle`（无进度条，不用 `RemoteViews`、不设 groupSummary、不设 colorized(true)；收起态主文本不变、副文本 `点此返回`、右侧 `largeIcon` 为蓝底白快递盒与启动器软件图标一致，展开态主文本 `setBigContentTitle` 不变、副文本 `bigText = 点此返回dotExpc`；小图标直接用软件图标的快递盒矢量 `R.drawable.ic_parcel`），`setRequestPromotedOngoing(true)` + `setOngoing(true)` + `contentTitle`，渠道 `quick_return_live` 重要性为 `IMPORTANCE_DEFAULT`（非 MIN）；状态栏胶囊文字用 `setShortCriticalText("快捷返回")`（<7 字完整显示）。
  - 流程：点身份码快捷入口时**在前台先发布 Live 更新**再拉起官方 App（避免 Android 15/16 后台启动限制 BAL），本应用不进入 PiP；状态栏胶囊、通知卡片或「返回 dotExpc」action 的 `contentIntent` 均用 `FLAG_ACTIVITY_SINGLE_TOP | CLEAR_TOP | REORDER_TO_FRONT` 拉起 `MainActivity`（`action = LIVE_RETURN`），`MainActivity.onNewIntent`（以及冷启动 `onCreate`）识别后自动 `cancel(NOTIFICATION_ID)` 撤掉通知；「关闭」action 与 `setDeleteIntent` 发给非导出的 `QuickReturnDismissReceiver` 只撤通知不拉应用（用户划掉后不自动重发）。
  - 权限/版本缺失：不擅自替用户改偏好；`QuickReturn` 直接打开官方 App 不发半残通知。快捷返回设置项副文本始终只显示模式名（`画中画(PiP)` 或 `Live 通知`），切到 Live 通知且缺权限时会弹窗提示并支持跳转 `Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS`（携带 `Settings.EXTRA_APP_PACKAGE`，捕获 `ActivityNotFoundException` 退回 `ACTION_APP_NOTIFICATION_SETTINGS`）或系统通知设置页，也可一键改用 `画中画(PiP)`。

### 取件码

取件码全部保存在本机；编辑、复制、标记已取、到期自动清理都在本机完成。
添加取件码的入口在取件码页标题栏的右上角：点加号会弹出菜单，提供「手动添加」和「识别短信」两个选项；底栏右侧的悬浮按钮现在是身份码快捷入口，不再用于添加取件码。
设置页（`OptionsScreen`）的每一项图标都从 `AppIcons` 取「填充 / 框线」两套并跟随「应用内图标样式」设置（`tabIconStyle`）切换：`ThemeFilled/ThemeOutline`（DarkMode）、`Style*`（Star）、`Background*`（Image）、`Quote*`（FormatQuote）、`LiquidGlassFilled/Outline`（BlurOn）、`HeatmapFilled/Outline`（GridView）、`CategoryFilled/Outline`（Category）、`HideHomeFilled/Outline`（VisibilityOff，隐藏主页）、`SmsFilled/Outline`（Sms，用于「自动归类设置」入口）、`About*`（Info）、`LicenseFilled/Outline`（Description）；「主页一言」行里的刷新图标是动作按钮，保持 `AppIcons.Refresh`（Refresh）。设置页分区为「外观」「行为」「关于」：「行为」分区合并了「快捷返回」（标题固定「快捷返回」、图标固定用 Material 返回箭头 `AppIcons.Back` 不随选项变化、副文本只显示当前模式名称 `画中画(PiP)` 或 `Live 通知`）、「分类模式」和「自动归类设置」（注释「配置自动归类关键词」）；「外观」分区包含「隐藏主页」开关（见下）。

分类有两种模式（`ClassifyMode`：`outbound` 按出库方式分类 / `location` 按存放地点分类，存 `sms_auto_classify/classify_mode`，缺省 outbound）：
- 出库方式：固定类别 淘宝 / 拼多多 / 京东 / 抖音 + 未分类；可在「选项 → 行为 → 自动归类设置」为四个平台分别配关键词。
- 存放地点：**换行分隔不同分类，同一行内用空格分隔该分类的不同称呼（别名），每行第一个词作为该分类的显示名称**（`AutoClassify.parseLocationGroups` 解析为 `List<LocationGroup(canonical, keywords)>`）。例如用户输入 `地点1 地点1-alt1 地点1-alt2`（换行）`地点2 地点2-alt1`，App 中只显示「地点1」「地点2」两个分类（id `location:<小写首词>`、标题为首词 `canonical`），但短信全文包含「地点1-alt1」或「地点1-alt2」的取件码也会归入「地点1」；行内所有词（含首词自身）都参与匹配（忽略大小写）。空行忽略，首词相同（忽略大小写）的多行合并到第一次出现的组并合并别名；多组同时命中按行序取靠前者，都没命中进「未分类」。类别顺序即首词行序（旧版一行空格分隔多个地点的文本会被解析为一个「首词命名 + 同行别名」的单组，用户改成分行后即拆成多组）。
- 两套关键词独立保存（`taobao_keywords` / `pdd_keywords` / `jd_keywords` / `douyin_keywords` 与 `location_keywords`），切换模式只写 `classify_mode`，不改写另一套配置。`ClassifySnapshot` 只携带当前模式那一套配置；`AutoClassify` 的 `classify`（平台）与 `matchLocation`（地点关键词）各自负责归类。取件码的 `PickupCode.category` 是分类 id（出库方式为 `Platform.id`，地点为 `location:<关键词>`，未分类 `unclassified`）；旧数据的 `platform` 字段仍被读取，保存时也继续写一份（地点/未知类别折为 unclassified 以兼容旧版）。
- 切换分类模式会立即 `pickups.reclassify(store.snapshot())`：按新模式的设置重新分类全部取件码（未被关键词命中的进未分类），现有分类信息会被覆盖。取件码页右上角加号左侧有「整理」按钮（`AppIcons.CategoryFilled`，与设置里「分类模式」同一颗图标），点击弹出「确认整理取件码？」/「将按照自动分类设置整理取件码，现有分类信息将会丢失」的确认框，确定后做同样的一次重新分类。
- 归类依据：新短信导入时用短信正文匹配（`SmsPickupImport.parseNew(..., classify = snapshot)`，由 `syncSmsPickups` 传入当前快照）；整理 / 切换模式重新分类时用已保存的取件码信息 `PickupCode.classifyText`（`location` + `note`，短信正文未落盘）。
- 手动添加 / 编辑取件码时，类别下拉框的选项是 `snapshot.allCategories` = 当前模式的可配置类别 + 末尾的「未分类」；默认选中第一个类别（出库方式是淘宝；地点模式是第一个地点关键词，没有关键词则未分类）。取件码页分组也按这些类别顺序；若某条取件码的旧分类已不在当前配置里（如关键词被删），会追加一个以旧 id 推出的名字的分组，保证不丢显示。主页热力图按 `PickupCode.category` 着色：平台沿用原配色，未分类蓝，地点类别按 id 稳定从 `LocationHeatPalette` 取色。
- 取件码页的分组标签只是「类别名 + 数量」，不再带任何身份码入口；身份码统一从底栏右侧的快捷入口打开。

#### 隐藏主页 / 自定义中间选项底栏

「选项 → 外观 → 隐藏主页」开关（注释「隐藏主页，取件码页成为主页」；偏好键 `hide_home_enabled`，默认 false）。关闭时一切保持原样：三标签悬浮胶囊底栏（主页 / 取件码 / 选项）+ 右侧独立身份码 FAB，终末地皮肤走 `EndfieldTabBar`，托盘仍是右侧锚点、向右展开。
启用后：
- 主页从 `HorizontalPager` 的页面集合里移除（`MainScreen` 里 `tabs = if (hideHome) listOf(PICKUP, OPTIONS) else AppTab.entries`），取件码页成为第一页 / 主页；返回键回到第一页的逻辑不变（即回到取件码页）。`pagerState` 用 `key(hideHome)` 重建，并通过 `rememberSaveable` 的 `lastSelectedTab` 保持在切换前所在的逻辑标签（在选项页开 / 关开关仍停在选项页）；设置所在位置为外观分区「显示热力图」下方。
- 底栏不另画一套：仍是默认的 `FloatingTabBar`（普通 / 液态玻璃 / 终末地均走原样式与配色），传入 `customMiddleTab = hideHome` 后标签列表变成 `listOf(PICKUP, null, OPTIONS)`——中间是「第二个选项」，但有自定义外观：`middleAction` 传入 `IdentityDockButton`（展开 / 收起托盘的按钮），画在中间格上。中间格不画任何默认图标 / 文字、不挂 `selectable`，所以它不显示为普通标签，也不会被选中。
- **不会在左右滑动时被激活**：`HorizontalPager` 只有 `[PICKUP, OPTIONS]` 两页，中间选项不是页面；`FloatingTabBar` 的拖动换算跳过 `tabs[i] == null` 的中间格——`onDragStarted` 落在中间格时不把指示块移过去；拖动途中指示块可以跟随手指经过中间格，但 `onDragStopped` 若目标落在中间格（`tabs[targetIndex] == null`），取更靠近的相邻真实标签（`targetValue < 1.5f` 用 `firstRealIndex` 取件码，否则 `lastRealIndex` 选项）——中间格永远不会成为选中项；`activateTab` 对 `null` 直接 return；`selectedIndex = tabs.indexOf(selected).takeIf { it >= 0 } ?: 0`。`EndfieldTabBar` 同样 `customMiddleTab`：三格为取件码 / 中间自定义按钮（`middleAction`，不挂 selectable）/ 选项，不渲染右侧独立动作格。
- **取件码与选项两个标签照常可点击、可拖动切换**（包括隐藏主页模式）：`TabItems(interactive = true)`，`drag.modifier` 照常挂在胶囊 Row 上；点标签 = `activateTab(index)` → `onSelect(tab)` → `pagerState.scrollToPage(tabs.indexOf(tab))`（隐藏主页时取件码 0、选项 1；默认时主页 0、取件码 1、选项 2）。中间的自定义按钮点击只由它自己的 `onClick` 展开 / 收起托盘，**不关联页面切换**。
- **无重影、按钮随底栏缩放、玻璃高光透显按钮**：不对外层底栏做整体 `scale`（非玻璃模式保持原版无整体缩放动画）。隐藏主页的玻璃模式下，`IdentityDockButton(docked = true)` 直接画纯主色填充的胶囊按钮（不再走 `GlassDockSurface` 的 `drawBackdrop`——避免「玻璃里套玻璃」在采样逆变换下产生多重胶囊 / 多重气泡重影；未隐藏主页的右侧 FAB 仍走 `GlassDockSurface`），外层为 `layerBackdrop(middleBackdrop)`（写在最外层固定坐标，不加 `alpha(0f)`，正常只显示一次）+ 内部 `graphicsLayer { translationX = panelOffset; scale = 1 + (8dp/size.width) * drag.pressProgress }`：按住 NavBar 任意位置时按钮和胶囊玻璃底（`layerBlock` 同比例放大）一起鼓起、松手一起回弹，橡皮筋位移也共享。按钮画在选中指示块下面，指示块采样源改为 `rememberCombinedBackdrop(barBackdrop, tabsBackdrop, middleBackdrop)`（非隐藏主页仍是原 2 层）：所以玻璃折射 / 高光 / 拉伸特效在按钮之上，且透过高光与透镜能真实看到按钮本身。非玻璃模式下按钮仍画在最上层，不被选中高亮盖住。
- **切换「隐藏主页」之后底栏点不动的问题**：`DampedDragAnimation.modifier` 的 `pointerInput` 键从 `Unit` 改为 `this`（每次 `remember` 重建都换掉指针处理器，旧协程不再持「闭包 / 旧 tab 列表」）；`FloatingTabBar` 的 `drag` 的 `remember` 键从 `customMiddleTab` 改为 `tabs`（列表换内容就重算）；`DotExpcApp` 里把两只底栏包进 `key(hideHome) { ... }`，开关一翻转整只底栏连同玻璃 backdrop 一起重建。
- `IdentityDockButton(docked = hideHome)`：**终末地皮肤下始终是 52dp 信号黄切角方块**（`EndfieldFabShape`，`ef.signal` / `ef.onSignal`，无阴影，不随 docked 改形状）；普通主题 / 液态玻璃在隐藏主页模式为 **52×44dp 胶囊形**（`RoundedCornerShape(percent = 50)`，两侧为半圆；不用 Miuix FAB、也不走 `GlassDockSurface`，改为自绘 `Box` + `background(primary, dockedShape)` + `clickable`，接 `MutableInteractionSource` 按下缩到 0.94（120ms），`indication = null`），**不带任何辉光 / 炫光描边**（`pillGlowRim` / `glowRim` 已移除）；未启用隐藏主页时保持原来的 60dp 圆形主色 FAB（不传 shape / shadow 等，沿用 Miuix 默认）。
- **隐藏主页开启时的联动置灰**：`OptionsScreen` 的 `OptionRow` 新增 `enabled: Boolean = true` 参数并传给 Miuix `BasicComponent(enabled = ...)`（整行标题 / 副文本 / 起始图标按 Miuix 的 `disabledColor` 置灰）。当 `settings.hideHomeEnabled == true` 时：「显示热力图」（`homeHeatmapEnabled`）和「主页一言」（`hitokotoEnabled`）两行 `enabled = false`、行点击与开关 `onClick` / `enabled` 全部禁用、开关保持原偏好勾选状态不变（不写偏好，关闭隐藏主页后立即恢复原状态），两行副文本均变为「隐藏主页时不可用」（主页一言右侧的刷新按钮同样置灰禁用）。
- **液态玻璃底栏系统版本限制（Android 13+）**：`AppSettings.isLiquidGlassSupportedSdk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU`（API 33）。Android 13 以下时：初始化读取 `liquidTabBar` 即为 false，`toggleLiquidTabBar()` 直接拒绝开启并把持久化偏好 `liquid_tab_bar` 清为 false（强制关闭）；`DotExpcApp` 的 `glassTabs` 额外校验 `isLiquidGlassSupportedSdk`；`OptionsScreen` 液态玻璃底栏一行 `enabled = false`、开关显示关闭且置灰，副文本为「需要Android 13+」（优先级高于终末地锁定文案「无法与终末地主题同时使用」）。
- `IdentityDockTray(centeredAboveBar = hideHome)`：隐藏主页模式下托盘在底栏正上方**水平居中**，与底栏上沿留 8dp（`overlay.bottom - bounds.top + 18dp`），**宽度与高度一起从中间格尺寸（52dp）展开到图标总宽**（`animateDpAsState` 220ms FastOutSlowInEasing），配合 `expandVertically(expandFrom = Bottom, 220ms)` + `slideInVertically(220ms)`（位移 1/4 高度）+ `fadeIn(140ms)` 入场；退场 `shrinkVertically(shrinkTowards = Bottom, 140ms)` + `fadeOut(120ms)` 向底栏缩回；图标在宽度动画后半段淡入并水平居中（`DockTraySurface(centerIcons = true)`）。看起来像托盘从底栏中间长出来 / 收回底栏。点击遮罩收起的行为不变。
- 没有任何已安装官方 App 时 `middleIdentity = null`，中间格保持空白（底栏仍是默认三格排布），与普通模式隐藏身份码入口的行为一致。
- 取件码页标题栏的加号「添加」用自定义向量 `AppIcons.Add`（`AddEdge`，24dp 画布）与「整理」图标 `CategoryFilled` **视觉等大、四边留白一致**：`CategoryFilled` 在 24×24 画布的几何外接框为 `x∈[3.0, 22.0]`、`y∈[3.0, 21.5]`（四边留白 3.0 / 2.0 / 3.0 / 2.5dp，平均 2.5dp），加号横竖两笔外缘画在 `2.5..21.5`（外接框 19×19dp、四边各留 2.5dp）、笔宽 2.6dp；两个 `Icon` 都显式传 `Modifier.size(24.dp)` 放在同一规格的 Miuix `IconButton` 里，因此两图形到各自 IconButton 容器边缘的距离一致（左右约 2.5dp）。
#### 从短信识别取件码

每次打开应用（回到前台）时，应用会读取本机最近 7 天的短信收件箱，从中识别 `XX-X-XXXX` 三段式取件码，或 6 位纯数字取件码，并尝试识别该快递的取件地点（如「石家庄学院南校区菜鸟驿站」「石家庄学院物流中心」）。
- 只认带取件语义（取件码 / 取货码 / 取件 / 驿站 / 快递柜 / 代收点 / 快递服务中心等）的短信；验证码短信、订单号、日期时间、电话号码不会被当成取件码。一条短信里有多个取件码时会全部识别。
- 自动识别到的取件码按当前分类模式归类（见上文「取件码」的分类说明）：出库方式模式在「选项 → 行为 → 自动归类设置」（说明文字「配置自动归类关键词」）里为淘宝、拼多多、京东、抖音填写关键词（空格分隔，忽略大小写），同时命中按 淘宝 → 拼多多 → 京东 → 抖音 取靠前者；存放地点模式在同一个「归类」页只显示一个多行输入框，**换行新建分类、行内空格分隔同一分类的不同称呼（别名）、行首词作为分类显示名**（组内任一称呼命中即归入该首词类别，同时命中多组取行序靠前者）。都没命中的进「未分类」。关键词输入即保存，下次识别短信时生效（归类时用整条短信正文 `classify.classifyText(message.body)` 匹配，整理已有取件码时用 `location + note` 匹配）。识别到的取件地点默认填入备注字段（备注最多 20 字；更长的地点会截断，完整地点仍显示在取件码下方）；已存在的码不会重复添加，也不会改动你编辑过的备注或已取状态。
- 首次使用时会申请「读取短信」权限（`READ_SMS`）；拒绝后不再自动弹窗。之后可随时在取件码页点右上角的加号，在弹出菜单里选「识别短信」：未授权会再申请一次权限，已授权则立即重新读取一次并提示新识别的数量。不授权时应用的其他功能不受影响。
- 防重复导入：每条短信正文先做 MD5 摘要，识别出取件码的短信摘要会存在本机（`sms_import_history`，只存摘要不存正文）并保留 14 天；之后每次同步先把读到的短信做 MD5 并与摘要库比对，已存在的整条跳过。因此即使删除了某个取件码，只要对应短信的摘要在 14 天有效期内，就不会被再次导入；摘要过期后自动清理。
- 短信正文只在内存中参与识别，不上传、不写入应用存储；落盘的只有识别出的取件码、地点，以及已导入短信的 MD5 摘要。

识别规则来自真机收件箱实测样本（菜鸟驿站、圆通/韵达/中通、多多代收点、欢猫驿站、兔喜生活等短信格式）。识别两类取件码：`XX-X-XXXX` 结构（三段数字、连字符分隔），以及 6 位纯数字（如 `010953`、`930923`）。6 位数字只在与取件有关的语境里才认：紧跟「取件码 / 取货码 / 取件号 / 取件编号 / 取件密码 / 提货码 / 领取码 / 自提码 / 提取码 / 开箱码 / 开柜码 / 包裹码」等标签之后（可带「为 / 是 / 冒号 / 空格」，同一句里可用逗号、顿号、斜杠或「或 / 及 / 和 / 与」分隔多个 6 位码），或紧跟在「凭 / 凭码 / 凭密码 / 输入」之后（如「请凭010953取件」）。不在这些语境里的 6 位数字（日期、时间、金额、订单号、手机尾号等）不认；6 位数字后紧跟「年 / 月 / 日 / 元 / 件 / 个 / 层 / 号 / 室」等量词时也不算。（实现见 `PickupSmsParser.kt` 的 `SIX_DIGIT_LABEL_REGEX` / `SIX_DIGIT_PREFIX_REGEX` / `SIX_DIGIT_UNIT_SUFFIX_REGEX`。）
应用不再提供从官方页面自动导入取件码的功能，也不再持有任何平台的登录态。

#### 主页待取热力图

主页下方、底栏上方是一块 GitHub 贡献图样式的小方格区域（固定 7 行，横向铺满标题区的可用宽度）：每有一件未取的快递就点亮一个圆角格子，已取 / 已删除的件对应的格子熄灭，没有未取快递时只剩底纹。所有亮起的点都只保留 30% 不透明度；颜色区分分类：淘宝橙色（`#FF6D00`）、拼多多红色（`#E53935`）、京东绿色（`#00C853`）、抖音紫色（`#AB47BC`）、未分类蓝色（`#2979FF`）。每次打开应用（进程重新建立）会重新洗牌一次，点亮位置随机分布且互不重叠；同一次运行期间位置保持稳定，取走一件只会让那一格熄灭，其余格子不会跳动。底纹颜色跟随主题前景色，深色主题下更淡。
热力图可以在「选项 → 外观 → 显示热力图」里打开或关闭（注释「在首页显示待取快递热力图」）；该开关默认开启（偏好键 `home_heatmap_enabled` 缺省为 true），所以覆盖升级与新安装的设备默认都显示热力图，只有手动关闭才写入 false。关闭后主页那一块区域不再绘制热力图，其余布局不变。

### 隐私

应用不保存账号、密码或验证码，不持有任何网站的登录态，也不发起任何业务接口请求。
开启短信识别后，应用只读取最近 7 天的短信收件箱用于在本机识别取件码，短信正文不会上传或保存，只有识别出的取件码与取件地点会保存在本机。
旧版本曾使用的 WebView Cookie、登录态加密快照与密钥在升级后的首次启动中会被一次性清除。

## 使用方式

内部版本号（`versionCode`）计算规则：**Major 原样拼接（不补位，升到 10 后直接占两位） + Minor 三位补零 + Patch 两位补零**。例如 `1.3.2` → `1` + `003` + `02` = `100302`（`1.3.0` → `100300`）。定义在 `app/build.gradle.kts` 的 `appVersionName`，`versionCode` 与 `versionName` 都由它自动计算/赋值，升级版本时只改 `appVersionName` 一处即可。

敬请前往GitHub Release页面下载最新版本的APP安装包使用
