package com.example.myapplication.presentation.ui

import com.example.myapplication.readProjectFile
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 会话抽屉 M3E 化的源码守护（M3.5）。
 *
 * 这几条编译期都不报错 —— 抽屉退回 ScalingLazyColumn 或自绘描边胶囊没人会发现，
 * 直到下一张真机截图把它们当成设计稿。所以在这里扫真实源文件钉死：
 * 容器必须走 SettingsScreenScaffold + TransformingLazyColumn 同族骨架；
 * 自绘 ModelChip 必须退场，模型选中态必须由共享映射纯函数（selectedChoiceIndex）
 * 算出下标后交给 M3E 选项行的 selected 语义；列表行保持 48dp 下限（R3 红线）。
 */
class SessionDrawerM3EGuardTest {

    @Test
    fun drawerRidesTheM3ETransformingLazyColumn() {
        val code = drawerCode()
        assertTrue(
            "抽屉必须用 SettingsScreenScaffold + TransformingLazyColumn 同族骨架",
            code.contains("SettingsScreenScaffold("),
        )
        assertTrue(
            "列表状态必须是 TransformingLazyColumn 家族",
            code.contains("TransformingLazyColumn"),
        )
        assertFalse("ScalingLazyColumn 必须退场", code.contains("ScalingLazyColumn"))
        assertFalse(
            "手搓 rotaryScrollable 必须退场（表冠交骨架内置 silkyRotary，与设置页同一套）",
            code.contains("rotaryScrollable"),
        )
    }

    @Test
    fun modelChipsAreGoneAndSelectionIsSemantic() {
        val code = drawerCode()
        assertFalse("自绘描边 ModelChip 必须退场", code.contains("ModelChip"))
        assertTrue(
            "模型选中态必须走共享映射纯函数 selectedChoiceIndex",
            code.contains("selectedChoiceIndex("),
        )
        assertTrue(
            "模型行必须复用设置侧 M3E 选项行发射器 choiceRows",
            code.contains("choiceRows("),
        )
        assertFalse(
            "不许再在抽屉里逐项字符串比对选中态",
            code.contains("currentModelName == modelKey"),
        )
    }

    @Test
    fun drawerRowsKeepThe48dpFloor() {
        val code = drawerCode()
        assertTrue(
            "会话行下限必须是 SettingsLayout.RowMinHeight（48dp，R3 红线），不许回到 44dp 行高",
            code.contains("heightIn(min = SettingsLayout.RowMinHeight)"),
        )
    }

    @Test
    fun modelSwitcherUsesOfficialM3EButtonTriggerAndFlyOutList() {
        val code = drawerCode()
        assertTrue(
            "抽屉必须接入 WearMaterialTheme 以获取官方 MotionScheme.expressive() 与莫奈动态色",
            code.contains("WearMaterialTheme"),
        )
        assertTrue(
            "模型切换入口必须是官方 FilledTonalButton，显示当前模型且点按展开",
            code.contains("FilledTonalButton("),
        )
        assertTrue(
            "模型列表必须由折叠态门控按需生成（点按钮后全部模型才进入组合）",
            code.contains("if (modelsExpanded"),
        )
        assertTrue(
            "动态生成与下移让位必须使用 TransformingLazyColumn 官方 animateItem API",
            code.contains("animateItem("),
        )
        assertTrue(
            "模型单选行必须使用官方 Wear M3 RadioButton",
            code.contains("useRadioButton = true"),
        )
    }

    /** 去掉注释：KDoc 里的旧名与示例字面量不该触发守护。 */
    private fun drawerCode(): String =
        readProjectFile(DrawerPath)
            .replace(Regex("/\\*[\\s\\S]*?\\*/"), " ")
            .replace(Regex("//[^\n]*"), " ")

    private companion object {
        const val DrawerPath =
            "src/main/java/com/example/myapplication/presentation/ui/SessionDrawer.kt"
    }
}
