package com.example.myapplication.presentation.ui.chat

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 液态分离期的**可读性**契约。
 *
 * 真机现象（0.0.0.316，Pixel Watch 2）：翼展开时主球整块变暗、颈部与断桥几乎看不见——
 * 因为 shader 拿"亮球色 #CDD3DC"去混"落定后的深色翼面 #1B212A"，OLED 上直接糊成一坨黑。
 * 这组测试把"液面必须亮、颈必须宽、图标不许先飞出来"钉死，防止再退化。
 */
class MetaballLiquidReadabilityTest {

    private val orb = Color(0xFFCDD3DC)
    private val accent = Color(0xFF4FC3F7)
    private val surfaceAlt = Color(0xFF1B212A)

    @Test
    fun liquidWingToneIsBrightEnoughToReadOnOled() {
        val tone = MetaballLiquidTone.wingTone(orb, accent, surfaceAlt)

        assertTrue(
            "液态翼色亮度 ${tone.luminance()} 必须 >= 0.35，否则 OLED 上看不见流动",
            tone.luminance() >= 0.35f,
        )
        assertTrue(
            "液态翼色必须明显亮于落定后的深色翼面：${tone.luminance()} vs ${surfaceAlt.luminance()}",
            tone.luminance() > surfaceAlt.luminance() + 0.25f,
        )
    }

    @Test
    fun liquidBaseNeverDimsTheOrbCentre() {
        val atWing = MetaballLiquidTone.liquidBase(orb, accent, surfaceAlt, wingWeight = 1f)
        val atOrb = MetaballLiquidTone.liquidBase(orb, accent, surfaceAlt, wingWeight = 0f)

        assertTrue(
            "翼侧的液面亮度 ${atWing.luminance()} 不得把整块球体拉暗（球体 ${orb.luminance()}）",
            atWing.luminance() >= orb.luminance() * 0.85f,
        )
        assertEquals(
            "球心侧必须保持主球本身亮度",
            orb.luminance(),
            atOrb.luminance(),
            0.02f,
        )
    }

    @Test
    fun neckBridgeIsWiderThanOrbRadiusMidFlight() {
        val snapshot = MetaballFieldMath.evaluate(
            centerX = 192f,
            centerY = 150f,
            orbBaseRadiusPx = 44f,
            wingBaseRadiusPx = 28f,
            wingMaxOffsetPx = 96f,
            leftProgress = 0.5f,
            rightProgress = 0.5f,
            leftBeadProgress = 0.5f,
            rightBeadProgress = 0.5f,
            animationsEnabled = true,
            collapsing = false,
        )

        assertTrue("飞行中熔球层必须是激活的", snapshot.active)
        assertTrue(
            "smoothK ${snapshot.smoothK} 应落在收紧后的拉丝粘连带宽 [0.75, 0.95]×44dp 区间",
            snapshot.smoothK in (44f * 0.75f)..(44f * 0.95f),
        )
    }

    @Test
    fun iconsDoNotFloatBeforeTheSurfaceArrives() {
        assertEquals("翼面还没到，图标不许浮现", 0f, WingLiquidMotion.iconAlpha(0.55f), 0.001f)
        assertTrue(
            "临界点必须仍然几乎没有图标：${WingLiquidMotion.iconAlpha(0.64f)}",
            WingLiquidMotion.iconAlpha(0.64f) <= 0.05f,
        )
        assertEquals("落定后图标必须完全实心", 1f, WingLiquidMotion.iconAlpha(0.82f), 0.001f)

        var previous = -1f
        var progress = 0f
        while (progress <= 1f) {
            val alpha = WingLiquidMotion.iconAlpha(progress)
            assertTrue("iconAlpha 在 $progress 处不单调：$alpha < $previous", alpha >= previous - 1e-4f)
            previous = alpha
            progress += 0.01f
        }
    }
}
