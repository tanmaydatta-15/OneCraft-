/*
 * OneCraft — Real Cryptographic PDF Signature Validation, Trust Store & Incremental Signing
 * Copyright (C) 2025-2026 Tanmay Datta
 * Uses Apache PDFBox-Android 2.0.27.0 + BouncyCastle 1.72 (100% offline, zero hardcoded trust).
 * - Verifies actual /ByteRange digest + CMS/PKCS#7 cryptographic signature bytes
 * - Supports India CCA / NIC / e-Mudhra / UIDAI Root CA .cer/.pem import & local Trust Store
 * - Flipping Yellow (?) -> Green (✓) ONLY happens when crypto passes AND cert chains to a real trusted anchor
 * - Never logs, prints, or persists sensitive document text or Aadhaar digits
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.docs

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.net.Uri
import com.tanmaydatta.onecraft.ui.studio.OneCraftStorageExporter
import com.tom_roush.pdfbox.cos.COSArray
import com.tom_roush.pdfbox.cos.COSDictionary
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.PDResources
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAppearanceDictionary
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAppearanceStream
import com.tom_roush.pdfbox.pdmodel.interactive.digitalsignature.PDSignature
import com.tom_roush.pdfbox.pdmodel.interactive.digitalsignature.SignatureInterface
import com.tom_roush.pdfbox.pdmodel.interactive.digitalsignature.SignatureOptions
import com.tom_roush.pdfbox.pdmodel.interactive.digitalsignature.visible.PDVisibleSigProperties
import com.tom_roush.pdfbox.pdmodel.interactive.digitalsignature.visible.PDVisibleSignDesigner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.asn1.x500.style.BCStyle
import org.bouncycastle.asn1.x500.style.IETFUtils
import org.bouncycastle.asn1.x509.BasicConstraints
import org.bouncycastle.asn1.x509.Extension
import org.bouncycastle.asn1.x509.KeyUsage
import org.bouncycastle.cert.X509CertificateHolder
import org.bouncycastle.cert.jcajce.JcaCertStore
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.cms.CMSProcessableByteArray
import org.bouncycastle.cms.CMSSignedData
import org.bouncycastle.cms.CMSSignedDataGenerator
import org.bouncycastle.cms.jcajce.JcaSignerInfoGeneratorBuilder
import org.bouncycastle.cms.jcajce.JcaSimpleSignerInfoVerifierBuilder
import org.bouncycastle.jce.provider.BouncyCastleProvider
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import org.bouncycastle.operator.jcajce.JcaDigestCalculatorProviderBuilder
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.math.BigInteger
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.Security
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Base64
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

enum class PdfSignatureTrustStatus {
    /** /ByteRange intact, CMS crypto valid, AND chains to trusted CA / local Trust Store. */
    VALID,
    /** /ByteRange intact & CMS crypto valid, but signer certificate is not yet trusted. */
    UNKNOWN,
    /** /ByteRange tampered, missing/corrupt CMS, or cryptographic signature verification failed. */
    INVALID,
    /** Document contains no digital signature fields. */
    UNSIGNED
}

enum class SignatureAppearanceMode(val label: String) {
    TYPED("Type"),
    DRAWN("Draw"),
    IMAGE("Image")
}

data class TrustedCertEntry(
    val id: String,
    val sha256Fingerprint: String,
    val subjectCn: String,
    val issuerCn: String,
    val organization: String,
    val validFrom: String,
    val validUntil: String,
    val source: String, // "USER_TRUSTED", "IMPORTED_CA", "OWN_DIGITAL_ID"
    val addedAtMs: Long,
    val certFileName: String
)

data class StoredDigitalId(
    val id: String,
    val label: String,
    val subjectCn: String,
    val organization: String,
    val sha256Fingerprint: String,
    val validUntil: String,
    val fileName: String,
    val isSelfSigned: Boolean,
    val createdAtMs: Long
)

data class PdfSignatureDetail(
    val index: Int,
    val fieldName: String,
    val status: PdfSignatureTrustStatus,
    val statusHeadline: String,
    val statusReason: String,
    val signerCn: String,
    val issuerCn: String,
    val organization: String,
    val subjectDn: String,
    val issuerDn: String,
    val serialHex: String,
    val signingTimestamp: String,
    val signatureAlgorithm: String,
    val subFilter: String,
    val reason: String,
    val location: String,
    val contactInfo: String,
    val validFrom: String,
    val validUntil: String,
    val isCertWithinValidity: Boolean,
    val byteRangeIntact: Boolean,
    val hasIncrementalChangesAfterSig: Boolean,
    val docMdpPermission: Int?, // 1 = locked/no changes, 2 = fill/sign, 3 = annotate
    val cryptoVerified: Boolean,
    val trustSource: String?, // e.g., "Local Trust Store", "Imported CA: CCA India", "System Trust Store"
    val sha256Fingerprint: String,
    val sha1Fingerprint: String,
    val byteRangeSummary: String,
    val certDerBytes: ByteArray?,
    val chainCertSummaries: List<String>
)

data class PdfSignatureInspectionResult(
    val overallStatus: PdfSignatureTrustStatus,
    val signatures: List<PdfSignatureDetail>,
    val isLikelyGovernmentOrEsign: Boolean
)

data class PdfSignRequest(
    val sourceUri: Uri,
    val digitalId: StoredDigitalId,
    val digitalIdPassword: String,
    val signerDisplayName: String,
    val appearanceMode: SignatureAppearanceMode,
    val drawnStrokes: List<List<Pair<Float, Float>>> = emptyList(),
    val imageUri: Uri? = null,
    val reason: String = "",
    val location: String = "",
    val contactInfo: String = "",
    val pageIndex: Int = 0,
    val normX: Float = 0.56f,
    val normY: Float = 0.80f,
    val normW: Float = 0.36f,
    val normH: Float = 0.11f,
    val lockDocumentAfterSigning: Boolean = false,
    val outputName: String
)

object PdfSignatureEngine {

    private const val TRUST_DIR_NAME = "pdfcraft/trusted"
    private const val TRUST_META_FILE = "trust_meta.json"
    private const val DIGITAL_IDS_DIR_NAME = "pdfcraft/digital_ids"
    private const val DIGITAL_IDS_META_FILE = "ids_meta.json"

    init {
        ensureBouncyCastle()
    }

