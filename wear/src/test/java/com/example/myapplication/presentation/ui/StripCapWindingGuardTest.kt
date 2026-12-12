package com.example.myapplication.presentation.ui

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 弧带圆头的**绕向守卫**。
 *
 * [androidx.compose.ui.graphics.Path.addOval] 的默认方向是 CounterClockwise，而贴边弧条那条带子
 * 在 NonZero 填充下的绕向是顺时针。方向相反时重叠区的绕数相加为 0 —— 圆头与弧带交界处会被挖出
 * 一道透镜形的纯黑缺口。真机 0.0.0.326 上收起态那条小白条两端各一格"黑三角"就是这么来的
 * （看起来像有特效残留，实际是路径绕向写错）。
 *
 * 所以：凡是用 addOval 给带子补圆头的地方，都必须显式写 Direction.，不许吃默认值。
 */
class StripCapWindingGuardTest {

    @Test
    fun everyAddOvalStatesItsDirectionExplicitly() {
        val offenders = mutableListOf<String>()
        mainSources().forEach { file ->
            val code = file.readText()
            var index = code.indexOf("addOval(")
            while (index >= 0) {
                val call = callAt(code, index + "addOval".length)
                if (call != null && !call.contains("Direction.")) {
                    val line = code.substring(0, index).count { it == '\n' } + 1
                    offenders.add(file.name + ":" + line)
                }
                index = code.indexOf("addOval(", index + 1)
            }
        }
        assertEquals(
            "addOval 必须显式指定 Path.Direction：默认逆时针会和顺时针弧带在 NonZero 下相消，重叠处露出黑洞",
            emptyList<String>(),
            offenders,
        )
    }

    /** 取从 [openParenIndex] 前那个 '(' 起、括号配平的整段调用实参。 */
    private fun callAt(code: String, openParenIndex: Int): String? {
        if (openParenIndex >= code.length || code[openParenIndex] != '(') return null
        var depth = 0
        for (i in openParenIndex until code.length) {
            when (code[i]) {
                '(' -> depth++
                ')' -> {
                    depth--
                    if (depth == 0) return code.substring(openParenIndex, i + 1)
                }
            }
        }
        return null
    }

    private fun mainSources(): List<File> = listOf(
        File(MainJavaRoot),
        File("wear", MainJavaRoot),
    ).firstOrNull { it.isDirectory }
        ?.walkTopDown()
        ?.filter { it.isFile && it.extension == "kt" }
        ?.toList()
        ?: error("找不到主源码目录 " + MainJavaRoot + "（cwd=" + File(".").absolutePath + "）")

    private companion object {
        const val MainJavaRoot = "src/main/java"
    }
}
