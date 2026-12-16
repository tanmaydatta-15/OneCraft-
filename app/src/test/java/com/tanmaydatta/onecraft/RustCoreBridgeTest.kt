package com.tanmaydatta.onecraft

import com.tanmaydatta.onecraft.docs.BatesStampConfig
import com.tanmaydatta.onecraft.docs.MathExpressionSolver
import com.tanmaydatta.onecraft.docs.OfflineQrMatrixEncoder
import com.tanmaydatta.onecraft.docs.StirlingPdfEngine
import com.tanmaydatta.onecraft.metadata.LyricsTransliterator
import com.tanmaydatta.onecraft.metadata.SmartTitleCleaner
import com.tanmaydatta.onecraft.nativecore.NativeCodecRadarInput
import com.tanmaydatta.onecraft.nativecore.NativeDocumentDedupKey
import com.tanmaydatta.onecraft.nativecore.NativeMediaSearchInput
import com.tanmaydatta.onecraft.nativecore.NativeStorageAnalyticsInput
import com.tanmaydatta.onecraft.nativecore.NativeVideoConvertRequest
import com.tanmaydatta.onecraft.nativecore.OneCraftCoreBridge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RustCoreBridgeTest {

    @Test
    fun coreBridge_exposesNineCrateRustWorkspaceAndVersion() {
        val modules = OneCraftCoreBridge.coreModules()
        assertEquals(9, modules.size)
        assertTrue(OneCraftCoreBridge.coreVersion().contains("4.1.0"))
        assertEquals(
            setOf(
                "onecraft-types",
                "onecraft-pdf",
                "onecraft-office",
                "onecraft-notes",
                "onecraft-media",
                "onecraft-browser",
                "onecraft-storage",
                "onecraft-app-state",
                "onecraft-core"
            ),
            modules.map { it.id }.toSet()
        )
        assertTrue(modules.all { it.path.startsWith("crates/onecraft-") })
    }

    @Test
    fun coreBridge_mediaValidationMagicSha256FuzzyRankAndCodecScore() {
        val mp4Header = byteArrayOf(0, 0, 0, 0x18, 'f'.code.toByte(), 't'.code.toByte(), 'y'.code.toByte(), 'p'.code.toByte(), 'i'.code.toByte(), 's'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte())
        assertEquals("MP4/ISOBMFF", OneCraftCoreBridge.detectMagicContainer(mp4Header))
        assertTrue(OneCraftCoreBridge.validateMediaCandidate("video.mp4", mp4Header, 500_000L, 10_000L))
        assertFalse(OneCraftCoreBridge.validateMediaCandidate("fake.mp4", "<!DOCTYPE html>".toByteArray(), 500_000L, 10_000L))

        val hash = OneCraftCoreBridge.sha256Hex("onecraft-rust")
        assertEquals(64, hash.length)
        assertTrue(OneCraftCoreBridge.verifySha256("onecraft-rust".toByteArray(), hash.uppercase()))

        val ranked = OneCraftCoreBridge.rankMediaQuery(
            "starboy",
            listOf(
                NativeMediaSearchInput("1", "Starboy", "The Weeknd"),
                NativeMediaSearchInput("2", "Blinding Lights", "The Weeknd")
            )
        )
        assertEquals(1, ranked.size)
        assertEquals("1", ranked.first().id)

        val av1Score = OneCraftCoreBridge.scoreHardwareCodec("AV1", isHardware = true, maxHeight = 2160)
        assertEquals(100, av1Score.score)
        assertEquals("Flagship", av1Score.tier)
    }

    @Test
    fun coreBridge_lrcParserTransliteratorAndTitleCleaner() {
        val parsed = OneCraftCoreBridge.parseLrc("[00:15.50]Line Two\n[00:02.00]Line One")
        assertEquals(2, parsed.size)
        assertEquals(2_000L, parsed[0].timeMs)
        assertEquals("Line One", parsed[0].text)
        assertEquals(15_500L, parsed[1].timeMs)

        assertTrue(LyricsTransliterator.hasNonLatinScript("사랑"))
        assertEquals("sarang", LyricsTransliterator.romanize("사랑"))
        assertEquals(
            "Avengers Endgame",
            SmartTitleCleaner.clean("(Movies4u.Foo).Avengers.Endgame.2019.1080p.HEVC.mkv")
        )

        val vtt = OneCraftCoreBridge.convertSrtToWebVtt("1\n00:00:01,250 --> 00:00:04,500\nHello OneCraft")
        assertTrue(vtt.startsWith("WEBVTT"))
        assertTrue(vtt.contains("00:00:01.250 --> 00:00:04.500"))
    }

    @Test
    fun coreBridge_pdfRangesInspectorBatesQrAndOfficeXml() {
        assertEquals(listOf(0, 1, 2, 4, 7, 8, 9), OneCraftCoreBridge.parsePageRanges("1-3, 5, 10-8", 12))
        val fakePdf = "%PDF-1.7\n1 0 obj << /Type /Pages /Count 2 >> endobj\n2 0 obj << /Type /Page >> endobj\n3 0 obj << /Type /Page >> endobj\n%%EOF".toByteArray()
        val pdfInfo = OneCraftCoreBridge.inspectPdfHeaderBytes(fakePdf)
        assertTrue(pdfInfo.validPdf)
        assertEquals("1.7", pdfInfo.version)
        assertEquals(2, pdfInfo.estimatedPages)
        assertTrue(pdfInfo.hasEof)
        assertFalse(pdfInfo.encrypted)

        assertEquals(50.0, MathExpressionSolver.evaluate("2 + 3 * 4^2")!!, 1e-6)
        assertEquals("Total: 15 * 4 = 60", MathExpressionSolver.solveAllLines("Total: 15 * 4 ="))
        assertEquals(60.0, OneCraftCoreBridge.evaluateSpreadsheetFormula("=SUM(A1:A3)", mapOf("A1" to 10.0, "A2" to 20.0, "A3" to 30.0))!!, 1e-6)
        assertEquals("DOC-000001", StirlingPdfEngine.formatBatesNumber(BatesStampConfig(), 0))
        val qr = OfflineQrMatrixEncoder.encode("OneCraft Rust Core")
        assertTrue(qr.size in setOf(25, 29, 33))

        val pptxXml = OneCraftCoreBridge.buildPptxSlideXml("Q4 & Launch", listOf("Rust Core"))
        assertTrue(pptxXml.contains("""y="457200""""))
        assertTrue(pptxXml.contains("""y="1828800""""))
        assertTrue(pptxXml.contains("Q4 &amp; Launch"))

        val docxXml = OneCraftCoreBridge.buildDocxXml("OneCraft", listOf("Offline <DOCX>"))
        assertTrue(docxXml.contains("Offline &lt;DOCX&gt;"))

        val xlsxXml = OneCraftCoreBridge.buildXlsxSheetXml(listOf(listOf("Item", "10", "=SUM(B1:B1)")))
        assertTrue(xlsxXml.contains("""<c r="A1" t="inlineStr"><is><t>Item</t></is></c>"""))
        assertTrue(xlsxXml.contains("""<c r="B1"><v>10</v></c>"""))
        assertTrue(xlsxXml.contains("""<c r="C1"><f>SUM(B1:B1)</f></c>"""))
    }

    @Test
    fun coreBridge_browserTrackerStorageDedupAndSummarizer() {
        assertEquals("https://example.com", OneCraftCoreBridge.normalizeBrowserUrl("example.com", "Google"))
        assertEquals("https://duckduckgo.com/?q=rust+android", OneCraftCoreBridge.normalizeBrowserUrl("rust android", "DuckDuckGo"))
        assertTrue(OneCraftCoreBridge.isBlockedTrackerHost("pagead2.googlesyndication.com"))
        assertFalse(OneCraftCoreBridge.isBlockedTrackerHost("github.com"))
        assertEquals(
            "https://example.com/watch?v=123",
            OneCraftCoreBridge.stripTrackingParams("https://example.com/watch?v=123&utm_source=x&fbclid=abc&si=999")
        )
        assertEquals("PdfCraft", OneCraftCoreBridge.resolveDeepLinkRoute("/storage/emulated/0/Docs/report.pdf", "application/pdf"))
        assertEquals("Browser", OneCraftCoreBridge.resolveDeepLinkRoute("https://github.com/tanmaydatta-15/OneCraft-"))
        assertEquals("VideoPlayer", OneCraftCoreBridge.resolveDeepLinkRoute("/movies/demo.mkv", "video/x-matroska"))

        assertEquals("PDF", OneCraftCoreBridge.classifyDocumentExtension("spec.pdf").category)
        assertEquals("EXCEL", OneCraftCoreBridge.classifyDocumentExtension("budget.xlsx").category)
        val kept = OneCraftCoreBridge.deduplicateDocumentKeys(
            listOf(
                NativeDocumentDedupKey("old", "/storage/emulated/0/Download/Spec.pdf", "Spec.pdf", 4096L, 100L),
                NativeDocumentDedupKey("new", "/storage/emulated/0/Download/Spec.pdf", "Spec.pdf", 4096L, 200L),
                NativeDocumentDedupKey("sheet", "/storage/emulated/0/Documents/Budget.xlsx", "Budget.xlsx", 8192L, 150L)
            )
        )
        assertEquals(listOf("new", "sheet"), kept)

        val sample = """
            OneCraft runs completely offline on Android with zero accounts or cloud servers.
            The unified Rust core accelerates PDF Bates numbering, spreadsheet formulas, and media validation.
            Media3 provides hardware-accelerated video playback with subtitles and Picture-in-Picture support.
            PdfCraft lets users edit text boxes, redact sensitive lines, and sign documents with PKCS12 certificates.
        """.trimIndent()
        val summary = OneCraftCoreBridge.summarizeTextOffline(sample, maxBullets = 2)
        assertEquals(2, summary.bullets.size)
        assertTrue(summary.headline.isNotBlank())
        assertTrue(summary.keywords.isNotEmpty())
        assertTrue(summary.sentenceCount >= 4)

        val fp = StirlingPdfEngine.formatCertFingerprint(byteArrayOf(0x0A, 0xFF.toByte(), 0x10))
        assertEquals("0A:FF:10", fp)
    }

    @Test
    fun coreBridge_videoConverterEstimatorPlannerAndPdfVerticalWindow() {
        val mp4Req = NativeVideoConvertRequest(
            sourceName = "Holiday Clip.mov",
            sourceWidth = 1920,
            sourceHeight = 1080,
            sourceDurationMs = 60_000L,
            sourceSizeBytes = 90_000_000L,
            targetHeight = 720,
            targetCodec = "h264",
            targetContainer = "mp4",
            bitrateMbps = 3.0f
        )
        val est = OneCraftCoreBridge.estimateVideoConversion(mp4Req)
        assertEquals(1280, est.targetWidth)
        assertEquals(720, est.targetHeight)
        assertTrue(est.useHardwareMedia3)
        assertTrue(est.savingsPercent > 50)
        assertEquals("mp4", est.normalizedContainer)
        assertEquals("h264", est.normalizedCodec)

        val webmReq = mp4Req.copy(
            targetContainer = "webm",
            targetCodec = "h264",
            targetFps = 30,
            rotationDeg = 90,
            trimStartMs = 5_000L,
            trimEndMs = 25_000L
        )
        val webmEst = OneCraftCoreBridge.estimateVideoConversion(webmReq)
        assertEquals("vp9", webmEst.normalizedCodec)
        assertEquals(20_000L, webmEst.effectiveDurationMs)
        assertFalse(webmEst.useHardwareMedia3)
        assertTrue(webmEst.warnings.isNotEmpty())
        assertEquals(720, webmEst.targetWidth)
        assertEquals(1280, webmEst.targetHeight)

        val plan = OneCraftCoreBridge.buildVideoConvertPlan("/tmp/in.mov", "/tmp/out.webm", webmReq)
        assertFalse(plan.losslessStreamCopy)
        assertTrue(plan.args.contains("-ss"))
        assertTrue(plan.args.contains("libvpx-vp9"))
        assertTrue(plan.args.contains("scale=-2:720,transpose=1"))
        assertTrue(plan.args.contains("30"))

        val remuxPlan = OneCraftCoreBridge.buildVideoConvertPlan(
            "/tmp/in.mkv",
            "/tmp/out.mp4",
            mp4Req.copy(remuxOnly = true)
        )
        assertTrue(remuxPlan.losslessStreamCopy)
        assertTrue(remuxPlan.args.contains("copy"))
        assertTrue(remuxPlan.args.contains("+faststart"))

        val window = OneCraftCoreBridge.planPdfVerticalWindow(currentPage = 10, totalPages = 50, radius = 3)
        assertEquals(listOf(10, 11, 9, 12, 8, 13, 7), window)
        assertEquals(listOf(0, 1, 2), OneCraftCoreBridge.planPdfVerticalWindow(currentPage = 0, totalPages = 3, radius = 4))

        val flagshipRadar = OneCraftCoreBridge.computeCodecRadarSummary(
            NativeCodecRadarInput(
                av1Hw = true,
                av1MaxHeight = 4320,
                hevcHw = true,
                hevcMaxHeight = 4320,
                vp9Hw = true,
                vp9MaxHeight = 2160,
                h264Hw = true,
                h264MaxHeight = 2160,
                hdrStandardsCount = 4,
                tenBitDecodersCount = 3,
                audioCodecsSupported = 8,
                maxVideoFps = 120
            )
        )
        assertEquals(6, flagshipRadar.axes.size)
        assertTrue(flagshipRadar.overallScore >= 92)
        assertEquals("Flagship Silicon", flagshipRadar.tier)

        val hybridRadar = OneCraftCoreBridge.computeCodecRadarSummary(
            NativeCodecRadarInput(
                av1Hw = false,
                av1MaxHeight = 1080,
                hevcHw = true,
                hevcMaxHeight = 2160,
                vp9Hw = true,
                vp9MaxHeight = 2160,
                h264Hw = true,
                h264MaxHeight = 2160,
                hdrStandardsCount = 0,
                tenBitDecodersCount = 1,
                audioCodecsSupported = 5,
                maxVideoFps = 60
            )
        )
        assertTrue(hybridRadar.overallScore < flagshipRadar.overallScore)
        assertEquals("SDR Display", hybridRadar.axes.first { it.key == "hdr" }.detail)
    }

    @Test
    fun coreBridge_storageAnalyticsComputesSlicesSubBarsAndReclaimable() {
        val summary = OneCraftCoreBridge.computeStorageAnalytics(
            NativeStorageAnalyticsInput(
                downloadedVideoBytes = 600_000_000L,
                downloadedVideoCount = 4,
                downloadedAudioBytes = 150_000_000L,
                downloadedAudioCount = 12,
                exportedMediaBytes = 50_000_000L,
                exportedMediaCount = 2,
                cachedDocumentsBytes = 120_000_000L,
                cachedDocumentsCount = 9,
                trashedDocumentsBytes = 30_000_000L,
                trashedDocumentsCount = 2,
                artworkCacheBytes = 25_000_000L,
                lyricsCacheBytes = 5_000_000L,
                tempFilesBytes = 20_000_000L,
                tempFilesCount = 14,
                deviceTotalBytes = 128_000_000_000L,
                deviceAvailableBytes = 64_000_000_000L
            )
        )
        assertEquals(1_000_000_000L, summary.totalAppBytes)
        assertEquals(800_000_000L, summary.downloadedMediaBytes)
        assertEquals(150_000_000L, summary.cachedDocumentsBytes)
        assertEquals(50_000_000L, summary.temporaryFilesBytes)
        assertEquals(80_000_000L, summary.reclaimableBytes)
        assertEquals(50.0f, summary.deviceUsedPercent, 0.1f)
        assertEquals(3, summary.slices.size)
        assertEquals(6, summary.subBars.size)
        assertEquals("Moderate Cache", summary.healthLabel)
        assertEquals(80.0f, summary.slices.first { it.id == "downloaded_media" }.percent, 0.1f)

        val lowDiskSummary = OneCraftCoreBridge.computeStorageAnalytics(
            NativeStorageAnalyticsInput(
                downloadedVideoBytes = 10_000_000L,
                downloadedVideoCount = 1,
                downloadedAudioBytes = 0L,
                downloadedAudioCount = 0,
                exportedMediaBytes = 0L,
                exportedMediaCount = 0,
                cachedDocumentsBytes = 10_000_000L,
                cachedDocumentsCount = 1,
                trashedDocumentsBytes = 0L,
                trashedDocumentsCount = 0,
                artworkCacheBytes = 5_000_000L,
                lyricsCacheBytes = 0L,
                tempFilesBytes = 5_000_000L,
                tempFilesCount = 4,
                deviceTotalBytes = 64_000_000_000L,
                deviceAvailableBytes = 4_000_000_000L
            )
        )
        assertEquals("Device Storage Low", lowDiskSummary.healthLabel)

        val heavyCacheSummary = OneCraftCoreBridge.computeStorageAnalytics(
            NativeStorageAnalyticsInput(
                downloadedVideoBytes = 10_000_000L,
                downloadedVideoCount = 1,
                downloadedAudioBytes = 0L,
                downloadedAudioCount = 0,
                exportedMediaBytes = 0L,
                exportedMediaCount = 0,
                cachedDocumentsBytes = 10_000_000L,
                cachedDocumentsCount = 1,
                trashedDocumentsBytes = 0L,
                trashedDocumentsCount = 0,
                artworkCacheBytes = 150_000_000L,
                lyricsCacheBytes = 0L,
                tempFilesBytes = 150_000_000L,
                tempFilesCount = 40,
                deviceTotalBytes = 64_000_000_000L,
                deviceAvailableBytes = 32_000_000_000L
            )
        )
        assertEquals("Cleanup Recommended", heavyCacheSummary.healthLabel)
    }
}
