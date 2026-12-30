package com.dotexpc.app.ui.options

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.dotexpc.app.data.AppSettings
import com.dotexpc.app.data.AutoClassifyStore
import com.dotexpc.app.data.ClassifyMode
import com.dotexpc.app.data.HitokotoStore
import com.dotexpc.app.data.HomeBackground
import com.dotexpc.app.data.PickupStore
import com.dotexpc.app.data.QuickReturnMode
import com.dotexpc.app.data.TabIconStyle
import com.dotexpc.app.data.ThemeMode
import com.dotexpc.app.pip.QuickReturnLiveNotification
import com.dotexpc.app.ui.component.AppButton
import com.dotexpc.app.ui.component.AppButtonKind
import com.dotexpc.app.ui.component.AppCard
import com.dotexpc.app.ui.component.AppDialog
import com.dotexpc.app.ui.component.AppIcons
import com.dotexpc.app.ui.component.AppSectionTitle
import com.dotexpc.app.ui.component.HyperOsPage
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 选项页：全部采用 Miuix 官方组件（OverlayDropdownPreference / SwitchPreference / BasicComponent /
 * Card / SmallTitle），不再手搓 OverlayListPopup + 坐标追踪下拉或拼行开关。
 */
@Composable
fun OptionsScreen(
    settings: AppSettings,
    pickups: PickupStore,
    classifyStore: AutoClassifyStore,
    hitokoto: HitokotoStore,
    onOpenAbout: () -> Unit,
    onOpenLicenses: () -> Unit,
    onOpenAutoClassify: () -> Unit,
    scrollBehavior: ScrollBehavior = top.yukonga.miuix.kmp.basic.MiuixScrollBehavior(),
    scrollState: ScrollState = rememberScrollState(),
    modifier: Modifier = Modifier,
    onBackdropAvailable: ((top.yukonga.miuix.kmp.blur.LayerBackdrop) -> Unit)? = null,
) {
    var showRefreshHitokoto by remember { mutableStateOf(false) }
    var showLivePermissionDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var livePermissionTick by remember { mutableStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) livePermissionTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val glassSdkUnsupported = !AppSettings.isLiquidGlassSupportedSdk
    val homeFeatureLocked = settings.hideHomeEnabled
    val filledIcons = settings.tabIconStyle == TabIconStyle.Filled

    val listContent: @Composable (androidx.compose.ui.Modifier, androidx.compose.ui.unit.Dp) -> Unit = { colMod, paddingTopHeight ->
        Column(
            modifier = colMod
                .fillMaxSize()
                .verticalScroll(scrollState),
            
        ) {
            androidx.compose.foundation.layout.Spacer(Modifier.height(paddingTopHeight))
            AppSectionTitle("外观")
            AppCard(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            ) {
                OverlayDropdownPreference(
                    title = "主题",
                    summary = "设置应用颜色模式",
                    items = ThemeMode.entries.map { it.label },
                    selectedIndex = ThemeMode.entries.indexOf(settings.themeMode).coerceAtLeast(0),
                    onSelectedIndexChange = { settings.selectThemeMode(ThemeMode.entries[it]) },
                    startAction = { RowIcon(if (filledIcons) AppIcons.ThemeFilled else AppIcons.ThemeOutline) },
                )
                OverlayDropdownPreference(
                    title = "应用内图标样式",
                    summary = "选择应用内各图标的变体模式",
                    items = TabIconStyle.entries.map { it.label },
                    selectedIndex = TabIconStyle.entries.indexOf(settings.tabIconStyle).coerceAtLeast(0),
                    onSelectedIndexChange = { settings.selectTabIconStyle(TabIconStyle.entries[it]) },
                    startAction = { RowIcon(if (filledIcons) AppIcons.StyleFilled else AppIcons.StyleOutline) },
                )
                OverlayDropdownPreference(
                    title = "主页背景",
                    summary = if (homeFeatureLocked) "隐藏主页时不可用" else "选择主页面的底纹样式",
                    items = HomeBackground.entries.map { it.label },
                    selectedIndex = HomeBackground.entries.indexOf(settings.homeBackground).coerceAtLeast(0),
                    onSelectedIndexChange = { settings.selectHomeBackground(HomeBackground.entries[it]) },
                    enabled = !homeFeatureLocked,
                    startAction = { RowIcon(if (filledIcons) AppIcons.BackgroundFilled else AppIcons.BackgroundOutline) },
                )
                SwitchPreference(
                    title = "显示热力图",
                    summary = if (homeFeatureLocked) "隐藏主页时不可用" else "在首页显示待取快递热力图",
                    checked = settings.homeHeatmapEnabled,
                    onCheckedChange = { settings.toggleHomeHeatmap() },
                    enabled = !homeFeatureLocked,
                    startAction = { RowIcon(if (filledIcons) AppIcons.HeatmapFilled else AppIcons.HeatmapOutline) },
                )
                SwitchPreference(
                    title = "隐藏主页",
                    summary = "隐藏主页，取件码页成为主页",
                    checked = settings.hideHomeEnabled,
                    onCheckedChange = { settings.toggleHideHome() },
                    startAction = { RowIcon(if (filledIcons) AppIcons.HideHomeFilled else AppIcons.HideHomeOutline) },
                )
                SwitchPreference(
                    title = "主页一言",
                    summary = if (homeFeatureLocked) "隐藏主页时不可用" else "在主页显示每日一言",
                    checked = settings.hitokotoEnabled,
                    onCheckedChange = { settings.toggleHitokoto() },
                    enabled = !homeFeatureLocked,
                    startAction = { RowIcon(if (filledIcons) AppIcons.QuoteFilled else AppIcons.QuoteOutline) },
                    endActions = {
                        IconButton(
                            onClick = { showRefreshHitokoto = true },
                            enabled = !homeFeatureLocked,
                            modifier = Modifier.padding(end = 8.dp),
                            minWidth = 36.dp,
                            minHeight = 36.dp,
                        ) {
                            Icon(
                                imageVector = AppIcons.Refresh,
                                contentDescription = "刷新一言",
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    },
                )
                SwitchPreference(
                    title = "启用模糊",
                    summary = if (glassSdkUnsupported) "需要Android 13+" else "启用应用内模糊视觉效果",
                    checked = settings.liquidTabBar && !glassSdkUnsupported,
                    onCheckedChange = { settings.toggleLiquidTabBar() },
                    enabled = !glassSdkUnsupported,
                    startAction = { RowIcon(if (filledIcons) AppIcons.LiquidGlassFilled else AppIcons.LiquidGlassOutline) },
                )
            }

            AppSectionTitle("行为")
            AppCard(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            ) {
                // 「快捷返回」仅在 Android 16+ 显示（低版本始终使用画中画，无选项可配）。
                if (QuickReturnLiveNotification.isSdkSupported) {
                    OverlayDropdownPreference(
                        title = "快捷返回",
                        summary = "配置快捷返回入口的显示方式",
                        showValue = true,
                        items = QuickReturnMode.entries.map { it.label },
                        selectedIndex = QuickReturnMode.entries.indexOf(settings.quickReturnMode).coerceAtLeast(0),
                        onSelectedIndexChange = { index ->
                            val mode = QuickReturnMode.entries[index]
                            settings.selectQuickReturnMode(mode)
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
                        startAction = { RowIcon(AppIcons.Back) },
                    )
                }
                OverlayDropdownPreference(
                    title = "分类模式",
                    summary = "在自动导入时的分类依据",
                    showValue = true,
                    items = ClassifyMode.entries.map { it.label },
                    selectedIndex = ClassifyMode.entries.indexOf(classifyStore.mode).coerceAtLeast(0),
                    onSelectedIndexChange = { index ->
                        val mode = ClassifyMode.entries[index]
                        if (mode != classifyStore.mode) {
                            classifyStore.selectMode(mode)
                            pickups.reclassify(classifyStore.snapshot())
                        }
                    },
                    startAction = { RowIcon(if (filledIcons) AppIcons.CategoryFilled else AppIcons.CategoryOutline) },
                )
                BasicComponent(
                    title = "自动归类设置",
                    summary = "配置自动归类关键词",
                    onClick = onOpenAutoClassify,
                    startAction = { RowIcon(if (filledIcons) AppIcons.SmsFilled else AppIcons.SmsOutline) },
                    endActions = { Chevron() },
                )
            }

            AppSectionTitle("关于")
            AppCard(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            ) {
                BasicComponent(
                    title = "关于此应用",
                    onClick = onOpenAbout,
                    startAction = { RowIcon(if (filledIcons) AppIcons.AboutFilled else AppIcons.AboutOutline) },
                    endActions = { Chevron() },
                )
                BasicComponent(
                    title = "开放源代码许可",
                    onClick = onOpenLicenses,
                    startAction = { RowIcon(if (filledIcons) AppIcons.LicenseFilled else AppIcons.LicenseOutline) },
                    endActions = { Chevron() },
                )
            }
            // 底部为悬浮 Navbar 预留滚动空间，保证最后一项可以完整滚到屏幕底部上方
            Spacer(modifier = Modifier.height(110.dp))
        }
    }

    HyperOsPage(
        title = "选项",
        modifier = modifier,
        onBackdropAvailable = onBackdropAvailable,
        externalScrollBehavior = scrollBehavior,
        canScroll = { scrollState.maxValue > 0 },
    ) { contentMod, padding, _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            listContent(contentMod, padding.calculateTopPadding())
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
                    )
                    AppButton(
                        label = "刷新",
                        onClick = {
                            showRefreshHitokoto = false
                            scope.launch { hitokoto.refreshNow() }
                        },
                        modifier = Modifier.weight(1f),
                        kind = AppButtonKind.Primary,
                    )
                }
            }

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
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (QuickReturnLiveNotification.isSdkSupported) {
                        AppButton(
                            label = if (QuickReturnLiveNotification.areNotificationsEnabled(context)) {
                                "前往开启 Live 更新权限"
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
                        modifier = Modifier.fillMaxWidth(),
                    )
                    AppButton(
                        label = "暂不处理",
                        onClick = { showLivePermissionDialog = false },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun RowIcon(icon: ImageVector) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MiuixTheme.colorScheme.onSurface,
        modifier = Modifier.size(24.dp).padding(end = 4.dp),
    )
}

@Composable
private fun Chevron() {
    Icon(
        imageVector = AppIcons.ChevronForward,
        contentDescription = null,
        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        modifier = Modifier.size(16.dp),
    )
}
