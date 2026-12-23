package com.dotexpc.app.ui.home

import kotlin.random.Random

/**
 * 给主页待取热力图分配格子。
 *
 * - 整张图的格子顺序由 [seed] 洗牌；同一粒种子下顺序固定，所以同一次打开应用期间
 *   已经亮起的点不会跳动；换一粒种子（下次打开应用）就是一套新的随机分布。
 * - 已经分配过且在 [keys] 里还存在的快递码保留原格子，直到它被取走 / 删除才让出格子。
 * - 新出现的快递码从洗牌顺序里取第一个空位，彼此不会重叠，也不会落到图外。
 *
 * 纯 Kotlin，不依赖 Compose，方便单独做逻辑测试。
 *
 * @param previous 上次的「快递码（小写）→ 格子下标」映射。
 * @param keys 当前待取快递码（小写），顺序为界面里的顺序。
 * @param total 热力图格子总数。
 * @return 本次的「快递码 → 格子下标」；放不下的码（超出格子数）不在返回值里。
 */
internal fun assignHeatmapCells(
    previous: Map<String, Int>,
    keys: List<String>,
    total: Int,
    seed: Long,
): Map<String, Int> {
    if (total <= 0) return emptyMap()
    val order = ArrayList<Int>(total).apply { for (cell in 0 until total) add(cell) }
    // 同一粒种子 → 同一套格子顺序；种子为每次打开应用时随机生成。
    order.shuffle(Random(seed))
    val used = HashSet<Int>()
    val result = LinkedHashMap<String, Int>()
    // 先原地保留已经亮起的点（刚取走 / 删除的码不在 keys 里，自然不会留下）。
    for (key in keys) {
        val old = previous[key] ?: continue
        if (old in 0 until total && used.add(old)) result[key] = old
    }
    // 新出现的码按洗牌顺序占第一个空位。
    var cursor = 0
    for (key in keys) {
        if (key in result) continue
        while (cursor < order.size && order[cursor] in used) cursor++
        if (cursor >= order.size) break
        val cell = order[cursor]
        used += cell
        result[key] = cell
        cursor++
    }
    return result
}
