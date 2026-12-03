package com.aggro1025.jeopda.data

/** 연락처 숫자키 입력을 한글 자모와 음절로 조합한다. */
internal object Cheonjiin {
    private val consonants = mapOf(
        '4' to "ㄱㅋㄲ", '5' to "ㄴㄹ", '6' to "ㄷㅌㄸ", '7' to "ㅂㅍㅃ",
        '8' to "ㅅㅎㅆ", '9' to "ㅈㅊㅉ", '0' to "ㅇㅁ",
    )
    private val vowels = mapOf(
        "1" to 'ㅣ', "2" to 'ㆍ', "22" to 'ᆢ', "3" to 'ㅡ',
        "12" to 'ㅏ', "121" to 'ㅐ', "122" to 'ㅑ', "1221" to 'ㅒ',
        "21" to 'ㅓ', "211" to 'ㅔ', "221" to 'ㅕ', "2211" to 'ㅖ',
        "23" to 'ㅗ', "2312" to 'ㅘ', "23121" to 'ㅙ', "231" to 'ㅚ', "223" to 'ㅛ',
        "32" to 'ㅜ', "3221" to 'ㅝ', "32211" to 'ㅞ', "321" to 'ㅟ', "322" to 'ㅠ', "31" to 'ㅢ',
    )
    private const val INITIALS = "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ"
    private const val MEDIALS = "ㅏㅐㅑㅒㅓㅔㅕㅖㅗㅘㅙㅚㅛㅜㅝㅞㅟㅠㅡㅢㅣ"
    private const val FINALS = " ㄱㄲㄳㄴㄵㄶㄷㄹㄺㄻㄼㄽㄾㄿㅀㅁㅂㅄㅅㅆㅇㅈㅊㅋㅌㅍㅎ"
    private val clusters = mapOf(
        "ㄱㅅ" to 'ㄳ', "ㄴㅈ" to 'ㄵ', "ㄴㅎ" to 'ㄶ', "ㄹㄱ" to 'ㄺ', "ㄹㅁ" to 'ㄻ',
        "ㄹㅂ" to 'ㄼ', "ㄹㅅ" to 'ㄽ', "ㄹㅌ" to 'ㄾ', "ㄹㅍ" to 'ㄿ', "ㄹㅎ" to 'ㅀ', "ㅂㅅ" to 'ㅄ',
    )

    fun compose(keys: String): String = buildString {
        var lead: Char? = null
        var vowel: Char? = null
        var tail = ' '
        fun flush() {
            val l = lead
            val v = vowel
            if (l != null && v != null) {
                append(('가'.code + (INITIALS.indexOf(l) * 21 + MEDIALS.indexOf(v)) * 28 + FINALS.indexOf(tail)).toChar())
            } else {
                l?.let { append(it) }
                v?.let { append(it) }
            }
            lead = null
            vowel = null
            tail = ' '
        }

        fun addVowel(next: Char) {
            if (next !in MEDIALS) {
                flush()
                append(next)
                return
            }
            if (tail != ' ') {
                val cluster = clusters.entries.firstOrNull { it.value == tail }?.key
                val nextLead = cluster?.last() ?: tail
                tail = cluster?.first() ?: ' '
                flush()
                lead = nextLead
            } else if (vowel != null) {
                flush()
            }
            vowel = next
        }

        var index = 0
        while (index < keys.length) {
            val key = keys[index]
            val group = consonants[key]
            when {
                group != null -> {
                    var end = index + 1
                    while (end < keys.length && keys[end] == key) end++
                    val next = group[(end - index - 1) % group.length]
                    val cluster = clusters["$tail$next"]
                    when {
                        lead == null || vowel == null -> {
                            flush()
                            lead = next
                        }
                        tail == ' ' && next in FINALS -> tail = next
                        cluster != null -> tail = cluster
                        else -> {
                            flush()
                            lead = next
                        }
                    }
                    index = end
                }
                key in '1'..'3' -> {
                    val sequence = vowels.keys.filter { keys.startsWith(it, index) }.maxBy { it.length }
                    addVowel(vowels.getValue(sequence))
                    index += sequence.length
                }
                else -> {
                    if (key == ' ' || key == '|') flush()
                    if (key == ' ') append(' ')
                    index++
                }
            }
        }
        flush()
    }
}
