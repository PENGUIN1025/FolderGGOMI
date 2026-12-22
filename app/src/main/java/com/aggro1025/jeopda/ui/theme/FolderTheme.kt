package com.aggro1025.jeopda.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.aggro1025.jeopda.data.AppPrefs
import com.aggro1025.jeopda.BuildConfig

/**
 * 폴더폰 디자인 테마. 화면과 버튼부를 한 세트로 바꾼다.
 * 유료 테마는 한 번 사면 계속 쓰는 인앱 상품(소비하지 않음)이고, 같은 구글 계정이면 다시 설치해도 복원된다.
 */
enum class FolderTheme(val id: String, val label: String, val productId: String?, val fallbackPrice: String?, val note: String) {
    CLASSIC("classic", "기본", null, null, "2000년대 컬러 폴더폰"),
    PEARL_WHITE("pearl_white", "펄 화이트", null, null, "밝은 펄 화이트와 아이스 블루, 깔끔한 텍스트 화면"),
    PIXEL_CHICK("pixel_chick", "삐약이", null, null, "꽃밭에서 폴짝 뛰는 작은 도트 병아리"),
    LITTLE_GHOST("little_ghost", "꼬마 유령", null, null, "별빛 아래 둥둥 떠다니는 작은 도트 유령"),
    CLOUD_CAT("cloud_cat", "구름 고양이", "theme_cloud_cat", "₩4,900", "흰 종이에 펜으로 그린 폴더폰. 달빛 하늘과 구름 위 고양이가 움직여요"),
    CLOUD_DOG("cloud_dog", "구름 강아지", "theme_cloud_dog", "₩4,900", "흰 종이에 펜으로 그린 폴더폰. 달빛 하늘과 구름 위 강아지가 움직여요"),
    NAJEON_CRANE("najeon_crane", "나전칠기 · 학", "theme_najeon_crane", "₩4,900", "검은 옻칠에 자개를 박은 폴더폰. 보름달 아래 학이 날고 매화가 흩날려요"),
    NAJEON_TIGER("najeon_tiger", "나전칠기 · 호랑이", "theme_najeon_tiger", "₩4,900", "검은 옻칠에 자개를 박은 폴더폰. 달빛 아래 소나무와 호랑이"),
    NAJEON_SANSU("najeon_sansu", "나전칠기 · 산수도", "theme_najeon_sansu", "₩4,900", "자개 산수도. 달빛 아래 폭포와 강, 정자가 있는 풍경"),
    KKOMI("kkomi", "꼬미", "theme_kkomi", "₩4,900", "잠자는 꼬미와 작은 소품"),
    KKODOL("kkodol", "꼬돌", "theme_kkodol", "₩4,900", "달빛 아래 잠자는 꼬돌"),
    KKOMI_DUO("kkomi_duo", "꼬미, 꼬돌", "theme_kkomi_duo", "₩4,900", "두 고양이의 작은 방"),
    STAR_FRIEND("star_friend", "별빛 친구", "theme_star_friend", "₩4,900", "꽃과 작은 위성, 별자리를 만나 보세요."),
    STAR_NAP("star_nap", "별빛 낮잠", "theme_star_nap", "₩4,900", "노을 아래 잠든 두 친구를 깨우거나 구름을 움직여 보세요."),
    STAR_STORY("star_story", "별빛 이야기", "theme_star_story", "₩4,900", "랜턴을 켜고 책장을 넘기며 작은 행성의 깃발을 흔들어 보세요."),
    STAR_CATCH("star_catch", "별빛 소년", "theme_star_catch", "₩4,900", "반짝이는 별을 두 친구에게 건네 보세요.");

    val starlight: Boolean
        get() = this == STAR_FRIEND || this == STAR_NAP || this == STAR_STORY || this == STAR_CATCH

    val starlightColors: StarlightColors
        get() = when (this) {
            STAR_NAP -> StarlightColors(Color(0xFF655989), Color(0xFFE8A294), Color(0xFF756384), Color(0xFF51466E), Color(0xFF795061))
            STAR_STORY -> StarlightColors(Color(0xFF5B6C9C), Color(0xFF9EA8CB), Color(0xFF646F99), Color(0xFF46557D), Color(0xFF505D84))
            STAR_CATCH -> StarlightColors(Color(0xFF254656), Color(0xFF54767C), Color(0xFF4B6C70), Color(0xFF23424E), Color(0xFF365A5E))
            else -> StarlightColors(Color(0xFF384664), Color(0xFF546384), Color(0xFF666B96), Color(0xFF303D5B), Color(0xFF465677))
        }

