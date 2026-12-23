package com.dotexpc.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.dotexpc.app.R
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text

/** 启动器图标的蓝底（res/values/colors.xml 里的 ic_launcher_background）。 */
private val PipBlue = Color(0xFF3482FF)

/**
 * 画中画（PiP）小窗里显示的内容：快捷返回。
 *
 * 启动器图标的蓝底铺满整个 PiP 窗口，中央是应用图标里的快递盒 + 「点击返回」。
 * 返回走系统 PiP 自带的全屏按钮（Android 12 起单击小窗即可看到），小窗内容本身不处理点击，
 * 也不向系统注册任何额外的动作按钮。整块内容随 PiP 窗口尺寸等比缩放。
 */
@Composable
fun PipReturnCard() {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(PipBlue),
        contentAlignment = Alignment.Center,
    ) {
        val minSide = minOf(maxWidth, maxHeight)
        val iconSize = minSide * 0.40f
        val density = LocalDensity.current
        val textSize = with(density) { (minSide * 0.13f).toSp() }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // 与启动器图标同一枚快递盒（白色，压在蓝底上）。
            Icon(
                painter = painterResource(R.drawable.ic_parcel),
                contentDescription = "dotExpc",
                tint = Color.White,
                modifier = Modifier.size(iconSize),
            )
            Spacer(Modifier.height(minSide * 0.05f))
            Text(
                text = "点击返回",
                color = Color.White,
                fontSize = textSize,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}
