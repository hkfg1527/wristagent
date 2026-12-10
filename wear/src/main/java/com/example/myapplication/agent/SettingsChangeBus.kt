package com.example.myapplication.agent

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * 设置写入的变更信号。
 *
 * 网页控制台直接写 AgentPreferences，运行中的界面收不到通知——真机上表现为"网页把动画关了，
 * 点阵还在动，必须重启应用才生效"。写入成功后递增这个版本号，界面据此重读一次偏好。
 */
object SettingsChangeBus {

    private val _revision = MutableStateFlow(0L)

    val revision: StateFlow<Long> = _revision.asStateFlow()

    /**
     * 发布一次变更。
     *
     * 旧实现是 `_revision.value = counter.incrementAndGet()`：自增与发布是两个独立步骤，
     * 控制台 HTTP 线程与主线程并发时可能"后自增的先发布、先自增的后发布"，订阅者先收到 6 再收到 5 ——
     * 版本号回退一次，这一次变更就被按"没变"吞掉。
     * [MutableStateFlow.update] 内部是 CAS 循环：每一次都在"刚刚读到的值"上加一，
     * 因此发布序列严格递增，回退在结构上不存在。
     */
    fun bump() {
        _revision.update { it + 1 }
    }
}
