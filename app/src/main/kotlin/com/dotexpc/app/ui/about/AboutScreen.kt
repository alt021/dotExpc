package com.dotexpc.app.ui.about

import android.os.SystemClock
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.style.TextAlign
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dotexpc.app.R
import com.dotexpc.app.ui.component.AppIcons
import com.dotexpc.app.web.openExternalLink
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassFloatingActionButton
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val RELEASES_URL = "https://github.com/alt021/dotExpc/releases"

/**
 * 关于此应用：「检查更新」使用 Miuix 自带 [GlassFloatingActionButton] 胶囊玻璃按钮，
 * 背景为动态渐变采样层，不再依赖 AndroidLiquidGlass。
 */
@Composable
fun AboutScreen(
    onClose: () -> Unit,
    onOpenDeveloper: () -> Unit,
    modifier: Modifier = Modifier,
    blurEnabled: Boolean = isRuntimeShaderSupported(),
) {
    val context = LocalContext.current
    val versionName = remember(context) {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
    }
    val backdrop = rememberLayerBackdrop()
    val colors = MiuixTheme.colorScheme
    val isDarkTheme = colors.surface.luminance() < 0.5f
    // 半透明前景（图标/应用名）采样层：关闭模糊时不启用。
    val foregroundBackdrop = if (blurEnabled) backdrop else null

    var tapCount by remember { mutableIntStateOf(0) }
    var lastTapAt by remember { mutableLongStateOf(0L) }
    val signatureInteraction = remember { MutableInteractionSource() }

    DynamicGradientBackground(
        modifier = modifier.fillMaxSize(),
        backdrop = backdrop,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // 图标：去掉原来的主色方块底板，按 c001apk 关于页的半透明前景处理
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = null,
                    modifier = Modifier
                        .size(128.dp)
                        .aboutForeground(backdrop = foregroundBackdrop, isDarkTheme = isDarkTheme),
                    colorFilter = ColorFilter.tint(colors.onBackground),
                )
                Text(
                    text = "dotExpc",
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .aboutForeground(
                            backdrop = foregroundBackdrop,
                            isDarkTheme = isDarkTheme,
                            shape = RoundedCornerShape(16.dp),
                        ),
                    color = colors.onBackground,
                    fontSize = 35.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "v$versionName",
                    modifier = Modifier
                        .padding(top = 5.dp)
                        .aboutForeground(
                            backdrop = foregroundBackdrop,
                            isDarkTheme = isDarkTheme,
                            shape = RoundedCornerShape(16.dp),
                        ),
                    color = colors.onSurfaceVariantSummary,
                    style = TextStyle(fontSize = 14.sp),
                    textAlign = TextAlign.Center,
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                GlassFloatingActionButton(
                    onClick = { openExternalLink(context, RELEASES_URL) },
                    backdrop = if (blurEnabled) backdrop else null,
                    size = 52.dp,
                    shape = GlassShape(26.dp),
                    modifier = Modifier.requiredWidth(176.dp).height(52.dp),
                ) {
                    Text(
                        text = "检查更新",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                Text(
                    text = "Produced by AmeXE2",
                    modifier = Modifier
                        .padding(top = 18.dp)
                        .clickable(
                            interactionSource = signatureInteraction,
                            indication = null,
                        ) {
                            val now = SystemClock.uptimeMillis()
                            tapCount = if (now - lastTapAt < 2000L) tapCount + 1 else 1
                            lastTapAt = now
                            if (tapCount >= 5) {
                                tapCount = 0
                                onOpenDeveloper()
                            }
                        },
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    style = TextStyle(fontSize = 16.sp),
                )
            }

            GlassIconButton(
                onClick = onClose,
                backdrop = if (blurEnabled) backdrop else null,
                inheritTopBarMaterial = false,
                fill = MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(16.dp),
            ) {
                Icon(
                    imageVector = AppIcons.Back,
                    contentDescription = "返回",
                    modifier = Modifier.size(24.dp),
                    tint = MiuixTheme.colorScheme.onBackground,
                )
            }
        }
    }
}

/**
 * c001apk 关于页同款半透明前景：对前景内容做背景纹理模糊，并用 DstIn 让内容 alpha 作为模糊遮罩，
 * 使图标 / 应用名呈现半透明玻璃质感。无模糊或系统不支持时退化为普通前景。
 */
private fun Modifier.aboutForeground(
    backdrop: LayerBackdrop?,
    isDarkTheme: Boolean,
    shape: Shape = RectangleShape,
): Modifier {
    if (backdrop == null) return this
    return textureBlur(
        backdrop = backdrop,
        shape = shape,
        blurRadius = 150f,
        colors = BlurColors(blendColors = if (isDarkTheme) LogoDark else LogoLight),
        contentBlendMode = BlendMode.DstIn,
    )
}

private val LogoLight = listOf(
    BlendColorEntry(Color(0xCC4A4A4A), BlurBlendMode.ColorBurn),
    BlendColorEntry(Color(0xFF4F4F4F), BlurBlendMode.LinearLight),
    BlendColorEntry(Color(0xFF1AF200), BlurBlendMode.Lab),
)

private val LogoDark = listOf(
    BlendColorEntry(Color(0xE6A1A1A1), BlurBlendMode.ColorDodge),
    BlendColorEntry(Color(0x4DE6E6E6), BlurBlendMode.LinearLight),
    BlendColorEntry(Color(0xFF1AF500), BlurBlendMode.Lab),
)
