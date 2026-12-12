/*
 * OneCraft Rust Core — LRC Synced Lyrics Parser & Offline Multi-Script Romanizer
 * Copyright (C) 2025-2026 Tanmay Datta
 * Supports Devanagari, Bengali, Korean Hangul (Jamo decomposition), Japanese Hiragana/Katakana,
 * Cyrillic, and Greek transliteration 100% offline.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */

use serde::Serialize;

#[derive(Debug, Clone, Serialize, PartialEq, Eq)]
pub struct ParsedLyricLine {
    pub time_ms: i64,
    pub text: String,
}

/// Parses standard & multi-tag LRC lyrics (`[mm:ss.xx]` or `[mm:ss.xxx]`) into sorted lines.
pub fn parse_lrc(raw: &str) -> Vec<ParsedLyricLine> {
    let mut lines = Vec::new();
    for raw_line in raw.lines() {
        let trimmed = raw_line.trim();
        if trimmed.is_empty() {
            continue;
        }
        let mut cursor = trimmed;
        let mut timestamps = Vec::new();
        while cursor.starts_with('[') {
            if let Some(close_idx) = cursor.find(']') {
                let tag = &cursor[1..close_idx];
                if let Some(ms) = parse_lrc_timestamp(tag) {
                    timestamps.push(ms);
                    cursor = &cursor[close_idx + 1..];
                    continue;
                }
            }
            break;
        }
        let lyric_text = cursor.trim();
        if !timestamps.is_empty() && !lyric_text.is_empty() {
            for ms in timestamps {
                lines.push(ParsedLyricLine {
                    time_ms: ms,
                    text: lyric_text.to_string(),
                });
            }
        }
    }
    lines.sort_by_key(|l| l.time_ms);
    lines
}

fn parse_lrc_timestamp(tag: &str) -> Option<i64> {
    let (min_str, sec_part) = tag.split_once(':')?;
    let minutes: i64 = min_str.trim().parse().ok()?;
    let (sec_str, frac_str) = match sec_part.split_once('.') {
        Some((s, f)) => (s, f),
        None => (sec_part, "0"),
    };
    let seconds: i64 = sec_str.trim().parse().ok()?;
    let frac_trimmed = frac_str.trim();
    let millis: i64 = match frac_trimmed.len() {
        0 => 0,
        1 => frac_trimmed.parse::<i64>().ok()? * 100,
        2 => frac_trimmed.parse::<i64>().ok()? * 10,
        _ => frac_trimmed[..3].parse::<i64>().ok()?,
    };
    Some(minutes * 60_000 + seconds * 1_000 + millis)
}

pub fn has_non_latin_script(text: &str) -> bool {
    text.chars().any(|ch| {
        let code = ch as u32;
        (0x0900..=0x09FF).contains(&code)
            || (0x0600..=0x06FF).contains(&code)
            || (0x3040..=0x30FF).contains(&code)
            || (0xAC00..=0xD7A3).contains(&code)
            || (0x0400..=0x04FF).contains(&code)
            || (0x0370..=0x03FF).contains(&code)
    })
}

const HANGUL_LEAD: [&str; 19] = [
    "g", "kk", "n", "d", "tt", "r", "m", "b", "pp", "s", "ss", "", "j", "jj", "ch", "k", "t", "p", "h",
];
const HANGUL_VOWEL: [&str; 21] = [
    "a", "ae", "ya", "yae", "eo", "e", "yeo", "ye", "o", "wa", "wae", "oe", "yo", "u", "wo", "we",
    "wi", "yu", "eu", "ui", "i",
];
const HANGUL_TAIL: [&str; 28] = [
    "", "k", "k", "k", "n", "n", "n", "t", "l", "l", "l", "l", "l", "l", "l", "l", "m", "p", "p",
    "t", "t", "ng", "t", "t", "k", "t", "p", "t",
];

