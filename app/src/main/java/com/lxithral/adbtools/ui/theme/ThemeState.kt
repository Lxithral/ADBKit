package com.lxithral.adbtools.ui.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.mutableIntStateOf
import top.yukonga.miuix.kmp.theme.ColorSchemeMode

/**
 * 外观设置的唯一状态源：深浅色，持久化 + 即时生效。
 * 底栏固定为液态玻璃形态（无开关），因此不再有底栏相关的偏好项。
 */
object ThemeState {

    private const val PREFS_NAME = "adb_prefs"

    private lateinit var themeModeState: MutableIntState

    val themeMode: Int get() = themeModeState.intValue // 0 跟随系统 1 浅色 2 深色

    private var prefs: SharedPreferences? = null

    // 旧版底栏相关键，初始化时清掉，避免残留
    private val LEGACY_BOTTOM_BAR_KEYS = listOf(
        "bottom_bar_style",
        "show_navigation_bar",
        "use_floating_navigation_bar",
        "floating_navigation_bar_style",
        "navigation_bar_mode",
        "floating_navigation_bar_position",
    )

    fun init(context: Context) {
        val p = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = p

        themeModeState = mutableIntStateOf(p.getInt("theme_mode", 0))

        if (LEGACY_BOTTOM_BAR_KEYS.any { p.contains(it) }) {
            p.edit().apply {
                LEGACY_BOTTOM_BAR_KEYS.forEach { remove(it) }
            }.apply()
        }
    }

    private fun edit(block: (SharedPreferences.Editor) -> Unit) {
        prefs?.let { p ->
            p.edit().also(block).apply()
        }
    }

    fun setThemeMode(mode: Int) {
        themeModeState.intValue = mode
        edit { it.putInt("theme_mode", mode) }
    }

    /** 主题模式 → miuix ColorSchemeMode */
    fun colorSchemeMode(): ColorSchemeMode = when (themeMode) {
        1 -> ColorSchemeMode.Light
        2 -> ColorSchemeMode.Dark
        else -> ColorSchemeMode.System
    }

    /** 深色判定：全 App 唯一收敛点 */
    @Composable
    fun isInDarkTheme(): Boolean = when (themeMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
}

/** 顶层深色判定（液态玻璃底栏等组件使用） */
@Composable
fun isInDarkTheme(): Boolean = ThemeState.isInDarkTheme()
