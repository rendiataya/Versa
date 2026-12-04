package com.metrolist.android.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.widget.Toast
import androidx.core.content.FileProvider
import com.metrolist.shared.state.VersaLyricShareRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL

/**
 * Versa lyric share card, design A "Aurora": 3:4 (1080 x 1440). The cover's colours bleed in
 * from the top and fade to night; cover + title + artist in a row at the top, a lilac quote mark,
 * the picked lines big and tight, and the Versa mark bottom right.
 */
object VersaLyricCard {
    private const val W = 1080
    private const val H = 1440
    private const val PAD = 84f
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    fun share(
        context: Context,
        request: VersaLyricShareRequest,
    ) {
        val app = context.applicationContext
        scope.launch {
            val file =
                withContext(Dispatchers.IO) {
                    runCatching {
                        val cover = loadCover(request.artwork)
                        val bitmap = draw(app, request, cover)
                        val dir = File(app.cacheDir, "images").apply { mkdirs() }
                        File(dir, "versa-lyrics.png").also { out ->
                            out.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                        }
                    }.getOrNull()
                }
            if (file == null) {
                Toast.makeText(context, "Could not make the image", Toast.LENGTH_SHORT).show()
                return@launch
            }
            val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
            val text = "${request.title} · ${request.artist}\n${request.link}"
            val send =
                Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, text)
                    clipData = ClipData.newRawUri("", uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            val chooser = Intent.createChooser(send, null).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            context.startActivity(chooser)
        }
    }

    private fun loadCover(url: String?): Bitmap? {
        if (url.isNullOrBlank()) return null
        // Ask YouTube / Google image servers for a bigger thumbnail.
        val big = url.replace(Regex("=w\\d+-h\\d+[^/]*$"), "=w720-h720").replace(Regex("=s\\d+[^/]*$"), "=s720")
        return runCatching { URL(big).openStream().use(BitmapFactory::decodeStream) }.getOrNull()
            ?: runCatching { URL(url).openStream().use(BitmapFactory::decodeStream) }.getOrNull()
    }

    private fun font(
        context: Context,
        weight: Int,
    ): Typeface =
        runCatching {
            Typeface.createFromAsset(context.assets, "composeResources/com.metrolist.shared.generated.resources/font/plus_jakarta_sans_$weight.ttf")
        }.getOrElse { Typeface.create(Typeface.DEFAULT, if (weight >= 700) Typeface.BOLD else Typeface.NORMAL) }

