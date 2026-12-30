package com.dotexpc.app.ui.about

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dotexpc.app.ui.component.AppCard
import com.dotexpc.app.ui.component.AppIcons
import com.dotexpc.app.ui.component.AppSectionTitle
import com.dotexpc.app.ui.component.HyperOsPage
import com.dotexpc.app.web.openExternalLink
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val PROJECT_URL = "https://github.com/alt021/dotExpc"
private const val APACHE_LICENSE_URL = "https://www.apache.org/licenses/LICENSE-2.0"

@Composable
fun LicensesScreen(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    HyperOsPage(
        title = "开放源代码许可",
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
                AppSectionTitle("当前项目")
                AppCard(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                    LicenseRow(title = "dotExpc", summary = "github.com/alt021/dotExpc", url = PROJECT_URL)
                    LicenseRow(title = "License", summary = "Apache License 2.0", url = APACHE_LICENSE_URL)
                }
            }
            item {
                AppSectionTitle("开源组件")
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    LicenseRow("AndroidX · Jetpack Compose", url = "https://github.com/androidx/androidx")
                    LicenseRow("AndroidX Graphics · Shapes", url = "https://github.com/androidx/androidx")
                    LicenseRow("Kotlin", url = "https://github.com/JetBrains/kotlin")
                    LicenseRow("kotlinx.coroutines", url = "https://github.com/Kotlin/kotlinx.coroutines")
                    LicenseRow("Miuix", url = "https://github.com/compose-miuix-ui/miuix")
                }
            }
        }
    }
}

@Composable
private fun LicenseRow(
    title: String,
    url: String,
    summary: String = "Apache License 2.0",
) {
    val context = LocalContext.current
    BasicComponent(
        title = title,
        summary = summary,
        onClick = { openExternalLink(context, url) },
        endActions = {
            Icon(
                imageVector = AppIcons.ChevronForward,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.size(16.dp),
            )
        },
    )
}
