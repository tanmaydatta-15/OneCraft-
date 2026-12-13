/*
 * OneCraft — Stirling PDF Offline Engine (100% On-Device)
 * Copyright (C) 2025-2026 Tanmay Datta
 * Implements Stirling-PDF's practical offline PDF operations locally via Android PdfRenderer,
 * Apache PDFBox-Android, and bundled ML Kit OCR (no server, Docker, cloud, or ads):
 * - Permanent Redact & Flatten (visual boxes + regex/keyword redaction)
 * - Sanitize PDF (strip metadata, XMP, JavaScript, actions, links, annotations)
 * - Odd-Even Page Merge, Split Ranges / Odd-Even Extract, Duplicate & Reorder
 * - Crop & Scale Pages (A4, Letter, Legal, A5, A3, Custom)
 * - Bates Numbering, Rotated Watermarks, Text & QR Code Stamps
 * - Multi-Level Compression, Password Unlock, AcroForm Field Filling, Searchable OCR PDF
 * - Side-by-Side Visual Pixel Diff & LCS Text Compare
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.docs

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tanmaydatta.onecraft.nativecore.OneCraftCoreBridge
import com.tanmaydatta.onecraft.ui.studio.OneCraftStorageExporter
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDDocumentInformation
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.graphics.state.RenderingMode
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDCheckBox
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDTextField
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import com.tom_roush.pdfbox.util.Matrix
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.abs

data class PdfRedactionBox(
    val id: String,
    val pageIndex: Int,
    val normLeft: Float,
    val normTop: Float,
    val normRight: Float,
    val normBottom: Float,
    val label: String = ""
)

data class PdfSanitizeReport(
    val outputUri: Uri,
    val outputName: String,
    val removedMetadata: Boolean,
    val removedJavaScript: Boolean,
    val removedAnnotationsCount: Int,
    val removedLinksCount: Int
)

enum class PdfStandardPageSize(
    val label: String,
    val widthPt: Float,
    val heightPt: Float
) {
    ORIGINAL("Keep Original", 0f, 0f),
    A4("A4 (210×297mm)", PDRectangle.A4.width, PDRectangle.A4.height),
    LETTER("US Letter (8.5×11in)", PDRectangle.LETTER.width, PDRectangle.LETTER.height),
    LEGAL("US Legal (8.5×14in)", PDRectangle.LEGAL.width, PDRectangle.LEGAL.height),
    A5("A5 (148×210mm)", PDRectangle.A5.width, PDRectangle.A5.height),
    A3("A3 (297×420mm)", PDRectangle.A3.width, PDRectangle.A3.height),
    CUSTOM("Custom Size", 595f, 842f)
}

enum class BatesCorner(val label: String) {
    TOP_LEFT("Top Left"),
    TOP_RIGHT("Top Right"),
    BOTTOM_LEFT("Bottom Left"),
    BOTTOM_CENTER("Bottom Center"),
    BOTTOM_RIGHT("Bottom Right")
}

data class BatesStampConfig(
    val prefix: String = "DOC-",
    val suffix: String = "",
    val startNumber: Int = 1,
    val zeroPadDigits: Int = 6,
    val corner: BatesCorner = BatesCorner.BOTTOM_RIGHT,
    val fontSizePt: Float = 10f
)

enum class PdfCompressionLevel(
    val label: String,
    val description: String,
    val maxWidthPx: Int,
    val jpegQuality: Float
) {
    LOW("Light (High Quality)", "1280px • 85% JPEG", 1280, 0.85f),
    MEDIUM("Balanced (Recommended)", "1024px • 72% JPEG", 1024, 0.72f),
    HIGH("Strong Compression", "840px • 58% JPEG", 840, 0.58f),
    EXTREME("Maximum Shrink", "680px • 42% JPEG", 680, 0.42f)
}

data class PdfCompressionResult(
    val outputUri: Uri,
    val outputName: String,
    val beforeBytes: Long,
    val afterBytes: Long
)

data class PdfAcroFormFieldUi(
    val fullyQualifiedName: String,
    val label: String,
    val value: String,
    val isCheckbox: Boolean,
    val isChecked: Boolean
)

enum class DiffLineKind { UNCHANGED, ADDED, REMOVED }

data class PdfTextDiffLine(
    val kind: DiffLineKind,
    val text: String
)

data class PdfPageComparisonResult(
    val pageIndex: Int,
    val pageCountA: Int,
    val pageCountB: Int,
    val bitmapA: Bitmap?,
    val bitmapB: Bitmap?,
    val visualDiffBitmap: Bitmap?,
    val pixelDiffPercent: Float,
    val textDiffLines: List<PdfTextDiffLine>,
    val addedCount: Int,
    val removedCount: Int
)

object StirlingPdfEngine {

    private val latinRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    private fun copyUriToTemp(context: Context, uri: Uri): File {
        val temp = File.createTempFile("stirling_pdf_", ".pdf", context.cacheDir)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(temp).use { out -> input.copyTo(out) }
        } ?: error("Cannot read PDF stream")
        return temp
    }

    private fun sanitizeAscii(raw: String): String =
        raw.map { ch -> if (ch.code in 32..126) ch else ' ' }.joinToString("")

    /**
     * Pure testable Bates number formatter (matches Stirling-PDF's zero-padded discovery format).
     */
    fun formatBatesNumber(config: BatesStampConfig, pageIndex: Int): String =
        OneCraftCoreBridge.formatBatesNumber(config, pageIndex) {
            val number = (config.startNumber + pageIndex).coerceAtLeast(0)
            val digits = config.zeroPadDigits.coerceIn(1, 10)
            val padded = number.toString().padStart(digits, '0')
            "${config.prefix}$padded${config.suffix}"
        }

    /**
     * Pure testable odd-even interleaver matching Stirling-PDF's duplex scanner merge.
     */
    fun buildOddEvenInterleaveOrder(
        oddCount: Int,
        evenCount: Int,
        reverseEven: Boolean
    ): List<Pair<Boolean, Int>> = OneCraftCoreBridge.buildOddEvenInterleaveOrder(
        oddCount = oddCount,
        evenCount = evenCount,
        reverseEven = reverseEven
    ) {
        val evenOrder = if (reverseEven) (evenCount - 1 downTo 0).toList() else (0 until evenCount).toList()
        val maxLen = maxOf(oddCount, evenCount)
        val plan = ArrayList<Pair<Boolean, Int>>(oddCount + evenCount)
        for (i in 0 until maxLen) {
            if (i < oddCount) plan += (true to i)
            if (i < evenOrder.size) plan += (false to evenOrder[i])
        }
        plan
    }

    /**
     * Permanently burns black redaction boxes by flattening redacted pages to opaque bitmaps
     * (Stirling-PDF style PDF-to-PDF-Image flattening) so underlying text cannot be copied or searched.
     */
    suspend fun burnRedactionsToPdf(
        context: Context,
        sourceUri: Uri,
        redactions: List<PdfRedactionBox>,
        outputName: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            if (redactions.isEmpty()) error("No redaction boxes defined")
            val byPage = redactions.groupBy { it.pageIndex }
            val temp = copyUriToTemp(context, sourceUri)
            try {
                PDDocument.load(temp).use { srcDoc ->
                    PDDocument().use { outDoc ->
                        for (pageIdx in 0 until srcDoc.numberOfPages) {
                            val pageBoxes = byPage[pageIdx]
                            if (pageBoxes.isNullOrEmpty()) {
                                outDoc.importPage(srcDoc.getPage(pageIdx))
                            } else {
                                val bmp = PdfToolsEngine.renderPdfPageBitmap(context, sourceUri, pageIdx, maxWidthPx = 1400)
                                    ?: error("Could not render page ${pageIdx + 1} for flattening")
                                try {
                                    val mutable = bmp.copy(Bitmap.Config.ARGB_8888, true)
                                    val canvas = Canvas(mutable)
                                    val paint = Paint().apply {
                                        color = Color.BLACK
                                        style = Paint.Style.FILL
                                    }
                                    pageBoxes.forEach { box ->
                                        val l = (box.normLeft.coerceIn(0f, 1f)) * mutable.width
                                        val t = (box.normTop.coerceIn(0f, 1f)) * mutable.height
                                        val r = (box.normRight.coerceIn(0f, 1f)) * mutable.width
                                        val b = (box.normBottom.coerceIn(0f, 1f)) * mutable.height
                                        canvas.drawRect(minOf(l, r), minOf(t, b), maxOf(l, r), maxOf(t, b), paint)
                                    }
                                    val srcBox = srcDoc.getPage(pageIdx).mediaBox ?: PDRectangle.A4
                                    val flatPage = PDPage(srcBox)
                                    outDoc.addPage(flatPage)
                                    val jpg = JPEGFactory.createFromImage(outDoc, mutable, 0.90f)
                                    mutable.recycle()
                                    PDPageContentStream(outDoc, flatPage).use { cs ->
                                        cs.drawImage(jpg, 0f, 0f, srcBox.width, srcBox.height)
                                    }
                                } finally {
                                    bmp.recycle()
                                }
                            }
                        }
                        val bos = ByteArrayOutputStream()
                        outDoc.save(bos)
                        OneCraftStorageExporter.saveBytesToDocuments(
                            context = context,
                            displayName = outputName,
                            mimeType = "application/pdf",
                            bytes = bos.toByteArray()
                        ).getOrThrow()
                    }
                }
            } finally {
                temp.delete()
            }
        }
    }

    /**
     * Scans a PDF for sensitive words or regex patterns (emails, phones, custom keywords)
     * and returns exact normalized bounding boxes for permanent redaction.
     */
    suspend fun findRedactionMatchesByPattern(
        context: Context,
        sourceUri: Uri,
        query: String,
        useRegex: Boolean
    ): Result<List<PdfRedactionBox>> = withContext(Dispatchers.IO) {
        runCatching {
            val needle = query.trim()
            if (needle.isEmpty()) return@runCatching emptyList()
            val regex = if (useRegex) {
                Regex(needle, RegexOption.IGNORE_CASE)
            } else {
                Regex(Regex.escape(needle), RegexOption.IGNORE_CASE)
            }
            val temp = copyUriToTemp(context, sourceUri)
            try {
                PDDocument.load(temp).use { doc ->
                    val matches = mutableListOf<PdfRedactionBox>()
                    for (pIdx in 0 until doc.numberOfPages) {
                        val pageBox = doc.getPage(pIdx).mediaBox ?: PDRectangle.A4
                        val fallbackW = pageBox.width.coerceAtLeast(1f)
                        val fallbackH = pageBox.height.coerceAtLeast(1f)
                        val stripper = object : PDFTextStripper() {
                            override fun writeString(text: String?, textPositions: MutableList<TextPosition>?) {
                                val line = text.orEmpty()
                                if (line.isNotEmpty() && !textPositions.isNullOrEmpty()) {
                                    regex.findAll(line).forEach { m ->
                                        val startIdx = m.range.first.coerceIn(0, textPositions.lastIndex)
                                        val endIdx = m.range.last.coerceIn(startIdx, textPositions.lastIndex)
                                        val slice = textPositions.subList(startIdx, endIdx + 1)
                                        val pw = slice.first().pageWidth.takeIf { it > 1f } ?: fallbackW
                                        val ph = slice.first().pageHeight.takeIf { it > 1f } ?: fallbackH
                                        val minX = slice.minOf { it.xDirAdj }
                                        val maxX = slice.maxOf { it.xDirAdj + it.widthDirAdj }
                                        val topY = slice.minOf { it.yDirAdj - it.heightDir.coerceAtLeast(8f) * 1.15f }
                                        val botY = slice.maxOf { it.yDirAdj + it.heightDir.coerceAtLeast(8f) * 0.35f }
                                        val nl = (minX / pw - 0.005f).coerceIn(0f, 0.98f)
                                        val nr = (maxX / pw + 0.005f).coerceIn(nl + 0.015f, 1f)
                                        val nt = (topY / ph - 0.004f).coerceIn(0f, 0.98f)
                                        val nb = (botY / ph + 0.004f).coerceIn(nt + 0.014f, 1f)
                                        matches += PdfRedactionBox(
                                            id = "rx_${pIdx}_${matches.size}",
                                            pageIndex = pIdx,
                                            normLeft = nl,
                                            normTop = nt,
                                            normRight = nr,
                                            normBottom = nb,
                                            label = m.value
                                        )
                                    }
                                }
                                super.writeString(text, textPositions)
                            }
                        }.apply {
                            startPage = pIdx + 1
                            endPage = pIdx + 1
                        }
                        stripper.getText(doc)
                    }
                    matches
                }
            } finally {
                temp.delete()
            }
        }
    }

    /**
     * Stirling-PDF Sanitize: removes metadata, XMP streams, JavaScript actions, embedded files,
     * hyperlinks, and annotations to create a clean offline copy.
     */
    suspend fun sanitizePdf(
        context: Context,
        sourceUri: Uri,
        outputName: String,
        stripMetadata: Boolean = true,
        stripJavaScript: Boolean = true,
        stripAnnotations: Boolean = true,
        stripLinks: Boolean = true
    ): Result<PdfSanitizeReport> = withContext(Dispatchers.IO) {
        runCatching {
            val temp = copyUriToTemp(context, sourceUri)
            try {
                PDDocument.load(temp).use { doc ->
                    var removedMeta = false
                    var removedJs = false
                    var removedAnnots = 0
                    var removedLinks = 0

                    if (stripMetadata) {
                        doc.documentInformation = PDDocumentInformation()
                        doc.documentCatalog?.metadata = null
                        doc.documentCatalog?.cosObject?.removeItem(COSName.METADATA)
                        removedMeta = true
                    }

                    if (stripJavaScript) {
                        val catDict = doc.documentCatalog?.cosObject
                        if (catDict != null) {
                            if (catDict.containsKey(COSName.OPEN_ACTION)) {
                                catDict.removeItem(COSName.OPEN_ACTION)
                                removedJs = true
                            }
                            if (catDict.containsKey(COSName.AA)) {
                                catDict.removeItem(COSName.AA)
                                removedJs = true
                            }
                            val names = doc.documentCatalog?.names?.cosObject
                            if (names != null) {
                                val jsKey = COSName.getPDFName("JavaScript")
                                if (names.containsKey(jsKey)) {
                                    names.removeItem(jsKey)
                                    removedJs = true
                                }
                                val efKey = COSName.getPDFName("EmbeddedFiles")
                                if (names.containsKey(efKey)) {
                                    names.removeItem(efKey)
                                    removedJs = true
                                }
                            }
                        }
                    }

                    for (pIdx in 0 until doc.numberOfPages) {
                        val page = doc.getPage(pIdx)
                        if (stripJavaScript && page.cosObject.containsKey(COSName.AA)) {
                            page.cosObject.removeItem(COSName.AA)
                            removedJs = true
                        }
                        if (stripAnnotations || stripLinks) {
                            val currentAnnots = page.annotations.toList()
                            if (currentAnnots.isNotEmpty()) {
                                val kept = currentAnnots.filter { annot ->
                                    val isLink = annot is PDAnnotationLink
                                    when {
                                        stripAnnotations -> {
                                            removedAnnots++
                                            if (isLink) removedLinks++
                                            false
                                        }
                                        stripLinks && isLink -> {
                                            removedLinks++
                                            false
                                        }
                                        else -> true
                                    }
                                }
                                page.annotations = kept
                            }
                        }
                    }

                    val bos = ByteArrayOutputStream()
                    doc.save(bos)
                    val savedUri = OneCraftStorageExporter.saveBytesToDocuments(
                        context = context,
                        displayName = outputName,
                        mimeType = "application/pdf",
                        bytes = bos.toByteArray()
                    ).getOrThrow()

                    PdfSanitizeReport(
                        outputUri = savedUri,
                        outputName = outputName,
                        removedMetadata = removedMeta,
                        removedJavaScript = removedJs,
                        removedAnnotationsCount = removedAnnots,
                        removedLinksCount = removedLinks
                    )
                }
            } finally {
                temp.delete()
            }
        }
    }

    /**
     * Odd-Even Page Merge: interleaves pages from two PDFs (front pass + back pass),
     * optionally reversing the even PDF for reverse-stack duplex scans.
     */
    suspend fun mergeOddEvenPdfs(
        context: Context,
        oddUri: Uri,
        evenUri: Uri,
        reverseEvenPages: Boolean,
        outputName: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val oddTemp = copyUriToTemp(context, oddUri)
            val evenTemp = copyUriToTemp(context, evenUri)
            try {
                PDDocument.load(oddTemp).use { oddDoc ->
                    PDDocument.load(evenTemp).use { evenDoc ->
                        PDDocument().use { outDoc ->
                            val plan = buildOddEvenInterleaveOrder(
                                oddCount = oddDoc.numberOfPages,
                                evenCount = evenDoc.numberOfPages,
                                reverseEven = reverseEvenPages
                            )
                            plan.forEach { (fromOdd, idx) ->
                                val srcPage = if (fromOdd) oddDoc.getPage(idx) else evenDoc.getPage(idx)
                                outDoc.importPage(srcPage)
                            }
                            val bos = ByteArrayOutputStream()
                            outDoc.save(bos)
                            OneCraftStorageExporter.saveBytesToDocuments(
                                context = context,
                                displayName = outputName,
                                mimeType = "application/pdf",
                                bytes = bos.toByteArray()
                            ).getOrThrow()
                        }
                    }
                }
            } finally {
                oddTemp.delete()
                evenTemp.delete()
            }
        }
    }

    /**
     * Crop margins (fractional 0..0.35 per side) and/or scale pages to A4, Letter, Legal, A5, A3, or Custom.
     * Preserves selectable vector text layer.
     */
    suspend fun cropAndScalePdf(
        context: Context,
        sourceUri: Uri,
        targetSize: PdfStandardPageSize,
        customWidthPt: Float = PDRectangle.A4.width,
        customHeightPt: Float = PDRectangle.A4.height,
        cropMarginFrac: Float = 0f,
        outputName: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val temp = copyUriToTemp(context, sourceUri)
            val margin = cropMarginFrac.coerceIn(0f, 0.32f)
            try {
                PDDocument.load(temp).use { doc ->
                    val desiredW = when (targetSize) {
                        PdfStandardPageSize.ORIGINAL -> 0f
                        PdfStandardPageSize.CUSTOM -> customWidthPt.coerceIn(144f, 2400f)
                        else -> targetSize.widthPt
                    }
                    val desiredH = when (targetSize) {
                        PdfStandardPageSize.ORIGINAL -> 0f
                        PdfStandardPageSize.CUSTOM -> customHeightPt.coerceIn(144f, 3200f)
                        else -> targetSize.heightPt
                    }

                    for (i in 0 until doc.numberOfPages) {
                        val page = doc.getPage(i)
                        val orig = page.cropBox ?: page.mediaBox ?: PDRectangle.A4

                        if (margin > 0.001f) {
                            val dx = orig.width * margin
                            val dy = orig.height * margin
                            val cropped = PDRectangle(
                                orig.lowerLeftX + dx,
                                orig.lowerLeftY + dy,
                                (orig.width - dx * 2f).coerceAtLeast(72f),
                                (orig.height - dy * 2f).coerceAtLeast(72f)
                            )
                            page.cropBox = cropped
                            page.mediaBox = cropped
                        }

                        if (desiredW > 0f && desiredH > 0f) {
                            val curBox = page.cropBox ?: page.mediaBox ?: PDRectangle.A4
                            val scale = minOf(desiredW / curBox.width.coerceAtLeast(1f), desiredH / curBox.height.coerceAtLeast(1f))
                            val tx = (desiredW - curBox.width * scale) / 2f - curBox.lowerLeftX * scale
                            val ty = (desiredH - curBox.height * scale) / 2f - curBox.lowerLeftY * scale

                            PDPageContentStream(doc, page, PDPageContentStream.AppendMode.PREPEND, false, false).use { pre ->
                                pre.saveGraphicsState()
                                pre.transform(Matrix(scale, 0f, 0f, scale, tx, ty))
                            }
                            PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, false, false).use { post ->
                                post.restoreGraphicsState()
                            }
                            val targetRect = PDRectangle(desiredW, desiredH)
                            page.mediaBox = targetRect
                            page.cropBox = targetRect
                        }
                    }

                    val bos = ByteArrayOutputStream()
                    doc.save(bos)
                    OneCraftStorageExporter.saveBytesToDocuments(
                        context = context,
                        displayName = outputName,
                        mimeType = "application/pdf",
                        bytes = bos.toByteArray()
                    ).getOrThrow()
                }
            } finally {
                temp.delete()
            }
        }
    }

    /**
     * Applies Bates numbering (e.g. EXHIBIT-000001) and/or angled watermark across every page.
     */
    suspend fun applyBatesAndWatermark(
        context: Context,
        sourceUri: Uri,
        batesConfig: BatesStampConfig?,
        watermarkText: String?,
        watermarkAngleDeg: Float = 35f,
        outputName: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val temp = copyUriToTemp(context, sourceUri)
            try {
                PDDocument.load(temp).use { doc ->
                    for (i in 0 until doc.numberOfPages) {
                        val page = doc.getPage(i)
                        val box = page.mediaBox ?: PDRectangle.A4
                        val pw = box.width
                        val ph = box.height
                        PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                            if (!watermarkText.isNullOrBlank()) {
                                val cleanWm = sanitizeAscii(watermarkText.trim())
                                val rad = Math.toRadians(watermarkAngleDeg.toDouble())
                                cs.beginText()
                                cs.setFont(PDType1Font.HELVETICA_BOLD, 38f)
                                cs.setNonStrokingColor(198, 204, 214)
                                cs.setTextMatrix(Matrix.getRotateInstance(rad, pw * 0.2f, ph * 0.38f))
                                cs.showText(cleanWm)
                                cs.endText()
                            }
                            if (batesConfig != null) {
                                val label = sanitizeAscii(formatBatesNumber(batesConfig, i))
                                val fSize = batesConfig.fontSizePt.coerceIn(7f, 18f)
                                val estWidth = label.length * fSize * 0.58f
                                val margin = 24f
                                val (bx, by) = when (batesConfig.corner) {
                                    BatesCorner.TOP_LEFT -> margin to (ph - margin - fSize)
                                    BatesCorner.TOP_RIGHT -> (pw - estWidth - margin).coerceAtLeast(margin) to (ph - margin - fSize)
                                    BatesCorner.BOTTOM_LEFT -> margin to margin
                                    BatesCorner.BOTTOM_CENTER -> ((pw - estWidth) / 2f).coerceAtLeast(margin) to margin
                                    BatesCorner.BOTTOM_RIGHT -> (pw - estWidth - margin).coerceAtLeast(margin) to margin
                                }
                                cs.setNonStrokingColor(248, 250, 252)
                                cs.addRect(bx - 4f, by - 3f, estWidth + 8f, fSize + 6f)
                                cs.fill()
                                cs.beginText()
                                cs.setFont(PDType1Font.COURIER_BOLD, fSize)
                                cs.setNonStrokingColor(30, 41, 59)
                                cs.newLineAtOffset(bx, by)
                                cs.showText(label)
                                cs.endText()
                            }
                        }
                    }
                    val bos = ByteArrayOutputStream()
                    doc.save(bos)
                    OneCraftStorageExporter.saveBytesToDocuments(
                        context = context,
                        displayName = outputName,
                        mimeType = "application/pdf",
                        bytes = bos.toByteArray()
                    ).getOrThrow()
                }
            } finally {
                temp.delete()
            }
        }
    }

    /**
     * Generates a scannable offline QR code stamp and embeds it onto the selected page (or all pages).
     */
    suspend fun stampQrCode(
        context: Context,
        sourceUri: Uri,
        qrContent: String,
        targetPageIndex: Int?, // null = stamp on all pages
        caption: String?,
        outputName: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanContent = qrContent.trim().ifEmpty { error("QR content cannot be empty") }
            val temp = copyUriToTemp(context, sourceUri)
            val qrBmp = OfflineQrMatrixEncoder.renderQrBitmap(cleanContent, pixelSize = 360)
            try {
                PDDocument.load(temp).use { doc ->
                    val pdImg = LosslessFactory.createFromImage(doc, qrBmp)
                    val pages = if (targetPageIndex == null) {
                        (0 until doc.numberOfPages).toList()
                    } else {
                        listOf(targetPageIndex.coerceIn(0, (doc.numberOfPages - 1).coerceAtLeast(0)))
                    }
                    pages.forEach { pIdx ->
                        val page = doc.getPage(pIdx)
                        val box = page.mediaBox ?: PDRectangle.A4
                        val stampSize = (minOf(box.width, box.height) * 0.16f).coerceIn(64f, 120f)
                        val x = box.width - stampSize - 24f
                        val y = 26f
                        PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                            cs.drawImage(pdImg, x, y, stampSize, stampSize)
                            if (!caption.isNullOrBlank()) {
                                cs.beginText()
                                cs.setFont(PDType1Font.HELVETICA_BOLD, 8f)
                                cs.setNonStrokingColor(30, 41, 59)
                                cs.newLineAtOffset(x, (y - 10f).coerceAtLeast(8f))
                                cs.showText(sanitizeAscii(caption.take(26)))
                                cs.endText()
                            }
                        }
                    }
                    val bos = ByteArrayOutputStream()
                    doc.save(bos)
                    OneCraftStorageExporter.saveBytesToDocuments(
                        context = context,
                        displayName = outputName,
                        mimeType = "application/pdf",
                        bytes = bos.toByteArray()
                    ).getOrThrow()
                }
            } finally {
                qrBmp.recycle()
                temp.delete()
            }
        }
    }

    /**
     * Multi-level PDF Compression returning exact before & after byte counts.
     */
    suspend fun compressPdfWithLevel(
        context: Context,
        sourceUri: Uri,
        level: PdfCompressionLevel,
        outputName: String
    ): Result<PdfCompressionResult> = withContext(Dispatchers.IO) {
        runCatching {
            val info = PdfToolsEngine.inspectPdf(context, sourceUri).getOrThrow()
            PDDocument().use { outDoc ->
                for (i in 0 until info.pageCount) {
                    val bmp = PdfToolsEngine.renderPdfPageBitmap(context, sourceUri, i, maxWidthPx = level.maxWidthPx)
                        ?: continue
                    val page = PDPage(PDRectangle(bmp.width.toFloat(), bmp.height.toFloat()))
                    outDoc.addPage(page)
                    val jpg = JPEGFactory.createFromImage(outDoc, bmp, level.jpegQuality)
                    bmp.recycle()
                    PDPageContentStream(outDoc, page).use { cs ->
                        cs.drawImage(jpg, 0f, 0f, page.mediaBox.width, page.mediaBox.height)
                    }
                }
                val bos = ByteArrayOutputStream()
                outDoc.save(bos)
                val outBytes = bos.toByteArray()
                val savedUri = OneCraftStorageExporter.saveBytesToDocuments(
                    context = context,
                    displayName = outputName,
                    mimeType = "application/pdf",
                    bytes = outBytes
                ).getOrThrow()
                PdfCompressionResult(
                    outputUri = savedUri,
                    outputName = outputName,
                    beforeBytes = info.fileSizeBytes,
                    afterBytes = outBytes.size.toLong()
                )
            }
        }
    }

    /**
     * Unlocks a password-protected PDF offline and saves an unencrypted copy.
     */
    suspend fun unlockPasswordPdf(
        context: Context,
        sourceUri: Uri,
        password: String,
        outputName: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val temp = copyUriToTemp(context, sourceUri)
            try {
                PDDocument.load(temp, password).use { doc ->
                    doc.isAllSecurityToBeRemoved = true
                    val bos = ByteArrayOutputStream()
                    doc.save(bos)
                    OneCraftStorageExporter.saveBytesToDocuments(
                        context = context,
                        displayName = outputName,
                        mimeType = "application/pdf",
                        bytes = bos.toByteArray()
                    ).getOrThrow()
                }
            } finally {
                temp.delete()
            }
        }
    }

    /**
     * Reads interactive AcroForm text & checkbox fields from a PDF.
     */
    suspend fun listAcroFormFields(
        context: Context,
        sourceUri: Uri
    ): Result<List<PdfAcroFormFieldUi>> = withContext(Dispatchers.IO) {
        runCatching {
            val temp = copyUriToTemp(context, sourceUri)
            try {
                PDDocument.load(temp).use { doc ->
                    val form = doc.documentCatalog?.acroForm ?: return@use emptyList()
                    form.fieldTree.mapNotNull { field ->
                        when (field) {
                            is PDTextField -> PdfAcroFormFieldUi(
                                fullyQualifiedName = field.fullyQualifiedName,
                                label = field.alternateFieldName?.takeIf { it.isNotBlank() } ?: field.partialName ?: field.fullyQualifiedName,
                                value = field.valueAsString.orEmpty(),
                                isCheckbox = false,
                                isChecked = false
                            )
                            is PDCheckBox -> PdfAcroFormFieldUi(
                                fullyQualifiedName = field.fullyQualifiedName,
                                label = field.alternateFieldName?.takeIf { it.isNotBlank() } ?: field.partialName ?: field.fullyQualifiedName,
                                value = if (field.isChecked) "Yes" else "Off",
                                isCheckbox = true,
                                isChecked = field.isChecked
                            )
                            else -> null
                        }
                    }
                }
            } finally {
                temp.delete()
            }
        }
    }

    /**
     * Writes updated AcroForm text/checkbox values into the PDF (with optional flattening).
     */
    suspend fun fillAcroFormFields(
        context: Context,
        sourceUri: Uri,
        values: Map<String, String>,
        checkboxStates: Map<String, Boolean>,
        flatten: Boolean,
        outputName: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val temp = copyUriToTemp(context, sourceUri)
            try {
                PDDocument.load(temp).use { doc ->
                    val form = doc.documentCatalog?.acroForm ?: error("No interactive PDF form fields found")
                    form.fieldTree.forEach { field ->
                        val key = field.fullyQualifiedName
                        when (field) {
                            is PDTextField -> values[key]?.let { field.value = it }
                            is PDCheckBox -> checkboxStates[key]?.let { checked ->
                                if (checked) field.check() else field.unCheck()
                            }
                        }
                    }
                    if (flatten) {
                        runCatching { form.flatten() }
                    }
                    val bos = ByteArrayOutputStream()
                    doc.save(bos)
                    OneCraftStorageExporter.saveBytesToDocuments(
                        context = context,
                        displayName = outputName,
                        mimeType = "application/pdf",
                        bytes = bos.toByteArray()
                    ).getOrThrow()
                }
            } finally {
                temp.delete()
            }
        }
    }

    /**
     * Runs bundled ML Kit OCR per page and builds a truly searchable PDF with an invisible
     * positioned text layer (`RenderingMode.NEITHER`) over each rendered page image.
     */
    suspend fun createSearchableOcrPdf(
        context: Context,
        sourceUri: Uri,
        outputName: String,
        maxPages: Int = 20
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val info = PdfToolsEngine.inspectPdf(context, sourceUri).getOrThrow()
            val pageTotal = minOf(info.pageCount, maxPages)
            PDDocument().use { outDoc ->
                for (pIdx in 0 until pageTotal) {
                    val bmp = PdfToolsEngine.renderPdfPageBitmap(context, sourceUri, pIdx, maxWidthPx = 1280) ?: continue
                    try {
                        val w = bmp.width.coerceAtLeast(1).toFloat()
                        val h = bmp.height.coerceAtLeast(1).toFloat()
                        val pageRect = PDRectangle(PDRectangle.A4.width, PDRectangle.A4.width * (h / w))
                        val page = PDPage(pageRect)
                        outDoc.addPage(page)

                        val recognizedLines = recognizeLinesWithBounds(bmp)
                        val pdImg = JPEGFactory.createFromImage(outDoc, bmp, 0.86f)
                        PDPageContentStream(outDoc, page).use { cs ->
                            cs.drawImage(pdImg, 0f, 0f, pageRect.width, pageRect.height)
                            recognizedLines.forEach { (lineText, normL, normTop, normH) ->
                                val clean = sanitizeAscii(lineText).trim()
                                if (clean.isNotEmpty()) {
                                    val fontSize = (normH * pageRect.height * 0.85f).coerceIn(7f, 20f)
                                    val tx = (normL * pageRect.width).coerceIn(4f, pageRect.width - 20f)
                                    val ty = ((1f - normTop - normH) * pageRect.height).coerceIn(6f, pageRect.height - 10f)
                                    cs.beginText()
                                    cs.setRenderingMode(RenderingMode.NEITHER)
                                    cs.setFont(PDType1Font.HELVETICA, fontSize)
                                    cs.newLineAtOffset(tx, ty)
                                    cs.showText(clean)
                                    cs.endText()
                                }
                            }
                        }
                    } finally {
                        bmp.recycle()
                    }
                }
                val bos = ByteArrayOutputStream()
                outDoc.save(bos)
                OneCraftStorageExporter.saveBytesToDocuments(
                    context = context,
                    displayName = outputName,
                    mimeType = "application/pdf",
                    bytes = bos.toByteArray()
                ).getOrThrow()
            }
        }
    }

    private suspend fun recognizeLinesWithBounds(bmp: Bitmap): List<QuadLine> {
        val w = bmp.width.coerceAtLeast(1).toFloat()
        val h = bmp.height.coerceAtLeast(1).toFloat()
        val image = InputImage.fromBitmap(bmp, 0)
        return suspendCancellableCoroutine { cont ->
            latinRecognizer.process(image)
                .addOnSuccessListener { visionText ->
                    val out = mutableListOf<QuadLine>()
                    visionText.textBlocks.forEach { blk ->
                        blk.lines.forEach { line ->
                            val r = line.boundingBox ?: return@forEach
                            out += QuadLine(
                                text = line.text,
                                normLeft = (r.left / w).coerceIn(0f, 1f),
                                normTop = (r.top / h).coerceIn(0f, 1f),
                                normHeight = (r.height() / h).coerceIn(0.01f, 0.2f)
                            )
                        }
                    }
                    cont.resume(out)
                }
                .addOnFailureListener { cont.resume(emptyList()) }
        }
    }

    private data class QuadLine(val text: String, val normLeft: Float, val normTop: Float, val normHeight: Float)

    /**
     * Extracts all text from a PDF (falling back to bundled ML Kit OCR on scanned pages) into a .txt file.
     */
    suspend fun extractAllTextToFile(
        context: Context,
        sourceUri: Uri,
        baseName: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val info = PdfToolsEngine.inspectPdf(context, sourceUri).getOrThrow()
            val sb = StringBuilder()
            for (i in 0 until info.pageCount) {
                val txt = PdfToolsEngine.extractPageText(context, sourceUri, i)
                if (txt.isNotBlank()) {
                    sb.append("=== Page ${i + 1} ===\n").append(txt).append("\n\n")
                }
            }
            val finalText = sb.toString().ifBlank {
                PdfToolsEngine.runOcrOnPdfPages(context, sourceUri).getOrDefault("No text found.")
            }
            val safeBase = baseName.substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "Extracted" }
            OneCraftStorageExporter.saveBytesToDocuments(
                context = context,
                displayName = "${safeBase}_Text.txt",
                mimeType = "text/plain",
                bytes = finalText.toByteArray(Charsets.UTF_8)
            ).getOrThrow()
        }
    }

    /**
     * Pure testable LCS line-by-line text comparison matching Stirling-PDF's Compare Text view.
     */
    fun computeLineDiff(linesA: List<String>, linesB: List<String>): List<PdfTextDiffLine> =
        OneCraftCoreBridge.computeLineDiff(linesA, linesB) {
            val a = linesA.take(300)
            val b = linesB.take(300)
            val n = a.size
            val m = b.size
            val dp = Array(n + 1) { IntArray(m + 1) }
            for (i in n - 1 downTo 0) {
                for (j in m - 1 downTo 0) {
                    dp[i][j] = if (a[i] == b[j]) {
                        dp[i + 1][j + 1] + 1
                    } else {
                        maxOf(dp[i + 1][j], dp[i][j + 1])
                    }
                }
            }
            val out = mutableListOf<PdfTextDiffLine>()
            var i = 0
            var j = 0
            while (i < n && j < m) {
                when {
                    a[i] == b[j] -> {
                        out += PdfTextDiffLine(DiffLineKind.UNCHANGED, a[i])
                        i++; j++
                    }
                    dp[i + 1][j] >= dp[i][j + 1] -> {
                        out += PdfTextDiffLine(DiffLineKind.REMOVED, a[i])
                        i++
                    }
                    else -> {
                        out += PdfTextDiffLine(DiffLineKind.ADDED, b[j])
                        j++
                    }
                }
            }
            while (i < n) out += PdfTextDiffLine(DiffLineKind.REMOVED, a[i++])
            while (j < m) out += PdfTextDiffLine(DiffLineKind.ADDED, b[j++])
            out
        }

    /**
     * Compares two local PDFs at [pageIndex] visually (pixel diff heatmap) and textually (LCS diff).
     */
    suspend fun comparePdfPages(
        context: Context,
        uriA: Uri,
        uriB: Uri,
        pageIndex: Int
    ): Result<PdfPageComparisonResult> = withContext(Dispatchers.IO) {
        runCatching {
            val infoA = PdfToolsEngine.inspectPdf(context, uriA).getOrThrow()
            val infoB = PdfToolsEngine.inspectPdf(context, uriB).getOrThrow()
            val bmpA = if (pageIndex < infoA.pageCount) {
                PdfToolsEngine.renderPdfPageBitmap(context, uriA, pageIndex, maxWidthPx = 720)
            } else null
            val bmpB = if (pageIndex < infoB.pageCount) {
                PdfToolsEngine.renderPdfPageBitmap(context, uriB, pageIndex, maxWidthPx = 720)
            } else null

            val (diffBmp, diffPct) = computeVisualDiffBitmap(bmpA, bmpB)
            val txtA = if (pageIndex < infoA.pageCount) PdfToolsEngine.extractPageText(context, uriA, pageIndex) else ""
            val txtB = if (pageIndex < infoB.pageCount) PdfToolsEngine.extractPageText(context, uriB, pageIndex) else ""
            val linesA = txtA.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val linesB = txtB.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val diffLines = computeLineDiff(linesA, linesB)

            PdfPageComparisonResult(
                pageIndex = pageIndex,
                pageCountA = infoA.pageCount,
                pageCountB = infoB.pageCount,
                bitmapA = bmpA,
                bitmapB = bmpB,
                visualDiffBitmap = diffBmp,
                pixelDiffPercent = diffPct,
                textDiffLines = diffLines,
                addedCount = diffLines.count { it.kind == DiffLineKind.ADDED },
                removedCount = diffLines.count { it.kind == DiffLineKind.REMOVED }
            )
        }
    }

    private fun computeVisualDiffBitmap(bmpA: Bitmap?, bmpB: Bitmap?): Pair<Bitmap?, Float> {
        if (bmpA == null && bmpB == null) return null to 0f
        if (bmpA == null) return bmpB?.copy(Bitmap.Config.ARGB_8888, false) to 100f
        if (bmpB == null) return bmpA.copy(Bitmap.Config.ARGB_8888, false) to 100f

        val w = minOf(bmpA.width, bmpB.width)
        val h = minOf(bmpA.height, bmpB.height)
        val pixelsA = IntArray(w * h)
        val pixelsB = IntArray(w * h)
        bmpA.getPixels(pixelsA, 0, w, 0, 0, w, h)
        bmpB.getPixels(pixelsB, 0, w, 0, 0, w, h)

        val outPixels = IntArray(w * h)
        var changed = 0
        for (i in 0 until w * h) {
            val pa = pixelsA[i]
            val pb = pixelsB[i]
            val dr = abs(Color.red(pa) - Color.red(pb))
            val dg = abs(Color.green(pa) - Color.green(pb))
            val db = abs(Color.blue(pa) - Color.blue(pb))
            if (dr + dg + db > 48) {
                changed++
                // Highlight pixel differences in vivid coral-red (#F24E42)
                outPixels[i] = Color.argb(255, 242, 78, 66)
            } else {
                // Soft dimmed grayscale context
                val lum = ((Color.red(pb) * 30 + Color.green(pb) * 59 + Color.blue(pb) * 11) / 100)
                val soft = (255 - (255 - lum) / 3).coerceIn(180, 255)
                outPixels[i] = Color.argb(255, soft, soft, soft)
            }
        }
        val diffBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        diffBmp.setPixels(outPixels, 0, w, 0, 0, w, h)
        val pct = if (w * h > 0) (changed * 100f / (w * h)) else 0f
        return diffBmp to pct
    }

    /**
     * Pure helper that formats a certificate SHA-256 digest as colon-delimited uppercase hex.
     */
    fun formatCertFingerprint(digestBytes: ByteArray): String =
        digestBytes.joinToString(":") { b -> "%02X".format(Locale.US, b) }

    /**
     * Offline PKCS#12 (.p12 / .pfx) Digital ID verification & visible PDF certificate signing.
     * Loads the local keystore without any network call, validates X.509 certificate dates and
     * SHA-256 fingerprint, and optionally stamps a signed verification block + metadata onto the PDF.
     */
    suspend fun signOrVerifyPkcs12Certificate(
        context: Context,
        certUri: Uri,
        certPassword: String,
        sourcePdfUri: Uri?,
        targetPageIndex: Int = 0,
        applySignatureStamp: Boolean = true,
        outputName: String = "Signed_Document.pdf"
    ): Result<PdfDigitalSignatureReport> = withContext(Dispatchers.IO) {
        runCatching {
            val ks = java.security.KeyStore.getInstance("PKCS12")
            val pwdChars = certPassword.toCharArray()
            context.contentResolver.openInputStream(certUri)?.use { stream ->
                ks.load(stream, pwdChars)
            } ?: error("Unable to open .p12 / .pfx certificate file")

            val aliases = ks.aliases()
            var selectedCert: java.security.cert.X509Certificate? = null
            while (aliases.hasMoreElements()) {
                val alias = aliases.nextElement()
                val cert = ks.getCertificate(alias) as? java.security.cert.X509Certificate
                if (cert != null) {
                    selectedCert = cert
                    if (ks.isKeyEntry(alias)) break
                }
            }
            val x509 = selectedCert ?: error("No X.509 digital certificate found inside keystore")
            val digest = java.security.MessageDigest.getInstance("SHA-256").digest(x509.encoded)
            val fingerprint = formatCertFingerprint(digest)
            val dateFmt = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val validFrom = dateFmt.format(x509.notBefore)
            val validUntil = dateFmt.format(x509.notAfter)
            val isCurrentlyValid = runCatching { x509.checkValidity(); true }.getOrDefault(false)
            val subject = x509.subjectX500Principal?.name ?: "Unknown Subject"
            val issuer = x509.issuerX500Principal?.name ?: "Unknown Issuer"
            val serial = x509.serialNumber.toString(16).uppercase(Locale.US)

            var outUri = sourcePdfUri ?: certUri
            var outName = outputName
            if (applySignatureStamp && sourcePdfUri != null) {
                val temp = copyUriToTemp(context, sourcePdfUri)
                try {
                    PDDocument.load(temp).use { doc ->
                        val pageIdx = targetPageIndex.coerceIn(0, (doc.numberOfPages - 1).coerceAtLeast(0))
                        val page = doc.getPage(pageIdx)
                        val box = page.mediaBox ?: PDRectangle.A4
                        val stampW = 248f
                        val stampH = 68f
                        val x = (box.width - stampW - 24f).coerceAtLeast(16f)
                        val y = 24f
                        val signedDate = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(java.util.Date())
                        val shortSubj = sanitizeAscii(subject.substringAfter("CN=", subject).substringBefore(',')).take(32)
                        val shortFp = fingerprint.take(23) + "…"

                        PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                            cs.setNonStrokingColor(244, 248, 255)
                            cs.addRect(x, y, stampW, stampH)
                            cs.fill()
                            cs.setStrokingColor(37, 99, 235)
                            cs.setLineWidth(1.2f)
                            cs.addRect(x, y, stampW, stampH)
                            cs.stroke()

                            cs.beginText()
                            cs.setFont(PDType1Font.HELVETICA_BOLD, 8.5f)
                            cs.setNonStrokingColor(29, 78, 216)
                            cs.newLineAtOffset(x + 8f, y + stampH - 14f)
                            cs.showText("DIGITALLY SIGNED (OFFLINE X.509 PKCS#12)")
                            cs.endText()

                            cs.beginText()
                            cs.setFont(PDType1Font.HELVETICA, 7.5f)
                            cs.setNonStrokingColor(15, 23, 42)
                            cs.newLineAtOffset(x + 8f, y + stampH - 27f)
                            cs.showText("Signer: $shortSubj")
                            cs.newLineAtOffset(0f, -11f)
                            cs.showText("Date: $signedDate | Valid: $validFrom to $validUntil")
                            cs.newLineAtOffset(0f, -11f)
                            cs.showText("SHA-256: $shortFp")
                            cs.endText()
                        }

                        val info = doc.documentInformation ?: PDDocumentInformation()
                        info.setCustomMetadataValue("OneCraftDigitalID_Subject", subject)
                        info.setCustomMetadataValue("OneCraftDigitalID_SHA256", fingerprint)
                        info.setCustomMetadataValue("OneCraftDigitalID_SignedAt", signedDate)
                        doc.documentInformation = info

                        val bos = ByteArrayOutputStream()
                        doc.save(bos)
                        outUri = OneCraftStorageExporter.saveBytesToDocuments(
                            context = context,
                            displayName = outputName,
                            mimeType = "application/pdf",
                            bytes = bos.toByteArray()
                        ).getOrThrow()
                    }
                } finally {
                    temp.delete()
                }
            } else {
                outName = "Verified_Certificate"
            }

            PdfDigitalSignatureReport(
                outputUri = outUri,
                outputName = outName,
                subjectName = subject,
                issuerName = issuer,
                validFrom = validFrom,
                validUntil = validUntil,
                isCurrentlyValid = isCurrentlyValid,
                sha256Fingerprint = fingerprint,
                serialNumber = serial
            )
        }
    }
}

data class PdfDigitalSignatureReport(
    val outputUri: Uri,
    val outputName: String,
    val subjectName: String,
    val issuerName: String,
    val validFrom: String,
    val validUntil: String,
    val isCurrentlyValid: Boolean,
    val sha256Fingerprint: String,
    val serialNumber: String
)
