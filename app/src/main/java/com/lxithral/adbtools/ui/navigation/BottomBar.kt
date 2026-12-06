package com.lxithral.adbtools.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.HomeScreen
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.symbol.toImageVector
import kotlinx.coroutines.launch

private data class BottomBarItem(val label: String, val icon: ImageVector)

// 0.9.5 起图标模块为 miuix-icons-symbol（可变字重）。这里用 toImageVector() 在当前字重下落成静态矢量。
private val bottomBarItems = listOf(
    BottomBarItem("主页", MiuixIcons.Symbol.HomeScreen.toImageVector()),
    BottomBarItem("设置", MiuixIcons.Symbol.Settings.toImageVector()),
)

private val glassNavigationItems = bottomBarItems.map {
    GlassNavigationItem(icon = it.icon, label = it.label)
}

/** 玻璃底栏每项的目标宽度，用于把胶囊收紧到内容尺度 */
private val GLASS_NAVIGATION_ITEM_WIDTH = 80.dp

/**
 * 底栏：固定为液态玻璃形态，无开关、无标准栏兜底。
 * 官方 example 的玻璃底栏是 fillMaxWidth + 24dp 边距（5 个 tab 时每项约 73dp），
 * 本项目只有 2 个 tab，全宽会把两项拉成半屏，因此按每项 80dp 收紧并居中。
 * 模糊采样自内容层唯一的 layerBackdrop，不支持 RuntimeShader 时自动退化为不透明。
 */
@Composable
fun BottomBarSlot(
    backdrop: LayerBackdrop?,
    pagerState: PagerState,
) {
    val scope = rememberCoroutineScope()
    val blurActive = backdrop != null && isRuntimeShaderSupported()

    // 选中项本地先行、pager 跟随：GlassNavigationBar 的按下态和高亮共用同一个指示器，
    // 若只读 pagerState.currentPage，松手瞬间会先弹回旧项、再滑向新项（抽搐一下）。
    // 点击时立刻改 selectedIndex，pager 的滚动结果只用于纠正（手势滑动、动画被打断）。
    var selectedIndex by remember { mutableIntStateOf(pagerState.currentPage) }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { selectedIndex = it }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        GlassNavigationBar(
            items = glassNavigationItems,
            selectedIndex = selectedIndex,
            onSelect = { index ->
                selectedIndex = index
                scope.launch { pagerState.animateScrollToPage(index) }
            },
            backdrop = if (blurActive) backdrop else null,
            modifier = Modifier.widthIn(
                max = GLASS_NAVIGATION_ITEM_WIDTH * glassNavigationItems.size,
            ),
        )
    }
}
