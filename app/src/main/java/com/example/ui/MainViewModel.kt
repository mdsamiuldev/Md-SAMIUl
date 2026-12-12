package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.matcher.TransactionMatcher
import com.example.model.ImportedDocument
import com.example.model.MatchResult
import com.example.model.PasteInputMode
import com.example.model.ScanProgress
import com.example.model.WalletProvider
import com.example.ocr.DocumentOcrProcessor
import com.example.pdf.SinglePagePdfGenerator
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "MainViewModel"

data class MainUiState(
    val importedDocs: List<ImportedDocument> = emptyList(),
    val extractedText: String = "",
    val pasteMode: PasteInputMode = PasteInputMode.UNIFIED,
    val unifiedTargetText: String = "",
    val bkashTargetText: String = "",
    val nagadTargetText: String = "",
    val manualOverrides: Map<String, WalletProvider> = emptyMap(),
    val matchResult: MatchResult = MatchResult(),
    val isScanning: Boolean = false,
    val scanProgress: ScanProgress? = null,
    val isGeneratingPdf: Boolean = false,
    val previewPdfFile: File? = null,
    val previewBitmap: Bitmap? = null,
    val showPdfPreview: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val ocrProcessor = DocumentOcrProcessor(application.applicationContext)
    private val pdfGenerator = SinglePagePdfGenerator(application.applicationContext)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    fun importFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isScanning = true,
                    scanProgress = null,
                    errorMessage = null,
                    statusMessage = null,
                )
            }
            try {
                val docs = ocrProcessor.processUris(uris) { progress ->
                    _uiState.update { it.copy(scanProgress = progress) }
                }

                val newTextChunk = docs.joinToString("\n\n") { doc ->
                    val header = if (docs.size > 1 || _uiState.value.importedDocs.isNotEmpty()) {
                        "=== ${doc.displayName} ==="
                    } else {
                        ""
                    }
                    if (header.isNotEmpty()) "$header\n${doc.extractedText}" else doc.extractedText
                }.trim()

                _uiState.update { state ->
                    val combinedDocs = state.importedDocs + docs
                    val combinedText = listOf(state.extractedText.trim(), newTextChunk)
                        .filter { it.isNotEmpty() }
                        .joinToString("\n\n")
                    val message = if (newTextChunk.isBlank()) {
                        "ফাইল স্ক্যান হয়েছে, তবে কোনো স্পষ্ট টেক্সট পাওয়া যায়নি।"
                    } else {
                        "${docs.size}টি ফাইল সফলভাবে টেক্সটে রূপান্তর হয়েছে।"
                    }
                    state.copy(
                        importedDocs = combinedDocs,
                        extractedText = combinedText,
                        isScanning = false,
                        scanProgress = null,
                        statusMessage = message,
                    )
                }
                recomputeMatches()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to scan documents", e)
                _uiState.update {
                    it.copy(
                        isScanning = false,
                        scanProgress = null,
                        errorMessage = "ফাইল পড়তে সমস্যা হয়েছে: ${e.localizedMessage ?: "অজানা ত্রুটি"}",
                    )
                }
            }
        }
    }

    fun updateExtractedText(text: String) {
        _uiState.update { it.copy(extractedText = text, errorMessage = null) }
        recomputeMatches()
    }

    fun setPasteMode(mode: PasteInputMode) {
        _uiState.update { it.copy(pasteMode = mode) }
        recomputeMatches()
    }

    fun updateUnifiedTargetText(text: String) {
        _uiState.update { it.copy(unifiedTargetText = text, errorMessage = null) }
        recomputeMatches()
    }

    fun updateBkashTargetText(text: String) {
        _uiState.update { it.copy(bkashTargetText = text, errorMessage = null) }
        recomputeMatches()
    }

    fun updateNagadTargetText(text: String) {
        _uiState.update { it.copy(nagadTargetText = text, errorMessage = null) }
        recomputeMatches()
    }

    fun assignProviderOverride(phoneNumber: String, provider: WalletProvider) {
        _uiState.update { state ->
            val updatedOverrides = state.manualOverrides.toMutableMap().apply {
                put(phoneNumber, provider)
            }
            state.copy(manualOverrides = updatedOverrides)
        }
        recomputeMatches()
    }

    fun removeImportedDoc(docId: String) {
        _uiState.update { state ->
            val remaining = state.importedDocs.filterNot { it.id == docId }
            val rebuiltText = if (remaining.isEmpty()) {
                ""
            } else {
                remaining.joinToString("\n\n") { doc ->
                    if (remaining.size > 1) "=== ${doc.displayName} ===\n${doc.extractedText}" else doc.extractedText
                }
            }
            state.copy(
                importedDocs = remaining,
                extractedText = rebuiltText,
            )
        }
        recomputeMatches()
    }

    fun clearSourceTextOnly() {
        _uiState.update { it.copy(importedDocs = emptyList(), extractedText = "") }
        recomputeMatches()
    }

    fun clearTargetNumbersOnly() {
        _uiState.update {
            it.copy(
                unifiedTargetText = "",
                bkashTargetText = "",
                nagadTargetText = "",
                manualOverrides = emptyMap(),
            )
        }
        recomputeMatches()
    }

    fun clearAll() {
        _uiState.value.previewBitmap?.recycle()
        _uiState.value = MainUiState()
    }

    fun clearMessages() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    fun generateAndPreviewPdf() {
        val currentMatch = _uiState.value.matchResult
        if (currentMatch.totalMatchedCount == 0) {
            _uiState.update { it.copy(errorMessage = "পিডিএফ তৈরি করার জন্য অন্তত ১টি ম্যাচড নাম্বার প্রয়োজন।") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isGeneratingPdf = true, errorMessage = null) }
            try {
                val pdfFile = pdfGenerator.generateToCacheFile(currentMatch)
                val bitmap = pdfGenerator.renderPreviewBitmap(pdfFile)
                _uiState.update { state ->
                    state.previewBitmap?.recycle()
                    state.copy(
                        isGeneratingPdf = false,
                        previewPdfFile = pdfFile,
                        previewBitmap = bitmap,
                        showPdfPreview = true,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to generate PDF", e)
                _uiState.update {
                    it.copy(
                        isGeneratingPdf = false,
                        errorMessage = "পিডিএফ তৈরি করতে সমস্যা হয়েছে: ${e.localizedMessage ?: "ত্রুটি"}",
                    )
                }
            }
        }
    }

    fun dismissPdfPreview() {
        _uiState.update { it.copy(showPdfPreview = false) }
    }

    fun savePdfToUri(destinationUri: Uri) {
        val sourceFile = _uiState.value.previewPdfFile
        viewModelScope.launch {
            try {
                val fileToCopy = sourceFile ?: pdfGenerator.generateToCacheFile(_uiState.value.matchResult)
                withContext(Dispatchers.IO) {
                    val resolver = getApplication<Application>().contentResolver
                    resolver.openOutputStream(destinationUri)?.use { out ->
                        fileToCopy.inputStream().use { input ->
                            input.copyTo(out)
                        }
                    } ?: throw IllegalStateException("ফাইল সেভ করার স্ট্রিম পাওয়া যায়নি।")
                }
                _uiState.update {
                    it.copy(statusMessage = "১ পৃষ্ঠার পিডিএফ সফলভাবে সেভ হয়েছে!")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save PDF", e)
                _uiState.update {
                    it.copy(errorMessage = "পিডিএফ সেভ করা যায়নি: ${e.localizedMessage ?: "ত্রুটি"}")
                }
            }
        }
    }

    private fun recomputeMatches() {
        val state = _uiState.value
        val result = TransactionMatcher.matchTransactions(
            sourceText = state.extractedText,
            pasteMode = state.pasteMode,
            unifiedTargetText = state.unifiedTargetText,
            bkashTargetText = state.bkashTargetText,
            nagadTargetText = state.nagadTargetText,
            manualOverrides = state.manualOverrides,
        )
        _uiState.update { it.copy(matchResult = result) }
    }

    override fun onCleared() {
        super.onCleared()
        _uiState.value.previewBitmap?.recycle()
    }
}
