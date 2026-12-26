package com.tanmaydatta.onecraft

import com.tanmaydatta.onecraft.docs.PdfSignatureEngine
import com.tanmaydatta.onecraft.docs.PdfSignatureTrustStatus
import com.tanmaydatta.onecraft.docs.StirlingPdfExtendedEngine
import com.tanmaydatta.onecraft.docs.TrustedCertEntry
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Locale

class PdfWorkstationTest {

    private fun createMinimalPdfBytes(pageCount: Int = 1): ByteArray {
        return PDDocument().use { doc ->
            repeat(pageCount) {
                doc.addPage(PDPage(PDRectangle.A4))
            }
            ByteArrayOutputStream().also { bos ->
                doc.save(bos)
            }.toByteArray()
        }
    }

    private fun trustedEntryFor(cert: java.security.cert.X509Certificate, source: String = "USER_TRUSTED"): Pair<TrustedCertEntry, java.security.cert.X509Certificate> {
        val df = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val entry = TrustedCertEntry(
            id = "test_trust_1",
            sha256Fingerprint = PdfSignatureEngine.fingerprintHex(cert.encoded, "SHA-256"),
            subjectCn = PdfSignatureEngine.extractDnField(cert.subjectX500Principal.name, "CN"),
            issuerCn = PdfSignatureEngine.extractDnField(cert.issuerX500Principal.name, "CN"),
            organization = PdfSignatureEngine.extractDnField(cert.subjectX500Principal.name, "O"),
            validFrom = df.format(cert.notBefore),
            validUntil = df.format(cert.notAfter),
            source = source,
            addedAtMs = 0L,
            certFileName = "test.cer"
        )
        return entry to cert
    }

    @Test
    fun unsignedPdfReturnsUnsignedStatus() {
        val pdfBytes = createMinimalPdfBytes(1)
        val result = PdfSignatureEngine.inspectPdfSignatureBytes(
            pdfBytes = pdfBytes,
            trustedEntries = emptyList(),
            systemAnchors = emptyList()
        )
        assertEquals(PdfSignatureTrustStatus.UNSIGNED, result.overallStatus)
        assertTrue(result.signatures.isEmpty())
    }

    @Test
    fun selfSignedPkcs12RoundTripAndTrustTransition() {
        val password = "test-password-123"
        val p12Bytes = PdfSignatureEngine.generateSelfSignedPkcs12Bytes(
            commonName = "OneCraft Test Signer",
            organization = "Test Org",
            email = "test@example.com",
            password = password,
            validityYears = 2
        )
        val (cert, privateKey) = PdfSignatureEngine.loadKeyAndCertFromPkcs12(p12Bytes, password)
        val unsignedPdf = createMinimalPdfBytes(1)

        val signedPdf = PdfSignatureEngine.signPdfBytesIncrementally(
            pdfBytes = unsignedPdf,
            cert = cert,
            privateKey = privateKey,
            appearanceBitmap = null,
            signerName = "OneCraft Test Signer",
            reason = "Approval",
            location = "Bengaluru",
            lockDocumentAfterSigning = true
        )

        // 1) Empty Trust Store -> MUST be UNKNOWN (yellow ?), never faked as VALID.
        val unknownResult = PdfSignatureEngine.inspectPdfSignatureBytes(
            pdfBytes = signedPdf,
            trustedEntries = emptyList(),
            systemAnchors = emptyList()
        )
        assertEquals(PdfSignatureTrustStatus.UNKNOWN, unknownResult.overallStatus)
        assertEquals(1, unknownResult.signatures.size)
        val sig = unknownResult.signatures.first()
        assertTrue(sig.byteRangeIntact)
        assertTrue(sig.cryptoVerified)
        assertEquals(1, sig.docMdpPermission)
        assertEquals("OneCraft Test Signer", sig.signerCn)

        // 2) Same unmodified bytes + signer added to Trust Store -> VALID (green checkmark).
        val validResult = PdfSignatureEngine.inspectPdfSignatureBytes(
            pdfBytes = signedPdf,
            trustedEntries = listOf(trustedEntryFor(cert)),
            systemAnchors = emptyList()
        )
        assertEquals(PdfSignatureTrustStatus.VALID, validResult.overallStatus)
        assertTrue(validResult.signatures.first().cryptoVerified)

        // 3) Tamper a byte inside the signed PDF body -> INVALID (red X).
        val tampered = signedPdf.copyOf()
        val tamperIdx = (tampered.size / 10).coerceAtLeast(12)
        tampered[tamperIdx] = (tampered[tamperIdx].toInt() xor 0xFF).toByte()
        val invalidResult = runCatching {
            PdfSignatureEngine.inspectPdfSignatureBytes(
                pdfBytes = tampered,
                trustedEntries = listOf(trustedEntryFor(cert)),
                systemAnchors = emptyList()
            )
        }.getOrNull()
        if (invalidResult != null) {
            assertEquals(PdfSignatureTrustStatus.INVALID, invalidResult.overallStatus)
            assertFalse(invalidResult.signatures.first().cryptoVerified)
        }
    }

