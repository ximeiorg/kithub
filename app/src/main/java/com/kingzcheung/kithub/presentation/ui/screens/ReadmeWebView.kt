package com.kingzcheung.kithub.presentation.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.view.MotionEvent
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONObject
import java.util.WeakHashMap
import kotlin.math.roundToInt

/**
 * README 渲染（WebView + marked，排版按 GitHub 网页版）。
 *
 * 交互上有个硬约束：WebView 一旦吃掉触摸，外层 LazyColumn 就滑不动。
 * 所以这里的 WebView **不接收任何触摸**（dispatchTouchEvent 直接返回 false），
 * 上下拖拽全部交回 Compose 列表；链接点击改由 Compose 侧的点按手势做命中，
 * 再调 JS 的 elementFromPoint 找到锚点打开。
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ReadmeWebView(
    markdown: String,
    owner: String,
    repo: String,
    branch: String,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    // README 背景跟随主题页面底色，否则页面底部（contentPadding/使用留白处）会露出
    // colorScheme.background，与白色 README 内容形成一条像"不透明导航条"的色带
    val readmeBgHex = String.format(
        "#%06X",
        androidx.compose.material3.MaterialTheme.colorScheme.background.toArgb() and 0xFFFFFF
    )
    val density = LocalDensity.current
    val screenHeightDp = LocalConfiguration.current.screenHeightDp.dp
    // 记录每个 WebView 实例上次加载的内容键，防止重组导致反复重载
    val loadKeys = remember { WeakHashMap<WebView, String>() }
    val webViewRef = remember { mutableStateOf<WebView?>(null) }
    // WebView 嵌在 LazyColumn 里没有固定高度，由页面内 ResizeObserver 回传内容高度
    var contentHeightDp by remember { mutableFloatStateOf(0f) }
    // 列表把 README 滚出屏幕上沿的像素数；WebView 自身只保留一屏视口，按这个值平移 + 内部滚动
    val scrollOffsetPx = remember { mutableFloatStateOf(0f) }
    val heightCallback = remember(density) {
        object {
            @JavascriptInterface
            fun onContentHeight(heightPx: Int) {
                if (heightPx > 0) {
                    // JS 桥回调在 JavaBridge 线程，切回主线程更新 Compose 状态。
                    // 注意：视口 device-width 下 CSS px 就是 dp，不需要再除 density！
                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                        if (heightPx > contentHeightDp) contentHeightDp = heightPx.toFloat()
                    }
                }
            }
        }
    }

    val itemHeightDp = if (contentHeightDp > 0f) contentHeightDp else 200f
    // 关键：WebView 高度不能等于整篇 README 的内容高度。
    // 那样 Chromium 视口会变成上万像素高，tile 内存超限（tile memory limits exceeded），
    // 滚动时大片内容随机不绘制 → 页面一直闪。视口限制在一屏内，其余靠平移 + scrollTo 同步。
    val webViewHeightDp = itemHeightDp.coerceAtMost(screenHeightDp.value)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(itemHeightDp.dp)
            .clipToBounds()
            .onGloballyPositioned { coords ->
                val offset = (-coords.positionInRoot().y).coerceAtLeast(0f)
                if (offset != scrollOffsetPx.floatValue) {
                    scrollOffsetPx.floatValue = offset
                    val wv = webViewRef.value ?: return@onGloballyPositioned
                    val target = offset.roundToInt()
                    if (wv.scrollY != target) wv.scrollTo(0, target)
                }
            }
    ) {
        AndroidView(
            factory = { context ->
                ReadmeGestureWebView(context).apply {
                    setBackgroundColor(Color.TRANSPARENT)
                    addJavascriptInterface(heightCallback, "AndroidBridge")
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean = false

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            // 重载后 WebView 内部滚动会被重置，按列表当前偏移补回去
                            val target = scrollOffsetPx.floatValue.roundToInt()
                            if (target > 0) view?.scrollTo(0, target)
                            view?.evaluateJavascript(
                                "(function(){return Math.ceil(document.documentElement.scrollHeight)})()"
                            ) { result ->
                                val heightPx = result?.trim()?.toIntOrNull()
                                if (heightPx != null && heightPx > 0 && heightPx > contentHeightDp) {
                                    // CSS px == dp（device-width 视口），直接使用
                                    contentHeightDp = heightPx.toFloat()
                                }
                            }
                        }
                    }
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.cacheMode = android.webkit.WebSettings.LOAD_DEFAULT
                    settings.loadsImagesAutomatically = true
                    settings.blockNetworkImage = false
                    // 视口按 dp 计算（配合 meta viewport width=device-width），字号才正常
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = false
                    settings.builtInZoomControls = false
                    settings.displayZoomControls = false
                    settings.setSupportZoom(false)
                    isVerticalScrollBarEnabled = false
                    isHorizontalScrollBarEnabled = false
                    overScrollMode = android.view.View.OVER_SCROLL_NEVER

                    webViewRef.value = this
                    // 记录首次加载的 key，避免紧随其后的 update 再重载一次（白白闪一下）
                    loadKeys[this] = "$owner/$repo/$branch#$isDark#${markdown.hashCode()}"
                    // base URL 用 blob 路径，让 README 里的相对链接（如 LICENSE、README.zh-CN.md）解析到正确页面
                    loadDataWithBaseURL(
                        "https://github.com/$owner/$repo/blob/$branch/",
                        generateReadmeHtml(markdown, isDark, owner, repo, branch, readmeBgHex),
                        "text/html", "UTF-8", null
                    )
                }
            },
            update = { webView ->
                // AndroidView 的 update 会在每次重组时重新执行，
                // 而高度回调也会触发重组，必须加防重入守卫避免 WebView 反复重载（死循环）
                val loadKey = "$owner/$repo/$branch#$isDark#${markdown.hashCode()}"
                if (loadKeys[webView] != loadKey) {
                    loadKeys[webView] = loadKey
                    webView.loadDataWithBaseURL(
                        "https://github.com/$owner/$repo/blob/$branch/",
                        generateReadmeHtml(markdown, isDark, owner, repo, branch, readmeBgHex),
                        "text/html", "UTF-8", null
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(webViewHeightDp.dp)
                .graphicsLayer { translationY = scrollOffsetPx.floatValue }
        )

        // 点按层：只在「按下→抬起且没被拖走」时命中链接。
        // 不能用 detectTapGestures —— 它会 consume 按下事件，外层 LazyColumn 就再也收不到拖拽了。
        Box(
            modifier = Modifier
                .matchParentSize()
                .pointerInput(owner, repo, branch) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val up = waitForUpOrCancellation()
                        if (up != null &&
                            (up.position - down.position).getDistance() <= viewConfiguration.touchSlop
                        ) {
                            // 点按层坐标是整条 item 的坐标，WebView 在 item 内下移了 scrollOffsetPx，
                            // 换算回 WebView 自身视口坐标，elementFromPoint 才能命中
                            (webViewRef.value as? ReadmeGestureWebView)
                                ?.openLinkAt(down.position.x, down.position.y - scrollOffsetPx.floatValue)
                        }
                    }
                }
        )
    }
}

fun escapeJsonString(str: String): String {
    return JSONObject.quote(str).let {
        if (it.length >= 2) it.substring(1, it.length - 1) else it
    }
}

/**
 * README 专用 WebView：自己不接收触摸（dispatchTouchEvent 恒为 false），
 * 页面高度等于内容高度，纵向滚动全部交给外层 LazyColumn。
 */
