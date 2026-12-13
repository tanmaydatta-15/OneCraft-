//! Iterated salted SHA-256 App Lock PIN key derivation, lockout backoff, and OTA semver comparator.

use sha2::{Digest, Sha256};
use std::cmp::Ordering;

/// Derive a hardened hex hash for offline App Lock PINs using iterated salted SHA-256.
pub fn derive_pin_hash_iterated(pin: &str, salt: &str, iterations: u32) -> String {
    let rounds = iterations.clamp(1_000, 100_000);
    let mut state = {
        let mut h = Sha256::new();
        h.update(salt.as_bytes());
        h.update(b":");
        h.update(pin.as_bytes());
        h.finalize()
    };
    for i in 1..rounds {
        let mut h = Sha256::new();
        h.update(state);
        h.update(salt.as_bytes());
        h.update(i.to_be_bytes());
        state = h.finalize();
    }
    state.iter().map(|b| format!("{b:02x}")).collect()
}

/// Constant-time-style verification of an iterated App Lock PIN hash.
pub fn verify_pin_hash_iterated(pin: &str, salt: &str, iterations: u32, expected_hex: &str) -> bool {
    let computed = derive_pin_hash_iterated(pin, salt, iterations);
    let expected = expected_hex.trim().to_ascii_lowercase();
    if computed.len() != expected.len() {
        return false;
    }
    let mut diff = 0u8;
    for (a, b) in computed.bytes().zip(expected.bytes()) {
        diff |= a ^ b;
    }
    diff == 0
}

/// Compute exponential App Lock cooldown delay in milliseconds after failed PIN attempts.
pub fn compute_lockout_cooldown_ms(failed_attempts: u32) -> u64 {
    match failed_attempts {
        0..=4 => 0,
        5 => 15_000,
        6 => 30_000,
        7 => 60_000,
        8 => 300_000,
        _ => 900_000,
    }
}

/// Compare two dotted semantic version strings (`"v4.0.0"` vs `"3.2.1"`).
pub fn compare_semver(a: &str, b: &str) -> Ordering {
    let parse = |s: &str| -> Vec<u32> {
        s.trim()
            .trim_start_matches(['v', 'V'])
            .split(['.', '-', '+'])
            .take(4)
            .filter_map(|p| p.parse::<u32>().ok())
            .collect()
    };
    let va = parse(a);
    let vb = parse(b);
    let len = va.len().max(vb.len());
    for i in 0..len {
        let lhs = *va.get(i).unwrap_or(&0);
        let rhs = *vb.get(i).unwrap_or(&0);
        match lhs.cmp(&rhs) {
            Ordering::Equal => continue,
            non_eq => return non_eq,
        }
    }
    Ordering::Equal
}
