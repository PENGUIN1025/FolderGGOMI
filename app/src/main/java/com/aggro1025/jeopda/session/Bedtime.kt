package com.aggro1025.jeopda.session

import androidx.core.content.edit

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.ZonedDateTime

/** One automatic return at each selected bedtime; manual unlocks remain available. */
object Bedtime {
    const val ACTION = "com.aggro1025.jeopda.BEDTIME"
    private fun prefs(c: Context) = c.getSharedPreferences("jeopda_bedtime", Context.MODE_PRIVATE)
    fun enabled(c: Context) = prefs(c).getBoolean("enabled", false)
    fun start(c: Context) = prefs(c).getInt("start", 23*60)
    fun end(c: Context) = prefs(c).getInt("end", 7*60)
    fun days(c: Context) = prefs(c).getInt("days", 127)
    fun save(c: Context, enabled: Boolean, start: Int, end: Int, days: Int) {
        require(start in 0..1439 && end in 0..1439 && start != end && days in 1..127)
        prefs(c).edit { putBoolean("enabled",enabled).putInt("start",start).putInt("end",end).putInt("days",days) }
        schedule(c)
    }
    private fun pending(c: Context) = PendingIntent.getBroadcast(c, 8391,
        Intent(c, SessionReceiver::class.java).setAction(ACTION),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    internal fun nextStart(now: ZonedDateTime, minute: Int, mask: Int): ZonedDateTime? =
        (0L..7L).map { now.toLocalDate().plusDays(it).atTime(minute/60,minute%60).atZone(now.zone) }
            .firstOrNull { it.isAfter(now) && mask and (1 shl (it.dayOfWeek.value-1)) != 0 }

    internal fun shouldReturn(now: Long, scheduled: Long, endAt: Long, sessionStart: Long?): Boolean =
        scheduled > 0 && now >= scheduled && now < endAt && sessionStart != null && sessionStart <= scheduled

    fun schedule(c: Context) {
        val am = c.getSystemService(AlarmManager::class.java) ?: return
        val pi = pending(c)
        am.cancel(pi)
        if (!enabled(c)) return
        val now = ZonedDateTime.now()
        val minute = start(c)
        val next = nextStart(now, minute, days(c)) ?: return
        val at = next.toInstant().toEpochMilli()
        prefs(c).edit { putLong("scheduled",at) }
        try {
            if (SmartSession.canScheduleExact(c)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi)
        } catch (_: SecurityException) { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi) }
    }
    fun fire(c: Context) {
        if (!enabled(c)) return
        val scheduled = prefs(c).getLong("scheduled",0L)
        val now = System.currentTimeMillis()
        if (scheduled > 0 && now >= scheduled) {
            val zone = java.time.ZoneId.systemDefault()
            val startAt = java.time.Instant.ofEpochMilli(scheduled).atZone(zone)
            val e = end(c)
            val date = if(e <= start(c)) startAt.toLocalDate().plusDays(1) else startAt.toLocalDate()
            val endAt = date.atTime(e/60,e%60).atZone(zone).toInstant().toEpochMilli()
            if (SmartSession.isSmart(c) && shouldReturn(now, scheduled, endAt, com.aggro1025.jeopda.data.AppPrefs(c).reasons().lastOrNull()?.at)) {
                SmartSession.end(c)
                SmartSession.showExpired(c)
            }
        }
        schedule(c)
    }
}
