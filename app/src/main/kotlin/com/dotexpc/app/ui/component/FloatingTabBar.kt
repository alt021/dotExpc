// Copyright 2026, compose-miuix-ui contributors
// SPDX-License-Identifier: Apache-2.0
//
// Layout adapted from the compose-miuix-ui example (IosLiquidGlassNavigationBar, Apache 2.0).

package com.dotexpc.app.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastCoerceIn
import com.dotexpc.app.data.TabIconStyle
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow as GlassInnerShadow
import com.kyant.backdrop.shadow.Shadow as GlassShadow
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

enum class AppTab(
    val label: String,
    val en: String,
    val filledIcon: ImageVector,
    val outlineIcon: ImageVector,
) {
    HOME("主页", "HOME", AppIcons.HomeFilled, AppIcons.HomeOutline),
    PICKUP("取件码", "PICKUPS", AppIcons.PickupFilled, AppIcons.PickupOutline),
    OPTIONS("选项", "SETTINGS", AppIcons.SettingsFilled, AppIcons.SettingsOutline),
}

/**
 * 底栏胶囊下沿距屏幕底部的距离；其它需要与底栏对齐的悬浮控件也用它，
 * 手指导航条存在时贴着导航条，否则留出 28dp。
 */
@Composable
fun floatingTabBarBottomPadding(): Dp {
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return if (navInset != 0.dp) 8.dp + navInset else 28.dp
}

/**
 * 悬浮底栏：胶囊容器 + 投影，选中项由一块跟随手指滑动的主题色底片标出。
 * 结构移植自 compose-miuix-ui 示例的 IosLiquidGlassNavigationBar 非模糊分支（Apache 2.0）；
 * 传入 backdrop 时换成 AndroidLiquidGlass 官方 LiquidBottomTabs 的做法：
 * 容器与指示块都画玻璃，指示块采样「胶囊玻璃 + 一层不可见的主题色图标」，
 * 这样选中区不会把页面内容原样透出来，图标也保持清晰。
 */@Composable
