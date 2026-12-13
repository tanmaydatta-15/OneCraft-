//! Screen navigation stack and Android `ACTION_VIEW` deep-link router.

use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub enum AppRoute {
    Home,
    Docs,
    Browser,
    Library,
    Settings,
    VideoPlayer { uri: String },
    NowPlaying { track_id: String },
    PdfCraft { uri: String },
    WordCraft { uri: String },
    GridCraft { uri: String },
    DeckCraft { uri: String },
    NoteCraft { page_id: String },
    ScanCraft,
    PdfCompare,
    Equalizer,
    Downloads,
    History,
    About,
    AutoUpdate,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct NavigationState {
    pub active_tab: AppRoute,
    pub backstack: Vec<AppRoute>,
}

impl Default for NavigationState {
    fn default() -> Self {
        Self {
            active_tab: AppRoute::Home,
            backstack: vec![AppRoute::Home],
        }
    }
}

impl NavigationState {
    pub fn current(&self) -> &AppRoute {
        self.backstack.last().unwrap_or(&self.active_tab)
    }

    pub fn push(&mut self, route: AppRoute) {
        if matches!(
            route,
            AppRoute::Home | AppRoute::Docs | AppRoute::Browser | AppRoute::Library | AppRoute::Settings
        ) {
            self.active_tab = route.clone();
            self.backstack.clear();
            self.backstack.push(route);
        } else if self.backstack.last() != Some(&route) {
            self.backstack.push(route);
        }
    }

    pub fn pop(&mut self) -> bool {
        if self.backstack.len() > 1 {
            self.backstack.pop();
            true
        } else {
            false
        }
    }
}

/// Route an external Android `ACTION_VIEW` URI or filename into the exact OneCraft screen.
pub fn resolve_deep_link_route(uri_or_path: &str, mime_type: &str) -> AppRoute {
    let lower_uri = uri_or_path.trim().to_ascii_lowercase();
    let lower_mime = mime_type.trim().to_ascii_lowercase();

    if lower_uri.starts_with("http://") || lower_uri.starts_with("https://") {
        return AppRoute::Browser;
    }
    if lower_mime.contains("pdf") || lower_uri.ends_with(".pdf") {
        return AppRoute::PdfCraft { uri: uri_or_path.to_string() };
    }
    if lower_mime.contains("wordprocessingml") || lower_uri.ends_with(".docx") || lower_uri.ends_with(".doc") {
        return AppRoute::WordCraft { uri: uri_or_path.to_string() };
    }
    if lower_mime.contains("spreadsheetml") || lower_uri.ends_with(".xlsx") || lower_uri.ends_with(".csv") {
        return AppRoute::GridCraft { uri: uri_or_path.to_string() };
    }
    if lower_mime.contains("presentationml") || lower_uri.ends_with(".pptx") {
        return AppRoute::DeckCraft { uri: uri_or_path.to_string() };
    }
    if lower_mime.starts_with("video/")
        || lower_uri.ends_with(".mp4")
        || lower_uri.ends_with(".mkv")
        || lower_uri.ends_with(".webm")
    {
        return AppRoute::VideoPlayer { uri: uri_or_path.to_string() };
    }
    if lower_mime.starts_with("audio/")
        || lower_uri.ends_with(".mp3")
        || lower_uri.ends_with(".m4a")
        || lower_uri.ends_with(".flac")
        || lower_uri.ends_with(".opus")
    {
        return AppRoute::NowPlaying { track_id: uri_or_path.to_string() };
    }
    AppRoute::Docs
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn resolves_deep_links_and_manages_backstack() {
        assert_eq!(
            resolve_deep_link_route("content://doc/spec.pdf", "application/pdf"),
            AppRoute::PdfCraft { uri: "content://doc/spec.pdf".to_string() }
        );
        assert_eq!(
            resolve_deep_link_route("file:///movies/demo.mkv", "video/x-matroska"),
            AppRoute::VideoPlayer { uri: "file:///movies/demo.mkv".to_string() }
        );
        let mut nav = NavigationState::default();
        nav.push(AppRoute::Docs);
        nav.push(AppRoute::PdfCraft { uri: "a.pdf".into() });
        assert!(nav.pop());
        assert_eq!(nav.current(), &AppRoute::Docs);
    }
}