    val character: Boolean get() = this == KKOMI || this == KKODOL || this == KKOMI_DUO

    val paid: Boolean get() = productId != null

    /** 구름 테마 묶음 (같은 그림체: 종이 폴더폰 + 달빛 하늘) */
    val cloud: Boolean get() = this == CLOUD_CAT || this == CLOUD_DOG

    /** 나전칠기 시리즈 (같은 그림체: 검은 옻칠 + 자개). 장면만 테마마다 다르다 */
    val najeon: Boolean get() = this == NAJEON_CRANE || this == NAJEON_TIGER || this == NAJEON_SANSU

    companion object {
        fun availableThemes(prefs: AppPrefs): List<FolderTheme> =
            entries.filter { it != NAJEON_TIGER || it.productId in prefs.ownedProducts }

        fun of(id: String?): FolderTheme = entries.firstOrNull { it.id == id } ?: CLASSIC

        /** 지금 적용할 테마: 고른 테마가 유료인데 산 기록이 없으면 기본 */
        fun current(prefs: AppPrefs): FolderTheme {
            val t = of(prefs.themeId)
            return if (owned(prefs, t)) t else CLASSIC
        }

        // Debug access is temporary and never writes purchase ownership.
        fun owned(prefs: AppPrefs, t: FolderTheme) =
            !t.paid || t.productId in prefs.ownedProducts || (BuildConfig.DEBUG && t != NAJEON_TIGER)
    }
}

data class StarlightColors(val sky: Color, val horizon: Color, val ground: Color, val menuSky: Color, val menuHorizon: Color)

val LocalFolderTheme = staticCompositionLocalOf { FolderTheme.CLASSIC }

/** 테마와 그 테마의 화면 색을 함께 적용 */
@androidx.compose.runtime.Composable
fun ProvideFolderTheme(theme: FolderTheme, content: @androidx.compose.runtime.Composable () -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(
        LocalFolderTheme provides theme,
        com.aggro1025.jeopda.ui.LocalScr provides when {
            theme == FolderTheme.PEARL_WHITE -> com.aggro1025.jeopda.ui.PearlScr
            theme == FolderTheme.PIXEL_CHICK -> com.aggro1025.jeopda.ui.PearlScr.copy(wallTop = androidx.compose.ui.graphics.Color(0xFFFFF9E8), wallBottom = androidx.compose.ui.graphics.Color(0xFFFFEDB7), text = androidx.compose.ui.graphics.Color(0xFF59422C), dim = androidx.compose.ui.graphics.Color(0xFF796447), accent = androidx.compose.ui.graphics.Color(0xFF92713A), accentDeep = androidx.compose.ui.graphics.Color(0xFF80602E))
            theme == FolderTheme.LITTLE_GHOST -> com.aggro1025.jeopda.ui.ClassicScr.copy(wallTop = androidx.compose.ui.graphics.Color(0xFF242447), wallBottom = androidx.compose.ui.graphics.Color(0xFF101126), accent = androidx.compose.ui.graphics.Color(0xFFB8ACF0), accentDeep = androidx.compose.ui.graphics.Color(0xFF7770B5))
            theme.starlight -> com.aggro1025.jeopda.ui.ClassicScr.copy(
                wallTop = theme.starlightColors.sky, wallBottom = theme.starlightColors.horizon,
                text = Color(0xFFFFF9F0), dim = Color(0xFFFFF1DB), faint = Color(0xFFE8DEEF),
                accent = Color(0xFFFFE3AA), accentDeep = Color(0xFFE5A85E),
                panel = Color(0x66171428),
            )
            theme.character -> if (theme == FolderTheme.KKODOL) com.aggro1025.jeopda.ui.NajeonScr.copy(wallTop = androidx.compose.ui.graphics.Color(0xFF292929), wallBottom = androidx.compose.ui.graphics.Color(0xFF292929)) else com.aggro1025.jeopda.ui.PearlScr.copy(wallTop = androidx.compose.ui.graphics.Color(0xFFFFFAF2), wallBottom = androidx.compose.ui.graphics.Color(0xFFFFFAF2), text = androidx.compose.ui.graphics.Color(0xFF242120), dim = androidx.compose.ui.graphics.Color(0xFF55504A))
            theme.cloud -> com.aggro1025.jeopda.ui.CloudCatScr
            theme.najeon -> com.aggro1025.jeopda.ui.NajeonScr
            else -> com.aggro1025.jeopda.ui.ClassicScr
        },
        content = content,
    )
}
