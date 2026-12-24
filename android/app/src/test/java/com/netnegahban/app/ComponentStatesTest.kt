package com.netnegahban.app

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.netnegahban.app.ui.components.NnChip
import com.netnegahban.app.ui.components.NnGhostButton
import com.netnegahban.app.ui.components.NnLoadingButton
import com.netnegahban.app.ui.components.NnPrimaryButton
import com.netnegahban.app.ui.components.NnSecondaryButton
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fa-rIR-w411dp-h891dp-xhdpi")
class ComponentStatesTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun buttonsChipsAndLoadingStatesAreInteractiveOnlyWhenEnabled() {
        var primary = 0
        var secondary = 0
        var ghost = 0
        var loading = 0
        var chip = 0
        compose.setContent {
            NetNegahbanTheme(motionEnabled = false) {
                Column {
                    NnPrimaryButton(text = "اصلی", onClick = { primary++ })
                    NnSecondaryButton(text = "دوم", onClick = { secondary++ })
                    NnGhostButton(text = "ساده", onClick = { ghost++ })
                    NnLoadingButton(text = "در حال ذخیره", loading = true, onClick = { loading++ })
                    NnPrimaryButton(text = "غیرفعال", onClick = { primary++ }, enabled = false)
                    NnChip(text = "برچسب", selected = true, onClick = { chip++ })
                }
            }
        }
        compose.onNodeWithText("اصلی").assertIsDisplayed().performClick()
        compose.onNodeWithText("دوم").performClick()
        compose.onNodeWithText("ساده").performClick()
        compose.onNodeWithText("در حال ذخیره").assertIsDisplayed().assertIsNotEnabled().performClick()
        compose.onNodeWithText("غیرفعال").assertIsNotEnabled()
        compose.onNodeWithText("برچسب").performClick()
        compose.waitForIdle()
        assertEquals(1, primary)
        assertEquals(1, secondary)
        assertEquals(1, ghost)
        assertEquals(0, loading)
        assertEquals(1, chip)
    }
}
