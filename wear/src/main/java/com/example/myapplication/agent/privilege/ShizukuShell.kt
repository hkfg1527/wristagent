package com.example.myapplication.agent.privilege

import com.example.myapplication.agent.ShellPolicy

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku
import kotlin.coroutines.resume

/**
 * Shizuku 后端：pingBinder → checkSelfPermission → bindUserService 到 [UserService]。
 * 任一步失败、绑定超时、远端异常都返回 [ShellResult.failure]，绝不抛。
 */
class ShizukuShell(
    private val context: Context,
    private val bindTimeoutMs: Long = BIND_TIMEOUT_MS,
    private val timeoutMs: Long = DEFAULT_TIMEOUT_MS,
    /**
     * 就绪探测的留缝：默认真的问 Shizuku 框架（binder 在跑 + 已授权）。
     * 注入后即可在没有 Shizuku 运行时的纯 JVM 上验证"时限确实随命令过 binder"。
     * 与 [DirectShell] 的 exec、[RootShell] 的 opener 是同一种留缝方式，不是新抽象。
     */
    private val readyProbe: () -> Boolean = { shizukuReady() },
    /** 用户服务的留缝：默认走 Shizuku.bindUserService 绑定 [UserService]；注入后直接给 [IUserService]。 */
    private val userServiceOverride: (suspend () -> IUserService?)? = null,
) : PrivilegedShell {

    @Volatile
    private var cachedService: IUserService? = null

    @Volatile
    private var pendingConnection: ServiceConnection? = null

    @Volatile
    private var binderDeadListenerRegistered = false

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        cachedService = null
        pendingConnection = null
    }

    override suspend fun run(command: String, timeoutMs: Long): ShellResult = withContext(Dispatchers.IO) {
        try {
            if (!isReady()) {
                ShellResult.failure(unavailableReason())
            } else {
                val service = service()
                if (service == null) {
                    ShellResult.failure("shizuku user service is unavailable")
                } else {
                    // 时限随调用过 binder：用户服务进程里的 exec 才是真正决定"多久算超时"的地方
                    UserServiceProtocol.parse(service.runCommandWithTimeout(command, timeoutMs))
                }
            }
        } catch (t: Throwable) {
            ShellResult.failure(t.describe())
        }
    }

    /** 一参便捷形态：用构造期时限（探活与既有调用点）。 */
    override suspend fun run(command: String): ShellResult = run(command, timeoutMs)

    /** binder 就绪且已授权才为 true；Shizuku 未运行或抛异常一律 false。 */
    fun isReady(): Boolean = try {
        readyProbe()
    } catch (t: Throwable) {
        false
    }

    /** 解绑并清缓存，供上层销毁时调用。 */
    fun release() {
        cachedService = null
        val connection = pendingConnection
        pendingConnection = null
        try {
            if (connection != null) Shizuku.unbindUserService(serviceArgs(), connection, true)
        } catch (_: Throwable) {
        }
        try {
            if (binderDeadListenerRegistered) Shizuku.removeBinderDeadListener(binderDeadListener)
        } catch (_: Throwable) {
        }
        binderDeadListenerRegistered = false
    }

    private fun unavailableReason(): String = try {
        if (!Shizuku.pingBinder()) "shizuku service is not running" else "shizuku permission is not granted"
    } catch (t: Throwable) {
        t.describe()
    }

    private suspend fun service(): IUserService? {
        userServiceOverride?.let { return it() }
        cachedService?.let { return it }
        return withTimeoutOrNull(bindTimeoutMs) { bind() }
    }

    private suspend fun bind(): IUserService? = suspendCancellableCoroutine { cont ->
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                val service = try {
                    IUserService.Stub.asInterface(binder)
                } catch (t: Throwable) {
                    null
                }
                cachedService = service
                if (cont.isActive) cont.resume(service)
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                cachedService = null
            }

            override fun onBindingDied(name: ComponentName?) {
                cachedService = null
                // binder 死了这条绑定已经没用：解掉，别留悬挂连接
                runCatching { Shizuku.unbindUserService(serviceArgs(), this, true) }
                if (pendingConnection === this) pendingConnection = null
                if (cont.isActive) cont.resume(null)
            }

            override fun onNullBinding(name: ComponentName?) {
                cachedService = null
                runCatching { Shizuku.unbindUserService(serviceArgs(), this, true) }
                if (pendingConnection === this) pendingConnection = null
                if (cont.isActive) cont.resume(null)
            }
        }
        pendingConnection = connection
        registerBinderDeadListener()
        // 超时（withTimeoutOrNull）或调用方取消时**必须解绑**：
        // 否则 Shizuku 进程里会留一个悬挂绑定，而且 pendingConnection 会被下一次 bind 覆盖 ——
        // release() 只能解掉最后一个，前面的永久挂着。
        cont.invokeOnCancellation {
            runCatching { Shizuku.unbindUserService(serviceArgs(), connection, true) }
            if (pendingConnection === connection) pendingConnection = null
        }
        try {
            Shizuku.bindUserService(serviceArgs(), connection)
        } catch (t: Throwable) {
            pendingConnection = null
            if (cont.isActive) cont.resume(null)
        }
    }

    private fun registerBinderDeadListener() {
        if (binderDeadListenerRegistered) return
        try {
            Shizuku.addBinderDeadListener(binderDeadListener)
            binderDeadListenerRegistered = true
        } catch (_: Throwable) {
        }
    }

    private fun serviceArgs(): Shizuku.UserServiceArgs =
        Shizuku.UserServiceArgs(ComponentName(context, UserService::class.java))
            .daemon(false)
            .processNameSuffix(PROCESS_NAME_SUFFIX)
            .debuggable(false)
            .version(SERVICE_VERSION)

    companion object {
        const val DEFAULT_TIMEOUT_MS = ShellPolicy.DEFAULT_TIMEOUT_MS
        const val BIND_TIMEOUT_MS = 5_000L
        const val PROCESS_NAME_SUFFIX = "privilege"
        /** IUserService 增加了带时限的 runCommandWithTimeout：版本必须跟着变，否则会复用到旧的服务进程。 */
        const val SERVICE_VERSION = 2
    }
}

/** 生产就绪判据：Shizuku binder 在跑且本应用已获授权。 */
private fun shizukuReady(): Boolean =
    Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
