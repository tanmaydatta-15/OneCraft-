//! Hardware/software codec capability scorer and safe offline FFmpeg argument planner.

use onecraft_types::CodecCapabilityScore;
use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct TranscodePlan {
    pub args: Vec<String>,
    pub output_extension: String,
    pub lossless_stream_copy: bool,
}

/// Score device hardware/software codec capability for Settings > Hardware Codec Diagnostics.
pub fn score_codec_capability(codec_name: &str, is_hardware: bool, max_height: i32) -> CodecCapabilityScore {
    let lower = codec_name.to_ascii_lowercase();
    let base: u8 = if lower.contains("av1") || lower.contains("av01") {
        if is_hardware { 98 } else { 84 }
    } else if lower.contains("hevc") || lower.contains("h265") || lower.contains("h.265") {
        if is_hardware { 95 } else { 72 }
    } else if lower.contains("vp9") {
        if is_hardware { 92 } else { 70 }
    } else if lower.contains("avc") || lower.contains("h264") || lower.contains("h.264") {
        if is_hardware { 90 } else { 68 }
    } else if lower.contains("flac") || lower.contains("opus") {
        96
    } else {
        75
    };
    let res_bonus: u8 = if max_height >= 2160 { 2 } else { 0 };
    let score = base.saturating_add(res_bonus).min(100);
    let tier = match score {
        90..=100 => "Flagship".to_string(),
        75..=89 => "Optimal".to_string(),
        _ => "Baseline".to_string(),
    };
    let notes = if is_hardware {
        format!(
            "Hardware-accelerated {codec_name} decoder ({}p ready)",
            max_height.max(1080)
        )
    } else if lower.contains("av1") || lower.contains("dav1d") {
        "dav1d SIMD software AV1 fallback active".to_string()
    } else {
        "Software fallback decoder".to_string()
    };
    CodecCapabilityScore {
        codec: codec_name.to_string(),
        score,
        tier,
        notes,
    }
}

/// Build lossless MP4/M4A muxing FFmpeg argument list with optional embedded cover art.
pub fn build_mp4_mux_args(
    video_path: &str,
    audio_path: &str,
    cover_art_path: Option<&str>,
    output_path: &str,
) -> TranscodePlan {
    let mut args = vec![
        "-y".to_string(),
        "-i".to_string(),
        video_path.to_string(),
        "-i".to_string(),
        audio_path.to_string(),
    ];
    if let Some(cover) = cover_art_path {
        if !cover.trim().is_empty() {
            args.extend([
                "-i".to_string(),
                cover.to_string(),
                "-map".to_string(),
                "0:v:0".to_string(),
                "-map".to_string(),
                "1:a:0".to_string(),
                "-map".to_string(),
                "2:v:0".to_string(),
                "-c".to_string(),
                "copy".to_string(),
                "-disposition:v:1".to_string(),
                "attached_pic".to_string(),
                "-movflags".to_string(),
                "+faststart".to_string(),
                output_path.to_string(),
            ]);
            return TranscodePlan {
                args,
                output_extension: "mp4".to_string(),
                lossless_stream_copy: true,
            };
        }
    }
    args.extend([
        "-c".to_string(),
        "copy".to_string(),
        "-movflags".to_string(),
        "+faststart".to_string(),
        output_path.to_string(),
    ]);
    TranscodePlan {
        args,
        output_extension: "mp4".to_string(),
        lossless_stream_copy: true,
    }
}

/// Build lossless keyframe-aligned fast clip trim arguments.
pub fn build_fast_trim_args(
    input_path: &str,
    start_sec: f64,
    end_sec: f64,
    output_path: &str,
) -> TranscodePlan {
    let s = start_sec.max(0.0);
    let e = end_sec.max(s + 0.5);
    TranscodePlan {
        args: vec![
            "-y".to_string(),
            "-ss".to_string(),
            format!("{s:.3}"),
            "-to".to_string(),
            format!("{e:.3}"),
            "-i".to_string(),
            input_path.to_string(),
            "-c".to_string(),
            "copy".to_string(),
            output_path.to_string(),
        ],
        output_extension: output_path
            .rsplit('.')
            .next()
            .unwrap_or("mp4")
            .to_ascii_lowercase(),
        lossless_stream_copy: true,
    }
}

/// Build offline audio extraction arguments (`opus`, `m4a`, `mp3`, `flac`).
pub fn build_audio_extract_args(
    input_path: &str,
    target_format: &str,
    bitrate_kbps: u16,
    output_path: &str,
) -> TranscodePlan {
    let fmt = target_format.trim().to_ascii_lowercase();
    let br = format!("{}k", bitrate_kbps.clamp(64, 320));
    let mut args = vec!["-y".to_string(), "-i".to_string(), input_path.to_string(), "-vn".to_string()];
    match fmt.as_str() {
        "flac" => args.extend(["-c:a".to_string(), "flac".to_string()]),
        "mp3" => args.extend(["-c:a".to_string(), "libmp3lame".to_string(), "-b:a".to_string(), br]),
        "m4a" | "aac" => args.extend(["-c:a".to_string(), "aac".to_string(), "-b:a".to_string(), br]),
        _ => args.extend(["-c:a".to_string(), "libopus".to_string(), "-b:a".to_string(), br]),
    }
    args.push(output_path.to_string());
    TranscodePlan {
        args,
        output_extension: if fmt.is_empty() { "opus".to_string() } else { fmt },
        lossless_stream_copy: false,
    }
}
