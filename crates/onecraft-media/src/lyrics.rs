//! Full Synced Lyrics, SRT/WebVTT Subtitle Engine & 6-Script Offline Romanizer:
//! - LRC & multi-tag timestamp parser + active line binary search
//! - SRT subtitle parser & SRT -> WebVTT converter
//! - Hangul Revised Romanization, Hiragana + Katakana Hepburn, Devanagari, Cyrillic, Greek & RTL detection

use onecraft_types::{LrcLine, ParsedLyricLine};
use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct SubtitleCue {
    pub index: usize,
    pub start_ms: i64,
    pub end_ms: i64,
    pub text: String,
}

/// Parse standard multi-tag LRC lyrics into sorted `LrcLine` entries.
pub fn parse_lrc_lines(raw_lrc: &str) -> Vec<LrcLine> {
    let mut out = Vec::new();
    for line in raw_lrc.lines() {
        let mut rest = line.trim();
        let mut timestamps = Vec::new();
        while rest.starts_with('[') {
            if let Some(close) = rest.find(']') {
                let tag = &rest[1..close];
                if let Some(ts) = parse_lrc_timestamp(tag) {
                    timestamps.push(ts);
                }
                rest = rest[close + 1..].trim_start();
            } else {
                break;
            }
        }
        if !timestamps.is_empty() && !rest.is_empty() {
            for ts in timestamps {
                out.push(LrcLine {
                    time_ms: ts,
                    text: rest.to_string(),
                });
            }
        }
    }
    out.sort_by_key(|l| l.time_ms);
    out
}

/// Binary-search the active lyric line index for a given playback position in milliseconds.
pub fn active_lyric_index(lines: &[LrcLine], position_ms: i64) -> Option<usize> {
    if lines.is_empty() || position_ms < lines[0].time_ms {
        return None;
    }
    let idx = lines.partition_point(|l| l.time_ms <= position_ms);
    idx.checked_sub(1)
}

/// Parse LRC or plain lyrics with automatic script detection & offline transliteration.
pub fn parse_lyrics_and_romanize(raw: &str, duration_ms: i64) -> Vec<ParsedLyricLine> {
    let synced = parse_lrc_lines(raw);
    if !synced.is_empty() {
        return synced
            .into_iter()
            .map(|l| ParsedLyricLine {
                timestamp_ms: l.time_ms,
                romanized: romanize_text(&l.text),
                is_rtl: contains_rtl(&l.text),
                text: l.text,
            })
            .collect();
    }

    let lines: Vec<&str> = raw.lines().filter(|l| !l.trim().is_empty()).collect();
    if lines.is_empty() {
        return Vec::new();
    }
    let step = if duration_ms > 0 {
        (duration_ms / lines.len() as i64).max(2000)
    } else {
        3500
    };
    lines
        .iter()
        .enumerate()
        .map(|(i, line)| {
            let text = line.trim();
            ParsedLyricLine {
                timestamp_ms: i as i64 * step,
                text: text.to_string(),
                romanized: romanize_text(text),
                is_rtl: contains_rtl(text),
            }
        })
        .collect()
}

/// Parse SubRip `.srt` subtitles into structured cues.
pub fn parse_srt_subtitles(raw_srt: &str) -> Vec<SubtitleCue> {
    let normalized = raw_srt.replace("\r\n", "\n");
    let mut cues = Vec::new();
    for block in normalized.split("\n\n") {
        let lines: Vec<&str> = block.lines().map(str::trim).filter(|l| !l.is_empty()).collect();
        if lines.len() < 2 {
            continue;
        }
        let timing_idx = lines.iter().position(|l| l.contains("-->"));
        let Some(t_idx) = timing_idx else { continue };
        let Some((s_str, e_str)) = lines[t_idx].split_once("-->") else { continue };
        let (Some(start_ms), Some(end_ms)) = (parse_srt_time(s_str), parse_srt_time(e_str)) else {
            continue;
        };
        let text = lines[t_idx + 1..].join("\n");
        cues.push(SubtitleCue {
            index: cues.len() + 1,
            start_ms,
            end_ms,
            text,
        });
    }
    cues
}

/// Convert SubRip `.srt` text into Media3-compatible `WEBVTT`.
pub fn srt_to_webvtt(raw_srt: &str) -> String {
    let cues = parse_srt_subtitles(raw_srt);
    let mut out = String::from("WEBVTT\n\n");
    for cue in cues {
        out.push_str(&format!(
            "{} --> {}\n{}\n\n",
            format_vtt_time(cue.start_ms),
            format_vtt_time(cue.end_ms),
            cue.text
        ));
    }
    out
}

fn parse_srt_time(raw: &str) -> Option<i64> {
    let cleaned = raw.trim().replace(',', ".");
    let parts: Vec<&str> = cleaned.split(':').collect();
    if parts.len() != 3 {
        return None;
    }
    let h: i64 = parts[0].trim().parse().ok()?;
    let m: i64 = parts[1].trim().parse().ok()?;
    let (s_str, ms_str) = parts[2].split_once('.').unwrap_or((parts[2], "0"));
    let s: i64 = s_str.trim().parse().ok()?;
    let ms: i64 = ms_str.trim().chars().take(3).collect::<String>().parse().unwrap_or(0);
    Some(h * 3_600_000 + m * 60_000 + s * 1_000 + ms)
}

