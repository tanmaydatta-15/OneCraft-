package com.tanmaydatta.onecraft.ui.settings

import com.tanmaydatta.onecraft.ui.theme.AppIcons

/** A page of settings, reached from the list on the main Settings page. */
internal class SettingsCategory(
    val key: String,
    val title: String,
    val summary: String,
    val iconRes: androidx.compose.ui.graphics.vector.ImageVector,
    /** Subsections, each a heading and the titles of the settings under it, in order. */
    val groups: List<Pair<String, List<String>>>,
)

/**
 * Subsections that show only their first few settings until "See more" is
 * tapped, by heading. Search always shows every match.
 */
internal val FOLDED_GROUPS = mapOf(
    "Seek bar" to 2,
    "Between songs" to 3,
    "Pages" to 3,
    "Music videos" to 3,
    "On the player" to 3,
)

/** Subsections drawn as a card with no heading over it: the page's title already says what it is. */
internal val UNLABELLED_GROUPS = setOf("Updates")

/** Subsections whose settings sit side by side in one row instead of stacked. */
internal val SIDE_BY_SIDE_GROUPS = setOf("Developer")

/** Settings shown as a row on the main Settings page instead of on their category's page; search still finds them. */
internal val MAIN_PAGE_ONLY = setOf("Audio sources")

/** A short line under a subsection's card, saying what it's for. */
internal val GROUP_NOTES = mapOf(
    "OneCraft" to "100% offline-first media, PDF, and browser toolkit with zero accounts and zero telemetry.",
)

