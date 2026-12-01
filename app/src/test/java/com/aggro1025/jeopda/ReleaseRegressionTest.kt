package com.aggro1025.jeopda

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.aggro1025.jeopda.ads.UnlockAds
import com.aggro1025.jeopda.apps.AppGuard
import com.aggro1025.jeopda.apps.AppPolicy
import com.aggro1025.jeopda.data.AppPrefs
import com.aggro1025.jeopda.data.UnlockRules
import com.aggro1025.jeopda.session.Bedtime
import com.aggro1025.jeopda.ui.settings.usedMs
import com.aggro1025.jeopda.ui.settings.isEarly
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReleaseRegressionTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val today = LocalDate.of(2026, 11, 30)

    @Test fun dailyFreeQuota() {
        assertEquals(3, UnlockRules.FREE_PER_DAY)
        for (used in 0..4) assertEquals((3-used).coerceAtLeast(0), UnlockRules.freeRemaining(today.toString(),used,today))
        assertEquals(3, UnlockRules.freeRemaining(today.minusDays(1).toString(),3,today))
        assertEquals(0, UnlockRules.freeRemaining(today.plusDays(1).toString(),3,today))
        assertEquals(3, UnlockRules.freeRemaining(null,0,today))
    }

    @Test fun reasonValidation() {
        assertEquals(UnlockRules.ReasonCheck.TooShort(5), UnlockRules.checkReason("가 나 다 라 마"))
        assertEquals(UnlockRules.ReasonCheck.Repetitive, UnlockRules.checkReason("가 가 가 가 가 가"))
        assertEquals(UnlockRules.ReasonCheck.Ok, UnlockRules.checkReason("은행 업무 처리"))
    }

    @Test fun durationAndAds() {
        assertFalse(UnlockRules.isValidDuration(4))
        assertTrue(UnlockRules.isValidDuration(5))
        assertTrue(UnlockRules.isValidDuration(720))
        assertFalse(UnlockRules.isValidDuration(721))
        assertEquals(5, UnlockRules.MINUTE_STEP)
        assertEquals(1, UnlockAds.COUNT)
        assertEquals(60, UnlockRules.WAIT_SECONDS)
        assertEquals(listOf(30,10), UnlockRules.WARNING_MINUTES)
    }

    @Test fun blockedPackagesAndMessengerException() {
        for (pkg in AppPolicy.BLOCKLIST) assertNotNull(pkg, AppPolicy.menuBlockReason(context,pkg,emptySet()))
        for (pkg in listOf("com.sec.android.app.samsungapps", "com.skt.skaf.A000Z00040", "com.onestore.android"))
            assertNotNull(pkg,AppPolicy.menuBlockReason(context,pkg,emptySet()))
        assertEquals("웹 브라우저", AppPolicy.menuBlockReason(context,"example.browser",setOf("example.browser")))
        for (pkg in AppPolicy.MESSENGERS) assertNull(pkg,AppPolicy.menuBlockReason(context,pkg,setOf(pkg)))
    }

    @Test fun samsungPaymentWorksWithoutUsingMenuSlots() {
        val allowed = AppGuard.allowedPackages(context)
        for (pkg in listOf("com.samsung.android.spay", "com.samsung.android.spayfw")) {
            assertNull(AppPolicy.menuBlockReason(context, pkg, setOf(pkg)))
            assertTrue(AppGuard.isAllowed(pkg, allowed))
            assertFalse(AppPolicy.isNotificationAllowed(pkg, null, emptySet(), emptySet()))
        }
        assertFalse(AppGuard.isAllowed("com.samsung.android.spay.unrelated", allowed))
    }

    @Test fun playStoreRequiresMenuRegistrationForGeneralAccess() {
        val prefs = AppPrefs(context)
        val playStore = "com.android.vending"
        val slot = AppPrefs.USER_SLOTS.first()
        assertNull(AppPolicy.menuBlockReason(context, playStore, setOf(playStore)))
        assertFalse(AppGuard.isAllowed(playStore, AppGuard.allowedPackages(context)))

        prefs.allowedNotifApps = setOf(playStore)
        assertFalse(AppGuard.isAllowed(playStore, AppGuard.allowedPackages(context)))
        prefs.setSlotPackage(slot, playStore)
        assertTrue(AppGuard.isAllowed(playStore, AppGuard.allowedPackages(context)))
        prefs.setSlotPackage(slot, null)
        assertFalse(AppGuard.isAllowed(playStore, AppGuard.allowedPackages(context)))
    }

    @Test fun notificationPolicy() {
        assertTrue(AppPolicy.isNotificationAllowed("phone","call",emptySet(),emptySet()))
        assertTrue(AppPolicy.isNotificationAllowed("clock","alarm",emptySet(),emptySet()))
        assertTrue(AppPolicy.isNotificationAllowed("com.android.cellbroadcast",null,emptySet(),emptySet()))
        assertTrue(AppPolicy.isNotificationAllowed("chosen",null,emptySet(),setOf("chosen")))
        assertFalse(AppPolicy.isNotificationAllowed("com.instagram.android",null,emptySet(),emptySet()))
        assertEquals(3, AppPrefs.MAX_ALLOWED_NOTIF_APPS)
        assertEquals(4, AppPrefs.USER_SLOTS.count())
    }

    @Test fun historyDuration() {
        val at = 1_000_000L
        val e = AppPrefs.ReasonEntry(at,30,"FREE","은행 업무 처리")
        assertEquals(0L,usedMs(e,at-1))
        assertEquals(600_000L,usedMs(e,at+600_000))
        assertEquals(1_800_000L,usedMs(e,at+2_000_000))
        val early = e.copy(endedAt=at+300_000)
        assertEquals(300_000L,usedMs(early,at+2_000_000))
        assertTrue(isEarly(early))
        assertFalse(isEarly(e))
    }

    @Test fun bedtimeSettingsPersist() {
        try {
            Bedtime.save(context,true,1380,420,31)
            assertTrue(Bedtime.enabled(context))
            assertEquals(1380,Bedtime.start(context))
            assertEquals(420,Bedtime.end(context))
            assertEquals(31,Bedtime.days(context))
        } finally {
            Bedtime.save(context,false,1380,420,127)
        }
        assertFalse(Bedtime.enabled(context))
    }

    @Test fun invalidBedtimeRejected() {
        assertThrows(IllegalArgumentException::class.java) { Bedtime.save(context,true,420,420,127) }
        assertThrows(IllegalArgumentException::class.java) { Bedtime.save(context,true,1380,420,0) }
    }
}