fn format_vtt_time(ms: i64) -> String {
    let total = ms.max(0);
    let h = total / 3_600_000;
    let m = (total % 3_600_000) / 60_000;
    let s = (total % 60_000) / 1_000;
    let rem = total % 1_000;
    format!("{h:02}:{m:02}:{s:02}.{rem:03}")
}

fn parse_lrc_timestamp(tag: &str) -> Option<i64> {
    let (m_str, rest) = tag.split_once(':')?;
    let mins: i64 = m_str.trim().parse().ok()?;
    let (s_str, frac_str) = match rest.split_once('.') {
        Some((s, f)) => (s, f),
        None => (rest, "0"),
    };
    let secs: i64 = s_str.trim().parse().ok()?;
    let ms: i64 = match frac_str.len() {
        0 => 0,
        1 => frac_str.parse::<i64>().ok()? * 100,
        2 => frac_str.parse::<i64>().ok()? * 10,
        _ => frac_str[..3].parse::<i64>().ok()?,
    };
    Some(mins * 60_000 + secs * 1_000 + ms)
}

/// Detect whether text contains non-Latin script characters (Hangul, Kana, CJK, Devanagari, Cyrillic, Greek, Arabic/Hebrew).
pub fn has_non_latin_script(text: &str) -> bool {
    text.chars().any(|c| {
        ('\u{0370}'..='\u{03FF}').contains(&c)
            || ('\u{0400}'..='\u{04FF}').contains(&c)
            || ('\u{0590}'..='\u{06FF}').contains(&c)
            || ('\u{0900}'..='\u{097F}').contains(&c)
            || ('\u{3040}'..='\u{30FF}').contains(&c)
            || ('\u{AC00}'..='\u{D7AF}').contains(&c)
            || ('\u{4E00}'..='\u{9FFF}').contains(&c)
    })
}

fn contains_rtl(text: &str) -> bool {
    text.chars().any(|c| ('\u{0590}'..='\u{08FF}').contains(&c))
}

/// Offline 6-script Romanizer (Hangul, Hiragana, Katakana, Devanagari, Cyrillic, Greek).
pub fn romanize_text(text: &str) -> String {
    if text.is_ascii() {
        return text.to_string();
    }
    const CHO: [&str; 19] = [
        "g", "kk", "n", "d", "tt", "r", "m", "b", "pp", "s", "ss", "", "j", "jj", "ch", "k", "t",
        "p", "h",
    ];
    const JUNG: [&str; 21] = [
        "a", "ae", "ya", "yae", "eo", "e", "yeo", "ye", "o", "wa", "wae", "oe", "yo", "u", "wo",
        "we", "wi", "yu", "eu", "ui", "i",
    ];
    const JONG: [&str; 28] = [
        "", "k", "k", "k", "n", "n", "n", "t", "l", "l", "l", "l", "l", "l", "l", "l", "m", "p",
        "p", "t", "t", "ng", "t", "t", "k", "t", "p", "t",
    ];

    let mut out = String::with_capacity(text.len() * 2);
    for ch in text.chars() {
        let code = ch as u32;
        if (0xAC00..=0xD7A3).contains(&code) {
            let s_index = (code - 0xAC00) as usize;
            out.push_str(CHO[s_index / 588]);
            out.push_str(JUNG[(s_index % 588) / 28]);
            out.push_str(JONG[s_index % 28]);
            continue;
        }
        if let Some(kana) = romanize_kana(ch) {
            out.push_str(kana);
            continue;
        }
        if let Some(dev) = romanize_devanagari(ch) {
            out.push_str(dev);
            continue;
        }
        if let Some(cyr) = romanize_cyrillic_or_greek(ch) {
            out.push_str(cyr);
            continue;
        }
        out.push(ch);
    }
    out
}

