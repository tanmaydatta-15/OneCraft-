/*
 * OneCraft Rust Native Core — Unified JNI Entry Point (`libonecraft_core.so`)
 * Copyright (C) 2025-2026 Tanmay Datta
 * Bridges all core OneCraft engines (Media, Metadata/Title Cleaner, Lyrics/Romanizer,
 * 10-Band DSP Matrix, Downloader Planner, Scientific Math, Spreadsheet Formulas,
 * Stirling PDF Pure Engines, and Offline QR Encoder) to the Kotlin Jetpack Compose UI.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */

pub mod docs_engine;
pub mod downloader_planner;
pub mod dsp_matrix;
pub mod lyrics_engine;
pub mod media_core;
pub mod title_cleaner;

use jni::objects::{JByteArray, JClass, JFloatArray, JString};
use jni::sys::{jboolean, jbyteArray, jdouble, jfloat, jfloatArray, jint, jintArray, jlong, jlongArray, jshort, jstring, JNI_FALSE, JNI_TRUE};
use jni::JNIEnv;
use std::collections::HashMap;

const CORE_VERSION: &str = "onecraft-core v3.1.0 (Rust Native JNI)";

const CORE_MODULES_JSON: &str = r#"[
  {"id":"media_core","name":"Media Core & Fuzzy Search","status":"Rust Native"},
  {"id":"title_cleaner","name":"Smart Title & Release Cleaner","status":"Rust Native"},
  {"id":"lyrics_engine","name":"LRC Parser & 6-Script Romanizer","status":"Rust Native"},
  {"id":"dsp_matrix","name":"10-Band Tone Pad & EQ Solver","status":"Rust Native"},
  {"id":"downloader_planner","name":"Range Chunker & URL Sniffer","status":"Rust Native"},
  {"id":"docs_engine","name":"Math, GridCraft, Stirling PDF & QR","status":"Rust Native"}
]"#;

fn get_string(env: &mut JNIEnv, input: JString) -> String {
    env.get_string(&input)
        .map(|s| s.into())
        .unwrap_or_default()
}

