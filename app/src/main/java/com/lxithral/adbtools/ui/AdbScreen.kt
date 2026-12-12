package com.lxithral.adbtools.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.lxithral.adbtools.R
import com.lxithral.adbtools.logic.FixedAdbPort
import com.lxithral.adbtools.ui.component.rememberBlurBackdrop
import com.lxithral.adbtools.ui.navigation.BottomBarSlot
import com.lxithral.adbtools.ui.theme.ThemeState
import kotlinx.coroutines.delay

import top.yukonga.miuix.kmp.basic.*
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.preference.*
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@Composable
fun AdbScreen(viewModel: AdbViewModel) {
    val pagerState = rememberPagerState(pageCount = { 2 })
    val topAppBarState = rememberTopAppBarState()
    val scrollBehavior = MiuixScrollBehavior(topAppBarState)

    // 单一采样层（对齐官方 example AppContent）：整页内容 Box 挂 layerBackdrop，
    // 顶栏/底栏/弹窗/下拉全部从这一层采样；不支持 RuntimeShader 时为 null，自动退化为不透明。
    val backdrop = rememberBlurBackdrop(enableBlur = true)

    Scaffold(
        topBar = {
            // 玻璃顶栏：背景带、折叠标题、按钮材质都由组件内部处理，采样源仍是内容 Box 的 backdrop；
            // 不支持 RuntimeShader 时组件自动退化为不透明填充。
            GlassTopAppBar(
                title = if (pagerState.currentPage == 0) "ADBKit" else "设置",
                backdrop = backdrop,
                scrollBehavior = scrollBehavior,
                progressiveBlur = true,
            )
        },
        bottomBar = {
            BottomBarSlot(
                backdrop = backdrop,
                pagerState = pagerState,
            )
        },
        contentWindowInsets = WindowInsets.navigationBars
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 1
            ) { page ->
                when (page) {
                    0 -> HomeContent(viewModel, padding, scrollBehavior, backdrop)
                    1 -> SettingsContent(padding, scrollBehavior, backdrop)
                }
            }
        }
    }
}

