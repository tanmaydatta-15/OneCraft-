//! OneCraft Unified Rust Core & Android JNI Bridge (`onecraft-core` -> `libonecraft_core.so`)
//!
//! 9-Crate Pure-Rust Engine Workspace with thin Kotlin + Jetpack Compose Android UI shell.

pub use onecraft_app_state;
pub use onecraft_browser;
pub use onecraft_media;
pub use onecraft_notes;
pub use onecraft_office;
pub use onecraft_pdf;
pub use onecraft_storage;
pub use onecraft_types;

use jni::objects::{JByteArray, JClass, JFloatArray, JString};
use jni::sys::{
    jboolean, jbyteArray, jdouble, jfloat, jfloatArray, jint, jintArray, jlong, jlongArray, jshort,
    jstring, JNI_FALSE, JNI_TRUE,
};
use jni::JNIEnv;
use onecraft_types::{CrateModuleInfo, DocumentDedupKey, MediaSearchItem};
use std::collections::{BTreeMap, HashMap};

pub const CORE_VERSION: &str = "onecraft-core v4.1.0 (9-Crate Rust Workspace)";

/// Return the inventory of all 9 workspace crates powering OneCraft.
pub fn workspace_modules() -> Vec<CrateModuleInfo> {
    vec![
        CrateModuleInfo {
            id: "onecraft-types".to_string(),
            crate_name: "onecraft_types".to_string(),
            path: "crates/onecraft-types".to_string(),
            summary: "Shared Domain Models, IPC DTOs & Error Types".to_string(),
        },
        CrateModuleInfo {
            id: "onecraft-pdf".to_string(),
            crate_name: "onecraft_pdf".to_string(),
            path: "crates/onecraft-pdf".to_string(),
            summary: "Pure-Rust PDF Parser/Writer, Deck, N-Up, Redaction, Diff, QR & Reader State".to_string(),
        },
        CrateModuleInfo {
            id: "onecraft-office".to_string(),
            crate_name: "onecraft_office".to_string(),
            path: "crates/onecraft-office".to_string(),
            summary: "WordCraft DOCX, GridCraft 20+ Formulas/CSV/XLSX, DeckCraft PPTX & Templates".to_string(),
        },
        CrateModuleInfo {
            id: "onecraft-notes".to_string(),
            crate_name: "onecraft_notes".to_string(),
            path: "crates/onecraft-notes".to_string(),
            summary: "Scientific Math Solver, Extractive Summarizer, Tags & Section PIN Lock".to_string(),
        },
        CrateModuleInfo {
            id: "onecraft-media".to_string(),
            crate_name: "onecraft_media".to_string(),
            path: "crates/onecraft-media".to_string(),
            summary: "MP4/FLAC/ID3 Parser, 6-Script Lyrics/SRT/VTT, Biquad DSP, 15 EQ Presets & Codecs".to_string(),
        },
        CrateModuleInfo {
            id: "onecraft-browser".to_string(),
            crate_name: "onecraft_browser".to_string(),
            path: "crates/onecraft-browser".to_string(),
            summary: "Omnibox, Tracker Stripper, Adblock, HLS Sniffer, Downloader Planner & Tabs".to_string(),
        },
        CrateModuleInfo {
            id: "onecraft-storage".to_string(),
            crate_name: "onecraft_storage".to_string(),
            path: "crates/onecraft-storage".to_string(),
            summary: "Canonical Vault Dedup, Pure-Rust RFC 3284 VCDIFF OTA Patcher & App Lock".to_string(),
        },
        CrateModuleInfo {
            id: "onecraft-app-state".to_string(),
            crate_name: "onecraft_app_state".to_string(),
            path: "crates/onecraft-app-state".to_string(),
            summary: "Navigation Router, Deep Links, Unified Offline Settings & Player Queue State".to_string(),
        },
        CrateModuleInfo {
            id: "onecraft-core".to_string(),
            crate_name: "onecraft_core".to_string(),
            path: "crates/onecraft-core".to_string(),
            summary: "Unified Android JNI Bridge (libonecraft_core.so • 44 Exports)".to_string(),
        },
    ]
}

fn read_jstring(env: &mut JNIEnv, s: JString) -> String {
    env.get_string(&s).map(|v| v.into()).unwrap_or_default()
}

