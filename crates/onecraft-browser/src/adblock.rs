//! 100% offline ad, tracker, telemetry, and cryptominer hostname/URL filter.

use crate::omnibox::extract_host;

const TRACKER_SUFFIXES: &[&str] = &[
    "doubleclick.net",
    "googlesyndication.com",
    "googleadservices.com",
    "google-analytics.com",
    "googletagmanager.com",
    "googletagservices.com",
    "adservice.google.com",
    "pagead2.googlesyndication.com",
    "facebook.net",
    "connect.facebook.net",
    "pixel.facebook.com",
    "ads-twitter.com",
    "analytics.twitter.com",
    "scorecardresearch.com",
    "quantserve.com",
    "taboola.com",
    "outbrain.com",
    "adnxs.com",
    "criteo.com",
    "criteo.net",
    "amazon-adsystem.com",
    "hotjar.com",
    "mixpanel.com",
    "segment.io",
    "segment.com",
    "amplitude.com",
    "appsflyer.com",
    "adjust.com",
    "branch.io",
    "moatads.com",
    "rubiconproject.com",
    "pubmatic.com",
    "openx.net",
    "casalemedia.com",
    "adsrvr.org",
    "demdex.net",
    "omtrdc.net",
    "coinhive.com",
];

const BLOCKED_PATH_SEGMENTS: &[&str] = &[
    "/pagead/",
    "/ads/js/",
    "/adserver/",
    "/pixel.gif",
    "/telemetry/collect",
    "/analytics.js",
    "/gtag/js",
];

/// Check if a hostname matches the built-in offline ad/tracker blocklist.
pub fn is_blocked_tracker_host(host: &str) -> bool {
    let cleaned = extract_host(host);
    if cleaned.is_empty() {
        return false;
    }
    TRACKER_SUFFIXES
        .iter()
        .any(|suffix| cleaned == *suffix || cleaned.ends_with(&format!(".{suffix}")))
}

/// Check both host and path segments against the offline ad/tracker blocklist.
pub fn is_blocked_tracker_url(url: &str) -> bool {
    if is_blocked_tracker_host(url) {
        return true;
    }
    let lower = url.to_ascii_lowercase();
    BLOCKED_PATH_SEGMENTS.iter().any(|seg| lower.contains(seg))
}
