package com.example.myapplication.presentation.ui

/**
 * 会话抽屉「当前模型按钮 + 展开飞出列表」的行号、展示名与位移/透明度纯函数。
 */
data class DrawerRowIndices(
    val modelTriggerIndex: Int = 1,
    val modelRowsStartIndex: Int = 2,
    val visibleModelCount: Int = 0,
    val newSessionIndex: Int = 2,
    val sessionRowBase: Int = 3,
)

object DrawerModelMenuMath {

    const val DEFAULT_STAGGER_MS = 35L
    const val DEFAULT_MAX_STAGGER_MS = 210L
    const val MAX_OFFSET_STEP_INDEX = 5

    /** 当前按钮显示的模型名：优先用当前模型，若为空则回退到清单首项，清单也空时返回 null。 */
    fun activeModelDisplayLabel(
        currentModelName: String,
        availableModels: List<String>,
    ): String? {
        val trimmedCurrent = currentModelName.trim()
        if (trimmedCurrent.isNotEmpty()) {
            return ModelLabels.label(trimmedCurrent).ifBlank { trimmedCurrent }
        }
        val first = availableModels.firstOrNull { it.isNotBlank() }?.trim() ?: return null
        return ModelLabels.label(first).ifBlank { first }
    }

    /** 抽屉行号分配：折叠时模型行不占行号，展开后按真实模型数量顺延。 */
    fun drawerRowIndices(modelCount: Int, modelsExpanded: Boolean): DrawerRowIndices {
        val safeModelCount = modelCount.coerceAtLeast(0)
        val visibleModels = if (modelsExpanded) safeModelCount else 0
        val newSessionIndex = 2 + visibleModels
        return DrawerRowIndices(
            modelTriggerIndex = 1,
            modelRowsStartIndex = 2,
            visibleModelCount = visibleModels,
            newSessionIndex = newSessionIndex,
            sessionRowBase = newSessionIndex + 1,
        )
    }

    /** 飞出列表的逐项错峰延迟：每行递增且封顶，长列表也能整群爽利飞出。 */
    fun flyOutDelayMs(
        index: Int,
        staggerMs: Long = DEFAULT_STAGGER_MS,
        maxStaggerMs: Long = DEFAULT_MAX_STAGGER_MS,
    ): Long {
        val safeIndex = index.coerceAtLeast(0).toLong()
        val safeStagger = staggerMs.coerceAtLeast(0L)
        val safeMax = maxStaggerMs.coerceAtLeast(0L)
        return (safeIndex * safeStagger).coerceAtMost(safeMax)
    }

    /** 飞出位移（像素）：progress=0 时在槽位下方（正值），progress=1 落回 0，过冲仅留在位移上。 */
    fun flyOutTranslationYPx(
        progress: Float,
        index: Int,
        baseDistancePx: Float,
        stepDistancePx: Float,
    ): Float {
        val step = index.coerceIn(0, MAX_OFFSET_STEP_INDEX)
        val startOffset = baseDistancePx + step * stepDistancePx
        return (1f - progress) * startOffset
    }

    /** 飞出透明度：钳制到 [0, 1]，不因弹性位移过冲而溢出。 */
    fun flyOutAlpha(progress: Float): Float = progress.coerceIn(0f, 1f)
}