fn romanize_kana(ch: char) -> Option<&'static str> {
    Some(match ch {
        'あ' | 'ア' => "a", 'い' | 'イ' => "i", 'う' | 'ウ' => "u", 'え' | 'エ' => "e", 'お' | 'オ' => "o",
        'か' | 'カ' => "ka", 'き' | 'キ' => "ki", 'く' | 'ク' => "ku", 'け' | 'ケ' => "ke", 'こ' | 'コ' => "ko",
        'さ' | 'サ' => "sa", 'し' | 'シ' => "shi", 'す' | 'ス' => "su", 'せ' | 'セ' => "se", 'そ' | 'ソ' => "so",
        'た' | 'タ' => "ta", 'ち' | 'チ' => "chi", 'つ' | 'ツ' => "tsu", 'て' | 'テ' => "te", 'と' | 'ト' => "to",
        'な' | 'ナ' => "na", 'に' | 'ニ' => "ni", 'ぬ' | 'ヌ' => "nu", 'ね' | 'ネ' => "ne", 'の' | 'ノ' => "no",
        'は' | 'ハ' => "ha", 'ひ' | 'ヒ' => "hi", 'ふ' | 'フ' => "fu", 'へ' | 'ヘ' => "he", 'ほ' | 'ホ' => "ho",
        'ま' | 'マ' => "ma", 'み' | 'ミ' => "mi", 'む' | 'ム' => "mu", 'め' | 'メ' => "me", 'も' | 'モ' => "mo",
        'や' | 'ヤ' => "ya", 'ゆ' | 'ユ' => "yu", 'よ' | 'ヨ' => "yo",
        'ら' | 'ラ' => "ra", 'り' | 'リ' => "ri", 'る' | 'ル' => "ru", 'れ' | 'レ' => "re", 'ろ' | 'ロ' => "ro",
        'わ' | 'ワ' => "wa", 'を' | 'ヲ' => "wo", 'ん' | 'ン' => "n",
        'が' | 'ガ' => "ga", 'ぎ' | 'ギ' => "gi", 'ぐ' | 'グ' => "gu", 'げ' | 'ゲ' => "ge", 'ご' | 'ゴ' => "go",
        'ざ' | 'ザ' => "za", 'じ' | 'ジ' => "ji", 'ず' | 'ズ' => "zu", 'ぜ' | 'ゼ' => "ze", 'ぞ' | 'ゾ' => "zo",
        'だ' | 'ダ' => "da", 'で' | 'デ' => "de", 'ど' | 'ド' => "do",
        'ば' | 'バ' => "ba", 'び' | 'ビ' => "bi", 'ぶ' | 'ブ' => "bu", 'べ' | 'ベ' => "be", 'ぼ' | 'ボ' => "bo",
        'ぱ' | 'パ' => "pa", 'ぴ' | 'ピ' => "pi", 'ぷ' | 'プ' => "pu", 'ぺ' | 'ペ' => "pe", 'ぽ' | 'ポ' => "po",
        _ => return None,
    })
}

fn romanize_devanagari(ch: char) -> Option<&'static str> {
    Some(match ch {
        'अ' => "a", 'आ' | 'ा' => "aa", 'इ' | 'ि' => "i", 'ई' | 'ी' => "ee",
        'उ' | 'ु' => "u", 'ऊ' | 'ू' => "oo", 'ए' | 'े' => "e", 'ऐ' | 'ै' => "ai",
        'ओ' | 'ो' => "o", 'औ' | 'ौ' => "au", 'ं' => "n", '्' => "",
        'क' => "ka", 'ख' => "kha", 'ग' => "ga", 'घ' => "gha", 'च' => "cha", 'छ' => "chha",
        'ज' => "ja", 'झ' => "jha", 'ट' => "ta", 'ठ' => "tha", 'ड' => "da", 'ढ' => "dha",
        'ण' => "na", 'त' => "ta", 'थ' => "tha", 'द' => "da", 'ध' => "dha", 'न' => "na",
        'प' => "pa", 'फ' => "pha", 'ब' => "ba", 'भ' => "bha", 'म' => "ma", 'य' => "ya",
        'र' => "ra", 'ल' => "la", 'व' => "va", 'श' => "sha", 'ष' => "sha", 'स' => "sa",
        'ह' => "ha",
        _ => return None,
    })
}

fn romanize_cyrillic_or_greek(ch: char) -> Option<&'static str> {
    Some(match ch {
        'а' | 'А' | 'α' | 'Α' => "a", 'б' | 'Б' | 'β' | 'Β' => "b", 'в' | 'В' => "v",
        'г' | 'Г' | 'γ' | 'Γ' => "g", 'д' | 'Д' | 'δ' | 'Δ' => "d", 'е' | 'Е' | 'ε' | 'Ε' => "e",
        'ж' | 'Ж' => "zh", 'з' | 'З' | 'ζ' | 'Ζ' => "z", 'и' | 'И' | 'ι' | 'Ι' => "i",
        'й' | 'Й' => "y", 'к' | 'К' | 'κ' | 'Κ' => "k", 'л' | 'Л' | 'λ' | 'Λ' => "l",
        'м' | 'М' | 'μ' | 'Μ' => "m", 'н' | 'Н' | 'ν' | 'Ν' => "n", 'о' | 'О' | 'ο' | 'Ο' => "o",
        'п' | 'П' | 'π' | 'Π' => "p", 'р' | 'Р' | 'ρ' | 'Ρ' => "r", 'с' | 'С' | 'σ' | 'ς' | 'Σ' => "s",
        'т' | 'Т' | 'τ' | 'Τ' => "t", 'у' | 'У' | 'υ' | 'Υ' => "u", 'ф' | 'Ф' | 'φ' | 'Φ' => "f",
        'х' | 'Х' => "kh", 'ц' | 'Ц' => "ts", 'ч' | 'Ч' => "ch", 'ш' | 'Ш' => "sh",
        'щ' | 'Щ' => "shch", 'ы' | 'Ы' => "y", 'э' | 'Э' => "e", 'ю' | 'Ю' => "yu",
        'я' | 'Я' => "ya", 'ω' | 'Ω' => "o", 'θ' | 'Θ' => "th",
        _ => return None,
    })
}