internal val SETTINGS_CATEGORIES = listOf(
    SettingsCategory(
        "onecraft", "OneCraft suite & tools", "PDF Studio, Browser, yt-dlp, App Lock, Codec Radar and Auto-Update", AppIcons.Tune,
        listOf(
            "Productivity & web" to listOf("PDF Studio", "Browser & Search Engine", "yt-dlp Pro Engine", "Downloads manager"),
            "System & security" to listOf("App Lock", "Codec Radar", "Storage analytics", "Auto-Update & crash log", "About OneCraft"),
        ),
    ),
    SettingsCategory(
        "audio", "Sound and quality", "Audio quality, lossless, loudness, effects and bit-perfect output", AppIcons.GraphicEq,
        listOf(
            "Streaming quality" to listOf("On Wi-Fi", "On mobile data"),
            "Lossless" to listOf("Lossless streaming", "Audio sources", "Unmetered networks only", "Not on the phone's speaker"),
            "Loudness" to listOf("Loudness normalization", "Volume level", "Normalize on the phone speaker"),
            "Effects" to listOf("Equalizer", "Clarity", "Spatial audio", "System audio effects"),
            "Output and bit-perfect" to listOf("Bit-perfect output", "Output precision", "Prefer USB DAC"),
        ),
    ),
    SettingsCategory(
        "playback", "Playback", "Automix and crossfade, loading ahead, autoplay, headphones and music videos", AppIcons.PlayCircle,
        listOf(
            "Between songs" to listOf("Automix", "Automix performance", "Automix length", "Tempo match", "Always mix", "Crossfade", "Keep albums gapless", "Fade on pause and skip", "Fade length", "Skip silence"),
            "Loading ahead" to listOf("Data saver", "Preload upcoming songs", "Preload whole lossless songs", "Boost preloading on Wi-Fi"),
            "Autoplay and suggestions" to listOf("Autoplay", "Recommendations", "Smart shuffle", "Songs, not music videos", "Don't repeat songs in current session"),
            "Headphones and background" to listOf("Resume when headphones connect", "Resume after other apps", "Pause at zero volume", "Background playback", "Stop music on close from recents"),
            "Music videos" to listOf("Video mode", "Grow video while playing", "Video takes the screen", "Lyrics line stays", "Video quality on Wi-Fi", "Video quality on mobile data", "SponsorBlock", "SponsorBlock categories"),
            "What's this song?" to listOf("Listen over other apps"),
        ),
    ),
    SettingsCategory(
        "lyrics", "Lyrics", "Sync, animation, size and sources", AppIcons.Lyrics,
        listOf(
            "Display" to listOf("Synced lyrics", "Lyrics text size", "Lyrics alignment"),
            "Effects" to listOf("Lyrics animation", "Glow on the sung line", "Blur unfocused lyrics"),
            "Lyrics page" to listOf("Lyrics take the screen", "Keep the screen on for lyrics", "Hide the navigation bar on the lyrics page", "Hide the status bar on the lyrics page"),
            "Outside the app" to listOf("Lyrics on widgets", "Floating lyrics"),
            "Sources" to listOf("Lyrics sources"),
        ),
    ),
    SettingsCategory(
        "look", "Appearance", "Theme, colour, page layout, glass, language and icon", AppIcons.Palette,
        listOf(
            "Theme" to listOf("Theme", "Material look", "Pure black", "Fonts & readability"),
            "Colour" to listOf("Color from artwork", "Material You", "Accent color", "Palette style", "Mini player takes the cover's colour"),
            "Pages" to listOf(
                "Page layout", "Page buttons", "Full-screen playlist covers", "Playlist page background", "Liked Music cover",
                "Artist pages take the photo's colour", "Artist page shade", "Artist signatures", "Choice menus",
            ),
            "Glass" to listOf("Glass style", "Lighter Liquid Glass", "Frosted top edge", "Solid system bars", "Reduce dynamic blur", "Sheet style"),
            "Language and icon" to listOf("App language", "App icon"),
        ),
    ),
    SettingsCategory(
        "player", "Player", "Layout, background, cover art, Canvas, seek bar and what it shows", AppIcons.Album,
        listOf(
            "Layout" to listOf("Player layout", "Player background", "Player buttons", "Player beside the page"),
            "Cover art" to listOf("Full-screen cover art", "Match background to cover", "Cover corners", "Glow under the cover", "Song change", "Album covers"),
            "Animated covers and Canvas" to listOf("Animated covers", "Moving cover art", "Animated covers on Wi-Fi only", "Moving covers on Home"),
            "Seek bar" to listOf("Wavy seek bar", "Seek bar waveform", "Lyric preview while seeking", "Seek bar thickness", "Seek bar handle", "Seek bar colour", "Seek bar time", "Song part marks"),
            "On the player" to listOf("Lyrics preview", "Audio quality label", "Audio details page", "Skip to chorus", "Like button colour", "Double-tap to skip 10 seconds", "Show stats for nerds"),
            "Hide from the player" to listOf("Hide volume bar", "Hide device volume bar", "Hide song status", "Hide output device"),
        ),
    ),
    SettingsCategory(
        "motion", "Motion and feel", "Animations, haptics, smoothness and battery", AppIcons.Animation,
        listOf(
            "Dock" to listOf("Dock animation", "Dock lens", "Dock slides away"),
            "Pages and player" to listOf("Opening animation", "Page transitions", "Liquid song start"),
            "Feel" to listOf("Haptic feedback", "Show tips", "Show tips again"),
            "Smoothness" to listOf("Performance profile", "High performance mode", "Lite mode", "Reduce animation", "Lite three-dot menu"),
        ),
    ),
    SettingsCategory(
        "library", "Home and Library", "Tabs, Home, Library, new releases and what's hidden", AppIcons.LibraryMusic,
        listOf(
            "Home and tabs" to listOf("Speed dial", "Streaks on Home", "Daylist on Home", "Wide-screen layout"),
            "Library" to listOf("Playlists in Library", "Import a playlist", "Swipe songs to queue them"),
            "New releases" to listOf("New-release alerts", "Followed artists"),
            "What's hidden" to listOf("Hide explicit content", "Hidden songs and artists"),
        ),
    ),
    SettingsCategory(
        "data", "Downloads and storage", "Download quality, offline songs, music on this phone, space used and backups", AppIcons.Storage,
        listOf(
            "Downloads" to listOf(
                "Downloaded songs", "Download quality", "Download on Wi-Fi only", "Stream downloaded songs",
                "Prefer the download when it's as good", "Export compatible downloads",
            ),
            "Smart downloads" to listOf("Smart downloads", "Keep today's mixes offline", "Smart download limit", "Smart download battery"),
            "Music on this phone" to listOf("Local music folder", "Filter non-music audio"),
            "Space used" to listOf("Song cache limit", "Clear song cache", "Cache playlists", "Clear playlist cache", "Clear image cache", "Delete downloaded updates"),
            "Backup" to listOf("Export data", "Import data"),
        ),
    ),
    SettingsCategory(
        "history", "Listening history", "Replay, Wrapped and clearing what you've played", AppIcons.History,
        listOf(
            "Your year" to listOf("Replay", "Wrapped"),
            "Clear" to listOf("Clear listening history"),
        ),
    ),
    SettingsCategory(
        "updates", "Updates", "What's new and checking for new versions", AppIcons.Update,
        listOf(
            "Updates" to listOf("What's new", "Check for updates", "Check for updates automatically"),
        ),
    ),
    SettingsCategory(
        "about", "About", "Developer, source code, credits and help", AppIcons.Info,
        listOf(
            "Developer" to listOf("Tanmay Datta"),
            "Project" to listOf("Source code", "Star on GitHub", "Support OneCraft", "Open-source credits"),
            "Help" to listOf("Show the welcome again", "Export diagnostics"),
        ),
    ),
)

/** How the main Settings page groups its pages. */
internal val SETTINGS_HOME = listOf(
    "OneCraft" to listOf("onecraft"),
    "Listening" to listOf("audio", "playback", "lyrics"),
    "Look and feel" to listOf("look", "player", "motion"),
    "Your music" to listOf("library", "data", "history"),
    "App" to listOf("updates", "about"),
)

/** For a setting no category names: the page its old section belongs on. */
internal val SECTION_HOME = mapOf(
    "OneCraft suite & tools" to "onecraft",
    "Audio quality" to "audio",
    "Playback" to "playback",
    "Appearance" to "look",
    "Lyrics" to "lyrics",
    "New releases" to "library",
    "Content" to "library",
    "Downloads" to "data",
    "Local music" to "data",
    "Storage" to "data",
    "Your data" to "data",
    "Import" to "library",
    "Miscellaneous" to "player",
    "Advanced" to "about",
)