fn to_jstring(env: &JNIEnv, s: &str) -> jstring {
    env.new_string(s)
        .map(|v| v.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

// ============================================================================
// 0. Core Metadata & Workspace Inventory
// ============================================================================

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
    let json = serde_json::to_string(&workspace_modules()).unwrap_or_else(|_| "[]".to_string());
    to_jstring(&env, &json)
}

// ============================================================================
// 1. Media Core (`onecraft-media`)
// ============================================================================

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeValidateMediaMagic(
    mut env: JNIEnv,
    _class: JClass,
    file_name: JString,
    header: JByteArray,
    size_bytes: jlong,
    duration_ms: jlong,
) -> jboolean {
    let name = read_jstring(&mut env, file_name);
    let bytes = env.convert_byte_array(header).unwrap_or_default();
    if onecraft_media::validate_media_candidate(&name, &bytes, size_bytes, duration_ms) {
        JNI_TRUE
    } else {
        JNI_FALSE
    }
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeDetectMagicContainer(
    env: JNIEnv,
    _class: JClass,
    header: JByteArray,
) -> jstring {
    let bytes = env.convert_byte_array(header).unwrap_or_default();
    let format = onecraft_media::detect_magic_container(&bytes);
    to_jstring(&env, &format)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeSanitizeFilename(
    mut env: JNIEnv,
    _class: JClass,
    raw: JString,
) -> jstring {
    let input = read_jstring(&mut env, raw);
    let cleaned = onecraft_media::sanitize_filename(&input, 120);
    to_jstring(&env, &cleaned)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeSha256Hex(
    env: JNIEnv,
    _class: JClass,
    bytes: JByteArray,
) -> jstring {
    let raw = env.convert_byte_array(bytes).unwrap_or_default();
    let hex = onecraft_media::sha256_hex(&raw);
    to_jstring(&env, &hex)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeVerifySha256(
    mut env: JNIEnv,
    _class: JClass,
    bytes: JByteArray,
    expected_hex: JString,
) -> jboolean {
    let raw = env.convert_byte_array(bytes).unwrap_or_default();
    let expected = read_jstring(&mut env, expected_hex);
    if onecraft_media::verify_sha256(&raw, &expected) {
        JNI_TRUE
    } else {
        JNI_FALSE
    }
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeRankMediaJson(
    mut env: JNIEnv,
    _class: JClass,
    query: JString,
    items_json: JString,
) -> jstring {
    let q = read_jstring(&mut env, query);
    let raw_json = read_jstring(&mut env, items_json);
    let items: Vec<MediaSearchItem> = serde_json::from_str(&raw_json).unwrap_or_default();
    let hits = onecraft_media::rank_media_items(&q, &items);
    let json = serde_json::to_string(&hits).unwrap_or_else(|_| "[]".to_string());
    to_jstring(&env, &json)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeCleanMediaTitle(
    mut env: JNIEnv,
    _class: JClass,
    raw_title: JString,
    fallback_artist: JString,
) -> jstring {
    let raw = read_jstring(&mut env, raw_title);
    let artist = read_jstring(&mut env, fallback_artist);
    let cleaned = onecraft_media::clean_media_title(&raw);
    let out = if cleaned.clean_title.is_empty() && !artist.is_empty() {
        artist
    } else {
        cleaned.clean_title
    };
    to_jstring(&env, &out)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeShouldSkipWikipedia(
    mut env: JNIEnv,
    _class: JClass,
    raw_title: JString,
) -> jboolean {
    let raw = read_jstring(&mut env, raw_title);
    if onecraft_media::should_skip_wikipedia(&raw) {
        JNI_TRUE
    } else {
        JNI_FALSE
    }
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeParseLrcJson(
    mut env: JNIEnv,
    _class: JClass,
    raw_lrc: JString,
) -> jstring {
    let raw = read_jstring(&mut env, raw_lrc);
    let lines = onecraft_media::parse_lrc_lines(&raw);
    let json = serde_json::to_string(&lines).unwrap_or_else(|_| "[]".to_string());
    to_jstring(&env, &json)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeHasNonLatinScript(
    mut env: JNIEnv,
    _class: JClass,
    text: JString,
) -> jboolean {
    let s = read_jstring(&mut env, text);
    if onecraft_media::has_non_latin_script(&s) {
        JNI_TRUE
    } else {
        JNI_FALSE
    }
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeRomanizeLyrics(
    mut env: JNIEnv,
    _class: JClass,
    text: JString,
) -> jstring {
    let s = read_jstring(&mut env, text);
    let out = onecraft_media::romanize_text(&s);
    to_jstring(&env, &out)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeConvertSrtToVtt(
    mut env: JNIEnv,
    _class: JClass,
    raw_srt: JString,
) -> jstring {
    let srt = read_jstring(&mut env, raw_srt);
    let vtt = onecraft_media::srt_to_webvtt(&srt);
    to_jstring(&env, &vtt)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeExtractChaptersJson(
    mut env: JNIEnv,
    _class: JClass,
    description: JString,
) -> jstring {
    let desc = read_jstring(&mut env, description);
    let chapters = onecraft_media::extract_chapter_markers(&desc);
    let json = serde_json::to_string(&chapters).unwrap_or_else(|_| "[]".to_string());
    to_jstring(&env, &json)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeSolveToneMatrix(
    env: JNIEnv,
    _class: JClass,
    norm_x: jfloat,
    norm_y: jfloat,
) -> jfloatArray {
    let bands = onecraft_media::solve_tone_matrix_10band(norm_x, norm_y);
    match env.new_float_array(bands.len() as i32) {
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
    onecraft_media::interpolate_band_millibels(target_freq_hz, &buf, min_level_mb, max_level_mb)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeScoreCodecJson(
    mut env: JNIEnv,
    _class: JClass,
    codec_name: JString,
    is_hardware: jboolean,
    max_height: jint,
) -> jstring {
    let name = read_jstring(&mut env, codec_name);
    let score = onecraft_media::score_codec_capability(&name, is_hardware != 0, max_height);
    let json = serde_json::to_string(&score).unwrap_or_else(|_| "{}".to_string());
    to_jstring(&env, &json)
}

// ============================================================================
// 2. Browser & Downloader Planner (`onecraft-browser`)
// ============================================================================

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativePlanParallelChunks(
    env: JNIEnv,
    _class: JClass,
    total_bytes: jlong,
    max_slice_bytes: jlong,
) -> jlongArray {
    let slices: Vec<jlong> = onecraft_browser::plan_parallel_slices_by_max(
        total_bytes.max(0) as u64,
        max_slice_bytes.max(1) as u64,
    )
    .into_iter()
    .map(|v| v as jlong)
    .collect();
    match env.new_long_array(slices.len() as i32) {
        Ok(arr) => {
            let _ = env.set_long_array_region(&arr, 0, &slices);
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
    let req = read_jstring(&mut env, requested);
    let p_ext = read_jstring(&mut env, preset_ext);
    let vc = read_jstring(&mut env, video_codec);
    let ac = read_jstring(&mut env, audio_codec);
    let a_ext = read_jstring(&mut env, audio_ext);
    let out = onecraft_browser::resolve_output_container_name(&req, &p_ext, &vc, &ac, &a_ext);
    to_jstring(&env, &out)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeNormalizeBrowserUrl(
    mut env: JNIEnv,
    _class: JClass,
    raw: JString,
) -> jstring {
    let input = read_jstring(&mut env, raw);
    let normalized = onecraft_browser::normalize_browser_url(&input, "DuckDuckGo");
    to_jstring(&env, &normalized)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeNormalizeBrowserUrlWithEngine(
    mut env: JNIEnv,
    _class: JClass,
    raw: JString,
    search_engine: JString,
) -> jstring {
    let input = read_jstring(&mut env, raw);
    let engine = read_jstring(&mut env, search_engine);
    let normalized = onecraft_browser::normalize_browser_url(&input, &engine);
    to_jstring(&env, &normalized)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeStripTrackingParams(
    mut env: JNIEnv,
    _class: JClass,
    url: JString,
) -> jstring {
    let u = read_jstring(&mut env, url);
    let cleaned = onecraft_browser::strip_tracking_params(&u);
    to_jstring(&env, &cleaned)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeIsDetectableMediaUrl(
    mut env: JNIEnv,
    _class: JClass,
    url: JString,
) -> jboolean {
    let u = read_jstring(&mut env, url);
    if onecraft_browser::is_detectable_media_url(&u) {
        JNI_TRUE
    } else {
        JNI_FALSE
    }
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeIsBlockedTrackerHost(
    mut env: JNIEnv,
    _class: JClass,
    host: JString,
) -> jboolean {
    let h = read_jstring(&mut env, host);
    if onecraft_browser::is_blocked_tracker_host(&h) {
        JNI_TRUE
    } else {
        JNI_FALSE
    }
}

// ============================================================================
// 3. Notes & Knowledge Engine (`onecraft-notes`)
// ============================================================================

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeEvaluateMath(
    mut env: JNIEnv,
    _class: JClass,
    expression: JString,
) -> jdouble {
    let expr = read_jstring(&mut env, expression);
    onecraft_notes::eval_math_expression(&expr).unwrap_or(f64::NAN)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeSolveMathLines(
    mut env: JNIEnv,
    _class: JClass,
    markdown: JString,
) -> jstring {
    let md = read_jstring(&mut env, markdown);
    let solved = onecraft_notes::solve_math_lines_in_text(&md);
    to_jstring(&env, &solved)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeSummarizeTextJson(
    mut env: JNIEnv,
    _class: JClass,
    text: JString,
    max_bullets: jint,
) -> jstring {
    let input = read_jstring(&mut env, text);
    let result = onecraft_notes::summarize_text_offline(&input, max_bullets.max(1) as usize);
    let json = serde_json::to_string(&result).unwrap_or_else(|_| "{}".to_string());
    to_jstring(&env, &json)
}

// ============================================================================
// 4. Office Engine (`onecraft-office`)
// ============================================================================

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeEvalFormula(
    mut env: JNIEnv,
    _class: JClass,
    formula: JString,
    grid_json: JString,
) -> jdouble {
    let expr = read_jstring(&mut env, formula);
    let raw_cells = read_jstring(&mut env, grid_json);
    let cells: HashMap<String, f64> = serde_json::from_str(&raw_cells).unwrap_or_default();
    onecraft_office::evaluate_formula(&expr, &cells).unwrap_or(f64::NAN)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeEvaluateSheetGridJson(
    mut env: JNIEnv,
    _class: JClass,
    cells_json: JString,
) -> jstring {
    let raw = read_jstring(&mut env, cells_json);
    let map: BTreeMap<String, String> = serde_json::from_str(&raw).unwrap_or_default();
    let evaluated = onecraft_office::evaluate_sheet_grid(&map);
    let json = serde_json::to_string(&evaluated).unwrap_or_else(|_| "{}".to_string());
    to_jstring(&env, &json)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeBuildXlsxSheetXml(
    mut env: JNIEnv,
    _class: JClass,
    rows_json: JString,
) -> jstring {
    let raw = read_jstring(&mut env, rows_json);
    let rows: Vec<Vec<String>> = serde_json::from_str(&raw).unwrap_or_default();
    let xml = onecraft_office::build_xlsx_sheet_xml(&rows);
    to_jstring(&env, &xml)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeBuildPptxSlideXml(
    mut env: JNIEnv,
    _class: JClass,
    title: JString,
    body_lines_json: JString,
) -> jstring {
    let t = read_jstring(&mut env, title);
    let raw = read_jstring(&mut env, body_lines_json);
    let lines: Vec<String> = serde_json::from_str(&raw).unwrap_or_default();
    let xml = onecraft_office::build_pptx_slide_xml(&t, &lines);
    to_jstring(&env, &xml)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeBuildDocxXml(
    mut env: JNIEnv,
    _class: JClass,
    title: JString,
    paragraphs_json: JString,
) -> jstring {
    let t = read_jstring(&mut env, title);
    let raw = read_jstring(&mut env, paragraphs_json);
    let paragraphs: Vec<String> = serde_json::from_str(&raw).unwrap_or_default();
    let xml = onecraft_office::build_docx_document_xml(&t, &paragraphs);
    to_jstring(&env, &xml)
}

// ============================================================================
// 5. PDF Engine (`onecraft-pdf`)
// ============================================================================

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
    let pre = read_jstring(&mut env, prefix);
    let suf = read_jstring(&mut env, suffix);
    let out = onecraft_pdf::format_bates_number(
        &pre,
        &suf,
        start_number,
        zero_pad_digits.max(1) as usize,
        page_index.max(0) as usize,
    );
    to_jstring(&env, &out)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeParsePageRanges(
    mut env: JNIEnv,
    _class: JClass,
    spec: JString,
    total_pages: jint,
) -> jintArray {
    let s = read_jstring(&mut env, spec);
    let indices: Vec<jint> = onecraft_pdf::parse_page_ranges(&s, total_pages.max(0) as usize)
        .into_iter()
        .map(|i| i as jint)
        .collect();
    match env.new_int_array(indices.len() as i32) {
        Ok(arr) => {
            let _ = env.set_int_array_region(&arr, 0, &indices);
            arr.into_raw()
        }
        Err(_) => std::ptr::null_mut(),
    }
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeBuildOddEvenInterleave(
    env: JNIEnv,
    _class: JClass,
    odd_count: jint,
    even_count: jint,
    reverse_even: jboolean,
) -> jintArray {
    let pairs = onecraft_pdf::interleave_odd_even(
        odd_count.max(0) as usize,
        even_count.max(0) as usize,
        reverse_even != 0,
    );
    let mut flat = Vec::with_capacity(pairs.len() * 2);
    for (is_odd, idx) in pairs {
        flat.push(if is_odd { 1 } else { 0 });
        flat.push(idx as jint);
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
    let a_raw = read_jstring(&mut env, lines_a_json);
    let b_raw = read_jstring(&mut env, lines_b_json);
    let lines_a: Vec<String> = serde_json::from_str(&a_raw).unwrap_or_default();
    let lines_b: Vec<String> = serde_json::from_str(&b_raw).unwrap_or_default();
    let diff = onecraft_pdf::diff_line_slices(&lines_a, &lines_b);
    let json = serde_json::to_string(&diff).unwrap_or_else(|_| "[]".to_string());
    to_jstring(&env, &json)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeEncodeQrMatrix(
    mut env: JNIEnv,
    _class: JClass,
    text: JString,
) -> jbyteArray {
    let payload = read_jstring(&mut env, text);
    let qr = onecraft_pdf::encode_qr_matrix(&payload);
    let mut flat = Vec::with_capacity(1 + qr.size * qr.size);
    flat.push(qr.size as i8);
    for row in qr.modules {
        for cell in row {
            flat.push(cell as i8);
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
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeInspectPdfBytesJson(
    env: JNIEnv,
    _class: JClass,
    pdf_bytes: JByteArray,
) -> jstring {
    let raw = env.convert_byte_array(pdf_bytes).unwrap_or_default();
    let info = onecraft_pdf::inspect_pdf_bytes(&raw);
    let json = serde_json::to_string(&info).unwrap_or_else(|_| "{}".to_string());
    to_jstring(&env, &json)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeBuildMinimalPdfBytes(
    mut env: JNIEnv,
    _class: JClass,
    title: JString,
    pages_json: JString,
) -> jbyteArray {
    let t = read_jstring(&mut env, title);
    let raw = read_jstring(&mut env, pages_json);
    let pages: Vec<String> = serde_json::from_str(&raw).unwrap_or_default();
    let bytes = onecraft_pdf::build_minimal_pdf_bytes(&t, &pages);
    let signed: Vec<i8> = bytes.into_iter().map(|b| b as i8).collect();
    match env.new_byte_array(signed.len() as i32) {
        Ok(arr) => {
            let _ = env.set_byte_array_region(&arr, 0, &signed);
            arr.into_raw()
        }
        Err(_) => std::ptr::null_mut(),
    }
}

// ============================================================================
// 6. Document Storage, Vault & VCDIFF OTA (`onecraft-storage`)
// ============================================================================

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeDeduplicateDocumentsJson(
    mut env: JNIEnv,
    _class: JClass,
    entries_json: JString,
) -> jstring {
    let raw = read_jstring(&mut env, entries_json);
    let entries: Vec<DocumentDedupKey> = serde_json::from_str(&raw).unwrap_or_default();
    let kept = onecraft_storage::deduplicate_document_keys(&entries);
    let json = serde_json::to_string(&kept).unwrap_or_else(|_| "[]".to_string());
    to_jstring(&env, &json)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeClassifyDocumentExtJson(
    mut env: JNIEnv,
    _class: JClass,
    ext_or_name: JString,
) -> jstring {
    let raw = read_jstring(&mut env, ext_or_name);
    let info = onecraft_storage::classify_document_extension(&raw);
    let json = serde_json::to_string(&info).unwrap_or_else(|_| "{}".to_string());
    to_jstring(&env, &json)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeApplyVcdiffPatch(
    env: JNIEnv,
    _class: JClass,
    source_bytes: JByteArray,
    patch_bytes: JByteArray,
) -> jbyteArray {
    let src = env.convert_byte_array(source_bytes).unwrap_or_default();
    let patch = env.convert_byte_array(patch_bytes).unwrap_or_default();
    match onecraft_storage::apply_vcdiff_patch(&src, &patch) {
        Ok(out) => {
            let signed: Vec<i8> = out.into_iter().map(|b| b as i8).collect();
            match env.new_byte_array(signed.len() as i32) {
                Ok(arr) => {
                    let _ = env.set_byte_array_region(&arr, 0, &signed);
                    arr.into_raw()
                }
                Err(_) => std::ptr::null_mut(),
            }
        }
        Err(_) => std::ptr::null_mut(),
    }
}

// ============================================================================
// 7. Central App State & Deep-Link Router (`onecraft-app-state`)
// ============================================================================

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeResolveDeepLinkJson(
    mut env: JNIEnv,
    _class: JClass,
    uri_or_path: JString,
    mime_type: JString,
) -> jstring {
    let uri = read_jstring(&mut env, uri_or_path);
    let mime = read_jstring(&mut env, mime_type);
    let route = onecraft_app_state::resolve_deep_link_route(&uri, &mime);
    let json = serde_json::to_string(&route).unwrap_or_else(|_| "\"Docs\"".to_string());
    to_jstring(&env, &json)
}

// ============================================================================
// 8. Video Converter & PDF Vertical Scroll Viewport (`onecraft-media`, `onecraft-pdf`)
// ============================================================================

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeEstimateVideoConversionJson(
    mut env: JNIEnv,
    _class: JClass,
    request_json: JString,
) -> jstring {
    let raw = read_jstring(&mut env, request_json);
    let Ok(req) = serde_json::from_str::<onecraft_media::VideoConvertRequest>(&raw) else {
        return to_jstring(&env, "{}");
    };
    let est = onecraft_media::estimate_video_conversion(&req);
    let json = serde_json::to_string(&est).unwrap_or_else(|_| "{}".to_string());
    to_jstring(&env, &json)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeBuildVideoConvertPlanJson(
    mut env: JNIEnv,
    _class: JClass,
    input_path: JString,
    output_path: JString,
    request_json: JString,
) -> jstring {
    let inp = read_jstring(&mut env, input_path);
    let out = read_jstring(&mut env, output_path);
    let raw = read_jstring(&mut env, request_json);
    let Ok(req) = serde_json::from_str::<onecraft_media::VideoConvertRequest>(&raw) else {
        return to_jstring(&env, "{}");
    };
    let plan = onecraft_media::build_video_convert_plan(&inp, &out, &req);
    let json = serde_json::to_string(&plan).unwrap_or_else(|_| "{}".to_string());
    to_jstring(&env, &json)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativePlanPdfVerticalWindow(
    env: JNIEnv,
    _class: JClass,
    current_page: jint,
    total_pages: jint,
    radius: jint,
) -> jintArray {
    let cur = current_page.max(0) as usize;
    let total = total_pages.max(0) as usize;
    let rad = radius.clamp(1, 10) as usize;
    let win = onecraft_pdf::plan_vertical_prefetch_window(cur, total, rad, rad + 6);
    let out: Vec<jint> = win.prefetch_pages.into_iter().map(|p| p as jint).collect();
    match env.new_int_array(out.len() as i32) {
        Ok(arr) => {
            let _ = env.set_int_array_region(&arr, 0, &out);
            arr.into_raw()
        }
        Err(_) => std::ptr::null_mut(),
    }
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeComputeCodecRadarJson(
    mut env: JNIEnv,
    _class: JClass,
    input_json: JString,
) -> jstring {
    let raw = read_jstring(&mut env, input_json);
    let Ok(input) = serde_json::from_str::<onecraft_media::CodecRadarInput>(&raw) else {
        return to_jstring(&env, "{}");
    };
    let summary = onecraft_media::compute_codec_radar_summary(&input);
    let json = serde_json::to_string(&summary).unwrap_or_else(|_| "{}".to_string());
    to_jstring(&env, &json)
}

#[no_mangle]
pub extern "system" fn Java_com_tanmaydatta_onecraft_nativecore_OneCraftCoreBridge_nativeComputeStorageAnalyticsJson(
    mut env: JNIEnv,
    _class: JClass,
    input_json: JString,
) -> jstring {
    let raw = read_jstring(&mut env, input_json);
    let Ok(input) = serde_json::from_str::<onecraft_storage::StorageAnalyticsInput>(&raw) else {
        return to_jstring(&env, "{}");
    };
    let summary = onecraft_storage::compute_storage_analytics(&input);
    let json = serde_json::to_string(&summary).unwrap_or_else(|_| "{}".to_string());
    to_jstring(&env, &json)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn workspace_registers_all_nine_crates() {
        let modules = workspace_modules();
        assert_eq!(modules.len(), 9);
        assert!(CORE_VERSION.contains("4.1.0"));
    }
}