    private fun ensureBouncyCastle() {
        runCatching {
            val existing = Security.getProvider(BouncyCastleProvider.PROVIDER_NAME)
            // Android ships a stripped BC provider; prefer full BC for CMS/X.509 if needed via instance.
            if (existing == null) {
                Security.addProvider(BouncyCastleProvider())
            }
        }
    }

    private val bcProvider: BouncyCastleProvider by lazy { BouncyCastleProvider() }

    private fun trustDir(context: Context): File =
        File(context.filesDir, TRUST_DIR_NAME).apply { mkdirs() }

    private fun digitalIdsDir(context: Context): File =
        File(context.filesDir, DIGITAL_IDS_DIR_NAME).apply { mkdirs() }

    fun fingerprintHex(bytes: ByteArray, algorithm: String): String {
        val digest = MessageDigest.getInstance(algorithm).digest(bytes)
        return digest.joinToString(":") { b -> "%02X".format(Locale.US, b) }
    }

    fun extractDnField(dn: String, key: String): String {
        return runCatching {
            val x500 = X500Name(dn)
            val oid = when (key.uppercase(Locale.US)) {
                "CN" -> BCStyle.CN
                "O" -> BCStyle.O
                "OU" -> BCStyle.OU
                "C" -> BCStyle.C
                "ST" -> BCStyle.ST
                "L" -> BCStyle.L
                "EMAIL", "E" -> BCStyle.EmailAddress
                else -> BCStyle.CN
            }
            val rdns = x500.getRDNs(oid)
            if (rdns.isNotEmpty()) IETFUtils.valueToString(rdns[0].first.value) else ""
        }.getOrElse {
            val regex = Regex("""(?:^|,\s*)${Regex.escape(key)}=([^,]+)""", RegexOption.IGNORE_CASE)
            regex.find(dn)?.groupValues?.getOrNull(1)?.trim().orEmpty()
        }
    }

    // -------------------------------------------------------------------------
    // Local Persistent Trust Store (Zero hardcoded green checkmarks!)
    // -------------------------------------------------------------------------

