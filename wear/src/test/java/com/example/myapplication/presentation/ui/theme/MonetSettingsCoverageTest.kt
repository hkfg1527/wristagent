package com.example.myapplication.presentation.ui.theme

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.wear.compose.material3.ColorScheme
import com.example.myapplication.presentation.FakeSharedPreferences
import com.example.myapplication.presentation.ui.settings.AccentPreset
import com.example.myapplication.presentation.ui.settings.AppearanceBootstrap
import com.example.myapplication.presentation.ui.settings.AppearanceStore
import com.example.myapplication.presentation.ui.settings.WearAppearance
import com.example.myapplication.presentation.ui.settings.applyAccentPreset
import com.example.myapplication.presentation.ui.settings.applyMonetAccent
import com.example.myapplication.presentation.ui.settings.clearAccentOverride
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Monet 动态表面染色与「跟随表盘取色」覆盖清除契约（W3-A Phase RED）。
 */
class MonetSettingsCoverageTest {

    private lateinit var prefs: FakeSharedPreferences
    private lateinit var context: Context

    @Before
    fun setUp() {
        WearAppearance.reset()
        AppearanceBootstrap.reset()
        prefs = FakeSharedPreferences()
        context = FakeAppearanceContext(prefs)
    }

    @After
    fun tearDown() {
        WearAppearance.reset()
        AppearanceBootstrap.reset()
    }

    @Test
    fun monetSchemeKeepsPureBlackBackgroundAndTintsSurfaceAndContainersFromAccent() {
        val roseAccent = Color(0xFFFF6B9E)
        val mintAccent = Color(0xFF4ADE80)

        val roseScheme = monetSchemeOf(WearMaterialColorScheme, roseAccent)
        val mintScheme = monetSchemeOf(WearMaterialColorScheme, mintAccent)

        // Pure OLED black background preserved across accents
        assertEquals(Wear.Palette.Bg, roseScheme.background)
        assertEquals(Wear.Palette.Bg, mintScheme.background)
        assertEquals(roseAccent, roseScheme.primary)
        assertEquals(mintAccent, mintScheme.primary)

        val roseSlots = listOf(
            "surfaceContainerLow" to roseScheme.surfaceContainerLow,
            "surfaceContainer" to roseScheme.surfaceContainer,
            "surfaceContainerHigh" to roseScheme.surfaceContainerHigh,
            "primaryContainer" to roseScheme.primaryContainer,
            "secondaryContainer" to roseScheme.secondaryContainer,
            "tertiaryContainer" to roseScheme.tertiaryContainer,
        )
        roseSlots.forEach { (slot, color) ->
            assertNotEquals("$slot must not remain static cold slate Surface", Wear.Palette.Surface, color)
            assertNotEquals("$slot must not remain static cold slate SurfaceAlt", Wear.Palette.SurfaceAlt, color)
            assertNotEquals("$slot must stay distinct from pure black Bg", Wear.Palette.Bg, color)
            assertTrue(
                "$slot should carry visible Monet saturation (was ${hsvSaturation(color)})",
                hsvSaturation(color) >= 0.25f,
            )
        }

        // Rose-tinted surface/primary/secondary containers must shift toward red rather than cold blue slate
        listOf(
            "surfaceContainerLow" to roseScheme.surfaceContainerLow,
            "surfaceContainer" to roseScheme.surfaceContainer,
            "surfaceContainerHigh" to roseScheme.surfaceContainerHigh,
            "primaryContainer" to roseScheme.primaryContainer,
            "secondaryContainer" to roseScheme.secondaryContainer,
        ).forEach { (slot, color) ->
            assertTrue(
                "Rose $slot should be warm-tinted (red=${color.red}, green=${color.green}, blue=${color.blue})",
                color.red > color.green && color.red > color.blue,
            )
        }

        // Mint-tinted surface/primary/secondary containers must shift toward green
        listOf(
            "surfaceContainerLow" to mintScheme.surfaceContainerLow,
            "surfaceContainer" to mintScheme.surfaceContainer,
            "surfaceContainerHigh" to mintScheme.surfaceContainerHigh,
            "primaryContainer" to mintScheme.primaryContainer,
            "secondaryContainer" to mintScheme.secondaryContainer,
        ).forEach { (slot, color) ->
            assertTrue(
                "Mint $slot should be green-tinted (red=${color.red}, green=${color.green}, blue=${color.blue})",
                color.green > color.red && color.green > color.blue,
            )
        }

        // Surface container tonal hierarchy remains ordered from low -> mid -> high
        assertTrue(roseScheme.surfaceContainerLow.luminance() < roseScheme.surfaceContainer.luminance())
        assertTrue(roseScheme.surfaceContainer.luminance() < roseScheme.surfaceContainerHigh.luminance())

        // Diverse accents produce distinct container palettes
        assertNotEquals(roseScheme.surfaceContainer, mintScheme.surfaceContainer)
        assertNotEquals(roseScheme.secondaryContainer, mintScheme.secondaryContainer)
        assertNotEquals(roseScheme.tertiaryContainer, mintScheme.tertiaryContainer)
    }

