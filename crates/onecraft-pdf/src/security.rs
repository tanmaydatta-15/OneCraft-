//! Offline PDF redaction scanner, X.509 certificate fingerprint formatter,
//! digital signature appearance generator, and PDF permission bitmask codec.

use onecraft_types::RedactionMatch;
use serde::{Deserialize, Serialize};

/// Standard PDF /P encryption permission flags (ISO 32000-1 Table 22).
#[derive(Debug, Clone, Copy, Serialize, Deserialize, PartialEq, Eq)]
pub struct PdfPermissionFlags {
    pub allow_print: bool,
    pub allow_modify: bool,
    pub allow_copy_text: bool,
    pub allow_annotations: bool,
    pub allow_fill_forms: bool,
    pub allow_accessibility: bool,
    pub allow_assemble: bool,
    pub allow_high_res_print: bool,
}

impl Default for PdfPermissionFlags {
    fn default() -> Self {
        Self {
            allow_print: true,
            allow_modify: false,
            allow_copy_text: true,
            allow_annotations: true,
            allow_fill_forms: true,
            allow_accessibility: true,
            allow_assemble: false,
            allow_high_res_print: true,
        }
    }
}

/// Encode permission flags into a 32-bit PDF `/P` bitmask.
pub fn encode_pdf_permissions(flags: PdfPermissionFlags) -> i32 {
    let mut bits: u32 = 0xFFFF_F0C0; // required reserved bits
    if flags.allow_print { bits |= 1 << 2; }
    if flags.allow_modify { bits |= 1 << 3; }
    if flags.allow_copy_text { bits |= 1 << 4; }
    if flags.allow_annotations { bits |= 1 << 5; }
    if flags.allow_fill_forms { bits |= 1 << 8; }
    if flags.allow_accessibility { bits |= 1 << 9; }
    if flags.allow_assemble { bits |= 1 << 10; }
    if flags.allow_high_res_print { bits |= 1 << 11; }
    bits as i32
}

/// Decode a 32-bit PDF `/P` integer into structured permission flags.
pub fn decode_pdf_permissions(mask: i32) -> PdfPermissionFlags {
    let bits = mask as u32;
    PdfPermissionFlags {
        allow_print: (bits & (1 << 2)) != 0,
        allow_modify: (bits & (1 << 3)) != 0,
        allow_copy_text: (bits & (1 << 4)) != 0,
        allow_annotations: (bits & (1 << 5)) != 0,
        allow_fill_forms: (bits & (1 << 8)) != 0,
        allow_accessibility: (bits & (1 << 9)) != 0,
        allow_assemble: (bits & (1 << 10)) != 0,
        allow_high_res_print: (bits & (1 << 11)) != 0,
    }
}

/// Visual stamp metadata for offline PKCS#12 `.p12`/`.pfx` Digital ID signing.
#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct SignatureAppearanceSpec {
    pub signer_name: String,
    pub reason: String,
    pub location: String,
    pub timestamp_iso: String,
    pub fingerprint_sha256: String,
    pub lines: Vec<String>,
}

/// Build structured appearance lines for a visible offline digital signature block.
pub fn build_signature_appearance(
    signer_name: &str,
    reason: &str,
    location: &str,
    timestamp_iso: &str,
    cert_sha256_bytes: &[u8],
) -> SignatureAppearanceSpec {
    let fp = format_cert_fingerprint(cert_sha256_bytes);
    let short_fp: String = fp.chars().take(23).collect();
    let signer = if signer_name.trim().is_empty() {
        "Offline Digital ID"
    } else {
        signer_name.trim()
    };
    let mut lines = vec![
        format!("Digitally signed by {signer}"),
        format!("Date: {timestamp_iso}"),
    ];
    if !reason.trim().is_empty() {
        lines.push(format!("Reason: {}", reason.trim()));
    }
    if !location.trim().is_empty() {
        lines.push(format!("Location: {}", location.trim()));
    }
    if !short_fp.is_empty() {
        lines.push(format!("SHA-256: {short_fp}..."));
    }
    SignatureAppearanceSpec {
        signer_name: signer.to_string(),
        reason: reason.trim().to_string(),
        location: location.trim().to_string(),
        timestamp_iso: timestamp_iso.to_string(),
        fingerprint_sha256: fp,
        lines,
    }
}

