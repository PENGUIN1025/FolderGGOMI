package com.aggro1025.jeopda.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import com.aggro1025.jeopda.ui.folder.WalletShortcutLayout
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w384dp-h832dp-xxhdpi")
class WalletShortcutTest {
    @get:Rule(order = 0) val activity: org.junit.rules.TestRule = ComposeTestActivityRule()
    @get:Rule(order = 1) val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun upwardSwipeAndButtonOpenWalletOnceEach() {
        var launches = 0
        compose.setContent {
            JeopdaTheme {
                WalletShortcutLayout(available = true, onOpen = { launches++ }) { Box(Modifier.fillMaxSize()) }
            }
        }

        val shortcut = compose.onNodeWithText("↑ 삼성페이")
        shortcut.performTouchInput {
            swipe(start = center, end = Offset(center.x, center.y - 72.dp.toPx()))
        }
        compose.runOnIdle { assertEquals(1, launches) }
        shortcut.performClick()
        compose.runOnIdle { assertEquals(2, launches) }
    }
}
