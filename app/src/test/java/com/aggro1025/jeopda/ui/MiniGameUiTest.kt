package com.aggro1025.jeopda.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.aggro1025.jeopda.ui.folder.FolderApp
import com.aggro1025.jeopda.ui.folder.FolderActions
import com.aggro1025.jeopda.ui.folder.FolderKey
import com.aggro1025.jeopda.ui.folder.KeyRouter
import com.aggro1025.jeopda.ui.folder.MenuEntry
import com.aggro1025.jeopda.ui.folder.PreviewActions
import com.aggro1025.jeopda.ui.folder.Screen
import com.aggro1025.jeopda.ui.folder.previewMenu
import com.aggro1025.jeopda.ui.folder.games.BlocksState
import com.aggro1025.jeopda.ui.folder.games.GameKind
import com.aggro1025.jeopda.ui.folder.games.GameRecords
import com.aggro1025.jeopda.ui.folder.games.GameSaves
import com.aggro1025.jeopda.ui.folder.games.toGameData
import com.aggro1025.jeopda.ui.folder.games.GameDifficulty
import com.aggro1025.jeopda.ui.folder.games.GameFeedbackPrefs
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w384dp-h832dp-xxhdpi")
class MiniGameUiTest {
    @get:Rule(order = 0) val activity: org.junit.rules.TestRule = ComposeTestActivityRule()
    @get:Rule(order = 1) val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun gomokuCanChooseSoloAfterPausingOnWhiteMode() {
        val screen = Screen.PlayGame(8, GameKind.GOMOKU, GameDifficulty.EASY)
        val router = KeyRouter()
        compose.setContent { JeopdaTheme { FolderApp(screen, {}, previewMenu, PreviewActions, router, false) } }
        compose.runOnIdle { router.dispatch(FolderKey.HASH) }
        compose.waitForIdle()
        compose.onNodeWithText("컴퓨터 선공 · 중앙키/판 터치로 시작").assertIsDisplayed()
        // The previous implementation started the computer's opening after 400 ms.
        compose.mainClock.advanceTimeBy(700)
        compose.waitForIdle()
        compose.onNodeWithText("컴퓨터 선공 · 중앙키/판 터치로 시작").assertIsDisplayed()
        compose.onNodeWithText("컴퓨터랑 하기").assertIsSelected()
        compose.onNodeWithText("혼자 하기").assertIsDisplayed().performClick().assertIsSelected()
        compose.onNodeWithText("컴퓨터랑 하기").assertIsNotSelected().performClick().assertIsSelected()
        compose.onNodeWithText("컴퓨터 선공 · 중앙키/판 터치로 시작").assertIsDisplayed()
    }

    @Test fun backOpensPauseWindowInsteadOfLeaving() {
        val screen = mutableStateOf<Screen>(Screen.PlayGame(8, GameKind.SNAKE, GameDifficulty.EASY))
        val router = KeyRouter()
        compose.setContent { JeopdaTheme { FolderApp(screen.value, { screen.value = it }, previewMenu, PreviewActions, router, false) } }
        compose.runOnIdle { router.dispatch(FolderKey.SOFT_RIGHT) }
        compose.waitForIdle()
        compose.onNodeWithText("일시정지").assertIsDisplayed()
        capture("mini_game_pause")
        org.junit.Assert.assertTrue(screen.value is Screen.PlayGame)
        // 한 번 더 뒤로 = 계속하기
        compose.runOnIdle { router.dispatch(FolderKey.SOFT_RIGHT) }
        compose.waitForIdle()
        compose.onAllNodesWithText("일시정지").assertCountEquals(0)
        org.junit.Assert.assertTrue(screen.value is Screen.PlayGame)
        compose.runOnIdle { router.dispatch(FolderKey.SOFT_RIGHT) }
        compose.waitForIdle()
        compose.onNodeWithText("3  게임 목록으로").performClick()
        compose.waitForIdle()
        org.junit.Assert.assertTrue(screen.value is Screen.Games)
    }

