package com.example.myapplication.agent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 图片 EXIF 方向变换、Alpha 白底扁平化与 Vision detail 参数策略单测（Phase RED）。
 */
class ImageOrientationPolicyTest {

    @Test
    fun exifOrientationMapsToExpectedDegreesAndHorizontalFlip() {
        assertEquals(90 to false, ImageAttachmentProcessor.orientationDegreesAndFlip(6)) // ORIENTATION_ROTATE_90
        assertEquals(180 to false, ImageAttachmentProcessor.orientationDegreesAndFlip(3)) // ORIENTATION_ROTATE_180
        assertEquals(270 to false, ImageAttachmentProcessor.orientationDegreesAndFlip(8)) // ORIENTATION_ROTATE_270
        assertEquals(0 to true, ImageAttachmentProcessor.orientationDegreesAndFlip(2)) // ORIENTATION_FLIP_HORIZONTAL
        assertEquals(0 to false, ImageAttachmentProcessor.orientationDegreesAndFlip(1)) // ORIENTATION_NORMAL
        assertEquals(180 to true, ImageAttachmentProcessor.orientationDegreesAndFlip(4)) // ORIENTATION_FLIP_VERTICAL
        assertEquals(90 to true, ImageAttachmentProcessor.orientationDegreesAndFlip(5)) // ORIENTATION_TRANSPOSE
        assertEquals(270 to true, ImageAttachmentProcessor.orientationDegreesAndFlip(7)) // ORIENTATION_TRANSVERSE
        assertEquals(0 to false, ImageAttachmentProcessor.orientationDegreesAndFlip(0)) // ORIENTATION_UNDEFINED
    }

    @Test
    fun alphaWhiteFlattenAppliesOnlyWhenTransparentImageTargetsOpaqueFormat() {
        assertTrue(ImageAttachmentProcessor.needsAlphaWhiteFlatten(hasAlpha = true, targetMimeType = "image/jpeg"))
        assertTrue(ImageAttachmentProcessor.needsAlphaWhiteFlatten(hasAlpha = true, targetMimeType = "image/jpg"))
        assertFalse(ImageAttachmentProcessor.needsAlphaWhiteFlatten(hasAlpha = false, targetMimeType = "image/jpeg"))
        assertFalse(ImageAttachmentProcessor.needsAlphaWhiteFlatten(hasAlpha = true, targetMimeType = "image/png"))
    }

    @Test
    fun imageDetailValueNormalizesAllowedOptionsAndFallsBackToAuto() {
        assertEquals("low", ImageAttachmentProcessor.imageDetailValue("low"))
        assertEquals("low", ImageAttachmentProcessor.imageDetailValue(" LOW "))
        assertEquals("high", ImageAttachmentProcessor.imageDetailValue("high"))
        assertEquals("high", ImageAttachmentProcessor.imageDetailValue("HIGH"))
        assertEquals("auto", ImageAttachmentProcessor.imageDetailValue("auto"))
        assertEquals("auto", ImageAttachmentProcessor.imageDetailValue(""))
        assertEquals("auto", ImageAttachmentProcessor.imageDetailValue("ultra"))
    }
}
