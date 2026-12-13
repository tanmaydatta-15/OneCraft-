//! Universal Downloader Planner: parallel HTTP Range chunking, MP4/MKV container routing,
//! format quality/codec ranking, yt-dlp CLI flag generation, and ETA estimation.

use onecraft_types::{ChunkRange, ContainerDecision};
use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct DownloadFormatCandidate {
    pub format_id: String,
    pub ext: String,
    pub height: i32,
    pub fps: i32,
    pub video_codec: String,
    pub audio_codec: String,
    pub bitrate_kbps: i32,
    pub file_size_bytes: u64,
}

/// Plan parallel HTTP Range chunks given connection count.
pub fn plan_parallel_chunks(
    total_bytes: u64,
    connections: usize,
    min_chunk_bytes: u64,
) -> Vec<ChunkRange> {
    if total_bytes == 0 {
        return Vec::new();
    }
    let min_c = min_chunk_bytes.max(64 * 1024);
    let max_by_size = (total_bytes / min_c).max(1) as usize;
    let count = connections.clamp(1, 16).min(max_by_size);
    let chunk_size = total_bytes / count as u64;
    let mut ranges = Vec::with_capacity(count);
    for i in 0..count {
        let start = i as u64 * chunk_size;
        let end = if i + 1 == count {
            total_bytes - 1
        } else {
            ((i + 1) as u64 * chunk_size) - 1
        };
        ranges.push(ChunkRange {
            index: i,
            start,
            end,
        });
    }
    ranges
}

/// Plan parallel slices capped by `max_slice_bytes` (returns flat `[start0, end0, start1, end1, ...]`).
pub fn plan_parallel_slices_by_max(total_bytes: u64, max_slice_bytes: u64) -> Vec<u64> {
    if total_bytes == 0 {
        return Vec::new();
    }
    let slice = max_slice_bytes.max(256 * 1024);
    let mut out = Vec::new();
    let mut start = 0u64;
    while start < total_bytes {
        let end = (start.saturating_add(slice) - 1).min(total_bytes - 1);
        out.push(start);
        out.push(end);
        start = end.saturating_add(1);
    }
    out
}

/// Select the optimal offline container (`MP4` vs `MKV`) for a video + audio codec pair.
pub fn resolve_container_decision(video_codec: &str, audio_codec: &str) -> ContainerDecision {
    let vc = video_codec.to_ascii_lowercase();
    let ac = audio_codec.to_ascii_lowercase();
    let mp4_safe_video = vc.is_empty()
        || vc.contains("avc")
        || vc.contains("h264")
        || vc.contains("hevc")
        || vc.contains("h265")
        || vc.contains("av1")
        || vc.contains("av01");
    let mp4_safe_audio = ac.is_empty()
        || ac.contains("aac")
        || ac.contains("mp4a")
        || ac.contains("m4a")
        || ac.contains("mp3");
    if mp4_safe_video && mp4_safe_audio {
        ContainerDecision {
            container: "MP4".to_string(),
            extension: "mp4".to_string(),
            requires_remux: false,
            reason: "MP4 natively supports thumbnail embedding and Media3 playback".to_string(),
        }
    } else {
        ContainerDecision {
            container: "MKV".to_string(),
            extension: "mkv".to_string(),
            requires_remux: true,
            reason: "MKV preserves VP9/Opus/FLAC streams without quality loss".to_string(),
        }
    }
}

/// Resolve output container name matching `HybridExtractionRouter`.
pub fn resolve_output_container_name(
    requested: &str,
    preset_ext: &str,
    video_codec: &str,
    audio_codec: &str,
    audio_ext: &str,
) -> String {
    let req = requested.trim().to_ascii_uppercase();
    if matches!(
        req.as_str(),
        "MKV" | "WEBM" | "MP4" | "M4A" | "MP3" | "OPUS" | "FLAC"
    ) {
        return req;
    }
    let p_ext = preset_ext.trim().to_ascii_lowercase();
    if matches!(p_ext.as_str(), "mp3" | "m4a" | "opus" | "flac" | "ogg") {
        return p_ext.to_ascii_uppercase();
    }
    let a_ext = audio_ext.trim().to_ascii_lowercase();
    if a_ext == "opus" || a_ext == "webm" {
        return "MKV".to_string();
    }
    resolve_container_decision(video_codec, audio_codec).container
}

/// Rank candidate streams by target resolution, hardware-friendly codec preference, and bitrate.
pub fn rank_download_formats(
    candidates: &[DownloadFormatCandidate],
    max_height: i32,
    prefer_mp4: bool,
) -> Vec<DownloadFormatCandidate> {
    let mut ranked = candidates.to_vec();
    ranked.sort_by_key(|c| {
        let within_cap = if c.height <= max_height { 10_000 } else { -((c.height - max_height) * 5) };
        let codec_bonus = if prefer_mp4 && c.ext.eq_ignore_ascii_case("mp4") { 300 } else { 0 };
        let fps_bonus = if c.fps >= 60 { 120 } else { 0 };
        std::cmp::Reverse(within_cap + c.height * 2 + codec_bonus + fps_bonus + c.bitrate_kbps / 100)
    });
    ranked
}

/// Build safe, deterministic `yt-dlp` command-line options for offline Android execution.
pub fn build_ytdlp_cli_args(
    url: &str,
    output_template: &str,
    max_height: i32,
    audio_only: bool,
    embed_thumbnail: bool,
) -> Vec<String> {
    let mut args = vec![
        "--no-playlist".to_string(),
        "--no-mtime".to_string(),
        "--restrict-filenames".to_string(),
        "--concurrent-fragments".to_string(),
        "4".to_string(),
    ];
    if audio_only {
        args.extend([
            "-f".to_string(),
            "bestaudio[ext=m4a]/bestaudio/best".to_string(),
            "-x".to_string(),
            "--audio-format".to_string(),
            "m4a".to_string(),
        ]);
    } else {
        args.extend([
            "-f".to_string(),
            format!(
                "bestvideo[height<={max_height}][ext=mp4]+bestaudio[ext=m4a]/best[height<={max_height}]/best"
            ),
            "--merge-output-format".to_string(),
            "mp4".to_string(),
        ]);
    }
    if embed_thumbnail {
        args.push("--embed-thumbnail".to_string());
        args.push("--add-metadata".to_string());
    }
    args.extend(["-o".to_string(), output_template.to_string(), url.to_string()]);
    args
}

/// Estimate remaining download seconds cleanly without divide-by-zero.
pub fn estimate_eta_seconds(downloaded_bytes: u64, total_bytes: u64, bytes_per_sec: u64) -> Option<u64> {
    if total_bytes <= downloaded_bytes || bytes_per_sec == 0 {
        return None;
    }
    Some((total_bytes - downloaded_bytes) / bytes_per_sec)
}
