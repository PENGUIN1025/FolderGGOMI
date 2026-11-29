package com.aggro1025.jeopda.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.*
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aggro1025.jeopda.ui.folder.*
import com.aggro1025.jeopda.ui.theme.FolderTheme
import com.aggro1025.jeopda.ui.theme.ProvideFolderTheme
import org.junit.Rule
import org.junit.Test

class DeviceThemeTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun everyThemeRendersAndOpensMenu() {
        compose.mainClock.autoAdvance = false
        val theme = mutableStateOf(FolderTheme.CLASSIC)
        val screen = mutableStateOf<Screen>(Screen.Home)
        compose.setContent {
            JeopdaTheme {
                ProvideFolderTheme(theme.value) {
                    key(theme.value) {
                        FolderApp(screen.value, { screen.value = it }, previewMenu,
                            PreviewActions, KeyRouter(), devUnlock = true, contacts = previewContacts)
                    }
                }
            }
        }
        for (item in FolderTheme.entries) {
            compose.runOnIdle { theme.value = item; screen.value = Screen.Home }
            compose.mainClock.advanceTimeBy(200)
            compose.onNodeWithText("메뉴").assertIsDisplayed().performClick()
            compose.mainClock.advanceTimeBy(200)
            compose.onNodeWithText("열기").assertIsDisplayed()
            compose.onNodeWithText("카카오톡").assertIsDisplayed()
        }
    }
}
