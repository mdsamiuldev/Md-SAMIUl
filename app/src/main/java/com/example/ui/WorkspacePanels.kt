package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ImportedDocument
import com.example.model.PasteInputMode
import com.example.model.ScanProgress
import com.example.ui.theme.BkashBorderLight
import com.example.ui.theme.BkashPink
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NagadBorderLight
import com.example.ui.theme.NagadOrange

@Composable
fun SourceImportPanel(
    importedDocs: List<ImportedDocument>,
    extractedText: String,
    detectedNumbersCount: Int,
    isScanning: Boolean,
    scanProgress: ScanProgress?,
    onImportImages: () -> Unit,
    onImportPdfFiles: () -> Unit,
    onExtractedTextChange: (String) -> Unit,
    onRemoveDoc: (String) -> Unit,
    onCopyExtractedText: () -> Unit,
    onClearSource: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = "১",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "ছবি বা পিডিএফ থেকে টেক্সট",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "একসাথে ৮-১০+ ছবি বা পিডিএফ ফাইল যোগ করতে পারবেন",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (extractedText.isNotBlank() || importedDocs.isNotEmpty()) {
                    IconButton(
                        onClick = onClearSource,
                        modifier = Modifier.testTag("clear_source_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "টেক্সট মুছুন",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Import Drop Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            )
                        ),
                        shape = RoundedCornerShape(14.dp),
                    )
                    .padding(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onImportImages,
                        enabled = !isScanning,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("import_images_button"),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddPhotoAlternate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ছবি ইমপোর্ট", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    OutlinedButton(
                        onClick = onImportPdfFiles,
                        enabled = !isScanning,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("import_pdf_button"),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("একাধিক পিডিএফ", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            AnimatedVisibility(visible = isScanning) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val progressLabel = if (scanProgress != null) {
                        "স্ক্যান হচ্ছে: ${scanProgress.currentFileName} (${scanProgress.currentFileIndex}/${scanProgress.totalFiles}, পৃষ্ঠা ${scanProgress.currentPage}/${scanProgress.totalPages})"
                    } else {
                        "ছবি/পিডিএফ থেকে টেক্সট বের করা হচ্ছে..."
                    }
                    Text(
                        text = progressLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            if (importedDocs.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "যুক্ত ফাইল: ${importedDocs.size} টি (আরও পিডিএফ/ছবি যোগ করতে উপরের বাটনে চাপুন)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    importedDocs.forEach { doc ->
                        InputChip(
                            selected = false,
                            onClick = {},
                            leadingIcon = {
                                Icon(
                                    imageVector = if (doc.isPdf) Icons.Default.PictureAsPdf else Icons.Default.Description,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = {
                                Text(
                                    text = if (doc.isPdf) "${doc.displayName} (${doc.pageCount}p)" else doc.displayName,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { onRemoveDoc(doc.id) },
                                    modifier = Modifier.size(18.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "${doc.displayName} সরান",
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        text = "সনাক্তকৃত নাম্বার: $detectedNumbersCount টি",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }

                if (extractedText.isNotBlank()) {
                    TextButton(
                        onClick = onCopyExtractedText,
                        modifier = Modifier.testTag("copy_extracted_text_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("টেক্সট কপি")
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            OutlinedTextField(
                value = extractedText,
                onValueChange = onExtractedTextChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 148.dp, max = 230.dp)
                    .testTag("extracted_text_input"),
                textStyle = TextStyle(
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                placeholder = {
                    Text(
                        text = "ইমপোর্ট করা ছবি বা পিডিএফ-এর লেখা এখানে টেক্সট আকারে দেখাবে...\n(চাইলে সরাসরি টেক্সট পেস্ট বা এডিটও করতে পারবেন)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                shape = RoundedCornerShape(12.dp),
            )
        }
    }
}

@Composable
fun TargetPastePanel(
    pasteMode: PasteInputMode,
    unifiedText: String,
    bkashText: String,
    nagadText: String,
    targetCount: Int,
    onPasteModeChange: (PasteInputMode) -> Unit,
    onUnifiedChange: (String) -> Unit,
    onBkashChange: (String) -> Unit,
    onNagadChange: (String) -> Unit,
    onPasteFromClipboardUnified: () -> Unit,
    onPasteFromClipboardBkash: () -> Unit,
    onPasteFromClipboardNagad: () -> Unit,
    onClearTargets: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = "২",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "বিকাশ ও নগদ নাম্বার পেস্ট করুন",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "আপনার ৫০টি বা যেকোনো সংখ্যক নাম্বার এখানে পেস্ট করুন",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (unifiedText.isNotBlank() || bkashText.isNotBlank() || nagadText.isNotBlank()) {
                    IconButton(
                        onClick = onClearTargets,
                        modifier = Modifier.testTag("clear_targets_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "পেস্ট করা নাম্বার মুছুন",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("paste_mode_segmented"),
            ) {
                SegmentedButton(
                    selected = pasteMode == PasteInputMode.UNIFIED,
                    onClick = { onPasteModeChange(PasteInputMode.UNIFIED) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                ) {
                    Text("একসাথে (অটো)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                SegmentedButton(
                    selected = pasteMode == PasteInputMode.SEPARATE,
                    onClick = { onPasteModeChange(PasteInputMode.SEPARATE) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                ) {
                    Text("বিকাশ ও নগদ আলাদা", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                ) {
                    Text(
                        text = "টার্গেট নাম্বার: $targetCount টি",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }

                if (pasteMode == PasteInputMode.UNIFIED) {
                    TextButton(
                        onClick = onPasteFromClipboardUnified,
                        modifier = Modifier.testTag("paste_unified_clipboard_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentPaste,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("পেস্ট করুন")
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (pasteMode == PasteInputMode.UNIFIED) {
                OutlinedTextField(
                    value = unifiedText,
                    onValueChange = onUnifiedChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 165.dp, max = 250.dp)
                        .testTag("unified_numbers_input"),
                    textStyle = TextStyle(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    placeholder = {
                        Text(
                            text = "নাম্বারগুলো এখানে পেস্ট করুন...\nউদাহরণ:\n01712345678 bKash\n01812345678 Nagad\n01912345678",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // bKash Paste Box
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilterChip(
                                selected = true,
                                onClick = {},
                                label = { Text("বিকাশ (bKash) নাম্বার", fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BkashPink,
                                    selectedLabelColor = Color.White,
                                ),
                            )
                            TextButton(
                                onClick = onPasteFromClipboardBkash,
                                modifier = Modifier.testTag("paste_bkash_clipboard_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentPaste,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = BkashPink,
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("পেস্ট", color = BkashPink)
                            }
                        }
                        OutlinedTextField(
                            value = bkashText,
                            onValueChange = onBkashChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 96.dp, max = 145.dp)
                                .testTag("bkash_numbers_input"),
                            textStyle = TextStyle(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                            ),
                            placeholder = {
                                Text(
                                    text = "বিকাশ নাম্বারগুলো এখানে পেস্ট করুন...",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BkashPink,
                                unfocusedBorderColor = BkashBorderLight,
                            ),
                            shape = RoundedCornerShape(12.dp),
                        )
                    }

                    // Nagad Paste Box
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilterChip(
                                selected = true,
                                onClick = {},
                                label = { Text("নগদ (Nagad) নাম্বার", fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NagadOrange,
                                    selectedLabelColor = Color.White,
                                ),
                            )
                            TextButton(
                                onClick = onPasteFromClipboardNagad,
                                modifier = Modifier.testTag("paste_nagad_clipboard_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentPaste,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = NagadOrange,
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("পেস্ট", color = NagadOrange)
                            }
                        }
                        OutlinedTextField(
                            value = nagadText,
                            onValueChange = onNagadChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 96.dp, max = 145.dp)
                                .testTag("nagad_numbers_input"),
                            textStyle = TextStyle(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                            ),
                            placeholder = {
                                Text(
                                    text = "নগদ নাম্বারগুলো এখানে পেস্ট করুন...",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NagadOrange,
                                unfocusedBorderColor = NagadBorderLight,
                            ),
                            shape = RoundedCornerShape(12.dp),
                        )
                    }
                }
            }
        }
    }
}
