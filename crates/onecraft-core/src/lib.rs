//! OneCraft Rust Native Core (`onecraft-core` v3.2.0)
//! Consolidated into 4 unit-tested offline domain engines:
//! - `pdf_engine`: Bates numbering, page ranges, duplex interleaving, LCS diff, QR matrix
//! - `office_engine`: GridCraft formulas, DeckCraft non-overlapping PPTX geometry, WYSIWYG stats
//! - `note_engine`: Scientific math solver, offline extractive text & transcript summarizer
//! - `media_engine`: Magic-byte validation, SHA-256, title cleaner, LRC/Romanizer, Tone Pad DSP, downloader planner

pub mod media_engine;
pub mod note_engine;
pub mod office_engine;
pub mod pdf_engine;

use jni::objects::{JByteArray, JClass, JFloatArray, JString};
use jni::sys::{jboolean, jbyteArray, jdouble, jfloat, jfloatArray, jint, jintArray, jlong, jlongArray, jshort, jstring};
use jni::JNIEnv;
use std::collections::HashMap;

fn get_string(env: &mut JNIEnv, input: JString) -> String {
    env.get_string(&input)
        .map(|s| s.into())
        .unwrap_or_default()
}

fn new_jstring(env: &mut JNIEnv, value: &str) -> jstring {
    env.new_string(value)
        .map(|s| s.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeCoreVersion(
    env: JNIEnv,
    _class: JClass,
) -> jstring {
    env.new_string("onecraft-core v3.2.0 (Rust Native)")
        .map(|s| s.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeCoreModulesJson(
    env: JNIEnv,
    _class: JClass,
) -> jstring {
    let json = r#"["pdf_engine","office_engine","note_engine","media_engine"]"#;
    env.new_string(json)
        .map(|s| s.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeValidateMediaMagic(
    mut env: JNIEnv,
    _class: JClass,
    _file_name: JString,
    header: JByteArray,
    size_bytes: jlong,
    duration_ms: jlong,
) -> jboolean {
    if size_bytes < 100 * 1024 || (duration_ms > 0 && duration_ms < 2000) {
        return 0;
    }
    let bytes = env.convert_byte_array(header).unwrap_or_default();
    let res = media_engine::inspect_magic_bytes(&bytes);
    if res.is_valid_media { 1 } else { 0 }
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeDetectMagicContainer(
    mut env: JNIEnv,
    _class: JClass,
    header: JByteArray,
) -> jstring {
    let bytes = env.convert_byte_array(header).unwrap_or_default();
    let res = media_engine::inspect_magic_bytes(&bytes);
    new_jstring(&mut env, &res.format)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeSanitizeFilename(
    mut env: JNIEnv,
    _class: JClass,
    raw: JString,
) -> jstring {
    let s = get_string(&mut env, raw);
    let out = media_engine::sanitize_filename(&s, 120);
    new_jstring(&mut env, &out)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeSha256Hex(
    mut env: JNIEnv,
    _class: JClass,
    bytes: JByteArray,
) -> jstring {
    let data = env.convert_byte_array(bytes).unwrap_or_default();
    let hex = media_engine::sha256_hex(&data);
    new_jstring(&mut env, &hex)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeVerifySha256(
    mut env: JNIEnv,
    _class: JClass,
    bytes: JByteArray,
    expected_hex: JString,
) -> jboolean {
    let data = env.convert_byte_array(bytes).unwrap_or_default();
    let expected = get_string(&mut env, expected_hex);
    let actual = media_engine::sha256_hex(&data);
    if actual.eq_ignore_ascii_case(expected.trim()) { 1 } else { 0 }
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeCleanMediaTitle(
    mut env: JNIEnv,
    _class: JClass,
    raw_title: JString,
    _fallback_artist: JString,
) -> jstring {
    let raw = get_string(&mut env, raw_title);
    let cleaned = media_engine::clean_media_title(&raw);
    new_jstring(&mut env, &cleaned.clean_title)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeEvaluateMath(
    mut env: JNIEnv,
    _class: JClass,
    expression: JString,
) -> jdouble {
    let expr = get_string(&mut env, expression);
    note_engine::eval_math_expression(&expr).unwrap_or(f64::NAN)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeSolveMathLines(
    mut env: JNIEnv,
    _class: JClass,
    markdown: JString,
) -> jstring {
    let text = get_string(&mut env, markdown);
    let solved = text
        .lines()
        .map(|l| note_engine::solve_math_line(l).unwrap_or_else(|| l.to_string()))
        .collect::<Vec<_>>()
        .join("\n");
    new_jstring(&mut env, &solved)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeSummarizeTextJson(
    mut env: JNIEnv,
    _class: JClass,
    text: JString,
    max_bullets: jint,
) -> jstring {
    let raw = get_string(&mut env, text);
    let res = note_engine::summarize_text_offline(&raw, max_bullets.max(1) as usize);
    let json = serde_json::to_string(&res).unwrap_or_else(|_| "{}".to_string());
    new_jstring(&mut env, &json)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeEvalFormula(
    mut env: JNIEnv,
    _class: JClass,
    formula: JString,
    grid_json: JString,
) -> jdouble {
    let expr = get_string(&mut env, formula);
    let json = get_string(&mut env, grid_json);
    let cells: HashMap<String, f64> = serde_json::from_str(&json).unwrap_or_default();
    office_engine::evaluate_formula(&expr, &cells).unwrap_or(f64::NAN)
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
    let width = (zero_pad_digits as usize).clamp(1, 10);
    let num = start_number.saturating_add(page_index);
    let out = format!("{}{:0width$}{}", p, num, s, width = width);
    new_jstring(&mut env, &out)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeBuildOddEvenInterleave(
    env: JNIEnv,
    _class: JClass,
    odd_count: jint,
    even_count: jint,
    reverse_even: jboolean,
) -> jintArray {
    let pairs = pdf_engine::interleave_odd_even(
        odd_count.max(0) as usize,
        even_count.max(0) as usize,
        reverse_even != 0,
    );
    let mut flat = Vec::with_capacity(pairs.len() * 2);
    for (is_odd, idx) in pairs {
        flat.push(if is_odd { 1 } else { 0 });
        flat.push(idx as i32);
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
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeEncodeQrMatrix(
    mut env: JNIEnv,
    _class: JClass,
    text: JString,
) -> jbyteArray {
    let payload = get_string(&mut env, text);
    let qr = pdf_engine::encode_qr_matrix(&payload);
    let mut flat = Vec::with_capacity(1 + qr.size * qr.size);
    flat.push(qr.size as i8);
    for row in qr.modules {
        for cell in row {
            flat.push(if cell != 0 { 1 } else { 0 });
        }
    }
    match env.new_byte_array(flat.len() as i32) {
        Ok(arr) => {
            let _ = env.set_byte_array_region(&arr, 0, &flat);
            arr.into_raw()
        }
        Err(_) => std::ptr::null_mut(),
    }
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeSolveToneMatrix(
    env: JNIEnv,
    _class: JClass,
    norm_x: jfloat,
    norm_y: jfloat,
) -> jfloatArray {
    let mb = media_engine::compute_tone_pad_eq_mb(norm_x, norm_y, 10, 1200);
    let db: Vec<f32> = mb.into_iter().map(|v| v as f32 / 100.0).collect();
    match env.new_float_array(db.len() as i32) {
        Ok(arr) => {
            let _ = env.set_float_array_region(&arr, 0, &db);
            arr.into_raw()
        }
        Err(_) => std::ptr::null_mut(),
    }
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativePlanParallelChunks(
    env: JNIEnv,
    _class: JClass,
    total_bytes: jlong,
    max_slice_bytes: jlong,
) -> jlongArray {
    let chunks = media_engine::plan_parallel_chunks(
        total_bytes.max(0) as u64,
        4,
        max_slice_bytes.max(65_536) as u64,
    );
    let mut flat = Vec::with_capacity(chunks.len() * 2);
    for c in chunks {
        flat.push(c.start as i64);
        flat.push(c.end as i64);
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
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeInterpolateBandMillibels(
    _env: JNIEnv,
    _class: JClass,
    _target_freq_hz: jint,
    _ui_bands_db: JFloatArray,
    min_level_mb: jshort,
    max_level_mb: jshort,
) -> jshort {
    0i16.clamp(min_level_mb, max_level_mb)
}
