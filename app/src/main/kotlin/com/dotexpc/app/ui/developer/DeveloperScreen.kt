package com.dotexpc.app.ui.developer

import android.widget.Toast
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dotexpc.app.data.SmsDigestStore
import com.dotexpc.app.ui.component.AppCard
import com.dotexpc.app.ui.component.AppSectionTitle
import com.dotexpc.app.ui.component.HyperOsPage
import top.yukonga.miuix.kmp.basic.BasicComponent

/** 开发者选项：连续点击关于页署名 5 次进入。 */
@Composable
fun DeveloperScreen(
    onClose: () -> Unit,
    onReopenTerms: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    HyperOsPage(
        title = "开发者选项",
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
            item {
                AppSectionTitle("短信取件码")
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    val context = LocalContext.current
                    BasicComponent(
                        title = "清除短信 MD5 数据库",
                        summary = "清空已导入短信的 MD5 摘要，用于测试识别短信的防重复导入",
                        onClick = {
                            SmsDigestStore(context.applicationContext).clear()
                            Toast.makeText(context, "已清除短信 MD5 数据库", Toast.LENGTH_SHORT).show()
                        },
                    )
                }
            }
            item {
                AppSectionTitle("应用")
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    BasicComponent(
                        title = "重新打开使用须知",
                        onClick = onReopenTerms,
                    )
                }
            }
        }
    }
}
