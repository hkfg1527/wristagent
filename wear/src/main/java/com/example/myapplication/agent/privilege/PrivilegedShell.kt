package com.example.myapplication.agent.privilege

import com.example.myapplication.agent.ShellPolicy

/** 特权执行后端，优先级 ROOT > SHIZUKU > DIRECT。 */
enum class PrivilegeBackend { DIRECT, ROOT, SHIZUKU }

/** 一次 shell 调用的结果；失败路径统一用 [failure]，绝不抛给调用方。 */
data class ShellResult(val exitCode: Int, val stdout: String, val stderr: String) {
    val isSuccess: Boolean get() = exitCode == 0

    companion object {
        fun failure(reason: String): ShellResult = ShellResult(-1, "", reason)
    }
}

/** 可切换的特权 shell：同一命令在三种后端下的执行方式一致。 */
interface PrivilegedShell {
    /**
     * 执行一条命令。
     *
     * [timeoutMs] 是**本次调用**的硬时限，一路下沉到真正 exec 的地方：DIRECT → [ProcessExec]、
     * ROOT → 常驻 su 会话的等待、SHIZUKU → 用户服务进程里的 exec。后端的构造期时限只剩
     * "一参便捷形态"的默认值这一层含义，不再是每条命令的上限。
     */
    suspend fun run(command: String, timeoutMs: Long): ShellResult

    /** 不需要自定义时限的调用点（探活、网络修复）：保持出厂 [ShellPolicy.DEFAULT_TIMEOUT_MS]。 */
    suspend fun run(command: String): ShellResult = run(command, ShellPolicy.DEFAULT_TIMEOUT_MS)
}

/** 异常收敛成一行原因文本，用于填进 [ShellResult.stderr]。 */
internal fun Throwable.describe(): String =
    message?.takeIf { it.isNotBlank() } ?: javaClass.simpleName
