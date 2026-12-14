package com.aggro1025.jeopda.ui

import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import com.aggro1025.jeopda.ui.folder.ChickScene
import com.aggro1025.jeopda.ui.folder.GhostScene
import com.aggro1025.jeopda.ui.folder.KkomiRoom
import com.aggro1025.jeopda.ui.theme.CloudCatScene
import com.aggro1025.jeopda.ui.theme.FolderTheme
import com.aggro1025.jeopda.ui.theme.NajeonSansuScene
import com.aggro1025.jeopda.ui.theme.NajeonScene
import com.aggro1025.jeopda.ui.theme.NajeonTigerScene
import com.aggro1025.jeopda.ui.theme.ProvideFolderTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class DeviceThemeMotionTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun animatedScenesRenderDifferentFramesAndHandleTouches() {
        val theme = mutableStateOf(FolderTheme.PIXEL_CHICK)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            key(theme.value) {
                ProvideFolderTheme(theme.value) {
                    Box(Modifier.fillMaxSize().testTag("scene")) {
                        val modifier = Modifier.fillMaxSize()
                        when (theme.value) {
                            FolderTheme.PIXEL_CHICK -> ChickScene(modifier)
                            FolderTheme.LITTLE_GHOST -> GhostScene(modifier)
                            FolderTheme.CLOUD_CAT, FolderTheme.CLOUD_DOG -> CloudCatScene(modifier)
                            FolderTheme.NAJEON_CRANE -> NajeonScene(modifier)
                            FolderTheme.NAJEON_TIGER -> NajeonTigerScene(modifier)
                            FolderTheme.NAJEON_SANSU -> NajeonSansuScene(modifier)
                            FolderTheme.KKOMI, FolderTheme.KKODOL, FolderTheme.KKOMI_DUO -> KkomiRoom(theme.value, modifier)
                            else -> Unit
                        }
                    }
                }
            }
        }
        val failures = mutableListOf<String>()
        val reduced = android.provider.Settings.Global.getFloat(
            compose.activity.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f,
        ) == 0f
        for (item in FolderTheme.entries.filterNot { it == FolderTheme.CLASSIC || it == FolderTheme.PEARL_WHITE || it.starlight }) {
            compose.runOnIdle { theme.value = item }
            compose.mainClock.advanceTimeBy(250)
            val scene = compose.onNodeWithTag("scene")
            val before = scene.captureToImage().asAndroidBitmap()
            if (item != FolderTheme.PIXEL_CHICK && item != FolderTheme.NAJEON_TIGER) {
                SystemClock.sleep(260)
                compose.mainClock.advanceTimeBy(250)
                val same = before.sameAs(scene.captureToImage().asAndroidBitmap())
                if (reduced && (item.cloud || item.najeon)) {
                    if (!same) failures += "${item.id}: moved before touch with reduced motion"
                } else if (same) failures += "${item.id}: idle frames"
            }
            val beforeTouch = scene.captureToImage().asAndroidBitmap()
            scene.performTouchInput { click(Offset(centerX, height * 0.6f)) }
            SystemClock.sleep(370)
            compose.mainClock.advanceTimeBy(450)
            if (beforeTouch.sameAs(scene.captureToImage().asAndroidBitmap())) failures += "${item.id}: frames after tap"
            if (item.character) {
                val beforeDrag = scene.captureToImage().asAndroidBitmap()
                scene.performTouchInput {
                    swipe(Offset(width * 0.37f, height * 0.6f), Offset(width * 0.62f, height * 0.65f), 400)
                }
                compose.mainClock.advanceTimeBy(200)
                if (beforeDrag.sameAs(scene.captureToImage().asAndroidBitmap())) failures += "${item.id}: frames after drag"
            }
        }
        assertTrue(failures.joinToString(), failures.isEmpty())
    }
}
