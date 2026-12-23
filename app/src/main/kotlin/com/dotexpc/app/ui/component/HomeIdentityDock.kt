package com.dotexpc.app.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dotexpc.app.R
import com.dotexpc.app.data.IdentityApp
import com.dotexpc.app.ui.theme.Ef
import com.dotexpc.app.ui.theme.LocalEfColors
import com.dotexpc.app.ui.theme.LocalEndfield
import com.dotexpc.app.web.openIdentityCode
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.shadow.Shadow as GlassShadow
import com.kyant.shapes.RoundedCornerStyle
import com.kyant.shapes.RoundedRectangularShape
import com.kyant.shapes.RoundedRectangle
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.theme.MiuixTheme

// 托盘里图标的大小。
private val DockIconSize = 40.dp
private val DockIconSpacing = 8.dp
// 收起态就是 Miuix 普通 FAB 的默认尺寸（60dp）；展开态托盘的高度也取这个值。
private val DockRestingSize = 60.dp
// 展开托盘左右两侧的内边距：托盘宽度只由图标数量 + 间距 + 这两段内边距决定，右侧不再留白。
private val DockSidePadding = 14.dp
// 展开托盘的连续曲率圆角半径（高度 60dp 的一半是 30dp，22dp 留出直边、又足够圆润）。
private val DockTrayCornerRadius = 22.dp

/** 展开后的托盘宽度：按实际放进去的 App 图标数量算，没有任何多余空白。 */
private fun expandedDockWidth(iconCount: Int) =
    DockSidePadding * 2 + DockIconSize * iconCount + DockIconSpacing * (iconCount - 1).coerceAtLeast(0)

/** 终末地皮肤下普通 FAB 的切角形状（与原来底栏添加按钮的样式一致），仅用于收起态按钮。 */
private val EndfieldFabShape = CutCornerShape(bottomEnd = Ef.cutButton)

/**
 * 底栏右侧那颗身份码快捷入口按钮（收起态）。
 *
 * 普通主题下就是 Miuix 的普通 FloatingActionButton：圆形、主题主色填充（蓝底白图标）、
 * 默认阴影与默认 60dp 尺寸，中心放启动器图标里的快递盒；不再自定义形状/容器色/阴影。
 * 终末地皮肤保持该皮肤的普通 FAB 样式（信号黄切角方块）。
 * 开启「液态玻璃底栏」时（[backdrop] 不为 null）改用 AndroidLiquidGlass 的玻璃按钮样式，
 * 与旁边的玻璃胶囊底栏同材质。
 *
 * 点击由调用方展开/收起托盘；一个可用官方 App 都没有时由调用方隐藏。
 */
@Composable
fun IdentityDockButton(
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = DockRestingSize,
    onBoundsChanged: ((Rect) -> Unit)? = null,
    /** 液态玻璃模式：与底栏共用同一个 backdrop；为 null 时是普通 Miuix FAB。 */
    backdrop: Backdrop? = null,
) {
    val colors = MiuixTheme.colorScheme
    val endfield = LocalEndfield.current
    val ef = LocalEfColors.current
    val glassBackdrop = if (endfield) null else backdrop
    val measured = if (onBoundsChanged != null) {
        Modifier.onGloballyPositioned { onBoundsChanged(it.boundsInRoot()) }
    } else {
        Modifier
    }
    val description = if (expanded) "身份码快捷入口，已展开" else "身份码快捷入口，已收起"
    val iconSize = if (size < 60.dp) 22.dp else 26.dp

    if (glassBackdrop != null) {
        GlassDockSurface(
            onClick = onClick,
            shape = CircleShape,
            isInDark = colors.background.luminance() < 0.5f,
            tint = colors.primary,
            backdrop = glassBackdrop,
            modifier = modifier
                .size(size)
                .then(measured)
                .semantics { contentDescription = description },
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_parcel),
                contentDescription = null,
                tint = colors.onPrimary,
                modifier = Modifier.size(iconSize),
            )
        }
        return
    }

    if (endfield) {
        FloatingActionButton(
            onClick = onClick,
            modifier = modifier
                .size(size)
                .then(measured)
                .semantics { contentDescription = description },
            shape = EndfieldFabShape,
            containerColor = ef.signal,
            shadowElevation = 0.dp,
            minWidth = 0.dp,
            minHeight = 0.dp,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_parcel),
                contentDescription = null,
                tint = ef.onSignal,
                modifier = Modifier.size(iconSize),
            )
        }
        return
    }

    // 普通主题：不传 shape / containerColor / shadowElevation / minWidth / minHeight，全部用 Miuix 默认值。
    FloatingActionButton(
        onClick = onClick,
        modifier = modifier
            .size(size)
            .then(measured)
            .semantics { contentDescription = description },
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_parcel),
            contentDescription = null,
            tint = colors.onPrimary,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * 身份码快捷入口的展开态托盘：页面级全屏覆盖层，浮在底栏上方。
 *
 * 托盘是一块独立的灰色底板：连续曲率圆角矩形（AndroidLiquidGlass 的 `RoundedRectangle`，
 * `RoundedCornerStyle.Continuous`），颜色用主题的灰面（普通主题 `surfaceContainerHighest`，
 * 终末地皮肤 `ef.chip`），只盛放各官方 App 图标；收起态的底栏按钮仍是 Miuix 普通 FAB，
 * 两者颜色/形状刻意区分。
 *
 * 形状必须用 `RoundedRectangle`（实现 `RoundedRectangularShape`）：backdrop 的 `lens` 折射只接受
 * `RoundedRectangularShape` 或 `CornerBasedShape`，传入自定义 `Shape`（如之前的
 * `SmoothRoundedRectShape`）会在展开的瞬间抛 `UnsupportedOperationException` 导致崩溃。
 * 开启「液态玻璃底栏」时，托盘改用 AndroidLiquidGlass 的玻璃表面：用 [drawBackdrop] 采样页面内容
 * 做 vibrancy + 模糊 + 透镜折射，再叠一层半透明灰色，与旁边的玻璃胶囊底栏同材质。
 *
 * 托盘以右边缘为锚点、与底栏右侧按钮的右缘对齐；宽度动画驱动它向左展开成长条，只露出
 * 各官方 App 的图标（不带文字）。展开时铺一张透明遮罩，点托盘之外的任何空白处都会收起；
 * 点托盘内的图标则去对应的官方 App。托盘本身收起/展开的状态由底栏按钮持有。
 */
