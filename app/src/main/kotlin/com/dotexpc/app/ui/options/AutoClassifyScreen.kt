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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.dotexpc.app.data.AutoClassify
import com.dotexpc.app.data.AutoClassifyStore
import com.dotexpc.app.data.ClassifyMode
import com.dotexpc.app.ui.component.AppSectionTitle
import com.dotexpc.app.ui.component.AppTopBar
import com.dotexpc.app.ui.theme.LocalEndfield
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 归类：关键词的配置页，内容跟随「分类模式」当前的选择变化。
 *
 * - 出库方式分类：为淘宝、拼多多、京东、抖音各配一个关键词输入框（多行框）；短信正文包含某个
 *   平台的任意关键词时，识别出的取件码自动归入该平台，都没命中的归入「未分类」。
 * - 存放地点分类：只有一个多行输入框，**换行创建新分类**，每行内**空格分隔同一个分类的不同称呼**
 *   （别名），**每行第一个词作为该分类的显示名称**。例如输入「地点1 地点1-alt1」另起一行写
 *   「地点2」，App 中显示「地点1」「地点2」两个分类；短信全文包含「地点1-alt1」的取件码也会
 *   被归入「地点1」。都没命中的归入「未分类」。
 *
 * 两套关键词各自保存，切换模式不会改写另一套内容。输入内容即时保存，返回即生效。
 * 页面沿用 Miuix 的排版与配色：分区小标题（纯文本、无底色、无副标签）+ 大输入框。
 */
@Composable
fun AutoClassifyScreen(
    onClose: () -> Unit,
    /** 与设置页 / 取件码页共用的归类配置（分类模式、两套关键词）。 */
    store: AutoClassifyStore,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val endfield = LocalEndfield.current
    val mode = store.mode

    Column(
        modifier = modifier
            .fillMaxSize()
            // 与选项页/开发者页同一层：浅色淡灰、深色纯黑，卡片才浮得出来；
            // 不设背景时深色主题下会直接透出下层页面（之前整页"叠"在选项页上就是这个原因）。
            .background(colors.surface),
    ) {
        AppTopBar(
            title = "自动归类设置",
            en = if (mode == ClassifyMode.OUTBOUND) "CLASSIFY BY OUTBOUND" else "CLASSIFY BY LOCATION",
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
            when (mode) {
                ClassifyMode.OUTBOUND -> {
                    AppSectionTitle("配置自动归类关键词")
                    Hint(
                        "在下方为每个类别填写关键词，用空格分隔多个关键词。短信正文包含某个类别的任意关键词时，识别出的取件码会自动放入该类别；都没有命中的仍放入「未分类」。修改关键词后，已有取件码可在取件码页点「整理」重新分类。",
                        colors.onSurfaceVariantSummary,
                    )
                    AutoClassify.configurable.forEach { platform ->
                        // 类别名只是纯文本标签：不带副标签、不套卡片底色，直接贴在对应的大输入框上方。
                        KeywordLabel(platform.title, colors.onSurfaceVariantSummary)
                        KeywordField(
                            value = store.textOf(platform),
                            onValueChange = { store.update(platform, it) },
                            placeholder = "如：菜鸟驿站 圆通 韵达",
                            endfield = endfield,
                        )
                    }
                }

                ClassifyMode.LOCATION -> {
                    AppSectionTitle("配置自动归类关键词")
                    Hint(
                        "每行创建一个分类：同一行用空格分隔该分类的不同称呼，第一个词会作为分类名称显示在取件码页。短信全文只要包含某一行中的任意一个称呼，识别出的取件码就会自动归入该分类（以该行第一个词命名），都没有命中的放入「未分类」。修改后可在取件码页点「整理」重新分类已有取件码。\n示例：\n地点1 地点1-alt1 地点1-alt2\n地点2 地点2-alt1",
                        colors.onSurfaceVariantSummary,
                    )
                    KeywordLabel("地点分类（换行新建分类，空格分隔同一分类的别名）", colors.onSurfaceVariantSummary)
                    KeywordField(
                        value = store.locationKeywords,
                        onValueChange = { store.updateLocationKeywords(it) },
                        placeholder = "如：\n菜鸟驿站 驿站 东门菜鸟\n快递柜 丰巢 快递箱",
                        endfield = endfield,
                    )
                }
            }
        }
    }
}

/** 顶部小字说明：与设置页的分区说明同一色阶，左右 28dp 对齐。 */
@Composable
private fun Hint(text: String, color: androidx.compose.ui.graphics.Color) {
    Text(
        text = text,
        style = MiuixTheme.textStyles.footnote2,
        color = color,
        modifier = Modifier.padding(start = 28.dp, end = 28.dp, bottom = 12.dp),
    )
}

/** 关键词的纯文本标签（灰色、加粗），不带副标签、不套卡片底色。 */
@Composable
private fun KeywordLabel(text: String, color: androidx.compose.ui.graphics.Color) {
    Text(
        text = text,
        style = MiuixTheme.textStyles.body1,
        fontWeight = FontWeight.SemiBold,
        color = color,
        modifier = Modifier.padding(start = 28.dp, end = 28.dp, top = 4.dp, bottom = 2.dp),
    )
}

/**
 * 关键词多行输入框：Miuix 默认圆角/底色/聚焦描边（终末地皮肤下为切角）。
 * - 默认文本只在空输入时作占位提示，输入过内容后完全隐藏（useLabelAsPlaceholder）。
 * - 高度由 minLines/maxLines 决定（不用 Modifier.heightIn 撑高）：Miuix 0.9.4 的 TextField 会把
 *   内容在框内垂直居中，用固定最小高度撑高会让单行文字上方空出一大片。
 */
@Composable
private fun KeywordField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    endfield: Boolean,
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 16.dp),
        label = placeholder,
        useLabelAsPlaceholder = true,
        singleLine = false,
        minLines = 6,
        maxLines = 16,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
        cornerRadius = if (endfield) 0.dp else TextFieldDefaults.CornerRadius,
    )
}
