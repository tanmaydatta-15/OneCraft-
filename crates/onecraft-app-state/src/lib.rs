//! Central OneCraft Rust App State Machine (`onecraft-app-state`)
//!
//! Owns deterministic app-level state transitions so Kotlin / Jetpack Compose stays a thin UI shell:
//! - `navigation`: Screen backstack, tab switching, and `ACTION_VIEW` deep-link intent router
//! - `settings`: Unified offline preferences schema, validation, and JSON export/import backup
//! - `player_state`: OLED Video/Audio player queue, shuffle/repeat, sleep timer, A-B loop & watch history

pub mod navigation;
pub mod player_state;
pub mod settings;

pub use navigation::{AppRoute, NavigationState, resolve_deep_link_route};
pub use player_state::{PlaybackQueueItem, PlayerRepeatMode, PlayerSessionState};
pub use settings::{AppSettingsState, ThemeAppearance};
