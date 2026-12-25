package com.dotexpc.app.data

/**
 * 打开官方 App 身份码后使用的「快捷返回」载体：
 * - [PIP]：沿用原来的画中画小窗（蓝底快递盒 + 系统全屏按钮返回），所有支持 PiP 的 Android 版本可用；
 * - [LIVE_NOTIFICATION]：Android 16+ 的 Live 更新（实况 / Live Updates 通知）——在状态栏胶囊、锁屏与通知栏
 *   展示一条持续进行的快捷返回通知，点胶囊 / 通知卡片 / 「返回」即可回到 dotExpc。
 */
enum class QuickReturnMode(val label: String) {
    PIP("画中画(PiP)"),
    LIVE_NOTIFICATION("Live 通知"),
}
