/*
 * OneCraft Rust Core — 10-Band Dynamic Tone Pad & Hardware Equalizer Interpolation
 * Copyright (C) 2025-2026 Tanmay Datta
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */

pub const BAND_FREQS_HZ: [i32; 10] = [32, 64, 125, 250, 500, 1000, 2000, 4000, 8000, 16000];
const MIN_DB: f32 = -12.0;
const MAX_DB: f32 = 12.0;

/// Solves a smooth 10-band EQ curve (±12 dB) from normalized 2D Tone Pad coordinates (-1..1).
pub fn solve_tone_matrix_10band(norm_x: f32, norm_y: f32) -> [f32; 10] {
    let x = norm_x.clamp(-1.0, 1.0);
    let y = norm_y.clamp(-1.0, 1.0);
    let positions: [f32; 10] = [-1.0, -0.78, -0.56, -0.33, -0.11, 0.11, 0.33, 0.56, 0.78, 1.0];
    let mut out = [0.0f32; 10];
    for (idx, p) in positions.iter().enumerate() {
        out[idx] = ((x * p * 6.0) + (y * (p * p * 7.5 - 3.0))).clamp(MIN_DB, MAX_DB);
    }
    out
}

/// Interpolates a hardware audio band frequency onto the 10-band UI EQ curve in log-frequency space
/// and returns clamped millibels (1 dB = 100 mB).
pub fn interpolate_band_millibels(
    target_freq_hz: i32,
    ui_bands_db: &[f32],
    min_level_mb: i16,
    max_level_mb: i16,
) -> i16 {
    let mut normalized = [0.0f32; 10];
    for i in 0..10 {
        normalized[i] = ui_bands_db.get(i).copied().unwrap_or(0.0).clamp(MIN_DB, MAX_DB);
    }
    let safe_freq = target_freq_hz.max(1);
    let db = if safe_freq <= BAND_FREQS_HZ[0] {
        normalized[0]
    } else if safe_freq >= BAND_FREQS_HZ[9] {
        normalized[9]
    } else {
        let mut interp = normalized[9];
        for i in 0..9 {
            let f0 = BAND_FREQS_HZ[i];
            let f1 = BAND_FREQS_HZ[i + 1];
            if safe_freq >= f0 && safe_freq <= f1 {
                let t = ((safe_freq as f64).ln() - (f0 as f64).ln())
                    / ((f1 as f64).ln() - (f0 as f64).ln());
                interp = normalized[i] + (normalized[i + 1] - normalized[i]) * (t as f32);
                break;
            }
        }
        interp
    };

    let mb = (db * 100.0).round() as i32;
    mb.clamp(min_level_mb as i32, max_level_mb as i32) as i16
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn tone_matrix_stays_within_12db() {
        let bands = solve_tone_matrix_10band(1.0, 1.0);
        for b in bands {
            assert!((-12.0..=12.0).contains(&b));
        }
    }

    #[test]
    fn interpolates_millibels_accurately() {
        let ui = [6.0, 4.0, 2.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, -2.0];
        assert_eq!(interpolate_band_millibels(32, &ui, -1500, 1500), 600);
        assert_eq!(interpolate_band_millibels(16000, &ui, -1500, 1500), -200);
        let mid = interpolate_band_millibels(90, &ui, -1500, 1500);
        assert!(mid > 200 && mid < 400);
    }
}
