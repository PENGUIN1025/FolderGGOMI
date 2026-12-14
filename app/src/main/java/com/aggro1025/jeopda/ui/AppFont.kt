package com.aggro1025.jeopda.ui

import android.content.SharedPreferences
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.aggro1025.jeopda.R

internal enum class AppFont(val id: String, val title: String, val family: FontFamily?) {
    SYSTEM("system", "시스템 기본", null),
    DODUM("gowun_dodum", "고운돋움", FontFamily(Font(R.font.gowun_dodum_regular))),
    BATANG("gowun_batang", "고운바탕", FontFamily(Font(R.font.gowun_batang_regular))),
    JUA("jua", "주아체", FontFamily(Font(R.font.jua_regular))),
    DO_HYEON("do_hyeon", "도현체", FontFamily(Font(R.font.do_hyeon_regular))),
    NANUM_GOTHIC("nanum_gothic", "나눔고딕", FontFamily(Font(R.font.nanum_gothic_regular)));

    companion object {
        const val KEY = "font"
        const val PREFERENCES = "jeopda_appearance"

        fun read(preferences: SharedPreferences): AppFont {
            val saved = preferences.getString(KEY, null)
            return entries.firstOrNull { it.id == saved } ?: SYSTEM
        }
    }
}

internal val LocalAppFont = staticCompositionLocalOf { AppFont.SYSTEM }

internal enum class AppTextSize(val id: String, val title: String, val multiplier: Float) {
    SMALL("small", "작게", .90f),
    NORMAL("normal", "기본", 1f),
    LARGE("large", "크게", 1.10f),
    EXTRA_LARGE("extra_large", "더 크게", 1.20f);

    companion object {
        const val KEY = "text_size"

        fun read(preferences: SharedPreferences): AppTextSize {
            val saved = preferences.getString(KEY, null)
            return entries.firstOrNull { it.id == saved } ?: NORMAL
        }
    }
}

internal val LocalAppTextSize = staticCompositionLocalOf { AppTextSize.NORMAL }
