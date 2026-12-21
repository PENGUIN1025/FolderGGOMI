package com.aggro1025.jeopda

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import androidx.test.core.app.ApplicationProvider
import com.aggro1025.jeopda.ads.UnlockAds
import com.aggro1025.jeopda.apps.AppGuard
import com.aggro1025.jeopda.apps.AppPolicy
import com.aggro1025.jeopda.apps.Apps
import com.aggro1025.jeopda.apps.BuiltIn
import com.aggro1025.jeopda.billing.RefillBilling
import com.aggro1025.jeopda.data.AppPrefs
import com.aggro1025.jeopda.data.UnlockRules
import com.aggro1025.jeopda.session.Bedtime
import com.aggro1025.jeopda.ui.folder.Screen
import com.aggro1025.jeopda.ui.settings.usedMs
import com.aggro1025.jeopda.ui.settings.isEarly
import java.time.LocalDate
import com.aggro1025.jeopda.ui.theme.FolderTheme
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReleaseRegressionTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val today = LocalDate.of(2026, 11, 30)

    @Test fun purchaseAlreadyRestoredStillCountsAsSuccess() {
        // 복구가 먼저 반영했어도(이미 가진 테마, 이미 반영된 토큰) 성공 문구
        assertEquals(RefillBilling.Result.THEME_OWNED, RefillBilling.outcome(setOf("theme_cloud_cat"), emptySet(), setOf("theme_cloud_cat"), emptySet(), false))
        assertEquals(RefillBilling.Result.REFILLED, RefillBilling.outcome(emptySet(), setOf("tok"), emptySet(), setOf("tok"), false))
        // 저장에 실패해 반영되지 않았으면 성공으로 보지 않는다
        assertEquals(RefillBilling.Result.ERROR, RefillBilling.outcome(emptySet(), setOf("tok"), emptySet(), emptySet(), false))
        assertEquals(RefillBilling.Result.PENDING, RefillBilling.outcome(emptySet(), emptySet(), emptySet(), emptySet(), true))
    }

    @Test fun failedRefillWriteRollsBackInMemoryStateAndCanBeRetried() {
        val backing = context.getSharedPreferences("failed_refill_test", Context.MODE_PRIVATE)
        backing.edit().clear().commit()
        var failNextCommit = false
        val storage = object : SharedPreferences by backing {
            override fun edit(): SharedPreferences.Editor {
                val editor = backing.edit()
                return object : SharedPreferences.Editor by editor {
                    override fun commit(): Boolean {
                        val saved = editor.commit()
                        if (!failNextCommit) return saved
                        failNextCommit = false
                        return false
                    }
                }
            }
        }
        val prefs = AppPrefs(storage)
        prefs.lastFreeDate = today.toString()
        prefs.freeUsedCount = 3
        prefs.grantedPurchaseTokens = setOf("previous")

        failNextCommit = true
        assertFalse(prefs.grantRefill("new", today.plusDays(1).toString()))
        assertEquals(today.toString(), prefs.lastFreeDate)
        assertEquals(3, prefs.freeUsedCount)
        assertEquals(setOf("previous"), prefs.grantedPurchaseTokens)
        assertEquals(RefillBilling.Result.ERROR, RefillBilling.outcome(
            emptySet(), setOf("new"), emptySet(), prefs.grantedPurchaseTokens, false,
        ))

        assertTrue(prefs.grantRefill("new", today.plusDays(1).toString()))
        assertEquals(0, prefs.freeUsedCount)
        assertEquals(setOf("previous", "new"), prefs.grantedPurchaseTokens)
    }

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
        assertFalse(UnlockRules.isValidDuration(0))
        assertTrue(UnlockRules.isValidDuration(1))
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

    @Test fun playStoreWorksWithoutMenuOrNotificationRegistration() {
        val prefs = AppPrefs(context)
        val playStore = "com.android.vending"
        AppPrefs.USER_SLOTS.forEach { assertNull(prefs.slotPackage(it)) }
        assertTrue(prefs.allowedNotifApps.isEmpty())

        assertNull(AppPolicy.menuBlockReason(context, playStore, setOf(playStore)))
        val allowed = AppGuard.allowedPackages(context)
        assertTrue(AppGuard.isAllowed(playStore, allowed))
        assertFalse(AppGuard.isAllowed("com.sec.android.app.samsungapps", allowed))
        assertFalse(AppPolicy.isNotificationAllowed(playStore, null, emptySet(), emptySet()))
    }

    @Test fun builtInPhoneMessagesAndClockNotificationsNeedNoUserSlot() {
        val base = AppPolicy.baseAllowedPackages(context)
        for (pkg in listOf(
            "com.samsung.android.dialer", "com.samsung.android.messaging", "com.sec.android.app.clockpackage",
            "com.google.android.dialer", "com.google.android.apps.messaging", "com.google.android.deskclock",
        )) {
            assertTrue(pkg, AppPolicy.isNotificationAllowed(pkg, null, base, emptySet()))
        }
        assertFalse(AppPolicy.isNotificationAllowed("com.kakao.talk", "msg", base, emptySet()))
    }

    @Test fun notificationPolicy() {
        assertTrue(AppPolicy.isNotificationAllowed("phone","call",emptySet(),emptySet()))
        assertTrue(AppPolicy.isNotificationAllowed("clock","alarm",emptySet(),emptySet()))
        assertTrue(AppPolicy.isNotificationAllowed("com.android.cellbroadcast",null,emptySet(),emptySet()))
        assertTrue(AppPolicy.isNotificationAllowed("chosen",null,emptySet(),setOf("chosen")))
        assertFalse(AppPolicy.isNotificationAllowed("com.instagram.android",null,emptySet(),emptySet()))
        assertEquals(3, AppPrefs.MAX_ALLOWED_NOTIF_APPS)
    }

    @Test fun menuPagesPreserveExistingSlotsAndUseLocalNumberKeys() {
        val first = Screen.Menu()
        val second = first.otherPage()
        assertEquals((1..18).toList(), Screen.Menu.PAGES.flatten())
        assertEquals((1..18).toList(), (BuiltIn.entries.map { it.slot } + AppPrefs.USER_SLOTS).sorted())
        assertEquals(listOf(6, 7, 8, 9, 11, 12, 13, 14, 15, 16, 17, 18), AppPrefs.USER_SLOTS)
        assertEquals(9, first.slotForKey(9))
        assertEquals(BuiltIn.GALLERY.slot, second.slotForKey(1))
        assertEquals(12, second.slotForKey(3))
        assertEquals(15, second.slotForKey(6))
        assertEquals(16, second.slotForKey(7))
        assertEquals(17, second.slotForKey(8))
        assertEquals(18, second.slotForKey(9))
        assertNull(second.slotForKey(0))
        assertEquals(second, Screen.Menu(9).move(1))
        assertEquals(first, second.otherPage())
        assertEquals(9, second.move(-1).selected)
    }

    @Test fun menuAppsMoveAcrossPagesAndSwapWithoutReplacingBuiltIns() {
        val prefs = AppPrefs(context)
        prefs.setSlotPackage(6, "example.maps")
        prefs.setSlotPackage(16, "example.notes")
        assertTrue(prefs.moveSlot(6, 18))
        assertNull(prefs.slotPackage(6))
        assertEquals("example.maps", prefs.slotPackage(18))
        assertTrue(prefs.moveSlot(18, 16))
        assertEquals("example.maps", prefs.slotPackage(16))
        assertEquals("example.notes", prefs.slotPackage(18))
        assertFalse(prefs.moveSlot(18, BuiltIn.GALLERY.slot))
        assertFalse(prefs.moveSlot(6, 18))
        assertEquals("example.notes", prefs.slotPackage(18))
    }

    @Test fun starlightThemesUseExistingPremiumOwnershipInBothBuildTypes() {
        val prefs = AppPrefs(context)
        val products = mapOf(
            FolderTheme.STAR_FRIEND to "theme_star_friend",
            FolderTheme.STAR_NAP to "theme_star_nap",
            FolderTheme.STAR_STORY to "theme_star_story",
            FolderTheme.STAR_CATCH to "theme_star_catch",
        )
        val existingOwned = FolderTheme.entries.filter { !it.starlight }.mapNotNull { it.productId }.toSet()
        try {
            for ((theme, product) in products) {
                assertEquals(product, theme.productId)
                assertEquals("₩4,900", theme.fallbackPrice)
                assertTrue(theme.paid)
                assertTrue(product in RefillBilling.THEME_PRODUCTS)
                prefs.themeId = theme.id
                prefs.ownedProducts = existingOwned
                assertEquals(BuildConfig.DEBUG, FolderTheme.owned(prefs, theme))
                assertEquals(if (BuildConfig.DEBUG) theme else FolderTheme.CLASSIC, FolderTheme.current(prefs))

                prefs.ownedProducts = existingOwned + product
                assertTrue(FolderTheme.owned(prefs, theme))
                assertEquals(theme, FolderTheme.current(AppPrefs(context)))
                assertEquals(RefillBilling.Result.THEME_OWNED,
                    RefillBilling.outcome(setOf(product), emptySet(), prefs.ownedProducts, emptySet(), false))
                assertTrue(FolderTheme.entries.filter { it.productId in existingOwned }
                    .all { FolderTheme.owned(prefs, it) })
                for (other in products.keys - theme) {
                    assertEquals(BuildConfig.DEBUG, FolderTheme.owned(prefs, other))
                }
            }
        } finally {
            prefs.themeId = FolderTheme.CLASSIC.id
            prefs.ownedProducts = emptySet()
        }
    }

    @Test fun retiredTigerThemeRemainsAvailableToPastBuyers() {
        val prefs = AppPrefs(context)
        val tiger = FolderTheme.NAJEON_TIGER
        prefs.themeId = tiger.id
        prefs.ownedProducts = emptySet()
        assertFalse(tiger in FolderTheme.availableThemes(prefs))
        assertEquals(FolderTheme.CLASSIC, FolderTheme.current(prefs))

        prefs.ownedProducts = setOf(requireNotNull(tiger.productId))
        assertTrue(tiger in FolderTheme.availableThemes(prefs))
        assertEquals(tiger, FolderTheme.current(prefs))
    }

    private fun installTestApp(pkg: String, category: Int = ApplicationInfo.CATEGORY_UNDEFINED) {
        shadowOf(context.packageManager).installPackage(PackageInfo().apply {
            packageName = pkg
            applicationInfo = ApplicationInfo().apply {
                packageName = pkg
                this.category = category
            }
        })
    }

    @Test fun builtInGalleryAndExtraUserSlotsAreAllowedInFolderMode() {
        val gallery = "com.sec.android.gallery3d"
        val bank = "example.bank"
        val education = "example.education"
        val social = "example.social"
        installTestApp(gallery, ApplicationInfo.CATEGORY_IMAGE)
        installTestApp(bank)
        installTestApp(education, ApplicationInfo.CATEGORY_PRODUCTIVITY)
        installTestApp(social, ApplicationInfo.CATEGORY_SOCIAL)

        assertEquals(gallery, Apps.builtInPackage(context, BuiltIn.GALLERY))
        assertNull(AppPolicy.menuBlockReason(context, bank, emptySet()))
        assertNull(AppPolicy.menuBlockReason(context, education, emptySet()))
        assertEquals("소셜 앱", AppPolicy.menuBlockReason(context, social, emptySet()))
        assertNotNull(AppPolicy.menuBlockReason(context, "com.reddit.frontpage", emptySet()))

        AppPrefs(context).apply {
            setSlotPackage(6, bank)
            setSlotPackage(18, education)
            setSlotPackage(12, social)
        }
        val allowed = AppGuard.allowedPackages(context)
        assertTrue(AppGuard.isAllowed(gallery, allowed))
        assertTrue(AppGuard.isAllowed(bank, allowed))
        assertTrue(AppGuard.isAllowed(education, allowed))
        assertFalse(AppGuard.isAllowed(social, allowed))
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
