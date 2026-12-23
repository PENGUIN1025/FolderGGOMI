package com.aggro1025.jeopda.data

import android.content.Context
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MiniGamesSlotTest {
    private fun prefs(name: String): AppPrefs = AppPrefs(RuntimeEnvironment.getApplication().getSharedPreferences(name, Context.MODE_PRIVATE))

    @Test fun firstFreeSlotIsUsedWithoutOverwritingOrRecreatingRemovedGames() {
        val prefs = prefs("games-first-free")
        prefs.setSlotPackage(6, "example.maps")
        prefs.ensureMiniGamesSlot()
        assertEquals("example.maps", prefs.slotPackage(6))
        assertEquals(AppPrefs.MINI_GAMES, prefs.slotPackage(7))
        assertTrue(prefs.moveSlot(7, 18))
        prefs.ensureMiniGamesSlot()
        assertEquals(AppPrefs.MINI_GAMES, prefs.slotPackage(18))
        assertNull(prefs.slotPackage(7))
        prefs.setSlotPackage(18, null)
        prefs.ensureMiniGamesSlot()
        assertTrue(AppPrefs.USER_SLOTS.none { prefs.slotPackage(it) == AppPrefs.MINI_GAMES })
    }

    @Test fun fullMenusAndManualSelectionRemainSafe() {
        val prefs = prefs("games-full-menu")
        AppPrefs.USER_SLOTS.forEach { prefs.setSlotPackage(it, "example.app$it") }
        prefs.ensureMiniGamesSlot()
        AppPrefs.USER_SLOTS.forEach { assertEquals("example.app$it", prefs.slotPackage(it)) }
        prefs.setSlotPackage(6, AppPrefs.MINI_GAMES)
        prefs.setSlotPackage(8, AppPrefs.MINI_GAMES)
        assertNull(prefs.slotPackage(6))
        assertEquals(AppPrefs.MINI_GAMES, prefs.slotPackage(8))
    }
}