@Composable
fun HomeContent(
    viewModel: AdbViewModel,
    padding: PaddingValues,
    scrollBehavior: ScrollBehavior,
    backdrop: Backdrop?,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .overScrollVertical()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentPadding = PaddingValues(
            top = padding.calculateTopPadding(),
            bottom = padding.calculateBottomPadding() + 16.dp
        )
    ) {
        item {
            StatusCardSection(viewModel)
        }

        item {
            SmallTitle(text = "开发者控制")
            Card(
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                SwitchPreference(
                    title = "开发者选项",
                    summary = if (viewModel.developerOptionsEnabled) "已开启" else "已关闭",
                    checked = viewModel.developerOptionsEnabled,
                    onCheckedChange = { viewModel.toggleDeveloperOptions(it) },
                    startAction = {
                        Icon(
                            painter = painterResource(R.drawable.tile_ic_developer_options),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = MiuixTheme.colorScheme.onSurface
                        )
                    }
                )
                AnimatedVisibility(
                    visible = viewModel.developerOptionsEnabled,
                    enter = expandVertically(expandFrom = Alignment.Top),
                    exit = shrinkVertically(shrinkTowards = Alignment.Top)
                ) {
                    Column {
                        SwitchPreference(
                            title = "USB 调试",
                            summary = if (viewModel.usbAdbEnabled) "已开启" else "已关闭",
                            checked = viewModel.usbAdbEnabled,
                            onCheckedChange = { viewModel.toggleUsbDebugging(it) },
                            startAction = {
                                Icon(
                                    painter = painterResource(R.drawable.tile_ic_usb_debugging),
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp),
                                    tint = MiuixTheme.colorScheme.onSurface
                                )
                            }
                        )
                        SwitchPreference(
                            title = "USB 安装",
                            summary = if (viewModel.usbInstallEnabled) "已开启" else "已关闭",
                            checked = viewModel.usbInstallEnabled,
                            onCheckedChange = { viewModel.toggleUsbInstall(it) },
                            startAction = {
                                Icon(
                                    painter = painterResource(R.drawable.tile_ic_usb_install),
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp),
                                    tint = MiuixTheme.colorScheme.onSurface
                                )
                            }
                        )
                        SwitchPreference(
                            title = "USB 调试(安全设置)",
                            summary = if (viewModel.usbSecurityEnabled) "已开启" else "已关闭",
                            checked = viewModel.usbSecurityEnabled,
                            onCheckedChange = { viewModel.toggleUsbSecurity(it) },
                            startAction = {
                                Icon(
                                    painter = painterResource(R.drawable.tile_ic_usb_security),
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp),
                                    tint = MiuixTheme.colorScheme.onSurface
                                )
                            }
                        )
                    }
                }
            }
        }

        item {
            SmallTitle(text = "无线调试")
            var showPortDialog by remember { mutableStateOf(false) }
            val portState = remember { TextFieldState() }
            Card(
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                val ipValid = isIpv4(viewModel.ipAddress)
                SwitchPreference(
                    title = "无线调试",
                    summary = when {
                        !viewModel.developerOptionsEnabled -> "请先开启开发者选项"
                        viewModel.wirelessAdbEnabled && ipValid && viewModel.port.isNotEmpty() ->
                            "已开启 (${viewModel.ipAddress}:${viewModel.port})"
                        viewModel.wirelessAdbEnabled -> "已开启"
                        else -> "已关闭"
                    },
                    checked = viewModel.wirelessAdbEnabled,
                    enabled = viewModel.developerOptionsEnabled,
                    onCheckedChange = { viewModel.toggleWirelessAdb(it) },
                    startAction = {
                        Icon(
                            painter = painterResource(R.drawable.tile_ic_wireless_debugging),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = MiuixTheme.colorScheme.onSurface
                        )
                    }
                )
                AnimatedVisibility(
                    visible = viewModel.wirelessAdbEnabled,
                    enter = expandVertically(expandFrom = Alignment.Top),
                    exit = shrinkVertically(shrinkTowards = Alignment.Top)
                ) {
                    // 端口由 adbd 稍后写入；拿不到时绝不显示悬空的"IP:"
                    val addressText = when {
                        !isIpv4(viewModel.ipAddress) -> "未连接 Wi-Fi"
                        viewModel.port.isEmpty() -> "端口获取中…"
                        else -> "连接地址：${viewModel.ipAddress}:${viewModel.port}"
                    }
                    Text(
                        text = addressText,
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
                SwitchPreference(
                    title = "固定端口",
                    summary = when {
                        !viewModel.developerOptionsEnabled -> "请先开启开发者选项"
                        viewModel.fixedPortEnabled && isIpv4(viewModel.ipAddress) ->
                            "已开启 (${viewModel.ipAddress}:${viewModel.fixedPortValue})"
                        viewModel.fixedPortEnabled -> "已开启 (端口 ${viewModel.fixedPortValue})"
                        else -> "已关闭"
                    },
                    checked = viewModel.fixedPortEnabled,
                    enabled = viewModel.developerOptionsEnabled,
                    onCheckedChange = { viewModel.toggleFixedPort(it) },
                    startAction = {
                        Icon(
                            painter = painterResource(R.drawable.tile_ic_wireless_debugging),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = MiuixTheme.colorScheme.onSurface
                        )
                    }
                )
                AnimatedVisibility(
                    visible = viewModel.fixedPortEnabled,
                    enter = expandVertically(expandFrom = Alignment.Top),
                    exit = shrinkVertically(shrinkTowards = Alignment.Top)
                ) {
                    // 固定的是经典 ADB 直连端口；无线调试(TLS)的随机端口与此并行，不受影响
                    val fixedText = when {
                        !isIpv4(viewModel.ipAddress) -> "未连接 Wi-Fi"
                        else -> "直连地址：${viewModel.ipAddress}:${viewModel.fixedPortValue}（无线调试仍用随机端口）"
                    }
                    Text(
                        text = fixedText,
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
                ArrowPreference(
                    title = "自定义端口",
                    summary = "当前端口：${viewModel.fixedPortValue}（范围 1024-65535）",
                    onClick = {
                        // 用 TextFieldState 才能控制光标：填入当前端口并把光标放到末尾（否则光标停在最前面）
                        portState.setTextAndPlaceCursorAtEnd(viewModel.fixedPortValue.toString())
                        showPortDialog = true
                    },
                )
            }
            GlassDialog(
                title = "自定义端口",
                summary = "范围 1024-65535；固定端口开启时保存会立即重启 adbd 生效",
                show = showPortDialog,
                onDismissRequest = { showPortDialog = false },
                backdrop = backdrop,
            ) {
                var errorText by remember { mutableStateOf<String?>(null) }
                val portFocusRequester = remember { FocusRequester() }
                val keyboardController = LocalSoftwareKeyboardController.current

                // 改动内容后清掉上一次的校验提示
                LaunchedEffect(portState.text.toString()) { errorText = null }

                // 弹窗打开后自动聚焦端口输入框并拉起数字键盘（等入场动画与窗口焦点就绪再抬 IME，否则可能被丢弃）
                LaunchedEffect(showPortDialog) {
                    if (!showPortDialog) return@LaunchedEffect
                    delay(220)
                    portFocusRequester.requestFocus()
                    delay(80)
                    keyboardController?.show()
                }

                GlassTextField(
                    state = portState,
                    inputTransformation = PortInputTransformation,
                    label = "端口号",
                    useLabelAsPlaceholder = true,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(portFocusRequester)
                        .padding(bottom = 16.dp),
                )
                errorText?.let { msg ->
                    Text(
                        text = msg,
                        style = MiuixTheme.textStyles.body2,
                        color = Color.Red,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassDialogButton(
                        onClick = { showPortDialog = false },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("取消", style = MiuixTheme.textStyles.button)
                    }
                    GlassDialogButton(
                        onClick = {
                            val port = portState.text.toString().toIntOrNull()
                            if (port == null || !FixedAdbPort.isValidPort(port)) {
                                errorText = "端口无效，范围 1024-65535"
                            } else {
                                viewModel.applyFixedPort(port)
                                showPortDialog = false
                            }
                        },
                        role = GlassDialogButtonRole.Primary,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("确认", style = MiuixTheme.textStyles.button)
                    }
                }
            }
        }

        item {
            SmallTitle(text = "快捷入口")
            val context = LocalContext.current
            Card(
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                ArrowPreference(
                    title = "开发者模式",
                    summary = "跳转开发者选项并定位无线调试",
                    startAction = {
                        Icon(
                            painter = painterResource(R.drawable.tile_ic_developer_options),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = MiuixTheme.colorScheme.onSurface
                        )
                    },
                    onClick = {
                        // 与系统设置「搜索无线调试 → 点击结果」同款高亮机制：
                        // 开发者选项里无线调试条目的 key（AOSP ToggleAdbWirelessPreferenceController，
                        // Shizuku 同款写法），hyperOS/AOSP 均定位到此条目并高亮闪烁
                        // EXTRA_FRAGMENT_ARG_KEY 是 hidden 常量，用字面量 ":settings:fragment_args_key"
                        context.startActivity(
                            Intent(android.provider.Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
                                putExtra(":settings:fragment_args_key", "toggle_adb_wireless")
                            }
                        )
                    }
                )
            }
        }
    }
}

@Composable
fun SettingsContent(
    padding: PaddingValues,
    scrollBehavior: ScrollBehavior,
    backdrop: Backdrop?,
) {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .overScrollVertical()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentPadding = PaddingValues(
            top = padding.calculateTopPadding(),
            bottom = padding.calculateBottomPadding() + 16.dp
        )
    ) {
        item {
            SmallTitle(text = "外观")
            Card(modifier = Modifier.padding(horizontal = 12.dp)) {
                GlassDropdownPreference(
                    title = "主题",
                    items = listOf("跟随系统", "浅色", "深色"),
                    selectedIndex = ThemeState.themeMode,
                    onSelectedIndexChange = { ThemeState.setThemeMode(it) },
                    backdrop = backdrop,
                )
            }
        }
        item {
            SmallTitle(text = "关于")
            Card(modifier = Modifier.padding(horizontal = 12.dp)) {
                ArrowPreference(
                    title = "关于本项目",
                    summary = "一个简洁的 ADB 调试工具",
                    onClick = {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Lxithral/ADBKit")))
                    }
                )
                ArrowPreference(
                    title = "开发者",
                    summary = "L'xithral",
                    startAction = {
                        Image(
                            painter = painterResource(R.drawable.avatar),
                            contentDescription = "开发者头像",
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    },
                    onClick = {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Lxithral")))
                    }
                )
            }
        }
    }
}

private fun isIpv4(value: String): Boolean =
    value.matches(Regex("""^(\d{1,3}\.){3}\d{1,3}$"""))

@Composable
private fun StatusCardSection(viewModel: AdbViewModel) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RootStatusCard(
            granted = viewModel.rootGranted,
            modifier = Modifier
                .weight(1f)
                .aspectRatio(1f)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .aspectRatio(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DebugStatCard(
                title = "USB 调试状态",
                status = if (viewModel.usbAdbEnabled) "已开启" else "已关闭",
                modifier = Modifier.weight(1f)
            )
            DebugStatCard(
                title = "无线调试",
                status = if (viewModel.wirelessAdbEnabled) "已开启" else "已关闭",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun RootStatusCard(granted: Boolean, modifier: Modifier = Modifier) {
    val statusColor = if (granted) Color(0xFF36D167) else Color(0xFFFF5A52)
    val statusBackground = if (granted) Color(0xFFDFFAE4) else Color(0xFFFFE5E3)

    val textPrimaryColor = Color(0xFF2F3A32)
    val textSecondaryColor = if (granted) Color(0xFF2F3A32).copy(alpha = 0.78f) else Color(0xFFFF5A52)

    Card(
        modifier = modifier,
        colors = CardDefaults.defaultColors(color = statusBackground),
        pressFeedbackType = PressFeedbackType.Tilt,
        onClick = { /* Feedback only */ }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(x = 20.dp, y = 20.dp),
                contentAlignment = Alignment.BottomEnd
            ) {
                Icon(
                    modifier = Modifier.size(136.dp),
                    painter = painterResource(R.drawable.ic_android),
                    contentDescription = null,
                    tint = statusColor.copy(alpha = 0.35f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.Top,
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = "Root 权限",
                    style = MiuixTheme.textStyles.title3,
                    color = textPrimaryColor,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (granted) "已获取" else "未获取",
                    style = MiuixTheme.textStyles.body2,
                    color = textSecondaryColor,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun DebugStatCard(title: String, status: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        pressFeedbackType = PressFeedbackType.Tilt,
        onClick = { /* Feedback only */ }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
            Text(
                text = status,
                style = MiuixTheme.textStyles.title3,
                color = MiuixTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

/** 端口输入过滤：只接受 5 位以内的纯数字，越界或含非数字的编辑整体回退 */
private val PortInputTransformation = InputTransformation {
    if (length > 5 || !asCharSequence().all { it in '0'..'9' }) revertAllChanges()
}
