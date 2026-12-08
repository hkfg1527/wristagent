package com.example.myapplication.presentation.ui.chat

import android.content.ActivityNotFoundException
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.myapplication.presentation.ui.theme.WearMaterialTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MultimodalInputUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val validPngDataUrl =
        "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+ip1sAAAAASUVORK5CYII="

    @Test
    fun thumbnailStrip_rendersThumbnailsAndDispatchesPerItemRemoveIndex() {
        val removedIndices = mutableListOf<Int>()
        val images = listOf(validPngDataUrl, "data:image/jpeg;base64,invalid_fallback")

        composeTestRule.setContent {
            WearMaterialTheme {
                AttachedImageThumbnailStrip(
                    attachedImages = images,
                    onRemoveImage = { index -> removedIndices.add(index) },
                )
            }
        }

        composeTestRule.onNodeWithTag(MultimodalInputTestTags.THUMBNAIL_STRIP).assertIsDisplayed()
        composeTestRule.onNodeWithTag(MultimodalInputTestTags.thumbnailItem(0)).assertIsDisplayed()
        composeTestRule.onNodeWithTag(MultimodalInputTestTags.thumbnailItem(1)).assertIsDisplayed()
        composeTestRule.onNodeWithTag(MultimodalInputTestTags.removeImageButton(0)).performClick()
        composeTestRule.onNodeWithTag(MultimodalInputTestTags.removeImageButton(1)).performClick()

        assertEquals(listOf(0, 1), removedIndices)
    }

    @Test
    fun thumbnailStrip_emptyListOccupiesNoSpace() {
        composeTestRule.setContent {
            WearMaterialTheme {
                AttachedImageThumbnailStrip(
                    attachedImages = emptyList(),
                    onRemoveImage = {},
                )
            }
        }

        composeTestRule.onNodeWithTag(MultimodalInputTestTags.THUMBNAIL_STRIP).assertDoesNotExist()
    }

    @Test
    fun layoutPolicy_192dpCompactAndIme_keepsInputAndActionsInsideCard() {
        val normal192Spec = MultimodalDialogLayoutPolicy.compute(
            availableCardHeightDp = 153.6f,
            hasAttachments = true,
            hasSecondaryRow = true,
            imeVisible = false,
        )
        assertTrue(normal192Spec.fitsWithoutClipping)
        assertTrue(normal192Spec.inputMinHeightDp >= 24f)
        assertTrue(normal192Spec.actionButtonHeightDp >= 28f)
        assertTrue(normal192Spec.thumbnailStripHeightDp > 0f)
        assertTrue(normal192Spec.inputMinHeightDp + normal192Spec.totalRequiredNonInputDp <= 153.6f)

        val ime192Spec = MultimodalDialogLayoutPolicy.compute(
            availableCardHeightDp = 136f,
            hasAttachments = true,
            hasSecondaryRow = true,
            imeVisible = true,
        )
        assertTrue(ime192Spec.fitsWithoutClipping)
        assertTrue(ime192Spec.inputMinHeightDp >= 24f)
        assertTrue(ime192Spec.actionButtonHeightDp >= 28f)
        assertTrue(ime192Spec.inputMinHeightDp + ime192Spec.totalRequiredNonInputDp <= 136f)

        val noAttachmentSpec = MultimodalDialogLayoutPolicy.compute(
            availableCardHeightDp = 153.6f,
            hasAttachments = false,
            hasSecondaryRow = true,
            imeVisible = false,
        )
        assertEquals(0f, noAttachmentSpec.thumbnailStripHeightDp, 0.01f)
    }

    @Test
    fun launchSystemImagePickerSafe_handlesVisualMediaFallbackAndUnavailable() {
        var getContentCalledOnSuccess = false
        val primaryOutcome = launchSystemImagePickerSafe(
            launchVisualMedia = { /* succeeds */ },
            launchGetContent = { getContentCalledOnSuccess = true },
        )
        assertEquals(SystemImagePickerOutcome.LaunchedVisualMedia, primaryOutcome)
        assertFalse(getContentCalledOnSuccess)

        var getContentCalledOnFallback = false
        val fallbackOutcome = launchSystemImagePickerSafe(
            launchVisualMedia = { throw ActivityNotFoundException("No PickVisualMedia") },
            launchGetContent = { getContentCalledOnFallback = true },
        )
        assertEquals(SystemImagePickerOutcome.FellBackToGetContent, fallbackOutcome)
        assertTrue(getContentCalledOnFallback)

        val unavailableOutcome = launchSystemImagePickerSafe(
            launchVisualMedia = { throw ActivityNotFoundException("No PickVisualMedia") },
            launchGetContent = { throw ActivityNotFoundException("No GetContent") },
        )
        assertEquals(SystemImagePickerOutcome.Unavailable, unavailableOutcome)
    }

    @Test
    fun attachmentPickerSheet_showsAllThreePathsAndTriggersCallbacks() {
        var galleryClicked = false
        var attachedPhoneUrl: String? = null
        var attachedSampleUrl: String? = null

        composeTestRule.setContent {
            WearMaterialTheme {
                ImageAttachmentPickerSheet(
                    visible = true,
                    phonePushedImageDataUrl = validPngDataUrl,
                    onPickFromGallery = { galleryClicked = true },
                    onAttachPhonePushImage = { attachedPhoneUrl = it },
                    onAttachSampleImage = { attachedSampleUrl = it },
                    onDismiss = {},
                )
            }
        }

        composeTestRule.onNodeWithTag(MultimodalInputTestTags.PICKER_SHEET).assertIsDisplayed()
        composeTestRule.onNodeWithTag(MultimodalInputTestTags.PICKER_OPTION_GALLERY)
            .assertIsDisplayed()
            .performClick()
        composeTestRule.onNodeWithTag(MultimodalInputTestTags.PICKER_OPTION_PHONE_PUSH)
            .assertIsDisplayed()
            .performClick()
        composeTestRule.onNodeWithTag(MultimodalInputTestTags.PICKER_OPTION_SAMPLE)
            .assertIsDisplayed()
            .performClick()

        assertTrue(galleryClicked)
        assertEquals(validPngDataUrl, attachedPhoneUrl)
        assertTrue(attachedSampleUrl?.startsWith("data:image/") == true)
    }
}
