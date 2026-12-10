package com.example.myapplication.agent

import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 设置变更版本号（[SettingsChangeBus.revision]）的单调性。
 *
 * 监听方（ChatApp / WearMaterialTheme 的 collectAsState）按"版本号变没变"决定要不要重读偏好：
 * 版本号一旦回退，这一次变更就被当成"没变"吞掉 —— 真机表现是"网页改了设置，这次界面不跟上"。
 *
 * 旧实现 `_revision.value = counter.incrementAndGet()` 把自增与发布拆成两步：
 * 后自增的线程可能先发布，订阅者于是先收到 6 再收到 5。下面的并发用例就是钉住这条回退路径。
 * 版本号是进程级全局状态，所以每个用例都按"相对基线"断言，不依赖别的用例遗留的值。
 */
class SettingsChangeBusRevisionTest {

    @Test
    fun `顺序 bump 一千次版本号严格递增且每次只加一`() {
        val baseline = SettingsChangeBus.revision.value
        val seen = ArrayList<Long>()
        repeat(1_000) {
            SettingsChangeBus.bump()
            seen += SettingsChangeBus.revision.value
        }
        assertEquals(
            "每一次 bump 必须只 +1，且立刻读回的就是这一次发布的值",
            (1L..1_000L).map { baseline + it },
            seen
        )
    }

    @Test
    fun `八线程各 bump 250 次版本号不回退且总量一条不丢`() {
        val baseline = SettingsChangeBus.revision.value
        val writers = 8
        val perWriter = 250
        val startGate = CountDownLatch(1)
        val done = CountDownLatch(writers)
        val rollbacks = AtomicInteger(0)
        val sampling = AtomicBoolean(true)

        // 采样线程只读 revision：看到任何一次"比刚才小"就记一次回退（旧实现的必现路径）
        val sampler = Thread {
            var lastSeen = SettingsChangeBus.revision.value
            while (sampling.get()) {
                val value = SettingsChangeBus.revision.value
                if (value < lastSeen) rollbacks.incrementAndGet() else lastSeen = value
            }
        }.apply {
            isDaemon = true
            start()
        }

        val threads = (0 until writers).map {
            Thread {
                startGate.await()
                repeat(perWriter) { SettingsChangeBus.bump() }
                done.countDown()
            }.apply {
                isDaemon = true
                start()
            }
        }
        startGate.countDown()
        assertTrue("写线程必须跑完", done.await(30, TimeUnit.SECONDS))
        threads.forEach { it.join(5_000) }
        sampling.set(false)
        sampler.join(5_000)

        assertEquals("版本号不许回退，采样线程抓到 " + rollbacks.get() + " 次", 0, rollbacks.get())
        assertEquals(
            "并发 bump 的量必须一条不丢地叠到基线上",
            baseline + (writers * perWriter).toLong(),
            SettingsChangeBus.revision.value
        )
    }

    @Test
    fun `订阅者收到的版本号序列不回退`() = runBlocking {
        val seen = Collections.synchronizedList(ArrayList<Long>())
        val collector = launch(Dispatchers.Default) {
            SettingsChangeBus.revision.collect { seen.add(it) }
        }
        // StateFlow 会给新订阅者补发当前值：等到它真的挂上再开始制造变更
        withTimeout(10_000) { while (seen.isEmpty()) delay(1) }

        repeat(200) { SettingsChangeBus.bump() }
        withTimeout(10_000) {
            while (seen.lastOrNull() != SettingsChangeBus.revision.value) delay(1)
        }
        collector.cancel()

        val values = synchronized(seen) { seen.toList() }
        assertTrue("订阅者视角至少要看到两次发布才有意义，实际：" + values, values.size >= 2)
        assertEquals("订阅者收到的序列不许回退：" + values, values.sorted(), values)
    }
}
