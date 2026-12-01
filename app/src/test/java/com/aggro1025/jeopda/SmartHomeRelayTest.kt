package com.aggro1025.jeopda

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.ResolveInfo
import androidx.test.core.app.ApplicationProvider
import com.aggro1025.jeopda.data.AppPrefs
import com.aggro1025.jeopda.session.SmartSession
import com.aggro1025.jeopda.session.UnlockMethod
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
        val context = ApplicationProvider.getApplicationContext<Context>()
        val target = ComponentName("example.launcher", "example.launcher.HomeActivity")
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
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
        SmartSession.start(context, 5, "테스트", UnlockMethod.FREE)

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
}
