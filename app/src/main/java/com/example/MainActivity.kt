package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.LendenMatchScreen
import com.example.ui.MainViewModel
import com.example.ui.theme.LendenMatchTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LendenMatchTheme {
                val mainViewModel: MainViewModel = viewModel()
                val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()

                // Zero-permission Photo Picker for multiple images
                val imagePickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 50),
                ) { uris ->
                    if (uris.isNotEmpty()) {
                        mainViewModel.importFiles(uris)
                    }
                }

                // Zero-permission Storage Access Framework picker for PDFs and images
                val documentPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenMultipleDocuments(),
                ) { uris ->
                    if (uris.isNotEmpty()) {
                        mainViewModel.importFiles(uris)
                    }
                }

                // Zero-permission CreateDocument launcher for saving generated 1-page PDF
                val savePdfLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("application/pdf"),
                ) { destinationUri ->
                    destinationUri?.let { mainViewModel.savePdfToUri(it) }
                }

                LendenMatchScreen(
                    uiState = uiState,
                    onImportImagesClick = {
                        imagePickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onImportPdfFilesClick = {
                        documentPickerLauncher.launch(arrayOf("application/pdf", "image/*"))
                    },
                    onExtractedTextChange = mainViewModel::updateExtractedText,
                    onRemoveDoc = mainViewModel::removeImportedDoc,
                    onClearSource = mainViewModel::clearSourceTextOnly,
                    onPasteModeChange = mainViewModel::setPasteMode,
                    onUnifiedTargetChange = mainViewModel::updateUnifiedTargetText,
                    onBkashTargetChange = mainViewModel::updateBkashTargetText,
                    onNagadTargetChange = mainViewModel::updateNagadTargetText,
                    onAssignProvider = mainViewModel::assignProviderOverride,
                    onClearTargets = mainViewModel::clearTargetNumbersOnly,
                    onClearAll = mainViewModel::clearAll,
                    onGeneratePdfClick = mainViewModel::generateAndPreviewPdf,
                    onDismissPdfPreview = mainViewModel::dismissPdfPreview,
                    onSavePdfClick = {
                        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.ENGLISH).format(Date())
                        savePdfLauncher.launch("bKash_Nagad_Matched_$stamp.pdf")
                    },
                    onSharePdfClick = {
                        val pdfFile = uiState.previewPdfFile ?: return@LendenMatchScreen
                        val uri = FileProvider.getUriForFile(
                            this,
                            "$packageName.fileprovider",
                            pdfFile,
                        )
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/pdf"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        startActivity(Intent.createChooser(shareIntent, "পিডিএফ শেয়ার করুন"))
                    },
                    onClearMessages = mainViewModel::clearMessages,
                )
            }
        }
    }
}
