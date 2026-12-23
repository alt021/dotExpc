package com.dotexpc.app.ui.options

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.remember
import com.dotexpc.app.data.AutoClassify
import com.dotexpc.app.data.AutoClassifyStore
import com.dotexpc.app.ui.component.AppSectionTitle
import com.dotexpc.app.ui.component.AppTopBar
import com.dotexpc.app.ui.theme.LocalEndfield
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 配置自动归类：为「淘宝」「拼多多」各配一个关键词输入框（较大尺寸的多行框），
 * 关键词用空格分隔；短信正文包含某个类别的任意关键词时，识别出的取件码自动归入该类别，
 * 都没命中的仍归入「未分类」。输入内容即时保存，返回即生效（下次识别短信时使用）。
 *
 * 页面沿用 Miuix 的排版与配色：分区小标题（纯文本、无底色、无副标签）+ 大输入框。
 */
@Composable
fun AutoClassifyScreen(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val store = remember(context) { AutoClassifyStore(context.applicationContext) }
    val colors = MiuixTheme.colorScheme
    val endfield = LocalEndfield.current

    Column(
        modifier = modifier
            .fillMaxSize()
            // 与选项页/开发者页同一层：浅色淡灰、深色纯黑，卡片才浮得出来；
            // 不设背景时深色主题下会直接透出下层页面（之前整页"叠"在选项页上就是这个原因）。
            .background(colors.surface),
    ) {
        AppTopBar(
            title = "配置自动归类",
            en = "AUTO CLASSIFY",
            onBack = onClose,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(top = 8.dp, bottom = 24.dp),
        ) {
            // 说明文字：用 Miuix 的小标题样式（与「外观」「短信」「关于」等分区标题一致）。
            AppSectionTitle("自动归类关键词设置")
            Text(
                text = "在下方为每个类别填写关键词，用空格分隔多个关键词。短信正文包含某个类别的任意关键词时，识别出的取件码会自动放入该类别；都没有命中的仍放入「未分类」。",
                style = MiuixTheme.textStyles.footnote2,
                color = colors.onSurfaceVariantSummary,
                modifier = Modifier.padding(start = 28.dp, end = 28.dp, bottom = 12.dp),
            )

            AutoClassify.configurable.forEach { platform ->
                // 类别名只是纯文本标签：不带副标签、不套卡片底色，直接贴在对应的大输入框上方。
                Text(
                    text = platform.title,
                    style = MiuixTheme.textStyles.body1,
                    fontWeight = FontWeight.SemiBold,
                    // 类别名用灰色字体（与分区说明文字同一色阶）。
                    color = colors.onSurfaceVariantSummary,
                    modifier = Modifier.padding(start = 28.dp, end = 28.dp, top = 4.dp, bottom = 2.dp),
                )
                TextField(
                    value = store.textOf(platform),
                    onValueChange = { store.update(platform, it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(top = 8.dp, bottom = 16.dp),
                    label = "如：菜鸟驿站 圆通 韵达",
                    // 默认文本只作为空输入时的占位提示：一旦用户输入过内容就完全隐藏，
                    // 不再缩小成浮动在输入框顶部的小标签。
                    useLabelAsPlaceholder = true,
                    // 多行长文本输入：由 minLines/maxLines 决定高度（不用 Modifier.heightIn 撑高）。
                    // Miuix 0.9.4 的 TextField 内部把内容在框内垂直居中，如果用固定最小高度把框撑高，
                    // 只有一行文字时文字会被居中、上方留出大片空白；靠 minLines 让输入区本身有 6 行高，
                    // 文字就从第一行开始排，随内容增高到 16 行，超出后在框内滚动。
                    // 回车是换行而不是提交（多行模式下由输入法插入换行）。
                    singleLine = false,
                    minLines = 6,
                    maxLines = 16,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                    cornerRadius = if (endfield) 0.dp else TextFieldDefaults.CornerRadius,
                )
            }
        }
    }
}