    @Test fun pausedGomokuCanResumeFromTheGameListAfterLeavingTheScreen() {
        val screen = mutableStateOf<Screen>(Screen.Games(8, difficulty = GameDifficulty.EASY))
        val router = KeyRouter()
        compose.setContent { JeopdaTheme { FolderApp(screen.value, { screen.value = it }, previewMenu, PreviewActions, router, false) } }

        compose.onNodeWithText("1  오목").performClick()
        compose.onNodeWithText("혼자 하기").performClick()
        compose.onNodeWithTag("mini_game_board").performTouchInput { click(center); advanceEventTime(400); click(center) } // 오목은 두 번 눌러 놓는다
        compose.onNodeWithContentDescription("오목판, 흑돌 1개, 백돌 0개").assertExists()
        compose.runOnIdle { router.dispatch(FolderKey.SOFT_RIGHT) }
        compose.onNodeWithText("기기에 저장됨").assertIsDisplayed()

        compose.runOnIdle { screen.value = Screen.Home }
        compose.waitForIdle()
        compose.runOnIdle { screen.value = Screen.Games(8) }
        compose.onNodeWithText("# 이어하기 · 오목 · 쉬움").assertIsDisplayed().performClick()
        compose.onNodeWithText("일시정지").assertIsDisplayed()
        compose.onNodeWithText("1  계속하기").performClick()
        compose.onNodeWithContentDescription("오목판, 흑돌 1개, 백돌 0개").assertExists()
        compose.onNodeWithText("백돌 차례 · 혼자 두기 · 1수").assertIsDisplayed()

        compose.runOnIdle { router.dispatch(FolderKey.SOFT_LEFT) }
        compose.onNodeWithContentDescription("오목판, 흑돌 0개, 백돌 0개").assertExists()
        compose.runOnIdle {
            org.junit.Assert.assertNull(GameSaves.read(compose.activity, screen.value as Screen.PlayGame))
        }
    }

    @Test fun blocksChallengeRestoresItsClockAndKeepsASeparateBest() {
        val play = Screen.PlayGame(8, GameKind.BLOCKS, GameDifficulty.NORMAL, timed = true)
        val board = BlocksState.start().copy(score = 250)
        org.junit.Assert.assertTrue(GameSaves.write(compose.activity, play, board.toGameData()
            .put("paused", false).put("remaining", 600_000_000L)))
        val screen = mutableStateOf<Screen>(Screen.Games(8))
        val router = KeyRouter()
        compose.setContent { JeopdaTheme { FolderApp(screen.value, { screen.value = it }, previewMenu, PreviewActions, router, false) } }

        compose.onNodeWithText("6  블록 2분 도전").performClick()
        compose.onNodeWithText("일시정지").assertIsDisplayed()
        compose.mainClock.advanceTimeBy(1200)
        compose.onNodeWithText("0:01 · 최고 0").assertExists()
        compose.onNodeWithText("1  계속하기").performClick()
        compose.mainClock.advanceTimeBy(800)
        compose.onNodeWithText("도전 완료 · 250점").assertIsDisplayed()
        compose.runOnIdle {
            val context = compose.activity
            org.junit.Assert.assertEquals(250, GameRecords.best(context, GameRecords.key(play.game, play.difficulty, "timed_score")))
            org.junit.Assert.assertNull(GameRecords.best(context, GameRecords.key(play.game, play.difficulty, "score")))
            org.junit.Assert.assertNull(GameSaves.read(context, play))
        }
    }

