package com.tanmaydatta.onecraft.ui.sheets

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.onecraft.ui.theme.OutfitFontFamily
import java.io.File

enum class TypefacePref(val id: String, val label: String) {
    SYSTEM("system", "System sans"),
    OUTFIT("outfit", "Outfit"),
    SERIF("serif", "Serif"),
    MONOSPACE("mono", "Monospace");

    fun toFontFamily(): FontFamily = when (this) {
        SYSTEM -> FontFamily.SansSerif
        OUTFIT -> OutfitFontFamily
        SERIF -> FontFamily.Serif
        MONOSPACE -> FontFamily.Monospace
    }

    companion object {
        fun fromId(id: String?): TypefacePref = entries.firstOrNull { it.id == id } ?: OUTFIT
    }
}

enum class TextWeightPref(val id: String, val label: String, val weight: FontWeight) {
    REGULAR("regular", "Regular", FontWeight.Normal),
    MEDIUM("medium", "Medium", FontWeight.Medium),
    BOLD("bold", "Bold", FontWeight.Bold);

    companion object {
        fun fromId(id: String?): TextWeightPref = entries.firstOrNull { it.id == id } ?: MEDIUM
    }
}

object FontReadabilityPrefs {
    private const val PREF_NAME = "onecraft_font_prefs"
    private const val KEY_TYPEFACE = "typeface"
    private const val KEY_WEIGHT = "text_weight"
    private const val KEY_IMPORTED_FONT_NAME = "imported_font_name"

    fun loadTypeface(context: Context): TypefacePref {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return TypefacePref.fromId(sp.getString(KEY_TYPEFACE, TypefacePref.OUTFIT.id))
    }

    fun saveTypeface(context: Context, pref: TypefacePref) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TYPEFACE, pref.id)
            .apply()
    }

    fun loadWeight(context: Context): TextWeightPref {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return TextWeightPref.fromId(sp.getString(KEY_WEIGHT, TextWeightPref.MEDIUM.id))
    }

    fun saveWeight(context: Context, pref: TextWeightPref) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_WEIGHT, pref.id)
            .apply()
    }

    fun loadImportedFontName(context: Context): String? {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_IMPORTED_FONT_NAME, null)
    }

    fun importFontFile(context: Context, uri: Uri): String? {
        return runCatching {
            val resolver = context.contentResolver
            var displayName = "custom_font.ttf"
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val candidate = c.getString(idx)
                        if (!candidate.isNullOrBlank()) displayName = candidate
                    }
                }
            }
            val lower = displayName.lowercase()
            if (!lower.endsWith(".ttf") && !lower.endsWith(".otf")) return null
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            if (bytes.size > 8 * 1024 * 1024) return null
            val targetDir = File(context.filesDir, "fonts").apply { mkdirs() }
            val safeName = displayName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            File(targetDir, safeName).writeBytes(bytes)
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_IMPORTED_FONT_NAME, displayName)
                .apply()
            displayName
        }.getOrNull()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FontsReadabilitySheet(
    onDismiss: () -> Unit,
    onChanged: (TypefacePref, TextWeightPref) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var selectedTypeface by remember { mutableStateOf(FontReadabilityPrefs.loadTypeface(context)) }
    var selectedWeight by remember { mutableStateOf(FontReadabilityPrefs.loadWeight(context)) }
    var importedName by remember { mutableStateOf(FontReadabilityPrefs.loadImportedFontName(context)) }
    var importStatus by remember { mutableStateOf<String?>(null) }

    val fontPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val saved = FontReadabilityPrefs.importFontFile(context, uri)
            if (saved != null) {
                importedName = saved
                importStatus = "Imported $saved"
            } else {
                importStatus = "Please choose a .ttf or .otf file under 8 MB."
            }
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val previewFamily = selectedTypeface.toFontFamily()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = cs.surfaceContainerLow,
        modifier = Modifier.testTag("fonts_readability_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cs.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.TextFields,
                                contentDescription = null,
                                tint = cs.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Text(
                        text = "Fonts & readability",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(cs.surfaceContainerHighest)
                        .testTag("fonts_sheet_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close fonts sheet",
                        tint = cs.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Live preview card matching OneCraft v1.2.0 PDF page 13
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cs.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "MADE FOR YOU",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = previewFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        ),
                        color = cs.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Music feels closer.",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = previewFamily,
                            fontWeight = if (selectedWeight == TextWeightPref.REGULAR) FontWeight.SemiBold else FontWeight.Bold
                        ),
                        color = cs.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "And every word of it sings along with you",
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = previewFamily,
                            fontWeight = selectedWeight.weight
                        ),
                        color = cs.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Quick picks · Your genres · 3:42",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = previewFamily,
                            fontWeight = FontWeight.Normal
                        ),
                        color = cs.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "TYPEFACE",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 10.dp)
            )

            val rows = remember { TypefacePref.entries.chunked(2) }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { pref ->
                            val isSelected = pref == selectedTypeface
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (isSelected) cs.primaryContainer.copy(alpha = 0.48f) else cs.surfaceContainerHigh,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(1.8.dp, cs.primary, RoundedCornerShape(18.dp))
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable {
                                        selectedTypeface = pref
                                        FontReadabilityPrefs.saveTypeface(context, pref)
                                        onChanged(selectedTypeface, selectedWeight)
                                    }
                                    .testTag("font_typeface_${pref.id}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                ) {
                                    if (isSelected) {
                                        Surface(
                                            shape = CircleShape,
                                            color = cs.primary,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(22.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = "Selected",
                                                    tint = cs.onPrimary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                    }
                                    Column {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Aa",
                                            fontSize = 26.sp,
                                            fontFamily = pref.toFontFamily(),
                                            fontWeight = FontWeight.Bold,
                                            color = cs.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = pref.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Import font tile
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = cs.surfaceContainerHigh,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                fontPicker.launch(arrayOf("*/*"))
                            }
                            .testTag("font_import_btn")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = cs.onSurface,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Import font",
                                        tint = cs.surface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Import a font",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurface
                            )
                            Text(
                                text = importedName ?: ".ttf or .otf",
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "TEXT WEIGHT",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 10.dp)
            )

            Surface(
                shape = CircleShape,
                color = cs.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TextWeightPref.entries.forEach { weightPref ->
                        val isSelected = weightPref == selectedWeight
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) cs.onSurface else cs.surfaceContainerHigh)
                                .clickable {
                                    selectedWeight = weightPref
                                    FontReadabilityPrefs.saveWeight(context, weightPref)
                                    onChanged(selectedTypeface, selectedWeight)
                                }
                                .testTag("font_weight_${weightPref.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = weightPref.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = weightPref.weight,
                                color = if (isSelected) cs.surface else cs.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = importStatus
                    ?: "Heavier text is easier to read on a bright screen. Import a TrueType (.ttf) or OpenType (.otf) file up to 8 MB.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
        }
    }
}