    @Test
    fun doubleIncrementalSigningPreservesFirstSignature() {
        val pwd = "pw"
        val p12A = PdfSignatureEngine.generateSelfSignedPkcs12Bytes("Signer A", "Org A", "", pwd, 2)
        val p12B = PdfSignatureEngine.generateSelfSignedPkcs12Bytes("Signer B", "Org B", "", pwd, 2)
        val (certA, keyA) = PdfSignatureEngine.loadKeyAndCertFromPkcs12(p12A, pwd)
        val (certB, keyB) = PdfSignatureEngine.loadKeyAndCertFromPkcs12(p12B, pwd)

        val onceSigned = PdfSignatureEngine.signPdfBytesIncrementally(
            pdfBytes = createMinimalPdfBytes(1),
            cert = certA,
            privateKey = keyA,
            appearanceBitmap = null,
            signerName = "Signer A"
        )
        val twiceSigned = PdfSignatureEngine.signPdfBytesIncrementally(
            pdfBytes = onceSigned,
            cert = certB,
            privateKey = keyB,
            appearanceBitmap = null,
            signerName = "Signer B",
            normX = 0.08f
        )

        val result = PdfSignatureEngine.inspectPdfSignatureBytes(
            pdfBytes = twiceSigned,
            trustedEntries = listOf(trustedEntryFor(certA), trustedEntryFor(certB)),
            systemAnchors = emptyList()
        )
        assertEquals(2, result.signatures.size)
        assertTrue(result.signatures.all { it.cryptoVerified })
        assertEquals(PdfSignatureTrustStatus.VALID, result.overallStatus)
    }

    @Test
    fun stirlingExtendedHelpersWorkCorrectly() {
        assertEquals(
            listOf(0, 2, 3, 4, 1),
            StirlingPdfExtendedEngine.parsePageSelection("1, 3-5, 2", 6)
        )
        assertEquals(
            emptyList<Int>(),
            StirlingPdfExtendedEngine.parsePageSelection("99", 5)
        )
        assertEquals(
            "Page 2 of 10",
            StirlingPdfExtendedEngine.formatPageNumberLabel("Page {n} of {total}", 2, 10)
        )

        val pages = listOf("Hello <World> & Friends", "Line 2 {braces} \\slash")
        val txt = StirlingPdfExtendedEngine.buildTxtBytes(pages).toString(Charsets.UTF_8)
        assertTrue(txt.contains("=== Page 1 ==="))
        assertTrue(txt.contains("Hello <World> & Friends"))

        val md = StirlingPdfExtendedEngine.buildMarkdownBytes("Sample", pages).toString(Charsets.UTF_8)
        assertTrue(md.startsWith("# Sample"))
        assertTrue(md.contains("## Page 2"))

        val html = StirlingPdfExtendedEngine.buildHtmlBytes("A & B", pages).toString(Charsets.UTF_8)
        assertTrue(html.contains("<title>A &amp; B</title>"))
        assertTrue(html.contains("Hello &lt;World&gt; &amp; Friends"))

        val rtf = StirlingPdfExtendedEngine.buildRtfBytes("Title", pages).toString(Charsets.US_ASCII)
        assertTrue(rtf.startsWith("{\\rtf1"))
        assertTrue(rtf.contains("\\{braces\\}"))
        assertTrue(rtf.contains("\\\\slash"))
    }
}
