/*
 * OneCraft — Unified Android Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Pure-Kotlin offline Romanized lyrics transliterator supporting Devanagari (Hindi/Marathi/Sanskrit),
 * Bengali, Arabic/Urdu, Japanese Hiragana & Katakana, Korean Hangul (Jamo decomposition), Cyrillic, and Greek.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.metadata

import com.tanmaydatta.onecraft.nativecore.OneCraftCoreBridge

object LyricsTransliterator {

    fun hasNonLatinScript(text: String): Boolean =
        OneCraftCoreBridge.hasNonLatinScript(text) {
            text.any { ch ->
                val code = ch.code
                code in 0x0900..0x09FF || // Devanagari & Bengali
                    code in 0x0600..0x06FF || // Arabic / Urdu
                    code in 0x3040..0x30FF || // Hiragana & Katakana
                    code in 0xAC00..0xD7A3 || // Korean Hangul syllables
                    code in 0x0400..0x04FF || // Cyrillic
                    code in 0x0370..0x03FF    // Greek
            }
        }

    fun romanize(text: String): String =
        OneCraftCoreBridge.romanizeLyrics(text) {
            romanizeKotlin(text)
        }

    private fun romanizeKotlin(text: String): String {
        if (text.isBlank()) return text
        val out = StringBuilder(text.length * 2)
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            val code = ch.code
            when {
                // Korean Hangul Syllables (U+AC00..U+D7A3)
                code in 0xAC00..0xD7A3 -> {
                    val sIndex = code - 0xAC00
                    val lead = sIndex / (21 * 28)
                    val vowel = (sIndex % (21 * 28)) / 28
                    val tail = sIndex % 28
                    out.append(HANGUL_LEAD[lead])
                    out.append(HANGUL_VOWEL[vowel])
                    out.append(HANGUL_TAIL[tail])
                    i++
                }
                // Devanagari (Hindi / Marathi / Sanskrit)
                code in 0x0900..0x097F -> {
                    val cons = DEVANAGARI_CONSONANTS[ch]
                    if (cons != null) {
                        val next = text.getOrNull(i + 1)
                        val matra = next?.let { DEVANAGARI_MATRAS[it] }
                        when {
                            next == '\u094D' -> { // Virama / Halant suppresses inherent 'a'
                                out.append(cons)
                                i += 2
                            }
                            matra != null -> {
                                out.append(cons).append(matra)
                                i += 2
                            }
                            else -> {
                                out.append(cons)
                                // Inherent schwa 'a' unless at end of word
                                val atWordEnd = next == null || next.isWhitespace() || next in ",.!?;:\"')"
                                if (!atWordEnd) out.append('a')
                                i++
                            }
                        }
                    } else {
                        out.append(DEVANAGARI_OTHER[ch] ?: ch)
                        i++
                    }
                }
                // Bengali (U+0980..U+09FF)
                code in 0x0980..0x09FF -> {
                    val cons = BENGALI_CONSONANTS[ch]
                    if (cons != null) {
                        val next = text.getOrNull(i + 1)
                        val matra = next?.let { BENGALI_MATRAS[it] }
                        when {
                            next == '\u09CD' -> {
                                out.append(cons)
                                i += 2
                            }
                            matra != null -> {
                                out.append(cons).append(matra)
                                i += 2
                            }
                            else -> {
                                out.append(cons)
                                val atWordEnd = next == null || next.isWhitespace() || next in ",.!?;:\"')"
                                if (!atWordEnd) out.append('o')
                                i++
                            }
                        }
                    } else {
                        out.append(BENGALI_OTHER[ch] ?: ch)
                        i++
                    }
                }
                // Japanese Hiragana (U+3040..U+309F) & Katakana (U+30A0..U+30FF)
                code in 0x3040..0x30FF -> {
                    val normalized = if (code in 0x30A1..0x30F6) (code - 0x60).toChar() else ch
                    val nextRaw = text.getOrNull(i + 1)
                    val nextNorm = nextRaw?.let {
                        if (it.code in 0x30A1..0x30F6) (it.code - 0x60).toChar() else it
                    }
                    val digraph = if (nextNorm != null) KANA_DIGRAPHS["$normalized$nextNorm"] else null
                    when {
                        digraph != null -> {
                            out.append(digraph)
                            i += 2
                        }
                        normalized == 'っ' -> {
                            // Small tsu doubles next consonant
                            val upcoming = nextNorm?.let { KANA_SINGLE[it] }
                            if (!upcoming.isNullOrEmpty() && upcoming[0].isLetter()) {
                                out.append(upcoming[0])
                            }
                            i++
                        }
                        ch == 'ー' -> {
                            val last = out.lastOrNull()
                            if (last != null && last in "aeiou") out.append(last)
                            i++
                        }
                        else -> {
                            out.append(KANA_SINGLE[normalized] ?: ch)
                            i++
                        }
                    }
                }
                // Arabic / Urdu
                code in 0x0600..0x06FF -> {
                    out.append(ARABIC_MAP[ch] ?: "")
                    i++
                }
                // Cyrillic (Russian / Ukrainian / etc.)
                code in 0x0400..0x04FF -> {
                    val lower = ch.lowercaseChar()
                    val mapped = CYRILLIC_MAP[lower]
                    if (mapped != null) {
                        out.append(if (ch.isUpperCase()) mapped.replaceFirstChar { it.uppercase() } else mapped)
                    } else {
                        out.append(ch)
                    }
                    i++
                }
                // Greek
                code in 0x0370..0x03FF -> {
                    val lower = ch.lowercaseChar()
                    val mapped = GREEK_MAP[lower]
                    if (mapped != null) {
                        out.append(if (ch.isUpperCase()) mapped.replaceFirstChar { it.uppercase() } else mapped)
                    } else {
                        out.append(ch)
                    }
                    i++
                }
                else -> {
                    out.append(ch)
                    i++
                }
            }
        }
        return out.toString()
    }

    private val HANGUL_LEAD = arrayOf(
        "g", "kk", "n", "d", "tt", "r", "m", "b", "pp", "s", "ss", "", "j", "jj", "ch", "k", "t", "p", "h"
    )
    private val HANGUL_VOWEL = arrayOf(
        "a", "ae", "ya", "yae", "eo", "e", "yeo", "ye", "o", "wa", "wae", "oe", "yo",
        "u", "wo", "we", "wi", "yu", "eu", "ui", "i"
    )
    private val HANGUL_TAIL = arrayOf(
        "", "k", "k", "k", "n", "n", "n", "t", "l", "k", "m", "p", "l", "l", "p", "l",
        "m", "p", "p", "t", "t", "ng", "t", "t", "k", "t", "p", "t"
    )

    private val DEVANAGARI_CONSONANTS = mapOf(
        'क' to "k", 'ख' to "kh", 'ग' to "g", 'घ' to "gh", 'ङ' to "ng",
        'च' to "ch", 'छ' to "chh", 'ज' to "j", 'झ' to "jh", 'ञ' to "ny",
        'ट' to "t", 'ठ' to "th", 'ड' to "d", 'ढ' to "dh", 'ण' to "n",
        'त' to "t", 'थ' to "th", 'द' to "d", 'ध' to "dh", 'न' to "n",
        'प' to "p", 'फ' to "ph", 'ब' to "b", 'भ' to "bh", 'म' to "m",
        'य' to "y", 'र' to "r", 'ल' to "l", 'व' to "v", 'श' to "sh",
        'ष' to "sh", 'स' to "s", 'ह' to "h", 'ळ' to "l", '\u0958' to "q",
        '\u0959' to "kh", '\u095A' to "gh", '\u095B' to "z", '\u095C' to "r", '\u095D' to "rh", '\u095E' to "f"
    )

    private val DEVANAGARI_MATRAS = mapOf(
        'ा' to "aa", 'ि' to "i", 'ी' to "ee", 'ु' to "u", 'ू' to "oo",
        'ृ' to "ri", 'े' to "e", 'ै' to "ai", 'ो' to "o", 'ौ' to "au"
    )

    private val DEVANAGARI_OTHER = mapOf(
        'अ' to "a", 'आ' to "aa", 'इ' to "i", 'ई' to "ee", 'उ' to "u", 'ऊ' to "oo",
        'ऋ' to "ri", 'ए' to "e", 'ऐ' to "ai", 'ओ' to "o", 'औ' to "au",
        'ं' to "n", 'ँ' to "n", 'ः' to "h", '।' to ".", '॥' to "."
    )

    private val BENGALI_CONSONANTS = mapOf(
        'ক' to "k", 'খ' to "kh", 'গ' to "g", 'ঘ' to "gh", 'ঙ' to "ng",
        'চ' to "ch", 'ছ' to "chh", 'জ' to "j", 'ঝ' to "jh", 'ঞ' to "n",
        'ট' to "t", 'ঠ' to "th", 'ড' to "d", 'ঢ' to "dh", 'ণ' to "n",
        'ত' to "t", 'থ' to "th", 'দ' to "d", 'ধ' to "dh", 'ন' to "n",
        'প' to "p", 'ফ' to "ph", 'ব' to "b", 'ভ' to "bh", 'ম' to "m",
        'য' to "j", 'র' to "r", 'ল' to "l", 'শ' to "sh", 'ষ' to "sh",
        'স' to "s", 'হ' to "h", '\u09DC' to "r", '\u09DD' to "rh", '\u09DF' to "y"
    )

    private val BENGALI_MATRAS = mapOf(
        'া' to "a", 'ি' to "i", 'ী' to "ee", 'ু' to "u", 'ূ' to "oo",
        'ৃ' to "ri", 'ে' to "e", 'ৈ' to "oi", 'ো' to "o", 'ৌ' to "ou"
    )

    private val BENGALI_OTHER = mapOf(
        'অ' to "o", 'আ' to "a", 'ই' to "i", 'ঈ' to "ee", 'উ' to "u", 'ঊ' to "oo",
        'এ' to "e", 'ঐ' to "oi", 'ও' to "o", 'ঔ' to "ou",
        'ং' to "ng", 'ঁ' to "n", 'ঃ' to "h", 'ৎ' to "t"
    )

    private val KANA_DIGRAPHS = mapOf(
        "きゃ" to "kya", "きゅ" to "kyu", "きょ" to "kyo",
        "しゃ" to "sha", "しゅ" to "shu", "しょ" to "sho",
        "ちゃ" to "cha", "ちゅ" to "chu", "ちょ" to "cho",
        "にゃ" to "nya", "にゅ" to "nyu", "にょ" to "nyo",
        "ひゃ" to "hya", "ひゅ" to "hyu", "ひょ" to "hyo",
        "みゃ" to "mya", "みゅ" to "myu", "みょ" to "myo",
        "りゃ" to "rya", "りゅ" to "ryu", "りょ" to "ryo",
        "ぎゃ" to "gya", "ぎゅ" to "gyu", "ぎょ" to "gyo",
        "じゃ" to "ja", "じゅ" to "ju", "じょ" to "jo",
        "びゃ" to "bya", "びゅ" to "byu", "びょ" to "byo",
        "ぴゃ" to "pya", "ぴゅ" to "pyu", "ぴょ" to "pyo"
    )

    private val KANA_SINGLE = mapOf(
        'あ' to "a", 'い' to "i", 'う' to "u", 'え' to "e", 'お' to "o",
        'か' to "ka", 'き' to "ki", 'く' to "ku", 'け' to "ke", 'こ' to "ko",
        'さ' to "sa", 'し' to "shi", 'す' to "su", 'せ' to "se", 'そ' to "so",
        'た' to "ta", 'ち' to "chi", 'つ' to "tsu", 'て' to "te", 'と' to "to",
        'な' to "na", 'に' to "ni", 'ぬ' to "nu", 'ね' to "ne", 'の' to "no",
        'は' to "ha", 'ひ' to "hi", 'ふ' to "fu", 'へ' to "he", 'ほ' to "ho",
        'ま' to "ma", 'み' to "mi", 'む' to "mu", 'め' to "me", 'も' to "mo",
        'や' to "ya", 'ゆ' to "yu", 'よ' to "yo",
        'ら' to "ra", 'り' to "ri", 'る' to "ru", 'れ' to "re", 'ろ' to "ro",
        'わ' to "wa", 'を' to "wo", 'ん' to "n",
        'が' to "ga", 'ぎ' to "gi", 'ぐ' to "gu", 'げ' to "ge", 'ご' to "go",
        'ざ' to "za", 'じ' to "ji", 'ず' to "zu", 'ぜ' to "ze", 'ぞ' to "zo",
        'だ' to "da", 'ぢ' to "ji", 'づ' to "zu", 'で' to "de", 'ど' to "do",
        'ば' to "ba", 'び' to "bi", 'ぶ' to "bu", 'べ' to "be", 'ぼ' to "bo",
        'ぱ' to "pa", 'ぴ' to "pi", 'ぷ' to "pu", 'ぺ' to "pe", 'ぽ' to "po",
        'ぁ' to "a", 'ぃ' to "i", 'ぅ' to "u", 'ぇ' to "e", 'ぉ' to "o",
        'ゃ' to "ya", 'ゅ' to "yu", 'ょ' to "yo"
    )

    private val ARABIC_MAP = mapOf(
        'ا' to "a", 'أ' to "a", 'إ' to "i", 'آ' to "aa", 'ب' to "b", 'پ' to "p",
        'ت' to "t", 'ٹ' to "t", 'ث' to "th", 'ج' to "j", 'چ' to "ch", 'ح' to "h",
        'خ' to "kh", 'د' to "d", 'ڈ' to "d", 'ذ' to "dh", 'ر' to "r", 'ڑ' to "r",
        'ز' to "z", 'ژ' to "zh", 'س' to "s", 'ش' to "sh", 'ص' to "s", 'ض' to "d",
        'ط' to "t", 'ظ' to "z", 'ع' to "'", 'غ' to "gh", 'ف' to "f", 'ق' to "q",
        'ك' to "k", 'ک' to "k", 'گ' to "g", 'ل' to "l", 'م' to "m", 'ن' to "n",
        'ں' to "n", 'ه' to "h", 'ہ' to "h", 'ھ' to "h", 'و' to "w", 'ي' to "y",
        'ی' to "y", 'ے' to "e", 'ة' to "a", 'ى' to "a", 'َ' to "a", 'ِ' to "i", 'ُ' to "u"
    )

    private val CYRILLIC_MAP = mapOf(
        'а' to "a", 'б' to "b", 'в' to "v", 'г' to "g", 'д' to "d", 'е' to "e",
        'ё' to "yo", 'ж' to "zh", 'з' to "z", 'и' to "i", 'й' to "y", 'к' to "k",
        'л' to "l", 'м' to "m", 'н' to "n", 'о' to "o", 'п' to "p", 'р' to "r",
        'с' to "s", 'т' to "t", 'у' to "u", 'ф' to "f", 'х' to "kh", 'ц' to "ts",
        'ч' to "ch", 'ш' to "sh", 'щ' to "shch", 'ъ' to "", 'ы' to "y", 'ь' to "",
        'э' to "e", 'ю' to "yu", 'я' to "ya", 'і' to "i", 'ї' to "yi", 'є' to "ye"
    )

    private val GREEK_MAP = mapOf(
        'α' to "a", 'ά' to "a", 'β' to "v", 'γ' to "g", 'δ' to "d", 'ε' to "e",
        'έ' to "e", 'ζ' to "z", 'η' to "i", 'ή' to "i", 'θ' to "th", 'ι' to "i",
        'ί' to "i", 'κ' to "k", 'λ' to "l", 'μ' to "m", 'ν' to "n", 'ξ' to "x",
        'ο' to "o", 'ό' to "o", 'π' to "p", 'ρ' to "r", 'σ' to "s", 'ς' to "s",
        'τ' to "t", 'υ' to "y", 'ύ' to "y", 'φ' to "f", 'χ' to "ch", 'ψ' to "ps",
        'ω' to "o", 'ώ' to "o"
    )
}
