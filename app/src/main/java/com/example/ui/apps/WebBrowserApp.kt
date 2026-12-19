package com.example.ui.apps

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.BrowserBookmarkEntity
import com.example.ui.theme.LocalWinDeckTokens
import java.net.URLEncoder
import java.util.UUID

private data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "New Tab",
    val url: String = "https://www.google.com"
)

private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebBrowserApp(
    initialUrl: String?,
    bookmarks: List<BrowserBookmarkEntity>,
    onAddBookmark: (String, String) -> Unit,
    onRemoveBookmark: (Long) -> Unit
) {
    val tokens = LocalWinDeckTokens.current
    val tabs = remember {
        mutableStateListOf(BrowserTab(title = "Google", url = initialUrl ?: "https://www.google.com"))
    }
    var activeTabIndex by remember { mutableIntStateOf(0) }
    val activeTab = tabs.getOrElse(activeTabIndex) { tabs.first() }

    var addressInput by remember(activeTab.id) { mutableStateOf(activeTab.url) }
    var desktopMode by remember { mutableStateOf(true) }
    var loadProgress by remember { mutableIntStateOf(100) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        return when {
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            trimmed.contains('.') && !trimmed.contains(' ') -> "https://$trimmed"
            else -> "https://www.google.com/search?q=${URLEncoder.encode(trimmed, "UTF-8")}"
        }
    }

    fun navigateActive(rawUrl: String) {
        val finalUrl = normalizeUrl(rawUrl)
        addressInput = finalUrl
        tabs[activeTabIndex] = activeTab.copy(url = finalUrl)
        webViewRef?.loadUrl(finalUrl)
    }

    LaunchedEffect(initialUrl) {
        if (!initialUrl.isNullOrBlank() && initialUrl != activeTab.url) {
            navigateActive(initialUrl)
        }
    }

    val existingBookmark = remember(bookmarks, activeTab.url) {
        bookmarks.find { it.url.equals(activeTab.url, ignoreCase = true) }
    }

    Column(modifier = Modifier.fillMaxSize().testTag("web_browser_app")) {
        // Tab Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0x38000000))
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabs.forEachIndexed { idx, tab ->
                val isSelected = idx == activeTabIndex
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                        .background(if (isSelected) tokens.micaCard else Color.Transparent)
                        .border(
                            0.8.dp,
                            if (isSelected) tokens.borderSubtle else Color.Transparent,
                            RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
                        )
                        .clickable {
                            activeTabIndex = idx
                            addressInput = tab.url
                            webViewRef?.loadUrl(tab.url)
                        }
                        .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Language, null, tint = tokens.accent, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = tab.title.take(18),
                        color = if (isSelected) tokens.textPrimary else tokens.textSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (tabs.size > 1) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Close tab",
                            tint = tokens.textMuted,
                            modifier = Modifier
                                .size(15.dp)
                                .clickable {
                                    tabs.removeAt(idx)
                                    activeTabIndex = (activeTabIndex).coerceIn(0, tabs.lastIndex)
                                    val next = tabs[activeTabIndex]
                                    addressInput = next.url
                                    webViewRef?.loadUrl(next.url)
                                }
                        )
                    }
                }
            }
            IconButton(onClick = {
                val newTab = BrowserTab(title = "Google", url = "https://www.google.com")
                tabs.add(newTab)
                activeTabIndex = tabs.lastIndex
                addressInput = newTab.url
                webViewRef?.loadUrl(newTab.url)
            }) {
                Icon(Icons.Default.Add, contentDescription = "New Tab", tint = tokens.textPrimary, modifier = Modifier.size(17.dp))
            }
        }

        // Navigation & Omnibox Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(tokens.micaElevated)
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { webViewRef?.takeIf { it.canGoBack() }?.goBack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = tokens.textPrimary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { webViewRef?.takeIf { it.canGoForward() }?.goForward() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Forward", tint = tokens.textPrimary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { webViewRef?.reload() }) {
                Icon(Icons.Default.Refresh, contentDescription = "Reload", tint = tokens.textPrimary, modifier = Modifier.size(18.dp))
            }

            // Address Omnibox
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF141822))
                    .border(1.dp, tokens.borderSubtle, RoundedCornerShape(18.dp))
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                BasicTextField(
                    value = addressInput,
                    onValueChange = { addressInput = it },
                    singleLine = true,
                    textStyle = TextStyle(color = tokens.textPrimary, fontSize = 12.5.sp),
                    cursorBrush = SolidColor(tokens.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { navigateActive(addressInput) }),
                    modifier = Modifier.fillMaxWidth().testTag("browser_url_input")
                )
            }

            // Desktop Site UA Toggle
            IconButton(onClick = {
                desktopMode = !desktopMode
                webViewRef?.let { wv ->
                    wv.settings.userAgentString = if (desktopMode) DESKTOP_USER_AGENT else null
                    wv.settings.useWideViewPort = desktopMode
                    wv.reload()
                }
            }) {
                Icon(
                    Icons.Default.DesktopWindows,
                    contentDescription = "Toggle Desktop Site",
                    tint = if (desktopMode) tokens.accent else tokens.textMuted,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Bookmark Toggle
            IconButton(onClick = {
                if (existingBookmark != null) {
                    onRemoveBookmark(existingBookmark.id)
                } else {
                    onAddBookmark(activeTab.title, activeTab.url)
                }
            }) {
                Icon(
                    imageVector = if (existingBookmark != null) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = "Bookmark page",
                    tint = if (existingBookmark != null) Color(0xFFFFCA28) else tokens.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Bookmarks Bar
        if (bookmarks.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0x22000000))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                bookmarks.forEach { bm ->
                    Text(
                        text = bm.title,
                        color = tokens.textSecondary,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(tokens.micaCard.copy(alpha = 0.7f))
                            .clickable { navigateActive(bm.url) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (loadProgress in 1..99) {
            LinearProgressIndicator(
                progress = { loadProgress / 100f },
                color = tokens.accent,
                trackColor = Color.Transparent,
                modifier = Modifier.fillMaxWidth().height(2.dp)
            )
        } else {
            HorizontalDivider(color = tokens.borderSubtle)
        }

        // Embedded WebView Surface
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = desktopMode
                    settings.builtInZoomControls = true
                    settings.displayZoomControls = false
                    if (desktopMode) settings.userAgentString = DESKTOP_USER_AGENT
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                            return false
                        }

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            if (url != null) {
                                addressInput = url
                                if (activeTabIndex in tabs.indices) {
                                    tabs[activeTabIndex] = tabs[activeTabIndex].copy(url = url)
                                }
                            }
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            val pageTitle = view?.title?.takeIf { it.isNotBlank() } ?: url ?: "Tab"
                            if (activeTabIndex in tabs.indices) {
                                tabs[activeTabIndex] = tabs[activeTabIndex].copy(
                                    title = pageTitle,
                                    url = url ?: tabs[activeTabIndex].url
                                )
                            }
                        }
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            loadProgress = newProgress
                        }
                    }
                    loadUrl(activeTab.url)
                    webViewRef = this
                }
            },
            modifier = Modifier.weight(1f).fillMaxWidth()
        )
    }
}
