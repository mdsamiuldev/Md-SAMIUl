package com.example.model

enum class WalletProvider {
    BKASH,
    NAGAD,
    UNKNOWN,
}

enum class PasteInputMode {
    UNIFIED,
    SEPARATE,
}

data class ImportedDocument(
    val id: String,
    val displayName: String,
    val isPdf: Boolean,
    val pageCount: Int,
    val extractedText: String,
)

data class MatchedTransaction(
    val id: String,
    val phoneNumber: String,
    val provider: WalletProvider,
    val transactionText: String? = null,
    val commissionText: String? = null,
    val transactionValue: Double = 0.0,
    val commissionValue: Double = 0.0,
    val trxId: String? = null,
    val rawLines: List<String> = emptyList(),
    val matchCountInSource: Int = 1,
    val pastedNote: String? = null,
)

data class UnmatchedNumber(
    val phoneNumber: String,
    val providerHint: WalletProvider,
    val note: String? = null,
)

data class MatchResult(
    val bkashMatches: List<MatchedTransaction> = emptyList(),
    val nagadMatches: List<MatchedTransaction> = emptyList(),
    val unknownMatches: List<MatchedTransaction> = emptyList(),
    val unmatchedNumbers: List<UnmatchedNumber> = emptyList(),
    val totalExtractedNumbersCount: Int = 0,
    val totalTargetNumbersCount: Int = 0,
) {
    val totalMatchedCount: Int
        get() = bkashMatches.size + nagadMatches.size + unknownMatches.size

    val bkashTotalTransaction: Double
        get() = bkashMatches.sumOf { it.transactionValue }

    val bkashTotalCommission: Double
        get() = bkashMatches.sumOf { it.commissionValue }

    val nagadTotalTransaction: Double
        get() = nagadMatches.sumOf { it.transactionValue }

    val nagadTotalCommission: Double
        get() = nagadMatches.sumOf { it.commissionValue }

    val grandTotalTransaction: Double
        get() = bkashTotalTransaction + nagadTotalTransaction + unknownMatches.sumOf { it.transactionValue }

    val grandTotalCommission: Double
        get() = bkashTotalCommission + nagadTotalCommission + unknownMatches.sumOf { it.commissionValue }
}

data class ScanProgress(
    val currentFileIndex: Int,
    val totalFiles: Int,
    val currentFileName: String,
    val currentPage: Int,
    val totalPages: Int,
)
