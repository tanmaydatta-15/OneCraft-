/*
 * OneCraft — In-App Browser Video Downloader Screen
 * Copyright (C) 2025-2026 Tanmay Datta
 * Full-screen WebView browser with automatic stream detection, inline download banner,
 * bottom-right coral-red (#F24E42) download FAB, re-openable 4-step walkthrough guide ('?'),
 * and inline bottom format/rename/download sheet.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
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
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.tanmaydatta.onecraft.data.model.DownloadFormatPreset
import com.tanmaydatta.onecraft.nativecore.OneCraftCoreBridge
import com.tanmaydatta.onecraft.ui.sheets.BrowserDownloadWalkthroughDialog
import com.tanmaydatta.onecraft.ui.sheets.InlineBrowserDownloadSheet
import java.net.URLEncoder

private val BrowserCoral = Color(0xFFF24E42)
private val BrowserInk = Color(0xFF111111)
private val BrowserMuted = Color(0xFF64748B)

data class DetectedBrowserMedia(
    val url: String,
    val title: String,
    val thumbnailUrl: String? = null,
    val badge: String = "Stream Detected"
)

internal object BrowserUrlHelper {
    private val MEDIA_URL_REGEX = Regex(
        """(\.(mp4|m3u8|mpd|webm|m4a|mp3)(\?|$))|(youtube\.com/(watch\?v=|shorts/))|(youtu\.be/)|(vimeo\.com/\d+)|(dailymotion\.com/video/)|(instagram\.com/(reel|p)/)|(tiktok\.com/.+/video/)""",
        RegexOption.IGNORE_CASE
    )

    fun normalizeAddressInput(raw: String): String =
        OneCraftCoreBridge.normalizeBrowserUrl(raw) {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) "https://m.youtube.com"
            else when {
                trimmed.startsWith("http://", ignoreCase = true) ||
                    trimmed.startsWith("https://", ignoreCase = true) -> trimmed
                trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
                else -> "https://m.youtube.com/results?search_query=${URLEncoder.encode(trimmed, "UTF-8")}"
            }
        }

    fun isDetectableMediaUrl(url: String): Boolean =
        OneCraftCoreBridge.isDetectableMediaUrl(url) {
            if (url.isBlank()) false
            else MEDIA_URL_REGEX.containsMatchIn(url)
        }
}

private class OneCraftMediaJsBridge(
    private val onVideoDetected: (url: String, title: String, poster: String?) -> Unit
) {
    @JavascriptInterface
    fun onMediaPlayed(srcUrl: String?, pageTitle: String?, posterUrl: String?) {
        val clean = srcUrl?.trim().orEmpty()
        if (clean.isNotEmpty()) {
            onVideoDetected(clean, pageTitle?.trim().orEmpty(), posterUrl?.trim()?.takeIf { it.isNotBlank() })
        }
    }
}

private const val MEDIA_SNIFFER_JS = """
(function() {
  if (window.__oneCraftHooked) return;
  window.__oneCraftHooked = true;
  function notifyVideo(v) {
    try {
      var src = (v && (v.currentSrc || v.src)) || location.href;
      if (src.startsWith('blob:')) src = location.href;
      var poster = (v && v.poster) || '';
      if (window.OneCraftMediaBridge) {
        window.OneCraftMediaBridge.onMediaPlayed(src, document.title || '', poster);
      }
    } catch (e) {}
  }
  document.addEventListener('play', function(e) {
    if (e.target && (e.target.tagName === 'VIDEO' || e.target.tagName === 'AUDIO')) {
      notifyVideo(e.target);
    }
  }, true);
  setTimeout(function() {
    var vids = document.querySelectorAll('video');
    if (vids.length > 0) notifyVideo(vids[0]);
  }, 1400);
})();
"""

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserDownloaderScreen(
    initialUrl: String = "https://m.youtube.com",
    showGuideOnFirstOpen: Boolean = false,
    onGuideDismissed: () -> Unit = {},
    onStartDownload: (
        url: String,
        customTitle: String?,
        preset: DownloadFormatPreset,
        ytDlpFlags: String
    ) -> Unit,
    onOpenAdvancedFormats: (String) -> Unit,
    onBack: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    var addressInput by remember(initialUrl) {
        mutableStateOf(BrowserUrlHelper.normalizeAddressInput(initialUrl))
    }
    var currentUrl by remember(initialUrl) {
        mutableStateOf(BrowserUrlHelper.normalizeAddressInput(initialUrl))
    }
    var pageTitle by remember { mutableStateOf("OneCraft Browser") }
    var loadProgress by remember { mutableIntStateOf(0) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }

    var showWalkthrough by remember(showGuideOnFirstOpen) { mutableStateOf(showGuideOnFirstOpen) }
    var detectedMedia by remember { mutableStateOf<DetectedBrowserMedia?>(null) }
    var showInlineDownloadSheet by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val quickSites = remember {
        listOf(
            "YouTube" to "https://m.youtube.com",
            "Vimeo" to "https://vimeo.com",
            "Dailymotion" to "https://www.dailymotion.com",
            "Wikimedia" to "https://commons.wikimedia.org/wiki/Category:Videos",
            "DuckDuckGo" to "https://duckduckgo.com"
        )
    }

    BackHandler {
        val wv = webViewRef
        when {
            showWalkthrough -> {
                showWalkthrough = false
                onGuideDismissed()
            }
            showInlineDownloadSheet -> showInlineDownloadSheet = false
            wv != null && wv.canGoBack() -> wv.goBack()
            else -> onBack()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                webViewRef?.stopLoading()
                webViewRef?.destroy()
                webViewRef = null
            }
        }
    }

    fun navigateTo(raw: String) {
        val normalized = BrowserUrlHelper.normalizeAddressInput(raw)
        addressInput = normalized
        currentUrl = normalized
        focusManager.clearFocus()
        webViewRef?.loadUrl(normalized)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("browser_downloader_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Browser Address Bar + How-to-download '?' button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("browser_close_btn")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close browser", tint = BrowserInk)
                }

                // URL / Search Bar Pill
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFF3F4F6),
                    border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = BrowserMuted,
                            modifier = Modifier.size(17.dp)
                        )
                        BasicTextField(
                            value = addressInput,
                            onValueChange = { addressInput = it },
                            singleLine = true,
                            textStyle = TextStyle(color = BrowserInk, fontSize = 13.sp),
                            cursorBrush = SolidColor(BrowserCoral),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(onGo = { navigateTo(addressInput) }),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("browser_address_input")
                        )
                        IconButton(
                            onClick = { webViewRef?.reload() },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reload page", tint = BrowserMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                IconButton(
                    onClick = { showWalkthrough = true },
                    modifier = Modifier.testTag("browser_help_guide_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = "How to download guide",
                        tint = BrowserCoral
                    )
                }
            }

            if (loadProgress in 1..99) {
                LinearProgressIndicator(
                    progress = { loadProgress / 100f },
                    color = BrowserCoral,
                    trackColor = Color(0xFFF3F4F6),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                )
            }

            // Quick Site Chips + Back/Forward strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    enabled = canGoBack,
                    onClick = { webViewRef?.goBack() },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Browser back",
                        tint = if (canGoBack) BrowserInk else BrowserMuted.copy(alpha = 0.35f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    enabled = canGoForward,
                    onClick = { webViewRef?.goForward() },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Browser forward",
                        tint = if (canGoForward) BrowserInk else BrowserMuted.copy(alpha = 0.35f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                LazyRow(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(quickSites) { (label, url) ->
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFF6F7FA),
                            border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { navigateTo(url) }
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BrowserInk,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // Inline Stream Detected Banner (Step 3 inline download trigger)
            AnimatedVisibility(visible = detectedMedia != null) {
                detectedMedia?.let { media ->
                    Surface(
                        color = Color(0xFF111827),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showInlineDownloadSheet = true }
                            .testTag("browser_inline_detected_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 9.dp),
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
                                    text = media.title.ifBlank { "Video ready to download" },
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${media.badge} • Tap to choose format & rename",
                                    color = Color(0xFF9CA3AF),
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = BrowserCoral
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    Text("Get", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = Color(0xFFECEEF2))

            // Embedded WebView
            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        addJavascriptInterface(
                            OneCraftMediaJsBridge { src, title, poster ->
                                post {
                                    val resolved = if (BrowserUrlHelper.isDetectableMediaUrl(src)) src else currentUrl
                                    detectedMedia = DetectedBrowserMedia(
                                        url = resolved,
                                        title = title.ifBlank { pageTitle },
                                        thumbnailUrl = poster,
                                        badge = "Video Playing"
                                    )
                                }
                            },
                            "OneCraftMediaBridge"
                        )
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                loadProgress = newProgress
                            }

                            override fun onReceivedTitle(view: WebView?, title: String?) {
                                if (!title.isNullOrBlank()) pageTitle = title
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                if (!url.isNullOrBlank()) {
                                    currentUrl = url
                                    addressInput = url
                                    if (BrowserUrlHelper.isDetectableMediaUrl(url)) {
                                        detectedMedia = DetectedBrowserMedia(
                                            url = url,
                                            title = pageTitle,
                                            badge = "Page Video Detected"
                                        )
                                    }
                                }
                                canGoBack = view?.canGoBack() == true
                                canGoForward = view?.canGoForward() == true
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                canGoBack = view?.canGoBack() == true
                                canGoForward = view?.canGoForward() == true
                                view?.evaluateJavascript(MEDIA_SNIFFER_JS, null)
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
                                if (reqUrl.contains(".mp4", true) || reqUrl.contains(".m3u8", true) || reqUrl.contains(".mpd", true)) {
                                    view?.post {
                                        val bestTarget = if (BrowserUrlHelper.isDetectableMediaUrl(currentUrl)) currentUrl else reqUrl
                                        detectedMedia = DetectedBrowserMedia(
                                            url = bestTarget,
                                            title = pageTitle,
                                            badge = "Stream Sniffed"
                                        )
                                    }
                                }
                                return super.shouldInterceptRequest(view, request)
                            }
                        }
                        loadUrl(currentUrl)
                        webViewRef = this
                    }
                }
            )
        }

        // Bottom-Right Floating Coral-Red (#F24E42) Download Button
        val hasStream = detectedMedia != null || BrowserUrlHelper.isDetectableMediaUrl(currentUrl)
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 22.dp)
        ) {
            FloatingActionButton(
                onClick = {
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