@Composable
fun IdentityDockTray(
    expanded: Boolean,
    onDismiss: () -> Unit,
    appOrder: List<IdentityApp>,
    modifier: Modifier = Modifier,
    /** 底栏按钮在根布局里的位置（boundsInRoot），托盘右缘与下缘据此与按钮对齐。 */
    anchorBounds: Rect? = null,
    /** 液态玻璃模式：与底栏共用同一个 backdrop；为 null 时是普通 Miuix FAB。 */
    backdrop: Backdrop? = null,
) {
    if (appOrder.isEmpty()) return
    val colors = MiuixTheme.colorScheme
    val endfield = LocalEndfield.current
    val ef = LocalEfColors.current
    // 托盘统一用连续曲率圆角矩形 + 灰色底板（不再沿用收起态 FAB 的主色和圆形）。
    val trayShape: Shape = remember { RoundedRectangle(cornerRadius = DockTrayCornerRadius, style = RoundedCornerStyle.Continuous) }
    val trayColor = if (endfield) ef.chip else colors.surfaceContainerHighest
    val glassBackdrop = if (endfield) null else backdrop
    val isInDark = colors.background.luminance() < 0.5f

    // 覆盖层自身在根布局里的位置：托盘据此把右缘/下缘贴到按钮上（不依赖固定 dp 估算）。
    var overlayBounds by remember { mutableStateOf<Rect?>(null) }

    // 全屏覆盖层：自身不拦截点击，只有展开时的遮罩与托盘本身接收事件。
    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { overlayBounds = it.boundsInRoot() },
    ) {
        if (expanded) {
            // 点托盘以外的任何空白处收起。透明遮罩只在展开时存在，不会挡住内容显示。
            // 用 awaitEachGesture 自己判断「按下后原地抬起」：不消费按下事件，
            // 这样在遮罩上横向滑动仍然能切换页面，滑动一旦开始就不再算点击。
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            val up = waitForUpOrCancellation()
                            if (up != null) {
                                // 吞掉这次抬起：下面的文字等可点元素不会再跟着响应一次。
                                up.consume()
                                onDismiss()
                            }
                        }
                    },
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            // 展开宽度跟着图标数量走；但不超过这一行可用宽度（极窄屏或图标很多时上限为可用宽度）。
            val expandedWidth = expandedDockWidth(appOrder.size).coerceAtMost(maxWidth)
            val width by animateDpAsState(
                targetValue = if (expanded) expandedWidth else DockRestingSize,
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                label = "identityDockWidth",
            )
            val progress = if (expandedWidth > DockRestingSize) {
                ((width - DockRestingSize) / (expandedWidth - DockRestingSize)).coerceIn(0f, 1f)
            } else {
                0f
            }
            // 图标随托盘展开更快淡入，不再等宽幅基本走完。
            val iconsAlpha = ((progress - 0.40f) / 0.50f).coerceIn(0f, 1f)
            // 托盘浮在底栏上方 12dp：右缘与底栏右侧按钮的右缘对齐。
            // 按钮的实际位置由底栏布局决定（玻璃胶囊会按动作宽度整体左移），所以优先用按钮的根坐标；
            // 拿不到时退回按两种底栏的几何尺寸估算。
            val density = LocalDensity.current
            val bounds = anchorBounds
            val overlay = overlayBounds
            val bottomInset: Dp
            val endInset: Dp
            if (bounds != null && overlay != null) {
                bottomInset = with(density) { (overlay.bottom - bounds.top).toDp() } + 12.dp
                endInset = with(density) { (overlay.right - bounds.right).toDp() }
            } else {
                bottomInset = identityTrayBottomInset(endfield)
                endInset = if (endfield) 8.dp else 28.dp
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(tween(durationMillis = 120)),
                exit = fadeOut(tween(durationMillis = 140)),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = endInset, bottom = bottomInset),
            ) {
                if (glassBackdrop != null) {
                    GlassDockSurface(
                        onClick = onDismiss,
                        shape = trayShape,
                        isInDark = isInDark,
                        tint = trayColor,
                        backdrop = glassBackdrop,
                        modifier = Modifier
                            .width(width)
                            .height(DockRestingSize)
                            .semantics { contentDescription = "身份码快捷入口托盘，已展开" },
                    ) {
                        DockIconRow(appOrder = appOrder, iconsAlpha = iconsAlpha, onOpen = onDismiss)
                    }
                } else {
                    FloatingActionButton(
                        // 点托盘空白处收起（点图标时内层 clickable 会先消费事件，不会误触这里）。
                        onClick = onDismiss,
                        modifier = Modifier
                            .width(width)
                            .height(DockRestingSize)
                            .semantics { contentDescription = "身份码快捷入口托盘，已展开" },
                        shape = trayShape,
                        containerColor = trayColor,
                        // 普通主题沿用 Miuix FAB 的默认阴影；终末地皮肤保持无阴影的平面风格。
                        shadowElevation = if (endfield) 0.dp else 4.dp,
                        minWidth = 0.dp,
                        minHeight = 0.dp,
                    ) {
                        DockIconRow(appOrder = appOrder, iconsAlpha = iconsAlpha, onOpen = onDismiss)
                    }
                }
            }
        }
    }
}