    @Test
    fun monetSchemeUsesDynamicSchemeContainersWhileEnforcingPureBlackBackground() {
        val dynamicCoral = ColorScheme().copy(
            primary = Color(0xFFFFB4AB),
            primaryDim = Color(0xFF93000A),
            primaryContainer = Color(0xFF7D2228),
            onPrimaryContainer = Color(0xFFFFDAD6),
            secondary = Color(0xFFE7BDB8),
            secondaryContainer = Color(0xFF5D3F3B),
            tertiary = Color(0xFFE5C18D),
            tertiaryContainer = Color(0xFF5B431A),
            surfaceContainerLow = Color(0xFF231918),
            surfaceContainer = Color(0xFF2B201F),
            surfaceContainerHigh = Color(0xFF362A28),
            background = Color(0xFF1A1110),
        )

        val scheme = monetSchemeOf(
            base = WearMaterialColorScheme,
            accent = dynamicCoral.primary,
            dynamicScheme = dynamicCoral,
        )

        assertEquals(Wear.Palette.Bg, scheme.background)
        assertEquals(dynamicCoral.primary, scheme.primary)
        listOf(
            scheme.surfaceContainerLow,
            scheme.surfaceContainer,
            scheme.surfaceContainerHigh,
            scheme.primaryContainer,
            scheme.secondaryContainer,
            scheme.tertiaryContainer,
        ).forEach { color ->
            assertNotEquals(Wear.Palette.Surface, color)
            assertNotEquals(Wear.Palette.SurfaceAlt, color)
            assertTrue("Expected warm dynamic tint (red > blue) but got $color", color.red > color.blue)
            assertTrue("Expected visible saturation >= 0.25 but got ${hsvSaturation(color)}", hsvSaturation(color) >= 0.25f)
        }
        assertTrue(scheme.surfaceContainerLow.luminance() < scheme.surfaceContainer.luminance())
        assertTrue(scheme.surfaceContainer.luminance() < scheme.surfaceContainerHigh.luminance())
    }

    @Test
    fun clearAccentOverrideAndApplyMonetAccentRestoreDynamicWatchFaceColor() {
        applyAccentPreset(context, AccentPreset.ROSE)
        assertEquals(AccentPreset.ROSE.color, WearAppearance.accentOverride)
        assertEquals(AccentPreset.ROSE.color, AppearanceStore.of(context).accent())

        clearAccentOverride(context)
        assertNull("clearAccentOverride must clear runtime accentOverride", WearAppearance.accentOverride)
        assertNull("clearAccentOverride must clear persisted accentOverride", AppearanceStore.of(context).accent())

        applyAccentPreset(context, AccentPreset.AMBER)
        assertEquals(AccentPreset.AMBER.color, WearAppearance.accentOverride)

        applyMonetAccent(context)
        assertNull("applyMonetAccent must clear runtime accentOverride", WearAppearance.accentOverride)
        assertNull("applyMonetAccent must clear persisted accentOverride", AppearanceStore.of(context).accent())
    }

    private fun hsvSaturation(c: Color): Float {
        val max = maxOf(c.red, c.green, c.blue)
        val min = minOf(c.red, c.green, c.blue)
        return if (max <= 0f) 0f else (max - min) / max
    }

    private class FakeAppearanceContext(private val store: SharedPreferences) : ContextWrapper(null) {
        override fun getApplicationContext(): Context = this
        override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences = store
    }
}
