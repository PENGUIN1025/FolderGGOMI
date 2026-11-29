package com.aggro1025.jeopda

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.aggro1025.jeopda.ads.UnlockAds
import com.aggro1025.jeopda.apps.AppGuard
import com.aggro1025.jeopda.data.AppPrefs
import com.aggro1025.jeopda.session.Bedtime
import java.time.ZonedDateTime
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BehaviorRegressionTest {
    @Test fun earnedAdCompletesUnlock() {
        assertEquals(UnlockAds.Result.DONE, UnlockAds.dismissalResult(true,1))
    }
    @Test fun closedAdCancelsUnlock() {
        assertEquals(UnlockAds.Result.CANCELLED, UnlockAds.dismissalResult(false,1))
    }
    @Test fun lateRewardCannotOverrideFailure() {
        val results = mutableListOf<UnlockAds.Result>()
        val finish = UnlockAds.once { results.add(it) }
        finish(UnlockAds.Result.FAILED)
        finish(UnlockAds.Result.DONE)
        assertEquals(listOf(UnlockAds.Result.FAILED),results)
    }
    @Test fun duplicateRewardCannotUnlockTwice() {
        val results = mutableListOf<UnlockAds.Result>()
        val finish = UnlockAds.once { results.add(it) }
        finish(UnlockAds.Result.DONE)
        finish(UnlockAds.Result.DONE)
        assertEquals(listOf(UnlockAds.Result.DONE),results)
    }
    @Test fun bedtimeSameDay() {
        val now = ZonedDateTime.parse("2026-11-30T22:00:00+09:00[Asia/Seoul]")
        assertEquals(now.plusHours(1),Bedtime.nextStart(now,1380,127))
    }
    @Test fun bedtimeSkipsUnselectedDays() {
        val now = ZonedDateTime.parse("2026-11-30T23:30:00+09:00[Asia/Seoul]")
        assertEquals(now.plusDays(7).minusMinutes(30),Bedtime.nextStart(now,1380,1))
    }
    @Test fun bedtimeReturnsExistingSessionOnlyWithinWindow() {
        assertTrue(Bedtime.shouldReturn(1100,1000,2000,900))
        assertFalse(Bedtime.shouldReturn(999,1000,2000,900))
        assertFalse(Bedtime.shouldReturn(2000,1000,2000,900))
        assertFalse(Bedtime.shouldReturn(1100,1000,2000,1001))
        assertFalse(Bedtime.shouldReturn(1100,1000,2000,null))
    }
    @Test fun notificationAndMenuCannotWhitelistBlockedApps() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val prefs = AppPrefs(context)
        val old = prefs.allowedNotifApps
        val oldSlot = prefs.slotPackage(6)
        try {
            prefs.allowedNotifApps = setOf("com.instagram.android","com.google.android.youtube","com.kakao.talk")
            prefs.setSlotPackage(6,"com.netflix.mediaclient")
            val allowed = AppGuard.allowedPackages(context)
            for (pkg in listOf("com.instagram.android","com.google.android.youtube","com.netflix.mediaclient"))
                assertFalse(pkg,AppGuard.isAllowed(pkg,allowed))
            assertTrue(AppGuard.isAllowed("com.kakao.talk",allowed))
            assertTrue(AppGuard.isAllowed(context.packageName,allowed))
        } finally {
            prefs.allowedNotifApps = old
            prefs.setSlotPackage(6,oldSlot)
        }
    }
}