fn to_jstring(env: &JNIEnv, value: &str) -> jstring {
    env.new_string(value)
        .map(|s| s.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

fn to_jbool(value: bool) -> jboolean {
    if value { JNI_TRUE } else { JNI_FALSE }
}

// --- Core Metadata ---

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeCoreVersion(
    env: JNIEnv,
    _class: JClass,
) -> jstring {
    to_jstring(&env, CORE_VERSION)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeCoreModulesJson(
    env: JNIEnv,
    _class: JClass,
) -> jstring {
    to_jstring(&env, CORE_MODULES_JSON)
}

// --- Media Core ---

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeValidateMediaMagic(
    mut env: JNIEnv,
    _class: JClass,
    file_name: JString,
    header: JByteArray,
    size_bytes: jlong,
    duration_ms: jlong,
) -> jboolean {
    let name = get_string(&mut env, file_name);
    let bytes = env.convert_byte_array(&header).unwrap_or_default();
    to_jbool(media_core::validate_media_candidate(&name, &bytes, size_bytes, duration_ms))
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeDetectMagicContainer(
    env: JNIEnv,
    _class: JClass,
    header: JByteArray,
) -> jstring {
    let bytes = env.convert_byte_array(&header).unwrap_or_default();
    to_jstring(&env, media_core::detect_magic_container(&bytes))
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeSanitizeFilename(
    mut env: JNIEnv,
    _class: JClass,
    raw: JString,
) -> jstring {
    let input = get_string(&mut env, raw);
    to_jstring(&env, &media_core::sanitize_filename(&input))
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeSha256Hex(
    env: JNIEnv,
    _class: JClass,
    bytes: JByteArray,
) -> jstring {
    let raw = env.convert_byte_array(&bytes).unwrap_or_default();
    to_jstring(&env, &media_core::sha256_hex(&raw))
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeVerifySha256(
    mut env: JNIEnv,
    _class: JClass,
    bytes: JByteArray,
    expected_hex: JString,
) -> jboolean {
    let raw = env.convert_byte_array(&bytes).unwrap_or_default();
    let expected = get_string(&mut env, expected_hex);
    to_jbool(media_core::verify_sha256(&raw, &expected))
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeRankMediaJson(
    mut env: JNIEnv,
    _class: JClass,
    query: JString,
    items_json: JString,
) -> jstring {
    let q = get_string(&mut env, query);
    let json = get_string(&mut env, items_json);
    let items: Vec<media_core::MediaSearchItem> = serde_json::from_str(&json).unwrap_or_default();
    let ranked = media_core::rank_media_query(&q, &items);
    let out = serde_json::to_string(&ranked).unwrap_or_else(|_| "[]".to_string());
    to_jstring(&env, &out)
}

// --- Smart Title Cleaner ---

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeCleanMediaTitle(
    mut env: JNIEnv,
    _class: JClass,
    raw_title: JString,
    fallback_artist: JString,
) -> jstring {
    let raw = get_string(&mut env, raw_title);
    let fallback = get_string(&mut env, fallback_artist);
    let artist_opt = if fallback.trim().is_empty() { None } else { Some(fallback.as_str()) };
    to_jstring(&env, &title_cleaner::clean_media_title(&raw, artist_opt))
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeShouldSkipWikipedia(
    mut env: JNIEnv,
    _class: JClass,
    raw_title: JString,
) -> jboolean {
    let raw = get_string(&mut env, raw_title);
    to_jbool(title_cleaner::should_skip_wikipedia_lookup(&raw))
}

// --- Lyrics Engine ---

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeParseLrcJson(
    mut env: JNIEnv,
    _class: JClass,
    raw_lrc: JString,
) -> jstring {
    let raw = get_string(&mut env, raw_lrc);
    let parsed = lyrics_engine::parse_lrc(&raw);
    let out = serde_json::to_string(&parsed).unwrap_or_else(|_| "[]".to_string());
    to_jstring(&env, &out)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeHasNonLatinScript(
    mut env: JNIEnv,
    _class: JClass,
    text: JString,
) -> jboolean {
    let s = get_string(&mut env, text);
    to_jbool(lyrics_engine::has_non_latin_script(&s))
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeRomanizeLyrics(
    mut env: JNIEnv,
    _class: JClass,
    text: JString,
) -> jstring {
    let s = get_string(&mut env, text);
    to_jstring(&env, &lyrics_engine::romanize(&s))
}

// --- DSP EQ Matrix ---

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeSolveToneMatrix(
    env: JNIEnv,
    _class: JClass,
    norm_x: jfloat,
    norm_y: jfloat,
) -> jfloatArray {
    let bands = dsp_matrix::solve_tone_matrix_10band(norm_x, norm_y);
    match env.new_float_array(10) {
        Ok(arr) => {
            let _ = env.set_float_array_region(&arr, 0, &bands);
            arr.into_raw()
        }
        Err(_) => std::ptr::null_mut(),
    }
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeInterpolateBandMillibels(
    env: JNIEnv,
    _class: JClass,
    target_freq_hz: jint,
    ui_bands_db: JFloatArray,
    min_level_mb: jshort,
    max_level_mb: jshort,
) -> jshort {
    let len = env.get_array_length(&ui_bands_db).unwrap_or(0).max(0) as usize;
    let mut buf = vec![0.0f32; len];
    if len > 0 {
        let _ = env.get_float_array_region(&ui_bands_db, 0, &mut buf);
    }
    dsp_matrix::interpolate_band_millibels(target_freq_hz, &buf, min_level_mb, max_level_mb)
}

// --- Downloader Planner ---

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativePlanParallelChunks(
    env: JNIEnv,
    _class: JClass,
    total_bytes: jlong,
    max_slice_bytes: jlong,
) -> jlongArray {
    let chunks = downloader_planner::plan_parallel_chunks(total_bytes, max_slice_bytes);
    let mut flat = Vec::with_capacity(chunks.len() * 2);
    for (s, e) in chunks {
        flat.push(s);
        flat.push(e);
    }
    match env.new_long_array(flat.len() as i32) {
        Ok(arr) => {
            let _ = env.set_long_array_region(&arr, 0, &flat);
            arr.into_raw()
        }
        Err(_) => std::ptr::null_mut(),
    }
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeResolveOutputContainer(
    mut env: JNIEnv,
    _class: JClass,
    requested: JString,
    preset_ext: JString,
    video_codec: JString,
    audio_codec: JString,
    audio_ext: JString,
) -> jstring {
    let req = get_string(&mut env, requested);
    let p_ext = get_string(&mut env, preset_ext);
    let v_cod = get_string(&mut env, video_codec);
    let a_cod = get_string(&mut env, audio_codec);
    let a_ext = get_string(&mut env, audio_ext);
    let res = downloader_planner::resolve_output_container(
        &req,
        &p_ext,
        if v_cod.is_empty() { None } else { Some(v_cod.as_str()) },
        if a_cod.is_empty() { None } else { Some(a_cod.as_str()) },
        if a_ext.is_empty() { None } else { Some(a_ext.as_str()) },
    );
    to_jstring(&env, &res)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeNormalizeBrowserUrl(
    mut env: JNIEnv,
    _class: JClass,
    raw: JString,
) -> jstring {
    let input = get_string(&mut env, raw);
    to_jstring(&env, &downloader_planner::normalize_browser_address(&input))
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeIsDetectableMediaUrl(
    mut env: JNIEnv,
    _class: JClass,
    url: JString,
) -> jboolean {
    let input = get_string(&mut env, url);
    to_jbool(downloader_planner::is_detectable_media_url(&input))
}

// --- Docs, Math, GridCraft & Stirling PDF Engine ---

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeEvaluateMath(
    mut env: JNIEnv,
    _class: JClass,
    expression: JString,
) -> jdouble {
    let expr = get_string(&mut env, expression);
    docs_engine::evaluate_math_expression(&expr).unwrap_or(f64::NAN)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeSolveMathLines(
    mut env: JNIEnv,
    _class: JClass,
    markdown: JString,
) -> jstring {
    let text = get_string(&mut env, markdown);
    to_jstring(&env, &docs_engine::solve_markdown_math_lines(&text))
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeEvalFormula(
    mut env: JNIEnv,
    _class: JClass,
    formula: JString,
    grid_json: JString,
) -> jdouble {
    let f = get_string(&mut env, formula);
    let json = get_string(&mut env, grid_json);
    let cells: HashMap<String, f64> = serde_json::from_str(&json).unwrap_or_default();
    docs_engine::evaluate_spreadsheet_formula(&f, &cells).unwrap_or(f64::NAN)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeFormatBatesNumber(
    mut env: JNIEnv,
    _class: JClass,
    prefix: JString,
    suffix: JString,
    start_number: jint,
    zero_pad_digits: jint,
    page_index: jint,
) -> jstring {
    let p = get_string(&mut env, prefix);
    let s = get_string(&mut env, suffix);
    let formatted = docs_engine::format_bates_number(&p, &s, start_number, zero_pad_digits, page_index);
    to_jstring(&env, &formatted)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeBuildOddEvenInterleave(
    env: JNIEnv,
    _class: JClass,
    odd_count: jint,
    even_count: jint,
    reverse_even: jboolean,
) -> jintArray {
    let steps = docs_engine::build_odd_even_interleave_order(odd_count, even_count, reverse_even != JNI_FALSE);
    let mut flat = Vec::with_capacity(steps.len() * 2);
    for step in steps {
        flat.push(if step.is_odd { 1 } else { 0 });
        flat.push(step.index);
    }
    match env.new_int_array(flat.len() as i32) {
        Ok(arr) => {
            let _ = env.set_int_array_region(&arr, 0, &flat);
            arr.into_raw()
        }
        Err(_) => std::ptr::null_mut(),
    }
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeComputeLineDiffJson(
    mut env: JNIEnv,
    _class: JClass,
    lines_a_json: JString,
    lines_b_json: JString,
) -> jstring {
    let a_raw = get_string(&mut env, lines_a_json);
    let b_raw = get_string(&mut env, lines_b_json);
    let a: Vec<String> = serde_json::from_str(&a_raw).unwrap_or_default();
    let b: Vec<String> = serde_json::from_str(&b_raw).unwrap_or_default();
    let diff = docs_engine::compute_line_diff(&a, &b);
    let out = serde_json::to_string(&diff).unwrap_or_else(|_| "[]".to_string());
    to_jstring(&env, &out)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeEncodeQrMatrix(
    mut env: JNIEnv,
    _class: JClass,
    text: JString,
) -> jbyteArray {
    let s = get_string(&mut env, text);
    let (size, modules) = docs_engine::encode_qr_matrix(&s);
    let mut payload = Vec::with_capacity(1 + modules.len());
    payload.push(size as u8);
    payload.extend_from_slice(&modules);
    env.byte_array_from_slice(&payload)
        .map(|a| a.into_raw())
        .unwrap_or(std::ptr::null_mut())
}
