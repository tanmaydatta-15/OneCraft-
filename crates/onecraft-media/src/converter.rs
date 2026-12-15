//! Offline Video Converter & Transcoding Planner (`onecraft-media::converter`)
//!
//! Pure-Rust video conversion engine that computes:
//! - Even-dimension aspect-ratio scaling (required by MediaCodec / libx264 / libx265 / libsvtav1 / libvpx-vp9)
//! - Output bitrate, file size & storage savings estimation (including trim ranges & lossless remux)
//! - Container ↔ codec compatibility checks (`MP4`, `MKV`, `WEBM`, `MOV`)
//! - Hardware Media3 fast-path vs bundled FFmpeg routing
//! - Complete FFmpeg CLI plans with trim (`-ss`/`-to`), scale, FPS cap, rotation (`transpose`), mute (`-an`), and `+faststart`

use crate::codecs::TranscodePlan;
use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Copy, Serialize, Deserialize, PartialEq, Eq)]
pub enum VideoConvertPreset {
    Compact480p,
    Balanced720p,
    FullHd1080p,
    OriginalQuality,
    SocialShare16Mb,
    LosslessRemux,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
pub struct VideoConvertRequest {
    pub source_name: String,
    pub source_width: u32,
    pub source_height: u32,
    pub source_duration_ms: u64,
    pub source_size_bytes: u64,
    pub target_height: u32,
    pub target_codec: String,
    pub target_container: String,
    pub bitrate_mbps: f32,
    pub target_fps: u32,
    pub rotation_deg: i32,
    pub trim_start_ms: u64,
    pub trim_end_ms: u64,
    pub strip_audio: bool,
    pub remux_only: bool,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
pub struct VideoConvertEstimate {
    pub target_width: u32,
    pub target_height: u32,
    pub effective_duration_ms: u64,
    pub estimated_bytes: u64,
    pub savings_percent: i32,
    pub normalized_container: String,
    pub normalized_codec: String,
    pub use_hardware_media3: bool,
    pub recommended_filename: String,
    pub warnings: Vec<String>,
}

/// Snap any video dimension to an even integer >= 64 (required by YUV420p hardware/software encoders).
pub fn snap_even_dimension(px: u32) -> u32 {
    let clamped = px.max(64);
    if clamped % 2 == 0 {
        clamped
    } else {
        clamped - 1
    }
}

/// Compute aspect-ratio-preserving, even-aligned output `(width, height)`.
/// Never upscales if `target_height == 0` or `target_height >= source_height`.
pub fn compute_even_scaled_dimensions(src_w: u32, src_h: u32, target_h: u32) -> (u32, u32) {
    if src_w == 0 || src_h == 0 {
        let h = if target_h == 0 { 720 } else { snap_even_dimension(target_h) };
        let w = snap_even_dimension(((h as f64) * 16.0 / 9.0).round() as u32);
        return (w, h);
    }
    if target_h == 0 || target_h >= src_h {
        return (snap_even_dimension(src_w), snap_even_dimension(src_h));
    }
    let out_h = snap_even_dimension(target_h);
    let ratio = src_w as f64 / src_h as f64;
    let out_w = snap_even_dimension((out_h as f64 * ratio).round() as u32);
    (out_w, out_h)
}

/// Validate and normalize `(container, codec)` pair for offline muxing.
pub fn normalize_container_and_codec(container: &str, codec: &str) -> (String, String, Vec<String>) {
    let mut warnings = Vec::new();
    let cont = match container.trim().to_ascii_lowercase().as_str() {
        "mkv" | "matroska" => "mkv",
        "webm" => "webm",
        "mov" => "mov",
        _ => "mp4",
    };
    let mut cod = match codec.trim().to_ascii_lowercase().as_str() {
        "hevc" | "h265" | "h.265" => "hevc",
        "av1" | "av01" => "av1",
        "vp9" => "vp9",
        "auto" => "h264",
        _ => "h264",
    };

    if cont == "webm" && matches!(cod, "h264" | "hevc") {
        warnings.push("WebM requires VP9 or AV1; switched video codec to VP9.".to_string());
        cod = "vp9";
    }
    if cont == "mov" && matches!(cod, "vp9" | "av1") {
        warnings.push("MOV works best with H.264/HEVC; switched video codec to H.264.".to_string());
        cod = "h264";
    }
    (cont.to_string(), cod.to_string(), warnings)
}

/// Compute effective trim duration in milliseconds.
pub fn compute_effective_duration_ms(source_duration_ms: u64, trim_start_ms: u64, trim_end_ms: u64) -> u64 {
    if source_duration_ms == 0 {
        return 0;
    }
    let start = trim_start_ms.min(source_duration_ms.saturating_sub(500));
    let end = if trim_end_ms == 0 || trim_end_ms > source_duration_ms {
        source_duration_ms
    } else {
        trim_end_ms.max(start + 500).min(source_duration_ms)
    };
    end.saturating_sub(start)
}

/// Recommend a bitrate (Mbps) so the exported video fits within a target megabyte budget (e.g. 16 MB for messaging).
pub fn recommend_bitrate_mbps_for_size(duration_ms: u64, target_mb: f32, strip_audio: bool) -> f32 {
    if duration_ms == 0 {
        return 2.0;
    }
    let secs = (duration_ms as f64 / 1000.0).max(1.0);
    let total_bits = (target_mb.max(2.0) as f64) * 8.0 * 1024.0 * 1024.0 * 0.94;
    let audio_bps = if strip_audio { 0.0 } else { 128_000.0 };
    let video_bps = ((total_bits / secs) - audio_bps).max(350_000.0);
    ((video_bps / 1_000_000.0) as f32).clamp(0.4, 12.0)
}

/// Estimate output resolution, file size, storage savings, and hardware acceleration path.
pub fn estimate_video_conversion(req: &VideoConvertRequest) -> VideoConvertEstimate {
    let (norm_cont, norm_codec, mut warnings) =
        normalize_container_and_codec(&req.target_container, &req.target_codec);
    let effective_ms =
        compute_effective_duration_ms(req.source_duration_ms, req.trim_start_ms, req.trim_end_ms);
    let (raw_w, raw_h) = if req.remux_only {
        (
            snap_even_dimension(req.source_width.max(64)),
            snap_even_dimension(req.source_height.max(64)),
        )
    } else {
        compute_even_scaled_dimensions(req.source_width, req.source_height, req.target_height)
    };
    let rot_norm = req.rotation_deg.rem_euclid(360);
    let (out_w, out_h) = if rot_norm == 90 || rot_norm == 270 {
        (raw_h, raw_w)
    } else {
        (raw_w, raw_h)
    };

    let estimated_bytes = if req.remux_only {
        if req.source_duration_ms > 0 && effective_ms < req.source_duration_ms {
            ((req.source_size_bytes as f64)
                * (effective_ms as f64 / req.source_duration_ms as f64))
                .round() as u64
        } else {
            req.source_size_bytes
        }
    } else if effective_ms > 0 {
        let secs = effective_ms as f64 / 1000.0;
        let video_bps = (req.bitrate_mbps.clamp(0.3, 25.0) as f64) * 1_000_000.0;
        let audio_bps = if req.strip_audio { 0.0 } else { 128_000.0 };
        ((secs * (video_bps + audio_bps) / 8.0) * 1.03).round() as u64
    } else {
        req.source_size_bytes
    };

    let savings_percent = if req.source_size_bytes > 0 && estimated_bytes > 0 {
        let diff = req.source_size_bytes as f64 - estimated_bytes as f64;
        ((diff / req.source_size_bytes as f64) * 100.0)
            .round()
            .clamp(-100.0, 95.0) as i32
    } else {
        0
    };

    let has_trim = req.trim_start_ms > 0
        || (req.trim_end_ms > 0 && req.trim_end_ms < req.source_duration_ms);
    let use_hardware_media3 = !req.remux_only
        && norm_cont == "mp4"
        && matches!(norm_codec.as_str(), "h264" | "hevc")
        && req.target_fps == 0
        && rot_norm == 0
        && !has_trim;

    if norm_codec == "av1" && !req.remux_only {
        warnings.push("AV1 software encoding takes longer on older chips; HEVC/H.264 is faster.".to_string());
    }

    let base = req
        .source_name
        .rsplit_once('.')
        .map(|(stem, _)| stem)
        .unwrap_or(req.source_name.as_str());
    let clean_base = crate::containers::sanitize_filename(base, 64);
    let suffix = if req.remux_only {
        "remux".to_string()
    } else {
        format!("{}p_{}", out_h, norm_codec)
    };
    let recommended_filename = format!("OneCraft_{clean_base}_{suffix}.{norm_cont}");

    VideoConvertEstimate {
        target_width: out_w,
        target_height: out_h,
        effective_duration_ms: effective_ms,
        estimated_bytes,
        savings_percent,
        normalized_container: norm_cont,
        normalized_codec: norm_codec,
        use_hardware_media3,
        recommended_filename,
        warnings,
    }
}

/// Build the complete offline FFmpeg CLI argument plan for transcoding, remuxing, trimming, and rotating.
pub fn build_video_convert_plan(
    input_path: &str,
    output_path: &str,
    req: &VideoConvertRequest,
) -> TranscodePlan {
    let (norm_cont, norm_codec, _) =
        normalize_container_and_codec(&req.target_container, &req.target_codec);
    let mut args = vec!["-y".to_string()];

    let has_trim = req.trim_start_ms > 0
        || (req.trim_end_ms > 0
            && req.source_duration_ms > 0
            && req.trim_end_ms < req.source_duration_ms);
    if has_trim {
        let start_s = req.trim_start_ms as f64 / 1000.0;
        args.extend(["-ss".to_string(), format!("{start_s:.3}")]);
        if req.trim_end_ms > req.trim_start_ms {
            let dur_s = (req.trim_end_ms - req.trim_start_ms) as f64 / 1000.0;
            args.extend(["-t".to_string(), format!("{dur_s:.3}")]);
        }
    }

    args.extend(["-i".to_string(), input_path.to_string()]);

    if req.remux_only {
        if req.strip_audio {
            args.extend(["-c:v".to_string(), "copy".to_string(), "-an".to_string()]);
        } else {
            args.extend(["-c".to_string(), "copy".to_string()]);
        }
        if matches!(norm_cont.as_str(), "mp4" | "mov") {
            args.extend(["-movflags".to_string(), "+faststart".to_string()]);
        }
        args.push(output_path.to_string());
        return TranscodePlan {
            args,
            output_extension: norm_cont,
            lossless_stream_copy: true,
        };
    }

    // Video filter chain: even aspect scaling + optional rotation
    let mut vfilters = Vec::new();
    if req.target_height > 0 {
        let h = snap_even_dimension(req.target_height);
        vfilters.push(format!("scale=-2:{h}"));
    }
    match req.rotation_deg.rem_euclid(360) {
        90 => vfilters.push("transpose=1".to_string()),
        180 => vfilters.push("transpose=1,transpose=1".to_string()),
        270 => vfilters.push("transpose=2".to_string()),
        _ => {}
    }
    if !vfilters.is_empty() {
        args.extend(["-vf".to_string(), vfilters.join(",")]);
    }
    if (15..=120).contains(&req.target_fps) {
        args.extend(["-r".to_string(), req.target_fps.to_string()]);
    }

    let br_kbps = (req.bitrate_mbps.clamp(0.4, 20.0) * 1000.0).round() as u32;
    let br_arg = format!("{br_kbps}k");
    match norm_codec.as_str() {
        "hevc" => {
            args.extend([
                "-c:v".to_string(),
                "libx265".to_string(),
                "-preset".to_string(),
                "fast".to_string(),
                "-b:v".to_string(),
                br_arg,
                "-tag:v".to_string(),
                "hvc1".to_string(),
            ]);
        }
        "av1" => {
            args.extend([
                "-c:v".to_string(),
                "libsvtav1".to_string(),
                "-preset".to_string(),
                "8".to_string(),
                "-b:v".to_string(),
                br_arg,
            ]);
        }
        "vp9" => {
            args.extend([
                "-c:v".to_string(),
                "libvpx-vp9".to_string(),
                "-deadline".to_string(),
                "realtime".to_string(),
                "-cpu-used".to_string(),
                "4".to_string(),
                "-b:v".to_string(),
                br_arg,
            ]);
        }
        _ => {
            args.extend([
                "-c:v".to_string(),
                "libx264".to_string(),
                "-preset".to_string(),
                "fast".to_string(),
                "-pix_fmt".to_string(),
                "yuv420p".to_string(),
                "-b:v".to_string(),
                br_arg,
            ]);
        }
    }

    if req.strip_audio {
        args.push("-an".to_string());
    } else if norm_cont == "webm" || norm_cont == "mkv" {
        args.extend([
            "-c:a".to_string(),
            "libopus".to_string(),
            "-b:a".to_string(),
            "128k".to_string(),
        ]);
    } else {
        args.extend([
            "-c:a".to_string(),
            "aac".to_string(),
            "-b:a".to_string(),
            "128k".to_string(),
        ]);
    }

    if matches!(norm_cont.as_str(), "mp4" | "mov") {
        args.extend(["-movflags".to_string(), "+faststart".to_string()]);
    }
    args.push(output_path.to_string());

    TranscodePlan {
        args,
        output_extension: norm_cont,
        lossless_stream_copy: false,
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn sample_req() -> VideoConvertRequest {
        VideoConvertRequest {
            source_name: "Demo Clip.mp4".to_string(),
            source_width: 1920,
            source_height: 1080,
            source_duration_ms: 60_000,
            source_size_bytes: 80_000_000,
            target_height: 720,
            target_codec: "h264".to_string(),
            target_container: "mp4".to_string(),
            bitrate_mbps: 3.0,
            target_fps: 0,
            rotation_deg: 0,
            trim_start_ms: 0,
            trim_end_ms: 0,
            strip_audio: false,
            remux_only: false,
        }
    }

    #[test]
    fn even_dimension_scaling_and_estimation_work() {
        assert_eq!(compute_even_scaled_dimensions(1920, 1080, 720), (1280, 720));
        assert_eq!(compute_even_scaled_dimensions(1080, 1920, 720), (404, 720));
        let est = estimate_video_conversion(&sample_req());
        assert_eq!(est.target_width, 1280);
        assert_eq!(est.target_height, 720);
        assert!(est.use_hardware_media3);
        assert!(est.savings_percent > 50);
        assert_eq!(est.recommended_filename, "OneCraft_Demo Clip_720p_h264.mp4");
    }

    #[test]
    fn webm_remux_and_trim_plan_are_valid() {
        let mut req = sample_req();
        req.target_container = "webm".to_string();
        req.target_codec = "h264".to_string();
        req.trim_start_ms = 5_000;
        req.trim_end_ms = 25_000;
        req.rotation_deg = 90;
        let est = estimate_video_conversion(&req);
        assert_eq!(est.normalized_codec, "vp9");
        assert!(!est.warnings.is_empty());
        assert_eq!(est.effective_duration_ms, 20_000);
        assert_eq!(est.target_width, 720);
        assert_eq!(est.target_height, 1280);

        let plan = build_video_convert_plan("in.mp4", "out.webm", &req);
        assert!(plan.args.contains(&"-ss".to_string()));
        assert!(plan.args.contains(&"libvpx-vp9".to_string()));
        assert!(plan.args.contains(&"scale=-2:720,transpose=1".to_string()));
    }
}
