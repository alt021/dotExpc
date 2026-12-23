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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.dotexpc.app.data.PickupCode
import com.dotexpc.app.data.Platform
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 热力图格子的边长、格子间距与行数（GitHub 同款的 7 行小方块）。 */
private val HeatmapCell = 16.dp
private val HeatmapGap = 6.dp
private const val HeatmapRows = 7
private val HeatmapCellRadius = 4.dp

/** 亮起的点统一只保留 30% 不透明度（按需求固定，不随主题变化）。 */
private const val HEATMAP_LIT_ALPHA = 0.3f

/** 各分类亮点的颜色：淘宝橙、拼多多红、未分类蓝。 */
private fun heatColor(platform: Platform): Color = when (platform) {
    Platform.TAOBAO -> Color(0xFFFF6D00)
    Platform.PDD -> Color(0xFFE53935)
    Platform.UNCLASSIFIED -> Color(0xFF2979FF)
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
        val platformByKey = items.associate { it.code.lowercase() to it.platform }
        // 只画仍在待取列表里的码：刚取走的码在 LaunchedEffect 清理之前也不会闪一帧别的颜色。
        val litCells = placements.entries
            .mapNotNull { (key, cell) -> platformByKey[key]?.let { cell to it } }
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
            litCells.forEach { (cellIndex, platform) ->
                if (cellIndex !in 0 until totalCells) return@forEach
                val col = cellIndex % columns
                val row = cellIndex / columns
                drawRoundRect(
                    color = heatColor(platform).copy(alpha = HEATMAP_LIT_ALPHA),
                    topLeft = Offset(col * cellPitch, row * cellPitch),
                    size = cellSize,
                    cornerRadius = corner,
                )
            }
        }
    }
}
