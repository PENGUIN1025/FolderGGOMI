package com.aggro1025.jeopda.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.aggro1025.jeopda.ui.folder.FolderApp
import com.aggro1025.jeopda.ui.folder.FolderKey
import com.aggro1025.jeopda.ui.folder.KeyRouter
import com.aggro1025.jeopda.ui.folder.PreviewActions
import com.aggro1025.jeopda.ui.folder.Screen
import com.aggro1025.jeopda.ui.folder.games.GameDifficulty
import com.aggro1025.jeopda.ui.folder.games.GameKind
import com.aggro1025.jeopda.ui.folder.previewContacts
import com.aggro1025.jeopda.ui.folder.previewMenu
import com.aggro1025.jeopda.ui.theme.FolderTheme
import com.aggro1025.jeopda.ui.theme.ProvideFolderTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * 모든 테마의 주요 화면을 한 번에 찍는다 (디자인 점검용).
 * 실행 후 app/build/screenshots/themes/ 에 "<테마>_<화면>.png"가 생긴다.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w384dp-h832dp-xxhdpi")
class AllThemeScreenshotTest {
    @get:Rule(order = 0)
    val testActivity: org.junit.rules.TestRule = ComposeTestActivityRule()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun capture(name: String) {
        // 별빛 테마 홈처럼 계속 움직이는 화면도 있어서 시계를 직접 넘긴다
        compose.mainClock.advanceTimeBy(600)
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        val dir = File("build/screenshots/themes").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
    }

    @Test fun everyThemeMainScreens() {
        val theme = mutableStateOf(FolderTheme.CLASSIC)
        val screen = mutableStateOf<Screen>(Screen.Home)
        val router = KeyRouter()
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                JeopdaTheme {
                    ProvideFolderTheme(theme.value) {
                        FolderApp(screen.value, { screen.value = it }, previewMenu, PreviewActions, router, true, previewContacts)
                    }
                }
            }
        }
        val shots = listOf(
            "1_home" to Screen.Home,
            "2_menu" to Screen.Menu(selected = 7),
            "3_unlock" to Screen.UnlockMethod(),
            "4_contacts" to Screen.Contacts(selected = 2),
            "5_games" to Screen.Games(8, 1, GameDifficulty.NORMAL),
        )
        for (t in FolderTheme.entries) {
            compose.runOnIdle { theme.value = t }
            for ((name, s) in shots) {
                compose.runOnIdle { screen.value = s }
                capture("${t.id}_$name")
            }
            compose.runOnIdle { screen.value = Screen.PlayGame(8, GameKind.CHESS, GameDifficulty.EASY) }
            capture("${t.id}_6_chess")
            compose.runOnIdle { router.dispatch(FolderKey.SOFT_RIGHT) }
            capture("${t.id}_7_pause")
            compose.runOnIdle { router.dispatch(FolderKey.SOFT_RIGHT) }
            compose.runOnIdle { screen.value = Screen.PlayGame(8, GameKind.SUDOKU, GameDifficulty.EASY) }
            capture("${t.id}_8_sudoku")
        }
    }
}
