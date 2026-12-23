package com.dotexpc.app.ui.component

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.rectangle
import androidx.graphics.shapes.toPath

/**
 * 连续曲率圆角矩形（squircle 风格的圆角）。
 *
 * 用 AndroidX graphics-shapes 的 RoundedPolygon 生成四角平滑过渡的外轮廓：
 * 圆角不是普通圆弧直接切到直边，而是以 smoothing 过渡，边缘曲率连续变化。
 * 形状按当前的布局尺寸实时生成，所以尺寸动画过程中每个中间帧都是平滑圆角。
 *
 * 注意：RoundedPolygon 以原点为中心生成，坐标为 [-宽/2, 宽/2] × [-高/2, 高/2]；
 * 这里必须先平移半个宽高，否则路径只会在画布右下角露出一块（曾导致入口显示成残缺的小方块）。
 */
internal class SmoothRoundedRectShape(
    private val cornerRadius: Dp,
    private val smoothing: Float = 0.6f,
) : Shape {

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val radius = with(density) { cornerRadius.toPx() }
            .coerceAtMost(size.minDimension / 2f)
        if (radius <= 0f || size.minDimension <= 0f) {
            return Outline.Rectangle(Rect(0f, 0f, size.width, size.height))
        }
        val polygon = RoundedPolygon.rectangle(
            width = size.width,
            height = size.height,
            rounding = CornerRounding(radius, smoothing),
        )
        val path = polygon.toPath()
        // 把以原点为中心的轮廓挪到 (0, 0) 左上角。
        path.offset(size.width / 2f, size.height / 2f)
        return Outline.Generic(path.asComposePath())
    }

    override fun equals(other: Any?): Boolean =
        other is SmoothRoundedRectShape && other.cornerRadius == cornerRadius && other.smoothing == smoothing

    override fun hashCode(): Int = 31 * cornerRadius.hashCode() + smoothing.hashCode()
}
