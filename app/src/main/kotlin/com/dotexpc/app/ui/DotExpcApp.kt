package com.dotexpc.app.ui

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.dotexpc.app.data.AppSettings
import com.dotexpc.app.data.AutoClassifyStore
import com.dotexpc.app.data.HitokotoStore
import com.dotexpc.app.data.PickupStore
import com.dotexpc.app.data.SmsPickup
import com.dotexpc.app.data.syncSmsPickups
import com.dotexpc.app.ui.about.AboutScreen
import com.dotexpc.app.ui.about.LicensesScreen
import com.dotexpc.app.ui.component.AppTab
import com.dotexpc.app.ui.component.EndfieldTabBar
import com.dotexpc.app.ui.component.FloatingTabBar
import com.dotexpc.app.ui.component.IdentityDockButton
import com.dotexpc.app.ui.component.IdentityDockTray
import com.dotexpc.app.ui.component.rememberIdentityVisibility
import com.dotexpc.app.ui.options.AutoClassifyScreen
import com.dotexpc.app.ui.developer.DeveloperScreen
import com.dotexpc.app.ui.home.HomeScreen
import com.dotexpc.app.ui.options.OptionsScreen
import com.dotexpc.app.ui.pickup.PickupScreen
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.isRenderEffectSupported
import kotlin.random.Random
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.nav.core.NavBackStack
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.core.navBackStackOf
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec

/** 根级路由：标签页常驻栈底，关于页等子页压在其上。 */
private sealed interface Route : NavKey {
    data object Main : Route
    data object About : Route
    data object Licenses : Route
    data object Developer : Route
    data object AutoClassify : Route
}

// 导航栈只存路由标识，恢复时再映射回对象，避免依赖 kotlinx.serialization 插件。
private fun routeId(route: NavKey): String = when (route) {
    is Route.About -> "about"
    is Route.Licenses -> "licenses"
    is Route.Developer -> "developer"
    is Route.AutoClassify -> "auto_classify"
    else -> "main"
}

private fun routeOf(id: String): NavKey? = when (id) {
    "main" -> Route.Main
    "about" -> Route.About
    "licenses" -> Route.Licenses
    "developer" -> Route.Developer
    "auto_classify" -> Route.AutoClassify
    else -> null
}

private val BackStackSaver = listSaver<NavBackStack, String>(
    save = { stack -> stack.map(::routeId) },
    restore = { ids ->
        val restored = ids.mapNotNull(::routeOf).toMutableStateList()
        if (restored.firstOrNull() == Route.Main) restored else mutableStateListOf<NavKey>(Route.Main)
    },
)

private fun NavBackStack.popTop() {
    if (size > 1) removeAt(lastIndex)
}

/**
 * 应用根壳：标签页 + 悬浮底栏，关于页等子页由 Miuix 导航栈压在其上。
 * 转场、预判返回、覆盖页视差和圆角裁剪全部交给 NavDisplay，与 KernelSU Manager 同源。
 *
 * 本应用不再包含 WebView、登录页或身份码查看页：身份码快捷入口只负责唤起官方 App。
 */
