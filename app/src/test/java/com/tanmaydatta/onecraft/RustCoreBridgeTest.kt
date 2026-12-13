package com.tanmaydatta.onecraft

import com.tanmaydatta.onecraft.docs.BatesStampConfig
import com.tanmaydatta.onecraft.docs.MathExpressionSolver
import com.tanmaydatta.onecraft.docs.OfflineQrMatrixEncoder
import com.tanmaydatta.onecraft.docs.StirlingPdfEngine
import com.tanmaydatta.onecraft.metadata.LyricsTransliterator
import com.tanmaydatta.onecraft.metadata.SmartTitleCleaner
import com.tanmaydatta.onecraft.nativecore.NativeMediaSearchInput
import com.tanmaydatta.onecraft.nativecore.OneCraftCoreBridge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RustCoreBridgeTest {

    @Test
    fun coreBridge_exposesFourConsolidatedRustEnginesAndVersion() {
        val modules = OneCraftCoreBridge.coreModules()
        assertEquals(4, modules.size)
        assertTrue(OneCraftCoreBridge.coreVersion().contains("3.2.0"))
        assertEquals(
            setOf("pdf_engine", "office_engine", "note_engine", "media_engine"),
            modules.map { it.id }.toSet()
        )
    }

    @Test
    fun coreBridge_mediaValidationMagicSha256AndFuzzyRank() {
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
    }

    @Test
    fun coreBridge_lrcParserAndTransliteratorAndTitleCleaner() {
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
    }

    @Test
    fun coreBridge_mathSpreadsheetBatesAndQrDelegation() {
        assertEquals(50.0, MathExpressionSolver.evaluate("2 + 3 * 4^2")!!, 1e-6)
        assertEquals("Total: 15 * 4 = 60", MathExpressionSolver.solveAllLines("Total: 15 * 4 ="))
        assertEquals(60.0, OneCraftCoreBridge.evaluateSpreadsheetFormula("=SUM(A1:A3)", mapOf("A1" to 10.0, "A2" to 20.0, "A3" to 30.0))!!, 1e-6)
        assertEquals("DOC-000001", StirlingPdfEngine.formatBatesNumber(BatesStampConfig(), 0))
        val qr = OfflineQrMatrixEncoder.encode("OneCraft Rust Core")
        assertTrue(qr.size in setOf(25, 29, 33))
    }

    @Test
    fun coreBridge_offlineSummarizerAndCertificateFingerprint() {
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
}
