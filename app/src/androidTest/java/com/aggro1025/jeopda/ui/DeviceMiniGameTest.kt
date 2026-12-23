package com.aggro1025.jeopda.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.aggro1025.jeopda.ui.folder.FolderApp
import com.aggro1025.jeopda.ui.folder.FolderKey
import com.aggro1025.jeopda.ui.folder.KeyRouter
import com.aggro1025.jeopda.ui.folder.PreviewActions
import com.aggro1025.jeopda.ui.folder.Screen
import com.aggro1025.jeopda.ui.folder.games.GameDifficulty
import com.aggro1025.jeopda.ui.folder.games.GameKind
import com.aggro1025.jeopda.ui.folder.previewMenu
import com.aggro1025.jeopda.ui.theme.FolderTheme
import com.aggro1025.jeopda.ui.theme.ProvideFolderTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DeviceMiniGameTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun allGamesRenderAndNavigateWithFolderKeys() {
        val current = mutableStateOf<Screen>(Screen.Menu())
        val router = KeyRouter()
        compose.mainClock.autoAdvance = false
        compose.setContent {
            JeopdaTheme {
                ProvideFolderTheme(FolderTheme.CLASSIC) {
                    FolderApp(current.value, { current.value = it }, previewMenu, PreviewActions, router, false)
                }
            }
        }
        fun press(key: FolderKey) {
            compose.runOnIdle { assertTrue(router.dispatch(key)) }
            compose.mainClock.advanceTimeBy(100)
            compose.waitForIdle()
        }
        fun capture(name: String) = compose.runOnIdle {
            val view = compose.activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            try {
                view.draw(Canvas(bitmap))
                val colors = mutableSetOf<Int>()
                for (y in 1..15) for (x in 1..11) {
                    colors += bitmap.getPixel(bitmap.width * x / 12, bitmap.height * y / 16)
                }
                assertTrue("$name must render visible game content", colors.size > 6)
                compose.activity.openFileOutput("$name.png", android.content.Context.MODE_PRIVATE).use {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
            } finally { bitmap.recycle() }
        }
        compose.mainClock.advanceTimeBy(100)
        press(FolderKey.HASH)
        assertTrue(current.value is Screen.Games)
        press(FolderKey.LEFT)
        assertEquals(GameDifficulty.EASY, (current.value as Screen.Games).difficulty)
        capture("mini_games_hub")
        for ((index, game) in GameKind.entries.withIndex()) {
            press(FolderKey.ofDigit(index + 1))
            assertEquals(game, (current.value as Screen.PlayGame).game)
            capture("mini_game_${game.name.lowercase()}")
            when (game) {
                GameKind.GOMOKU -> press(FolderKey.OK)
                GameKind.CHESS -> { press(FolderKey.OK); press(FolderKey.UP); press(FolderKey.OK) }
                GameKind.SNAKE -> { press(FolderKey.OK); compose.mainClock.advanceTimeBy(300); press(FolderKey.OK) }
                GameKind.SUDOKU -> press(FolderKey.D1)
                GameKind.BLOCKS -> { press(FolderKey.OK); press(FolderKey.UP); press(FolderKey.OK) }
            }
            press(FolderKey.SOFT_RIGHT) // 일시정지 창
            assertTrue(current.value is Screen.PlayGame)
            press(FolderKey.D3) // 게임 목록으로
            assertTrue(current.value is Screen.Games)
        }
        press(FolderKey.SOFT_RIGHT)
        assertTrue(current.value is Screen.Menu)
    }
}
