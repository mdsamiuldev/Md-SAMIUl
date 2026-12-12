package com.example

import com.example.matcher.TransactionMatcher
import com.example.model.PasteInputMode
import com.example.model.WalletProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionMatcherTest {

    @Test
    fun `matches normalized numbers and extracts transaction and commission separately`() {
        val sourceText = """
            12/12/2026 | bKash | +8801711-000001 | 10,000.00 | 42.50 | TrxID: BKA987654
            12/12/2026 | Nagad | 01811000002 | Amount: 5,000 | Comm: 21.00 | TXN776655AA
            12/12/2026 | বিকাশ | ০১৯১১০০০০০৩ | 2,000.00 | 8.50 | Ref: REF123456
            12/12/2026 | নগদ | 8801611000004 | BDT 500 | 0.45 | NGD554433
            12/12/2026 | bKash | 01711000001 | 5,000.00 | 21.25 | TrxID: BKA999999
        """.trimIndent()

        val pastedTargets = """
            01711000001
            01811-000002
            ০১৯১১০০০০০৩
            +8801611000004
            01511000099
        """.trimIndent()

        val result = TransactionMatcher.matchTransactions(
            sourceText = sourceText,
            pasteMode = PasteInputMode.UNIFIED,
            unifiedTargetText = pastedTargets,
            bkashTargetText = "",
            nagadTargetText = "",
        )

        assertEquals(5, result.totalTargetNumbersCount)
        assertEquals(4, result.totalMatchedCount)
        assertEquals(2, result.bkashMatches.size)
        assertEquals(2, result.nagadMatches.size)
        assertEquals(1, result.unmatchedNumbers.size)
        assertEquals("01511000099", result.unmatchedNumbers.first().phoneNumber)

        val bkash017 = result.bkashMatches.first { it.phoneNumber == "01711000001" }
        assertEquals(2, bkash017.matchCountInSource)
        assertEquals(15000.0, bkash017.transactionValue, 0.01)
        assertEquals(63.75, bkash017.commissionValue, 0.01)
        assertTrue(bkash017.transactionText?.contains("15,000") == true)
        assertTrue(bkash017.commissionText?.contains("63.75") == true)

        val nagad016 = result.nagadMatches.first { it.phoneNumber == "01611000004" }
        assertEquals(500.0, nagad016.transactionValue, 0.01)
        assertEquals(0.45, nagad016.commissionValue, 0.01)

        assertEquals(17000.0, result.bkashTotalTransaction, 0.01)
        assertEquals(72.25, result.bkashTotalCommission, 0.01)
        assertEquals(5500.0, result.nagadTotalTransaction, 0.01)
        assertEquals(21.45, result.nagadTotalCommission, 0.01)
    }

    @Test
    fun `separate paste mode classifies unmarked source lines and parses commission before amount`() {
        val sourceText = """
            1 bKash 01722000011 | 1,200.00 | 5.25
            2 Nagad 01822000022 | Comm: 3.40 | Lenden: 850
        """.trimIndent()

        val result = TransactionMatcher.matchTransactions(
            sourceText = sourceText,
            pasteMode = PasteInputMode.SEPARATE,
            unifiedTargetText = "",
            bkashTargetText = "01722000011",
            nagadTargetText = "01822000022",
        )

        assertEquals(1, result.bkashMatches.size)
        assertEquals(1200.0, result.bkashMatches.first().transactionValue, 0.01)
        assertEquals(5.25, result.bkashMatches.first().commissionValue, 0.01)

        assertEquals(1, result.nagadMatches.size)
        assertEquals(850.0, result.nagadMatches.first().transactionValue, 0.01)
        assertEquals(3.40, result.nagadMatches.first().commissionValue, 0.01)
    }

    @Test
    fun `manual override moves unknown match into selected provider`() {
        val sourceText = "01733000033 | ৳3,000 | ৳12.50"
        val result = TransactionMatcher.matchTransactions(
            sourceText = sourceText,
            pasteMode = PasteInputMode.UNIFIED,
            unifiedTargetText = "01733000033",
            bkashTargetText = "",
            nagadTargetText = "",
            manualOverrides = mapOf("01733000033" to WalletProvider.NAGAD),
        )

        assertEquals(0, result.unknownMatches.size)
        assertEquals(1, result.nagadMatches.size)
        assertEquals(3000.0, result.nagadMatches.first().transactionValue, 0.01)
        assertEquals(12.50, result.nagadMatches.first().commissionValue, 0.01)
    }
}
