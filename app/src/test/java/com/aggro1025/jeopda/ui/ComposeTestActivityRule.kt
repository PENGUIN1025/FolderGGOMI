package com.aggro1025.jeopda.ui

import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import org.junit.rules.ExternalResource
import org.robolectric.Shadows.shadowOf

/** Register the Compose host in Robolectric, including release variants. */
internal class ComposeTestActivityRule : ExternalResource() {
    override fun before() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val component = ComponentName(context, ComponentActivity::class.java)
        val packages = shadowOf(context.packageManager)
        val activity = packages.addActivityIfNotPresent(component)
        activity.exported = true
        packages.addOrUpdateActivity(activity)
    }
}
