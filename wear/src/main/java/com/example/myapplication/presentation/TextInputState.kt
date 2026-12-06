package com.example.myapplication.presentation

/**
 * 纯逻辑：文本输入弹窗状态机（无 Compose / Android 依赖，可单测）
 */
data class TextInputState(
    val isOpen: Boolean = false,
    val text: String = "",
    val lastSent: String? = null,
    val attachedImages: List<String> = emptyList(),
    val lastSentImages: List<String> = emptyList()
)

sealed class TextInputEvent {
    /** 打开弹窗：不清空未发送文本 */
    object Open : TextInputEvent()

    /** 取消 / 返回键关闭：文本原样保留，重开可继续编辑 */
    object Cancel : TextInputEvent()

    data class Change(val text: String) : TextInputEvent()

    data class AddImage(val dataUrl: String) : TextInputEvent()

    data class RemoveImage(val index: Int) : TextInputEvent()

    /** 提交：仅非空白文本才关闭并产出一条一次性待发指令 */
    object Submit : TextInputEvent()
}

private const val MAX_DRAFT_IMAGES = 3
private const val DEFAULT_IMAGE_ONLY_PROMPT = "请识别并分析这张图片。"

fun TextInputState.reduce(event: TextInputEvent): TextInputState = when (event) {
    TextInputEvent.Open -> copy(isOpen = true)
    TextInputEvent.Cancel -> copy(isOpen = false)
    is TextInputEvent.Change -> copy(text = event.text)
    is TextInputEvent.AddImage -> {
        if (event.dataUrl.isBlank()) this
        else copy(attachedImages = (attachedImages + event.dataUrl).takeLast(MAX_DRAFT_IMAGES))
    }
    is TextInputEvent.RemoveImage -> {
        if (event.index !in attachedImages.indices) this
        else copy(attachedImages = attachedImages.filterIndexed { i, _ -> i != event.index })
    }
    TextInputEvent.Submit -> {
        if (text.isBlank() && attachedImages.isEmpty()) {
            this
        } else {
            val effectivePrompt = if (text.isBlank()) DEFAULT_IMAGE_ONLY_PROMPT else text
            copy(
                isOpen = false,
                text = "",
                lastSent = effectivePrompt,
                attachedImages = emptyList(),
                lastSentImages = attachedImages
            )
        }
    }
}