@Composable
fun DotExpcApp(
    settings: AppSettings,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pickups = remember(context) { PickupStore(context.applicationContext) }
    // 归类配置（分类模式与两套关键词）只建一个实例：设置页切换、取件码页整理、归类页编辑
    // 看到的都是同一份状态；切换模式触发重新分类时也用它的快照。
    val classifyStore = remember(context) { AutoClassifyStore(context.applicationContext) }
    val backStack = rememberSaveable(saver = BackStackSaver) { navBackStackOf(Route.Main) }

    // 短信取件码：每次打开应用（回到前台）都读最近 7 天的短信，识别出的码导入「未分类」。
    // 首次使用时申请 READ_SMS；用户拒绝后不再自动弹窗（设置页里有入口可重新授权/手动读取）。
    var smsPermissionGranted by remember { mutableStateOf(SmsPickup.hasPermission(context)) }
    // 主页待取热力图每次打开应用（回到前台）换一粒新种子：亮点位置重新随机分布。
    var homeHeatmapSeed by remember { mutableLongStateOf(Random.nextLong()) }
    val smsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        settings.markSmsPermissionAsked()
        smsPermissionGranted = SmsPickup.hasPermission(context)
        if (granted) scope.launch { syncSmsPickups(context, pickups) }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                smsPermissionGranted = SmsPickup.hasPermission(context)
                homeHeatmapSeed = Random.nextLong()
                if (smsPermissionGranted) scope.launch { syncSmsPickups(context, pickups) }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    // 同意使用须知后、且从未问过时，申请一次读取短信权限；拒绝后不再自动弹窗。
    LaunchedEffect(settings.termsAccepted, smsPermissionGranted) {
        if (settings.termsAccepted && !smsPermissionGranted && !settings.smsPermissionAsked) {
            settings.markSmsPermissionAsked()
            smsPermissionLauncher.launch(SmsPickup.PERMISSION)
        }
    }

    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val swipeBack = if (rtl) NavSwipeDirection.RightToLeft else NavSwipeDirection.LeftToRight
    // 同意过就不再出现；只有点过「同意并继续」才会写入。
    var showTerms by rememberSaveable { mutableStateOf(!settings.termsAccepted) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MiuixTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0),
    ) { _ ->
        NavDisplay(
            backStack = backStack,
            modifier = Modifier.fillMaxSize(),
            effects = NavDisplayEffects(
                cornerClipRadius = rememberNavSystemCornerRadius(),
                backdropColor = MiuixTheme.colorScheme.surface,
            ),
            onBack = { backStack.popTop() },
        ) {
            entry<Route.Main> {
                MainScreen(
                    settings = settings,
                    pickups = pickups,
                    classifyStore = classifyStore,
                    homeHeatmapSeed = homeHeatmapSeed,
                    // 标签页始终留在栈底，只有它是最上层时才接管返回键。
                    isTopLevel = backStack.size == 1,
                    onOpenAbout = { backStack.add(Route.About) },
                    onOpenLicenses = { backStack.add(Route.Licenses) },
                    onOpenAutoClassify = { backStack.add(Route.AutoClassify) },
                )
            }

            entry<Route.About>(swipeDismiss = swipeBack) {
                AboutScreen(
                    onClose = { backStack.popTop() },
                    onOpenDeveloper = { backStack.add(Route.Developer) },
                )
            }

            entry<Route.Licenses>(swipeDismiss = swipeBack) {
                LicensesScreen(onClose = { backStack.popTop() })
            }

            entry<Route.AutoClassify>(swipeDismiss = swipeBack) {
                AutoClassifyScreen(
                    onClose = { backStack.popTop() },
                    store = classifyStore,
                )
            }

            entry<Route.Developer>(swipeDismiss = swipeBack) {
                DeveloperScreen(
                    onClose = { backStack.popTop() },
                    endfieldTheme = settings.endfieldTheme,
                    onToggleEndfieldTheme = { settings.toggleEndfieldTheme() },
                    onReopenTerms = {
                        settings.resetTerms()
                        showTerms = true
                    },
                )
            }
        }

        // 声明式弹层要挂在 Scaffold 子树里，否则 OverlayDialog 不会显示。
        FirstRunTermsDialog(
            show = showTerms,
            onAccept = {
                settings.acceptTerms()
                showTerms = false
            },
        )
    }
}