/// Offline Romanized transliteration for Devanagari, Bengali, Hangul, Kana, Cyrillic, and Greek.
pub fn romanize(text: &str) -> String {
    if text.trim().is_empty() {
        return text.to_string();
    }
    let chars: Vec<char> = text.chars().collect();
    let mut out = String::with_capacity(text.len() * 2);
    let mut i = 0usize;

    while i < chars.len() {
        let ch = chars[i];
        let code = ch as u32;
        if (0xAC00..=0xD7A3).contains(&code) {
            let s = (code - 0xAC00) as usize;
            out.push_str(HANGUL_LEAD[s / (21 * 28)]);
            out.push_str(HANGUL_VOWEL[(s % (21 * 28)) / 28]);
            out.push_str(HANGUL_TAIL[s % 28]);
            i += 1;
        } else if (0x0900..=0x097F).contains(&code) {
            if let Some(cons) = devanagari_consonant(ch) {
                let next = chars.get(i + 1).copied();
                if next == Some('\u{094D}') {
                    out.push_str(cons);
                    i += 2;
                } else if let Some(matra) = next.and_then(devanagari_matra) {
                    out.push_str(cons);
                    out.push_str(matra);
                    i += 2;
                } else {
                    out.push_str(cons);
                    let at_end = next.map_or(true, is_word_boundary);
                    if !at_end {
                        out.push('a');
                    }
                    i += 1;
                }
            } else {
                if let Some(v) = devanagari_other(ch) {
                    out.push_str(v);
                } else {
                    out.push(ch);
                }
                i += 1;
            }
        } else if (0x0980..=0x09FF).contains(&code) {
            if let Some(cons) = bengali_consonant(ch) {
                let next = chars.get(i + 1).copied();
                if next == Some('\u{09CD}') {
                    out.push_str(cons);
                    i += 2;
                } else if let Some(matra) = next.and_then(bengali_matra) {
                    out.push_str(cons);
                    out.push_str(matra);
                    i += 2;
                } else {
                    out.push_str(cons);
                    let at_end = next.map_or(true, is_word_boundary);
                    if !at_end {
                        out.push('o');
                    }
                    i += 1;
                }
            } else {
                if let Some(v) = bengali_other(ch) {
                    out.push_str(v);
                } else {
                    out.push(ch);
                }
                i += 1;
            }
        } else if (0x3040..=0x30FF).contains(&code) {
            out.push_str(kana_to_romaji(ch).unwrap_or(""));
            if kana_to_romaji(ch).is_none() {
                out.push(ch);
            }
            i += 1;
        } else if (0x0400..=0x04FF).contains(&code) {
            if let Some(r) = cyrillic_to_latin(ch) {
                out.push_str(r);
            } else {
                out.push(ch);
            }
            i += 1;
        } else if (0x0370..=0x03FF).contains(&code) {
            if let Some(r) = greek_to_latin(ch) {
                out.push_str(r);
            } else {
                out.push(ch);
            }
            i += 1;
        } else {
            out.push(ch);
            i += 1;
        }
    }
    out
}

fn is_word_boundary(c: char) -> bool {
    c.is_whitespace() || matches!(c, ',' | '.' | '!' | '?' | ';' | ':' | '"' | '\'' | ')')
}

fn devanagari_consonant(c: char) -> Option<&'static str> {
    Some(match c {
        'क' => "k", 'ख' => "kh", 'ग' => "g", 'घ' => "gh", 'ङ' => "ng",
        'च' => "ch", 'छ' => "chh", 'ज' => "j", 'झ' => "jh", 'ञ' => "ny",
        'ट' => "t", 'ठ' => "th", 'ड' => "d", 'ढ' => "dh", 'ण' => "n",
        'त' => "t", 'थ' => "th", 'द' => "d", 'ध' => "dh", 'न' => "n",
        'प' => "p", 'फ' => "ph", 'ब' => "b", 'भ' => "bh", 'म' => "m",
        'य' => "y", 'र' => "r", 'ल' => "l", 'व' => "v",
        'श' => "sh", 'ष' => "sh", 'स' => "s", 'ह' => "h",
        'क़' => "q", 'ख़' => "kh", 'ग़' => "gh", 'ज़' => "z", 'ड़' => "r", 'ढ़' => "rh", 'फ़' => "f",
        _ => return None,
    })
}

fn devanagari_matra(c: char) -> Option<&'static str> {
    Some(match c {
        'ा' => "aa", 'ि' => "i", 'ी' => "ee", 'ु' => "u", 'ू' => "oo",
        'ृ' => "ri", 'े' => "e", 'ै' => "ai", 'ो' => "o", 'ौ' => "au",
        _ => return None,
    })
}

