package com.dotexpc.app.ui.component

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * 界面里用到的 Material Design 图标。
 *
 * 品牌图标（淘宝、拼多多、菜鸟、京东、抖音）不再在这里手绘：身份码快捷入口直接使用
 * App Store 官方应用图标（见 res/drawable-nodpi/ic_identity_*.webp）。
 */
internal object AppIcons {
    // 底栏：未选中用框线、选中用填充。
    val HomeFilled = Icons.Filled.Home
    val HomeOutline = Icons.Outlined.Home
    val PickupFilled = Icons.Filled.ConfirmationNumber
    val PickupOutline = Icons.Outlined.ConfirmationNumber
    val SettingsFilled = Icons.Filled.Settings
    val SettingsOutline = Icons.Outlined.Settings

    // 设置页：每一项都提供「填充 / 框线」两套图标，跟随「应用内图标样式」设置切换。
    val ThemeFilled = Icons.Filled.DarkMode
    val ThemeOutline = Icons.Outlined.DarkMode
    val StyleFilled = Icons.Filled.Star
    val StyleOutline = Icons.Outlined.Star
    val BackgroundFilled = Icons.Filled.Image
    val BackgroundOutline = Icons.Outlined.Image
    val QuoteFilled = Icons.Filled.FormatQuote
    val QuoteOutline = Icons.Outlined.FormatQuote
    val LiquidGlassFilled = Icons.Filled.BlurOn
    val LiquidGlassOutline = Icons.Outlined.BlurOn
    // 设置页：分类模式（出库方式 / 存放地点）；取件码页的「整理」按钮也用它。
    val CategoryFilled = Icons.Filled.Category
    val CategoryOutline = Icons.Outlined.Category
    val HeatmapFilled = Icons.Filled.GridView
    val HeatmapOutline = Icons.Outlined.GridView
    // 设置页：隐藏主页
    val HideHomeFilled = Icons.Filled.VisibilityOff
    val HideHomeOutline = Icons.Outlined.VisibilityOff
    val AboutFilled = Icons.Filled.Info
    val AboutOutline = Icons.Outlined.Info
    val LicenseFilled = Icons.Filled.Description
    val LicenseOutline = Icons.Outlined.Description
    // 设置页：自动归类设置（立即读取短信）
    val SmsFilled = Icons.Filled.Sms
    val SmsOutline = Icons.Outlined.Sms

    // 各页动作图标。
    // 取件码页标题栏的「添加」：要和旁边的「整理」(Icons.Filled.Category) 视觉等大，
    // 并且图形边缘到图标容器边缘的距离一致。
    // 实测 CategoryFilled 在 24×24 画布里的几何外接框为 x∈[3.0, 22.0]、y∈[3.0, 21.5]，
    // 四边留白分别为左 3.0 / 右 2.0 / 上 3.0 / 下 2.5dp，平均留白 2.5dp。
    // 这里让加号外接框正好为 2.5..21.5（19×19dp，四边各留 2.5dp），整体大小与 Category 完全一致；
    // 笔宽取 2.6dp（Category 的笔画宽度约 2.4~2.5dp，十字相交处补偿后视觉粗细相当）。
    val Add: ImageVector = ImageVector.Builder(
        name = "AddEdge",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            val stroke = 2.6f
            val half = stroke / 2f
            val center = 12f
            val minEdge = 2.5f
            val maxEdge = 21.5f
            // 横向一笔（贯通左边缘到右边缘）。
            moveTo(minEdge, center - half)
            horizontalLineTo(maxEdge)
            verticalLineTo(center + half)
            horizontalLineTo(minEdge)
            close()
            // 竖向一笔（与横向同粗、同长度）。
            moveTo(center - half, minEdge)
            horizontalLineTo(center + half)
            verticalLineTo(maxEdge)
            horizontalLineTo(center - half)
            close()
        }
    }.build()
    val Back = Icons.AutoMirrored.Filled.ArrowBack
    val ChevronForward = Icons.Filled.ChevronRight
    val Refresh = Icons.Filled.Refresh
    val Edit = Icons.Filled.Edit
    val Undo = Icons.AutoMirrored.Filled.Undo
    val Check = Icons.Filled.Check
    val Delete = Icons.Filled.Delete
}