    @Test fun chessPiecesKeepMovingAfterTheFirstTurn() {
        val screen = Screen.PlayGame(8, GameKind.CHESS, GameDifficulty.EASY)
        val router = KeyRouter()
        compose.setContent { JeopdaTheme { FolderApp(screen, {}, previewMenu, PreviewActions, router, false) } }
        compose.onNodeWithText("혼자 하기").assertIsDisplayed().performClick().assertIsSelected()
        compose.onNodeWithText("컴퓨터랑 하기").performClick().assertIsSelected()
        fun tap(x: Int, y: Int) {
            compose.onNodeWithTag("mini_game_board").performTouchInput {
                click(androidx.compose.ui.geometry.Offset((x + .5f) * width / 8f, (y + .5f) * height / 8f))
            }
            compose.waitForIdle()
        }
        fun waitFor(text: String) = compose.waitUntil(15_000) {
            compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        tap(4, 6); tap(4, 4) // e2 → e4
        waitFor("1. e4 ")
        waitFor("내 차례")
        // 예전에는 여기서부터 처음 판 기준으로 수를 찾아서 기물이 움직이지 않았다
        tap(6, 7); tap(5, 5) // g1 → f3
        waitFor("2. Nf3")
        waitFor("내 차례")
        tap(5, 7); tap(2, 4) // f1 → c4
        waitFor("3. Bc4")
    }

    @Test fun menuPagesSwipeWithTheSameGridAndPageSpecificShortcuts() {
        val screen = mutableStateOf<Screen>(Screen.Menu())
        val router = KeyRouter()
        val opened = mutableListOf<Int>()
        val actions = object : FolderActions by PreviewActions {
            override fun openMenuSlot(slot: Int) { opened += slot }
        }
        val menu = (1..18).map { MenuEntry(it, "앱 $it", empty = true) }
        compose.setContent { JeopdaTheme { FolderApp(screen.value, { screen.value = it }, menu, actions, router, false) } }
        val pager = compose.onNodeWithTag("menu_pager")
        val firstPageBottom = compose.onNodeWithText("앱 9").fetchSemanticsNode().boundsInRoot.center.y
        pager.performTouchInput { swipeLeft() }
        compose.onNodeWithText("메뉴 2/2").assertIsDisplayed()
        val secondPageBottom = compose.onNodeWithText("앱 18").fetchSemanticsNode().boundsInRoot.center.y
        org.junit.Assert.assertEquals(firstPageBottom, secondPageBottom, 1f)
        compose.runOnIdle { router.dispatch(FolderKey.D1) }
        pager.performTouchInput { swipeRight() }
        compose.onNodeWithText("메뉴 1/2").assertIsDisplayed()
        compose.runOnIdle { router.dispatch(FolderKey.D1) }
        compose.runOnIdle { router.dispatch(FolderKey.SOFT_LEFT) }
        compose.onNodeWithText("메뉴 2/2").assertIsDisplayed()
        compose.onNodeWithText("앱 10").assertIsDisplayed().performClick()
        compose.runOnIdle { org.junit.Assert.assertEquals(listOf(10, 1, 10), opened) }
    }

    @Test fun miniGameIconOpensAssignedMenuSlot() {
        val screen = mutableStateOf<Screen>(Screen.Menu(8))
        val menu = previewMenu.filterNot { it.slot == 8 } + MenuEntry(8, "미니게임", miniGames = true)
        val actions = object : FolderActions by PreviewActions {
            override fun openMenuSlot(slot: Int) {
                if (slot == 8) screen.value = Screen.Games(slot)
            }
        }
        compose.setContent { JeopdaTheme { FolderApp(screen.value, { screen.value = it }, menu, actions, KeyRouter(), false) } }
        compose.onNodeWithText("미니게임").assertIsDisplayed()
        capture("mini_games_icon_menu")
        compose.onNodeWithText("미니게임").performClick()
        compose.waitForIdle()
        org.junit.Assert.assertEquals(Screen.Games(8), screen.value)
    }

    @Test fun gameHubSavesAndReopensEveryStandardGameThroughKeypad() {
        val screen = mutableStateOf<Screen>(Screen.Menu())
        val router = KeyRouter()
        compose.setContent { JeopdaTheme { FolderApp(screen.value, { screen.value = it }, previewMenu, PreviewActions, router, false) } }
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("# 미니게임").performClick()
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("미니게임").assertIsDisplayed()
        compose.onNodeWithText("쉬움").performClick()
        compose.mainClock.advanceTimeBy(100)
        capture("mini_games_hub")
        for ((index, game) in GameKind.entries.withIndex()) {
            compose.onNodeWithText("${index + 1}  ${game.title}").performClick()
            compose.mainClock.advanceTimeBy(100)
            compose.onNodeWithText("${game.title} · 쉬움").assertIsDisplayed()
            compose.onNodeWithTag("mini_game_board").assertIsDisplayed()
            if (game == GameKind.SUDOKU) {
                compose.waitUntil(5_000) {
                    compose.onAllNodesWithText("남은 칸", substring = true).fetchSemanticsNodes().isNotEmpty()
                }
            }
            if (game == GameKind.GOMOKU) {
                val bounds = compose.onNodeWithTag("mini_game_board").fetchSemanticsNode().boundsInRoot
                capture("mini_game_gomoku_before_touch")
                compose.onNodeWithTag("mini_game_board").performTouchInput { click(center); advanceEventTime(400); click(center) } // 오목은 두 번 눌러 놓는다
                compose.mainClock.advanceTimeBy(200)
                capture("mini_game_gomoku_after_touch")
                val before = android.graphics.BitmapFactory.decodeFile("build/screenshots/mini_game_gomoku_before_touch.png")
                val after = android.graphics.BitmapFactory.decodeFile("build/screenshots/mini_game_gomoku_after_touch.png")
                try {
                    val x = (bounds.center.x + bounds.width / 90).toInt()
                    val y = (bounds.center.y + bounds.height / 90).toInt()
                    org.junit.Assert.assertNotEquals("A stone appears at the tapped intersection", before.getPixel(x, y), after.getPixel(x, y))
                } finally { before.recycle(); after.recycle() }
            }
            // 한 수라도 진행한 판만 저장된다
            when (game) {
                GameKind.CHESS -> listOf(FolderKey.OK, FolderKey.UP, FolderKey.OK)
                GameKind.SUDOKU -> listOf(FolderKey.D1)
                GameKind.BLOCKS -> listOf(FolderKey.OK)
                GameKind.SNAKE -> emptyList() // 3·2·1을 다 세야 시작한 판이라 여기서는 시작하지 않는다
                GameKind.GOMOKU -> emptyList() // 위에서 판을 눌러 돌을 놓았다
            }.forEach { key -> compose.runOnIdle { router.dispatch(key) }; compose.mainClock.advanceTimeBy(100) }
            capture("mini_game_${game.name.lowercase()}")
            // 뒤로는 일시정지 창을 열고, 3번이 게임 목록으로 돌아간다
            compose.runOnIdle { router.dispatch(FolderKey.SOFT_RIGHT) }
            compose.mainClock.advanceTimeBy(100)
            compose.onNodeWithText("일시정지").assertIsDisplayed()
            org.junit.Assert.assertTrue(screen.value is Screen.PlayGame)
            compose.runOnIdle { router.dispatch(FolderKey.D3) }
            compose.mainClock.advanceTimeBy(100)
            compose.waitForIdle()
            org.junit.Assert.assertTrue(screen.value is Screen.Games)
            // 시작하지 않은 스네이크는 저장되지 않으므로 다시 열기 확인은 건너뛴다
            if (game == GameKind.SNAKE) continue
            compose.onNodeWithText("${index + 1}  ${game.title}").performClick()
            compose.onNodeWithText("기기에 저장됨").assertIsDisplayed()
            compose.onNodeWithTag("mini_game_board").assertExists()
            compose.runOnIdle { router.dispatch(FolderKey.D3) }
        }
        compose.runOnIdle { router.dispatch(FolderKey.SOFT_RIGHT) }
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("메뉴 1/2").assertIsDisplayed()
    }

    @Test fun gomokuNeedsTwoTapsOnTheSameSpotToPlaceAStone() {
        val screen = Screen.PlayGame(8, GameKind.GOMOKU, GameDifficulty.EASY)
        val router = KeyRouter()
        compose.setContent { JeopdaTheme { FolderApp(screen, {}, previewMenu, PreviewActions, router, false) } }
        compose.onNodeWithText("혼자 하기").performClick()
        val board = compose.onNodeWithTag("mini_game_board")
        board.performTouchInput { click(center) }
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("흑돌 차례 · 혼자 두기 · 0수").assertIsDisplayed() // 첫 터치는 겨냥만
        compose.onNodeWithText("같은 자리를 한 번 더 누르면 놓아요", substring = true).assertIsDisplayed()
        board.performTouchInput { click(center + androidx.compose.ui.geometry.Offset(width / 15f, 0f)) }
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("흑돌 차례 · 혼자 두기 · 0수").assertIsDisplayed() // 다른 자리를 누르면 옮기기만
        board.performTouchInput { click(center + androidx.compose.ui.geometry.Offset(width / 15f, 0f)) }
        compose.mainClock.advanceTimeBy(300)
        compose.onNodeWithText("백돌 차례 · 혼자 두기 · 1수").assertIsDisplayed()
    }

    @Test fun gamesHideTheNumberKeypadButTheGameListKeepsIt() {
        val screen = mutableStateOf<Screen>(Screen.Games(8, 1, GameDifficulty.EASY))
        val router = KeyRouter()
        compose.setContent { JeopdaTheme { FolderApp(screen.value, { screen.value = it }, previewMenu, PreviewActions, router, false) } }
        compose.mainClock.advanceTimeBy(100)
        compose.onAllNodesWithText("ㅅㅎ").assertCountEquals(1) // 게임 목록: 숫자 키(8 ㅅㅎ) 그대로
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("2  체스").performClick()
        // 키패드가 내려가는 모습을 몇 장 찍어 둔다 (keypad_slide_0 ~ 4)
        for (step in 0..4) {
            compose.mainClock.advanceTimeBy(if (step == 0) 16 else 90)
            capture("keypad_slide_$step")
            if (step == 1) compose.onAllNodesWithText("ㅅㅎ").assertCountEquals(1) // 내려가는 중에는 아직 보인다
        }
        compose.mainClock.autoAdvance = true
        compose.mainClock.advanceTimeBy(500)
        compose.onAllNodesWithText("ㅅㅎ").assertCountEquals(0) // 다 내려가면 숫자 키패드는 사라진다
        capture("mini_game_chess_no_number_keys")
        // 소프트키·방향키는 남아 있어서 뒤로 → 일시정지는 그대로
        compose.runOnIdle { router.dispatch(FolderKey.SOFT_RIGHT) }
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("일시정지").assertIsDisplayed()
        // 게임 목록으로 나오면 숫자 키패드가 다시 올라온다
        compose.runOnIdle { router.dispatch(FolderKey.D3) }
        compose.mainClock.advanceTimeBy(600)
        org.junit.Assert.assertTrue(screen.value is Screen.Games)
        compose.onAllNodesWithText("ㅅㅎ").assertCountEquals(1)
    }

    @Test fun leavingAnUntouchedGameDoesNotLeaveASave() {
        val screen = mutableStateOf<Screen>(Screen.Games(8, 1, GameDifficulty.EASY))
        val router = KeyRouter()
        compose.setContent { JeopdaTheme { FolderApp(screen.value, { screen.value = it }, previewMenu, PreviewActions, router, false) } }
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("2  체스").performClick()
        compose.mainClock.advanceTimeBy(100)
        compose.runOnIdle { router.dispatch(FolderKey.SOFT_RIGHT) } // 일시정지
        compose.runOnIdle { router.dispatch(FolderKey.D3) } // 게임 목록으로
        compose.mainClock.advanceTimeBy(100)
        compose.waitForIdle()
        org.junit.Assert.assertTrue(screen.value is Screen.Games)
        compose.onAllNodesWithText("# 이어하기", substring = true).assertCountEquals(0)
        compose.onNodeWithText("2  체스").performClick()
        compose.mainClock.advanceTimeBy(100)
        compose.onAllNodesWithText("일시정지").assertCountEquals(0)
    }

    @Test fun miniGameSoundSettingsOpenFromTheListAndThePauseWindow() {
        val context = compose.activity
        val screen = mutableStateOf<Screen>(Screen.Games(8, 1, GameDifficulty.EASY))
        val router = KeyRouter()
        compose.setContent { JeopdaTheme { FolderApp(screen.value, { screen.value = it }, previewMenu, PreviewActions, router, false) } }
        compose.mainClock.advanceTimeBy(100)
        val soundBefore = GameFeedbackPrefs.sound(context)
        val volumeBefore = GameFeedbackPrefs.volume(context)
        val buttonVolume = context.getSharedPreferences("jeopda_feedback", android.content.Context.MODE_PRIVATE).getInt("volume", 30)
        val buttonSound = context.getSharedPreferences("jeopda_feedback", android.content.Context.MODE_PRIVATE).getBoolean("sound", true)

        // 게임 목록: "* 소리" 버튼 (또는 * 키)
        compose.onNodeWithText("* 소리").performClick()
        compose.mainClock.advanceTimeBy(100)
        capture("mini_game_sound_settings")
        compose.onNodeWithTag("game_sound_settings").assertIsDisplayed()
        compose.runOnIdle { router.dispatch(FolderKey.D1) } // 효과음 켬/끔
        compose.runOnIdle { org.junit.Assert.assertEquals(!soundBefore, GameFeedbackPrefs.sound(context)) }
        compose.onNodeWithContentDescription("음량 줄이기").performClick()
        compose.runOnIdle { org.junit.Assert.assertEquals((volumeBefore - 10).coerceAtLeast(0), GameFeedbackPrefs.volume(context)) }
        // 버튼 효과음 설정과 따로 저장된다
        val buttons = context.getSharedPreferences("jeopda_feedback", android.content.Context.MODE_PRIVATE)
        org.junit.Assert.assertEquals(buttonVolume, buttons.getInt("volume", 30))
        org.junit.Assert.assertEquals(buttonSound, buttons.getBoolean("sound", true))
        compose.runOnIdle { router.dispatch(FolderKey.SOFT_RIGHT) } // 닫기
        compose.mainClock.advanceTimeBy(100)
        compose.onAllNodesWithTag("game_sound_settings").assertCountEquals(0)
        org.junit.Assert.assertTrue(screen.value is Screen.Games)

        // 게임 중: 뒤로 → 일시정지 창 → 4 소리·진동
        compose.onNodeWithText("2  체스").performClick()
        compose.mainClock.advanceTimeBy(100)
        compose.runOnIdle { router.dispatch(FolderKey.SOFT_RIGHT) }
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("4  소리·진동").performClick()
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithTag("game_sound_settings").assertIsDisplayed()
        val vibrationBefore = GameFeedbackPrefs.vibration(context)
        compose.runOnIdle { router.dispatch(FolderKey.D3) } // 진동 켬/끔
        compose.runOnIdle { org.junit.Assert.assertEquals(!vibrationBefore, GameFeedbackPrefs.vibration(context)) }
        capture("mini_game_sound_settings_pause")
        compose.runOnIdle { router.dispatch(FolderKey.SOFT_RIGHT) } // 설정 닫기 → 일시정지 창으로
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("일시정지").assertIsDisplayed()
        org.junit.Assert.assertTrue(screen.value is Screen.PlayGame)
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        try {
            view.draw(Canvas(bmp))
            File("build/screenshots").apply { mkdirs() }.resolve("$name.png").outputStream().use {
                bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        } finally { bmp.recycle() }
    }
}