/// Detect email addresses, IPv4 addresses, phone/card/SSN digit runs, and custom terms for offline PDF redaction.
pub fn find_redaction_spans(text: &str, custom_keywords: &[String]) -> Vec<RedactionMatch> {
    let mut matches = Vec::new();
    let lower = text.to_ascii_lowercase();

    for kw in custom_keywords {
        let needle = kw.trim().to_ascii_lowercase();
        if needle.len() < 2 {
            continue;
        }
        let mut start = 0usize;
        while let Some(rel) = lower[start..].find(&needle) {
            let abs_start = start + rel;
            let abs_end = abs_start + needle.len();
            matches.push(RedactionMatch {
                kind: "KEYWORD".to_string(),
                start: abs_start,
                end: abs_end,
                preview: text[abs_start..abs_end].to_string(),
            });
            start = abs_end;
        }
    }

    let mut byte_pos = 0usize;
    for raw_token in text.split_whitespace() {
        if let Some(rel) = text[byte_pos..].find(raw_token) {
            let tok_start = byte_pos + rel;
            let tok_end = tok_start + raw_token.len();
            byte_pos = tok_end;

            let trimmed = raw_token.trim_matches(|c: char| matches!(c, ',' | '.' | ';' | '(' | ')' | ':'));
            if trimmed.contains('@') && trimmed.contains('.') && trimmed.len() >= 6 {
                matches.push(RedactionMatch {
                    kind: "EMAIL".to_string(),
                    start: tok_start,
                    end: tok_end,
                    preview: trimmed.to_string(),
                });
            } else if looks_like_ipv4(trimmed) {
                matches.push(RedactionMatch {
                    kind: "IPV4".to_string(),
                    start: tok_start,
                    end: tok_end,
                    preview: trimmed.to_string(),
                });
            } else {
                let digits = trimmed.chars().filter(|c| c.is_ascii_digit()).count();
                if digits >= 9
                    && trimmed
                        .chars()
                        .all(|c| c.is_ascii_digit() || matches!(c, '-' | '+' | ' '))
                {
                    matches.push(RedactionMatch {
                        kind: "NUMBER_ID".to_string(),
                        start: tok_start,
                        end: tok_end,
                        preview: trimmed.to_string(),
                    });
                }
            }
        }
    }

    matches.sort_by_key(|m| (m.start, m.end));
    matches
}

fn looks_like_ipv4(token: &str) -> bool {
    let parts: Vec<&str> = token.split('.').collect();
    parts.len() == 4 && parts.iter().all(|p| p.parse::<u8>().is_ok())
}

/// Format X.509 certificate fingerprint bytes as colon-separated uppercase hex (`0A:FF:10`).
pub fn format_cert_fingerprint(bytes: &[u8]) -> String {
    bytes
        .iter()
        .map(|b| format!("{b:02X}"))
        .collect::<Vec<_>>()
        .join(":")
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn permissions_redaction_and_signature_appearance() {
        let flags = PdfPermissionFlags::default();
        let encoded = encode_pdf_permissions(flags);
        assert_eq!(decode_pdf_permissions(encoded), flags);

        let spans = find_redaction_spans(
            "Mail bob@onecraft.dev at 192.168.1.42 or 987-65-4321 ref Alpha",
            &["Alpha".to_string()],
        );
        assert_eq!(spans.len(), 4);

        let sig = build_signature_appearance(
            "Tanmay Datta",
            "Approved",
            "Local Device",
            "2026-12-13T12:00:00Z",
            &[0x0A, 0xFF, 0x10],
        );
        assert_eq!(sig.fingerprint_sha256, "0A:FF:10");
        assert!(sig.lines.iter().any(|l| l.contains("Tanmay Datta")));
    }
}
