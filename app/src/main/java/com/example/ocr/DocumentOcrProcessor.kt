package com.example.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.example.model.ImportedDocument
import com.example.model.ScanProgress
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

class DocumentOcrProcessor(private val context: Context) {

    private val textRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun processUris(
        uris: List<Uri>,
        onProgress: (ScanProgress) -> Unit,
    ): List<ImportedDocument> = withContext(Dispatchers.IO) {
        val results = mutableListOf<ImportedDocument>()
        var lastError: Exception? = null

        uris.forEachIndexed { index, uri ->
            val fileName = queryDisplayName(uri) ?: "ফাইল ${index + 1}"
            val mimeType = context.contentResolver.getType(uri).orEmpty().lowercase()
            val isPdf = mimeType.contains("pdf") || fileName.lowercase().endsWith(".pdf")

            try {
                if (isPdf) {
                    val (pageCount, text) = extractTextFromPdf(
                        uri = uri,
                        onPageProgress = { page, totalPages ->
                            onProgress(
                                ScanProgress(
                                    currentFileIndex = index + 1,
                                    totalFiles = uris.size,
                                    currentFileName = fileName,
                                    currentPage = page,
                                    totalPages = totalPages,
                                )
                            )
                        }
                    )
                    results += ImportedDocument(
                        id = UUID.randomUUID().toString(),
                        displayName = fileName,
                        isPdf = true,
                        pageCount = pageCount,
                        extractedText = text,
                    )
                } else {
                    onProgress(
                        ScanProgress(
                            currentFileIndex = index + 1,
                            totalFiles = uris.size,
                            currentFileName = fileName,
                            currentPage = 1,
                            totalPages = 1,
                        )
                    )
                    val text = extractTextFromImage(uri)
                    results += ImportedDocument(
                        id = UUID.randomUUID().toString(),
                        displayName = fileName,
                        isPdf = false,
                        pageCount = 1,
                        extractedText = text,
                    )
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
            }
        }

        if (results.isEmpty() && lastError != null) {
            throw lastError!!
        }
        results
    }

    private suspend fun extractTextFromImage(uri: Uri): String {
        val bitmap = decodeScaledBitmap(uri) ?: return ""
        return try {
            val visionText = recognizeBitmap(bitmap)
            reconstructTableRows(visionText)
        } finally {
            bitmap.recycle()
        }
    }

    private suspend fun extractTextFromPdf(
        uri: Uri,
        onPageProgress: (page: Int, totalPages: Int) -> Unit,
    ): Pair<Int, String> {
        val descriptor = context.contentResolver.openFileDescriptor(uri, "r")
            ?: throw IllegalStateException("পিডিএফ ফাইল খোলা যায়নি।")

        descriptor.use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val totalPages = renderer.pageCount
                if (totalPages <= 0) return 0 to ""
                val allPagesText = StringBuilder()

                for (pageIndex in 0 until totalPages) {
                    onPageProgress(pageIndex + 1, totalPages)
                    renderer.openPage(pageIndex).use { page ->
                        val scale = computePdfScale(page.width, page.height)
                        val width = (page.width * scale).toInt().coerceAtLeast(1)
                        val height = (page.height * scale).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        try {
                            // Always paint white background so transparent PDFs remain readable
                            val canvas = Canvas(bitmap)
                            canvas.drawColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                            val visionText = recognizeBitmap(bitmap)
                            val pageRows = reconstructTableRows(visionText)
                            if (pageRows.isNotBlank()) {
                                if (totalPages > 1) {
                                    allPagesText.appendLine("--- পৃষ্ঠা ${pageIndex + 1} ---")
                                }
                                allPagesText.appendLine(pageRows)
                            }
                        } finally {
                            bitmap.recycle()
                        }
                    }
                }
                return totalPages to allPagesText.toString().trim()
            }
        }
    }

    private fun computePdfScale(pageWidth: Int, pageHeight: Int): Float {
        val maxDim = max(pageWidth, pageHeight).coerceAtLeast(1)
        val targetMax = 2400f
        return (targetMax / maxDim).coerceIn(1.5f, 3.2f)
    }

    private fun decodeScaledBitmap(uri: Uri): Bitmap? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val maxSide = max(info.size.width, info.size.height)
                if (maxSide > 2400) {
                    val ratio = 2400f / maxSide
                    decoder.setTargetSize(
                        (info.size.width * ratio).toInt().coerceAtLeast(1),
                        (info.size.height * ratio).toInt().coerceAtLeast(1),
                    )
                }
            }
        } else {
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }
            val maxSide = max(boundsOptions.outWidth, boundsOptions.outHeight)
            var sampleSize = 1
            while (maxSide / sampleSize > 2400) {
                sampleSize *= 2
            }
            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            }
        }
    }

    private suspend fun recognizeBitmap(bitmap: Bitmap): Text {
        val inputImage = InputImage.fromBitmap(bitmap, 0)
        return textRecognizer.process(inputImage).awaitResult()
    }

    /**
     * Groups ML Kit OCR lines by vertical Y-center so multi-column statement charts
     * keep each transaction row together on a single line.
     */
    private fun reconstructTableRows(visionText: Text): String {
        val boxes = visionText.textBlocks
            .flatMap { it.lines }
            .mapNotNull { line ->
                val rect = line.boundingBox ?: return@mapNotNull null
                val content = line.text.trim()
                if (content.isEmpty()) return@mapNotNull null
                PositionedLine(
                    text = content,
                    left = rect.left,
                    top = rect.top,
                    bottom = rect.bottom,
                    centerY = (rect.top + rect.bottom) / 2f,
                    height = max(1, rect.height()),
                )
            }

        if (boxes.isEmpty()) return visionText.text.trim()

        val sorted = boxes.sortedWith(compareBy<PositionedLine> { it.centerY }.thenBy { it.left })
        val rows = mutableListOf<MutableList<PositionedLine>>()

        for (item in sorted) {
            val matchingRow = rows.lastOrNull()?.let { currentRow ->
                val rowCenterY = currentRow.map { it.centerY }.average().toFloat()
                val avgHeight = currentRow.map { it.height }.average().toFloat()
                val tolerance = max(12f, min(avgHeight, item.height.toFloat()) * 0.58f)
                if (abs(item.centerY - rowCenterY) <= tolerance) currentRow else null
            }
            if (matchingRow != null) {
                matchingRow.add(item)
            } else {
                rows.add(mutableListOf(item))
            }
        }

        return rows.joinToString("\n") { row ->
            row.sortedBy { it.left }.joinToString(" | ") { it.text }
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else {
                null
            }
        }
    }

    private data class PositionedLine(
        val text: String,
        val left: Int,
        val top: Int,
        val bottom: Int,
        val centerY: Float,
        val height: Int,
    )
}

private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { result ->
        if (continuation.isActive) {
            continuation.resume(result)
        }
    }
    addOnFailureListener { exception ->
        if (continuation.isActive) {
            continuation.resumeWithException(exception)
        }
    }
}
