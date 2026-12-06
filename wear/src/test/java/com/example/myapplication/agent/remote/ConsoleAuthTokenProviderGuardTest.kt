package com.example.myapplication.agent.remote

import com.example.myapplication.readProjectFile
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 鉴权路径上的令牌读取必须**只读**。
 *
 * 为什么要这条：`ConsoleTokenStore.getOrCreate()` 在"存量令牌不是 4 位数字"时会落盘一个新码。
 * 把它挂在接口鉴权上，等于任何一个没带对访问码的请求（扫描器、旧浏览器标签页、
 * 手滑输错一次）都能把已经发给用户的访问码换掉 —— 主人手里的码当场作废，
 * 而手表上那一页还显示着旧码，症状是"明明照着抄却一直 401"。
 *
 * 迁移只该发生在**主人主动读码**的地方（设置页的 `consoleFacts`），不该由外部流量触发。
 */
class ConsoleAuthTokenProviderGuardTest {

    @Test
    fun theAuthPathMustReadTheTokenWithoutRotatingIt() {
        val bridge = readProjectFile("src/main/java/com/example/myapplication/agent/remote/ConsoleBridge.kt")
        val provider = Regex("token = \\{([^}]*)\\}").find(bridge)?.groupValues?.get(1)?.trim().orEmpty()

        assertTrue("ConsoleBridge 里找不到 token 提供者", provider.isNotEmpty())
        assertTrue(
            "鉴权路径必须只读（tokens.current()），实际是：$provider",
            provider.contains("current") && !provider.contains("getOrCreate"),
        )
    }
}
