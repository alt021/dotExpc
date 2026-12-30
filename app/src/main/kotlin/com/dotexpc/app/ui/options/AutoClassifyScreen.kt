package com.dotexpc.app.ui.options

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.dotexpc.app.data.AutoClassify
import com.dotexpc.app.data.AutoClassifyStore
import com.dotexpc.app.data.ClassifyMode
import com.dotexpc.app.ui.component.AppSectionTitle
import com.dotexpc.app.ui.component.HyperOsPage
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AutoClassifyScreen(
    onClose: () -> Unit,
    store: AutoClassifyStore,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val mode = store.mode
    val listState = rememberLazyListState()

    HyperOsPage(
        title = "自动归类设置",
        modifier = modifier,
        onBack = onClose,
        canScroll = { listState.canScrollForward || listState.canScrollBackward },
    ) { contentMod, padding, _ ->
        LazyColumn(
            state = listState,
            modifier = contentMod,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding(),
                bottom = 24.dp,
            ),
        ) {
            item { AppSectionTitle("配置自动归类关键词") }
            item {
                when (mode) {
                    ClassifyMode.OUTBOUND -> Hint(
                        "在下方为每个类别填写关键词，用空格分隔多个关键词。短信正文包含某个类别的任意关键词时，识别出的取件码会自动放入该类别；都没有命中的仍放入「未分类」。修改关键词后，已有取件码可在取件码页点「整理」重新分类。",
                        colors.onSurfaceVariantSummary,
                    )
                    ClassifyMode.LOCATION -> Hint(
                        "每行创建一个分类：同一行用空格分隔该分类的不同称呼，第一个词会作为分类名称显示在取件码页。短信全文只要包含某一行中的任意一个称呼，识别出的取件码就会自动归入该分类（以该行第一个词命名），都没有命中的放入「未分类」。修改后可在取件码页点「整理」重新分类已有取件码。\n示例：\n地点1 地点1-alt1 地点1-alt2\n地点2 地点2-alt1",
                        colors.onSurfaceVariantSummary,
                    )
                }
            }
            when (mode) {
                ClassifyMode.OUTBOUND -> {
                    items(AutoClassify.configurable.size, key = { AutoClassify.configurable[it].id }) { index ->
                        val platform = AutoClassify.configurable[index]
                        KeywordLabel(platform.title, colors.onSurfaceVariantSummary)
                        KeywordField(
                            value = store.textOf(platform),
                            onValueChange = { store.update(platform, it) },
                            placeholder = "如：菜鸟驿站 圆通 韵达",
                        )
                    }
                }
                ClassifyMode.LOCATION -> {
                    item {
                        KeywordLabel("地点分类（换行新建分类，空格分隔同一分类的别名）", colors.onSurfaceVariantSummary)
                        KeywordField(
                            value = store.locationKeywords,
                            onValueChange = { store.updateLocationKeywords(it) },
                            placeholder = "如：\n菜鸟驿站 驿站 东门菜鸟\n快递柜 丰巢 快递箱",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Hint(text: String, color: Color) {
    Text(
        text = text,
        style = MiuixTheme.textStyles.footnote2,
        color = color,
        modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
    )
}

@Composable
private fun KeywordLabel(text: String, color: Color) {
    Text(
        text = text,
        style = MiuixTheme.textStyles.body1,
        fontWeight = FontWeight.SemiBold,
        color = color,
        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 2.dp),
    )
}

@Composable
private fun KeywordField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 12.dp),
        label = placeholder,
        useLabelAsPlaceholder = true,
        singleLine = false,
        minLines = 6,
        maxLines = 16,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
        cornerRadius = TextFieldDefaults.CornerRadius,
    )
}
