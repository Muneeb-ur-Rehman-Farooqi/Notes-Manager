package com.muneeb.coursemanager.ui.util

import android.content.Context
import android.graphics.Color as AndroidColor
import android.text.Spanned
import android.util.LruCache
import android.view.ViewGroup
import android.widget.TextView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import io.noties.markwon.Markwon
import io.noties.markwon.image.AsyncDrawableSpan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

object MarkdownRenderer {
    @Volatile
    private var instance: Markwon? = null

    // Keyed by "$textColorArgb:$content" so switching among the 6 theme combinations never reuses stale math colors
    private val renderedCache = object : LruCache<String, Spanned>(36) {}

    fun get(context: Context): Markwon {
        instance?.let { return it }
        return synchronized(this) {
            instance ?: NoteMarkdown.createMarkwon(context.applicationContext).also { instance = it }
        }
    }

    fun getCached(cacheKey: String): Spanned? = renderedCache.get(cacheKey)

    fun putCached(cacheKey: String, spanned: Spanned) {
        renderedCache.put(cacheKey, spanned)
    }

    fun warmUp(context: Context) {
        try {
            val appContext = context.applicationContext
            val markwon = get(appContext)
            markwon.toMarkdown("\$\$\\frac{\\sqrt{x^2 + y^2}}{\\alpha + \\beta} = \\sum_{i=1}^{n} \\int_0^1 f(t)\\,dt\$\$")
        } catch (_: Throwable) {
            // warm-up is best-effort only
        }
    }
}

@Composable
fun MarkdownContent(content: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val backgroundColor = MaterialTheme.colorScheme.background
    val textColor = MaterialTheme.colorScheme.onBackground
    val textColorArgb = textColor.toArgb()
    val cacheKey = "$textColorArgb:$content"

    var rendered by remember(cacheKey) { mutableStateOf(MarkdownRenderer.getCached(cacheKey)) }
    var areAllMathDrawablesReady by remember(cacheKey) { mutableStateOf(false) }

    // 1. Parse markdown on a background thread
    LaunchedEffect(cacheKey) {
        val cached = MarkdownRenderer.getCached(cacheKey)
        if (cached != null) {
            rendered = cached
            return@LaunchedEffect
        }
        rendered = null
        areAllMathDrawablesReady = false
        val spanned: Spanned = withContext(Dispatchers.Default) {
            val markwon = MarkdownRenderer.get(context)
            val parsed = markwon.render(markwon.parse(NoteMarkdown.prepare(content)))
            MarkdownRenderer.putCached(cacheKey, parsed)
            parsed
        }
        rendered = spanned
    }

    // 2. Wait until EVERY JLatexMath AsyncDrawable inside the Spanned has finished decoding
    LaunchedEffect(rendered) {
        val spanned = rendered ?: return@LaunchedEffect
        val asyncSpans = spanned.getSpans(0, spanned.length, AsyncDrawableSpan::class.java)
        if (asyncSpans.isEmpty()) {
            areAllMathDrawablesReady = true
            return@LaunchedEffect
        }

        var elapsed = 0L
        while (elapsed < 2500L) {
            val allDone = asyncSpans.all { span ->
                val drawable = span.drawable
                drawable.hasResult() || !drawable.isAttached
            }
            if (allDone) break
            delay(30L)
            elapsed += 30L
        }
        delay(32L)
        areAllMathDrawablesReady = true
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 240.dp)
    ) {
        val spanned = rendered
        if (spanned != null) {
            AndroidView(
                factory = { ctx ->
                    TextView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        )
                        // Transparent background so Slate Dark / Pink / Monochrome never shows a mismatched rectangle
                        setBackgroundColor(AndroidColor.TRANSPARENT)
                    }
                },
                update = { tv ->
                    tv.textSize = NoteMarkdown.BODY_TEXT_SP
                    // Set text color BEFORE setParsedMarkdown so JLatexMathPlugin captures the exact opaque theme color
                    tv.setTextColor(textColorArgb)
                    tv.setBackgroundColor(AndroidColor.TRANSPARENT)
                    MarkdownRenderer.get(context).setParsedMarkdown(tv, spanned)
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Solid theme-matched cover overlay matching Scaffold's exact background color across all 6 themes
        AnimatedVisibility(
            visible = rendered == null || !areAllMathDrawablesReady,
            exit = fadeOut(animationSpec = tween(durationMillis = 180)),
            modifier = Modifier.matchParentSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(backgroundColor),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}