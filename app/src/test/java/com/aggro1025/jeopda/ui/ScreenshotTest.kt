package com.aggro1025.jeopda.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import com.aggro1025.jeopda.session.UnlockMethod
import com.aggro1025.jeopda.ui.folder.PreviewScreen
import com.aggro1025.jeopda.ui.folder.Screen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.aggro1025.jeopda.ui.settings.MenuLayoutEditor
import com.aggro1025.jeopda.ui.settings.NoCallbacks
import com.aggro1025.jeopda.ui.settings.SettingsCallbacks
import com.aggro1025.jeopda.ui.settings.SlotItem
import org.junit.Assert.assertEquals

/**
 * 폴더폰 화면을 이미지로 저장한다 (S23 Ultra와 비슷한 화면 크기).
 * ./gradlew testDebugUnitTest 실행 후 app/build/screenshots/ 에 PNG가 생긴다.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w384dp-h832dp-xxhdpi")
class ScreenshotTest {
    @get:Rule(order = 0)
    val testActivity: org.junit.rules.TestRule = ComposeTestActivityRule()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun shoot(name: String, screen: Screen) = shootContent(name) { PreviewScreen(screen) }

    private fun shootContent(name: String, content: @androidx.compose.runtime.Composable () -> Unit) {
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalInspectionMode provides true) {
                JeopdaTheme { content() }
            }
        }
        capture(name)
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(500)
        val view = compose.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        val dir = File("build/screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun home() = shoot("1_home", Screen.Home)

    @Test fun starlightMenuKeepsHomePaperMargins() {
        val themes = com.aggro1025.jeopda.ui.theme.FolderTheme.entries.filter { it.starlight }
        val theme = mutableStateOf(themes.first())
        val screen = mutableStateOf<Screen>(Screen.Home)
        shootContent("starlight_menu_initial") {
            com.aggro1025.jeopda.ui.theme.ProvideFolderTheme(theme.value) {
                if (screen.value == Screen.Home) {
                    com.aggro1025.jeopda.ui.folder.FolderPhone(null,
                        com.aggro1025.jeopda.ui.folder.SoftLabels("해제", "메뉴", "설정"), {}, scene = true) {
                        com.aggro1025.jeopda.ui.folder.HomeDisplay(3, true, {}, animateScene = false)
                    }
                } else PreviewScreen(screen.value)
            }
        }
        for (item in themes) {
            compose.runOnIdle { theme.value = item; screen.value = Screen.Home }
            capture("${item.id}_home")
            compose.runOnIdle { screen.value = Screen.Menu() }
            capture("${item.id}_menu")
            val home = android.graphics.BitmapFactory.decodeFile("build/screenshots/${item.id}_home.png")
            val menu = android.graphics.BitmapFactory.decodeFile("build/screenshots/${item.id}_menu.png")
            try {
                val x = home.width / 100
                val y = home.height / 4
                assertEquals("${item.id}: left paper margin", home.getPixel(x, y), menu.getPixel(x, y))
                assertEquals("${item.id}: right paper margin", home.getPixel(home.width - 1 - x, y),
                    menu.getPixel(menu.width - 1 - x, y))
            } finally {
                home.recycle()
                menu.recycle()
            }
        }
    }

    // 유료 테마: 구름 고양이
    private fun shootCat(name: String, screen: Screen) = shootContent(name) {
        com.aggro1025.jeopda.ui.theme.ProvideFolderTheme(com.aggro1025.jeopda.ui.theme.FolderTheme.CLOUD_CAT) { PreviewScreen(screen) }
    }
    @Test fun catHome() = shootCat("20_cat_home", Screen.Home)
    private fun shootNajeon(name: String, screen: Screen) = shootContent(name) {
        com.aggro1025.jeopda.ui.theme.ProvideFolderTheme(com.aggro1025.jeopda.ui.theme.FolderTheme.NAJEON_CRANE) { PreviewScreen(screen) }
    }
    @Test fun najeonHome() = shootNajeon("40_najeon_home", Screen.Home)
    @Test fun najeonMenu() = shootNajeon("41_najeon_menu", Screen.Menu(selected = 6))
    @Test fun najeonUnlockMethod() = shootNajeon("42_najeon_unlock_method", Screen.UnlockMethod())
    @Test fun najeonUnlockReason() = shootNajeon("43_najeon_unlock_reason", Screen.UnlockInput(com.aggro1025.jeopda.session.UnlockMethod.FREE, minutes = 90, step = 1))
    @Test fun najeonContacts() = shootNajeon("44_najeon_contacts", Screen.Contacts(selected = 2))
    @Test fun dogHome() = shootContent("32_dog_home") {
        com.aggro1025.jeopda.ui.theme.ProvideFolderTheme(com.aggro1025.jeopda.ui.theme.FolderTheme.CLOUD_DOG) { PreviewScreen(Screen.Home) }
    }
    @Test fun themeScreen() = shootContent("25_theme_screen") {
        val T = com.aggro1025.jeopda.ui.theme.FolderTheme.entries
        com.aggro1025.jeopda.ui.settings.ThemeScreen(
            items = listOf(
                com.aggro1025.jeopda.ui.settings.ThemeItem(T[0], owned = true, applied = false, price = null),
                com.aggro1025.jeopda.ui.settings.ThemeItem(T[1], owned = false, applied = false, price = "₩4,900"),
                com.aggro1025.jeopda.ui.settings.ThemeItem(T[2], owned = false, applied = false, price = "₩4,900"),
                com.aggro1025.jeopda.ui.settings.ThemeItem(T[3], owned = false, applied = false, price = "₩4,900"),
            ).let { l -> l.map { it } },
            busy = false, onBack = {}, onApply = {}, onBuy = {}, onRestore = {},
        )
    }
    @Test fun catMenu() = shootCat("21_cat_menu", Screen.Menu(selected = 6))
    @Test fun catUnlockMethod() = shootCat("22_cat_unlock_method", Screen.UnlockMethod())
    @Test fun catDialer() = shootCat("23_cat_dialer", Screen.Dialer("01012345678"))
    @Test fun catUnlockInput() = shootCat("26_cat_unlock_input", Screen.UnlockInput(com.aggro1025.jeopda.session.UnlockMethod.FREE))
    @Test fun catUnlockReason() = shootCat("27_cat_unlock_reason", Screen.UnlockInput(com.aggro1025.jeopda.session.UnlockMethod.FREE, minutes = 90, step = 1))
    @Test fun catUnlockWait() = shootCat("28_cat_unlock_wait", Screen.UnlockWait(30, "회사 메일 확인해야 해요", adFailed = true))
    @Test fun catUnlockAd() = shootCat("29_cat_unlock_ad", Screen.UnlockAd(30, "회사 메일 확인해야 해요"))
    @Test fun catContacts() = shootCat("30_cat_contacts", Screen.Contacts(selected = 2))
    @Test fun catBlocked() = shootCat("31_cat_blocked", Screen.Blocked("인스타그램"))
    @Test @Config(sdk = [35], qualifiers = "w360dp-h640dp-xxhdpi")
    fun catHomeSmall() = shootCat("24_cat_home_small", Screen.Home)
    @Test fun menu() = shoot("2_menu", Screen.Menu(selected = 6))
    @Test fun unlockMethod() = shoot("3_unlock_method", Screen.UnlockMethod())
    @Test fun unlockInput() = shoot("4_unlock_input", Screen.UnlockInput(UnlockMethod.FREE))
    @Test fun unlockInputReason() = shoot("4c_unlock_reason", Screen.UnlockInput(UnlockMethod.FREE, minutes = 90, step = 1))

    // 폴더폰 화면 안의 전화·연락처
    @Test fun dialer() = shoot("5_dialer", Screen.Dialer("01012345678"))
    @Test fun contacts() = shoot("6_contacts", Screen.Contacts(selected = 5))
    @Test fun contactsFiltered() = shoot("7_contacts_filtered", Screen.Contacts(keys = "4", selected = 1))

    // 세로가 짧은 폰 (메뉴 이름이 잘리지 않는지)
    @Test @Config(sdk = [35], qualifiers = "w360dp-h640dp-xxhdpi")
    fun menuSmallScreen() = shoot("8_menu_small_screen", Screen.Menu(selected = 6))

    @Test fun unlockWait() = shoot("10_unlock_wait", Screen.UnlockWait(30, "회사 메일 확인해야 해요", adFailed = true))
    @Test fun wheelPanel() = shootContent("14_wheel_time") {
        androidx.compose.foundation.layout.Box(
            androidx.compose.ui.Modifier.fillMaxSize().background(Lcd.body),
            contentAlignment = androidx.compose.ui.Alignment.Center,
        ) { com.aggro1025.jeopda.ui.folder.WheelTimePanel(127, {}, {}) }
    }
    @Test fun blocked() = shoot("13_blocked", Screen.Blocked("인스타그램"))
    @Test fun unlockAd() = shoot("12_unlock_ad", Screen.UnlockAd(30, "회사 메일 확인해야 해요"))

    @Test fun history() = shootContent("11_history") {
        val now = System.currentTimeMillis()
        com.aggro1025.jeopda.ui.settings.HistoryScreen(com.aggro1025.jeopda.ui.settings.previewHistory(now), now, onBack = {})
    }

    // 새 설정 화면
    @Test fun settingsDesign() = shootContent("9_settings_design") {
        com.aggro1025.jeopda.ui.settings.SettingsDesign(com.aggro1025.jeopda.ui.settings.previewSettingsFirstRun)
    }
    @Test fun settingsDesignPage2() = shootContent("9b_settings_apps") {
        com.aggro1025.jeopda.ui.settings.SettingsDesign(com.aggro1025.jeopda.ui.settings.previewSettingsFirstRun, page = 1)
    }


    @Test fun menuEditorMovesToAnotherPageAndCapturesBothScreens() {
        val items = mutableStateOf(listOf(
            SlotItem(1, "전화"), SlotItem(2, "문자"), SlotItem(3, "연락처"),
            SlotItem(4, "알람"), SlotItem(5, "카메라"), SlotItem(6, "지도"),
            SlotItem(7, "은행"), SlotItem(10, "갤러리"), SlotItem(11, "캘린더"),
            SlotItem(16, "메모"),
        ))
        var moved: Pair<Int, Int>? = null
        val callbacks = object : SettingsCallbacks by NoCallbacks {
            override fun onMoveSlot(from: Int, to: Int) {
                moved = from to to
                items.value = items.value.map { if (it.slot == from) it.copy(slot = to) else it }
            }
        }
        shootContent("menu-editor-page-1") {
            Column(Modifier.padding(16.dp)) { MenuLayoutEditor(items.value, editable = true, cb = callbacks) }
        }
        compose.onNodeWithText("앱 위치 옮기기").performClick()
        compose.onNodeWithText("6 지도").performClick()
        compose.onNodeWithText("2페이지").performClick()
        capture("menu-editor-page-2-target")
        compose.onNodeWithText("9 비어 있음").performClick()
        assertEquals(6 to 18, moved)
        compose.onNodeWithText("9 지도").assertExists()
        capture("menu-editor-page-2-complete")
    }

    // 해제 입력 전체 모습 (스크롤 없이 보이게 세로로 긴 화면)
    @Test @Config(sdk = [35], qualifiers = "w384dp-h1180dp-xxhdpi")
    fun unlockInputFull() = shoot("4b_unlock_input_full", Screen.UnlockInput(UnlockMethod.FREE))
}
