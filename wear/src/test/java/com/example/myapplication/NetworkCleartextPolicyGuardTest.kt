package com.example.myapplication

import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 明文 HTTP 的放行范围只允许是本机回环。
 *
 * 为什么要有这条：`targetSdk 33+` 默认禁止明文，而设置页的校验文案又明确接受
 * `http://` 开头的地址；两者一冲突，用户只会看到 "Cleartext HTTP traffic ... not
 * permitted" 这种看不懂的报错。0.0.0.314 用 `network_security_config.xml` 只对
 * `localhost / 127.0.0.1 / 10.0.2.2` 放行（MCP 默认端点 `http://127.0.0.1:8000/sse`
 * 与联调用的本地 mock 都在这里），公网与局域网端点仍然必须 https。
 *
 * 这条测试守住三件事：
 * 1. Manifest 真的挂上了这份配置（否则 xml 写得再对也不生效）；
 * 2. 没有图省事改成 `usesCleartextTraffic="true"`（那等于给所有域名开明文）；
 * 3. 放行名单恰好是那三个回环名字，多一个域名都算越界。
 */
class NetworkCleartextPolicyGuardTest {

    private val manifest = readProjectFile("src/main/AndroidManifest.xml")
    private val config = readProjectFile("src/main/res/xml/network_security_config.xml")

    @Test
    fun theManifestActuallyWiresThePolicy() {
        assertTrue(
            "AndroidManifest 没有挂 @xml/network_security_config，明文策略不会生效",
            manifest.contains("android:networkSecurityConfig=\"@xml/network_security_config\"")
        )
        assertFalse(
            "不允许用 usesCleartextTraffic 给所有域名开明文",
            manifest.contains("usesCleartextTraffic")
        )
    }

    @Test
    fun cleartextStaysOffByDefault() {
        val base = Regex("<base-config\\b[^>]*>").find(config)?.value
            ?: error("network_security_config.xml 缺少 base-config")
        assertTrue(
            "base-config 必须显式写 cleartextTrafficPermitted=\"false\"",
            base.contains("cleartextTrafficPermitted=\"false\"")
        )
        val domainBlocks = Regex("<domain-config\\b[^>]*>([\\s\\S]*?)</domain-config>")
            .findAll(config).map { it.value }.toList()
        assertEquals("只应该有一个 domain-config", 1, domainBlocks.size)
        assertTrue(
            "domain-config 必须放行明文，否则回环也被挡住",
            domainBlocks.single().substringBefore('>').contains("cleartextTrafficPermitted=\"true\"")
        )
    }

    @Test
    fun onlyLoopbackNamesAreWhitelisted() {
        val domains = Regex("<domain\\b[^>]*>([^<]+)</domain>")
            .findAll(config)
            .map { it.groupValues[1].trim() }
            .toSet()
        assertEquals(
            "明文放行名单只允许这三个回环名字",
            setOf("localhost", "127.0.0.1", "10.0.2.2"),
            domains
        )
        assertFalse(
            "不允许用通配符把整片网段放进来",
            config.contains("includeSubdomains=\"true\"")
        )
    }
}
