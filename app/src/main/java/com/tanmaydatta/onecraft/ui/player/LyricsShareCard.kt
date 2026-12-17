/*
 * OneCraft — Share Lyrics as Styled Image Card (.png)
 * Copyright (C) 2025-2026 Tanmay Datta
 * Renders selected lyric lines + track cover gradient + metadata onto a crisp PNG bitmap card
 * and launches Android's Share Sheet via FileProvider cleanly offline.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.player

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.tanmaydatta.onecraft.data.model.MediaTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object LyricsShareCard {
    suspend fun shareLyricsAsImage(
        context: Context,
        track: MediaTrack,
        lines: List<String>,
        accentColor: Color,
        deepColor: Color
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val selectedText = lines.filter { it.isNotBlank() }.take(6).joinToString("\n")
                .ifBlank { track.title }

            val width = 1080
            val height = 1350
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)

            val topArgb = accentColor.copy(alpha = 0.88f).toArgb()
            val botArgb = deepColor.toArgb()
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    intArrayOf(topArgb, botArgb, 0xFF0A0A0E.toInt()),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

            // Frosted inner glass card
            val cardRect = RectF(72f, 110f, width - 72f, height - 110f)
            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x33FFFFFF
            }
            canvas.drawRoundRect(cardRect, 56f, 56f, cardPaint)

            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = 0x44FFFFFF
            }
            canvas.drawRoundRect(cardRect, 56f, 56f, borderPaint)

            // Quote glyph / header
            val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xCCFFFFFF.toInt()
                textSize = 36f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText("ONECRAFT LYRICS", 136f, 200f, headerPaint)

            // Lyrics body
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                textSize = 54f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val textWidth = (width - 272).coerceAtLeast(300)
            val layout = StaticLayout.Builder
                .obtain(selectedText, 0, selectedText.length, bodyPaint, textWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(14f, 1.15f)
                .build()

            canvas.save()
            canvas.translate(136f, 290f)
            layout.draw(canvas)
            canvas.restore()

            // Footer track info
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                textSize = 42f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xCCFFFFFF.toInt()
                textSize = 32f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            canvas.drawText(track.title.take(36), 136f, height - 220f, titlePaint)
            canvas.drawText(
                track.artist.takeUnless { it.equals("<unknown>", true) }.orEmpty().ifBlank { "OneCraft Offline Audio" }.take(44),
                136f,
                height - 170f,
                artistPaint
            )

            val sharedDir = File(context.cacheDir, "shared").apply { mkdirs() }
            val outFile = File(sharedDir, "onecraft_lyrics_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.PNG, 96, fos)
            }
            bmp.recycle()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "\"${selectedText.replace('\n', ' ')}\" — ${track.title}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(intent, "Share Lyrics Card")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
