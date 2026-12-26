/*
 * OneCraft — Minimal Frosted PDF Reader Wrapper
 * Thin wrapper around PdfCraftScreen with PDF-only navigation (no PDF → W / Office handoffs).
 */
package com.tanmaydatta.onecraft.ui.pdf

import android.net.Uri
import androidx.compose.runtime.Composable
import com.tanmaydatta.onecraft.ui.studio.PdfCraftScreen
import com.tanmaydatta.onecraft.ui.studio.PdfStudioInitialAction

@Composable
fun PdfReaderScreen(
    initialUri: Uri?,
    initialPdfAction: PdfStudioInitialAction,
    defaultEInkMode: Boolean,
    onBack: () -> Unit,
    onDocumentSaved: (Uri, String) -> Unit,
) {
    PdfCraftTheme {
        PdfCraftScreen(
            initialUri = initialUri,
            initialPdfAction = initialPdfAction,
            defaultEInkMode = defaultEInkMode,
            onBack = onBack,
            onDocumentSaved = onDocumentSaved,
            onOpenConvertedTool = { _, _ -> },
        )
    }
}
