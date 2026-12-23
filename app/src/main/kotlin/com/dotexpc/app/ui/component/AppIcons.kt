package com.dotexpc.app.ui.component

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star

/**
 * 界面里用到的 Material Design 图标。
 *
 * 品牌图标（淘宝、拼多多、菜鸟）不再在这里手绘：身份码快捷入口直接使用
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

    // 设置页：主题、液态玻璃、开源许可等不随图标样式变化。
    val Theme = Icons.Outlined.DarkMode
    val StyleFilled = Icons.Filled.Star
    val StyleOutline = Icons.Outlined.Star
    val BackgroundFilled = Icons.Filled.Image
    val BackgroundOutline = Icons.Outlined.Image
    val QuoteFilled = Icons.Filled.FormatQuote
    val QuoteOutline = Icons.Outlined.FormatQuote
    val LiquidGlass = Icons.Filled.BlurOn
    val Heatmap = Icons.Filled.GridView
    val AboutFilled = Icons.Filled.Info
    val AboutOutline = Icons.Outlined.Info
    val License = Icons.Outlined.Description
    // 设置页：短信识别权限 / 立即读取短信
    val Sms = Icons.Filled.Sms

    // 各页动作图标。
    val Add = Icons.Filled.Add
    val Back = Icons.AutoMirrored.Filled.ArrowBack
    val ChevronForward = Icons.Filled.ChevronRight
    val Refresh = Icons.Filled.Refresh
    val Edit = Icons.Filled.Edit
    val Undo = Icons.AutoMirrored.Filled.Undo
    val Check = Icons.Filled.Check
    val Delete = Icons.Filled.Delete
}
