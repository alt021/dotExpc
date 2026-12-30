package com.dotexpc.app.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dotexpc.app.R
import com.dotexpc.app.data.IdentityApp
import com.dotexpc.app.web.openIdentityCode
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val DockIconSize = 44.dp
private val DockIconSpacing = 10.dp
private val DockIconCornerRadius = 10.dp
/** 图标与托盘上下边缘之间的间隙（托盘高 54dp、图标 44dp → 每侧 5dp）。 */
private val DockTrayVerticalPadding = 5.dp
/** 左右留白：与图标上下留白等宽。 */
private val DockSidePadding = DockTrayVerticalPadding
/** 托盘圆角与图标圆角同心：外层圆角 = 图标圆角 + 图标到托盘边缘的间隙。 */
private val DockTrayCornerRadius = DockIconCornerRadius + DockTrayVerticalPadding

private fun expandedDockWidth(iconCount: Int): Dp =
    DockSidePadding * 2 + DockIconSize * iconCount + DockIconSpacing * (iconCount - 1).coerceAtLeast(0)

/**
 * 身份码展开按钮：直接使用 Miuix HyperOS 4 玻璃圆钮 [GlassIconButton]，
 * 尺寸与 [GlassNavigationBar] 胶囊等高（54dp），放在底栏的 trailingAction 槽位。
 */
/**
 * 底栏右侧身份码展开按钮：按官方 GlassNavigationBar.trailingAction 示例使用 GlassIconButton，
 * 显式传入与底栏相同的 backdrop、尺寸取 GlassNavigationBarDefaults.Height（与胶囊等高）。
 */
@Composable
fun IdentityDockButton(
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onBoundsChanged: ((Rect) -> Unit)? = null,
    miuixBackdrop: top.yukonga.miuix.kmp.blur.Backdrop? = null,
) {
    val boundsMod = if (onBoundsChanged != null) {
        Modifier.onGloballyPositioned { onBoundsChanged(it.boundsInRoot()) }
    } else {
        Modifier
    }
    GlassIconButton(
        onClick = onClick,
        backdrop = miuixBackdrop,
        // fallback 填充色与 GlassNavigationBar 无模糊时的回退色（surfaceContainer）保持一致
        fill = MiuixTheme.colorScheme.surfaceContainer,
        size = GlassNavigationBarDefaults.Height,
        modifier = modifier.then(boundsMod),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_parcel),
            contentDescription = if (expanded) "身份码快捷入口，已展开" else "身份码快捷入口，已收起",
            modifier = Modifier.size(26.dp),
        )
    }
}

@Composable
fun IdentityDockTray(
    expanded: Boolean,
    onDismiss: () -> Unit,
    appOrder: List<IdentityApp>,
    modifier: Modifier = Modifier,
    anchorBounds: Rect? = null,
) {
    if (appOrder.isEmpty()) return
    val colors = MiuixTheme.colorScheme
    val trayShape: androidx.compose.ui.graphics.Shape = remember {
        RoundedCornerShape(DockTrayCornerRadius)
    }
    val iconShape: androidx.compose.ui.graphics.Shape = remember {
        RoundedCornerShape(DockIconCornerRadius)
    }
    val trayColor = colors.surfaceContainerHighest

    var overlayBounds by remember { mutableStateOf<Rect?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { overlayBounds = it.boundsInRoot() },
    ) {
        if (expanded) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            val up = waitForUpOrCancellation()
                            if (up != null) {
                                up.consume()
                                onDismiss()
                            }
                        }
                    },
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val expandedWidth = expandedDockWidth(appOrder.size).coerceAtMost(maxWidth)
            val width by animateDpAsState(
                targetValue = if (expanded) expandedWidth else GlassNavigationBarDefaults.Height,
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                label = "identityDockWidth",
            )
            val density = LocalDensity.current
            val bounds = anchorBounds
            val overlay = overlayBounds
            val bottomInset: Dp
            val endInset: Dp
            if (bounds != null && overlay != null) {
                bottomInset = with(density) { (overlay.bottom - bounds.top).toDp() } + 12.dp
                endInset = with(density) { (overlay.right - bounds.right).toDp() }
            } else {
                val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                bottomInset = navInset + GlassNavigationBarDefaults.Height + 28.dp
                endInset = 28.dp
            }
            val progress = if (expandedWidth > GlassNavigationBarDefaults.Height) {
                ((width - GlassNavigationBarDefaults.Height) / (expandedWidth - GlassNavigationBarDefaults.Height)).coerceIn(0f, 1f)
            } else {
                if (expanded) 1f else 0f
            }
            val iconsAlpha = ((progress - 0.3f) / 0.6f).coerceIn(0f, 1f)

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(tween(durationMillis = 120)) + slideInVertically(tween(durationMillis = 220)) { it / 4 },
                exit = fadeOut(tween(durationMillis = 140)),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = endInset, bottom = bottomInset),
            ) {
                top.yukonga.miuix.kmp.basic.FloatingActionButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .width(width)
                        .height(GlassNavigationBarDefaults.Height)
                        .semantics { contentDescription = "身份码快捷入口托盘，已展开" },
                    shape = trayShape,
                    containerColor = trayColor,
                    shadowElevation = 4.dp,
                    minWidth = 0.dp,
                    minHeight = 0.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = DockSidePadding)
                            .alpha(iconsAlpha),
                        horizontalArrangement = Arrangement.spacedBy(DockIconSpacing, Alignment.Start),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        appOrder.forEach { app -> DockAppIcon(app = app, onOpen = onDismiss, iconShape = iconShape) }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockAppIcon(
    app: IdentityApp,
    onOpen: () -> Unit,
    iconShape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(DockIconCornerRadius),
) {
    val context = LocalContext.current
    Image(
        painter = painterResource(dockIdentityIcon(app)),
        contentDescription = "打开${app.label}身份码",
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(DockIconSize)
            .clip(iconShape)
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
    IdentityApp.JD -> R.drawable.ic_identity_jd
    IdentityApp.DOUYIN -> R.drawable.ic_identity_douyin
}