    private fun draw(
        context: Context,
        request: VersaLyricShareRequest,
        cover: Bitmap?,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val night = Color.rgb(11, 10, 17)
        c.drawColor(night)

        // Aurora: the cover's colours as a smooth gradient over the whole card, fading to night.
        val glow = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val full = RectF(0f, 0f, W.toFloat(), H.toFloat())
        if (cover != null) {
            // Shrink to a few pixels, then grow in steps: a soft blur with no blocks or edges.
            var soft = Bitmap.createScaledBitmap(cover, 6, 8, true)
            for (s in intArrayOf(24, 96, 270)) soft = Bitmap.createScaledBitmap(soft, s, s * 4 / 3, true)
            c.drawBitmap(soft, null, full, glow)
        } else {
            glow.shader =
                LinearGradient(0f, 0f, W.toFloat(), H.toFloat(), intArrayOf(0xFF7B2FF7.toInt(), 0xFFFF3D7F.toInt(), 0xFFFFD200.toInt()), null, Shader.TileMode.CLAMP)
            c.drawRect(full, glow)
        }
        val fade = Paint()
        fade.shader =
            LinearGradient(
                0f, 0f, 0f, H.toFloat(),
                intArrayOf(Color.argb(40, 11, 10, 17), Color.argb(150, 11, 10, 17), Color.argb(225, 11, 10, 17), Color.argb(245, 11, 10, 17)),
                floatArrayOf(0f, 0.35f, 0.7f, 1f),
                Shader.TileMode.CLAMP,
            )
        c.drawRect(full, fade)

        val cream = Color.rgb(244, 243, 238)
        val lilac = Color.rgb(201, 184, 255)

        // Header: cover, then title + artist fitted to the cover height.
        val coverSize = 150f
        val coverRect = RectF(PAD, PAD, PAD + coverSize, PAD + coverSize)
        val round = 36f
        if (cover != null) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            c.save()
            val path = android.graphics.Path().apply { addRoundRect(coverRect, round, round, android.graphics.Path.Direction.CW) }
            c.clipPath(path)
            val side = minOf(cover.width, cover.height)
            val src = Rect((cover.width - side) / 2, (cover.height - side) / 2, (cover.width + side) / 2, (cover.height + side) / 2)
            c.drawBitmap(cover, src, coverRect, p)
            c.restore()
        } else {
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            p.shader = LinearGradient(coverRect.left, coverRect.top, coverRect.right, coverRect.bottom, intArrayOf(0xFF7B2FF7.toInt(), 0xFFFF3D7F.toInt(), 0xFFFFD200.toInt()), null, Shader.TileMode.CLAMP)
            c.drawRoundRect(coverRect, round, round, p)
        }
        val textLeft = coverRect.right + 34f
        val textWidth = W - PAD - textLeft
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = font(context, 800)
            color = cream
            textSize = 46f
        }
        val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = font(context, 600)
            color = Color.argb(158, 244, 243, 238)
            textSize = 34f
        }
        val title = TextUtils.ellipsize(request.title, titlePaint, textWidth, TextUtils.TruncateAt.END).toString()
        val artist = TextUtils.ellipsize(request.artist, artistPaint, textWidth, TextUtils.TruncateAt.END).toString()
        val blockH = titlePaint.textSize + 12f + artistPaint.textSize
        val top = coverRect.centerY() - blockH / 2
        c.drawText(title, textLeft, top - titlePaint.ascent() * 0.82f, titlePaint)
        c.drawText(artist, textLeft, top + titlePaint.textSize + 12f - artistPaint.ascent() * 0.82f, artistPaint)

        // Lyrics: as big as fits between the header and the mark, anchored to the bottom.
        val lyricPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = font(context, 800)
            color = cream
            letterSpacing = -0.01f
        }
        // Each lyric line is its own paragraph with a clear gap between them.
        val width = (W - PAD * 2).toInt()
        val quoteTop = coverRect.bottom + 70f
        val areaTop = quoteTop + 110f
        val areaBottom = H - 190f
        var size = 80f
        var layouts: List<StaticLayout>
        var gap: Float
        while (true) {
            lyricPaint.textSize = size
            gap = size * 0.55f
            layouts =
                request.lines.map { line ->
                    StaticLayout.Builder
                        .obtain(line, 0, line.length, lyricPaint, width)
                        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                        .setLineSpacing(0f, 1.1f)
                        .setIncludePad(false)
                        .build()
                }
            val total = layouts.sumOf { it.height } + gap * (layouts.size - 1)
            if (total <= areaBottom - areaTop || size <= 34f) break
            size -= 3f
        }
        // Lilac quote mark right under the header, the lines right under it.
        val quote = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(font(context, 800), Typeface.BOLD_ITALIC)
            color = lilac
            textSize = 190f
        }
        c.drawText("“", PAD - 8f, quoteTop + 135f, quote)
        var y = areaTop
        layouts.forEach { layout ->
            c.save()
            c.translate(PAD, y)
            layout.draw(c)
            c.restore()
            y += layout.height + gap
        }

        // Versa mark, bottom right.
        val markPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = font(context, 800)
            color = cream
            textSize = 34f
        }
        val markText = "Versa"
        val markW = markPaint.measureText(markText)
        val baseY = H - PAD + 4f
        val markX = W - PAD - markW
        // The real Versa mark (the launcher wave), drawn from the app icon's vector.
        androidx.core.content.ContextCompat.getDrawable(context, com.metrolist.android.R.drawable.ic_launcher_foreground)?.let { logo ->
            // In its 108-unit box the mark spans x 34..74, y 38..70; scale so it is ~64 px wide.
            val unit = 64f / 40f
            val box = (108 * unit).toInt()
            val logoRight = markX - 14f
            val left = (logoRight - 74 * unit).toInt()
            val top = (baseY - 12f - 54 * unit).toInt() // centre the mark on the word
            logo.setBounds(left, top, left + box, top + box)
            logo.draw(c)
        }
        c.drawText(markText, markX, baseY, markPaint)
        return bmp
    }
}
