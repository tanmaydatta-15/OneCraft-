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

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct CodecRadarInput {
    pub av1_hw: bool,
    pub av1_max_height: u32,
    pub hevc_hw: bool,
    pub hevc_max_height: u32,
    pub vp9_hw: bool,
    pub vp9_max_height: u32,
    pub h264_hw: bool,
    pub h264_max_height: u32,
    pub hdr_standards_count: u8,
    pub ten_bit_decoders_count: u8,
    pub audio_codecs_supported: u8,
    pub max_video_fps: u32,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct CodecRadarAxis {
    pub key: String,
    pub label: String,
    pub score: u8,
    pub detail: String,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct CodecRadarSummary {
    pub overall_score: u8,
    pub tier: String,
    pub headline: String,
    pub axes: Vec<CodecRadarAxis>,
}

fn score_video_axis(is_hw: bool, max_h: u32, base_hw: u8, base_sw: u8) -> u8 {
    let res_bonus: u8 = if max_h >= 4320 {
        16
    } else if max_h >= 2160 {
        12
    } else if max_h >= 1440 {
        8
    } else if max_h >= 1080 {
        4
    } else {
        0
    };
    let base = if is_hw { base_hw } else { base_sw };
    base.saturating_add(res_bonus).min(100)
}

fn res_label(max_h: u32) -> &'static str {
    if max_h >= 4320 {
        "8K"
    } else if max_h >= 2160 {
        "4K"
    } else if max_h >= 1440 {
        "1440p"
    } else if max_h >= 1080 {
        "1080p"
    } else if max_h > 0 {
        "SD/HD"
    } else {
        "SW"
    }
}

/// Compute a 6-axis Hardware Codec Radar profile (AV1, HEVC, VP9, H.264, HDR, Audio)
/// from live Android `MediaCodecInfo` + `Display.HdrCapabilities` telemetry.
pub fn compute_codec_radar_summary(input: &CodecRadarInput) -> CodecRadarSummary {
    let av1 = score_video_axis(input.av1_hw, input.av1_max_height, 84, 52);
    let hevc = score_video_axis(input.hevc_hw, input.hevc_max_height, 84, 48);
    let vp9 = score_video_axis(input.vp9_hw, input.vp9_max_height, 82, 46);
    let h264 = score_video_axis(input.h264_hw, input.h264_max_height, 84, 50);

    let hdr_base: u16 = 20
        + (input.hdr_standards_count.min(4) as u16) * 14
        + (input.ten_bit_decoders_count.min(4) as u16) * 6;
    let hdr = hdr_base.min(100) as u8;

    let audio_base: u16 = 35
        + (input.audio_codecs_supported.min(8) as u16) * 7
        + if input.max_video_fps >= 60 { 9 } else { 0 };
    let audio = audio_base.min(100) as u8;

    let axes = vec![
        CodecRadarAxis {
            key: "av1".to_string(),
            label: "AV1".to_string(),
            score: av1,
            detail: format!(
                "{} • {}",
                if input.av1_hw { "HW" } else { "dav1d" },
                res_label(input.av1_max_height)
            ),
        },
        CodecRadarAxis {
            key: "hevc".to_string(),
            label: "HEVC".to_string(),
            score: hevc,
            detail: format!(
                "{} • {}",
                if input.hevc_hw { "HW" } else { "SW" },
                res_label(input.hevc_max_height)
            ),
        },
        CodecRadarAxis {
            key: "vp9".to_string(),
            label: "VP9".to_string(),
            score: vp9,
            detail: format!(
                "{} • {}",
                if input.vp9_hw { "HW" } else { "SW" },
                res_label(input.vp9_max_height)
            ),
        },
        CodecRadarAxis {
            key: "h264".to_string(),
            label: "H.264".to_string(),
            score: h264,
            detail: format!(
                "{} • {}",
                if input.h264_hw { "HW" } else { "SW" },
                res_label(input.h264_max_height)
            ),
        },
        CodecRadarAxis {
            key: "hdr".to_string(),
            label: "HDR".to_string(),
            score: hdr,
            detail: if input.hdr_standards_count > 0 {
                format!("{} HDR • {} 10-bit", input.hdr_standards_count, input.ten_bit_decoders_count)
            } else {
                "SDR Display".to_string()
            },
        },
        CodecRadarAxis {
            key: "audio".to_string(),
            label: "Audio".to_string(),
            score: audio,
            detail: format!("{} codecs", input.audio_codecs_supported),
        },
    ];

    let sum: u32 = axes.iter().map(|a| a.score as u32).sum();
    let overall_score = (sum / axes.len() as u32).min(100) as u8;
    let tier = match overall_score {
        88..=100 => "Flagship Silicon".to_string(),
        72..=87 => "Modern Hardware".to_string(),
        55..=71 => "Balanced Hybrid".to_string(),
        _ => "Baseline Decode".to_string(),
    };
    let headline = if input.av1_hw && input.hdr_standards_count >= 2 {
        "Full hardware AV1/HEVC decode with multi-standard HDR display pipeline.".to_string()
    } else if input.hevc_hw && input.vp9_hw {
        "Hardware 4K HEVC & VP9 active; Media3 dav1d accelerates AV1 offline.".to_string()
    } else {
        "Hybrid hardware + NextLib/FFmpeg software fallback active for full format playback.".to_string()
    };

    CodecRadarSummary {
        overall_score,
        tier,
        headline,
        axes,
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn radar_summary_scores_flagship_and_hybrid_devices() {
        let flagship = compute_codec_radar_summary(&CodecRadarInput {
            av1_hw: true,
            av1_max_height: 4320,
            hevc_hw: true,
            hevc_max_height: 4320,
            vp9_hw: true,
            vp9_max_height: 2160,
            h264_hw: true,
            h264_max_height: 2160,
            hdr_standards_count: 4,
            ten_bit_decoders_count: 3,
            audio_codecs_supported: 8,
            max_video_fps: 120,
        });
        assert_eq!(flagship.axes.len(), 6);
        assert!(flagship.overall_score >= 92);
        assert_eq!(flagship.tier, "Flagship Silicon");

        let hybrid = compute_codec_radar_summary(&CodecRadarInput {
            av1_hw: false,
            av1_max_height: 1080,
            hevc_hw: true,
            hevc_max_height: 2160,
            vp9_hw: true,
            vp9_max_height: 2160,
            h264_hw: true,
            h264_max_height: 2160,
            hdr_standards_count: 1,
            ten_bit_decoders_count: 1,
            audio_codecs_supported: 6,
            max_video_fps: 60,
        });
        assert!(hybrid.overall_score < flagship.overall_score);
        assert!(hybrid.overall_score >= 70);
    }
}
