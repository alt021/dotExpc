package com.dotexpc.app.ui.component

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

enum class AppTab { HOME, PICKUP, OPTIONS }

enum class AppButtonKind { Default, Primary, Danger }

@Composable
fun AppButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    kind: AppButtonKind = AppButtonKind.Default,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = when (kind) {
            AppButtonKind.Default -> ButtonDefaults.buttonColors()
            AppButtonKind.Primary -> ButtonDefaults.buttonColorsPrimary()
            AppButtonKind.Danger -> ButtonDefaults.buttonColors(
                color = MiuixTheme.colorScheme.error,
                contentColor = MiuixTheme.colorScheme.onError,
            )
        },
    ) {
        Text(label)
    }
}

@Composable
fun AppTextButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    kind: AppButtonKind = AppButtonKind.Default,
    minWidth: Dp = ButtonDefaults.MinWidth,
    minHeight: Dp = ButtonDefaults.MinHeight,
    cornerRadius: Dp = ButtonDefaults.CornerRadius,
    insideMargin: PaddingValues = ButtonDefaults.InsideMargin,
    textStyle: TextStyle? = null,
) {
    val scheme = MiuixTheme.colorScheme
    TextButton(
        text = label,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        cornerRadius = cornerRadius,
        minWidth = minWidth,
        minHeight = minHeight,
        insideMargin = insideMargin,
        colors = when (kind) {
            AppButtonKind.Default -> ButtonDefaults.textButtonColors()
            AppButtonKind.Primary -> ButtonDefaults.textButtonColorsPrimary()
            AppButtonKind.Danger -> ButtonDefaults.textButtonColors(
                color = scheme.error,
                textColor = scheme.onError,
            )
        },
        textStyle = textStyle,
    )
}

@Composable
fun AppSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Switch(
        checked = checked,
        onCheckedChange = { onCheckedChange(it) },
        modifier = modifier,
        enabled = enabled,
    )
}

@Composable
fun AppCheckbox(
    state: ToggleableState,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Checkbox(
        state = state,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
    )
}

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp = CardDefaults.CornerRadius,
    insideMargin: PaddingValues = CardDefaults.InsideMargin,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (onClick == null) {
        Card(
            modifier = modifier,
            cornerRadius = cornerRadius,
            insideMargin = insideMargin,
            content = content,
        )
    } else {
        Card(
            onClick = onClick,
            modifier = modifier,
            cornerRadius = cornerRadius,
            insideMargin = insideMargin,
            content = content,
        )
    }
}

@Composable
fun AppSectionTitle(text: String) {
    SmallTitle(text)
}

/** 顶栏内的玻璃胶囊图标按钮：在 GlassTopAppBar 的 actions 槽中使用。 */
@Composable
fun AppBarIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector = AppIcons.Refresh,
    contentDescription: String? = null,
) {
    GlassIconButton(onClick = onClick, modifier = modifier) {
        Icon(imageVector = icon, contentDescription = contentDescription)
    }
}

/**
 * HyperOS 4 顶栏：直接封装 Miuix [GlassTopAppBar]（自带顶部渐进模糊带与大标题→居中小标题折叠动画）。
 */
@Composable
fun AppTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    en: String = "",
    subtitle: String = "",
    scrollBehavior: ScrollBehavior? = null,
    backdrop: Backdrop? = null,
    progressiveBlur: Boolean = true,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val canBlur = progressiveBlur && backdrop != null && isRuntimeShaderSupported()
    // 关闭模糊时顶栏回退为「渐变阴影」：不传 backdrop（不采样、不做玻璃材质），
    // bandBrush 使用 Miuix 官方默认的 surface 色自顶向下渐隐阴影（GlassTopAppBarDefaults.bandBrush），
    // 标题文字颜色继续由 MiuixTheme.colorScheme.onSurface 自动适配深浅色，位于渐变之上可读。
    val fallbackBandBrush = if (!canBlur) {
        MiuixTheme.colorScheme.surface.let { surface ->
            remember(surface) { GlassTopAppBarDefaults.bandBrush(surface) }
        }
    } else null
    // 官方 TopAppBar.kt 判据：居中小标题在 collapsedFraction * 3f >= 1f 时显示。
    // 将 isContentScrolled 绑定到同一状态：展开大标题时按钮玻璃底板和圆形描边隐藏；
    // 折叠为居中小标题时，GlassTopAppBar 内部的 topBarButtonFloat 弹簧动画平滑显示玻璃材质与描边。
    val isCompactTitle by androidx.compose.runtime.remember(scrollBehavior) {
        androidx.compose.runtime.derivedStateOf {
            val s = scrollBehavior?.state ?: return@derivedStateOf true
            if (s.heightOffsetLimit == 0f) s.contentOffset < -1f else s.collapsedFraction * 3f >= 1f
        }
    }
    GlassTopAppBar(
        title = title,
        isContentScrolled = isCompactTitle,
        modifier = Modifier,
        largeTitle = title,
        subtitle = subtitle,
        expandable = true,
        progressiveBlur = canBlur,
        backdrop = if (canBlur) backdrop else null,
        bandBrush = fallbackBandBrush ?: GlassTopAppBarDefaults.bandBrush(MiuixTheme.colorScheme.surface),
        scrollBehavior = scrollBehavior,
        navigationIcon = if (onBack != null) {
            {
                GlassIconButton(onClick = onBack) {
                    Icon(
                        imageVector = AppIcons.Back,
                        contentDescription = "返回",
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        } else {
            {}
        },
        actions = actions,
    )
}

@Composable
fun AppDialog(
    show: Boolean,
    title: String? = null,
    summary: String? = null,
    onDismissRequest: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    OverlayDialog(
        show = show,
        title = title,
        summary = summary,
        onDismissRequest = onDismissRequest,
        content = content,
    )
}

@Composable
fun AppBottomSheet(
    show: Boolean,
    title: String? = null,
    onDismissRequest: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    OverlayBottomSheet(
        show = show,
        title = title,
        onDismissRequest = onDismissRequest,
        content = content,
    )
}

fun Modifier.appScrollBehavior(scrollBehavior: ScrollBehavior?): Modifier =
    if (scrollBehavior != null) {
        nestedScroll(scrollBehavior.nestedScrollConnection)
    } else {
        this
    }
