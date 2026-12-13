//! Pure-Rust Audio DSP Engine:
//! - 10-band Tone Pad XY solver
//! - RBJ Audio EQ Cookbook peaking biquad filter coefficients
//! - Log-frequency hardware EQ millibel interpolator
//! - ReplayGain/LUFS loudness linear gain scalar & 15 built-in audiophile EQ presets

use serde::{Deserialize, Serialize};
use std::f32::consts::PI;

#[derive(Debug, Clone, Copy, Serialize, Deserialize, PartialEq)]
pub struct BiquadCoefficients {
    pub b0: f32,
    pub b1: f32,
    pub b2: f32,
    pub a1: f32,
    pub a2: f32,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
pub struct EqPreset {
    pub id: String,
    pub name: String,
    pub bands_db: [f32; 10],
}

/// 10-band Tone Pad XY DSP solver returning dB gains in `[-12.0, 12.0]`.
pub fn solve_tone_matrix_10band(norm_x: f32, norm_y: f32) -> [f32; 10] {
    let x = norm_x.clamp(-1.0, 1.0);
    let y = norm_y.clamp(-1.0, 1.0);
    let positions = [-1.0f32, -0.78, -0.56, -0.33, -0.11, 0.11, 0.33, 0.56, 0.78, 1.0];
    let mut out = [0.0f32; 10];
    for (idx, p) in positions.iter().enumerate() {
        out[idx] = ((x * p * 6.0) + (y * (p * p * 7.5 - 3.0))).clamp(-12.0, 12.0);
    }
    out
}

/// Compute normalized RBJ Audio EQ Cookbook peaking filter biquad coefficients for real-time 32-bit float PCM.
pub fn compute_biquad_peaking(
    sample_rate_hz: f32,
    center_freq_hz: f32,
    q_factor: f32,
    gain_db: f32,
) -> BiquadCoefficients {
    let sr = sample_rate_hz.max(8_000.0);
    let fc = center_freq_hz.clamp(20.0, sr * 0.45);
    let q = q_factor.clamp(0.2, 12.0);
    let a = 10.0f32.powf(gain_db.clamp(-18.0, 18.0) / 40.0);
    let w0 = 2.0 * PI * fc / sr;
    let cos_w0 = w0.cos();
    let alpha = w0.sin() / (2.0 * q);

    let b0 = 1.0 + alpha * a;
    let b1 = -2.0 * cos_w0;
    let b2 = 1.0 - alpha * a;
    let a0 = 1.0 + alpha / a;
    let a1 = -2.0 * cos_w0;
    let a2 = 1.0 - alpha / a;

    BiquadCoefficients {
        b0: b0 / a0,
        b1: b1 / a0,
        b2: b2 / a0,
        a1: a1 / a0,
        a2: a2 / a0,
    }
}

/// Convert ReplayGain / LUFS delta in dB into peak-safe linear amplitude multiplier.
pub fn compute_replay_gain_linear(gain_db: f32, track_peak: f32, prevent_clipping: bool) -> f32 {
    let mut linear = 10.0f32.powf(gain_db.clamp(-24.0, 18.0) / 20.0);
    if prevent_clipping && track_peak > 0.0 && linear * track_peak > 0.99 {
        linear = 0.99 / track_peak;
    }
    linear.clamp(0.05, 4.0)
}

/// Log-frequency hardware EQ millibel interpolator from 10-band UI dB sliders.
pub fn interpolate_band_millibels(
    target_freq_hz: i32,
    ui_bands_db: &[f32],
    min_level_mb: i16,
    max_level_mb: i16,
) -> i16 {
    if ui_bands_db.is_empty() {
        return 0;
    }
    let anchors: [f32; 10] = [
        31.0, 62.0, 125.0, 250.0, 500.0, 1000.0, 2000.0, 4000.0, 8000.0, 16000.0,
    ];
    let n = ui_bands_db.len().min(anchors.len());
    let f = (target_freq_hz.max(20) as f32).ln();
    let db = if f <= anchors[0].ln() {
        ui_bands_db[0]
    } else if f >= anchors[n - 1].ln() {
        ui_bands_db[n - 1]
    } else {
        let mut interp = ui_bands_db[0];
        for i in 0..(n - 1) {
            let f0 = anchors[i].ln();
            let f1 = anchors[i + 1].ln();
            if f >= f0 && f <= f1 {
                let t = (f - f0) / (f1 - f0);
                interp = ui_bands_db[i] + t * (ui_bands_db[i + 1] - ui_bands_db[i]);
                break;
            }
        }
        interp
    };
    let mb = (db * 100.0).round() as i32;
    mb.clamp(min_level_mb as i32, max_level_mb as i32) as i16
}

/// 15 built-in 10-band audiophile equalizer presets owned in Rust.
pub fn builtin_eq_presets() -> Vec<EqPreset> {
    vec![
        EqPreset { id: "flat".into(), name: "Flat".into(), bands_db: [0.0; 10] },
        EqPreset { id: "bass_boost".into(), name: "Bass Boost".into(), bands_db: [6.0, 5.0, 3.5, 1.5, 0.0, 0.0, 0.0, 0.5, 1.0, 1.5] },
        EqPreset { id: "vocal".into(), name: "Vocal Clarity".into(), bands_db: [-2.0, -1.5, 0.0, 1.5, 3.5, 4.0, 3.0, 1.5, 0.0, -1.0] },
        EqPreset { id: "acoustic".into(), name: "Acoustic".into(), bands_db: [3.0, 2.5, 1.0, 0.5, 1.5, 2.0, 3.0, 3.5, 2.5, 1.5] },
        EqPreset { id: "electronic".into(), name: "Electronic".into(), bands_db: [5.0, 4.0, 1.5, 0.0, -1.5, 1.0, 2.0, 3.5, 4.5, 5.0] },
        EqPreset { id: "rock".into(), name: "Rock".into(), bands_db: [4.5, 3.0, 1.5, -1.0, -1.5, 0.5, 2.5, 4.0, 4.5, 4.0] },
        EqPreset { id: "jazz".into(), name: "Jazz".into(), bands_db: [2.5, 2.0, 1.0, 1.5, -1.0, -1.0, 0.5, 1.5, 2.5, 3.0] },
        EqPreset { id: "classical".into(), name: "Classical".into(), bands_db: [3.5, 2.5, 1.5, 0.5, -1.0, -1.0, 0.0, 2.0, 3.0, 4.0] },
        EqPreset { id: "podcast".into(), name: "Podcast & Speech".into(), bands_db: [-4.0, -2.5, -1.0, 1.5, 4.0, 4.5, 3.5, 1.0, -1.0, -2.0] },
        EqPreset { id: "cinema".into(), name: "Cinema OLED".into(), bands_db: [5.5, 4.0, 2.0, 0.0, 1.5, 2.5, 2.0, 1.5, 3.0, 3.5] },
        EqPreset { id: "late_night".into(), name: "Late Night".into(), bands_db: [-3.0, -2.0, 0.0, 2.0, 3.0, 3.0, 2.0, 0.5, -1.0, -2.0] },
        EqPreset { id: "studio".into(), name: "Studio Monitor".into(), bands_db: [0.5, 0.5, 0.0, 0.0, 0.0, 0.0, 0.5, 1.0, 1.0, 0.5] },
        EqPreset { id: "warm".into(), name: "Warm Analog".into(), bands_db: [3.5, 3.0, 2.0, 1.0, 0.5, -0.5, -1.0, -1.5, -2.0, -2.5] },
        EqPreset { id: "bright".into(), name: "Air & Sparkle".into(), bands_db: [-1.0, -0.5, 0.0, 0.5, 1.0, 2.0, 3.0, 4.0, 5.0, 5.5] },
        EqPreset { id: "subwoofer".into(), name: "Deep Sub".into(), bands_db: [7.5, 6.0, 3.0, 0.5, -0.5, 0.0, 0.5, 1.0, 1.5, 1.5] },
    ]
}
