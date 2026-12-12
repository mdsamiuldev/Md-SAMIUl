package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.WalletProvider
import com.example.ui.theme.BkashPink
import com.example.ui.theme.NagadOrange

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LendenMatchScreen(
    uiState: MainUiState,
    onImportImagesClick: () -> Unit,
    onImportPdfFilesClick: () -> Unit,
    onExtractedTextChange: (String) -> Unit,
    onRemoveDoc: (String) -> Unit,
    onClearSource: () -> Unit,
    onPasteModeChange: (com.example.model.PasteInputMode) -> Unit,
    onUnifiedTargetChange: (String) -> Unit,
    onBkashTargetChange: (String) -> Unit,
    onNagadTargetChange: (String) -> Unit,
    onAssignProvider: (String, WalletProvider) -> Unit,
    onClearTargets: () -> Unit,
    onClearAll: () -> Unit,
    onGeneratePdfClick: () -> Unit,
    onDismissPdfPreview: () -> Unit,
    onSavePdfClick: () -> Unit,
    onSharePdfClick: () -> Unit,
    onClearMessages: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboardManager = LocalClipboardManager.current

    LaunchedEffect(uiState.statusMessage, uiState.errorMessage) {
        val message = uiState.errorMessage ?: uiState.statusMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            onClearMessages()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White,
                ),
                title = {
                    Column {
                        Text(
                            text = "লেনদেন ম্যাচ",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                        )
                        Text(
                            text = "বিকাশ ও নগদ চার্ট স্ক্যানার • ১-পৃষ্ঠা পিডিএফ",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                actions = {
                    if (uiState.extractedText.isNotBlank() ||
                        uiState.unifiedTargetText.isNotBlank() ||
                        uiState.bkashTargetText.isNotBlank() ||
                        uiState.nagadTargetText.isNotBlank()
                    ) {
                        IconButton(
                            onClick = onClearAll,
                            modifier = Modifier.testTag("clear_all_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.RestartAlt,
                                contentDescription = "সব রিসেট করুন",
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (uiState.matchResult.totalMatchedCount > 0) {
                Surface(
                    shadowElevation = 10.dp,
                    tonalElevation = 4.dp,
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "মোট ম্যাচ: ${uiState.matchResult.totalMatchedCount} টি",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "বিকাশ: ${uiState.matchResult.bkashMatches.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BkashPink,
                                )
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "নগদ: ${uiState.matchResult.nagadMatches.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NagadOrange,
                                )
                            }
                        }

                        Button(
                            onClick = onGeneratePdfClick,
                            enabled = !uiState.isGeneratingPdf,
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("preview_pdf_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                            ),
                        ) {
                            if (uiState.isGeneratingPdf) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.PictureAsPdf,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "১ পৃষ্ঠার পিডিএফ",
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val isWideScreen = maxWidth >= 720.dp

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1180.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        val sourcePanel: @Composable (Modifier) -> Unit = { mod ->
                            SourceImportPanel(
                                importedDocs = uiState.importedDocs,
                                extractedText = uiState.extractedText,
                                detectedNumbersCount = uiState.matchResult.totalExtractedNumbersCount,
                                isScanning = uiState.isScanning,
                                scanProgress = uiState.scanProgress,
                                onImportImages = onImportImagesClick,
                                onImportPdfFiles = onImportPdfFilesClick,
                                onExtractedTextChange = onExtractedTextChange,
                                onRemoveDoc = onRemoveDoc,
                                onCopyExtractedText = {
                                    clipboardManager.setText(AnnotatedString(uiState.extractedText))
                                },
                                onClearSource = onClearSource,
                                modifier = mod,
                            )
                        }

                        val pastePanel: @Composable (Modifier) -> Unit = { mod ->
                            TargetPastePanel(
                                pasteMode = uiState.pasteMode,
                                unifiedText = uiState.unifiedTargetText,
                                bkashText = uiState.bkashTargetText,
                                nagadText = uiState.nagadTargetText,
                                targetCount = uiState.matchResult.totalTargetNumbersCount,
                                onPasteModeChange = onPasteModeChange,
                                onUnifiedChange = onUnifiedTargetChange,
                                onBkashChange = onBkashTargetChange,
                                onNagadChange = onNagadTargetChange,
                                onPasteFromClipboardUnified = {
                                    val clip = clipboardManager.getText()?.text.orEmpty()
                                    if (clip.isNotBlank()) {
                                        val combined = listOf(uiState.unifiedTargetText.trim(), clip.trim())
                                            .filter { it.isNotEmpty() }
                                            .joinToString("\n")
                                        onUnifiedTargetChange(combined)
                                    }
                                },
                                onPasteFromClipboardBkash = {
                                    val clip = clipboardManager.getText()?.text.orEmpty()
                                    if (clip.isNotBlank()) {
                                        val combined = listOf(uiState.bkashTargetText.trim(), clip.trim())
                                            .filter { it.isNotEmpty() }
                                            .joinToString("\n")
                                        onBkashTargetChange(combined)
                                    }
                                },
                                onPasteFromClipboardNagad = {
                                    val clip = clipboardManager.getText()?.text.orEmpty()
                                    if (clip.isNotBlank()) {
                                        val combined = listOf(uiState.nagadTargetText.trim(), clip.trim())
                                            .filter { it.isNotEmpty() }
                                            .joinToString("\n")
                                        onNagadTargetChange(combined)
                                    }
                                },
                                onClearTargets = onClearTargets,
                                modifier = mod,
                            )
                        }

                        if (isWideScreen) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                sourcePanel(Modifier.weight(1f))
                                pastePanel(Modifier.weight(1f))
                            }
                        } else {
                            sourcePanel(Modifier.fillMaxWidth())
                            pastePanel(Modifier.fillMaxWidth())
                        }
                    }
                }

                item {
                    MatchResultsSection(
                        matchResult = uiState.matchResult,
                        isWideScreen = isWideScreen,
                        onAssignProvider = onAssignProvider,
                        onCopyNumbers = { _, numbers ->
                            clipboardManager.setText(AnnotatedString(numbers.joinToString("\n")))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1180.dp),
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }

    if (uiState.showPdfPreview) {
        PdfPreviewDialog(
            previewBitmap = uiState.previewBitmap,
            bkashCount = uiState.matchResult.bkashMatches.size,
            nagadCount = uiState.matchResult.nagadMatches.size,
            totalCount = uiState.matchResult.totalMatchedCount,
            onDismiss = onDismissPdfPreview,
            onSaveClick = onSavePdfClick,
            onShareClick = onSharePdfClick,
        )
    }
}
