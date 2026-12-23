package com.aggro1025.jeopda.ui.folder.games

import android.content.Context

/**
 * 미니게임 기록 (기기 안에만 저장). 점수 게임은 최고 점수, 스도쿠는 가장 빠른 시간(초),
 * 오목·체스는 이긴 횟수를 난이도별로 남긴다.
 */
internal object GameRecords {
    private const val PREFS = "jeopda_games"

    fun key(game: GameKind, difficulty: GameDifficulty, what: String) =
        "${game.name.lowercase()}_${difficulty.name.lowercase()}_$what"

    fun best(context: Context, key: String): Int? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return if (prefs.contains(key)) prefs.getInt(key, 0) else null
    }

    /** 새 값이 기록보다 좋으면 저장하고 true */
    fun submit(context: Context, key: String, value: Int, higherIsBetter: Boolean = true): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val old = if (prefs.contains(key)) prefs.getInt(key, 0) else null
        val better = old == null || if (higherIsBetter) value > old else value < old
        if (better) prefs.edit().putInt(key, value).apply()
        return better
    }

    /** 이긴 횟수처럼 하나씩 늘리는 기록. 늘린 뒤 값을 돌려준다 */
    fun increment(context: Context, key: String): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val next = prefs.getInt(key, 0) + 1
        prefs.edit().putInt(key, next).apply()
        return next
    }
}
