/*
 * OneCraft — Chrome-Style In-App Browser & Video Downloader Screen
 * Copyright (C) 2025-2026 Tanmay Datta
 * Full Chrome Material You browser (configurable Top/Bottom Omnibox, Page Info sheet,
 * New Tab Page with 5-column shortcuts, 2-column Tab Switcher Grid, Chrome overflow menu,
 * Find in page, Desktop site, Reading mode, Zoom) combined with automatic media stream sniffing,
 * floating coral-red (#F24E42) download button, 4-step walkthrough guide, and inline format/rename sheet.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.tanmaydatta.onecraft.data.model.DownloadFormatPreset
import com.tanmaydatta.onecraft.nativecore.OneCraftCoreBridge
import com.tanmaydatta.onecraft.ui.sheets.BrowserDownloadWalkthroughDialog
import com.tanmaydatta.onecraft.ui.sheets.InlineBrowserDownloadSheet
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val BrowserCoral = Color(0xFFF24E42)
private const val NEW_TAB_URL = "onecraft://newtab"

data class DetectedBrowserMedia(
    val url: String,
    val title: String,
    val thumbnailUrl: String? = null,
    val badge: String = "Stream Detected"
)

private data class BrowserTabState(
    val id: String,
    val title: String,
    val url: String,
    val isIncognito: Boolean = false,
    val groupName: String? = null
)

private data class ShortcutSite(
    val label: String,
    val shortBadge: String,
    val url: String,
    val tint: Color
)

private val NEW_TAB_SHORTCUTS = listOf(
    ShortcutSite("YouTube", "YT", "https://m.youtube.com", Color(0xFFFF0033)),
    ShortcutSite("Vimeo", "VM", "https://vimeo.com", Color(0xFF1AB7EA)),
    ShortcutSite("Dailymotion", "DM", "https://www.dailymotion.com", Color(0xFF0066DC)),
    ShortcutSite("Wikipedia", "W", "https://en.m.wikipedia.org", Color(0xFF334155)),
    ShortcutSite("Archive", "AR", "https://archive.org", Color(0xFF0F766E)),
    ShortcutSite("GitHub", "GH", "https://github.com", Color(0xFF1F2937)),
    ShortcutSite("SoundCloud", "SC", "https://m.soundcloud.com", Color(0xFFFF5500)),
    ShortcutSite("Twitch", "TW", "https://m.twitch.tv", Color(0xFF9146FF)),
    ShortcutSite("Reddit", "RD", "https://www.reddit.com", Color(0xFFFF4500)),
    ShortcutSite("DuckDuckGo", "DDG", "https://duckduckgo.com", Color(0xFFDE5833))
)

internal object BrowserUrlHelper {
    private val MEDIA_URL_REGEX = Regex(
        """(\.(mp4|m3u8|mpd|webm|m4a|mp3)(\?|$))|(youtube\.com/(watch\?v=|shorts/))|(youtu\.be/)|(vimeo\.com/\d+)|(dailymotion\.com/video/)|(instagram\.com/(reel|p)/)|(tiktok\.com/.+/video/)""",
        RegexOption.IGNORE_CASE
    )

    fun normalizeAddressInput(raw: String, searchEngine: String = "Google"): String =
        OneCraftCoreBridge.normalizeBrowserUrl(raw, searchEngine) {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) "https://m.youtube.com"
            else when {
                trimmed.startsWith("http://", ignoreCase = true) ||
                    trimmed.startsWith("https://", ignoreCase = true) -> trimmed
                trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
                else -> {
                    val q = URLEncoder.encode(trimmed, "UTF-8")
                    when (searchEngine.lowercase()) {
                        "duckduckgo" -> "https://duckduckgo.com/?q=$q"
                        "bing" -> "https://www.bing.com/search?q=$q"
                        "brave" -> "https://search.brave.com/search?q=$q"
                        else -> "https://www.google.com/search?q=$q"
                    }
                }
            }
        }

    fun isDetectableMediaUrl(url: String): Boolean =
        OneCraftCoreBridge.isDetectableMediaUrl(url) {
            if (url.isBlank()) false
            else MEDIA_URL_REGEX.containsMatchIn(url)
        }
}

private const val MEDIA_SNIFFER_JS = """
(function() {
  try {
    var pageUrl = window.location.href || '';
    var isVideoPage = /(youtube\.com\/(watch\?v=|shorts\/))|(youtu\.be\/)|(vimeo\.com\/\d+)|(dailymotion\.com\/video\/)|(instagram\.com\/(reel|p)\/)|(tiktok\.com\/.+\/video\/)/i.test(pageUrl);
    var vids = document.querySelectorAll('video, source');
    var bestSrc = '';
    for (var i = 0; i < vids.length; i++) {
      var s = vids[i].currentSrc || vids[i].src || '';
      if (s && s.indexOf('http') === 0 && /\.(mp4|m3u8|mpd|webm|m4a|mp3)(\?|$)/i.test(s)) {
        bestSrc = s;
        break;
      }
    }
    var target = bestSrc || (isVideoPage ? pageUrl : '');
    if (target && window.OneCraftSniffer) {
      var title = document.title || '';
      var ogImg = '';
      var meta = document.querySelector('meta[property="og:image"]');
      if (meta) ogImg = meta.getAttribute('content') || '';
      window.OneCraftSniffer.onMediaDetected(target, title, ogImg);
    }
  } catch (e) {}
})();
"""

private const val READING_MODE_JS = """
(function() {
  try {
    document.body.style.maxWidth = '680px';
    document.body.style.margin = '0 auto';
    document.body.style.padding = '16px';
    document.body.style.lineHeight = '1.65';
    document.body.style.fontSize = '18px';
    var clutter = document.querySelectorAll('nav, footer, aside, [role="banner"], .ad, .ads');
    clutter.forEach(function(el){ el.style.display = 'none'; });
  } catch (e) {}
})();
"""

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserDownloaderScreen(
    initialUrl: String = "https://m.youtube.com",
    showGuideOnFirstOpen: Boolean = false,
    addressBarAtBottom: Boolean = false,
    searchEngineName: String = "Google",
    onGuideDismissed: () -> Unit = {},
    onOpenDownloads: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    onStartDownload: (url: String, customTitle: String?, preset: DownloadFormatPreset, customCommandFlags: String) -> Unit,
    onOpenAdvancedFormats: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val tabs = remember {
        mutableStateListOf(
            BrowserTabState(
                id = "tab_1",
                title = "Home",
                url = initialUrl.ifBlank { NEW_TAB_URL },
                isIncognito = false,
                groupName = "Media"
            )
        )
    }
    var activeTabIndex by remember { mutableIntStateOf(0) }
    val activeTab = tabs.getOrNull(activeTabIndex) ?: tabs.first()

    var addressInput by remember(activeTab.id) {
        mutableStateOf(if (activeTab.url == NEW_TAB_URL) "" else activeTab.url)
    }
    var currentUrl by remember(activeTab.id) { mutableStateOf(activeTab.url) }
    var pageTitle by remember(activeTab.id) { mutableStateOf(activeTab.title) }
    var loadProgress by remember { mutableIntStateOf(100) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var detectedMedia by remember { mutableStateOf<DetectedBrowserMedia?>(null) }

    // Chrome UI controls
    var bottomOmnibox by remember(addressBarAtBottom) { mutableStateOf(addressBarAtBottom) }
    var desktopMode by remember { mutableStateOf(false) }
    var readingMode by remember { mutableStateOf(false) }
    var zoomPercent by remember { mutableIntStateOf(100) }
    var showTabSwitcher by remember { mutableStateOf(false) }
    var tabSwitcherSegment by remember { mutableIntStateOf(0) } // 0 = Tabs, 1 = Tab Groups
    var tabSearchQuery by remember { mutableStateOf("") }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showPageInfoSheet by remember { mutableStateOf(false) }
    var showFindInPage by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var showBookmarksSheet by remember { mutableStateOf(false) }
    var showWalkthrough by remember { mutableStateOf(showGuideOnFirstOpen) }
    var showInlineDownloadSheet by remember { mutableStateOf(false) }
    var statusNotice by remember { mutableStateOf<String?>(null) }
    val bookmarks = remember {
        mutableStateListOf(
            "YouTube" to "https://m.youtube.com",
            "Wikipedia" to "https://en.m.wikipedia.org",
            "Internet Archive" to "https://archive.org"
        )
    }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val isNewTabPage = currentUrl == NEW_TAB_URL || currentUrl.isBlank()
    val isBookmarked = bookmarks.any { it.second.equals(currentUrl, ignoreCase = true) }

    fun updateActiveTab(newUrl: String, newTitle: String = pageTitle) {
        if (activeTabIndex in tabs.indices) {
            tabs[activeTabIndex] = tabs[activeTabIndex].copy(url = newUrl, title = newTitle)
        }
    }

    fun navigateTo(raw: String) {
        val target = if (raw == NEW_TAB_URL) NEW_TAB_URL else BrowserUrlHelper.normalizeAddressInput(raw, searchEngineName)
        currentUrl = target
        addressInput = if (target == NEW_TAB_URL) "" else target
        updateActiveTab(target, if (target == NEW_TAB_URL) "New tab" else target.removePrefix("https://").substringBefore('/'))
        if (target != NEW_TAB_URL) {
            webViewRef?.loadUrl(target)
        }
        focusManager.clearFocus()
    }

    fun openNewTab(incognito: Boolean = false, url: String = NEW_TAB_URL) {
        val nextId = "tab_${System.currentTimeMillis()}"
        tabs.add(
            BrowserTabState(
                id = nextId,
                title = if (incognito) "Incognito" else "New tab",
                url = url,
                isIncognito = incognito,
                groupName = if (incognito) "Private" else "Media"
            )
        )
        activeTabIndex = tabs.lastIndex
        currentUrl = url
        addressInput = if (url == NEW_TAB_URL) "" else url
        pageTitle = if (incognito) "Incognito" else "New tab"
        showTabSwitcher = false
    }

    // WebView teardown is handled safely inside AndroidView(onRelease = ...) so exit animations
    // and tab switcher toggles never destroy a WebView that is still attached or mid-draw.

    BackHandler {
        when {
            showTabSwitcher -> showTabSwitcher = false
            showFindInPage -> {
                showFindInPage = false
                webViewRef?.clearMatches()
            }
            !isNewTabPage && webViewRef?.canGoBack() == true -> webViewRef?.goBack()
            else -> onBack()
        }
    }

    // Chrome Tab Switcher 2-Column Grid Screen
    if (showTabSwitcher) {
        val filteredTabs = tabs.filter { tab ->
            tabSearchQuery.isBlank() ||
                tab.title.contains(tabSearchQuery, true) ||
                tab.url.contains(tabSearchQuery, true)
        }
        Surface(
            modifier = modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("browser_tab_switcher"),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { openNewTab(incognito = false) },
                        modifier = Modifier.testTag("browser_new_tab_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "New tab")
                    }
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        FilterChip(
                            selected = tabSwitcherSegment == 0,
                            onClick = { tabSwitcherSegment = 0 },
                            label = { Text("Tabs (${tabs.size})") }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        FilterChip(
                            selected = tabSwitcherSegment == 1,
                            onClick = { tabSwitcherSegment = 1 },
                            label = { Text("Tab Groups") }
                        )
                    }
                    IconButton(onClick = { showTabSwitcher = false }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close tab switcher")
                    }
                }

                OutlinedTextField(
                    value = tabSearchQuery,
                    onValueChange = { tabSearchQuery = it },
                    placeholder = { Text("Search your tabs") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredTabs, key = { it.id }) { tab ->
                        val idx = tabs.indexOfFirst { it.id == tab.id }
                        val isSelected = idx == activeTabIndex
                        Surface(
                            onClick = {
                                if (idx >= 0) {
                                    activeTabIndex = idx
                                    currentUrl = tab.url
                                    addressInput = if (tab.url == NEW_TAB_URL) "" else tab.url
                                    pageTitle = tab.title
                                    if (tab.url != NEW_TAB_URL) webViewRef?.loadUrl(tab.url)
                                }
                                showTabSwitcher = false
                            },
                            shape = RoundedCornerShape(18.dp),
                            color = if (tab.isIncognito) Color(0xFF1F242D) else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.height(162.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (tab.isIncognito) Icons.Rounded.VisibilityOff else Icons.Rounded.Public,
                                        contentDescription = null,
                                        tint = if (tab.isIncognito) Color.White else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = tab.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (tab.isIncognito) Color.White else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            if (tabs.size > 1 && idx >= 0) {
                                                tabs.removeAt(idx)
                                                activeTabIndex = activeTabIndex.coerceAtMost(tabs.lastIndex)
                                                currentUrl = tabs[activeTabIndex].url
                                            }
                                        },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Close tab",
                                            tint = if (tab.isIncognito) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (tab.isIncognito) Color(0xFF111418) else MaterialTheme.colorScheme.surface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(8.dp)
                                    ) {
                                        Text(
                                            text = if (tab.url == NEW_TAB_URL) {
                                                "New Tab Page"
                                            } else {
                                                runCatching { Uri.parse(tab.url).host }.getOrNull() ?: tab.url
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (tab.isIncognito) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                        if (tabSwitcherSegment == 1 && tab.groupName != null) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                                                Text(
                                                    text = tab.groupName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return
    }

    // Reusable Chrome Material You Omnibox Bar (can sit at Top or Bottom)
    val omniboxBar: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (activeTab.isIncognito) Color(0xFF1B1E24) else MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = { navigateTo(NEW_TAB_URL) },
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("browser_home_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = "New tab page",
                        tint = if (activeTab.isIncognito) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(21.dp)
                    )
                }

                // Pill URL Omnibox with Lock/Info button
                Surface(
                    shape = CircleShape,
                    color = if (activeTab.isIncognito) Color(0xFF2B303B) else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (currentUrl.startsWith("https://")) Icons.Rounded.Lock else Icons.Rounded.Info,
                            contentDescription = "Page info",
                            tint = if (currentUrl.startsWith("https://")) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(17.dp)
                                .clickable { showPageInfoSheet = true }
                                .testTag("browser_page_info_btn")
                        )
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (addressInput.isEmpty()) {
                                Text(
                                    text = "Search or type URL",
                                    fontSize = 13.sp,
                                    color = if (activeTab.isIncognito) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            BasicTextField(
                                value = addressInput,
                                onValueChange = { addressInput = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = if (activeTab.isIncognito) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 13.sp
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                keyboardActions = KeyboardActions(onGo = { navigateTo(addressInput) }),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("browser_address_input")
                            )
                        }
                        if (addressInput.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear address",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { addressInput = "" }
                            )
                        }
                    }
                }

                // Chrome Tab Counter Square [N]
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showTabSwitcher = true }
                        .testTag("browser_tab_counter_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .border(
                                width = 1.8.dp,
                                color = if (activeTab.isIncognito) Color.White else MaterialTheme.colorScheme.onSurface,
                                shape = RoundedCornerShape(6.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tabs.size.coerceAtMost(99).toString(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (activeTab.isIncognito) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Chrome ⋮ Overflow Menu
                Box {
                    IconButton(
                        onClick = { showOverflowMenu = true },
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("browser_overflow_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Browser menu",
                            tint = if (activeTab.isIncognito) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    val browserContext = androidx.compose.ui.platform.LocalContext.current
                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false },
                        shape = RoundedCornerShape(24.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.width(284.dp)
                    ) {
                        // Top 5-icon Chrome strip: ← → ☆ ↓ ↻
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            IconButton(
                                onClick = {
                                    showOverflowMenu = false
                                    if (webViewRef?.canGoBack() == true) webViewRef?.goBack()
                                },
                                enabled = canGoBack
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                            }
                            IconButton(
                                onClick = {
                                    showOverflowMenu = false
                                    if (webViewRef?.canGoForward() == true) webViewRef?.goForward()
                                },
                                enabled = canGoForward
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Forward")
                            }
                            IconButton(
                                onClick = {
                                    showOverflowMenu = false
                                    if (!isNewTabPage) {
                                        if (isBookmarked) bookmarks.removeAll { it.second.equals(currentUrl, true) }
                                        else bookmarks.add(0, (pageTitle.ifBlank { currentUrl }) to currentUrl)
                                        statusNotice = if (isBookmarked) "Bookmark removed" else "Bookmarked"
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                    contentDescription = "Bookmark",
                                    tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(
                                onClick = {
                                    showOverflowMenu = false
                                    onOpenDownloads()
                                }
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = "Downloads")
                            }
                            IconButton(
                                onClick = {
                                    showOverflowMenu = false
                                    webViewRef?.reload()
                                }
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Reload")
                            }
                        }
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("New tab") },
                            leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                            onClick = { showOverflowMenu = false; openNewTab(incognito = false) }
                        )
                        DropdownMenuItem(
                            text = { Text("New Incognito tab") },
                            leadingIcon = { Icon(Icons.Rounded.VisibilityOff, contentDescription = null) },
                            onClick = { showOverflowMenu = false; openNewTab(incognito = true) }
                        )
                        DropdownMenuItem(
                            text = { Text("Add tab to new group") },
                            leadingIcon = { Icon(Icons.Rounded.Tab, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                if (activeTabIndex in tabs.indices) {
                                    tabs[activeTabIndex] = tabs[activeTabIndex].copy(groupName = "Group ${tabs.size}")
                                }
                                statusNotice = "Tab added to new group"
                            }
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("History") },
                            leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null) },
                            onClick = { showOverflowMenu = false; onOpenHistory() }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete browsing data") },
                            leadingIcon = { Icon(Icons.Rounded.DeleteSweep, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                runCatching {
                                    CookieManager.getInstance().removeAllCookies(null)
                                    webViewRef?.clearCache(true)
                                    webViewRef?.clearHistory()
                                }
                                statusNotice = "Cleared cookies, cache & browser history"
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Site controls") },
                            leadingIcon = { Icon(Icons.Rounded.Tune, contentDescription = null) },
                            onClick = { showOverflowMenu = false; showPageInfoSheet = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Downloads") },
                            leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                            onClick = { showOverflowMenu = false; onOpenDownloads() }
                        )
                        DropdownMenuItem(
                            text = { Text("Bookmarks") },
                            leadingIcon = { Icon(Icons.Rounded.Bookmark, contentDescription = null) },
                            onClick = { showOverflowMenu = false; showBookmarksSheet = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Recent tabs") },
                            leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null) },
                            onClick = { showOverflowMenu = false; showTabSwitcher = true }
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Zoom") },
                            leadingIcon = { Icon(Icons.Rounded.ZoomIn, contentDescription = null) },
                            trailingIcon = { Text("$zoomPercent%", style = MaterialTheme.typography.labelMedium) },
                            onClick = {
                                zoomPercent = when (zoomPercent) {
                                    100 -> 120
                                    120 -> 140
                                    140 -> 85
                                    else -> 100
                                }
                                webViewRef?.settings?.textZoom = zoomPercent
                                statusNotice = "Page zoom: $zoomPercent%"
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Share...") },
                            leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                if (!isNewTabPage) {
                                    runCatching {
                                        val share = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(android.content.Intent.EXTRA_SUBJECT, pageTitle)
                                            putExtra(android.content.Intent.EXTRA_TEXT, currentUrl)
                                        }
                                        browserContext.startActivity(android.content.Intent.createChooser(share, "Share link"))
                                    }
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Find in page") },
                            leadingIcon = { Icon(Icons.Rounded.FindInPage, contentDescription = null) },
                            onClick = { showOverflowMenu = false; showFindInPage = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Translate...") },
                            leadingIcon = { Icon(Icons.Rounded.Translate, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                if (!isNewTabPage) {
                                    val encoded = URLEncoder.encode(currentUrl, "UTF-8")
                                    navigateTo("https://translate.google.com/translate?sl=auto&tl=en&u=$encoded")
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (readingMode) "Exit reading mode" else "Reading mode") },
                            leadingIcon = { Icon(Icons.Rounded.MenuBook, contentDescription = null) },
                            onClick = {
                                readingMode = !readingMode
                                showOverflowMenu = false
                                if (readingMode) webViewRef?.evaluateJavascript(READING_MODE_JS, null)
                                else webViewRef?.reload()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Desktop site") },
                            leadingIcon = { Icon(Icons.Rounded.DesktopWindows, contentDescription = null) },
                            trailingIcon = {
                                Checkbox(checked = desktopMode, onCheckedChange = null)
                            },
                            onClick = {
                                desktopMode = !desktopMode
                                showOverflowMenu = false
                                webViewRef?.let { wv ->
                                    wv.settings.userAgentString = if (desktopMode) {
                                        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36"
                                    } else null
                                    wv.settings.useWideViewPort = desktopMode
                                    wv.settings.loadWithOverviewMode = desktopMode
                                    wv.reload()
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (bottomOmnibox) "Move address bar to Top" else "Move address bar to Bottom") },
                            leadingIcon = { Icon(Icons.Rounded.SwapVert, contentDescription = null) },
                            onClick = {
                                bottomOmnibox = !bottomOmnibox
                                showOverflowMenu = false
                            }
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Download guide") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null) },
                            onClick = { showOverflowMenu = false; showWalkthrough = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Settings") },
                            leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                            onClick = { showOverflowMenu = false; onOpenSettings() }
                        )
                        DropdownMenuItem(
                            text = { Text("Help and feedback") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null) },
                            onClick = { showOverflowMenu = false; showWalkthrough = true }
                        )
                    }
                }
            }

            if (loadProgress in 1..99 && !isNewTabPage) {
                LinearProgressIndicator(
                    progress = { loadProgress / 100f },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("browser_downloader_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (!bottomOmnibox) {
                omniboxBar()
            }

            // Find-in-page inline bar
            AnimatedVisibility(visible = showFindInPage) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BasicTextField(
                        value = findQuery,
                        onValueChange = {
                            findQuery = it
                            webViewRef?.findAllAsync(it)
                        },
                        singleLine = true,
                        textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp),
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { webViewRef?.findNext(false) }) { Text("Prev") }
                    TextButton(onClick = { webViewRef?.findNext(true) }) { Text("Next") }
                    IconButton(onClick = {
                        showFindInPage = false
                        findQuery = ""
                        webViewRef?.clearMatches()
                    }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close find")
                    }
                }
            }

            // Stream detected inline banner
            AnimatedVisibility(visible = detectedMedia != null && !isNewTabPage) {
                val stream = detectedMedia
                if (stream != null) {
                    Surface(
                        color = Color(0xFFFFF1F0),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showInlineDownloadSheet = true }
                            .testTag("browser_detected_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayCircle,
                                contentDescription = null,
                                tint = BrowserCoral,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${stream.badge} • Tap to download",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BrowserCoral
                                )
                                Text(
                                    text = stream.title.ifBlank { stream.url },
                                    fontSize = 11.sp,
                                    color = Color(0xFF475569),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = BrowserCoral
                            ) {
                                Text(
                                    text = "Save",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Status notice toast bar
            statusNotice?.let { msg ->
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { statusNotice = null }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Dismiss", modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            // Main Area: Chrome New Tab Page OR Live WebView
            if (isNewTabPage) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    item(key = "ntp_logo") {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (activeTab.isIncognito) "OneCraft Incognito" else "OneCraft Browser",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Private offline-first browsing with built-in media sniffer ($searchEngineName)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    item(key = "ntp_pills") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                onClick = { openNewTab(incognito = !activeTab.isIncognito) },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Rounded.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Incognito", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Surface(
                                onClick = { showWalkthrough = true },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Video Sniffer", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                    item(key = "ntp_shortcuts") {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            NEW_TAB_SHORTCUTS.chunked(5).forEach { rowSites ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    rowSites.forEach { site ->
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { navigateTo(site.url) }
                                                .padding(vertical = 6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(46.dp)
                                                    .clip(CircleShape)
                                                    .background(site.tint.copy(alpha = 0.14f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = site.shortBadge,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = site.tint
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = site.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                AndroidView(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            tag = false // released flag stored in tag
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = false
                            settings.builtInZoomControls = true
                            settings.displayZoomControls = false
                            settings.textZoom = zoomPercent

                            val wv = this
                            addJavascriptInterface(
                                object {
                                    @JavascriptInterface
                                    fun onMediaDetected(url: String, title: String, thumb: String) {
                                        if (url.isNotBlank() && BrowserUrlHelper.isDetectableMediaUrl(url)) {
                                            runCatching {
                                                wv.post {
                                                    if (wv.tag == true || !wv.isAttachedToWindow) return@post
                                                    detectedMedia = DetectedBrowserMedia(
                                                        url = url,
                                                        title = com.tanmaydatta.onecraft.metadata.TextEncodingSanitizer.fixMojibake(title.ifBlank { pageTitle }),
                                                        thumbnailUrl = thumb.takeIf { it.startsWith("http") },
                                                        badge = "Video Detected"
                                                    )
                                                }
                                            }
                                        }
                                    }
                                },
                                "OneCraftSniffer"
                            )

                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    if (view?.tag == true) return
                                    loadProgress = newProgress
                                }

                                override fun onReceivedTitle(view: WebView?, title: String?) {
                                    if (view?.tag == true) return
                                    if (!title.isNullOrBlank()) {
                                        pageTitle = com.tanmaydatta.onecraft.metadata.TextEncodingSanitizer.fixMojibake(title)
                                        updateActiveTab(currentUrl, pageTitle)
                                    }
                                }
                            }
                            webViewClient = object : WebViewClient() {
                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    if (view?.tag == true) return
                                    if (!url.isNullOrBlank()) {
                                        currentUrl = url
                                        addressInput = url
                                        updateActiveTab(url)
                                        if (BrowserUrlHelper.isDetectableMediaUrl(url)) {
                                            detectedMedia = DetectedBrowserMedia(
                                                url = url,
                                                title = pageTitle,
                                                badge = "Page Video Detected"
                                            )
                                        } else {
                                            detectedMedia = null
                                        }
                                    }
                                    canGoBack = view?.canGoBack() == true
                                    canGoForward = view?.canGoForward() == true
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    if (view?.tag == true) return
                                    canGoBack = view?.canGoBack() == true
                                    canGoForward = view?.canGoForward() == true
                                    if (view?.isAttachedToWindow == true) {
                                        runCatching { view.evaluateJavascript(MEDIA_SNIFFER_JS, null) }
                                        if (readingMode) runCatching { view.evaluateJavascript(READING_MODE_JS, null) }
                                    }
                                    if (!url.isNullOrBlank() && BrowserUrlHelper.isDetectableMediaUrl(url)) {
                                        detectedMedia = DetectedBrowserMedia(
                                            url = url,
                                            title = view?.title?.takeIf { it.isNotBlank() } ?: pageTitle,
                                            badge = "Stream Detected"
                                        )
                                    }
                                }

                                override fun shouldInterceptRequest(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): WebResourceResponse? {
                                    val reqUrl = request?.url?.toString().orEmpty()
                                    val isRealStream = reqUrl.contains(".mp4", true) ||
                                        reqUrl.contains(".m3u8", true) ||
                                        reqUrl.contains(".mpd", true) ||
                                        reqUrl.contains(".webm", true)
                                    if (isRealStream && !reqUrl.contains("googlevideo.com/initplayback", true)) {
                                        runCatching {
                                            view?.post {
                                                if (view.tag == true || !view.isAttachedToWindow) return@post
                                                val bestTarget = if (BrowserUrlHelper.isDetectableMediaUrl(currentUrl)) currentUrl else reqUrl
                                                detectedMedia = DetectedBrowserMedia(
                                                    url = bestTarget,
                                                    title = pageTitle,
                                                    badge = "Stream Sniffed"
                                                )
                                            }
                                        }
                                    }
                                    return super.shouldInterceptRequest(view, request)
                                }
                            }
                            runCatching { loadUrl(currentUrl) }
                            webViewRef = this
                        }
                    },
                    onRelease = { wv ->
                        wv.tag = true
                        if (webViewRef === wv) webViewRef = null
                        runCatching { wv.removeJavascriptInterface("OneCraftSniffer") }
                        runCatching { wv.stopLoading() }
                        runCatching { wv.onPause() }
                        runCatching { wv.loadUrl("about:blank") }
                        runCatching { (wv.parent as? android.view.ViewGroup)?.removeView(wv) }
                        runCatching { wv.destroy() }
                    }
                )
            }

            if (bottomOmnibox) {
                omniboxBar()
            }
        }

        // Bottom-Right Floating Coral-Red (#F24E42) Download Button lifted above YouTube bottom nav
        val hasStream = detectedMedia != null || BrowserUrlHelper.isDetectableMediaUrl(currentUrl)
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = if (bottomOmnibox) 144.dp else 76.dp)
        ) {
            FloatingActionButton(
                onClick = {
                    if (isNewTabPage && detectedMedia == null) {
                        android.widget.Toast.makeText(
                            context,
                            "Open or paste a video page first",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                        return@FloatingActionButton
                    }
                    if (detectedMedia == null) {
                        detectedMedia = DetectedBrowserMedia(
                            url = currentUrl,
                            title = pageTitle,
                            badge = "Current Page"
                        )
                    }
                    showInlineDownloadSheet = true
                },
                shape = CircleShape,
                containerColor = if (hasStream) BrowserCoral else Color(0xFF475569),
                contentColor = Color.White,
                modifier = Modifier
                    .size(58.dp)
                    .testTag("browser_floating_download_fab")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = "Download detected video",
                    modifier = Modifier.size(26.dp)
                )
            }
            if (hasStream) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF1A73E8),
                    border = BorderStroke(1.5.dp, Color.White),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("1", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }

    // Chrome Page Info Bottom Sheet (Lock / Info button)
    if (showPageInfoSheet) {
        val isHttps = currentUrl.startsWith("https://")
        val host = runCatching { Uri.parse(currentUrl).host }.getOrNull() ?: currentUrl
        val nowTime = remember { SimpleDateFormat("HH:mm, d MMM", Locale.getDefault()).format(Date()) }
        ModalBottomSheet(onDismissRequest = { showPageInfoSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(
                        imageVector = if (isHttps) Icons.Rounded.Lock else Icons.Rounded.Security,
                        contentDescription = null,
                        tint = if (isHttps) Color(0xFF16A34A) else BrowserCoral
                    )
                    Column {
                        Text(
                            text = if (isHttps) "Connection is secure" else "Local or non-HTTPS page",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = host,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                HorizontalDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            CookieManager.getInstance().removeAllCookies(null)
                            statusNotice = "Cleared cookies & site data for $host"
                            showPageInfoSheet = false
                        }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Cookies and site data", fontWeight = FontWeight.SemiBold)
                        Text("Tap to clear cookies and cached storage", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("Clear", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                Text("Permissions: JavaScript enabled • Media sniffer active", style = MaterialTheme.typography.bodySmall)
                Text("Last visited: Today at $nowTime", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("About this page: Rendered locally in OneCraft WebView with zero external tracking.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    if (showBookmarksSheet) {
        ModalBottomSheet(onDismissRequest = { showBookmarksSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Bookmarks", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                bookmarks.forEach { (title, url) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                showBookmarksSheet = false
                                navigateTo(url)
                            }
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }

    if (showWalkthrough) {
        BrowserDownloadWalkthroughDialog(
            onDismiss = {
                showWalkthrough = false
                onGuideDismissed()
            }
        )
    }

    if (showInlineDownloadSheet) {
        val target = detectedMedia ?: DetectedBrowserMedia(url = currentUrl, title = pageTitle)
        InlineBrowserDownloadSheet(
            detectedUrl = target.url,
            initialTitle = target.title,
            initialThumbnailUrl = target.thumbnailUrl,
            sourceBadge = target.badge,
            onStartDownload = onStartDownload,
            onOpenAdvancedFormats = onOpenAdvancedFormats,
            onDismiss = { showInlineDownloadSheet = false }
        )
    }
}
