package com.example.myapplication.agent.privilege

import android.content.ContextWrapper
import android.os.IBinder
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Shizuku 路径的外部行为：**本次调用的时限真的作为参数过了 binder**，超时按规定失败。
 *
 * 以前这条路径只有对源码字符串的断言（[ShellTimeoutPropagationTest] 读 ShizukuShell.kt 里有没有
 * "runCommandWithTimeout"），那只能证明"代码里写了这行"，证明不了"调用真的这么发生了"。
 * 这里用一个直接实现 [IUserService] 的假用户服务当 binder 假体：它不碰 android.os.Binder，
 * 所以纯 JVM 就能跑，不需要 Shizuku 运行时、不需要真机。
 */
class ShizukuShellTimeoutTest {

    /**
     * 假用户服务：记录每次过 binder 的 (command, timeoutMs)，并按真实 [UserService] 的封帧规则回包。
     * 老协议 [runCommand] 单独记一笔 —— 它被调用就说明时限又退回服务端出厂值了。
     */
    private class FakeUserService(
        private val reply: (String, Long) -> String = { _, _ -> UserServiceProtocol.format(0, "uid=0(root)", "") }
    ) : IUserService {

        val withTimeoutCalls = ArrayList<Pair<String, Long>>()
        val legacyCalls = ArrayList<String>()

        override fun runCommand(command: String): String {
            legacyCalls += command
            return UserServiceProtocol.format(0, "legacy", "")
        }

        override fun runCommandWithTimeout(command: String, timeoutMs: Long): String {
            withTimeoutCalls += command to timeoutMs
            return reply(command, timeoutMs)
        }

        override fun destroy() = Unit

        override fun asBinder(): IBinder? = null
    }

    private fun shell(
        service: IUserService,
        ready: Boolean = true,
        timeoutMs: Long = 15_000L
    ): ShizukuShell = ShizukuShell(
        context = ContextWrapper(null),
        timeoutMs = timeoutMs,
        readyProbe = { ready },
        userServiceOverride = { service }
    )

    @Test
    fun 每次调用的时限作为参数过binder而不是被构造期默认值吃掉() = runBlocking {
        val fake = FakeUserService()
        // 构造期 60s：一参形态用它，两参形态必须用本次给的 250ms
        val shell = shell(fake, timeoutMs = 60_000L)

        shell.run("sleep 60", 250L)
        shell.run("id")

        assertEquals(
            "过 binder 的必须是调用方给的时限：两参用 250ms、一参用构造期 60s",
            listOf("sleep 60" to 250L, "id" to 60_000L),
            fake.withTimeoutCalls
        )
        assertEquals("老协议 runCommand 不得再被调用", emptyList<String>(), fake.legacyCalls)
    }

    @Test
    fun 用户服务超时的回执到达调用方时按规定失败() = runBlocking {
        // 用户服务进程里 ProcessExec 超时返回的就是这条回执，由 UserService 封帧后过 binder 回来
        val fake = FakeUserService { _, timeoutMs ->
            UserServiceProtocol.format(-1, "", "timeout after " + timeoutMs + "ms")
        }
        val result = shell(fake).run("sleep 60", 250L)

        assertEquals("超时必须如实回 -1，不能伪装成功", -1, result.exitCode)
        assertFalse("超时不得被当成成功", result.isSuccess)
        assertEquals("超时原因必须原样带回调用方", "timeout after 250ms", result.stderr)
        assertEquals("超时值必须真的下传到了底层调用", listOf("sleep 60" to 250L), fake.withTimeoutCalls)
    }

    @Test
    fun binder异常收敛成失败结果而不是抛给调用方() = runBlocking {
        val fake = FakeUserService { _, _ -> throw IllegalStateException("binder died") }

        val result = shell(fake).run("id", 300L)

        assertFalse("binder 异常不得伪装成功", result.isSuccess)
        assertTrue("异常必须变成一行失败原因，实际=" + result.stderr, result.stderr.contains("binder died"))
    }
}
