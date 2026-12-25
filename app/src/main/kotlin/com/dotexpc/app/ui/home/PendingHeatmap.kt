package com.dotexpc.app.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.dotexpc.app.data.AutoClassifyStore
import com.dotexpc.app.data.PickupCode
import com.dotexpc.app.data.PickupCategory
import com.dotexpc.app.data.Platform
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 热力图格子的边长、格子间距与行数（GitHub 同款的 7 行小方块）。 */
private val HeatmapCell = 16.dp
private val HeatmapGap = 6.dp
private const val HeatmapRows = 7
private val HeatmapCellRadius = 4.dp

/** 亮起的点统一只保留 30% 不透明度（按需求固定，不随主题变化）。 */
private const val HEATMAP_LIT_ALPHA = 0.3f

/** 存放地点分类的调色板：关键词类别不是固定平台，按类别 id 稳定地分配一个颜色。 */
private val LocationHeatPalette = listOf(
    Color(0xFF00897B),
    Color(0xFFD81B60),
    Color(0xFF8E24AA),
    Color(0xFF43A047),
    Color(0xFFFB8C00),
    Color(0xFF3949AB),
    Color(0xFF6D4C41),
    Color(0xFF00ACC1),
)

/**
 * 各分类亮点的颜色：出库方式模式的分类沿用固定配色（淘宝橙、拼多多红、京东绿、抖音紫、
 * 未分类蓝）；存放地点模式的地点关键词类别按 id 稳定地取自 [LocationHeatPalette]。
 */
private fun heatColor(categoryId: String): Color = when (categoryId) {
    Platform.TAOBAO.id -> Color(0xFFFF6D00)
    Platform.PDD.id -> Color(0xFFE53935)
    Platform.JD.id -> Color(0xFF00C853)
    Platform.DOUYIN.id -> Color(0xFFAB47BC)
    PickupCategory.ID_UNCLASSIFIED -> Color(0xFF2979FF)
    else -> LocationHeatPalette[(categoryId.hashCode() and Int.MAX_VALUE) % LocationHeatPalette.size]
}

/**
 * 主页的「待取热力图」：一片 GitHub 贡献图样式的圆角小方格，横向铺满可用宽度、固定 7 行。
 *
 * 每一件未取快递点亮一个格子，颜色表示分类，透明度固定 30%；还没亮起的格子用极淡的
 * 主题前景色打底，勾勒出整张图的轮廓。点亮位置在每次打开应用时随机洗牌；同一次运行
 * 期间保持稳定（取走一件只是让对应的格子熄灭，其余格子不会跟着跳）。
 */
@Composable
internal fun PendingHeatmap(
    items: List<PickupCode>,
    /** 本次打开应用的随机种子；每次回到前台由上层换一粒新种子 → 整张图重新随机分布。 */
    seed: Long,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val dark = colors.background.luminance() < 0.5f
    // 空格子只是底纹，比亮点更淡；深浅主题共用一套前景色即可。
    val baseColor = colors.onSurface.copy(alpha = if (dark) 0.09f else 0.08f)
    // 分类模式 / 地点关键词在别处改了以后重画一次，颜色才能跟上当前分类。
    val context = LocalContext.current
    val classifyStore = remember(context) { AutoClassifyStore(context.applicationContext) }
    // 读取一次快照：它会订阅分类模式与关键词状态，改了之后本组件会重新组合、重新计算颜色。
    val locationCategories = classifyStore.snapshot().categories.map { it.id }
    @Suppress("UNUSED_VARIABLE") val colorVersion = locationCategories

    BoxWithConstraints(modifier = modifier) {
        val pitch = HeatmapCell + HeatmapGap
        val columns = (((maxWidth + HeatmapGap) / pitch).toInt()).coerceAtLeast(1)
        val totalCells = columns * HeatmapRows
        // 小写码值作为键，与数据层忽略大小写去重保持一致。
        val keys = items.map { it.code.lowercase() }
        val placements = remember(seed, columns) {
            mutableStateMapOf<String, Int>().apply {
                putAll(assignHeatmapCells(emptyMap(), keys, totalCells, seed))
            }
        }
        // 待取列表变化（新增 / 取走 / 删除 / 改分类）时增量调整，已在图上的点保持不动。
        LaunchedEffect(seed, columns, keys) {
            val target = assignHeatmapCells(placements, keys, totalCells, seed)
            placements.keys.toList().filter { it !in target }.forEach { placements.remove(it) }
            target.forEach { (key, cell) -> if (placements[key] != cell) placements[key] = cell }
        }
        val categoryByKey = items.associate { it.code.lowercase() to it.category }
        // 只画仍在待取列表里的码：刚取走的码在 LaunchedEffect 清理之前也不会闪一帧别的颜色。
        val litCells = placements.entries
            .mapNotNull { (key, cell) -> categoryByKey[key]?.let { cell to it } }
            .toMap()

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(HeatmapCell * HeatmapRows + HeatmapGap * (HeatmapRows - 1)),
        ) {
            val cell = HeatmapCell.toPx()
            val gap = HeatmapGap.toPx()
            val cellPitch = cell + gap
            val corner = CornerRadius(HeatmapCellRadius.toPx())
            val cellSize = Size(cell, cell)

            // 先画整张图的底纹（未点亮）。
            for (index in 0 until totalCells) {
                val col = index % columns
                val row = index / columns
                drawRoundRect(
                    color = baseColor,
                    topLeft = Offset(col * cellPitch, row * cellPitch),
                    size = cellSize,
                    cornerRadius = corner,
                )
            }
            // 再把有未取快递的格子点亮：颜色区分平台，统一 30% 不透明度。
            litCells.forEach { (cellIndex, categoryId) ->
                if (cellIndex !in 0 until totalCells) return@forEach
                val col = cellIndex % columns
                val row = cellIndex / columns
                drawRoundRect(
                    color = heatColor(categoryId).copy(alpha = HEATMAP_LIT_ALPHA),
                    topLeft = Offset(col * cellPitch, row * cellPitch),
                    size = cellSize,
                    cornerRadius = corner,
                )
            }
        }
    }
}