fn devanagari_other(c: char) -> Option<&'static str> {
    Some(match c {
        'अ' => "a", 'आ' => "aa", 'इ' => "i", 'ई' => "ee", 'उ' => "u", 'ऊ' => "oo",
        'ए' => "e", 'ऐ' => "ai", 'ओ' => "o", 'औ' => "au",
        'ं' | 'ँ' => "n", 'ः' => "h", '।' => ".",
        _ => return None,
    })
}

fn bengali_consonant(c: char) -> Option<&'static str> {
    Some(match c {
        'ক' => "k", 'খ' => "kh", 'গ' => "g", 'ঘ' => "gh", 'ঙ' => "ng",
        'চ' => "ch", 'ছ' => "chh", 'জ' => "j", 'ঝ' => "jh", 'ঞ' => "n",
        'ট' => "t", 'ঠ' => "th", 'ড' => "d", 'ঢ' => "dh", 'ণ' => "n",
        'ত' => "t", 'থ' => "th", 'দ' => "d", 'ধ' => "dh", 'ন' => "n",
        'প' => "p", 'ফ' => "ph", 'ব' => "b", 'ভ' => "bh", 'ম' => "m",
        'য' => "j", 'র' => "r", 'ল' => "l", 'শ' => "sh", 'ষ' => "sh", 'স' => "s", 'হ' => "h",
        'য়' => "y", 'ড়' => "r", 'ঢ়' => "rh",
        _ => return None,
    })
}

fn bengali_matra(c: char) -> Option<&'static str> {
    Some(match c {
        'া' => "a", 'ি' => "i", 'ী' => "ee", 'ু' => "u", 'ূ' => "oo",
        'ৃ' => "ri", 'ে' => "e", 'ৈ' => "oi", 'ো' => "o", 'ৌ' => "ou",
        _ => return None,
    })
}

fn bengali_other(c: char) -> Option<&'static str> {
    Some(match c {
        'অ' => "o", 'আ' => "a", 'ই' => "i", 'ঈ' => "ee", 'উ' => "u", 'ঊ' => "oo",
        'এ' => "e", 'ঐ' => "oi", 'ও' => "o", 'ঔ' => "ou", 'ং' => "ng", 'ঁ' => "n", '।' => ".",
        _ => return None,
    })
}

fn kana_to_romaji(c: char) -> Option<&'static str> {
    // Normalize Katakana to Hiragana range where matching
    let code = c as u32;
    let hira = if (0x30A1..=0x30F3).contains(&code) {
        char::from_u32(code - 0x60).unwrap_or(c)
    } else {
        c
    };
    Some(match hira {
        'あ' => "a", 'い' => "i", 'う' => "u", 'え' => "e", 'お' => "o",
        'か' => "ka", 'き' => "ki", 'く' => "ku", 'け' => "ke", 'こ' => "ko",
        'さ' => "sa", 'し' => "shi", 'す' => "su", 'せ' => "se", 'そ' => "so",
        'た' => "ta", 'ち' => "chi", 'つ' => "tsu", 'て' => "te", 'と' => "to",
        'な' => "na", 'に' => "ni", 'ぬ' => "nu", 'ね' => "ne", 'の' => "no",
        'は' => "ha", 'ひ' => "hi", 'ふ' => "fu", 'へ' => "he", 'ほ' => "ho",
        'ま' => "ma", 'み' => "mi", 'む' => "mu", 'め' => "me", 'も' => "mo",
        'や' => "ya", 'ゆ' => "yu", 'よ' => "yo",
        'ら' => "ra", 'り' => "ri", 'る' => "ru", 'れ' => "re", 'ろ' => "ro",
        'わ' => "wa", 'を' => "wo", 'ん' => "n",
        'が' => "ga", 'ぎ' => "gi", 'ぐ' => "gu", 'げ' => "ge", 'ご' => "go",
        'ざ' => "za", 'じ' => "ji", 'ず' => "zu", 'ぜ' => "ze", 'ぞ' => "zo",
        'だ' => "da", 'ぢ' => "ji", 'づ' => "zu", 'で' => "de", 'ど' => "do",
        'ば' => "ba", 'び' => "bi", 'ぶ' => "bu", 'べ' => "be", 'ぼ' => "bo",
        'ぱ' => "pa", 'ぴ' => "pi", 'ぷ' => "pu", 'ぺ' => "pe", 'ぽ' => "po",
        'ー' => "-",
        _ => return None,
    })
}

