package com.dotexpc.app.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme

val LocalPageBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }

/** 全局「启用模糊」开关状态（由 DotExpcApp 根据设置提供，供各页面顶栏响应）。 */
val LocalBlurEnabled = staticCompositionLocalOf { true }

/**
 * 严格按 Miuix 官方文档 `docs/components/glass/glasstopappbar.md` 标准用法实现的子页骨架：
 * - `GlassTopAppBar` 放在 `Scaffold(topBar = { ... })` 中，开启 `progressiveBlur` 渐进模糊；
 * - 列表通过 `Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)` 接线，
 *   并使用 `contentPadding = padding`（来自 `Scaffold` 的 `innerPadding`）；
 * - `MiuixScrollBehavior(canScroll = canScroll)` 传入页面真实「是否可滚动」判断，列表内容
 *   不足一屏时顶栏绝不折叠；
 * - 返回按钮由 `AppTopBar` 内部使用默认 `GlassIconButton`（继承顶栏玻璃材质）。
 */
@Composable
fun HyperOsPage(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    blurEnabled: Boolean = LocalBlurEnabled.current,
    onBackdropAvailable: ((LayerBackdrop) -> Unit)? = null,
    canScroll: () -> Boolean = { true },
    externalScrollBehavior: ScrollBehavior? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (contentModifier: Modifier, contentPadding: PaddingValues, behavior: ScrollBehavior) -> Unit,
) {
    val currentCanScroll = androidx.compose.runtime.rememberUpdatedState(canScroll)
    val localBehavior = MiuixScrollBehavior(canScroll = rememberCanScrollLambda(currentCanScroll))
    val scrollBehavior = externalScrollBehavior ?: localBehavior
    val surface = MiuixTheme.colorScheme.surface
    val backdrop = rememberLayerBackdrop()
    val canBlur = blurEnabled && isRuntimeShaderSupported()

    SideEffect { onBackdropAvailable?.invoke(backdrop) }

    CompositionLocalProvider(LocalPageBackdrop provides backdrop) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = surface,
            contentWindowInsets = WindowInsets(0),
            topBar = {
                AppTopBar(
                    title = title,
                    onBack = onBack,
                    scrollBehavior = scrollBehavior,
                    backdrop = if (canBlur) backdrop else null,
                    progressiveBlur = canBlur,
                    actions = actions,
                )
            },
        ) { padding ->
            // 官方文档标准：滚动容器 modifier 挂 nestedScroll + layerBackdrop + background，contentPadding = padding
            val contentMod = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .then(if (canBlur) Modifier.layerBackdrop(backdrop) else Modifier)
                .background(surface)
            content(contentMod, padding, scrollBehavior)
        }
    }
}

/** 供子页 LazyColumn 直接使用的标准 Modifier（官方文档写法）。 */
@Composable
fun rememberCanScrollLambda(state: androidx.compose.runtime.State<() -> Boolean>): () -> Boolean =
    androidx.compose.runtime.remember(state) { { state.value.invoke() } }

@Composable
fun rememberHyperOsScrollModifier(
    scrollBehavior: ScrollBehavior,
): Modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
