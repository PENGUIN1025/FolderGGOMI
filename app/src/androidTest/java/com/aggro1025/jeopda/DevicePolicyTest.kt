package com.aggro1025.jeopda

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import androidx.test.platform.app.InstrumentationRegistry
import com.aggro1025.jeopda.apps.AppGuard
import com.aggro1025.jeopda.data.AppPrefs
import com.aggro1025.jeopda.data.Clock
import com.aggro1025.jeopda.session.SmartSession
import com.aggro1025.jeopda.ui.theme.FolderTheme
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

class DevicePolicyTest {
    private fun isolated(block: (Context, AppPrefs) -> Unit) {
        val target = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "device_test_" + UUID.randomUUID()
        val context = object : ContextWrapper(target) {
            override fun getApplicationContext(): Context = this
            override fun getSharedPreferences(n: String?, mode: Int): SharedPreferences =
                target.getSharedPreferences(name, mode)
        }
        try { block(context, AppPrefs(context)) }
        finally { target.deleteSharedPreferences(name) }
    }

    @Test fun quotaAndRefillPersist() = isolated { c, p ->
        p.lastFreeDate = SmartSession.today(c).toString()
        p.freeUsedCount = 3
        assertEquals(0, SmartSession.freeRemainingToday(c))
        SmartSession.refillFreeToday(c)
        assertEquals(3, SmartSession.freeRemainingToday(c))
        assertEquals(0, AppPrefs(c).freeUsedCount)
        p.lastFreeDate = SmartSession.today(c).minusDays(1).toString()
        p.freeUsedCount = 3
        assertEquals(3, SmartSession.freeRemainingToday(c))
    }

    @Test fun persistedModeAndExpiry() = isolated { c, p ->
        p.smartEndAt = Clock.now(c) + 300000L
        p.smartBoot = Clock.bootCount(c)
        p.smartEndElapsed = Clock.elapsed() + 300000L
        assertTrue(SmartSession.isSmart(c))
        p.smartEndElapsed = Clock.elapsed() - 1L
        assertFalse(SmartSession.isSmart(c))
        p.smartEndAt = 0L
        assertEquals(0L, SmartSession.remainingMs(c))
    }

    @Test fun blockedPackagesCannotEnterAllowlist() = isolated { c, p ->
        p.allowedNotifApps = setOf("com.instagram.android", "com.kakao.talk")
        p.setSlotPackage(6, "com.google.android.youtube")
        val allowed = AppGuard.allowedPackages(c)
        assertFalse(AppGuard.isAllowed("com.instagram.android", allowed))
        assertFalse(AppGuard.isAllowed("com.google.android.youtube", allowed))
        assertTrue(AppGuard.isAllowed("com.kakao.talk", allowed))
    }

    @Test fun allThemeSelectionsPersistWithoutPurchase() = isolated { c, p ->
        for (theme in FolderTheme.entries) {
            p.themeId = theme.id
            assertEquals(theme, FolderTheme.current(AppPrefs(c)))
        }
        assertTrue(p.ownedProducts.isEmpty())
    }

    @Test fun rebootUsesPersistedWallDeadline() = isolated { c, p ->
        p.smartBoot = Clock.bootCount(c) xor 1
        p.smartEndElapsed = 0L
        p.smartEndAt = Clock.now(c) + 300000L
        assertTrue(SmartSession.remainingMs(c) in 1L..300000L)
        p.smartEndAt = Clock.now(c) - 1000L
        assertFalse(SmartSession.isSmart(c))
    }

    @Test fun rebootDoesNotResetDailyQuota() = isolated { c, p ->
        p.lastFreeDate = SmartSession.today(c).toString()
        p.freeUsedCount = 2
        p.smartBoot = Clock.bootCount(c) xor 1
        assertEquals(1, SmartSession.freeRemainingToday(c))
    }

    @Test fun refillTokenCannotGrantTwice() = isolated { c, p ->
        val day = SmartSession.today(c).toString()
        p.freeUsedCount = 3
        assertTrue(p.grantRefill("test-token", day))
        assertEquals(0, AppPrefs(c).freeUsedCount)
        assertTrue("test-token" in AppPrefs(c).grantedPurchaseTokens)
        p.freeUsedCount = 1
        assertFalse(AppPrefs(c).grantRefill("test-token", day))
        assertEquals(1, AppPrefs(c).freeUsedCount)
    }
}