fn cyrillic_to_latin(c: char) -> Option<&'static str> {
    Some(match c {
        'А' => "A", 'а' => "a", 'Б' => "B", 'б' => "b", 'В' => "V", 'в' => "v",
        'Г' => "G", 'г' => "g", 'Д' => "D", 'д' => "d", 'Е' => "E", 'е' => "e",
        'Ё' => "Yo", 'ё' => "yo", 'Ж' => "Zh", 'ж' => "zh", 'З' => "Z", 'з' => "z",
        'И' => "I", 'и' => "i", 'Й' => "Y", 'й' => "y", 'К' => "K", 'к' => "k",
        'Л' => "L", 'л' => "l", 'М' => "M", 'м' => "m", 'Н' => "N", 'н' => "n",
        'О' => "O", 'о' => "o", 'П' => "P", 'п' => "p", 'Р' => "R", 'р' => "r",
        'С' => "S", 'с' => "s", 'Т' => "T", 'т' => "t", 'У' => "U", 'у' => "u",
        'Ф' => "F", 'ф' => "f", 'Х' => "Kh", 'х' => "kh", 'Ц' => "Ts", 'ц' => "ts",
        'Ч' => "Ch", 'ч' => "ch", 'Ш' => "Sh", 'ш' => "sh", 'Щ' => "Shch", 'щ' => "shch",
        'Ы' => "Y", 'ы' => "y", 'Э' => "E", 'э' => "e", 'Ю' => "Yu", 'ю' => "yu",
        'Я' => "Ya", 'я' => "ya", 'Ъ' | 'ъ' | 'Ь' | 'ь' => "",
        _ => return None,
    })
}

fn greek_to_latin(c: char) -> Option<&'static str> {
    Some(match c {
        'Α' => "A", 'α' | 'ά' => "a", 'Β' => "V", 'β' => "v", 'Γ' => "G", 'γ' => "g",
        'Δ' => "D", 'δ' => "d", 'Ε' => "E", 'ε' | 'έ' => "e", 'Ζ' => "Z", 'ζ' => "z",
        'Η' => "I", 'η' | 'ή' => "i", 'Θ' => "Th", 'θ' => "th", 'Ι' => "I", 'ι' | 'ί' => "i",
        'Κ' => "K", 'κ' => "k", 'Λ' => "L", 'λ' => "l", 'Μ' => "M", 'μ' => "m",
        'Ν' => "N", 'ν' => "n", 'Ξ' => "X", 'ξ' => "x", 'Ο' => "O", 'ο' | 'ό' => "o",
        'Π' => "P", 'π' => "p", 'Ρ' => "R", 'ρ' => "r", 'Σ' => "S", 'σ' | 'ς' => "s",
        'Τ' => "T", 'τ' => "t", 'Υ' => "Y", 'υ' | 'ύ' => "y", 'Φ' => "F", 'φ' => "f",
        'Χ' => "Ch", 'χ' => "ch", 'Ψ' => "Ps", 'ψ' => "ps", 'Ω' => "O", 'ω' | 'ώ' => "o",
        _ => return None,
    })
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn parses_synced_lrc_lines() {
        let lrc = "[00:12.50][00:40.00]Hello OneCraft\n[00:05.100]Intro";
        let parsed = parse_lrc(lrc);
        assert_eq!(parsed.len(), 3);
        assert_eq!(parsed[0].time_ms, 5_100);
        assert_eq!(parsed[1].time_ms, 12_500);
        assert_eq!(parsed[2].time_ms, 40_000);
    }

    #[test]
    fn romanizes_hangul_and_devanagari() {
        assert!(has_non_latin_script("사랑"));
        assert_eq!(romanize("사랑"), "sarang");
        assert!(romanize("नमस्ते").contains("n"));
    }
}
