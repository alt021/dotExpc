package com.dotexpc.app.data

/**
 * 取件码分类模式：
 * - [OUTBOUND]：按出库方式分类（平台固定类别：淘宝 / 拼多多 / 京东 / 抖音）。
 * - [LOCATION]：按存放地点分类（每个用户配置的地点关键词是一个类别）。
 */
enum class ClassifyMode(val label: String) {
    OUTBOUND("按出库方式分类"),
    LOCATION("按存放地点分类"),
}