    fun listTrustedEntries(context: Context): List<TrustedCertEntry> {
        val file = File(trustDir(context), TRUST_META_FILE)
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        TrustedCertEntry(
                            id = o.optString("id"),
                            sha256Fingerprint = o.optString("sha256"),
                            subjectCn = o.optString("subjectCn"),
                            issuerCn = o.optString("issuerCn"),
                            organization = o.optString("organization"),
                            validFrom = o.optString("validFrom"),
                            validUntil = o.optString("validUntil"),
                            source = o.optString("source", "USER_TRUSTED"),
                            addedAtMs = o.optLong("addedAtMs", 0L),
                            certFileName = o.optString("certFileName")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveTrustedEntries(context: Context, entries: List<TrustedCertEntry>) {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("sha256", e.sha256Fingerprint)
                    put("subjectCn", e.subjectCn)
                    put("issuerCn", e.issuerCn)
                    put("organization", e.organization)
                    put("validFrom", e.validFrom)
                    put("validUntil", e.validUntil)
                    put("source", e.source)
                    put("addedAtMs", e.addedAtMs)
                    put("certFileName", e.certFileName)
                }
            )
        }
        File(trustDir(context), TRUST_META_FILE).writeText(arr.toString(), Charsets.UTF_8)
    }

    fun loadTrustedCertificates(context: Context): List<Pair<TrustedCertEntry, X509Certificate>> {
        val dir = trustDir(context)
        val cf = CertificateFactory.getInstance("X.509")
        return listTrustedEntries(context).mapNotNull { entry ->
            val certFile = File(dir, entry.certFileName)
            if (!certFile.exists()) return@mapNotNull null
            runCatching {
                certFile.inputStream().use { ins ->
                    entry to (cf.generateCertificate(ins) as X509Certificate)
                }
            }.getOrNull()
        }
    }

    fun trustCertificateBytes(
        context: Context,
        certDerOrPemBytes: ByteArray,
        source: String = "USER_TRUSTED"
    ): Result<TrustedCertEntry> = runCatching {
        val certs = parseX509Certificates(certDerOrPemBytes)
        require(certs.isNotEmpty()) { "No valid X.509 certificate found in file" }
        val x509 = certs.first()
        val fp = fingerprintHex(x509.encoded, "SHA-256")
        val existing = listTrustedEntries(context).toMutableList()
        existing.firstOrNull { it.sha256Fingerprint.equals(fp, ignoreCase = true) }?.let {
            return@runCatching it
        }
        val id = "trust_${fp.replace(":", "").take(16).lowercase(Locale.US)}"
        val fileName = "$id.cer"
        File(trustDir(context), fileName).writeBytes(x509.encoded)
        val df = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val subjDn = x509.subjectX500Principal?.name.orEmpty()
        val issDn = x509.issuerX500Principal?.name.orEmpty()
        val entry = TrustedCertEntry(
            id = id,
            sha256Fingerprint = fp,
            subjectCn = extractDnField(subjDn, "CN").ifBlank { subjDn.take(40) },
            issuerCn = extractDnField(issDn, "CN").ifBlank { issDn.take(40) },
            organization = extractDnField(subjDn, "O"),
            validFrom = df.format(x509.notBefore),
            validUntil = df.format(x509.notAfter),
            source = source,
            addedAtMs = System.currentTimeMillis(),
            certFileName = fileName
        )
        existing.add(0, entry)
        saveTrustedEntries(context, existing)
        entry
    }

    fun importCaCertificateUri(context: Context, uri: Uri): Result<List<TrustedCertEntry>> = runCatching {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Unable to read certificate file")
        val certs = parseX509Certificates(bytes)
        require(certs.isNotEmpty()) { "No valid X.509 (.cer/.crt/.pem) certificate found" }
        certs.map { cert ->
            trustCertificateBytes(context, cert.encoded, source = "IMPORTED_CA").getOrThrow()
        }
    }

    fun removeTrustedEntry(context: Context, id: String) {
        val existing = listTrustedEntries(context)
        val target = existing.firstOrNull { it.id == id }
        if (target != null) {
            runCatching { File(trustDir(context), target.certFileName).delete() }
        }
        saveTrustedEntries(context, existing.filterNot { it.id == id })
    }

    private fun parseX509Certificates(raw: ByteArray): List<X509Certificate> {
        val cf = CertificateFactory.getInstance("X.509")
        val text = raw.toString(Charsets.US_ASCII)
        if (text.contains("BEGIN CERTIFICATE")) {
            val regex = Regex("-----BEGIN CERTIFICATE-----([\\s\\S]*?)-----END CERTIFICATE-----")
            val parsed = regex.findAll(text).mapNotNull { m ->
                val b64 = m.groupValues[1].replace(Regex("\\s+"), "")
                runCatching {
                    val der = Base64.getDecoder().decode(b64)
                    cf.generateCertificate(ByteArrayInputStream(der)) as X509Certificate
                }.getOrNull()
            }.toList()
            if (parsed.isNotEmpty()) return parsed
        }
        return runCatching {
            cf.generateCertificates(ByteArrayInputStream(raw)).mapNotNull { it as? X509Certificate }
        }.getOrDefault(emptyList())
    }

    private fun loadSystemTrustAnchors(): List<X509Certificate> = runCatching {
        val tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
        tmf.init(null as KeyStore?)
        tmf.trustManagers
            .filterIsInstance<X509TrustManager>()
            .flatMap { it.acceptedIssuers.toList() }
    }.getOrDefault(emptyList())

    /**
     * Verifies whether [leaf] chains cryptographically to any cert in [trustedEntries] or Android's system CAs.
     * Pure JVM-testable helper.
     */
    fun checkCertificateTrust(
        leaf: X509Certificate,
        chain: List<X509Certificate>,
        trustedEntries: List<Pair<TrustedCertEntry, X509Certificate>>,
        systemAnchors: List<X509Certificate> = emptyList()
    ): String? {
        val leafFp = fingerprintHex(leaf.encoded, "SHA-256")
        trustedEntries.firstOrNull { (entry, cert) ->
            entry.sha256Fingerprint.equals(leafFp, ignoreCase = true) || cert.encoded.contentEquals(leaf.encoded)
        }?.let { (entry, _) ->
            return when (entry.source) {
                "OWN_DIGITAL_ID" -> "Local Digital ID (${entry.subjectCn})"
                "IMPORTED_CA" -> "Imported CA (${entry.subjectCn})"
                else -> "Local Trust Store (${entry.subjectCn})"
            }
        }

        // Walk issuer links inside embedded CMS cert chain up to a local trusted CA or system anchor.
        val visited = HashSet<String>()
        var current: X509Certificate = leaf
        for (depth in 0 until 8) {
            val curFp = fingerprintHex(current.encoded, "SHA-256")
            if (!visited.add(curFp)) break

            // Direct match with trusted CA entry
            trustedEntries.firstOrNull { (_, anchor) ->
                anchor.encoded.contentEquals(current.encoded) ||
                    (current.issuerX500Principal == anchor.subjectX500Principal && verifySignatureBy(current, anchor))
            }?.let { (entry, _) ->
                return when (entry.source) {
                    "IMPORTED_CA" -> "Trusted CA: ${entry.subjectCn}"
                    "OWN_DIGITAL_ID" -> "Local Digital ID: ${entry.subjectCn}"
                    else -> "Local Trust Store: ${entry.subjectCn}"
                }
            }

            // Direct match with Android system CA anchor
            systemAnchors.firstOrNull { anchor ->
                anchor.encoded.contentEquals(current.encoded) ||
                    (current.issuerX500Principal == anchor.subjectX500Principal && verifySignatureBy(current, anchor))
            }?.let { anchor ->
                val cn = extractDnField(anchor.subjectX500Principal?.name.orEmpty(), "CN").ifBlank { "System CA" }
                return "System Trust Store: $cn"
            }

            // Step to intermediate issuer in CMS chain
            val nextIssuer = chain.firstOrNull { candidate ->
                !candidate.encoded.contentEquals(current.encoded) &&
                    candidate.subjectX500Principal == current.issuerX500Principal &&
                    verifySignatureBy(current, candidate)
            } ?: break
            current = nextIssuer
        }
        return null
    }

    private fun verifySignatureBy(cert: X509Certificate, issuer: X509Certificate): Boolean =
        runCatching {
            cert.verify(issuer.publicKey)
            true
        }.getOrDefault(false)

    // -------------------------------------------------------------------------
    // Real /ByteRange + CMS/PKCS#7 Inspection (Never fakes a green checkmark!)
    // -------------------------------------------------------------------------

    suspend fun inspectPdfSignatures(
        context: Context,
        uri: Uri,
        password: String? = null
    ): Result<PdfSignatureInspectionResult> = withContext(Dispatchers.IO) {
        runCatching {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Cannot read PDF bytes for signature verification")
            val trusted = loadTrustedCertificates(context)
            val systemAnchors = loadSystemTrustAnchors()
            inspectPdfSignatureBytes(rawBytes, trusted, systemAnchors, password)
        }
    }

    /**
     * Pure JVM-testable verifier taking raw PDF bytes and explicit trust anchors.
     * Never logs or persists document text or Aadhaar digits.
     */
    fun inspectPdfSignatureBytes(
        pdfBytes: ByteArray,
        trustedEntries: List<Pair<TrustedCertEntry, X509Certificate>>,
        systemAnchors: List<X509Certificate> = emptyList(),
        password: String? = null
    ): PdfSignatureInspectionResult {
        val loadedDoc = if (!password.isNullOrEmpty()) {
            PDDocument.load(ByteArrayInputStream(pdfBytes), password)
        } else {
            PDDocument.load(ByteArrayInputStream(pdfBytes))
        }
        loadedDoc.use { doc ->
            val sigDicts = doc.signatureDictionaries
            if (sigDicts.isNullOrEmpty()) {
                return PdfSignatureInspectionResult(
                    overallStatus = PdfSignatureTrustStatus.UNSIGNED,
                    signatures = emptyList(),
                    isLikelyGovernmentOrEsign = false
                )
            }

            val dateFmt = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US)
            val dateOnlyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val details = mutableListOf<PdfSignatureDetail>()
            var govHint = false

            sigDicts.forEachIndexed { idx, sig ->
                val subFilter = sig.subFilter.orEmpty()
                val byteRange = sig.byteRange
                val byteRangeValid = byteRange != null && byteRange.size == 4 &&
                    byteRange[0] >= 0 && byteRange[1] > 0 &&
                    byteRange[2] >= byteRange[0] + byteRange[1] &&
                    byteRange[3] > 0 &&
                    byteRange[2] + byteRange[3] <= pdfBytes.size
                val coversToEnd = byteRangeValid && (byteRange[2] + byteRange[3] == pdfBytes.size)
                val byteRangeSummary = if (byteRange != null && byteRange.size == 4) {
                    "[${byteRange[0]}, ${byteRange[1]}, ${byteRange[2]}, ${byteRange[3]}] / ${pdfBytes.size} bytes"
                } else {
                    "Missing / Invalid"
                }

                // Extract DocMDP permission if present (/Reference -> /TransformParams -> /P)
                val docMdpPerm = extractDocMdpPermission(sig)

                var cryptoVerified = false
                var signerCert: X509Certificate? = null
                val chainCerts = mutableListOf<X509Certificate>()
                var sigAlgName = "Unknown"
                var failureReason = ""

                if (!byteRangeValid) {
                    failureReason = "Signed byte range is missing or exceeds file length."
                } else {
                    try {
                        val signedContent = sig.getSignedContent(pdfBytes)
                        val cmsBytes = sig.getContents(pdfBytes)
                        if (cmsBytes == null || cmsBytes.isEmpty()) {
                            failureReason = "Signature /Contents dictionary is empty."
                        } else if (subFilter.equals("adbe.pkcs7.sha1", ignoreCase = true)) {
                            val cms = CMSSignedData(cmsBytes)
                            val signerInfos = cms.signerInfos?.signers
                            val signer = signerInfos?.firstOrNull()
                            val certStore = cms.certificates
                            val conv = JcaX509CertificateConverter().setProvider(bcProvider)
                            certStore?.getMatches(null)?.forEach { holder ->
                                if (holder is X509CertificateHolder) {
                                    runCatching { chainCerts += conv.getCertificate(holder) }
                                }
                            }
                            if (signer != null) {
                                @Suppress("UNCHECKED_CAST")
                                val matches = certStore?.getMatches(signer.sid as org.bouncycastle.util.Selector<X509CertificateHolder>)
                                val holder = matches?.firstOrNull()
                                if (holder != null) {
                                    signerCert = conv.getCertificate(holder)
                                    sigAlgName = signerCert.sigAlgName ?: "RSA/SHA1"
                                    val sha1 = MessageDigest.getInstance("SHA-1").digest(signedContent)
                                    val innerData = (cms.signedContent?.content as? ByteArray)
                                    val digestOk = innerData != null && innerData.contentEquals(sha1)
                                    val sigOk = signer.verify(JcaSimpleSignerInfoVerifierBuilder().setProvider(bcProvider).build(signerCert))
                                    cryptoVerified = digestOk && sigOk
                                    if (!cryptoVerified) failureReason = "SHA-1 digest or CMS signature mismatch — document may be altered."
                                } else {
                                    failureReason = "Signer certificate missing from CMS signature."
                                }
                            } else {
                                failureReason = "No signer entry found inside CMS payload."
                            }
                        } else {
                            // Standard detached CMS/PKCS#7 (adbe.pkcs7.detached, ETSI.CAdES.detached, etc.)
                            val processable = CMSProcessableByteArray(signedContent)
                            val cms = CMSSignedData(processable, cmsBytes)
                            val conv = JcaX509CertificateConverter().setProvider(bcProvider)
                            cms.certificates?.getMatches(null)?.forEach { holder ->
                                if (holder is X509CertificateHolder) {
                                    runCatching { chainCerts += conv.getCertificate(holder) }
                                }
                            }
                            val signer = cms.signerInfos?.signers?.firstOrNull()
                            if (signer != null) {
                                @Suppress("UNCHECKED_CAST")
                                val matches = cms.certificates?.getMatches(signer.sid as org.bouncycastle.util.Selector<X509CertificateHolder>)
                                val holder = matches?.firstOrNull()
                                if (holder != null) {
                                    signerCert = conv.getCertificate(holder)
                                    sigAlgName = "${signerCert.sigAlgName ?: "Unknown"} / ${subFilter.ifBlank { "CMS" }}"
                                    cryptoVerified = signer.verify(
                                        JcaSimpleSignerInfoVerifierBuilder().setProvider(bcProvider).build(signerCert)
                                    )
                                    if (!cryptoVerified) {
                                        failureReason = "Cryptographic verification failed — document bytes were altered after signing."
                                    }
                                } else {
                                    failureReason = "Signer certificate is not embedded in signature."
                                }
                            } else {
                                failureReason = "No SignerInfo found in PKCS#7 signature."
                            }
                        }
                    } catch (t: Throwable) {
                        cryptoVerified = false
                        failureReason = "Signature parse/verify error: ${t.message ?: t.javaClass.simpleName}"
                    }
                }

                val subjDn = signerCert?.subjectX500Principal?.name.orEmpty()
                val issDn = signerCert?.issuerX500Principal?.name.orEmpty()
                val signerCn = extractDnField(subjDn, "CN").ifBlank { sig.name.orEmpty().ifBlank { "Unknown Signer" } }
                val issuerCn = extractDnField(issDn, "CN").ifBlank { issDn.take(48).ifBlank { "Unknown Issuer" } }
                val org = extractDnField(subjDn, "O").ifBlank { extractDnField(issDn, "O") }

                val lowerMeta = "$subjDn $issDn $signerCn $org".lowercase(Locale.US)
                if (lowerMeta.contains("uidai") || lowerMeta.contains("unique identification") ||
                    lowerMeta.contains("cca") || lowerMeta.contains("emudhra") ||
                    lowerMeta.contains("nic") || lowerMeta.contains("n-code") ||
                    lowerMeta.contains("ncode") || lowerMeta.contains("digilocker") ||
                    lowerMeta.contains("gov.in")
                ) {
                    govHint = true
                }

                val signDate = sig.signDate?.time
                val checkDate = signDate ?: Date()
                val certValidAtTime = signerCert?.let {
                    runCatching { it.checkValidity(checkDate); true }.getOrDefault(false)
                } ?: false

                val trustSource = if (cryptoVerified && signerCert != null) {
                    checkCertificateTrust(signerCert, chainCerts, trustedEntries, systemAnchors)
                } else null

                val status = when {
                    !byteRangeValid || !cryptoVerified -> PdfSignatureTrustStatus.INVALID
                    trustSource != null -> PdfSignatureTrustStatus.VALID
                    else -> PdfSignatureTrustStatus.UNKNOWN
                }

                val (headline, reasonText) = when (status) {
                    PdfSignatureTrustStatus.VALID -> "Signature is Valid" to buildString {
                        append("Document has not been modified since it was signed. Trusted via $trustSource.")
                        if (!coversToEnd) append(" Incremental updates exist after this signature.")
                        if (!certValidAtTime) append(" Note: certificate validity period has expired.")
                    }
                    PdfSignatureTrustStatus.UNKNOWN -> "Validity Unknown" to buildString {
                        append("The document has NOT been modified (/ByteRange digest intact), ")
                        append("but the signer's certificate is not yet in your Trust Store. ")
                        append("Inspect details below and tap \"Validate & Trust Signer\" or import the issuing CA (.cer/.pem).")
                    }
                    PdfSignatureTrustStatus.INVALID -> "Signature is Invalid" to failureReason.ifBlank {
                        "Signature verification failed or the document was altered after signing."
                    }
                    PdfSignatureTrustStatus.UNSIGNED -> "Unsigned" to "No digital signatures."
                }

                val fieldName = doc.signatureFields?.getOrNull(idx)?.fullyQualifiedName ?: "Signature${idx + 1}"
                val chainSummaries = chainCerts.mapIndexed { cIdx, c ->
                    val cn = extractDnField(c.subjectX500Principal?.name.orEmpty(), "CN").ifBlank { "Cert #${cIdx + 1}" }
                    val icn = extractDnField(c.issuerX500Principal?.name.orEmpty(), "CN").ifBlank { "Issuer" }
                    "$cn (issued by $icn, valid until ${dateOnlyFmt.format(c.notAfter)})"
                }

                details += PdfSignatureDetail(
                    index = idx,
                    fieldName = fieldName,
                    status = status,
                    statusHeadline = headline,
                    statusReason = reasonText,
                    signerCn = signerCn,
                    issuerCn = issuerCn,
                    organization = org,
                    subjectDn = subjDn,
                    issuerDn = issDn,
                    serialHex = signerCert?.serialNumber?.toString(16)?.uppercase(Locale.US).orEmpty(),
                    signingTimestamp = signDate?.let { dateFmt.format(it) } ?: "Not specified",
                    signatureAlgorithm = sigAlgName,
                    subFilter = subFilter.ifBlank { "PKCS#7" },
                    reason = sig.reason.orEmpty(),
                    location = sig.location.orEmpty(),
                    contactInfo = sig.contactInfo.orEmpty(),
                    validFrom = signerCert?.let { dateOnlyFmt.format(it.notBefore) } ?: "—",
                    validUntil = signerCert?.let { dateOnlyFmt.format(it.notAfter) } ?: "—",
                    isCertWithinValidity = certValidAtTime,
                    byteRangeIntact = byteRangeValid && cryptoVerified,
                    hasIncrementalChangesAfterSig = byteRangeValid && !coversToEnd,
                    docMdpPermission = docMdpPerm,
                    cryptoVerified = cryptoVerified,
                    trustSource = trustSource,
                    sha256Fingerprint = signerCert?.let { fingerprintHex(it.encoded, "SHA-256") }.orEmpty(),
                    sha1Fingerprint = signerCert?.let { fingerprintHex(it.encoded, "SHA-1") }.orEmpty(),
                    byteRangeSummary = byteRangeSummary,
                    certDerBytes = signerCert?.encoded,
                    chainCertSummaries = chainSummaries
                )
            }

            val overall = when {
                details.any { it.status == PdfSignatureTrustStatus.INVALID } -> PdfSignatureTrustStatus.INVALID
                details.all { it.status == PdfSignatureTrustStatus.VALID } -> PdfSignatureTrustStatus.VALID
                else -> PdfSignatureTrustStatus.UNKNOWN
            }

            return PdfSignatureInspectionResult(
                overallStatus = overall,
                signatures = details,
                isLikelyGovernmentOrEsign = govHint
            )
        }
    }

    private fun extractDocMdpPermission(sig: PDSignature): Int? = runCatching {
        val refs = sig.cosObject.getDictionaryObject(COSName.REFERENCE) as? COSArray ?: return@runCatching null
        for (i in 0 until refs.size()) {
            val refDict = refs.getObject(i) as? COSDictionary ?: continue
            val method = refDict.getNameAsString(COSName.getPDFName("TransformMethod"))
            if (method == "DocMDP") {
                val tp = refDict.getDictionaryObject(COSName.getPDFName("TransformParams")) as? COSDictionary
                return@runCatching tp?.getInt(COSName.P, -1)?.takeIf { it in 1..3 }
            }
        }
        null
    }.getOrNull()

    // -------------------------------------------------------------------------
    // Stored Digital IDs (.p12 / .pfx) & Local Self-Signed Certificate Creation
    // -------------------------------------------------------------------------

    fun listDigitalIds(context: Context): List<StoredDigitalId> {
        val file = File(digitalIdsDir(context), DIGITAL_IDS_META_FILE)
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        StoredDigitalId(
                            id = o.optString("id"),
                            label = o.optString("label"),
                            subjectCn = o.optString("subjectCn"),
                            organization = o.optString("organization"),
                            sha256Fingerprint = o.optString("sha256"),
                            validUntil = o.optString("validUntil"),
                            fileName = o.optString("fileName"),
                            isSelfSigned = o.optBoolean("isSelfSigned", true),
                            createdAtMs = o.optLong("createdAtMs", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveDigitalIds(context: Context, list: List<StoredDigitalId>) {
        val arr = JSONArray()
        list.forEach { id ->
            arr.put(
                JSONObject().apply {
                    put("id", id.id)
                    put("label", id.label)
                    put("subjectCn", id.subjectCn)
                    put("organization", id.organization)
                    put("sha256", id.sha256Fingerprint)
                    put("validUntil", id.validUntil)
                    put("fileName", id.fileName)
                    put("isSelfSigned", id.isSelfSigned)
                    put("createdAtMs", id.createdAtMs)
                }
            )
        }
        File(digitalIdsDir(context), DIGITAL_IDS_META_FILE).writeText(arr.toString(), Charsets.UTF_8)
    }

    fun deleteDigitalId(context: Context, id: String) {
        val list = listDigitalIds(context)
        val target = list.firstOrNull { it.id == id }
        if (target != null) {
            runCatching { File(digitalIdsDir(context), target.fileName).delete() }
        }
        saveDigitalIds(context, list.filterNot { it.id == id })
    }

    suspend fun createSelfSignedDigitalId(
        context: Context,
        commonName: String,
        organization: String,
        email: String,
        password: String,
        validityYears: Int = 5
    ): Result<StoredDigitalId> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanCn = commonName.trim().ifBlank { error("Name is required") }
            val cleanOrg = organization.trim().ifBlank { "Personal Digital ID" }
            val p12Bytes = generateSelfSignedPkcs12Bytes(
                commonName = cleanCn,
                organization = cleanOrg,
                email = email.trim(),
                password = password,
                validityYears = validityYears.coerceIn(1, 20)
            )
            val id = "id_${System.currentTimeMillis()}"
            val fileName = "$id.p12"
            File(digitalIdsDir(context), fileName).writeBytes(p12Bytes)

            val (cert, _) = loadKeyAndCertFromPkcs12(p12Bytes, password)
            val fp = fingerprintHex(cert.encoded, "SHA-256")
            val validUntil = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cert.notAfter)
            val record = StoredDigitalId(
                id = id,
                label = cleanCn,
                subjectCn = cleanCn,
                organization = cleanOrg,
                sha256Fingerprint = fp,
                validUntil = validUntil,
                fileName = fileName,
                isSelfSigned = true,
                createdAtMs = System.currentTimeMillis()
            )
            val updated = listDigitalIds(context).toMutableList()
            updated.add(0, record)
            saveDigitalIds(context, updated)

            // Automatically trust user's own Digital ID in local Trust Store
            trustCertificateBytes(context, cert.encoded, source = "OWN_DIGITAL_ID")
            record
        }
    }

    fun generateSelfSignedPkcs12Bytes(
        commonName: String,
        organization: String,
        email: String = "",
        password: String,
        validityYears: Int = 5
    ): ByteArray {
        val kpg = KeyPairGenerator.getInstance("RSA")
        kpg.initialize(2048)
        val kp = kpg.generateKeyPair()

        val dnParts = buildList {
            add("CN=${escapeDn(commonName)}")
            if (organization.isNotBlank()) add("O=${escapeDn(organization)}")
            if (email.isNotBlank()) add("E=${escapeDn(email)}")
        }.joinToString(",")
        val subject = X500Name(dnParts)
        val now = System.currentTimeMillis()
        val notBefore = Date(now - 60_000L)
        val notAfter = Date(now + validityYears.toLong() * 365L * 24L * 60L * 60L * 1000L)
        val serial = BigInteger.valueOf(now).abs().add(BigInteger.ONE)

        val builder = JcaX509v3CertificateBuilder(
            subject, serial, notBefore, notAfter, subject, kp.public
        )
        builder.addExtension(Extension.basicConstraints, true, BasicConstraints(false))
        builder.addExtension(
            Extension.keyUsage,
            true,
            KeyUsage(KeyUsage.digitalSignature or KeyUsage.nonRepudiation)
        )
        val signer = JcaContentSignerBuilder("SHA256WithRSAEncryption")
            .setProvider(bcProvider)
            .build(kp.private)
        val certHolder = builder.build(signer)
        val cert = JcaX509CertificateConverter().setProvider(bcProvider).getCertificate(certHolder)

        val ks = KeyStore.getInstance("PKCS12")
        ks.load(null, null)
        val pwdChars = password.toCharArray()
        ks.setKeyEntry("onecraft_id", kp.private, pwdChars, arrayOf(cert))
        val bos = ByteArrayOutputStream()
        ks.store(bos, pwdChars)
        return bos.toByteArray()
    }

    private fun escapeDn(value: String): String =
        value.replace(",", "\\,").replace("=", "\\=").replace(";", "\\;")

    suspend fun importDigitalIdUri(
        context: Context,
        uri: Uri,
        password: String,
        customLabel: String = ""
    ): Result<StoredDigitalId> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Cannot read .p12/.pfx file")
            val (cert, _) = loadKeyAndCertFromPkcs12(bytes, password)
            val subjDn = cert.subjectX500Principal?.name.orEmpty()
            val cn = extractDnField(subjDn, "CN").ifBlank { customLabel.ifBlank { "Imported ID" } }
            val org = extractDnField(subjDn, "O")
            val fp = fingerprintHex(cert.encoded, "SHA-256")
            val id = "id_${System.currentTimeMillis()}"
            val fileName = "$id.p12"
            File(digitalIdsDir(context), fileName).writeBytes(bytes)
            val record = StoredDigitalId(
                id = id,
                label = customLabel.ifBlank { cn },
                subjectCn = cn,
                organization = org,
                sha256Fingerprint = fp,
                validUntil = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cert.notAfter),
                fileName = fileName,
                isSelfSigned = cert.issuerX500Principal == cert.subjectX500Principal,
                createdAtMs = System.currentTimeMillis()
            )
            val updated = listDigitalIds(context).toMutableList()
            updated.add(0, record)
            saveDigitalIds(context, updated)
            trustCertificateBytes(context, cert.encoded, source = "OWN_DIGITAL_ID")
            record
        }
    }

    fun loadKeyAndCertFromPkcs12(p12Bytes: ByteArray, password: String): Pair<X509Certificate, PrivateKey> {
        val ks = KeyStore.getInstance("PKCS12")
        val pwdChars = password.toCharArray()
        ks.load(ByteArrayInputStream(p12Bytes), pwdChars)
        val aliases = ks.aliases()
        while (aliases.hasMoreElements()) {
            val alias = aliases.nextElement()
            if (ks.isKeyEntry(alias)) {
                val key = ks.getKey(alias, pwdChars) as? PrivateKey ?: continue
                val cert = ks.getCertificate(alias) as? X509Certificate ?: continue
                return cert to key
            }
        }
        error("No private key + X.509 certificate pair found in .p12/.pfx keystore")
    }

    // -------------------------------------------------------------------------
    // Real Incremental PDF Signing (Preserves Prior Signatures!)
    // -------------------------------------------------------------------------

    suspend fun signPdfIncrementally(
        context: Context,
        request: PdfSignRequest
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val idFile = File(digitalIdsDir(context), request.digitalId.fileName)
            require(idFile.exists()) { "Digital ID keystore file not found" }
            val p12Bytes = idFile.readBytes()
            val (cert, privateKey) = loadKeyAndCertFromPkcs12(p12Bytes, request.digitalIdPassword)

            val srcTemp = File.createTempFile("sig_src_", ".pdf", context.cacheDir)
            context.contentResolver.openInputStream(request.sourceUri)?.use { ins ->
                FileOutputStream(srcTemp).use { out -> ins.copyTo(out) }
            } ?: error("Cannot read source PDF")

            val appearanceBmp = renderAppearanceBitmap(context, request, cert)
            try {
                val signedBytes = signPdfBytesIncrementally(
                    pdfBytes = srcTemp.readBytes(),
                    cert = cert,
                    privateKey = privateKey,
                    appearanceBitmap = appearanceBmp,
                    signerName = request.signerDisplayName.ifBlank { request.digitalId.subjectCn },
                    reason = request.reason,
                    location = request.location,
                    contactInfo = request.contactInfo,
                    pageIndex = request.pageIndex,
                    normX = request.normX,
                    normY = request.normY,
                    normW = request.normW,
                    normH = request.normH,
                    lockDocumentAfterSigning = request.lockDocumentAfterSigning
                )
                // Ensure the user's signing cert is locally trusted
                trustCertificateBytes(context, cert.encoded, source = "OWN_DIGITAL_ID")
                OneCraftStorageExporter.saveBytesToDocuments(
                    context = context,
                    displayName = request.outputName,
                    mimeType = "application/pdf",
                    bytes = signedBytes
                ).getOrThrow()
            } finally {
                appearanceBmp.recycle()
                srcTemp.delete()
            }
        }
    }

    /**
     * Pure JVM-testable real CMS/PKCS#7 incremental PDF signer.
     * Uses saveIncremental() so existing signatures on the PDF remain byte-identical!
     */
    fun signPdfBytesIncrementally(
        pdfBytes: ByteArray,
        cert: X509Certificate,
        privateKey: PrivateKey,
        appearanceBitmap: Bitmap? = null,
        signerName: String,
        reason: String = "",
        location: String = "",
        contactInfo: String = "",
        pageIndex: Int = 0,
        normX: Float = 0.56f,
        normY: Float = 0.80f,
        normW: Float = 0.36f,
        normH: Float = 0.11f,
        lockDocumentAfterSigning: Boolean = false
    ): ByteArray {
        PDDocument.load(ByteArrayInputStream(pdfBytes)).use { doc ->
            val targetPageIdx = pageIndex.coerceIn(0, (doc.numberOfPages - 1).coerceAtLeast(0))
            val pdSig = PDSignature().apply {
                setFilter(PDSignature.FILTER_ADOBE_PPKLITE)
                setSubFilter(PDSignature.SUBFILTER_ADBE_PKCS7_DETACHED)
                name = signerName.ifBlank { "OneCraft Signer" }
                if (reason.isNotBlank()) setReason(reason)
                if (location.isNotBlank()) setLocation(location)
                if (contactInfo.isNotBlank()) setContactInfo(contactInfo)
                signDate = Calendar.getInstance()
            }

            if (lockDocumentAfterSigning) {
                // Add ISO 32000 DocMDP /P 1 transform reference dictionary
                val transformParams = COSDictionary().apply {
                    setItem(COSName.TYPE, COSName.getPDFName("TransformParams"))
                    setInt(COSName.P, 1) // No changes permitted
                    setName(COSName.V, "1.2")
                }
                val refDict = COSDictionary().apply {
                    setItem(COSName.TYPE, COSName.getPDFName("SigRef"))
                    setItem(COSName.getPDFName("TransformMethod"), COSName.getPDFName("DocMDP"))
                    setItem(COSName.getPDFName("TransformParams"), transformParams)
                }
                val refArray = COSArray().apply { add(refDict) }
                pdSig.cosObject.setItem(COSName.REFERENCE, refArray)
            }

            val options = SignatureOptions()
            options.setPreferredSignatureSize(SignatureOptions.DEFAULT_SIGNATURE_SIZE * 2)
            options.page = targetPageIdx

            val pageRect = doc.getPage(targetPageIdx).mediaBox ?: PDRectangle.A4
            if (appearanceBitmap != null) {
                val bos = ByteArrayOutputStream()
                appearanceBitmap.compress(Bitmap.CompressFormat.PNG, 100, bos)
                val designer = PDVisibleSignDesigner(
                    doc,
                    ByteArrayInputStream(bos.toByteArray()),
                    targetPageIdx + 1
                ).apply {
                    xAxis((normX.coerceIn(0.02f, 0.90f) * pageRect.width))
                    yAxis((normY.coerceIn(0.02f, 0.90f) * pageRect.height))
                    width((normW.coerceIn(0.15f, 0.70f) * pageRect.width))
                    height((normH.coerceIn(0.06f, 0.30f) * pageRect.height))
                }
                val visibleProps = PDVisibleSigProperties().apply {
                    signerName(signerName)
                    signerLocation(location)
                    signatureReason(reason)
                    preferredSize(0)
                    page(targetPageIdx + 1)
                    visualSignEnabled(true)
                    setPdVisibleSignature(designer)
                    buildSignature()
                }
                options.setVisualSignature(visibleProps.visibleSignature)
            } else {
                // Build a crisp programmatic vector appearance stream (also works cleanly on JVM unit tests!)
                val rect = PDRectangle(
                    normX.coerceIn(0.02f, 0.8f) * pageRect.width,
                    ((1f - normY - normH).coerceIn(0.02f, 0.85f)) * pageRect.height,
                    (normW.coerceIn(0.2f, 0.6f) * pageRect.width),
                    (normH.coerceIn(0.06f, 0.25f) * pageRect.height)
                )
                val sigTemplateStream = buildSimpleVisualTemplatePdf(pageRect, normX, normY, normW, normH, signerName, reason, location)
                options.setVisualSignature(sigTemplateStream)
            }

            val sigInterface = SignatureInterface { content: InputStream ->
                val dataBytes = content.readBytes()
                val gen = CMSSignedDataGenerator()
                val algName = when (privateKey.algorithm.uppercase(Locale.US)) {
                    "EC", "ECDSA" -> "SHA256withECDSA"
                    else -> "SHA256withRSA"
                }
                val contentSigner = JcaContentSignerBuilder(algName)
                    .setProvider(bcProvider)
                    .build(privateKey)
                gen.addSignerInfoGenerator(
                    JcaSignerInfoGeneratorBuilder(
                        JcaDigestCalculatorProviderBuilder().setProvider(bcProvider).build()
                    ).build(contentSigner, cert)
                )
                gen.addCertificates(JcaCertStore(listOf(cert)))
                val signedData = gen.generate(CMSProcessableByteArray(dataBytes), false)
                signedData.encoded
            }

            doc.addSignature(pdSig, sigInterface, options)
            val outBos = ByteArrayOutputStream()
            doc.saveIncremental(outBos)
            options.close()
            return outBos.toByteArray()
        }
    }

    private fun buildSimpleVisualTemplatePdf(
        pageRect: PDRectangle,
        normX: Float,
        normY: Float,
        normW: Float,
        normH: Float,
        signerName: String,
        reason: String,
        location: String
    ): InputStream {
        val x = normX.coerceIn(0.02f, 0.8f) * pageRect.width
        val w = normW.coerceIn(0.2f, 0.6f) * pageRect.width
        val h = normH.coerceIn(0.06f, 0.25f) * pageRect.height
        val y = (1f - normY - normH).coerceIn(0.02f, 0.85f) * pageRect.height
        val rect = PDRectangle(x, y, w, h)

        return PDDocument().use { templateDoc ->
            val page = com.tom_roush.pdfbox.pdmodel.PDPage(pageRect)
            templateDoc.addPage(page)

            val form = com.tom_roush.pdfbox.pdmodel.interactive.form.PDAcroForm(templateDoc)
            templateDoc.documentCatalog.acroForm = form

            val sigField = com.tom_roush.pdfbox.pdmodel.interactive.form.PDSignatureField(form).apply {
                partialName = "OneCraftSig_${System.currentTimeMillis()}"
            }
            val widget = sigField.widgets.first().apply {
                rectangle = rect
                setPage(page)
            }
            page.annotations.add(widget)
            form.fields.add(sigField)

            val apStream = PDAppearanceStream(templateDoc).apply {
                bBox = PDRectangle(0f, 0f, rect.width, rect.height)
                resources = PDResources()
            }
            PDPageContentStream(templateDoc, apStream).use { cs ->
                cs.setNonStrokingColor(248, 250, 252)
                cs.addRect(0f, 0f, rect.width, rect.height)
                cs.fill()
                cs.setStrokingColor(20, 115, 230)
                cs.setLineWidth(1.5f)
                cs.addRect(1f, 1f, (rect.width - 2f).coerceAtLeast(1f), (rect.height - 2f).coerceAtLeast(1f))
                cs.stroke()
            }
            val appearance = PDAppearanceDictionary().apply {
                setNormalAppearance(apStream)
            }
            widget.appearance = appearance

            val bos = ByteArrayOutputStream()
            templateDoc.save(bos)
            ByteArrayInputStream(bos.toByteArray())
        }
    }

    private fun renderAppearanceBitmap(
        context: Context,
        request: PdfSignRequest,
        cert: X509Certificate
    ): Bitmap {
        val w = 720
        val h = 210
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)

        // Subtle blue border matching #1473E6 PdfCraft aesthetic
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1473E6")
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawRoundRect(4f, 4f, w - 4f, h - 4f, 16f, 16f, borderPaint)

        // Left visual mark (drawn / typed / image)
        when (request.appearanceMode) {
            SignatureAppearanceMode.DRAWN -> {
                val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#0F172A")
                    style = Paint.Style.STROKE
                    strokeWidth = 6f
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                }
                request.drawnStrokes.forEach { pts ->
                    if (pts.size >= 2) {
                        val path = Path()
                        path.moveTo(22f + pts.first().first * 270f, 26f + pts.first().second * 150f)
                        pts.drop(1).forEach { (nx, ny) ->
                            path.lineTo(22f + nx * 270f, 26f + ny * 150f)
                        }
                        canvas.drawPath(path, ink)
                    }
                }
            }
            SignatureAppearanceMode.IMAGE -> {
                request.imageUri?.let { uri ->
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { ins ->
                            val raw = android.graphics.BitmapFactory.decodeStream(ins)
                            if (raw != null) {
                                val dst = android.graphics.RectF(20f, 22f, 290f, 188f)
                                canvas.drawBitmap(raw, null, dst, null)
                                raw.recycle()
                            }
                        }
                    }
                }
            }
            SignatureAppearanceMode.TYPED -> {
                val sigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#0F172A")
                    typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC or Typeface.BOLD)
                    textSize = 42f
                }
                val short = request.signerDisplayName.ifBlank { request.digitalId.subjectCn }.take(18)
                canvas.drawText(short, 24f, 118f, sigPaint)
            }
        }

        // Divider
        val divPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 2f
        }
        canvas.drawLine(312f, 20f, 312f, h - 20f, divPaint)

        // Right metadata block
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1473E6")
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 20f
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            typeface = Typeface.SANS_SERIF
            textSize = 18f
        }
        val cn = extractDnField(cert.subjectX500Principal?.name.orEmpty(), "CN").ifBlank { request.signerDisplayName }
        val ts = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        var y = 48f
        canvas.drawText("Digitally signed by", 332f, y, titlePaint)
        y += 28f
        canvas.drawText(cn.take(28), 332f, y, bodyPaint)
        y += 26f
        canvas.drawText("Date: $ts", 332f, y, bodyPaint)
        if (request.reason.isNotBlank()) {
            y += 26f
            canvas.drawText("Reason: ${request.reason.take(24)}", 332f, y, bodyPaint)
        }
        if (request.location.isNotBlank()) {
            y += 26f
            canvas.drawText("Location: ${request.location.take(22)}", 332f, y, bodyPaint)
        }
        if (request.lockDocumentAfterSigning) {
            y += 24f
            canvas.drawText("Document locked (DocMDP)", 332f, y, titlePaint)
        }
        return bmp
    }
}
