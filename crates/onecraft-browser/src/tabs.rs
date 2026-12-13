//! Multi-tab, incognito session, tab-group, and bookmark state machine for the Chrome-style browser.

use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct BrowserTabState {
    pub id: String,
    pub url: String,
    pub title: String,
    pub incognito: bool,
    pub desktop_mode: bool,
    pub group_name: Option<String>,
    pub last_visited_ms: i64,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct BookmarkEntry {
    pub id: String,
    pub title: String,
    pub url: String,
    pub folder: String,
    pub created_at_ms: i64,
}

#[derive(Debug, Clone, Default, Serialize, Deserialize, PartialEq, Eq)]
pub struct BrowserSessionState {
    pub tabs: Vec<BrowserTabState>,
    pub active_tab_id: Option<String>,
    pub bookmarks: Vec<BookmarkEntry>,
    pub adblock_enabled: bool,
    pub search_engine: String,
}

impl BrowserSessionState {
    pub fn open_tab(&mut self, id: impl Into<String>, url: impl Into<String>, incognito: bool, now_ms: i64) {
        let tab_id = id.into();
        let tab_url = url.into();
        self.tabs.push(BrowserTabState {
            id: tab_id.clone(),
            url: tab_url.clone(),
            title: tab_url,
            incognito,
            desktop_mode: false,
            group_name: None,
            last_visited_ms: now_ms,
        });
        self.active_tab_id = Some(tab_id);
    }

    pub fn close_tab(&mut self, id: &str) {
        self.tabs.retain(|t| t.id != id);
        if self.active_tab_id.as_deref() == Some(id) {
            self.active_tab_id = self.tabs.last().map(|t| t.id.clone());
        }
    }

    pub fn close_all_incognito(&mut self) {
        self.tabs.retain(|t| !t.incognito);
        if let Some(active) = &self.active_tab_id {
            if !self.tabs.iter().any(|t| &t.id == active) {
                self.active_tab_id = self.tabs.last().map(|t| t.id.clone());
            }
        }
    }

    pub fn toggle_bookmark(&mut self, title: &str, url: &str, folder: &str, now_ms: i64) -> bool {
        if let Some(pos) = self.bookmarks.iter().position(|b| b.url.eq_ignore_ascii_case(url)) {
            self.bookmarks.remove(pos);
            false
        } else {
            self.bookmarks.push(BookmarkEntry {
                id: format!("bm_{now_ms}"),
                title: title.trim().to_string(),
                url: url.trim().to_string(),
                folder: if folder.trim().is_empty() { "General".to_string() } else { folder.trim().to_string() },
                created_at_ms: now_ms,
            });
            true
        }
    }
}
