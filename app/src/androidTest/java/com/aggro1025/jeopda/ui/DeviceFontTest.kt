package com.aggro1025.jeopda.ui

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performSemanticsAction
import com.aggro1025.jeopda.ui.folder.FolderApp
import com.aggro1025.jeopda.ui.folder.KeyRouter
import com.aggro1025.jeopda.ui.folder.PreviewActions
import com.aggro1025.jeopda.ui.folder.Screen
import com.aggro1025.jeopda.ui.folder.previewMenu
import com.aggro1025.jeopda.ui.theme.FolderTheme
import com.aggro1025.jeopda.ui.theme.ProvideFolderTheme
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aggro1025.jeopda.ui.settings.SettingsDesign
import com.aggro1025.jeopda.ui.settings.previewSettingsFirstRun
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class DeviceFontTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun screenStyleSelectsAndPersistsBundledFonts() {
        val preferences = compose.activity.getSharedPreferences(AppFont.PREFERENCES, Context.MODE_PRIVATE)
        val previous = preferences.getString(AppFont.KEY, null)
        val previousSize = preferences.getString(AppTextSize.KEY, null)
        preferences.edit().remove(AppFont.KEY).remove(AppTextSize.KEY).commit()
        var appliedScale = 0f
        try {
            compose.setContent {
                JeopdaTheme {
                    val scale = LocalDensity.current.fontScale
                    SideEffect { appliedScale = scale }
                    androidx.compose.foundation.layout.Column {
                        Text("현재 글꼴 선택 " + LocalAppFont.current.id)
                        SettingsDesign(previewSettingsFirstRun.copy(setupDone = true))
                    }
                }
            }
            compose.onNodeWithText("화면 스타일").performScrollTo().performClick()
            val systemScale = compose.runOnIdle { appliedScale }
            for (size in AppTextSize.entries.reversed()) {
                val matcher = compose.onNodeWithText(size.title)
                matcher.performScrollTo().performClick()
                compose.onNodeWithText(size.title).assertIsSelected()
                assertEquals(size, AppTextSize.read(preferences))
                assertEquals(systemScale * size.multiplier, compose.runOnIdle { appliedScale }, 0.001f)
            }
            for (font in AppFont.entries.drop(1) + AppFont.SYSTEM) {
                val option = compose.onNodeWithText(font.title)
                option.performScrollTo().performClick()
                compose.onNodeWithText(font.title).assertIsSelected()
                compose.onNodeWithText("현재 글꼴 선택 " + font.id).assertExists()
                assertEquals(font, AppFont.read(preferences))
            }
        } finally {
            preferences.edit().putString(AppFont.KEY, previous).putString(AppTextSize.KEY, previousSize).commit()
        }
    }

    @Test fun largestSizeKeepsHomeLabelsReadable() {
        val preferences = compose.activity.getSharedPreferences(AppFont.PREFERENCES, Context.MODE_PRIVATE)
        val previous = preferences.getString(AppFont.KEY, null)
        val previousSize = preferences.getString(AppTextSize.KEY, null)
        preferences.edit().putString(AppFont.KEY, AppFont.NANUM_GOTHIC.id)
            .putString(AppTextSize.KEY, AppTextSize.EXTRA_LARGE.id).commit()
        val theme = mutableStateOf(FolderTheme.CLASSIC)
        compose.mainClock.autoAdvance = false
        try {
            compose.setContent {
                JeopdaTheme {
                    ProvideFolderTheme(theme.value) {
                        FolderApp(Screen.Home, {}, previewMenu, PreviewActions, KeyRouter(), devUnlock = false)
                    }
                }
            }
            val clockText = Regex("""\d{1,2}:\d{2}""")
            val clock = SemanticsMatcher("clock text") { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.any { clockText.containsMatchIn(it.text) } == true
            }
            for (item in listOf(FolderTheme.CLASSIC, FolderTheme.KKODOL, FolderTheme.CLOUD_CAT, FolderTheme.STAR_STORY)) {
                compose.runOnIdle { theme.value = item }
                compose.mainClock.advanceTimeBy(200)
                for (label in listOf("폴더폰 모드", "메뉴", "해제", "설정", "1")) {
                    assertTextFits("$item: $label", compose.onNodeWithText(label, useUnmergedTree = true))
                }
                val clocks = compose.onAllNodes(clock, useUnmergedTree = true)
                val count = clocks.fetchSemanticsNodes().size
                assertFalse("$item: clock missing", count == 0)
                repeat(count) { assertTextFits("$item: clock", clocks[it]) }
            }
        } finally {
            preferences.edit().putString(AppFont.KEY, previous).putString(AppTextSize.KEY, previousSize).commit()
        }
    }


    private fun assertTextFits(label: String, node: SemanticsNodeInteraction) {
        node.assertIsDisplayed()
        val layouts = mutableListOf<TextLayoutResult>()
        node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        assertEquals(label, 1, layouts.size)
        val layout = layouts.single()
        val actualRight = (0 until layout.lineCount).maxOf { layout.getLineRight(it) }
        val actualBottom = layout.getLineBottom(layout.lineCount - 1)
        assertFalse(
            "$label, drawn=${actualRight}x${actualBottom}, box=${layout.size}",
            actualRight > layout.size.width + 1f || actualBottom > layout.size.height + 1f,
        )
    }

}