/**
 * 液态玻璃按钮表面，对齐 AndroidLiquidGlass 的 LiquidButton 做法：
 * `drawBackdrop(backdrop, shape, effects = { vibrancy(); blur(2dp); lens(12dp, 24dp) }, onDrawSurface = ...)`，
 * 与底栏胶囊共享同一张 backdrop（采样页面内容）。表面色用托盘灰的半透明叠层，
 * 按下时轻微缩放，与底栏胶囊的反馈一致。
 */
@Composable
private fun GlassDockSurface(
    onClick: () -> Unit,
    shape: Shape,
    isInDark: Boolean,
    tint: Color,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "identityGlassPressScale",
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                // lens 只支持 RoundedRectangularShape / CornerBasedShape：调用方传进来的形状必须满足，
                // 否则这里会在绘制时直接抛 UnsupportedOperationException。
                effects = {
                    vibrancy()
                    blur(8.dp.toPx())
                    if (shape is RoundedRectangularShape || shape is CornerBasedShape) {
                        lens(24.dp.toPx(), 24.dp.toPx())
                    }
                },
                shadow = {
                    GlassShadow(
                        radius = 10.dp,
                        color = Color.Black,
                        alpha = if (isInDark) 0.2f else 0.1f,
                    )
                },
                onDrawSurface = {
                    drawRect(tint.copy(alpha = if (isInDark) 0.86f else 0.88f))
                },
            )
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** 托盘里的图标行：左右内边距固定，图标随展开进度淡入。 */
@Composable
private fun DockIconRow(appOrder: List<IdentityApp>, iconsAlpha: Float, onOpen: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = DockSidePadding)
            .alpha(iconsAlpha),
        horizontalArrangement = Arrangement.spacedBy(DockIconSpacing, Alignment.Start),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        appOrder.forEach { app ->
            DockAppIcon(app = app, onOpen = onOpen)
        }
    }
}

/** 托盘下沿到屏幕底部的距离：底栏本身的高度 + 底栏距屏幕底的距离 + 12dp 间距。 */
@Composable
private fun identityTrayBottomInset(endfield: Boolean): Dp {
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return if (endfield) {
        // 终末地底栏：上下各 8dp 内边距 + 52dp 格子，再加 12dp 间距。
        navInset + 8.dp + 52.dp + 8.dp + 12.dp
    } else {
        // 悬浮胶囊底栏：64dp 高。
        floatingTabBarBottomPadding() + 64.dp + 12.dp
    }
}

/** 托盘里的单个官方 App 图标入口。 */
@Composable
private fun DockAppIcon(app: IdentityApp, onOpen: () -> Unit) {
    val context = LocalContext.current
    Image(
        painter = painterResource(dockIdentityIcon(app)),
        contentDescription = "打开${app.label}身份码",
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(DockIconSize)
            .clip(RoundedCornerShape(10.dp))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                openIdentityCode(context, app)
                onOpen()
            },
    )
}

private fun dockIdentityIcon(app: IdentityApp): Int = when (app) {
    IdentityApp.TAOBAO -> R.drawable.ic_identity_taobao
    IdentityApp.PDD -> R.drawable.ic_identity_pdd
    IdentityApp.CAINIAO -> R.drawable.ic_identity_cainiao
}
