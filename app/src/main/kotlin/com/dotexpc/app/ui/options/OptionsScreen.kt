package com.dotexpc.app.ui.options

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.dotexpc.app.data.AppSettings
import com.dotexpc.app.data.AutoClassifyStore
import com.dotexpc.app.data.ClassifyMode
import com.dotexpc.app.data.HitokotoStore
import com.dotexpc.app.data.HomeBackground
import com.dotexpc.app.data.PickupStore
import com.dotexpc.app.data.QuickReturnMode
import com.dotexpc.app.data.TabIconStyle
import com.dotexpc.app.data.ThemeMode
import com.dotexpc.app.ui.component.AppButton
import com.dotexpc.app.ui.component.AppButtonKind
import com.dotexpc.app.ui.component.AppCard
import com.dotexpc.app.ui.component.AppDialog
import com.dotexpc.app.ui.component.AppIcons
import com.dotexpc.app.ui.component.AppSectionTitle
import com.dotexpc.app.ui.component.AppSwitch
import com.dotexpc.app.ui.component.AppTopBar
import com.dotexpc.app.ui.component.ClickAnchoredPositionProvider
import com.dotexpc.app.ui.component.appScrollBehavior
import com.dotexpc.app.ui.component.trackPressX
import com.dotexpc.app.pip.QuickReturnLiveNotification
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.overlay.OverlayListPopup
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 选项页分区：外观、行为（快捷返回与归类）、关于；应用不保存任何账号或登录状态。 */
@Composable
fun OptionsScreen(
    settings: AppSettings,
    pickups: PickupStore,
    /** 与取件码页 / 归类页共用的归类配置（分类模式、两套关键词）。 */
    classifyStore: AutoClassifyStore,
    hitokoto: HitokotoStore,
    onOpenAbout: () -> Unit,
    onOpenLicenses: () -> Unit,
    onOpenAutoClassify: () -> Unit,
    scrollState: ScrollState,
    scrollBehavior: ScrollBehavior,
    modifier: Modifier = Modifier,
) {
    var showThemeMenu by remember { mutableStateOf(false) }
    var showIconMenu by remember { mutableStateOf(false) }
    var showBackgroundMenu by remember { mutableStateOf(false) }
    var showRefreshHitokoto by remember { mutableStateOf(false) }
    var showModeMenu by remember { mutableStateOf(false) }
    var showQuickReturnMenu by remember { mutableStateOf(false) }
    var showLivePermissionDialog by remember { mutableStateOf(false) }
    val quickReturnTapX = remember { mutableFloatStateOf(0f) }
    val quickReturnAnchor = remember { ClickAnchoredPositionProvider(quickReturnTapX) }
    val context = LocalContext.current
    // 从系统权限设置页回到选项页时刷新权限状态（用于副文本提示）。
    var livePermissionTick by remember { mutableStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) livePermissionTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val themeTapX = remember { mutableFloatStateOf(0f) }
    val iconTapX = remember { mutableFloatStateOf(0f) }
    val backgroundTapX = remember { mutableFloatStateOf(0f) }
    val themeAnchor = remember { ClickAnchoredPositionProvider(themeTapX) }
    val iconAnchor = remember { ClickAnchoredPositionProvider(iconTapX) }
    val backgroundAnchor = remember { ClickAnchoredPositionProvider(backgroundTapX) }
    val modeTapX = remember { mutableFloatStateOf(0f) }
    val modeAnchor = remember { ClickAnchoredPositionProvider(modeTapX) }
    val glassLocked = settings.endfieldTheme
    // Android 13 以下系统不支持液态玻璃：强制关闭并置灰开关，副文本提示需要 Android 13+。
    val glassSdkUnsupported = !AppSettings.isLiquidGlassSupportedSdk
    val glassDisabled = glassLocked || glassSdkUnsupported
    // 隐藏主页启用时：热力图和主页一言都不可用——置灰并保留各自的开关状态与副文本提示。
    val homeFeatureLocked = settings.hideHomeEnabled
    // 设置页各行的图标跟随「应用内图标样式」：填充 / 框线两套都从 AppIcons 取。
    val filledIcons = settings.tabIconStyle == TabIconStyle.Filled
    val scope = rememberCoroutineScope()
    Column(modifier = modifier.fillMaxSize()) {
        AppTopBar(
            title = "选项",
            en = "SETTINGS",
            scrollBehavior = scrollBehavior,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .appScrollBehavior(scrollBehavior)
                .verticalScroll(scrollState)
                .padding(top = 8.dp, bottom = 100.dp),
        ) {
            AppSectionTitle("外观")
            AppCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                // 弹层锚点必须和触发它的行在同一个布局节点里。
                Box(
                    Modifier
                        .fillMaxWidth()
                        .trackPressX(themeTapX),
                ) {
                    OptionRow(
                        title = "主题",
                        summary = settings.themeMode.label,
                        icon = if (filledIcons) AppIcons.ThemeFilled else AppIcons.ThemeOutline,
                        onClick = { showThemeMenu = true },
                    )
                    OverlayListPopup(
                        show = showThemeMenu,
                        popupPositionProvider = themeAnchor,
                        onDismissRequest = { showThemeMenu = false },
                    ) {
                        ListPopupColumn {
                            ThemeMode.entries.forEachIndexed { index, mode ->
                                DropdownImpl(
                                    text = mode.label,
                                    optionSize = ThemeMode.entries.size,
                                    isSelected = mode == settings.themeMode,
                                    index = index,
                                    onSelectedIndexChange = {
                                        settings.selectThemeMode(mode)
                                        showThemeMenu = false
                                    },
                                )
                            }
                        }
                    }
                }

                Box(
                    Modifier
                        .fillMaxWidth()
                        .trackPressX(iconTapX),
                ) {
                    OptionRow(
                        title = "应用内图标样式",
                        summary = settings.tabIconStyle.label,
                        icon = if (filledIcons) AppIcons.StyleFilled else AppIcons.StyleOutline,
                        onClick = { showIconMenu = true },
                    )
                    OverlayListPopup(
                        show = showIconMenu,
                        popupPositionProvider = iconAnchor,
                        onDismissRequest = { showIconMenu = false },
                    ) {
                        ListPopupColumn {
                            TabIconStyle.entries.forEachIndexed { index, style ->
                                DropdownImpl(
                                    text = style.label,
                                    optionSize = TabIconStyle.entries.size,
                                    isSelected = style == settings.tabIconStyle,
                                    index = index,
                                    onSelectedIndexChange = {
                                        settings.selectTabIconStyle(style)
                                        showIconMenu = false
                                    },
                                )
                            }
                        }
                    }
                }

                Box(
                    Modifier
                        .fillMaxWidth()
                        .trackPressX(backgroundTapX),
                ) {
                    OptionRow(
                        title = "主页背景",
                        summary = settings.homeBackground.label,
                        icon = if (filledIcons) AppIcons.BackgroundFilled else AppIcons.BackgroundOutline,
                        onClick = { showBackgroundMenu = true },
                    )
                    OverlayListPopup(
                        show = showBackgroundMenu,
                        popupPositionProvider = backgroundAnchor,
                        onDismissRequest = { showBackgroundMenu = false },
                    ) {
                        ListPopupColumn {
                            HomeBackground.entries.forEachIndexed { index, background ->
                                DropdownImpl(
                                    text = background.label,
                                    optionSize = HomeBackground.entries.size,
                                    isSelected = background == settings.homeBackground,
                                    index = index,
                                    onSelectedIndexChange = {
                                        settings.selectHomeBackground(background)
                                        showBackgroundMenu = false
                                    },
                                )
                            }
                        }
                    }
                }

                OptionRow(
                    title = "显示热力图",
                    summary = if (homeFeatureLocked) "隐藏主页时不可用" else "在首页显示待取快递热力图",
                    icon = if (filledIcons) AppIcons.HeatmapFilled else AppIcons.HeatmapOutline,
                    enabled = !homeFeatureLocked,
                    trailing = {
                        AppSwitch(
                            checked = settings.homeHeatmapEnabled,
                            onCheckedChange = { settings.toggleHomeHeatmap() },
                            enabled = !homeFeatureLocked,
                        )
                    },
                    onClick = if (homeFeatureLocked) null else ({ settings.toggleHomeHeatmap() }),
                )

                OptionRow(
                    title = "隐藏主页",
                    summary = "隐藏主页，取件码页成为主页",
                    icon = if (filledIcons) AppIcons.HideHomeFilled else AppIcons.HideHomeOutline,
                    trailing = {
                        AppSwitch(
                            checked = settings.hideHomeEnabled,
                            onCheckedChange = { settings.toggleHideHome() },
                        )
                    },
                    onClick = { settings.toggleHideHome() },
                )

                OptionRow(
                    title = "主页一言",
                    summary = if (homeFeatureLocked) "隐藏主页时不可用" else "在主页显示每日一言",
                    icon = if (filledIcons) AppIcons.QuoteFilled else AppIcons.QuoteOutline,
                    enabled = !homeFeatureLocked,
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { showRefreshHitokoto = true },
                                modifier = Modifier.padding(end = 10.dp),
                                minWidth = 36.dp,
                                minHeight = 36.dp,
                                enabled = !homeFeatureLocked,
                            ) {
                                Icon(
                                    imageVector = AppIcons.Refresh,
                                    contentDescription = "刷新一言",
                                    tint = if (homeFeatureLocked) {
                                        MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.38f)
                                    } else {
                                        MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    },
                                )
                            }
                            AppSwitch(
                                checked = settings.hitokotoEnabled,
                                onCheckedChange = { settings.toggleHitokoto() },
                                enabled = !homeFeatureLocked,
                            )
                        }
                    },
                    onClick = if (homeFeatureLocked) null else ({ settings.toggleHitokoto() }),
                )

                OptionRow(
                    title = "液态玻璃底栏",
                    summary = when {
                        glassSdkUnsupported -> "需要Android 13+"
                        glassLocked -> "无法与终末地主题同时使用"
                        else -> "启用类似 iOS 的液态玻璃底栏"
                    },
                    icon = if (filledIcons) AppIcons.LiquidGlassFilled else AppIcons.LiquidGlassOutline,
                    enabled = !glassDisabled,
                    trailing = {
                        // 终末地底栏是平面细线风格，玻璃会把它糊掉：只把开关置灰。
                        AppSwitch(
                            checked = settings.liquidTabBar && !glassDisabled,
                            onCheckedChange = { settings.toggleLiquidTabBar() },
                            enabled = !glassDisabled,
                        )
                    },
                    onClick = if (glassDisabled) null else ({ settings.toggleLiquidTabBar() }),
                )

            }

            AppSectionTitle("行为")
            AppCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                // 快捷返回：副文本只显示当前模式名称，图标固定用 Material 返回箭头（AppIcons.Back），不跟随选择变化。
                Box(
                    Modifier
                        .fillMaxWidth()
                        .trackPressX(quickReturnTapX),
                ) {
                    OptionRow(
                        title = "快捷返回",
                        summary = settings.quickReturnMode.label,
                        icon = AppIcons.Back,
                        onClick = { showQuickReturnMenu = true },
                    )
                    OverlayListPopup(
                        show = showQuickReturnMenu,
                        popupPositionProvider = quickReturnAnchor,
                        onDismissRequest = { showQuickReturnMenu = false },
                    ) {
                        ListPopupColumn {
                            QuickReturnMode.entries.forEachIndexed { index, mode ->
                                DropdownImpl(
                                    text = mode.label,
                                    optionSize = QuickReturnMode.entries.size,
                                    isSelected = mode == settings.quickReturnMode,
                                    index = index,
                                    onSelectedIndexChange = {
                                        settings.selectQuickReturnMode(mode)
                                        showQuickReturnMenu = false
                                        if (mode == QuickReturnMode.LIVE_NOTIFICATION) {
                                            if (!QuickReturnLiveNotification.canPostLiveNotification(context)) {
                                                showLivePermissionDialog = true
                                            } else {
                                                QuickReturnLiveNotification.ensureChannel(context)
                                            }
                                        } else {
                                            QuickReturnLiveNotification.dismiss(context)
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .trackPressX(modeTapX),
                ) {
                    OptionRow(
                        title = "分类模式",
                        summary = classifyStore.mode.label,
                        icon = if (filledIcons) AppIcons.CategoryFilled else AppIcons.CategoryOutline,
                        onClick = { showModeMenu = true },
                    )
                    OverlayListPopup(
                        show = showModeMenu,
                        popupPositionProvider = modeAnchor,
                        onDismissRequest = { showModeMenu = false },
                    ) {
                        ListPopupColumn {
                            ClassifyMode.entries.forEachIndexed { index, mode ->
                                DropdownImpl(
                                    text = mode.label,
                                    optionSize = ClassifyMode.entries.size,
                                    isSelected = mode == classifyStore.mode,
                                    index = index,
                                    onSelectedIndexChange = {
                                        showModeMenu = false
                                        if (mode != classifyStore.mode) {
                                            classifyStore.selectMode(mode)
                                            // 切换分类模式后立即按新模式的设置重新分类一次（现有分类会被覆盖）。
                                            pickups.reclassify(classifyStore.snapshot())
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
                OptionRow(
                    title = "自动归类设置",
                    summary = "配置自动归类关键词",
                    icon = if (filledIcons) AppIcons.SmsFilled else AppIcons.SmsOutline,
                    onClick = onOpenAutoClassify,
                )
            }

            AppSectionTitle("关于")
            AppCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                OptionRow(
                    title = "关于此应用",
                    icon = if (filledIcons) AppIcons.AboutFilled else AppIcons.AboutOutline,
                    onClick = onOpenAbout,
                )
                OptionRow(
                    title = "开放源代码许可",
                    icon = if (filledIcons) AppIcons.LicenseFilled else AppIcons.LicenseOutline,
                    onClick = onOpenLicenses,
                )
            }
        }

        AppDialog(
            show = showRefreshHitokoto,
            title = "刷新一言",
            summary = "为避免请求过多，请慎用刷新功能",
            onDismissRequest = { showRefreshHitokoto = false },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AppButton(
                    label = "取消",
                    onClick = { showRefreshHitokoto = false },
                    modifier = Modifier.weight(1f),
                    kind = AppButtonKind.Primary,
                )
                AppButton(
                    label = "刷新",
                    onClick = {
                        showRefreshHitokoto = false
                        scope.launch { hitokoto.refreshNow() }
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // 启用 Live 通知但条件未满足时的引导弹窗：
        // - Android < 16：说明只有 Android 16+ 支持系统级 Live 更新，可一键改回 PiP；
        // - 通知权限未开：引导去系统通知设置页开启；
        // - 系统 Live 提升权限未开：用 ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS 跳系统「实时更新」开关页。
        AppDialog(
            show = showLivePermissionDialog,
            title = "Live 通知设置",
            summary = when {
                !QuickReturnLiveNotification.isSdkSupported ->
                    "系统级 Live 通知（Live 更新）仅支持 Android 16 及以上。你仍可保留该选项，但在此系统上会直接打开官方 App；也可以改回画中画。"
                !QuickReturnLiveNotification.areNotificationsEnabled(context) ->
                    "需要开启通知权限才能在状态栏胶囊与通知栏显示快捷返回。点击下方按钮前往系统通知设置。"
                else ->
                    "需要允许 dotExpc 使用「实时更新 / Live 更新」（把通知提升到状态栏胶囊与锁屏）。点击下方按钮前往系统设置开启。"
            },
            onDismissRequest = { showLivePermissionDialog = false },
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (QuickReturnLiveNotification.isSdkSupported) {
                    AppButton(
                        label = if (QuickReturnLiveNotification.areNotificationsEnabled(context)) {
                            "前往开启 Live 更新"
                        } else {
                            "前往开启通知权限"
                        },
                        onClick = {
                            showLivePermissionDialog = false
                            if (QuickReturnLiveNotification.areNotificationsEnabled(context)) {
                                QuickReturnLiveNotification.openPromotionSettings(context)
                            } else {
                                QuickReturnLiveNotification.openAppNotificationSettings(context)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        kind = AppButtonKind.Primary,
                    )
                }
                AppButton(
                    label = "改用画中画(PiP)",
                    onClick = {
                        settings.selectQuickReturnMode(QuickReturnMode.PIP)
                        showLivePermissionDialog = false
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                )
                AppButton(
                    label = "暂不处理",
                    onClick = { showLivePermissionDialog = false },
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun OptionRow(
    title: String,
    icon: ImageVector,
    summary: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    BasicComponent(
        title = title,
        summary = summary,
        enabled = enabled,
        startAction = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) {
                    MiuixTheme.colorScheme.onSurface
                } else {
                    MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.38f)
                },
                modifier = Modifier.padding(end = 8.dp),
            )
        },
        onClick = onClick,
        endActions = {
            if (trailing != null) {
                trailing()
            } else {
                Icon(
                    imageVector = AppIcons.ChevronForward,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.size(16.dp),
                )
            }
        },
    )
}
