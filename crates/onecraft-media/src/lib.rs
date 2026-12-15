//! OneCraft Rust Media, Audio DSP, Lyrics, Metadata & Codec Diagnostics Engine (`onecraft-media`)
//!
//! - `containers`: Binary magic-byte inspection, MP4/FLAC/ID3v2/PNG header parsing, SHA-256 & filename sanitizer
//! - `dsp`: 10-band Tone Pad XY solver, RBJ biquad filter coefficients, hardware millibel interpolator & 15 EQ presets
//! - `lyrics`: LRC/SRT/WebVTT subtitle & synced lyrics parser + full 6-script offline Romanizer
//! - `metadata`: Smart release-tag title cleaner, Wikipedia skip filter, fuzzy library search & playback queue planner
//! - `codecs`: Hardware/software codec diagnostics scorer & offline FFmpeg transcode/mux command planner
//! - `converter`: Offline video converter planner (even scaling, bitrate/size estimator, trim/rotate/FPS & codec validation)

pub mod codecs;
pub mod containers;
pub mod converter;
pub mod dsp;
pub mod lyrics;
pub mod metadata;

pub use codecs::{
    build_audio_extract_args, build_fast_trim_args, build_mp4_mux_args,
    compute_codec_radar_summary, score_codec_capability, CodecRadarAxis, CodecRadarInput,
    CodecRadarSummary, TranscodePlan,
};
pub use converter::{
    build_video_convert_plan, compute_effective_duration_ms, compute_even_scaled_dimensions,
    estimate_video_conversion, normalize_container_and_codec, recommend_bitrate_mbps_for_size,
    snap_even_dimension, VideoConvertEstimate, VideoConvertPreset, VideoConvertRequest,
};
pub use containers::{
    detect_magic_container, inspect_magic_bytes, parse_flac_stream_info, parse_id3v2_header,
    parse_mp4_major_brand, parse_png_dimensions, sanitize_filename, sha256_hex,
    validate_media_candidate, verify_sha256, FlacStreamInfo, Id3v2Summary,
};
pub use dsp::{
    builtin_eq_presets, compute_biquad_peaking, compute_replay_gain_linear,
    interpolate_band_millibels, solve_tone_matrix_10band, BiquadCoefficients, EqPreset,
};
pub use lyrics::{
    active_lyric_index, has_non_latin_script, parse_lrc_lines, parse_lyrics_and_romanize,
    parse_srt_subtitles, romanize_text, srt_to_webvtt, SubtitleCue,
};
pub use metadata::{
    clean_media_title, extract_chapter_markers, rank_media_items, should_skip_wikipedia,
    VideoChapter,
};
