package com.example.myapplication.presentation.ui.chat

import com.example.myapplication.readProjectFile
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 绒球（Metaball）实现红线守护：
 * - 纯 SDF 无 blur（AGSL RuntimeShader），不得引入 RenderEffect/BlurMaskFilter；
 * - 必须带异常兜底（runCatching/try-catch），设备不支持时静默退化不崩溃；
 * - 融球层只允许改 shader 球心/半径，不碰布局 scale；画在两翼之下。
 */
class MetaballLayerGuardTest {

    @Test
    fun metaballShaderIsPureSdfWithFallbackAndNoBlur() {
        val code = cleanCode("src/main/java/com/example/myapplication/presentation/ui/chat/MetaballLayer.kt")
        assertTrue("必须使用 AGSL RuntimeShader", code.contains("RuntimeShader"))
        assertTrue("必须使用 smooth-min SDF 场", code.contains("smin("))
        assertTrue("必须带异常兜底避免不支持设备崩溃", code.contains("runCatching") || code.contains("try"))
        assertFalse("红线：纯 SDF 无 blur，禁止 BlurEffect/BlurMaskFilter", code.contains("BlurEffect") || code.contains("BlurMaskFilter"))
    }

    @Test
    fun bottomInteractiveBlockPlacesMetaballBelowWings() {
        val code = cleanCode("src/main/java/com/example/myapplication/presentation/ui/BottomInteractiveBlock.kt")
        val metaballPos = code.indexOf("MetaballLayer(")
        val leftWingPos = code.indexOf("ui_bottom_open_keyboard")
        assertTrue("BottomInteractiveBlock 必须接入 MetaballLayer", metaballPos >= 0)
        assertTrue("MetaballLayer 必须绘制在左右翼按钮下方（先于翼绘制）", metaballPos < leftWingPos)
    }

    private fun cleanCode(path: String): String =
        readProjectFile(path)
            .replace(Regex("/\\*[\\s\\S]*?\\*/"), " ")
            .replace(Regex("//[^\\n]*"), " ")
}
