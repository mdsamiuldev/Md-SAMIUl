package com.example.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.matcher.TransactionMatcher
import com.example.model.MatchResult
import com.example.model.MatchedTransaction
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SinglePagePdfGenerator(private val context: Context) {

    companion object {
        // High-resolution A4 page (150 DPI) for razor-sharp text & borders
        private const val PAGE_WIDTH = 1240
        private const val PAGE_HEIGHT = 1754
        private const val MARGIN_X = 36f
        private const val HEADER_TOP = 32f
        private const val HEADER_HEIGHT = 112f
        private const val SUMMARY_TOP = 158f
        private const val SUMMARY_HEIGHT = 64f
        private const val CONTENT_TOP = 238f
        private const val FOOTER_Y = 1726f
        private const val CONTENT_BOTTOM = 1694f
    }

    private val banglaTypeface: Typeface by lazy {
        ResourcesCompat.getFont(context, R.font.hind_siliguri) ?: Typeface.DEFAULT
    }

    private val monoTypeface: Typeface by lazy {
        ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE
    }

    suspend fun generateToCacheFile(matchResult: MatchResult): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val file = File(dir, "lenden_matched_1page.pdf")
        generatePdf(matchResult, file)
        file
    }

    suspend fun generatePdf(matchResult: MatchResult, outputFile: File) = withContext(Dispatchers.IO) {
        val document = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = document.startPage(pageInfo)
            drawSinglePage(page.canvas, matchResult)
            document.finishPage(page)

            FileOutputStream(outputFile).use { fos ->
                document.writeTo(fos)
            }
        } finally {
            document.close()
        }
    }

    suspend fun renderPreviewBitmap(pdfFile: File): Bitmap? = withContext(Dispatchers.IO) {
        if (!pdfFile.exists()) return@withContext null
        ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                if (renderer.pageCount <= 0) return@withContext null
                renderer.openPage(0).use { page ->
                    val bitmap = Bitmap.createBitmap(PAGE_WIDTH, PAGE_HEIGHT, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bitmap)
                    canvas.drawColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmap
                }
            }
        }
    }

    private fun drawSinglePage(canvas: Canvas, result: MatchResult) {
        canvas.drawColor(Color.WHITE)

        drawHeaderBanner(canvas, result)
        drawSummaryBar(canvas, result)

        val hasBkash = result.bkashMatches.isNotEmpty()
        val hasNagad = result.nagadMatches.isNotEmpty()
        val hasUnknown = result.unknownMatches.isNotEmpty()

        val unknownReserveHeight = if (hasUnknown) {
            min(220f, 96f + result.unknownMatches.size * 26f)
        } else {
            0f
        }
        val mainBottom = CONTENT_BOTTOM - if (hasUnknown) (unknownReserveHeight + 14f) else 0f
        val mainRect = RectF(MARGIN_X, CONTENT_TOP, PAGE_WIDTH - MARGIN_X, mainBottom)

        when {
            hasBkash && hasNagad -> {
                val gap = 20f
                val halfWidth = (mainRect.width() - gap) / 2f
                val leftRect = RectF(mainRect.left, mainRect.top, mainRect.left + halfWidth, mainRect.bottom)
                val rightRect = RectF(leftRect.right + gap, mainRect.top, mainRect.right, mainRect.bottom)

                drawProviderSection(
                    canvas = canvas,
                    bounds = leftRect,
                    title = "বিকাশ লেনদেন (bKash)",
                    accentColor = Color.parseColor("#E2136E"),
                    softBgColor = Color.parseColor("#FDF2F7"),
                    borderColor = Color.parseColor("#F5B8D2"),
                    items = result.bkashMatches,
                    totalTransaction = result.bkashTotalTransaction,
                    totalCommission = result.bkashTotalCommission,
                )
                drawProviderSection(
                    canvas = canvas,
                    bounds = rightRect,
                    title = "নগদ লেনদেন (Nagad)",
                    accentColor = Color.parseColor("#EA4C14"),
                    softBgColor = Color.parseColor("#FFF5F0"),
                    borderColor = Color.parseColor("#FBC4AD"),
                    items = result.nagadMatches,
                    totalTransaction = result.nagadTotalTransaction,
                    totalCommission = result.nagadTotalCommission,
                )
            }
            hasBkash -> {
                drawProviderSection(
                    canvas = canvas,
                    bounds = mainRect,
                    title = "বিকাশ লেনদেন (bKash)",
                    accentColor = Color.parseColor("#E2136E"),
                    softBgColor = Color.parseColor("#FDF2F7"),
                    borderColor = Color.parseColor("#F5B8D2"),
                    items = result.bkashMatches,
                    totalTransaction = result.bkashTotalTransaction,
                    totalCommission = result.bkashTotalCommission,
                )
            }
            hasNagad -> {
                drawProviderSection(
                    canvas = canvas,
                    bounds = mainRect,
                    title = "নগদ লেনদেন (Nagad)",
                    accentColor = Color.parseColor("#EA4C14"),
                    softBgColor = Color.parseColor("#FFF5F0"),
                    borderColor = Color.parseColor("#FBC4AD"),
                    items = result.nagadMatches,
                    totalTransaction = result.nagadTotalTransaction,
                    totalCommission = result.nagadTotalCommission,
                )
            }
            else -> if (!hasUnknown) {
                drawEmptyPlaceholder(canvas, mainRect)
            }
        }

        if (hasUnknown) {
            val unknownTop = if (!hasBkash && !hasNagad) CONTENT_TOP else (mainBottom + 14f)
            val unknownRect = RectF(MARGIN_X, unknownTop, PAGE_WIDTH - MARGIN_X, CONTENT_BOTTOM)
            drawProviderSection(
                canvas = canvas,
                bounds = unknownRect,
                title = "অনির্ধারিত ম্যাচ (অন্যান্য)",
                accentColor = Color.parseColor("#0B4F4A"),
                softBgColor = Color.parseColor("#F0FAF8"),
                borderColor = Color.parseColor("#A7E0D9"),
                items = result.unknownMatches,
                totalTransaction = result.unknownMatches.sumOf { it.transactionValue },
                totalCommission = result.unknownMatches.sumOf { it.commissionValue },
            )
        }

        drawFooter(canvas)
    }

    private fun drawHeaderBanner(canvas: Canvas, result: MatchResult) {
        val headerRect = RectF(MARGIN_X, HEADER_TOP, PAGE_WIDTH - MARGIN_X, HEADER_TOP + HEADER_HEIGHT)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B4F4A")
        }
        canvas.drawRoundRect(headerRect, 16f, 16f, bgPaint)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 30f
            typeface = Typeface.create(banglaTypeface, Typeface.BOLD)
        }
        canvas.drawText(
            "বিকাশ ও নগদ ম্যাচড লেনদেন ও কমিশন রিপোর্ট",
            headerRect.left + 26f,
            headerRect.top + 48f,
            titlePaint,
        )

        val timestamp = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH).format(Date())
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CCFBF1")
            textSize = 17.5f
            typeface = banglaTypeface
        }
        canvas.drawText(
            "সময়: $timestamp   |   টার্গেট: ${result.totalTargetNumbersCount} টি   |   ম্যাচ: ${result.totalMatchedCount} টি",
            headerRect.left + 26f,
            headerRect.top + 84f,
            subPaint,
        )

        val badgeRect = RectF(headerRect.right - 196f, headerRect.top + 30f, headerRect.right - 22f, headerRect.bottom - 30f)
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#14746C")
        }
        canvas.drawRoundRect(badgeRect, 12f, 12f, badgePaint)
        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(banglaTypeface, Typeface.BOLD)
        }
        canvas.drawText("১ পৃষ্ঠা • Auto-Fit", badgeRect.centerX(), badgeRect.centerY() + 6f, badgeTextPaint)
    }

    private fun drawSummaryBar(canvas: Canvas, result: MatchResult) {
        val totalWidth = PAGE_WIDTH - MARGIN_X * 2
        val gap = 14f
        val pillWidth = (totalWidth - gap * 2) / 3f

        val bkashSub = if (result.bkashTotalTransaction > 0 || result.bkashTotalCommission > 0) {
            "লেন: ${TransactionMatcher.formatMoney(result.bkashTotalTransaction)} | কম: ${TransactionMatcher.formatMoney(result.bkashTotalCommission)}"
        } else {
            "মোট ম্যাচ: ${result.bkashMatches.size} টি"
        }
        val nagadSub = if (result.nagadTotalTransaction > 0 || result.nagadTotalCommission > 0) {
            "লেন: ${TransactionMatcher.formatMoney(result.nagadTotalTransaction)} | কম: ${TransactionMatcher.formatMoney(result.nagadTotalCommission)}"
        } else {
            "মোট ম্যাচ: ${result.nagadMatches.size} টি"
        }
        val grandSub = if (result.grandTotalTransaction > 0 || result.grandTotalCommission > 0) {
            "লেন: ${TransactionMatcher.formatMoney(result.grandTotalTransaction)} | কম: ${TransactionMatcher.formatMoney(result.grandTotalCommission)}"
        } else {
            "অমিল: ${result.unmatchedNumbers.size} টি"
        }

        drawSummaryPill(
            canvas = canvas,
            rect = RectF(MARGIN_X, SUMMARY_TOP, MARGIN_X + pillWidth, SUMMARY_TOP + SUMMARY_HEIGHT),
            title = "বিকাশ: ${result.bkashMatches.size} টি",
            subtitle = bkashSub,
            bgColor = Color.parseColor("#FDE8F1"),
            borderColor = Color.parseColor("#F7B8D4"),
            textColor = Color.parseColor("#B80D58"),
        )
        drawSummaryPill(
            canvas = canvas,
            rect = RectF(MARGIN_X + pillWidth + gap, SUMMARY_TOP, MARGIN_X + pillWidth * 2 + gap, SUMMARY_TOP + SUMMARY_HEIGHT),
            title = "নগদ: ${result.nagadMatches.size} টি",
            subtitle = nagadSub,
            bgColor = Color.parseColor("#FFF0E8"),
            borderColor = Color.parseColor("#FBC5AE"),
            textColor = Color.parseColor("#C23A0B"),
        )
        drawSummaryPill(
            canvas = canvas,
            rect = RectF(MARGIN_X + (pillWidth + gap) * 2, SUMMARY_TOP, PAGE_WIDTH - MARGIN_X, SUMMARY_TOP + SUMMARY_HEIGHT),
            title = "সর্বমোট ম্যাচ: ${result.totalMatchedCount} টি",
            subtitle = grandSub,
            bgColor = Color.parseColor("#EBF5F4"),
            borderColor = Color.parseColor("#A7E0D9"),
            textColor = Color.parseColor("#0B4F4A"),
        )
    }

    private fun drawSummaryPill(
        canvas: Canvas,
        rect: RectF,
        title: String,
        subtitle: String,
        bgColor: Int,
        borderColor: Int,
        textColor: Int,
    ) {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(rect, 12f, 12f, fillPaint)
        canvas.drawRoundRect(rect, 12f, 12f, strokePaint)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = 18.5f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(banglaTypeface, Typeface.BOLD)
        }
        canvas.drawText(title, rect.centerX(), rect.top + 26f, titlePaint)

        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 14f
            textAlign = Paint.Align.CENTER
            typeface = banglaTypeface
        }
        val ellipsizedSub = TextUtils.ellipsize(
            subtitle,
            subPaint,
            rect.width() - 16f,
            TextUtils.TruncateAt.END,
        ).toString()
        canvas.drawText(ellipsizedSub, rect.centerX(), rect.top + 50f, subPaint)
    }

    private fun drawProviderSection(
        canvas: Canvas,
        bounds: RectF,
        title: String,
        accentColor: Int,
        softBgColor: Int,
        borderColor: Int,
        items: List<MatchedTransaction>,
        totalTransaction: Double,
        totalCommission: Double,
    ) {
        // Outer Card
        val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawRoundRect(bounds, 14f, 14f, cardFill)
        canvas.drawRoundRect(bounds, 14f, 14f, cardStroke)

        // Section Header Bar
        val headerHeight = 44f
        val headerRect = RectF(bounds.left, bounds.top, bounds.right, bounds.top + headerHeight)
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        canvas.save()
        canvas.clipRect(bounds.left, bounds.top, bounds.right, bounds.top + headerHeight + 14f)
        canvas.drawRoundRect(
            RectF(bounds.left, bounds.top, bounds.right, bounds.top + headerHeight + 14f),
            14f,
            14f,
            headerPaint,
        )
        canvas.restore()

        val headerTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(banglaTypeface, Typeface.BOLD)
        }
        canvas.drawText(title, headerRect.left + 16f, headerRect.centerY() + 7f, headerTitlePaint)

        val countPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18.5f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(banglaTypeface, Typeface.BOLD)
        }
        canvas.drawText("${items.size} টি", headerRect.right - 16f, headerRect.centerY() + 7f, countPaint)

        if (items.isEmpty()) return

        // Reserve column-header bar + totals footer bar
        val colHeaderHeight = 30f
        val totalFooterHeight = 36f
        val bodyPadX = 10f
        val bodyRect = RectF(
            bounds.left + bodyPadX,
            headerRect.bottom + colHeaderHeight + 4f,
            bounds.right - bodyPadX,
            bounds.bottom - totalFooterHeight - 4f,
        )

        val availableWidth = bodyRect.width()
        val availableHeight = bodyRect.height().coerceAtLeast(30f)

        // Choose sub-columns ensuring 3-column table (নাম্বার | লেনদেন | কমিশন) stays legible
        val maxColsByWidth = when {
            availableWidth >= 900f -> 3
            availableWidth >= 500f -> 2
            else -> 1
        }

        var subCols = 1
        while (subCols < maxColsByWidth) {
            val rowsNeeded = ceil(items.size / subCols.toFloat()).toInt().coerceAtLeast(1)
            val candidateRowHeight = availableHeight / rowsNeeded
            val minReadableRowHeight = if (subCols == 1) 22f else 15f
            if (candidateRowHeight >= minReadableRowHeight) break
            subCols++
        }

        val rowsNeeded = ceil(items.size / subCols.toFloat()).toInt().coerceAtLeast(1)
        val rowHeight = min(38f, availableHeight / rowsNeeded)
        val colGap = if (subCols > 1) 12f else 0f
        val colWidth = (availableWidth - colGap * (subCols - 1)) / subCols

        // Draw Column Header Bar (নাম্বার | লেনদেন | কমিশন) for each sub-column
        val colHeaderBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softBgColor }
        canvas.drawRect(bounds.left + 2f, headerRect.bottom, bounds.right - 2f, headerRect.bottom + colHeaderHeight, colHeaderBg)
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            strokeWidth = 1.2f
        }
        canvas.drawLine(bounds.left, headerRect.bottom + colHeaderHeight, bounds.right, headerRect.bottom + colHeaderHeight, linePaint)

        val colLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = if (subCols == 1) 15f else 12f
            typeface = Typeface.create(banglaTypeface, Typeface.BOLD)
        }
        val colLabelRightPaint = TextPaint(colLabelPaint).apply {
            textAlign = Paint.Align.RIGHT
        }

        for (c in 0 until subCols) {
            val colLeft = bodyRect.left + c * (colWidth + colGap)
            val colRight = colLeft + colWidth
            val labelY = headerRect.bottom + colHeaderHeight * 0.7f
            val phoneColRight = colLeft + colWidth * 0.50f
            val txnColRight = colLeft + colWidth * 0.77f

            canvas.drawText("নাম্বার", colLeft + 6f, labelY, colLabelPaint)
            canvas.drawText("লেনদেন", txnColRight, labelY, colLabelRightPaint)
            canvas.drawText("কমিশন", colRight - 6f, labelY, colLabelRightPaint)

            if (c > 0) {
                val sepX = colLeft - colGap / 2f
                canvas.drawLine(sepX, headerRect.bottom, sepX, bounds.bottom - totalFooterHeight, linePaint)
            }
            // subtle guide unused variable avoidance
            if (phoneColRight < colLeft) break
        }

        val numberFontSize = (rowHeight * 0.44f).coerceIn(7.5f, 16.5f)
        val amountFontSize = (rowHeight * 0.41f).coerceIn(7f, 15f)
        val serialFontSize = (rowHeight * 0.36f).coerceIn(6.5f, 13f)

        val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softBgColor }
        val indexPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = serialFontSize
            typeface = monoTypeface
        }
        val phonePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = numberFontSize
            typeface = Typeface.create(monoTypeface, Typeface.BOLD)
        }
        val txnPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = amountFontSize
            textAlign = Paint.Align.RIGHT
            typeface = monoTypeface
        }
        val commPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = amountFontSize
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(monoTypeface, Typeface.BOLD)
        }

        items.forEachIndexed { idx, item ->
            val colIdx = idx / rowsNeeded
            val rowIdx = idx % rowsNeeded
            if (colIdx >= subCols) return@forEachIndexed

            val cellLeft = bodyRect.left + colIdx * (colWidth + colGap)
            val cellTop = bodyRect.top + rowIdx * rowHeight
            val cellRight = cellLeft + colWidth
            val cellRect = RectF(cellLeft, cellTop, cellRight, cellTop + rowHeight)

            if (rowIdx % 2 == 1) {
                canvas.drawRoundRect(cellRect, 4f, 4f, stripePaint)
            }

            val textY = cellRect.centerY() + (numberFontSize * 0.34f)
            val phoneColRight = cellLeft + colWidth * 0.50f
            val txnColRight = cellLeft + colWidth * 0.77f

            val serialStr = String.format(Locale.ENGLISH, "%02d.", idx + 1)
            val serialWidth = indexPaint.measureText("$serialStr ")
            canvas.drawText(serialStr, cellLeft + 4f, textY, indexPaint)

            val phoneStr = if (item.matchCountInSource > 1) "${item.phoneNumber}×${item.matchCountInSource}" else item.phoneNumber
            val maxPhoneW = max(28f, phoneColRight - (cellLeft + 4f + serialWidth) - 4f)
            val ellipsizedPhone = TextUtils.ellipsize(phoneStr, phonePaint, maxPhoneW, TextUtils.TruncateAt.END).toString()
            canvas.drawText(ellipsizedPhone, cellLeft + 4f + serialWidth, textY, phonePaint)

            val txnStr = if (item.transactionValue > 0) TransactionMatcher.formatMoney(item.transactionValue, includeCurrencySymbol = false) else "—"
            val maxTxnW = max(20f, txnColRight - phoneColRight - 4f)
            val ellipsizedTxn = TextUtils.ellipsize(txnStr, txnPaint, maxTxnW, TextUtils.TruncateAt.END).toString()
            canvas.drawText(ellipsizedTxn, txnColRight, textY, txnPaint)

            val commStr = if (item.commissionValue > 0) TransactionMatcher.formatMoney(item.commissionValue, includeCurrencySymbol = false) else "—"
            val maxCommW = max(20f, cellRight - 6f - txnColRight - 4f)
            val ellipsizedComm = TextUtils.ellipsize(commStr, commPaint, maxCommW, TextUtils.TruncateAt.END).toString()
            canvas.drawText(ellipsizedComm, cellRight - 6f, textY, commPaint)
        }

        // Totals Footer Bar inside Provider Card
        val footerTop = bounds.bottom - totalFooterHeight
        val footerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softBgColor }
        canvas.save()
        canvas.clipRect(bounds.left + 2f, footerTop, bounds.right - 2f, bounds.bottom - 2f)
        canvas.drawRoundRect(
            RectF(bounds.left + 2f, footerTop - 14f, bounds.right - 2f, bounds.bottom - 2f),
            12f,
            12f,
            footerFill,
        )
        canvas.restore()
        canvas.drawLine(bounds.left, footerTop, bounds.right, footerTop, linePaint)

        val footerLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 15.5f
            typeface = Typeface.create(banglaTypeface, Typeface.BOLD)
        }
        val footerRightPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 15.5f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(banglaTypeface, Typeface.BOLD)
        }

        val footerTextY = footerTop + totalFooterHeight * 0.67f
        canvas.drawText("মোট (${items.size} টি)", bounds.left + 16f, footerTextY, footerLabelPaint)

        val totalSummary = buildString {
            append("লেনদেন: ")
            append(if (totalTransaction > 0) TransactionMatcher.formatMoney(totalTransaction) else "—")
            append("   |   কমিশন: ")
            append(if (totalCommission > 0) TransactionMatcher.formatMoney(totalCommission) else "—")
        }
        val maxTotalW = bounds.width() - 140f
        val ellipsizedTotal = TextUtils.ellipsize(totalSummary, footerRightPaint, maxTotalW, TextUtils.TruncateAt.END).toString()
        canvas.drawText(ellipsizedTotal, bounds.right - 16f, footerTextY, footerRightPaint)
    }

    private fun drawEmptyPlaceholder(canvas: Canvas, rect: RectF) {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 24f
            textAlign = Paint.Align.CENTER
            typeface = banglaTypeface
        }
        canvas.drawText("কোনো ম্যাচড নাম্বার পাওয়া যায়নি", rect.centerX(), rect.centerY(), paint)
    }

    private fun drawFooter(canvas: Canvas) {
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1.5f
        }
        canvas.drawLine(MARGIN_X, FOOTER_Y - 22f, PAGE_WIDTH - MARGIN_X, FOOTER_Y - 22f, linePaint)

        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 16f
            typeface = banglaTypeface
        }
        canvas.drawText("লেনদেন ম্যাচ (bKash ও Nagad • লেনদেন ও কমিশন রিপোর্ট)", MARGIN_X, FOOTER_Y, footerPaint)

        val pagePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B4F4A")
            textSize = 16f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(banglaTypeface, Typeface.BOLD)
        }
        canvas.drawText("পৃষ্ঠা ১ / ১", PAGE_WIDTH - MARGIN_X, FOOTER_Y, pagePaint)
    }
}
