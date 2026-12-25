package com.dotexpc.app.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dotexpc.app.ui.theme.Ef
import com.dotexpc.app.ui.theme.EfType
import com.dotexpc.app.ui.theme.LocalEfColors
import top.yukonga.miuix.kmp.basic.Text

/**
 * 终末地底栏：白底 + 顶边细线，每格是「英文小字 + 中文」。
 * 当前项是一整块右下切角的信号黄，上面压墨色字；切换直接硬切，不做过渡动画。
 * 传入 action 时，右侧留出一格宽度放独立动作（身份码快捷入口按钮），标签区相应左移。
 *
 * [customMiddleTab]（「隐藏主页」模式重制）：样式与默认完全一致，三格变成
 * 「取件码 / 第二个自定义选项 / 选项」——中间格不画默认英文中文文字、不会被选中，
 * 由调用方把展开 / 收起托盘的按钮 [middleAction] 画在中间格上（外观自定义，本例是终末地切角方块）；
 * 右侧不再留独立动作格。取件码 / 选项两个标签照常可点击、切换到信号黄高亮格。
 */
@Composable
fun EndfieldTabBar(
    selected: AppTab,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
    customMiddleTab: Boolean = false,
    middleAction: (@Composable () -> Unit)? = null,
) {
    val c = LocalEfColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(c.panel)
            .drawBehind {
                drawLine(
                    color = c.rule,
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = Ef.hairline.toPx(),
                )
            }
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .height(52.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val tabs: List<AppTab?> = if (customMiddleTab) {
                listOf(AppTab.PICKUP, null, AppTab.OPTIONS)
            } else {
                AppTab.entries
            }
            tabs.forEach { tab ->
                if (tab == null) {
                    // 第二个自定义选项（展开 / 收起托盘的按钮）：占一格宽度、不画默认英文中文文字、
                    // 不挂 selectable 所以不会被选中 / 被拖动激活；按钮外观和点击由 middleAction 自己提供。
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 3.dp)
                            .height(52.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        middleAction?.invoke()
                    }
                    return@forEach
                }
                val current = tab == selected
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 3.dp)
                        .height(52.dp)
                        .clip(CutCornerShape(bottomEnd = Ef.cutSmall))
                        .background(if (current) c.signal else Color.Transparent)
                        // 取件码 / 选项两个真实标签照常可点击切换（隐藏主页模式下也是）。
                        .selectable(
                            selected = current,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                            onClick = { onSelect(tab) },
                        ),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = tab.en,
                        style = EfType.Eyebrow.copy(fontSize = 9.sp),
                        color = if (current) c.onSignal else c.ink2,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        style = TextStyle(
                            fontFamily = EfType.label,
                            fontSize = 14.sp,
                            fontWeight = if (current) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (current) c.onSignal else c.ink,
                    )
                }
            }
        }
        if (!customMiddleTab && action != null) {
            // 右侧动作占一格（52dp）宽，标签区让位后底栏整体左移。
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .width(52.dp)
                    .height(52.dp),
                contentAlignment = Alignment.Center,
            ) {
                action()
            }
        }
    }
}
