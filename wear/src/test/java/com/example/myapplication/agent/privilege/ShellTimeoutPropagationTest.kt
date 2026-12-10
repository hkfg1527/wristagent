package com.example.myapplication.agent.privilege

import com.example.myapplication.agent.ShellPolicy
import com.example.myapplication.agent.runPrivilegedCommand
import com.example.myapplication.readProjectFile
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 特权命令的时限传导：工具层（模型入参 / shell_command_timeout_ms）给的 timeout 必须一路走到
 * 真正 exec 的地方，而不是被各后端在构造期写死的 15s 吃掉。
 *
 * 这里全部用假 exec / 假 su 进程记录与模拟，不真起子进程、不需要 root，也不碰真机。
 */
class ShellTimeoutPropagationTest {

    @Test
    fun `DirectShell 把本次调用的时限原样交给 exec`() {
        val recorded = ArrayList<Pair<List<String>, Long>>()
        val shell = DirectShell(exec = { argv, timeoutMs ->
            recorded += argv to timeoutMs
            ShellResult(0, "uid=0", "")
        })

        val result = runBlocking { shell.run("id", 1_234L) }

        assertEquals("真正 exec 的地方必须收到这一次的时限", listOf(1_234L), recorded.map { it.second })
        assertEquals("argv 照旧是 sh -c <command>", listOf(listOf("sh", "-c", "id")), recorded.map { it.first })
        assertTrue(result.isSuccess)
    }

    @Test
    fun `不带时限的调用保持出厂十五秒`() {
        val recorded = ArrayList<Long>()
        val shell = DirectShell(exec = { _, timeoutMs ->
            recorded += timeoutMs
            ShellResult(0, "", "")
        })

        runBlocking { shell.run("id") }

        assertEquals("一参形态的默认值必须还是 15s", 15_000L, recorded.single())
        assertEquals(ShellPolicy.DEFAULT_TIMEOUT_MS, recorded.single())
    }

    @Test
    fun `RootShell 用本次调用的时限而不是构造期时限`() {
        // 不自动应答 = 命令永不返回；构造期给 5s，本次调用只给 200ms
        val fake = FakeSuProcess()
        val shell = RootShell(timeoutMs = 5_000L, availableTimeoutMs = 5_000L, opener = { fake })
        try {
            val started = System.currentTimeMillis()
            val result = runBlocking { shell.run("sleep 60", 200L) }
            val elapsed = System.currentTimeMillis() - started

            assertTrue("必须按本次 200ms 超时，实际回执：" + result.stderr, result.stderr.contains("timeout after 200ms"))
            assertTrue("必须在 200ms 档就退出，实际 " + elapsed + "ms", elapsed < 3_000L)
        } finally {
            shell.close()
        }
    }

    @Test
    fun `RootShell 的一参形态仍然用构造期时限`() {
        val fake = FakeSuProcess()
        val shell = RootShell(timeoutMs = 150L, availableTimeoutMs = 150L, opener = { fake })
        try {
            val result = runBlocking { shell.run("sleep 60") }
            assertTrue("便捷形态不许被 15s 默认值改写，实际回执：" + result.stderr, result.stderr.contains("timeout after 150ms"))
        } finally {
            shell.close()
        }
    }

    @Test
    fun `工具层时限经 runPrivilegedCommand 抵达后端`() {
        val recorded = ArrayList<Long>()
        val shell = object : PrivilegedShell {
            override suspend fun run(command: String, timeoutMs: Long): ShellResult {
                recorded += timeoutMs
                return ShellResult(0, "uid=0", "")
            }
        }

        runBlocking {
            runPrivilegedCommand(shell, "id", 250L)
            runPrivilegedCommand(shell, "id", 45_000L)
        }

        assertEquals("两种量级的时限都必须原样下沉", listOf(250L, 45_000L), recorded)
    }

    @Test
    fun `Shizuku 后端把时限带过 binder 交给用户服务`() {
        val shizuku = readProjectFile("src/main/java/com/example/myapplication/agent/privilege/ShizukuShell.kt")
        assertTrue(
            "ShizukuShell 必须把本次时限随命令过 binder",
            shizuku.contains("service.runCommandWithTimeout(command, timeoutMs)")
        )

        val aidl = readProjectFile("src/main/aidl/com/example/myapplication/agent/privilege/IUserService.aidl")
        assertTrue("协议里必须有带时限的方法", aidl.contains("runCommandWithTimeout(String command, long timeoutMs)"))

        val userService = readProjectFile("src/main/java/com/example/myapplication/agent/privilege/UserService.kt")
        assertTrue(
            "用户服务进程里必须把收到的时限交给真正的 exec",
            userService.contains("ProcessExec.exec(listOf(\"sh\", \"-c\", command), timeoutMs)")
        )

        val runner = readProjectFile("src/main/java/com/example/myapplication/agent/PrivilegedCommandRunner.kt")
        assertTrue(
            "工具层入口必须把时限交给 runPrivilegedCommand（而不是用构造期默认值）",
            runner.contains("runPrivilegedCommand(shell, command, timeoutMs)")
        )
    }
}
