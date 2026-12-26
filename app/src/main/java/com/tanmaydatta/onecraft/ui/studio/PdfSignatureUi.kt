/*
 * OneCraft — Adobe Acrobat Desktop-Style Signature Status Banner, Properties, Trust Store & Signing UI
 * Copyright (C) 2025-2026 Tanmay Datta
 * Strictly honest cryptographic UX: never fakes a green checkmark.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.studio

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Help
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.onecraft.docs.PdfSignRequest
import com.tanmaydatta.onecraft.docs.PdfSignatureDetail
import com.tanmaydatta.onecraft.docs.PdfSignatureInspectionResult
import com.tanmaydatta.onecraft.docs.PdfSignatureTrustStatus
import com.tanmaydatta.onecraft.docs.SignatureAppearanceMode
import com.tanmaydatta.onecraft.docs.StoredDigitalId
import com.tanmaydatta.onecraft.docs.TrustedCertEntry
import com.tanmaydatta.onecraft.ui.pdf.PdfCraftPalette

/**
 * Top Adobe Acrobat Desktop-style Signature Status Banner shown inside the PDF Viewer.
 */
@Composable
fun PdfSignatureStatusBanner(
    inspection: PdfSignatureInspectionResult,
    onOpenProperties: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (inspection.overallStatus == PdfSignatureTrustStatus.UNSIGNED || inspection.signatures.isEmpty()) {
        return
    }
    val dark = isSystemInDarkTheme()
    val (bg, fg, icon, title, subtitle) = when (inspection.overallStatus) {
        PdfSignatureTrustStatus.VALID -> BannerVisual(
            bg = if (dark) PdfCraftPalette.SigValidDarkBg else PdfCraftPalette.SigValidBg,
            fg = if (dark) Color(0xFF6EE7B7) else PdfCraftPalette.SigValidFg,
            icon = Icons.Rounded.CheckCircle,
            title = "Signed and all signatures are valid",
            subtitle = inspection.signatures.firstOrNull()?.trustSource ?: "Trusted certificate chain verified"
        )
        PdfSignatureTrustStatus.UNKNOWN -> BannerVisual(
            bg = if (dark) PdfCraftPalette.SigUnknownDarkBg else PdfCraftPalette.SigUnknownBg,
            fg = if (dark) Color(0xFFFCD34D) else PdfCraftPalette.SigUnknownFg,
            icon = Icons.Rounded.Help,
            title = if (inspection.isLikelyGovernmentOrEsign) {
                "Validity Unknown · Tap to validate gov/e-Sign"
            } else {
                "At least one signature has problems (Validity Unknown)"
            },
            subtitle = "File bytes intact (/ByteRange OK) · Signer not yet trusted"
        )
        PdfSignatureTrustStatus.INVALID -> BannerVisual(
            bg = if (dark) PdfCraftPalette.SigInvalidDarkBg else PdfCraftPalette.SigInvalidBg,
            fg = if (dark) Color(0xFFFCA5A5) else PdfCraftPalette.SigInvalidFg,
            icon = Icons.Rounded.Cancel,
            title = "At least one signature is INVALID",
            subtitle = inspection.signatures.firstOrNull { it.status == PdfSignatureTrustStatus.INVALID }?.statusReason
                ?: "Document may have been modified after signing"
        )
        PdfSignatureTrustStatus.UNSIGNED -> return
    }

    Surface(
        onClick = onOpenProperties,
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("pdf_signature_status_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = fg,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = fg,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = fg.copy(alpha = 0.88f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = fg.copy(alpha = 0.14f)
            ) {
                Text(
                    text = "Signature Panel",
                    color = fg,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

private data class BannerVisual(
    val bg: Color,
    val fg: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val title: String,
    val subtitle: String
)

/**
 * Desktop Adobe Acrobat-style Signature Properties dialog with one-tap "Validate & Trust Signer"
 * and CA (.cer/.pem) import. Does NOT modify original signed PDF bytes.
 */
@Composable
fun PdfSignaturePropertiesDialog(
    inspection: PdfSignatureInspectionResult,
    onDismiss: () -> Unit,
    onTrustSigner: (PdfSignatureDetail) -> Unit,
    onImportCaCert: (Uri) -> Unit,
    onOpenTrustStore: () -> Unit
) {
    var selectedIdx by remember { mutableIntStateOf(0) }
    var showCertDetails by remember { mutableStateOf(false) }
    val sig = inspection.signatures.getOrNull(selectedIdx) ?: inspection.signatures.firstOrNull()

    val caPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportCaCert(uri)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val (icon, tint) = when (sig?.status) {
                    PdfSignatureTrustStatus.VALID -> Icons.Rounded.CheckCircle to PdfCraftPalette.SigValidFg
                    PdfSignatureTrustStatus.INVALID -> Icons.Rounded.Cancel to PdfCraftPalette.SigInvalidFg
                    else -> Icons.Rounded.Help to PdfCraftPalette.SigUnknownFg
                }
                Icon(icon, contentDescription = null, tint = tint)
                Text("Signature Properties", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        },
        text = {
            if (sig == null) {
                Text("No digital signatures were found in this PDF document.")
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (inspection.signatures.size > 1) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            inspection.signatures.forEachIndexed { idx, s ->
                                FilterChip(
                                    selected = idx == selectedIdx,
                                    onClick = { selectedIdx = idx },
                                    label = { Text("Sig #${idx + 1}: ${s.signerCn.take(12)}") }
                                )
                            }
                        }
                    }

                    val badgeBg = when (sig.status) {
                        PdfSignatureTrustStatus.VALID -> PdfCraftPalette.SigValidBg
                        PdfSignatureTrustStatus.INVALID -> PdfCraftPalette.SigInvalidBg
                        else -> PdfCraftPalette.SigUnknownBg
                    }
                    val badgeFg = when (sig.status) {
                        PdfSignatureTrustStatus.VALID -> PdfCraftPalette.SigValidFg
                        PdfSignatureTrustStatus.INVALID -> PdfCraftPalette.SigInvalidFg
                        else -> PdfCraftPalette.SigUnknownFg
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = badgeBg,
                        border = BorderStroke(1.dp, badgeFg.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(sig.statusHeadline, fontWeight = FontWeight.Bold, color = badgeFg, fontSize = 14.sp)
                            Text(sig.statusReason, color = badgeFg.copy(alpha = 0.9f), fontSize = 11.5.sp, lineHeight = 16.sp)
                        }
                    }

                    // Key identity rows
                    SigInfoRow("Signer", sig.signerCn)
                    if (sig.organization.isNotBlank()) SigInfoRow("Organization", sig.organization)
                    SigInfoRow("Issuer", sig.issuerCn)
                    SigInfoRow("Signed On", sig.signingTimestamp)
                    SigInfoRow("Algorithm", sig.signatureAlgorithm)
                    SigInfoRow(
                        "Modification Check",
                        when {
                            !sig.byteRangeIntact -> "FAILED — Document altered or corrupt /ByteRange"
                            sig.hasIncrementalChangesAfterSig -> "Signed bytes intact (incremental updates present)"
                            else -> "Document has NOT been modified since signing"
                        }
                    )
                    if (sig.docMdpPermission != null) {
                        SigInfoRow(
                            "DocMDP Lock",
                            when (sig.docMdpPermission) {
                                1 -> "Locked (No changes permitted)"
                                2 -> "Form filling & signing allowed"
                                else -> "Annotations & form filling allowed"
                            }
                        )
                    }
                    if (sig.reason.isNotBlank()) SigInfoRow("Reason", sig.reason)
                    if (sig.location.isNotBlank()) SigInfoRow("Location", sig.location)
                    if (sig.contactInfo.isNotBlank()) SigInfoRow("Contact", sig.contactInfo)
                    SigInfoRow(
                        "Certificate Validity",
                        "${sig.validFrom} → ${sig.validUntil}" +
                            if (!sig.isCertWithinValidity) " (Expired / Outside range)" else ""
                    )

                    if (inspection.isLikelyGovernmentOrEsign && sig.status == PdfSignatureTrustStatus.UNKNOWN) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "India e-Sign / Gov PDF detected (CCA / NIC / e-Mudhra / UIDAI). " +
                                    "Import the official Root CA (.cer/.pem) or tap \"Validate & Trust Signer\" to add this certificate to your local Trust Store without modifying the PDF.",
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    // Expandable Certificate Details Viewer
                    Surface(
                        onClick = { showCertDetails = !showCertDetails },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Certificate Details & Fingerprints", fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                            Icon(
                                if (showCertDetails) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (showCertDetails) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            SigMonoRow("Serial", sig.serialHex.ifBlank { "—" })
                            SigMonoRow("SHA-256", sig.sha256Fingerprint.ifBlank { "—" })
                            SigMonoRow("SHA-1", sig.sha1Fingerprint.ifBlank { "—" })
                            SigMonoRow("ByteRange", sig.byteRangeSummary)
                            if (sig.subjectDn.isNotBlank()) SigMonoRow("Subject DN", sig.subjectDn)
                            if (sig.issuerDn.isNotBlank()) SigMonoRow("Issuer DN", sig.issuerDn)
                            if (sig.chainCertSummaries.isNotEmpty()) {
                                Text("Certificate Chain:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                sig.chainCertSummaries.forEach { c ->
                                    Text("• $c", fontSize = 10.5.sp, lineHeight = 14.sp)
                                }
                            }
                        }
                    }

                    // Trust Store Actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { caPicker.launch(arrayOf("*/*")) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.UploadFile, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Import CA", fontSize = 12.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenTrustStore,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Shield, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Trust Store", fontSize = 12.sp, maxLines = 1)
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (sig != null && sig.byteRangeIntact && sig.status == PdfSignatureTrustStatus.UNKNOWN && sig.certDerBytes != null) {
                Button(
                    onClick = { onTrustSigner(sig) },
                    colors = ButtonDefaults.buttonColors(containerColor = PdfCraftPalette.SigValidFg),
                    modifier = Modifier.testTag("pdf_validate_trust_signer_btn")
                ) {
                    Icon(Icons.Rounded.VerifiedUser, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Validate & Trust Signer")
                }
            } else {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        },
        dismissButton = {
            if (sig != null && sig.byteRangeIntact && sig.status == PdfSignatureTrustStatus.UNKNOWN) {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}

@Composable
private fun SigInfoRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun SigMonoRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 10.sp, fontFamily = FontFamily.Monospace, lineHeight = 13.sp)
    }
}

/**
 * Local Trust Store Manager Dialog (imported CCA/NIC/e-Mudhra/UIDAI CAs & user-trusted signers).
 */
@Composable
fun PdfTrustStoreDialog(
    entries: List<TrustedCertEntry>,
    onDismiss: () -> Unit,
    onImportCaCert: (Uri) -> Unit,
    onRemoveEntry: (String) -> Unit
) {
    val caPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportCaCert(uri)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = PdfCraftPalette.PrimaryBlue)
                Text("Local Trust Store", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Import India CCA, NIC, e-Mudhra, UIDAI, or enterprise Root CA certificates (.cer / .crt / .pem) to verify PDF signatures 100% offline.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = { caPicker.launch(arrayOf("*/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.UploadFile, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Import CA Certificate (.cer / .pem)")
                }
                if (entries.isEmpty()) {
                    Text(
                        "No trusted certificates added yet. Signed PDFs will show yellow \"Validity Unknown\" until their issuer or signer is trusted here.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(entries, key = { it.id }) { entry ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.VerifiedUser, null, tint = PdfCraftPalette.SigValidFg, modifier = Modifier.size(20.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(entry.subjectCn, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${entry.source.replace('_', ' ')} · Valid until ${entry.validUntil}", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("SHA-256: ${entry.sha256Fingerprint.take(26)}…", fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                                    }
                                    IconButton(onClick = { onRemoveEntry(entry.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove trusted cert", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

/**
 * Desktop Adobe Acrobat-style "Sign Document" Dialog with real incremental PKCS#7 signing,
 * Draw / Type / Image appearance, self-signed Digital ID creation, .p12/.pfx import, and DocMDP lock.
 */
@Composable
fun PdfSignDocumentDialog(
    sourceUri: Uri,
    suggestedBaseName: String,
    currentPageIndex: Int,
    pageCount: Int,
    digitalIds: List<StoredDigitalId>,
    onDismiss: () -> Unit,
    onCreateSelfSignedId: (name: String, org: String, email: String, password: String) -> Unit,
    onImportDigitalId: (uri: Uri, password: String) -> Unit,
    onExecuteSign: (PdfSignRequest) -> Unit
) {
    var appearanceMode by remember { mutableStateOf(SignatureAppearanceMode.TYPED) }
    var selectedId by remember(digitalIds) { mutableStateOf(digitalIds.firstOrNull()) }
    var idPassword by remember { mutableStateOf("") }
    var signerName by remember(selectedId) { mutableStateOf(selectedId?.subjectCn ?: "") }
    var reason by remember { mutableStateOf("Approved") }
    var location by remember { mutableStateOf("") }
    var contactInfo by remember { mutableStateOf("") }
    var lockDoc by remember { mutableStateOf(false) }
    var imageUri by remember { mutableStateOf<Uri?>(null) }

    val drawnStrokes = remember { mutableStateListOf<List<Pair<Float, Float>>>() }
    var activeStroke by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }

    var showCreateIdForm by remember { mutableStateOf(digitalIds.isEmpty()) }
    var newIdName by remember { mutableStateOf("") }
    var newIdOrg by remember { mutableStateOf("") }
    var newIdEmail by remember { mutableStateOf("") }
    var newIdPwd by remember { mutableStateOf("") }

    var showImportIdForm by remember { mutableStateOf(false) }
    var importUri by remember { mutableStateOf<Uri?>(null) }
    var importPwd by remember { mutableStateOf("") }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) imageUri = uri
    }
    val p12Picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            importUri = uri
            showImportIdForm = true
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Draw, contentDescription = null, tint = PdfCraftPalette.PrimaryBlue)
                Text("Sign Document (Digital ID)", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Applies a real cryptographic CMS/PKCS#7 incremental signature preserving prior signatures.",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Digital ID selection
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = { showCreateIdForm = !showCreateIdForm; showImportIdForm = false },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New ID", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { p12Picker.launch(arrayOf("application/x-pkcs12", "application/octet-stream", "*/*")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Key, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Import .p12", fontSize = 12.sp)
                    }
                }

                if (showCreateIdForm) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Create Local Self-Signed Digital ID", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            OutlinedTextField(value = newIdName, onValueChange = { newIdName = it }, label = { Text("Full Name (CN)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = newIdOrg, onValueChange = { newIdOrg = it }, label = { Text("Organization (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = newIdEmail, onValueChange = { newIdEmail = it }, label = { Text("Email (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = newIdPwd, onValueChange = { newIdPwd = it }, label = { Text("ID Passphrase (min 4 chars)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                            Button(
                                enabled = newIdName.isNotBlank() && newIdPwd.length >= 4,
                                onClick = {
                                    onCreateSelfSignedId(newIdName.trim(), newIdOrg.trim(), newIdEmail.trim(), newIdPwd)
                                    idPassword = newIdPwd
                                    signerName = newIdName.trim()
                                    showCreateIdForm = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Create & Trust Digital ID") }
                        }
                    }
                }

                if (showImportIdForm && importUri != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Unlock Imported .p12 / .pfx", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            OutlinedTextField(value = importPwd, onValueChange = { importPwd = it }, label = { Text("Passphrase") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                            Button(
                                onClick = {
                                    importUri?.let { onImportDigitalId(it, importPwd) }
                                    idPassword = importPwd
                                    showImportIdForm = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Import Digital ID") }
                        }
                    }
                }

                if (digitalIds.isNotEmpty()) {
                    Text("Select Digital ID", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    digitalIds.forEach { did ->
                        val active = selectedId?.id == did.id
                        Surface(
                            onClick = {
                                selectedId = did
                                if (signerName.isBlank()) signerName = did.subjectCn
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            border = if (active) BorderStroke(1.5.dp, PdfCraftPalette.PrimaryBlue) else null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(did.subjectCn, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text("${did.organization.ifBlank { "Self-signed" }} · Valid until ${did.validUntil}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = idPassword,
                        onValueChange = { idPassword = it },
                        label = { Text("Digital ID Passphrase") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                HorizontalDivider()

                // Appearance Mode (Type / Draw / Image)
                Text("Signature Appearance", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SignatureAppearanceMode.entries.forEach { mode ->
                        FilterChip(
                            selected = appearanceMode == mode,
                            onClick = { appearanceMode = mode },
                            label = { Text(mode.label) }
                        )
                    }
                }

                when (appearanceMode) {
                    SignatureAppearanceMode.TYPED -> {
                        OutlinedTextField(
                            value = signerName,
                            onValueChange = { signerName = it },
                            label = { Text("Display Name on Stamp") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    SignatureAppearanceMode.DRAWN -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White)
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                                .pointerInput(Unit) {
                                    detectDragGestures(
                                        onDragStart = { offset ->
                                            activeStroke = listOf(
                                                (offset.x / size.width.coerceAtLeast(1)) to (offset.y / size.height.coerceAtLeast(1))
                                            )
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            val p = change.position
                                            activeStroke = activeStroke + (
                                                (p.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f) to
                                                    (p.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                )
                                        },
                                        onDragEnd = {
                                            if (activeStroke.size >= 2) drawnStrokes += activeStroke
                                            activeStroke = emptyList()
                                        }
                                    )
                                }
                        ) {
                            Canvas(modifier = Modifier.fillMaxWidth().height(110.dp)) {
                                (drawnStrokes + listOf(activeStroke)).forEach { pts ->
                                    if (pts.size >= 2) {
                                        val path = Path()
                                        path.moveTo(pts.first().first * size.width, pts.first().second * size.height)
                                        pts.drop(1).forEach { (nx, ny) -> path.lineTo(nx * size.width, ny * size.height) }
                                        drawPath(path, Color(0xFF0F172A), style = Stroke(4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                                    }
                                }
                            }
                            if (drawnStrokes.isEmpty() && activeStroke.isEmpty()) {
                                Text("Draw your signature here", color = Color(0xFF94A3B8), fontSize = 12.sp, modifier = Modifier.align(Alignment.Center))
                            }
                        }
                        TextButton(onClick = { drawnStrokes.clear(); activeStroke = emptyList() }) {
                            Text("Clear Drawing")
                        }
                    }
                    SignatureAppearanceMode.IMAGE -> {
                        OutlinedButton(
                            onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Image, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (imageUri != null) "Signature image selected ✓" else "Choose signature image")
                        }
                    }
                }

                OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = contactInfo, onValueChange = { contactInfo = it }, label = { Text("Contact (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Lock, null, modifier = Modifier.size(18.dp))
                        Column {
                            Text("Lock document after signing", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            Text("Applies DocMDP /P 1 (no further changes)", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = lockDoc, onCheckedChange = { lockDoc = it })
                }
            }
        },
        confirmButton = {
            val canSign = selectedId != null && idPassword.isNotEmpty() &&
                (appearanceMode != SignatureAppearanceMode.DRAWN || drawnStrokes.isNotEmpty())
            Button(
                enabled = canSign,
                onClick = {
                    val did = selectedId ?: return@Button
                    val cleanBase = suggestedBaseName.substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "Document" }
                    onExecuteSign(
                        PdfSignRequest(
                            sourceUri = sourceUri,
                            digitalId = did,
                            digitalIdPassword = idPassword,
                            signerDisplayName = signerName.ifBlank { did.subjectCn },
                            appearanceMode = appearanceMode,
                            drawnStrokes = drawnStrokes.toList(),
                            imageUri = imageUri,
                            reason = reason.trim(),
                            location = location.trim(),
                            contactInfo = contactInfo.trim(),
                            pageIndex = currentPageIndex.coerceIn(0, (pageCount - 1).coerceAtLeast(0)),
                            lockDocumentAfterSigning = lockDoc,
                            outputName = "${cleanBase}_Signed.pdf"
                        )
                    )
                },
                modifier = Modifier.testTag("pdf_execute_digital_sign_btn")
            ) {
                Text("Sign & Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
