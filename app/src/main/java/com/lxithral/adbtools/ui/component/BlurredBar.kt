package com.lxithral.adbtools.ui.component

import androidx.compose.runtime.Composable
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 模糊开启且支持 RuntimeShader 时创建内容采样层，否则返回 null（玻璃层优雅降级为不透明） */
@Composable
fun rememberBlurBackdrop(enableBlur: Boolean): LayerBackdrop? {
    if (!enableBlur || !isRuntimeShaderSupported()) return null
    val surfaceColor = MiuixTheme.colorScheme.surface
    // 0.9.5 推荐把底色交给 backgroundColor，与内容同一次录制（onDraw 保持默认）
    return rememberLayerBackdrop(backgroundColor = surfaceColor)
}
