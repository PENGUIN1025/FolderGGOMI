package com.aggro1025.jeopda

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.ResolveInfo
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.aggro1025.jeopda.data.AppPrefs
import com.aggro1025.jeopda.session.SmartSession
import com.aggro1025.jeopda.session.UnlockMethod
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SmartHomeRelayTest {
    @Test fun repeatedHomeRequestsRelayWhileOrdinaryResumeDoesNot() {
        val target = ComponentName("example.launcher", "example.launcher.HomeActivity")
        val homeIntent = prepareSmartHome(target)

        Robolectric.buildActivity(MainActivity::class.java, Intent(homeIntent)).use { controller ->
            controller.create().start().resume()
            val activity = shadowOf(controller.get())
            assertEquals(target, activity.nextStartedActivity?.component)

            repeat(6) {
                controller.pause().newIntent(Intent(homeIntent)).resume()
                assertEquals(target, activity.nextStartedActivity?.component)
                assertNull(activity.nextStartedActivity)
            }

            controller.pause().stop().restart().start().resume()
            assertNull(activity.nextStartedActivity)
        }
    }

    @Test fun oneUiRelayWaitsForGestureAndCancelsOnPause() {
        val target = ComponentName("com.sec.android.app.launcher", "com.sec.android.app.launcher.HomeActivity")
        val homeIntent = prepareSmartHome(target)
        val mainLooper = shadowOf(Looper.getMainLooper())

        Robolectric.buildActivity(MainActivity::class.java, Intent(homeIntent)).use { controller ->
            controller.create().start().resume()
            val activity = shadowOf(controller.get())
            mainLooper.idleFor(Duration.ofMillis(399))
            assertNull(activity.nextStartedActivity)

            controller.pause()
            mainLooper.idleFor(Duration.ofMillis(400))
            assertNull(activity.nextStartedActivity)

            controller.newIntent(Intent(homeIntent)).resume()
            mainLooper.idleFor(Duration.ofMillis(399))
            assertNull(activity.nextStartedActivity)
            mainLooper.idleFor(Duration.ofMillis(1))
            assertEquals(target, activity.nextStartedActivity?.component)
            assertNull(activity.nextStartedActivity)
        }
    }

    private fun prepareSmartHome(target: ComponentName): Intent {
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val context = ApplicationProvider.getApplicationContext<Context>()
        shadowOf(context.packageManager).addResolveInfoForIntent(homeIntent, ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = target.packageName
                name = target.className
                nonLocalizedLabel = "Test home"
                applicationInfo = ApplicationInfo().apply { packageName = target.packageName }
            }
        })
        AppPrefs(context).apply {
            setupDone = true
            smartHomeComponent = target.flattenToString()
        }
        SmartSession.start(context, 1, "테스트", UnlockMethod.FREE)

        return homeIntent
    }
}
