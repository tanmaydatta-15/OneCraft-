//! Pure-Rust RFC 3284 VCDIFF (`xdelta3 -S none`) binary delta patch decoder & applier.
//! Enables tiny 1–3 MB offline OTA APK delta updates without native xdelta3 CLI binaries.

use std::fmt;

const VCD_MAGIC: [u8; 3] = [0xD6, 0xC3, 0xC4];
const VCD_SOURCE: u8 = 0x01;
const VCD_TARGET: u8 = 0x02;
const VCD_ADLER32: u8 = 0x04;

#[derive(Debug, Clone, PartialEq, Eq)]
pub enum VcdiffError {
    InvalidMagic,
    UnsupportedFeature(String),
    UnexpectedEof,
    ChecksumMismatch { expected: u32, actual: u32 },
    OutOfBounds,
}

impl fmt::Display for VcdiffError {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        match self {
            Self::InvalidMagic => write!(f, "invalid VCDIFF header magic"),
            Self::UnsupportedFeature(s) => write!(f, "unsupported VCDIFF feature: {s}"),
            Self::UnexpectedEof => write!(f, "unexpected end of VCDIFF patch stream"),
            Self::ChecksumMismatch { expected, actual } => {
                write!(f, "Adler-32 mismatch: expected {expected:08x}, got {actual:08x}")
            }
            Self::OutOfBounds => write!(f, "VCDIFF copy reference out of bounds"),
        }
    }
}

impl std::error::Error for VcdiffError {}

/// Compute RFC 1950 Adler-32 rolling checksum used by xdelta3 VCDIFF windows.
pub fn adler32_checksum(data: &[u8]) -> u32 {
    const MOD_ADLER: u32 = 65_521;
    let mut a: u32 = 1;
    let mut b: u32 = 0;
    for &byte in data {
        a = (a + byte as u32) % MOD_ADLER;
        b = (b + a) % MOD_ADLER;
    }
    (b << 16) | a
}

struct Cursor<'a> {
    data: &'a [u8],
    pos: usize,
}

impl<'a> Cursor<'a> {
    fn new(data: &'a [u8]) -> Self {
        Self { data, pos: 0 }
    }

    fn remaining(&self) -> usize {
        self.data.len().saturating_sub(self.pos)
    }

    fn read_u8(&mut self) -> Result<u8, VcdiffError> {
        let b = *self.data.get(self.pos).ok_or(VcdiffError::UnexpectedEof)?;
        self.pos += 1;
        Ok(b)
    }

    fn read_slice(&mut self, len: usize) -> Result<&'a [u8], VcdiffError> {
        let end = self.pos.checked_add(len).ok_or(VcdiffError::OutOfBounds)?;
        if end > self.data.len() {
            return Err(VcdiffError::UnexpectedEof);
        }
        let s = &self.data[self.pos..end];
        self.pos = end;
        Ok(s)
    }

    fn read_varint(&mut self) -> Result<usize, VcdiffError> {
        let mut val: usize = 0;
        for _ in 0..9 {
            let b = self.read_u8()?;
            val = (val << 7) | ((b & 0x7F) as usize);
            if (b & 0x80) == 0 {
                return Ok(val);
            }
        }
        Err(VcdiffError::OutOfBounds)
    }
}

struct AddressCache {
    near: [usize; 4],
    next_near: usize,
    same: [usize; 3 * 256],
}

impl AddressCache {
    fn new() -> Self {
        Self {
            near: [0; 4],
            next_near: 0,
            same: [0; 3 * 256],
        }
    }

    fn update(&mut self, addr: usize) {
        self.near[self.next_near] = addr;
        self.next_near = (self.next_near + 1) % self.near.len();
        self.same[addr % self.same.len()] = addr;
    }

    fn decode(&mut self, mode: u8, here: usize, addrs: &mut Cursor) -> Result<usize, VcdiffError> {
        let addr = match mode {
            0 => addrs.read_varint()?,
            1 => {
                let d = addrs.read_varint()?;
                here.checked_sub(d).ok_or(VcdiffError::OutOfBounds)?
            }
            2..=5 => {
                let d = addrs.read_varint()?;
                self.near[(mode - 2) as usize]
                    .checked_add(d)
                    .ok_or(VcdiffError::OutOfBounds)?
            }
            6..=8 => {
                let b = addrs.read_u8()? as usize;
                let idx = ((mode - 6) as usize) * 256 + b;
                self.same[idx]
            }
            _ => return Err(VcdiffError::OutOfBounds),
        };
        self.update(addr);
        Ok(addr)
    }
}