fun FloatingTabBar(
    selected: AppTab,
    iconStyle: TabIconStyle,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
    backdrop: LayerBackdrop? = null,
    /** 嵌在胶囊右侧的独立动作（身份码快捷入口按钮）；为 null 时底栏保持居中。 */
    action: (@Composable () -> Unit)? = null,
    /**
     * 「隐藏主页」模式重制：中间一格是第二个「自定义选项」。
     * 三格排成「取件码 / 展开托盘按钮 / 选项」：第二格的 [AppTab] 为 null，不画默认图标文字，
     * 由调用方把展开托盘的按钮通过 [middleAction] 画在第二格上，外观完全自定义。
     * 它是选项但不是页面：左右滑动 / 拖动指示块时永远不会停在第二格（不可被激活）；
     * 点击它只展开 / 收起托盘、不关联页面切换；取件码与选项两个标签照常可点击、可拖动切换。
     * 默认 false 时完全沿用原来的三标签。
     */
    customMiddleTab: Boolean = false,
    /** 画在第二个自定义选项上的按钮（隐藏主页模式的展开 / 收起托盘按钮）；仅 [customMiddleTab] 时生效。 */
    middleAction: (@Composable () -> Unit)? = null,
    /**
     * [middleAction] 参与底栏整体的渲染与动效（随胶囊共享 panelOffset 位移，并在玻璃模式下
     * 作为指示块下方的一层参与绘制），不再独立叠放在底栏之外。
     */
) {
    val colors = MiuixTheme.colorScheme
    val isInDark = colors.background.luminance() < 0.5f
    val pillShape = remember { CircleShape }
    val accentColor = colors.primary
    val tabContentColor = colors.onSurface
    val containerColor = colors.surfaceContainer
    // 隐藏主页模式：第二个选项为 null——它是自定义外观的「展开托盘」选项，不是页面，
    // 没有选中态；真正的页面只有取件码（下标 0）与选项（下标 2）两页。
    val tabs: List<AppTab?> = if (customMiddleTab) {
        listOf(AppTab.PICKUP, null, AppTab.OPTIONS)
    } else {
        AppTab.entries
    }
    val tabsCount = tabs.size
    val selectedIndex = tabs.indexOf(selected).takeIf { it >= 0 } ?: 0
    // 可选中的真实选项下标（跳过 null 的自定义选项）：拖动换算目标时用。
    val firstRealIndex = tabs.indexOfFirst { it != null }.coerceAtLeast(0)
    val lastRealIndex = tabs.indexOfLast { it != null }.coerceAtLeast(0)

    // 玻璃模式额外录两层（隐藏主页模式再多录一层纯绘制的中间按钮）：
    // 胶囊的玻璃表面、主题色图标副本、纯绘制的中间胶囊按钮（不含第二层 drawBackdrop）。
    val barBackdrop = rememberLayerBackdrop()
    val tabsBackdrop = rememberLayerBackdrop()
    val middleBackdrop = rememberLayerBackdrop()
    val indicatorBackdrop = if (customMiddleTab) {
        rememberCombinedBackdrop(barBackdrop, tabsBackdrop, middleBackdrop)
    } else {
        rememberCombinedBackdrop(barBackdrop, tabsBackdrop)
    }

    val density = LocalDensity.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val scope = rememberCoroutineScope()

    var tabWidthPx by remember { mutableFloatStateOf(0f) }
    var totalWidthPx by remember { mutableFloatStateOf(0f) }

    // 拖动超出容器时，整块胶囊轻微跟手，松手回弹。
    val offsetAnimation = remember { Animatable(0f) }
    val rubberBandPx = with(density) { 4.dp.toPx() }
    val panelOffset by remember(rubberBandPx) {
        derivedStateOf {
            if (totalWidthPx == 0f) {
                0f
            } else {
                val fraction = (offsetAnimation.value / totalWidthPx).fastCoerceIn(-1f, 1f)
                rubberBandPx * fraction.sign * EaseOut.transform(abs(fraction))
            }
        }
    }

    var currentIndex by remember { mutableIntStateOf(selectedIndex) }
    val onSelectedUpdated by rememberUpdatedState(onSelect)
    fun indexAt(positionX: Float): Int {
        if (tabWidthPx == 0f) return currentIndex
        val horizontalPaddingPx = with(density) { 4.dp.toPx() }
        val logicalX = if (isLtr) positionX else totalWidthPx - positionX
        return ((logicalX - horizontalPaddingPx) / tabWidthPx)
            .toInt()
            .coerceIn(0, tabsCount - 1)
    }

    val drag = remember(scope, tabsCount, density, isLtr, tabs) {
        DampedDragAnimation(
            animationScope = scope,
            initialValue = selectedIndex.toFloat(),
            valueRange = 0f..(tabsCount - 1).toFloat(),
            visibilityThreshold = 0.001f,
            initialScale = 1f,
            pressedScale = 78f / 56f,
            canDrag = { offset -> offset.x in 0f..totalWidthPx },
            onDragStarted = { position ->
                // 起手落在第二个自定义选项（null）上时不把它当成选中目标：指示块留在原真实标签。
                val slot = indexAt(position.x)
                if (tabs.getOrNull(slot) != null) updateValue(slot.toFloat())
            },
            onDragStopped = {
                var targetIndex = targetValue.roundToInt().coerceIn(0, tabsCount - 1)
                if (tabs[targetIndex] == null) {
                    // 第二个自定义选项永远不会被激活：拖动途中指示块可以经过中间格（跟随手指），
                    // 松手落在中间格时取更靠近的相邻真实标签（<1.5 取件码，否则选项）。
                    targetIndex = if (targetValue < 1.5f) firstRealIndex else lastRealIndex
                }
                if (currentIndex != targetIndex) {
                    currentIndex = targetIndex
                    tabs[targetIndex]?.let(onSelectedUpdated)
                }
                updateValue(targetIndex.toFloat())
                scope.launch { offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f)) }
            },
            onDragCancelled = {
                updateValue(currentIndex.toFloat())
                scope.launch { offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f)) }
            },
            onDrag = { _, dragAmount ->
                if (tabWidthPx > 0f && dragAmount.x != 0f) {
                    updateValue(
                        (targetValue + dragAmount.x / tabWidthPx * if (isLtr) 1f else -1f)
                            .coerceIn(0f, (tabsCount - 1).toFloat()),
                    )
                    scope.launch { offsetAnimation.snapTo(offsetAnimation.value + dragAmount.x) }
                }
            },
        )
    }

    // 页面滑动或点击切换后，让指示块跟上外部选中的标签。
    LaunchedEffect(selectedIndex) {
        if (currentIndex != selectedIndex) {
            currentIndex = selectedIndex
            drag.animateToValue(selectedIndex.toFloat())
        }
    }

    fun activateTab(index: Int) {
        if (index !in 0 until tabsCount) return
        // 第二个自定义选项（null）不是页面：点它（按钮自己处理展开托盘）不切页、不选中。
        // 取件码 / 选项两个标签照常点击切页并在指示块上高亮。
        val tab = tabs.getOrNull(index) ?: return
        currentIndex = index
        onSelectedUpdated(tab)
        drag.animateToValue(index.toFloat())
    }

    val bottomPadding = floatingTabBarBottomPadding()
    // 右侧嵌入独立动作时，胶囊整体左移，给 64dp 动作 + 12dp 间距让位。
    val actionGap = 12.dp
    val actionSize = 64.dp
    val endInset = if (action != null) {
        28.dp + actionSize + actionGap
    } else {
        28.dp
    }

    Box(
        modifier = modifier
            // 胶囊两侧和下方的留白也吞掉点击，避免误触到页面内容。
            .pointerInput(Unit) { detectTapGestures { } }
            .width(IntrinsicSize.Min)
            .padding(start = 28.dp, end = endInset, bottom = bottomPadding),
        contentAlignment = Alignment.CenterStart,
    ) {
        // 以下胶囊、玻璃录音层、指示块与非隐藏主页时完全共用同一条原版渲染路径，
        // 保证非玻璃模式没有任何多余的整体缩放动画、玻璃模式不会出现多重采样叠加。
        Row(
            Modifier
                .onGloballyPositioned { coords ->
                    totalWidthPx = coords.size.width.toFloat()
                    val contentWidthPx = totalWidthPx - with(density) { 8.dp.toPx() }
                    tabWidthPx = (contentWidthPx / tabsCount).coerceAtLeast(0f)
                }
                .selectableGroup()
                .graphicsLayer { translationX = panelOffset }
                .then(
                    if (backdrop != null) {
                        Modifier.drawBackdrop(
                            backdrop = backdrop,
                            shape = { pillShape },
                            effects = {
                                vibrancy()
                                blur(8.dp.toPx())
                                lens(24.dp.toPx(), 24.dp.toPx())
                            },
                            layerBlock = {
                                // 按下时整块胶囊轻微鼓起来（仅玻璃模式的材质层，与原版一致）。
                                val progress = drag.pressProgress
                                val scale = 1f + 16.dp.toPx() / size.width * progress
                                scaleX = scale
                                scaleY = scale
                            },
                            shadow = {
                                GlassShadow(
                                    radius = 10.dp,
                                    color = Color.Black,
                                    alpha = if (isInDark) 0.2f else 0.1f,
                                )
                            },
                            onDrawSurface = { drawRect(containerColor.copy(alpha = 0.4f)) },
                        )
                    } else {
                        Modifier
                            .dropShadow(
                                shape = pillShape,
                                shadow = Shadow(
                                    radius = 10.dp,
                                    color = Color.Black,
                                    alpha = if (isInDark) 0.2f else 0.1f,
                                ),
                            )
                            .background(containerColor, pillShape)
                    },
                )
                .then(drag.modifier)
                .height(64.dp)
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompositionLocalProvider(LocalContentColor provides tabContentColor) {
                TabItems(
                    activateTab = ::activateTab,
                    tabs = tabs,
                    currentIndex = currentIndex,
                    iconStyle = iconStyle,
                )
            }
        }

        // 仅记录胶囊的玻璃表面（不含图标），供指示块采样。与原版完全一致。
        if (backdrop != null) {
            Box(
                Modifier
                    .matchParentSize()
                    .clearAndSetSemantics {}
                    .alpha(0f)
                    .layerBackdrop(barBackdrop)
                    .graphicsLayer { translationX = panelOffset }
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { pillShape },
                        effects = {
                            vibrancy()
                            blur(8.dp.toPx())
                            lens(24.dp.toPx(), 24.dp.toPx())
                        },
                        layerBlock = {
                            val progress = drag.pressProgress
                            val scale = 1f + 16.dp.toPx() / size.width * progress
                            scaleX = scale
                            scaleY = scale
                        },
                        shadow = {
                            GlassShadow(
                                radius = 10.dp,
                                color = Color.Black,
                                alpha = if (isInDark) 0.2f else 0.1f,
                            )
                        },
                        onDrawSurface = { drawRect(containerColor.copy(alpha = 0.4f)) },
                    ),
            )
        }

        // 仅记录进 tabsBackdrop 的主题色图标/文字（第二格 tab == null 时中间为空槽），本身不可见。
        if (backdrop != null) {
            Row(
                Modifier
                    .clearAndSetSemantics {}
                    .alpha(0f)
                    .layerBackdrop(tabsBackdrop)
                    .graphicsLayer { translationX = panelOffset }
                    .height(64.dp)
                    .padding(4.dp)
                    .graphicsLayer(
                        colorFilter = ColorFilter.tint(accentColor),
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CompositionLocalProvider(LocalContentColor provides accentColor) {
                    TabItems(
                        activateTab = ::activateTab,
                        tabs = tabs,
                        currentIndex = currentIndex,
                        iconStyle = iconStyle,
                        interactive = false,
                    )
                }
            }
        }

        // 液态玻璃模式下的中间按钮：纯绘制的胶囊按钮直接放在这层 layerBackdrop(middleBackdrop) 里——
        // 这个 Box 本身正常显示在屏幕上（不加 alpha(0f)，只画一次，不会多出重影），
        // 同时作为指示块采样源 middleBackdrop 的一部分被录制。
        // 指示块画在它上面（更高层级）：按住拖动时玻璃折射 / 高光 / 拉伸压在按钮之上，
        // 而因为指示块采样了 middleBackdrop，玻璃高光 / 透镜里也能真实透出这颗按钮。
        // 按钮随 drag.pressProgress 与胶囊玻璃底用完全相同的比例一起鼓起，松手一起回弹。
        if (customMiddleTab && middleAction != null && backdrop != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    // layerBackdrop 写在最外层固定自身坐标；缩放放在里面只影响按钮像素本身，
                    // 与 barBackdrop（先 layerBackdrop 后内部 drawBackdrop 的 layerBlock）做法一致。
                    .layerBackdrop(middleBackdrop)
                    .graphicsLayer {
                        translationX = panelOffset
                        val progress = drag.pressProgress
                        // 胶囊玻璃底按 16dp/胶囊总宽 鼓起；按钮按自身宽度折算同等鼓起幅度，和底栏一起变大/回弹。
                        val selfScale = 1f + (8.dp.toPx() / size.width) * progress
                        scaleX = selfScale
                        scaleY = selfScale
                    },
                contentAlignment = Alignment.Center,
            ) {
                middleAction()
            }
        }

        if (tabWidthPx > 0f) {
            val tabWidthDp = with(density) { tabWidthPx.toDp() }
            Box(
                Modifier
                    .padding(horizontal = 4.dp)
                    .graphicsLayer {
                        val progressOffset = drag.value * tabWidthPx
                        translationX = if (isLtr) progressOffset + panelOffset else -progressOffset + panelOffset
                    }
                    .then(
                        if (backdrop != null) {
                            Modifier.drawBackdrop(
                                backdrop = indicatorBackdrop,
                                shape = { pillShape },
                                effects = {
                                    val progress = drag.pressProgress
                                    lens(
                                        refractionHeight = 10.dp.toPx() * progress,
                                        refractionAmount = 14.dp.toPx() * progress,
                                        chromaticAberration = true,
                                    )
                                },
                                highlight = { Highlight.Default.copy(alpha = drag.pressProgress) },
                                shadow = { GlassShadow(alpha = drag.pressProgress) },
                                innerShadow = {
                                    GlassInnerShadow(
                                        radius = 8.dp * drag.pressProgress,
                                        alpha = drag.pressProgress,
                                    )
                                },
                                layerBlock = {
                                    scaleX = drag.scaleX
                                    scaleY = drag.scaleY
                                    val velocity = drag.velocity / 10f
                                    scaleX /= 1f - (velocity * 0.75f).coerceIn(-0.2f, 0.2f)
                                    scaleY *= 1f - (velocity * 0.25f).coerceIn(-0.2f, 0.2f)
                                },
                                onDrawSurface = {
                                    val progress = drag.pressProgress
                                    drawRect(
                                        color = if (isInDark) Color.White else Color.Black,
                                        alpha = 0.1f * (1f - progress),
                                    )
                                    drawRect(Color.Black.copy(alpha = 0.03f * progress))
                                },
                            )
                        } else {
                            Modifier
                                .clip(pillShape)
                                .background(accentColor.copy(alpha = 0.15f), pillShape)
                        },
                    )
                    .height(56.dp)
                    .width(tabWidthDp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (backdrop == null) {
                    // 非玻璃模式：选中高亮底片 + 反向对齐的主色标签副本，让选中项显示强调色；
                    // 中间格 tab == null 为空槽，不会与中间按钮冲突。
                    CompositionLocalProvider(LocalContentColor provides accentColor) {
                        Row(
                            Modifier
                                .clearAndSetSemantics {}
                                .wrapContentWidth(align = Alignment.Start, unbounded = true)
                                .requiredWidth(with(density) { (totalWidthPx - 8.dp.toPx()).toDp() })
                                .height(56.dp)
                                .graphicsLayer {
                                    val progressOffset = drag.value * tabWidthPx
                                    translationX = if (isLtr) -progressOffset else progressOffset
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TabItems(
                                activateTab = ::activateTab,
                                tabs = tabs,
                                currentIndex = currentIndex,
                                iconStyle = iconStyle,
                            )
                        }
                    }
                }
            }
        }

        // 底栏右侧的独立动作（仅未开启隐藏主页时非空）。
        if (action != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = actionSize + actionGap),
                contentAlignment = Alignment.Center,
            ) {
                action()
            }
        }

        // 非玻璃模式下的中间按钮：最后画在最上层，不被选中高亮盖住；
        // 与胶囊共享 panelOffset，没有任何额外缩放（恢复非玻璃模式原本的观感）。
        if (customMiddleTab && middleAction != null && backdrop == null) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .graphicsLayer { translationX = panelOffset },
                contentAlignment = Alignment.Center,
            ) {
                middleAction()
            }
        }
    }
}


