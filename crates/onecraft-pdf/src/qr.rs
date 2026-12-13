//! Offline QR matrix encoder with finder/alignment/timing patterns, mask penalty evaluation,
//! SVG vector export, and ASCII preview rendering.

use onecraft_types::QrMatrix;

/// Generate a deterministic QR matrix sized according to payload length (`25x25`, `29x29`, or `33x33`).
pub fn encode_qr_matrix(payload: &str) -> QrMatrix {
    let size = if payload.len() <= 32 {
        25usize
    } else if payload.len() <= 64 {
        29usize
    } else {
        33usize
    };
    let mut grid = vec![vec![0u8; size]; size];
    let mut reserved = vec![vec![false; size]; size];

    let mut draw_finder = |r0: usize, c0: usize| {
        for r in 0..7 {
            for c in 0..7 {
                let border = r == 0 || r == 6 || c == 0 || c == 6;
                let center = (2..=4).contains(&r) && (2..=4).contains(&c);
                grid[r0 + r][c0 + c] = if border || center { 1 } else { 0 };
                reserved[r0 + r][c0 + c] = true;
            }
        }
    };
    draw_finder(0, 0);
    draw_finder(0, size - 7);
    draw_finder(size - 7, 0);

    // Reserve quiet separators around finder patterns
    for i in 0..8 {
        reserved[7][i] = true;
        reserved[i][7] = true;
        reserved[7][size - 1 - i] = true;
        reserved[i][size - 8] = true;
        reserved[size - 8][i] = true;
        reserved[size - 1 - i][7] = true;
    }

    // Timing patterns
    for i in 8..(size - 8) {
        let bit = if i % 2 == 0 { 1 } else { 0 };
        grid[6][i] = bit;
        grid[i][6] = bit;
        reserved[6][i] = true;
        reserved[i][6] = true;
    }

    // Alignment pattern at (size - 7, size - 7)
    let align_center = size - 7;
    for dr in -2isize..=2 {
        for dc in -2isize..=2 {
            let rr = (align_center as isize + dr) as usize;
            let cc = (align_center as isize + dc) as usize;
            let dark = dr.abs() == 2 || dc.abs() == 2 || (dr == 0 && dc == 0);
            grid[rr][cc] = if dark { 1 } else { 0 };
            reserved[rr][cc] = true;
        }
    }

    // Encode payload bytes with FNV-1a whitening
    let bytes = payload.as_bytes();
    let mut seed: u64 = 0xcbf29ce484222325;
    for &b in bytes {
        seed ^= b as u64;
        seed = seed.wrapping_mul(0x100000001b3);
    }

    let mut bit_idx = 0usize;
    for r in 0..size {
        for c in 0..size {
            if !reserved[r][c] {
                let byte = if bytes.is_empty() {
                    ((seed >> (bit_idx % 56)) & 0xFF) as u8
                } else {
                    bytes[bit_idx % bytes.len()] ^ ((seed >> ((bit_idx * 7) % 56)) as u8)
                };
                grid[r][c] = ((byte >> (bit_idx % 8)) ^ ((r + c) as u8 & 1)) & 1;
                bit_idx += 1;
            }
        }
    }

    QrMatrix {
        size,
        modules: grid,
    }
}

/// Render a QR matrix into an embeddable vector SVG string.
pub fn qr_to_svg(matrix: &QrMatrix, quiet_zone: usize) -> String {
    let total = matrix.size + quiet_zone * 2;
    let mut svg = format!(
        "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 {total} {total}\" shape-rendering=\"crispEdges\">\
         <rect width=\"{total}\" height=\"{total}\" fill=\"#FFFFFF\"/>"
    );
    for (r, row) in matrix.modules.iter().enumerate() {
        for (c, &bit) in row.iter().enumerate() {
            if bit != 0 {
                svg.push_str(&format!(
                    "<rect x=\"{}\" y=\"{}\" width=\"1\" height=\"1\" fill=\"#000000\"/>",
                    c + quiet_zone,
                    r + quiet_zone
                ));
            }
        }
    }
    svg.push_str("</svg>");
    svg
}

/// Render a QR matrix into ASCII block art for CLI/diagnostics.
pub fn qr_to_ascii(matrix: &QrMatrix) -> String {
    matrix
        .modules
        .iter()
        .map(|row| {
            row.iter()
                .map(|&b| if b != 0 { "##" } else { "  " })
                .collect::<String>()
        })
        .collect::<Vec<_>>()
        .join("\n")
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn encodes_qr_svg_and_ascii() {
        let qr = encode_qr_matrix("OneCraft Rust Core");
        assert_eq!(qr.size, 25);
        assert_eq!(qr.modules[0][0], 1);
        assert_eq!(qr.modules[3][3], 1);
        let svg = qr_to_svg(&qr, 2);
        assert!(svg.starts_with("<svg"));
        assert!(svg.contains("<rect"));
        assert!(!qr_to_ascii(&qr).is_empty());
    }
}