/// Apply an RFC 3284 VCDIFF delta patch (`-S none` uncompressed sections) to `source` bytes.
pub fn apply_vcdiff_patch(source: &[u8], patch: &[u8]) -> Result<Vec<u8>, VcdiffError> {
    let mut cur = Cursor::new(patch);
    let magic = cur.read_slice(3)?;
    if magic != VCD_MAGIC {
        return Err(VcdiffError::InvalidMagic);
    }
    let _version = cur.read_u8()?;
    let hdr_indicator = cur.read_u8()?;
    if (hdr_indicator & 0x01) != 0 {
        let _compressor_id = cur.read_u8()?;
        return Err(VcdiffError::UnsupportedFeature("secondary compression".to_string()));
    }
    if (hdr_indicator & 0x02) != 0 {
        return Err(VcdiffError::UnsupportedFeature("custom code table".to_string()));
    }
    if (hdr_indicator & 0x04) != 0 {
        let app_len = cur.read_varint()?;
        let _ = cur.read_slice(app_len)?;
    }

    let mut target = Vec::new();
    while cur.remaining() > 0 {
        let win_indicator = cur.read_u8()?;
        let mut src_seg: &[u8] = &[];
        if (win_indicator & (VCD_SOURCE | VCD_TARGET)) != 0 {
            let seg_len = cur.read_varint()?;
            let seg_pos = cur.read_varint()?;
            let end = seg_pos.checked_add(seg_len).ok_or(VcdiffError::OutOfBounds)?;
            if (win_indicator & VCD_SOURCE) != 0 {
                src_seg = source.get(seg_pos..end).ok_or(VcdiffError::OutOfBounds)?;
            } else {
                src_seg = target.get(seg_pos..end).ok_or(VcdiffError::OutOfBounds)?;
            }
        }

        let _delta_len = cur.read_varint()?;
        let target_win_len = cur.read_varint()?;
        let delta_indicator = cur.read_u8()?;
        if delta_indicator != 0 {
            return Err(VcdiffError::UnsupportedFeature("compressed delta sections".to_string()));
        }

        let data_len = cur.read_varint()?;
        let inst_len = cur.read_varint()?;
        let addr_len = cur.read_varint()?;
        let expected_adler = if (win_indicator & VCD_ADLER32) != 0 {
            let b = cur.read_slice(4)?;
            Some(u32::from_be_bytes([b[0], b[1], b[2], b[3]]))
        } else {
            None
        };

        let mut data_cur = Cursor::new(cur.read_slice(data_len)?);
        let mut inst_cur = Cursor::new(cur.read_slice(inst_len)?);
        let mut addr_cur = Cursor::new(cur.read_slice(addr_len)?);
        let mut cache = AddressCache::new();
        let mut win_out = Vec::with_capacity(target_win_len);

        while inst_cur.remaining() > 0 {
            let opcode = inst_cur.read_u8()?;
            execute_default_opcode(
                opcode,
                src_seg,
                &mut win_out,
                &mut data_cur,
                &mut inst_cur,
                &mut addr_cur,
                &mut cache,
            )?;
        }

        if let Some(expected) = expected_adler {
            let actual = adler32_checksum(&win_out);
            if actual != expected {
                return Err(VcdiffError::ChecksumMismatch { expected, actual });
            }
        }
        target.extend_from_slice(&win_out);
    }

    Ok(target)
}

fn execute_default_opcode(
    opcode: u8,
    src_seg: &[u8],
    win_out: &mut Vec<u8>,
    data_cur: &mut Cursor,
    inst_cur: &mut Cursor,
    addr_cur: &mut Cursor,
    cache: &mut AddressCache,
) -> Result<(), VcdiffError> {
    match opcode {
        0 => {
            let size = inst_cur.read_varint()?;
            let byte = data_cur.read_u8()?;
            win_out.resize(win_out.len() + size, byte);
        }
        1..=18 => {
            let size = if opcode == 1 {
                inst_cur.read_varint()?
            } else {
                (opcode - 1) as usize
            };
            win_out.extend_from_slice(data_cur.read_slice(size)?);
        }
        19..=162 => {
            let idx = (opcode - 19) as usize;
            let mode = (idx / 16) as u8;
            let size_code = idx % 16;
            let size = if size_code == 0 {
                inst_cur.read_varint()?
            } else {
                size_code + 3
            };
            copy_bytes(src_seg, win_out, mode, size, addr_cur, cache)?;
        }
        _ => {
            // Compound ADD + COPY / COPY + ADD instructions (opcodes 163..=255)
            if opcode <= 246 {
                let idx = (opcode - 163) as usize;
                let add_size = (idx / 21) + 1;
                let rem = idx % 21;
                let mode = (rem / 3) as u8;
                let copy_size = (rem % 3) + 4;
                win_out.extend_from_slice(data_cur.read_slice(add_size)?);
                copy_bytes(src_seg, win_out, mode, copy_size, addr_cur, cache)?;
            } else {
                let mode = opcode - 247;
                copy_bytes(src_seg, win_out, mode, 4, addr_cur, cache)?;
                win_out.extend_from_slice(data_cur.read_slice(1)?);
            }
        }
    }
    Ok(())
}

fn copy_bytes(
    src_seg: &[u8],
    win_out: &mut Vec<u8>,
    mode: u8,
    size: usize,
    addr_cur: &mut Cursor,
    cache: &mut AddressCache,
) -> Result<(), VcdiffError> {
    let here = src_seg.len() + win_out.len();
    let addr = cache.decode(mode, here, addr_cur)?;
    for i in 0..size {
        let p = addr + i;
        let b = if p < src_seg.len() {
            src_seg[p]
        } else {
            let t_idx = p - src_seg.len();
            *win_out.get(t_idx).ok_or(VcdiffError::OutOfBounds)?
        };
        win_out.push(b);
    }
    Ok(())
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn adler32_and_vcdiff_add_window_work() {
        assert_eq!(adler32_checksum(b"Wikipedia"), 0x11E6_0398);
        // Minimal valid VCDIFF patch adding "OneCraft" (opcode 9 = ADD 8 bytes)
        let patch = [
            0xD6, 0xC3, 0xC4, 0x00, 0x00, // magic + version + hdr_indicator
            0x00, // win_indicator (no source)
            14,   // delta_len
            8,    // target_win_len
            0x00, // delta_indicator
            8, 1, 0, // data_len=8, inst_len=1, addr_len=0
            b'O', b'n', b'e', b'C', b'r', b'a', b'f', b't',
            9, // ADD 8 bytes
        ];
        let out = apply_vcdiff_patch(b"", &patch).unwrap();
        assert_eq!(out, b"OneCraft");
    }
}
