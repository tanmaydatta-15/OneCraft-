//! Media Player & Floating Miniplayer Queue, Repeat, A-B Loop, Sleep Timer & Watch History Reducer.

use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Copy, Serialize, Deserialize, PartialEq, Eq)]
pub enum PlayerRepeatMode {
    Off,
    RepeatAll,
    RepeatOne,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct PlaybackQueueItem {
    pub id: String,
    pub title: String,
    pub subtitle: String,
    pub uri: String,
    pub duration_ms: i64,
    pub is_video: bool,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
pub struct PlayerSessionState {
    pub queue: Vec<PlaybackQueueItem>,
    pub current_index: usize,
    pub position_ms: i64,
    pub playback_speed: f32,
    pub repeat_mode: PlayerRepeatMode,
    pub shuffle_enabled: bool,
    pub miniplayer_visible: bool,
    pub ab_loop_start_ms: Option<i64>,
    pub ab_loop_end_ms: Option<i64>,
    pub sleep_timer_end_epoch_ms: Option<i64>,
}

impl Default for PlayerSessionState {
    fn default() -> Self {
        Self {
            queue: Vec::new(),
            current_index: 0,
            position_ms: 0,
            playback_speed: 1.0,
            repeat_mode: PlayerRepeatMode::Off,
            shuffle_enabled: false,
            miniplayer_visible: false,
            ab_loop_start_ms: None,
            ab_loop_end_ms: None,
            sleep_timer_end_epoch_ms: None,
        }
    }
}

impl PlayerSessionState {
    pub fn current_item(&self) -> Option<&PlaybackQueueItem> {
        self.queue.get(self.current_index)
    }

    pub fn next_track(&mut self) -> Option<&PlaybackQueueItem> {
        if self.queue.is_empty() {
            return None;
        }
        match self.repeat_mode {
            PlayerRepeatMode::RepeatOne => {
                self.position_ms = 0;
            }
            PlayerRepeatMode::RepeatAll => {
                self.current_index = (self.current_index + 1) % self.queue.len();
                self.position_ms = 0;
            }
            PlayerRepeatMode::Off => {
                if self.current_index + 1 < self.queue.len() {
                    self.current_index += 1;
                    self.position_ms = 0;
                } else {
                    return None;
                }
            }
        }
        self.current_item()
    }

    pub fn previous_track(&mut self) -> Option<&PlaybackQueueItem> {
        if self.queue.is_empty() {
            return None;
        }
        if self.position_ms > 4_000 {
            self.position_ms = 0;
        } else if self.current_index > 0 {
            self.current_index -= 1;
            self.position_ms = 0;
        } else if self.repeat_mode == PlayerRepeatMode::RepeatAll {
            self.current_index = self.queue.len() - 1;
            self.position_ms = 0;
        }
        self.current_item()
    }

    /// Evaluate A-B loop wraparound for music practice / lecture replay.
    pub fn check_ab_loop_seek(&mut self, current_ms: i64) -> Option<i64> {
        self.position_ms = current_ms;
        if let (Some(a), Some(b)) = (self.ab_loop_start_ms, self.ab_loop_end_ms) {
            if b > a && current_ms >= b {
                self.position_ms = a;
                return Some(a);
            }
        }
        None
    }
}