private class ReadmeGestureWebView(context: Context) : WebView(context) {

    /** 关键：无论 WebView 内部怎么想处理，都不消费触摸，事件继续往外层 Compose 冒泡。 */
    override fun dispatchTouchEvent(event: MotionEvent): Boolean = false

    /** 用 CSS 坐标（dp）反查锚点，命中就交给系统打开。 */
    fun openLinkAt(xPx: Float, yPx: Float) {
        val density = resources.displayMetrics.density
        val cssX = xPx / density
        val cssY = yPx / density
        // 先 elementFromPoint 命中，失败则找包含该点的最近锚点（容忍图片加载引起的轻微回流）
        val js = "(function(){var el=document.elementFromPoint($cssX,$cssY);" +
            "var a=el&&el.closest?el.closest('a'):null;" +
            "if(!a){var as=document.querySelectorAll('a');" +
            "for(var i=0;i<as.length;i++){var r=as[i].getBoundingClientRect();" +
            "if($cssX>=r.left-8&&$cssX<=r.right+8&&$cssY>=r.top-8&&$cssY<=r.bottom+8){a=as[i];break}}}" +
            "return a&&a.href?a.href:''})()"
        evaluateJavascript(js) { result ->
            val href = result?.trim()?.trim('"') ?: ""
            if (href.startsWith("http")) {
                try {
                    // WebView 的 context 是 Application context，必须带 NEW_TASK
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(href))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } catch (_: Exception) {
                }
            }
        }
    }
}

