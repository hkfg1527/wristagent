package com.example.myapplication.agent.privilege

import android.app.Service
import android.content.Intent
import android.os.IBinder

/**
 * Shizuku UserService：由 Shizuku 以 shell 身份拉起的特权进程，命令经 [IUserService] 进来。
 * 声明为不导出、无权限、无 intent-filter；只有 Shizuku 服务端会绑定它。
 */
class UserService : Service() {

    private val binder = object : IUserService.Stub() {

        /** 老协议：没带时限的调用按出厂 15s。 */
        override fun runCommand(command: String): String = execute(command, COMMAND_TIMEOUT_MS)

        /** 新协议：工具层给的时限原样落到这里的 [ProcessExec.exec]。 */
        override fun runCommandWithTimeout(command: String, timeoutMs: Long): String =
            execute(command, if (timeoutMs > 0L) timeoutMs else COMMAND_TIMEOUT_MS)

        override fun destroy() {
            try {
                System.exit(0)
            } catch (_: Throwable) {
            }
        }

        private fun execute(command: String, timeoutMs: Long): String {
            val result = try {
                ProcessExec.exec(listOf("sh", "-c", command), timeoutMs)
            } catch (t: Throwable) {
                ShellResult.failure(t.describe())
            }
            return UserServiceProtocol.format(result.exitCode, result.stdout, result.stderr)
        }
    }

    override fun onBind(intent: Intent?): IBinder = binder

    private companion object {
        const val COMMAND_TIMEOUT_MS = 15_000L
    }
}
