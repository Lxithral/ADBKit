package com.lxithral.adbtools.logic

import android.util.Log
import com.topjohnwu.superuser.Shell

/** 以 Root 执行 shell 命令并返回标准输出；未授予 Root 时返回空串。 */
fun executeShellCommand(command: String): String {
    val tag = "Utilities.executeShellCommand"
    if (Shell.isAppGrantedRoot() == true) {
        val result = Shell.cmd(command).exec().out.joinToString("\n").trim()
        Log.d(tag, "Root: $command -> $result")
        return result
    }

    Log.e(tag, "Failed: no root permission")
    return ""
}