fun generateReadmeHtml(
    markdown: String,
    isDark: Boolean,
    owner: String,
    repo: String,
    branch: String,
    backgroundColor: String = if (isDark) "#0d1117" else "#ffffff"
): String {
    val colors = if (isDark) {
        listOf("#0d1117", "#e6edf3", "#30363d", "#161b22", "#4493f8", "#8b949e", "github-dark")
    } else {
        listOf("#ffffff", "#1f2328", "#d0d7de", "#f6f8fa", "#0969da", "#59636e", "github")
    }
    val bgColor = backgroundColor
    val textColor = colors[1]
    val borderColor = colors[2]
    val codeBgColor = colors[3]
    val linkColor = colors[4]
    val quoteColor = colors[5]
    val hljsTheme = colors[6]
    val escapedMarkdown = escapeJsonString(markdown)
    val baseUrl = "https://raw.githubusercontent.com/$owner/$repo/$branch"

    return """
<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <script src="https://cdn.jsdelivr.net/npm/marked/marked.min.js"></script>
    <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/highlight.js/11.9.0/styles/$hljsTheme.min.css">
    <script src="https://cdnjs.cloudflare.com/ajax/libs/highlight.js/11.9.0/highlight.min.js"></script>
    <style>
        :root { color-scheme: ${if (isDark) "dark" else "light"}; }
        html, body { max-width: 100%; overflow-x: hidden; }
        body {
            font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Noto Sans', 'PingFang SC', 'Microsoft YaHei', sans-serif;
            background-color: $bgColor;
            color: $textColor;
            font-size: 15px;
            line-height: 1.6;
            margin: 0;
            padding: 0 16px;
            -webkit-text-size-adjust: 100%;
        }
        #content { word-wrap: break-word; overflow-wrap: break-word; max-width: 100%; }
        h1, h2, h3, h4, h5, h6 {
            color: $textColor;
            font-weight: 600;
            line-height: 1.25;
            margin-top: 24px;
            margin-bottom: 16px;
        }
        h1 { font-size: 1.75em; border-bottom: 1px solid $borderColor; padding-bottom: .3em; }
        h2 { font-size: 1.4em; border-bottom: 1px solid $borderColor; padding-bottom: .3em; }
        h3 { font-size: 1.2em; }
        h4 { font-size: 1em; }
        h5 { font-size: .9em; }
        h6 { font-size: .85em; color: $quoteColor; }
        p { margin: 0 0 16px 0; }
        a { color: $linkColor; text-decoration: none; }
        code {
            background-color: $borderColor;
            padding: 2px 6px;
            border-radius: 6px;
            font-family: 'SF Mono', Menlo, Consolas, 'JetBrains Mono', monospace;
            font-size: .88em;
        }
        pre {
            background-color: $codeBgColor;
            padding: 14px 16px;
            border-radius: 8px;
            overflow-x: auto;
            margin: 0 0 16px 0;
            -webkit-overflow-scrolling: touch;
        }
        pre code { background-color: transparent; padding: 0; font-size: 13px; line-height: 1.5; }
        .hljs { background: transparent !important; }
        blockquote {
            border-left: 4px solid $borderColor;
            padding: 0 16px;
            color: $quoteColor;
            margin: 0 0 16px 0;
        }
        blockquote > :last-child { margin-bottom: 0; }
        /* 表格：压进屏宽（WebView 不接收触摸，横向滚动不可用），列宽自动压缩 */
        table {
            border-collapse: collapse;
            border-spacing: 0;
            margin: 16px 0;
            display: table;
            width: 100%;
            max-width: 100%;
        }
        table { font-size: .93em; }
        th, td {
            border: 1px solid $borderColor;
            padding: 6px 13px;
            text-align: left;
            vertical-align: top;
            word-break: break-word;
        }
        /* 表头不拆字，避免「CPU 包」被拆成 CP/U/包 */
        th { background-color: $codeBgColor; font-weight: 600; word-break: keep-all; }
        tr:nth-child(2n) td { background-color: $codeBgColor; }
        img {
            max-width: 100% !important;
            height: auto;
            display: block;
            margin: 16px auto;
            border-radius: 4px;
        }
        ul, ol { padding-left: 1.6em; margin: 0 0 16px 0; }
        li { margin: .25em 0; }
        li > p { margin-bottom: 8px; }
        input[type=checkbox] { margin-right: 6px; vertical-align: middle; }
        hr { border: none; border-top: 1px solid $borderColor; margin: 24px 0; }
        details { margin: 0 0 16px 0; }
        summary { cursor: pointer; font-weight: 600; }
        kbd {
            background-color: $codeBgColor;
            border: 1px solid $borderColor;
            border-radius: 4px;
            padding: 1px 5px;
            font-family: monospace;
            font-size: .85em;
        }
        .table-wrap { width: 100%; overflow-x: auto; }
    </style>
</head>
<body>
    <div id="content"></div>
    <script>
        var markdown = "$escapedMarkdown";
        var baseUrl = "$baseUrl";

        // 相对图片地址补全为 raw 地址
        markdown = markdown.replace(/<img([^>]*?)src="(?!http|data:|\/\/)([^"]+)"/g, function(match, pre, src) {
            return '<img' + pre + 'src="' + baseUrl + '/' + src.replace(/^\.?\//, '') + '"';
        });
        markdown = markdown.replace(/src="(?!http|data:|\/\/)([^"]+)"/g, function(match, src) {
            return 'src="' + baseUrl + '/' + src.replace(/^\.?\//, '') + '"';
        });

        var content = document.getElementById('content');
        if (typeof marked === 'undefined') {
            // 离线/网络受限时至少把原文显示出来，不要白屏
            var pre = document.createElement('pre');
            pre.textContent = markdown;
            content.appendChild(pre);
        } else {
            marked.setOptions({ breaks: true, gfm: true });
            content.innerHTML = marked.parse(markdown);
            // HTML 混排的表格也套上同样的容器，避免超宽被裁切
            content.querySelectorAll('table').forEach(function (table) {
                if (table.parentElement && table.parentElement.classList.contains('table-wrap')) return;
                var wrap = document.createElement('div');
                wrap.className = 'table-wrap';
                table.parentNode.insertBefore(wrap, table);
                wrap.appendChild(table);
            });
            if (typeof hljs !== 'undefined') { hljs.highlightAll(); }
        }

        // 持续上报内容高度（图片加载、异步内容都会导致高度变化）
        var heightTimer;
        function reportHeight() {
            clearTimeout(heightTimer);
            heightTimer = setTimeout(function() {
                // scrollHeight 包含末段 margin，避免最后一行被裁
                var h = Math.ceil(document.documentElement.scrollHeight);
                if (window.AndroidBridge && h > 0) { AndroidBridge.onContentHeight(h); }
            }, 150);
        }
        window.addEventListener('load', reportHeight);
        new ResizeObserver(reportHeight).observe(content);
        reportHeight();
    </script>
</body>
</html>
""".trimIndent()
}
