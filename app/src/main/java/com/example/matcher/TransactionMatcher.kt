package com.example.matcher

import com.example.model.MatchResult
import com.example.model.MatchedTransaction
import com.example.model.PasteInputMode
import com.example.model.UnmatchedNumber
import com.example.model.WalletProvider
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object TransactionMatcher {

    private val phoneRegex = Regex(
        pattern = """(?<!\d)(?:\+?88[\s-]?)?(01[3-9](?:[\s-]?\d){8})(?!\d)"""
    )
    private val labeledCommissionRegex = Regex(
        pattern = """(?:comm(?:ission)?|কমিশন|com\.?|incentive|earning)[\s:#=-]*(?:৳|tk\.?|bdt|taka)?\s*([0-9][0-9,]*(?:\.\d{1,2})?)""",
        option = RegexOption.IGNORE_CASE,
    )
    private val labeledTransactionRegex = Regex(
        pattern = """(?:amount|amt|txn(?:\s*amt)?|transaction|lenden|লেনদেন|টাকা|cash\s*in|cash\s*out|send\s*money|total)[\s:#=-]*(?:৳|tk\.?|bdt|taka)?\s*([0-9][0-9,]*(?:\.\d{1,2})?)""",
        option = RegexOption.IGNORE_CASE,
    )
    private val dateTimeStripRegex = Regex(
        pattern = """\b\d{1,4}[/-]\d{1,2}[/-]\d{1,4}\b|\b\d{1,2}:\d{2}(?::\d{2})?\s*(?:am|pm)?\b""",
        option = RegexOption.IGNORE_CASE,
    )
    private val leadingSerialRegex = Regex("""^\s*\d{1,3}\s*(?:\||\.|\))\s*|^\s*\d{1,3}\s+(?=(?:[a-zA-Z\u0980-\u09FF]|01[3-9]))""")
    private val numericMoneyRegex = Regex(
        pattern = """(?:৳|tk\.?|bdt|taka)?\s*([0-9][0-9,]*(?:\.\d{1,2})?)(?!\s*%)""",
        option = RegexOption.IGNORE_CASE,
    )
    private val percentRegex = Regex("""\b\d+(?:\.\d+)?\s*%""")
    private val labeledTrxRegex = Regex(
        pattern = """(?:trxid|txnid|trx\s*id|txn\s*id|trx|txn|ref)[\s:#-]*([A-Z0-9]{6,14})""",
        option = RegexOption.IGNORE_CASE,
    )
    private val tokenTrxRegex = Regex(
        pattern = """\b(?=[A-Z0-9]*[A-Z])(?=[A-Z0-9]*\d)[A-Z0-9]{8,12}\b"""
    )

    private val bkashKeywords = listOf("bkash", "b-kash", "bksh", "বিকাশ", "bka")
    private val nagadKeywords = listOf("nagad", "nagod", "ngd", "নগদ")

    data class TargetEntry(
        val phoneNumber: String,
        val providerHint: WalletProvider,
        val note: String?,
    )

    private data class SourceOccurrence(
        val phoneNumber: String,
        val rawLine: String,
        val lineProvider: WalletProvider,
        val sectionProvider: WalletProvider,
        val transactionAmount: Double?,
        val commissionAmount: Double?,
        val trxId: String?,
    )

    fun normalizeDigits(input: String): String {
        if (input.isEmpty()) return input
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '০' -> sb.append('0')
                '১' -> sb.append('1')
                '২' -> sb.append('2')
                '৩' -> sb.append('3')
                '৪' -> sb.append('4')
                '৫' -> sb.append('5')
                '৬' -> sb.append('6')
                '৭' -> sb.append('7')
                '৮' -> sb.append('8')
                '৯' -> sb.append('9')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatMoney(value: Double, includeCurrencySymbol: Boolean = true): String {
        val symbols = DecimalFormatSymbols(Locale.ENGLISH)
        val hasDecimals = kotlin.math.abs(value - value.toLong()) > 0.004
        val pattern = if (hasDecimals) "#,##0.00" else "#,##0"
        val formatted = DecimalFormat(pattern, symbols).format(value)
        return if (includeCurrencySymbol) "৳$formatted" else formatted
    }

    fun extractPhoneNumbers(text: String): List<String> {
        val normalized = normalizeDigits(text)
        return phoneRegex.findAll(normalized)
            .map { match -> canonicalPhone(match.groupValues[1]) }
            .filter { it.length == 11 }
            .toList()
    }

    fun parseTargetNumbers(
        pasteMode: PasteInputMode,
        unifiedText: String,
        bkashText: String,
        nagadText: String,
    ): List<TargetEntry> {
        val orderedMap = LinkedHashMap<String, TargetEntry>()

        fun addFromText(rawText: String, defaultHint: WalletProvider) {
            val normalizedText = normalizeDigits(rawText)
            val lines = normalizedText.lines()
            for (rawLine in lines) {
                val line = rawLine.trim()
                if (line.isEmpty()) continue
                val lineHint = detectExplicitProvider(line)
                val resolvedHint = if (lineHint != WalletProvider.UNKNOWN) lineHint else defaultHint

                val matches = phoneRegex.findAll(line).toList()
                if (matches.isEmpty()) continue

                val noteText = if (matches.size == 1) {
                    val stripped = line.replace(matches[0].value, "")
                        .replace(Regex("(?i)\\b(bkash|b-kash|nagad|নগদ|বিকাশ)\\b"), "")
                        .replace(Regex("[|,:-]+"), " ")
                        .trim()
                    stripped.takeIf { it.isNotEmpty() && it.length <= 36 }
                } else {
                    null
                }

                for (match in matches) {
                    val phone = canonicalPhone(match.groupValues[1])
                    if (phone.length != 11) continue
                    val existing = orderedMap[phone]
                    if (existing == null) {
                        orderedMap[phone] = TargetEntry(
                            phoneNumber = phone,
                            providerHint = resolvedHint,
                            note = noteText,
                        )
                    } else if (existing.providerHint == WalletProvider.UNKNOWN && resolvedHint != WalletProvider.UNKNOWN) {
                        orderedMap[phone] = existing.copy(providerHint = resolvedHint)
                    }
                }
            }
        }

        when (pasteMode) {
            PasteInputMode.UNIFIED -> addFromText(unifiedText, WalletProvider.UNKNOWN)
            PasteInputMode.SEPARATE -> {
                addFromText(bkashText, WalletProvider.BKASH)
                addFromText(nagadText, WalletProvider.NAGAD)
            }
        }

        return orderedMap.values.toList()
    }

    fun matchTransactions(
        sourceText: String,
        pasteMode: PasteInputMode,
        unifiedTargetText: String,
        bkashTargetText: String,
        nagadTargetText: String,
        manualOverrides: Map<String, WalletProvider> = emptyMap(),
    ): MatchResult {
        val targets = parseTargetNumbers(
            pasteMode = pasteMode,
            unifiedText = unifiedTargetText,
            bkashText = bkashTargetText,
            nagadText = nagadTargetText,
        )

        val occurrencesByPhone = linkedMapOf<String, MutableList<SourceOccurrence>>()
        val normalizedSource = normalizeDigits(sourceText)
        val sourceLines = normalizedSource.lines()

        var currentSectionProvider = WalletProvider.UNKNOWN
        var linesSinceSectionHeader = 0

        for (rawLine in sourceLines) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            val phonesInLine = phoneRegex.findAll(line)
                .map { canonicalPhone(it.groupValues[1]) }
                .filter { it.length == 11 }
                .distinct()
                .toList()

            val explicitProvider = detectExplicitProvider(line)

            if (phonesInLine.isEmpty()) {
                if (explicitProvider != WalletProvider.UNKNOWN) {
                    currentSectionProvider = explicitProvider
                    linesSinceSectionHeader = 0
                } else {
                    linesSinceSectionHeader++
                    if (linesSinceSectionHeader > 25) {
                        currentSectionProvider = WalletProvider.UNKNOWN
                    }
                }
                continue
            }

            linesSinceSectionHeader = 0
            val (txnAmount, commAmount) = extractTransactionAndCommission(line, phonesInLine)
            val trxId = extractTrxId(line)

            for (phone in phonesInLine) {
                occurrencesByPhone
                    .getOrPut(phone) { mutableListOf() }
                    .add(
                        SourceOccurrence(
                            phoneNumber = phone,
                            rawLine = line,
                            lineProvider = explicitProvider,
                            sectionProvider = currentSectionProvider,
                            transactionAmount = txnAmount,
                            commissionAmount = commAmount,
                            trxId = trxId,
                        )
                    )
            }
        }

        val bkashList = mutableListOf<MatchedTransaction>()
        val nagadList = mutableListOf<MatchedTransaction>()
        val unknownList = mutableListOf<MatchedTransaction>()
        val unmatchedList = mutableListOf<UnmatchedNumber>()

        for (target in targets) {
            val hits = occurrencesByPhone[target.phoneNumber]
            if (hits.isNullOrEmpty()) {
                unmatchedList += UnmatchedNumber(
                    phoneNumber = target.phoneNumber,
                    providerHint = target.providerHint,
                    note = target.note,
                )
                continue
            }

            val resolvedProvider = manualOverrides[target.phoneNumber] ?: resolveProvider(
                hits = hits,
                targetHint = target.providerHint,
            )

            val txnValues = hits.mapNotNull { it.transactionAmount }
            val commValues = hits.mapNotNull { it.commissionAmount }

            val totalTxn = txnValues.sum()
            val totalComm = commValues.sum()

            val txnText = if (txnValues.isNotEmpty()) formatMoney(totalTxn, includeCurrencySymbol = true) else null
            val commText = if (commValues.isNotEmpty()) formatMoney(totalComm, includeCurrencySymbol = true) else null

            val combinedTrx = hits.mapNotNull { it.trxId }
                .distinct()
                .takeIf { it.isNotEmpty() }
                ?.joinToString(", ")

            val matchedItem = MatchedTransaction(
                id = target.phoneNumber,
                phoneNumber = target.phoneNumber,
                provider = resolvedProvider,
                transactionText = txnText,
                commissionText = commText,
                transactionValue = totalTxn,
                commissionValue = totalComm,
                trxId = combinedTrx,
                rawLines = hits.map { it.rawLine }.distinct(),
                matchCountInSource = hits.size,
                pastedNote = target.note,
            )

            when (resolvedProvider) {
                WalletProvider.BKASH -> bkashList += matchedItem
                WalletProvider.NAGAD -> nagadList += matchedItem
                WalletProvider.UNKNOWN -> unknownList += matchedItem
            }
        }

        return MatchResult(
            bkashMatches = bkashList,
            nagadMatches = nagadList,
            unknownMatches = unknownList,
            unmatchedNumbers = unmatchedList,
            totalExtractedNumbersCount = occurrencesByPhone.size,
            totalTargetNumbersCount = targets.size,
        )
    }

    private fun resolveProvider(
        hits: List<SourceOccurrence>,
        targetHint: WalletProvider,
    ): WalletProvider {
        val lineProviders = hits.map { it.lineProvider }.filter { it != WalletProvider.UNKNOWN }.distinct()
        if (lineProviders.size == 1) {
            return lineProviders.first()
        }
        if (targetHint != WalletProvider.UNKNOWN) {
            return targetHint
        }
        val sectionProviders = hits.map { it.sectionProvider }.filter { it != WalletProvider.UNKNOWN }.distinct()
        if (sectionProviders.size == 1) {
            return sectionProviders.first()
        }
        return WalletProvider.UNKNOWN
    }

    fun detectExplicitProvider(text: String): WalletProvider {
        val lower = text.lowercase(Locale.ROOT)
        val hasBkash = bkashKeywords.any { lower.contains(it) }
        val hasNagad = nagadKeywords.any { lower.contains(it) }
        return when {
            hasBkash && !hasNagad -> WalletProvider.BKASH
            hasNagad && !hasBkash -> WalletProvider.NAGAD
            else -> WalletProvider.UNKNOWN
        }
    }

    private fun canonicalPhone(raw: String): String {
        val digitsOnly = raw.filter { it.isDigit() }
        return when {
            digitsOnly.length == 11 && digitsOnly.startsWith("01") -> digitsOnly
            digitsOnly.length == 13 && digitsOnly.startsWith("8801") -> digitsOnly.substring(2)
            else -> digitsOnly
        }
    }

    private fun extractTransactionAndCommission(
        line: String,
        phonesInLine: List<String>,
    ): Pair<Double?, Double?> {
        var cleaned = line
        cleaned = leadingSerialRegex.replace(cleaned, "")
        cleaned = phoneRegex.replace(cleaned, " ")
        for (phone in phonesInLine) {
            cleaned = cleaned.replace(phone, " ")
        }
        cleaned = dateTimeStripRegex.replace(cleaned, " ")
        cleaned = percentRegex.replace(cleaned, " ")
        cleaned = labeledTrxRegex.replace(cleaned, " ")
        cleaned = tokenTrxRegex.replace(cleaned, " ")

        val labeledCommMatch = labeledCommissionRegex.find(cleaned)
        val labeledTxnMatch = labeledTransactionRegex.find(cleaned)

        val explicitComm = labeledCommMatch?.groupValues?.get(1)?.toMoneyDouble()
        val explicitTxn = labeledTxnMatch?.groupValues?.get(1)?.toMoneyDouble()

        if (explicitTxn != null || explicitComm != null) {
            var remaining = cleaned
            if (labeledCommMatch != null) remaining = remaining.replace(labeledCommMatch.value, " ")
            if (labeledTxnMatch != null) remaining = remaining.replace(labeledTxnMatch.value, " ")
            val extraCandidates = extractNumericCandidates(remaining)
            val resolvedTxn = explicitTxn ?: extraCandidates.firstOrNull()
            val resolvedComm = explicitComm ?: if (explicitTxn != null) extraCandidates.firstOrNull() else null
            return resolvedTxn to resolvedComm
        }

        val candidates = extractNumericCandidates(cleaned)
        return when {
            candidates.isEmpty() -> null to null
            candidates.size == 1 -> candidates[0] to null
            else -> {
                // Take the last two or first two monetary columns; in statement charts
                // Transaction (লেনদেন) is the larger amount and Commission (কমিশন) is smaller.
                val first = candidates[0]
                val second = candidates[1]
                if (second > first * 2.0) {
                    second to first
                } else {
                    first to second
                }
            }
        }
    }

    private fun extractNumericCandidates(cleaned: String): List<Double> {
        return numericMoneyRegex.findAll(cleaned)
            .mapNotNull { match ->
                val rawToken = match.groupValues[1]
                val value = rawToken.toMoneyDouble() ?: return@mapNotNull null
                val hasDecimal = '.' in rawToken
                val hasCurrency = match.value.contains("৳") ||
                    match.value.contains("tk", ignoreCase = true) ||
                    match.value.contains("bdt", ignoreCase = true)
                val looksLikeYear = !hasDecimal && !hasCurrency && value in 2020.0..2035.0
                if (looksLikeYear) return@mapNotNull null
                if (value <= 0.0 || value > 10_000_000.0) return@mapNotNull null
                value
            }
            .toList()
    }

    private fun String.toMoneyDouble(): Double? =
        replace(",", "").trim().toDoubleOrNull()

    private fun extractTrxId(line: String): String? {
        val labeled = labeledTrxRegex.find(line)
        if (labeled != null) {
            return labeled.groupValues[1].uppercase(Locale.ROOT)
        }
        return tokenTrxRegex.find(line.uppercase(Locale.ROOT))?.value
    }
}
