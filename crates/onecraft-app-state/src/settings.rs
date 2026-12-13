//! Unified offline OneCraft Settings schema, bounds validator, and JSON backup serializer.

use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Copy, Serialize, Deserialize, PartialEq, Eq)]
pub enum ThemeAppearance {
    System,
    Light,
    DarkOled,
    EInkPaper,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
pub struct AppSettingsState {
    pub theme: ThemeAppearance,
    pub default_playback_speed: f32,
    pub auto_captions_enabled: bool,
    pub hardware_decoding_preferred: bool,
    pub background_audio_play: bool,
    pub browser_search_engine: String,
    pub browser_adblock_enabled: bool,
    pub browser_strip_trackers: bool,
    pub download_max_height: i32,
    pub download_parallel_connections: usize,
    pub download_prefer_mp4: bool,
    pub pdf_eink_mode: bool,
    pub pdf_two_page_spread: bool,
    pub pdf_remember_last_page: bool,
    pub app_lock_enabled: bool,
}

impl Default for AppSettingsState {
    fn default() -> Self {
        Self {
            theme: ThemeAppearance::System,
            default_playback_speed: 1.0,
            auto_captions_enabled: true,
            hardware_decoding_preferred: true,
            background_audio_play: true,
            browser_search_engine: "DuckDuckGo".to_string(),
            browser_adblock_enabled: true,
            browser_strip_trackers: true,
            download_max_height: 1080,
            download_parallel_connections: 4,
            download_prefer_mp4: true,
            pdf_eink_mode: false,
            pdf_two_page_spread: false,
            pdf_remember_last_page: true,
            app_lock_enabled: false,
        }
    }
}

impl AppSettingsState {
    /// Clamp all numeric settings into safe bounds after JSON import or user edits.
    pub fn sanitize(mut self) -> Self {
        self.default_playback_speed = self.default_playback_speed.clamp(0.25, 3.0);
        self.download_max_height = self.download_max_height.clamp(360, 4320);
        self.download_parallel_connections = self.download_parallel_connections.clamp(1, 16);
        if self.browser_search_engine.trim().is_empty() {
            self.browser_search_engine = "DuckDuckGo".to_string();
        }
        self
    }

    pub fn to_backup_json(&self) -> String {
        serde_json::to_string_pretty(self).unwrap_or_else(|_| "{}".to_string())
    }

    pub fn from_backup_json(json: &str) -> Result<Self, String> {
        serde_json::from_str::<Self>(json)
            .map(Self::sanitize)
            .map_err(|e| format!("Invalid settings backup: {e}"))
    }
}