@Composable
private fun RowScope.TabItems(
    activateTab: (Int) -> Unit,
    tabs: List<AppTab?>,
    currentIndex: Int,
    iconStyle: TabIconStyle,
    interactive: Boolean = true,
) {
    tabs.forEachIndexed { index, tab ->
        if (tab == null) {
            FloatingTabBarItem(
                selected = false,
                onClick = {},
                interactive = false,
                modifier = Modifier.defaultMinSize(minWidth = 76.dp),
            ) {}
            return@forEachIndexed
        }
        FloatingTabBarItem(
            selected = currentIndex == index,
            onClick = { activateTab(index) },
            interactive = interactive,
            modifier = Modifier.defaultMinSize(minWidth = 76.dp),
        ) {
            Icon(
                imageVector = if (iconStyle == TabIconStyle.Filled) tab.filledIcon else tab.outlineIcon,
                contentDescription = tab.label,
            )
            Text(
                text = tab.label,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Visible,
            )
        }
    }
}

@Composable
private fun RowScope.FloatingTabBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    interactive: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .then(
                if (interactive) {
                    Modifier
                        .semantics(mergeDescendants = true) {
                            this.selected = selected
                            role = Role.Tab
                            onClick {
                                onClick()
                                true
                            }
                        }
                        .onKeyEvent { event ->
                            val activationKey = event.key == Key.Enter ||
                                event.key == Key.NumPadEnter || event.key == Key.Spacebar
                            if (activationKey) {
                                if (event.type == KeyEventType.KeyUp) onClick()
                                true
                            } else {
                                false
                            }
                        }
                        .focusable()
                } else {
                    Modifier
                },
            )
            .fillMaxHeight()
            .weight(1f),
        verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}