@Composable
private fun MainScreen(
    settings: AppSettings,
    pickups: PickupStore,
    classifyStore: AutoClassifyStore,
    homeHeatmapSeed: Long,
    isTopLevel: Boolean,
    onOpenAbout: () -> Unit,
    onOpenLicenses: () -> Unit,
    onOpenAutoClassify: () -> Unit,
) {
    val hideHome = settings.hideHomeEnabled
    // 隐藏主页后，底栏只剩「取件码 / 身份码按钮 / 选项」两项；取件码页（下标 0）成为主页。
    val tabs = if (hideHome) listOf(AppTab.PICKUP, AppTab.OPTIONS) else AppTab.entries
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    // 记住切换「隐藏主页」之前选中的逻辑标签：改设置时页位置会变（例如主页隐藏后落到取件码页，
    // 原本在选项页就仍在选项页），所以 pager 按隐藏开关重建，从记忆的标签找到新下标作为起始页。
    var lastSelectedTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    val initialTab = when {
        hideHome && lastSelectedTab == AppTab.HOME -> AppTab.PICKUP
        !hideHome && lastSelectedTab == AppTab.PICKUP -> AppTab.PICKUP
        else -> lastSelectedTab
    }
    val pagerState = key(hideHome) {
        rememberPagerState(
            initialPage = tabs.indexOf(initialTab).coerceAtLeast(0),
            pageCount = { tabs.size },
        )
    }
    // 主页与设置页共用同一个实例，设置里手动刷新后主页马上同步。
    val hitokoto = remember(context) { HitokotoStore(context.applicationContext) }
    // 身份码入口的可见列表：已授权应用列表时只保留已安装的官方 App；未授权时显示全部。
    val identityApps = rememberIdentityVisibility(settings)
    // 底栏右侧的快递盒按钮展开/收起身份码托盘；托盘是页面级覆盖层，浮在底栏上方。
    var identityDockExpanded by rememberSaveable { mutableStateOf(false) }
    // 没有可用的官方 App 时入口整体隐藏（不显示按钮，也不显示托盘）。
    val showIdentityDock = identityApps.isNotEmpty()
    // 底栏按钮在根布局里的实际位置，供展开的托盘右缘/下缘精确对齐。
    var identityDockBounds by remember { mutableStateOf<Rect?>(null) }
    // 切换标签页时收起托盘，避免展开的遮罩挡住新页面。
    val selectedTab = tabs[pagerState.settledPage.coerceIn(tabs.indices)]
    LaunchedEffect(selectedTab) {
        lastSelectedTab = selectedTab
        identityDockExpanded = false
    }
    // 选项页的滚动状态提到这里，切回选项页时才能把它复位到顶部。
    val optionsScroll = rememberScrollState()
    val optionsBehavior = MiuixScrollBehavior()

    // 液态玻璃底栏采样的是页面内容；旧系统没有 RenderEffect，退回普通胶囊。
    val backdrop = rememberLayerBackdrop()
    // 终末地皮肤是平面细线风格，玻璃底栏会让整块发糊，直接关闭。
    val glassTabs = settings.liquidTabBar && AppSettings.isLiquidGlassSupportedSdk &&
        isRenderEffectSupported() && !settings.endfieldTheme

    // 根页按返回时先退回第一个标签。
    BackHandler(enabled = isTopLevel && pagerState.settledPage != 0) {
        scope.launch { pagerState.scrollToPage(0) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            // 玻璃层只记录它之后的绘制，页面本身透明，所以表面色画在 layerBackdrop 里面。
            modifier = Modifier
                .fillMaxSize()
                .then(if (glassTabs) Modifier.layerBackdrop(backdrop) else Modifier)
                .background(MiuixTheme.colorScheme.surface),
            // 三个标签页都轻量（纯 Compose），常驻可以避免来回切换时重建滚动位置。
            beyondViewportPageCount = tabs.lastIndex,
            flingBehavior = PagerDefaults.flingBehavior(
                state = pagerState,
                snapAnimationSpec = PagerNavigationSpringSpec,
            ),
        ) { page ->
            key(tabs[page]) {
                when (tabs[page]) {
                    AppTab.HOME -> HomeScreen(
                        settings = settings,
                        hitokoto = hitokoto,
                        pickups = pickups,
                        heatmapSeed = homeHeatmapSeed,
                    )

                    AppTab.PICKUP -> PickupScreen(
                        pickups = pickups,
                        classifyStore = classifyStore,
                    )

                    AppTab.OPTIONS -> OptionsScreen(
                        settings = settings,
                        pickups = pickups,
                        classifyStore = classifyStore,
                        hitokoto = hitokoto,
                        onOpenAbout = onOpenAbout,
                        onOpenLicenses = onOpenLicenses,
                        onOpenAutoClassify = onOpenAutoClassify,
                        scrollState = optionsScroll,
                        scrollBehavior = optionsBehavior,
                    )
                }
            }
        }

        // 底栏右侧的动作：身份码快捷入口（展开/收起托盘）。它不依赖当前标签页，三页共用。
        // 普通主题是 Miuix 普通 FAB 的默认 60dp 圆形按钮；终末地底栏格子是 52dp，按钮也收成 52dp。
        // 开启液态玻璃底栏时，按钮与托盘都改用 AndroidLiquidGlass 的玻璃样式（与底栏共用 backdrop）。
        val identityDockAction: (@Composable () -> Unit)? = if (showIdentityDock) {
            {
                IdentityDockButton(
                    expanded = identityDockExpanded,
                    onClick = { identityDockExpanded = !identityDockExpanded },
                    size = if (settings.endfieldTheme) 52.dp else 60.dp,
                    onBoundsChanged = { identityDockBounds = it },
                    // 液态玻璃底栏开启时，身份码按钮用同一张 backdrop 走 AndroidLiquidGlass 的玻璃样式。
                    backdrop = if (glassTabs) backdrop else null,
                    // 隐藏主页模式：按钮作为底栏第二个自定义选项（普通 / 玻璃圆角矩形，终末地切角方块）；
                    // 未启用时保持原来的普通圆形 FAB / 终末地切角方块。
                    docked = hideHome,
                )
            }
        } else {
            null
        }

        // 「隐藏主页」模式重制：不另画一套底栏——仍是默认的 FloatingTabBar / EndfieldTabBar 样式，
        // 三格为「取件码 / 第二个自定义选项（展开托盘按钮）/ 选项」。中间是选项但不是页面：
        // 左右滑动不会停到它（页面只有取件码、选项两页），拖动指示块经过它也不会激活它，
        // 点它的按钮只展开 / 收起托盘、不切页；取件码与选项两个标签照常可点击、可拖动切换。
        val middleIdentity: (@Composable () -> Unit)? = if (hideHome && showIdentityDock) {
            { identityDockAction?.invoke() }
        } else {
            null
        }
        // 选项在「隐藏主页」时下标是 1（取件码 0），默认时是 2（主页 0 / 取件码 1 / 选项 2）。
        val selectTab: (AppTab) -> Unit = { target ->
            val index = tabs.indexOf(target)
            if (index >= 0) scope.launch { pagerState.scrollToPage(index) }
        }
        // 开关切换会改变标签数量：整只底栏按 hideHome 重建，保证拖动动画、指针处理器、
        // 玻璃 backdrop 全是新一套，不会残留旧 tab 列表 / 旧 pagerState 导致点不动。
        key(hideHome) {
            if (settings.endfieldTheme) {
                EndfieldTabBar(
                    selected = selectedTab,
                    // 切页不做转场动画，直接跳到目标页。
                    onSelect = { target -> scope.launch { pagerState.scrollToPage(tabs.indexOf(target)) } },
                    modifier = Modifier.align(Alignment.BottomCenter),
                    // 隐藏主页时展开托盘按钮作为中间的第二个选项，不再占右侧独立格。
                    action = if (hideHome) null else identityDockAction,
                    customMiddleTab = hideHome,
                    middleAction = middleIdentity,
                )
            } else {
                FloatingTabBar(
                    selected = selectedTab,
                    iconStyle = settings.tabIconStyle,
                    // 切页不做转场动画，直接跳到目标页。
                    onSelect = selectTab,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    backdrop = if (glassTabs) backdrop else null,
                    // 隐藏主页时展开托盘按钮作为胶囊中间的第二个选项，胶囊不再为右侧动作让位。
                    action = if (hideHome) null else identityDockAction,
                    customMiddleTab = hideHome,
                    middleAction = middleIdentity,
                    // 隐藏主页：把展开按钮作为胶囊内部的一格放进底栏同一棵子树，
                    // 和胶囊材质、橡皮筋位移、按压缩放作为同一个整体渲染动画。
                )
            }
        }

        // 展开的托盘浮在底栏上方；点托盘外空白处收起（托盘内部自己处理），点图标则打开官方 App。
        // 隐藏主页模式下托盘在底栏正上方水平居中、自下而上浮现；默认仍是右侧锚点 + 向右展开。
        if (showIdentityDock) {
            IdentityDockTray(
                expanded = identityDockExpanded,
                onDismiss = { identityDockExpanded = false },
                appOrder = identityApps,
                anchorBounds = identityDockBounds,
                backdrop = if (glassTabs) backdrop else null,
                centeredAboveBar = hideHome,
            )
        }
    }
}
