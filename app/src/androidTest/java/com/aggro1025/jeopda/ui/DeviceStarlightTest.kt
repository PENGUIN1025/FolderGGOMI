package com.aggro1025.jeopda.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import com.aggro1025.jeopda.ui.folder.StarlightScene
import com.aggro1025.jeopda.ui.folder.FolderKey
import com.aggro1025.jeopda.ui.folder.FolderPhone
import com.aggro1025.jeopda.ui.folder.HomeDisplay
import com.aggro1025.jeopda.ui.folder.PreviewScreen
import com.aggro1025.jeopda.ui.folder.Screen
import com.aggro1025.jeopda.ui.folder.SoftLabels
import com.aggro1025.jeopda.ui.settings.ThemeItem
import com.aggro1025.jeopda.ui.settings.ThemeScreen
import com.aggro1025.jeopda.ui.theme.FolderTheme
import com.aggro1025.jeopda.ui.theme.ProvideFolderTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class DeviceStarlightTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun idleAnimationMovesSkyAndCharactersWithoutTouch() {
        val selected = mutableStateOf(FolderTheme.STAR_FRIEND)
        val animated = mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent { StarlightScene(selected.value, Modifier.fillMaxSize(), animated.value) }

        fun capture(): android.graphics.Bitmap = compose.runOnIdle {
            val view = compose.activity.window.decorView
            android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888).also {
                view.draw(android.graphics.Canvas(it))
            }
        }
        fun changed(a: android.graphics.Bitmap, b: android.graphics.Bitmap, top: Int, bottom: Int): Boolean {
            for (y in top until bottom step 4) {
                for (x in a.width / 10 until a.width * 9 / 10 step 4) {
                    if (a.getPixel(x, y) != b.getPixel(x, y)) return true
                }
            }
            return false
        }
        for (theme in FolderTheme.entries.filter { it.starlight }) {
            compose.runOnIdle { selected.value = theme }
            compose.mainClock.advanceTimeBy(200)
            val first = capture()
            compose.mainClock.advanceTimeBy(1400)
            val second = capture()
            try {
                assertEquals("${theme.id}: sky animates", true, changed(first, second, first.height / 5, first.height * 2 / 3))
                assertEquals("${theme.id}: characters animate", true, changed(first, second, first.height * 3 / 4, first.height * 19 / 20))
                compose.activity.openFileOutput("${theme.id}_idle_1.png", android.content.Context.MODE_PRIVATE).use {
                    first.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
                }
                compose.activity.openFileOutput("${theme.id}_idle_2.png", android.content.Context.MODE_PRIVATE).use {
                    second.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
                }
            } finally {
                first.recycle()
                second.recycle()
            }
        }
        compose.runOnIdle { animated.value = false }
        compose.mainClock.advanceTimeBy(100)
        val paused = capture()
        compose.mainClock.advanceTimeBy(1400)
        val later = capture()
        try {
            assertEquals("paused scene stays still", true, paused.sameAs(later))
        } finally {
            paused.recycle()
            later.recycle()
        }
    }

    @Test fun menuKeepsTheHomePaperFrame() {
        val selected = mutableStateOf(FolderTheme.STAR_FRIEND)
        val screen = mutableStateOf<Screen>(Screen.Home)
        compose.setContent {
            ProvideFolderTheme(selected.value) {
                if (screen.value == Screen.Home) {
                    FolderPhone(null, SoftLabels("해제", "메뉴", "설정"), { screen.value = Screen.Menu() }, scene = true) {
                        HomeDisplay(3, true, {}, animateScene = false)
                    }
                } else PreviewScreen(screen.value)
            }
        }
        fun capture(name: String): android.graphics.Bitmap = compose.runOnIdle {
            val view = compose.activity.window.decorView
            val bitmap = android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(bitmap))
            compose.activity.openFileOutput("$name.png", android.content.Context.MODE_PRIVATE).use {
                bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
            }
            bitmap
        }
        for (theme in FolderTheme.entries.filter { it.starlight }) {
            compose.runOnIdle { selected.value = theme; screen.value = Screen.Home }
            val home = capture("${theme.id}_home")
            compose.runOnIdle { screen.value = Screen.Menu() }
            val menu = capture("${theme.id}_menu")
            try {
                assertFalse("${theme.id}: menu is visible", home.sameAs(menu))
                val x = home.width / 100
                val y = home.height / 4
                assertEquals(theme.id, home.getPixel(x, y), menu.getPixel(x, y))
                assertEquals(theme.id, home.getPixel(home.width - 1 - x, y), menu.getPixel(menu.width - 1 - x, y))
            } finally {
                home.recycle()
                menu.recycle()
            }
        }
    }

    @Test fun eachSceneReactsToItsPropsAndSharedGestures() {
        val selected = mutableStateOf(FolderTheme.STAR_FRIEND)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            Box(Modifier.fillMaxWidth()) {
                StarlightScene(selected.value, Modifier.fillMaxWidth().aspectRatio(360f / 232f).testTag("scene"))
            }
        }
        val node = compose.onNodeWithTag("scene")
        val targets = mapOf(
            FolderTheme.STAR_FRIEND to listOf(110f to 180f, 341f to 83f, 235f to 173f),
            FolderTheme.STAR_NAP to listOf(148f to 167f, 52f to 124f, 235f to 173f),
            FolderTheme.STAR_STORY to listOf(164f to 179f, 107f to 179f, 303f to 39f, 235f to 173f),
            FolderTheme.STAR_CATCH to listOf(200f to 113f, 233f to 174f),
        )
        val skyBodies = mapOf(
            FolderTheme.STAR_FRIEND to listOf(290f to 58f, 54f to 98f, 69f to 43f),
            FolderTheme.STAR_NAP to listOf(282f to 73f, 90f to 76f, 46f to 33f),
            FolderTheme.STAR_STORY to listOf(290f to 73f, 333f to 108f, 64f to 80f),
            FolderTheme.STAR_CATCH to listOf(89f to 61f, 296f to 46f, 41f to 29f),
        )
        for ((theme, props) in targets) {
            compose.runOnIdle { selected.value = theme }
            compose.mainClock.advanceTimeBy(100)
            fun changes(label: String, touch: () -> Unit) {
                val before = node.captureToImage().asAndroidBitmap()
                touch()
                compose.mainClock.advanceTimeBy(32)
                assertFalse("${theme.id}: $label", before.sameAs(node.captureToImage().asAndroidBitmap()))
            }
            val (planet, moon, star) = skyBodies.getValue(theme)
            for ((x, y) in props + listOf(star, moon, planet)) {
                changes("tap $x $y") {
                    node.performTouchInput { click(Offset(width * x / 360f, height * y / 232f)) }
                }
            }
            changes("constellation") {
                node.performTouchInput { longClick(Offset(width * star.first / 360f, height * star.second / 232f)) }
            }
            changes("planet drag") {
                node.performTouchInput { swipe(Offset(width * planet.first / 360f, height * planet.second / 232f), Offset(width * .62f, height * .39f)) }
            }
            compose.mainClock.advanceTimeBy(600)
            changes("planet drag into the upper paper corner") {
                node.performTouchInput {
                    swipe(Offset(width * planet.first / 360f, height * planet.second / 232f),
                        Offset(width * .99f, height * .01f))
                }
            }
            compose.mainClock.advanceTimeBy(600)
            changes("sky swipe") {
                node.performTouchInput { swipe(Offset(width * .49f, height * .12f), Offset(width * .35f, height * .32f)) }
            }
            changes("boy responds to a normal tap") {
                node.performTouchInput { click(Offset(width * 154f / 360f, height * 148f / 232f)) }
            }
            changes("pet fox") {
                node.performTouchInput {
                    swipe(Offset(width * 214f / 360f, height * 163f / 232f),
                        Offset(width * 247f / 360f, height * 185f / 232f))
                }
            }
            if (theme == FolderTheme.STAR_CATCH) {
                changes("gift to boy") {
                    node.performTouchInput { swipe(Offset(width * 200f / 360f, height * 113f / 232f), Offset(width * 155f / 360f, height * 167f / 232f)) }
                }
                changes("fox paw") {
                    node.performTouchInput { click(Offset(width * 230f / 360f, height * 173f / 232f)) }
                }
            }
        }
    }

    @Test fun allStarlightKeypadsMatchKkomiAndKkodolTouchBounds() {
        val selected = mutableStateOf(FolderTheme.KKOMI)
        val pressed = mutableListOf<FolderKey>()
        compose.setContent {
            ProvideFolderTheme(selected.value) {
                FolderPhone(null, SoftLabels("해제", "메뉴", "설정"), pressed::add, scene = true) {}
            }
        }

        fun measureAndTap() = compose.onAllNodes(hasClickAction()).let { keys ->
            val bounds = keys.fetchSemanticsNodes().map { it.boundsInRoot }
            assertEquals(21, bounds.size)
            compose.runOnIdle { pressed.clear() }
            bounds.indices.forEach { index -> keys[index].performTouchInput { click() } }
            val actions = compose.runOnIdle { pressed.toList() }
            assertEquals(21, actions.toSet().size)
            bounds to actions
        }

        val reference = measureAndTap()
        for (theme in listOf(FolderTheme.KKODOL) + FolderTheme.entries.filter { it.starlight }) {
            compose.runOnIdle { selected.value = theme }
            assertEquals(theme.id, reference, measureAndTap())
        }
    }

    @Test fun shopShowsInteractivePreviewAndPurchaseForUnownedTheme() {
        compose.mainClock.autoAdvance = false
        var requested: FolderTheme? = null
        compose.setContent {
            ThemeScreen(
                items = FolderTheme.entries.filter { it.starlight }.map { ThemeItem(it, false, false, null) },
                busy = false, onBack = {}, onRestore = {},
                onApply = { error("Preview granted ownership") }, onBuy = { requested = it },
            )
        }
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("별빛 여행").assertIsDisplayed()
        compose.onNodeWithText(FolderTheme.STAR_FRIEND.label).assertIsDisplayed().performClick()
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("₩4,900에 구매하기").assertIsDisplayed()
        compose.onNodeWithText("폴더폰 모드").assertIsDisplayed()
        compose.onNodeWithText("메뉴").assertIsDisplayed()
        compose.onNodeWithText("1", useUnmergedTree = true).assertIsDisplayed()
        compose.runOnIdle { assertEquals(null, requested) }
        compose.onNodeWithText("₩4,900에 구매하기").performClick()
        compose.runOnIdle { assertEquals(FolderTheme.STAR_FRIEND, requested) }
    }
}
