package com.example.myapplication.appearance

import com.example.myapplication.agent.AgentPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 风格枚举收敛到两套之后的可执行规格。
 *
 * 为什么必须钉它：`settingsStyle` 是**存进 SharedPreferences 的字符串**（写的是 `enum.name`）。
 * 旧版存过 10 个名字，收敛后只留 M3E / TERMINAL —— 没有迁移的老用户升级后，
 * `fromStorage` 若直接 `valueOf` 就会抛 `IllegalArgumentException`，设置页一进去就崩。
 * 所以"历史名字落到哪一套"必须是可执行断言，而不是注释里的约定。
 *
 * 判据：①只剩两个值；②九个历史名字全部无损落到 M3E；③TERMINAL 保持不变；
 * ④空/脏数据落默认档且不抛；⑤现存值能原样回读。
 */
class SettingsStyleMigrationTest {

    /** 删除前 SettingsStyle 的全部取值（0.0.0.288 及以前存得出来的所有名字）。 */
    private val legacyNames = listOf(
        "BALLOON",
        "SQUARE",
        "GOOGLE_CARD",
        "M3_LIST",
        "M3_TRANSFORM",
        "NEON",
        "PAPER",
        "GLASS",
        "ARC",
    )

    @Test
    fun onlyTwoStylesRemain() {
        assertEquals(
            "设置页只保留 M3E 与终端两套风格",
            listOf("M3E", "TERMINAL"),
            SettingsStyle.values().map { it.name },
        )
    }

    @Test
    fun defaultStyleIsM3e() {
        assertEquals("默认档必须是 M3E", SettingsStyle.M3E, SettingsStyle.Default)
    }

    @Test
    fun everyLegacyNameFallsBackToM3e() {
        val wrong = legacyNames
            .map { it to SettingsStyle.fromStorage(it) }
            .filter { (_, style) -> style != SettingsStyle.M3E }
        assertEquals("这些历史风格没落到 M3E：$wrong", emptyList<Pair<String, SettingsStyle>>(), wrong)
    }

    @Test
    fun terminalSurvivesMigration() {
        assertEquals("终端是保留档，不能被迁移规则吞掉", SettingsStyle.TERMINAL, SettingsStyle.fromStorage("TERMINAL"))
    }

    @Test
    fun storedCurrentValuesRoundTrip() {
        val wrong = SettingsStyle.values()
            .filter { SettingsStyle.fromStorage(it.name) != it }
            .map { it.name }
        assertEquals("现存取值必须能原样回读：$wrong", emptyList<String>(), wrong)
    }

    @Test
    fun missingOrGarbageStorageFallsBackToDefault() {
        // null：键不存在（全新安装）
        assertEquals(SettingsStyle.Default, SettingsStyle.fromStorage(null))
        // 空串：被写坏成空值
        assertEquals(SettingsStyle.Default, SettingsStyle.fromStorage(""))
        // 大小写不同：手改存储 / 控制台写入小写
        assertEquals(SettingsStyle.Default, SettingsStyle.fromStorage("balloon"))
        // 完全无关的值：以后新增风格又回滚
        assertEquals(SettingsStyle.Default, SettingsStyle.fromStorage("SOMETHING_NEW"))
    }

    @Test
    fun legacyValuesAreNotKeptAsDeadEnumEntries() {
        val stillDeclared = legacyNames.filter { name -> SettingsStyle.values().any { it.name == name } }
        assertEquals(
            "历史风格必须真删，不能留着枚举项当活代码：$stillDeclared",
            emptyList<String>(),
            stillDeclared,
        )
    }

    /**
     * 存储键本身不能跟着枚举改名。
     *
     * `KEY_SETTINGS_STYLE` 是 `AgentPreferences` 的私有常量，这里只验证**读路径**：
     * 用 `fromStorage` 而不是 `valueOf`，否则一次坏值就崩在启动时的外观灌入（[AppearanceBootstrap] 走同一条路）。
     */
    @Test
    fun preferenceReadNeverThrowsOnLegacyValue() {
        val style = SettingsStyle.fromStorage("NEON")
        assertTrue("NEON 是上一版默认存在过的值，读它不能抛且要给出有效档位", style in SettingsStyle.values())
        assertEquals(AgentPreferences.DEFAULT_SETTINGS_STYLE, SettingsStyle.Default.name)
    }
}
