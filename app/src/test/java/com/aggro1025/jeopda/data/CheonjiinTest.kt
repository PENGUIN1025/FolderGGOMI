package com.aggro1025.jeopda.data

import com.aggro1025.jeopda.ui.folder.Screen
import org.junit.Assert.assertEquals
import org.junit.Test

class CheonjiinTest {
    @Test fun cyclesConsonantsAndComposesSyllables() {
        assertEquals("ㄱ", Cheonjiin.compose("4"))
        assertEquals("ㅋ", Cheonjiin.compose("44"))
        assertEquals("ㄲ", Cheonjiin.compose("444"))
        assertEquals("가", Cheonjiin.compose("412"))
        assertEquals("김", Cheonjiin.compose("4100"))
        assertEquals("귀", Cheonjiin.compose("4321"))
        assertEquals("한글", Cheonjiin.compose("881254355"))
        assertEquals("가나", Cheonjiin.compose("412512"))
        assertEquals("각기", Cheonjiin.compose("4124|41"))
        assertEquals("읽", Cheonjiin.compose("01554"))
        assertEquals("일기", Cheonjiin.compose("015541"))
    }

    @Test fun pausesSeparateRepeatedKeysAndBackspaceRemovesLastPress() {
        val first = Screen.Contacts().type('4', 1_000)
        val second = first.type('4', 1_200)
        assertEquals("ㅋ", Cheonjiin.compose(second.keys))
        assertEquals("ㄱㄱ", Cheonjiin.compose(first.type('4', 1_800).keys))
        assertEquals("ㄱ", Cheonjiin.compose(second.erase().keys))
        assertEquals("", first.copy(keys = "4|").erase().keys)
    }

    @Test fun matchesTheTypedInitialOrSyllable() {
        val names = listOf(Contact("김민수", ""), Contact("최가영", ""), Contact("카밀라", ""))
        assertEquals(listOf(names[0]), ContactSearch.filterByKorean(names, Cheonjiin.compose("4")))
        assertEquals(listOf(names[2]), ContactSearch.filterByKorean(names, Cheonjiin.compose("44")))
        assertEquals(listOf(names[0]), ContactSearch.filterByKorean(names, Cheonjiin.compose("4100")))
    }
}
