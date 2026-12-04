package com.aggro1025.jeopda.session

import android.app.Notification
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.content.ComponentName
import androidx.core.content.ContextCompat
import android.content.Context
import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import com.aggro1025.jeopda.R
import com.aggro1025.jeopda.SettingsActivity
import com.aggro1025.jeopda.apps.AppPolicy
import com.aggro1025.jeopda.apps.Apps
import com.aggro1025.jeopda.data.AppPrefs

/**
 * 폴더폰 모드에서 허용하지 않은 앱의 알림을 바로 지운다 (요구사항 5장 "알림 처리 방식").
 * 알림 내용은 읽거나 저장하지 않고, 어느 앱의 알림인지(패키지)와 종류만 본다.
 * 진행 중 알림(음악 재생, 길안내 등)은 안드로이드가 지우지 못하게 해서 그대로 둔다.
 */
class NotificationBlocker : NotificationListenerService() {

    private var base: Set<String> = emptySet()

    // ---- 다른 앱 막기 (최근 앱 화면 등 홈이 아닌 경로) ----
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private var allowedCache: Set<String> = emptySet()
    private var homeApps: Set<String> = emptySet()
    private var allowedAt = 0L
    private var lastRedirect = 0L
    private var watching = false
    private var receiverRegistered = false
    private val prefs by lazy { AppPrefs(this) }
    private val preferenceListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "setup_done" || key == "smart_end_at" || key == "smart_end_elapsed" || key == "smart_boot") {
            handler.post { restartGuard() }
        }
    }
    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) { restartGuard() }
    }
    private fun restartGuard() {
        handler.removeCallbacks(guardTick)
        if (watching && getSystemService(android.os.PowerManager::class.java)?.isInteractive == true) {
            handler.post(guardTick)
        }
    }
    private fun stopWatching() {
        watching = false
        handler.removeCallbacks(guardTick)
        prefs.unregisterListener(preferenceListener)
        if (receiverRegistered) {
            unregisterReceiver(screenReceiver)
            receiverRegistered = false
        }
    }
    private val guardTick = object : Runnable {
        override fun run() {
            if (!watching || getSystemService(android.os.PowerManager::class.java)?.isInteractive != true) return
            val delay = runCatching {
                if (!prefs.setupDone) 30_000L
                else {
                    val remaining = SmartSession.remainingMs(this@NotificationBlocker)
                    if (remaining > 0L) remaining.coerceIn(1L, 30_000L)
                    else { guardOnce(); GUARD_INTERVAL_MS }
                }
            }.getOrDefault(GUARD_INTERVAL_MS)
            handler.postDelayed(this, delay)
        }
    }

    override fun onListenerConnected() {
        instance = this
        base = AppPolicy.baseAllowedPackages(this)
        sweep()
        checkHomeRole()
        if (!watching) {
            ContextCompat.registerReceiver(this, screenReceiver, IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
            }, ContextCompat.RECEIVER_NOT_EXPORTED)
            receiverRegistered = true
            prefs.registerListener(preferenceListener)
            watching = true
        }
        restartGuard()
    }

    override fun onListenerDisconnected() {
        stopWatching()
        if (instance === this) instance = null
    }

    override fun onDestroy() {
        stopWatching()
        if (instance === this) instance = null
        super.onDestroy()
    }

    /** 폴더폰 모드에서 화면 맨 앞에 허용하지 않은 앱이 있으면 폴더폰 화면으로 돌려보낸다 */
    private fun guardOnce() {
        val power = getSystemService(android.os.PowerManager::class.java)
        if (power?.isInteractive != true) return // 화면이 꺼져 있으면 쉰다
        if (!isFolderMode(this)) return
        if (!com.aggro1025.jeopda.apps.AppGuard.isReady(this)) return
        val (pkg, activityClass) = com.aggro1025.jeopda.apps.AppGuard.foregroundActivity(this) ?: return
        val now = android.os.SystemClock.elapsedRealtime()
        if (allowedCache.isEmpty() || now - allowedAt > 30_000L) { // 허용 목록은 30초마다 새로
            allowedCache = com.aggro1025.jeopda.apps.AppGuard.allowedPackages(this)
            homeApps = com.aggro1025.jeopda.apps.Apps.otherHomeApps(this).map { it.first.packageName }.toSet()
            allowedAt = now
        }
        if (pkg in homeApps && com.aggro1025.jeopda.apps.AppGuard.isRecentsActivity(activityClass)) return
        if (com.aggro1025.jeopda.apps.AppGuard.isAllowed(pkg, allowedCache)) return
        if (now - lastRedirect < 2_000L) return
        lastRedirect = now
        val intent = android.content.Intent(this, com.aggro1025.jeopda.MainActivity::class.java)
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        // 원래 홈 앱(최근 앱 화면 포함)은 홈 제스처 중 잠깐 잡힐 수 있어서 안내 없이 조용히 돌려보낸다
        if (pkg !in homeApps) intent.putExtra(com.aggro1025.jeopda.MainActivity.EXTRA_BLOCKED_PACKAGE, pkg)
        startActivity(intent)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (shouldBlock(sbn)) cancelNotification(sbn.key)
        checkHomeRole()
    }

    /** 지금 떠 있는 알림 중 허용하지 않은 것을 정리 (폴더폰 모드로 돌아올 때) */
    fun sweep() {
        base = AppPolicy.baseAllowedPackages(this)
        val active = try {
            activeNotifications
        } catch (e: SecurityException) {
            null
        } ?: return
        active.filter { shouldBlock(it) }.forEach { cancelNotification(it.key) }
    }

    private fun shouldBlock(sbn: StatusBarNotification): Boolean {
        if (!isFolderMode(this)) return false
        if (!sbn.isClearable) return false // 진행 중 알림은 지울 수 없음
        if (sbn.notification.flags and Notification.FLAG_FOREGROUND_SERVICE != 0) return false
        val prefs = AppPrefs(this)
        return !AppPolicy.isNotificationAllowed(sbn.packageName, sbn.notification.category, base, prefs.allowedNotifApps)
    }

    /** 홈 앱 해제 감지 (B2): 폴더폰 모드인데 접다가 기본 홈 앱이 아니면 한 시간에 한 번 알린다 */
    private fun checkHomeRole() {
        val prefs = AppPrefs(this)
        if (!prefs.setupDone || Apps.isDefaultHome(this)) return
        val now = System.currentTimeMillis()
        if (now - prefs.lastHomeWarnAt < HOME_WARN_INTERVAL) return
        prefs.lastHomeWarnAt = now
        notifyHomeLost(this)
    }

    companion object {
        @Volatile
        private var instance: NotificationBlocker? = null
        private const val HOME_WARN_INTERVAL = 60 * 60 * 1000L
        private const val NOTIF_HOME_LOST = 3
        private const val GUARD_INTERVAL_MS = 1_000L

        fun sweepNow() {
            instance?.allowedAt = 0L
            instance?.allowedCache = emptySet()
            instance?.sweep()
            instance?.let { service -> service.handler.post { service.restartGuard() } }
        }

        fun isEnabled(context: Context): Boolean =
            NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

        fun component(context: Context) = ComponentName(context, NotificationBlocker::class.java)

        fun isFolderMode(context: Context): Boolean =
            AppPrefs(context).setupDone && !SmartSession.isSmart(context)

        fun notifyHomeLost(context: Context) {
            val pi = PendingIntent.getActivity(
                context, 4,
                Intent(context, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val n = Notification.Builder(context, SmartSession.CHANNEL_ALERT)
                .setSmallIcon(R.drawable.ic_stat_jeopda)
                .setContentTitle("접다가 기본 홈 앱이 아니에요")
                .setContentText("폴더폰 화면을 쓰려면 다시 홈 앱으로 지정해 주세요")
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build()
            context.getSystemService(android.app.NotificationManager::class.java).notify(NOTIF_HOME_LOST, n)
        }
    }
}
