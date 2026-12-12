package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.matcher.TransactionMatcher
import com.example.model.MatchResult
import com.example.model.MatchedTransaction
import com.example.model.UnmatchedNumber
import com.example.model.WalletProvider
import com.example.ui.theme.BkashBorderDark
import com.example.ui.theme.BkashBorderLight
import com.example.ui.theme.BkashPink
import com.example.ui.theme.BkashSoftBgDark
import com.example.ui.theme.BkashSoftBgLight
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NagadBorderDark
import com.example.ui.theme.NagadBorderLight
import com.example.ui.theme.NagadOrange
import com.example.ui.theme.NagadSoftBgDark
import com.example.ui.theme.NagadSoftBgLight
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

@Composable
fun MatchResultsSection(
    matchResult: MatchResult,
    isWideScreen: Boolean,
    onAssignProvider: (phoneNumber: String, provider: WalletProvider) -> Unit,
    onCopyNumbers: (label: String, numbers: List<String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Summary KPI Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SummaryStatCard(
                title = "মোট ম্যাচ",
                value = "${matchResult.totalMatchedCount}",
                subtitle = if (matchResult.grandTotalTransaction > 0 || matchResult.grandTotalCommission > 0) {
                    "লেন: ${TransactionMatcher.formatMoney(matchResult.grandTotalTransaction)}"
                } else {
                    "${matchResult.totalTargetNumbersCount} টার্গেট থেকে"
                },
                accent = SuccessGreen,
                modifier = Modifier.weight(1f),
            )
            SummaryStatCard(
                title = "বিকাশ",
                value = "${matchResult.bkashMatches.size}",
                subtitle = if (matchResult.bkashTotalCommission > 0) {
                    "কম: ${TransactionMatcher.formatMoney(matchResult.bkashTotalCommission)}"
                } else {
                    "bKash ম্যাচ"
                },
                accent = BkashPink,
                modifier = Modifier.weight(1f),
            )
            SummaryStatCard(
                title = "নগদ",
                value = "${matchResult.nagadMatches.size}",
                subtitle = if (matchResult.nagadTotalCommission > 0) {
                    "কম: ${TransactionMatcher.formatMoney(matchResult.nagadTotalCommission)}"
                } else {
                    "Nagad ম্যাচ"
                },
                accent = NagadOrange,
                modifier = Modifier.weight(1f),
            )
        }

        if (matchResult.totalMatchedCount == 0) {
            EmptyMatchesCard(
                hasExtractedText = matchResult.totalExtractedNumbersCount > 0,
                hasTargetNumbers = matchResult.totalTargetNumbersCount > 0,
            )
        } else {
            val bkashCard: @Composable (Modifier) -> Unit = { cardMod ->
                ProviderResultsCard(
                    title = "বিকাশ ম্যাচড নাম্বার (bKash)",
                    items = matchResult.bkashMatches,
                    totalTransaction = matchResult.bkashTotalTransaction,
                    totalCommission = matchResult.bkashTotalCommission,
                    accentColor = BkashPink,
                    softBgColor = if (isDark) BkashSoftBgDark else BkashSoftBgLight,
                    borderColor = if (isDark) BkashBorderDark else BkashBorderLight,
                    emptyText = "কোনো বিকাশ নাম্বার ম্যাচ হয়নি",
                    onCopyClick = {
                        onCopyNumbers("বিকাশ নাম্বার", matchResult.bkashMatches.map { it.phoneNumber })
                    },
                    modifier = cardMod.testTag("bkash_results_card"),
                )
            }

            val nagadCard: @Composable (Modifier) -> Unit = { cardMod ->
                ProviderResultsCard(
                    title = "নগদ ম্যাচড নাম্বার (Nagad)",
                    items = matchResult.nagadMatches,
                    totalTransaction = matchResult.nagadTotalTransaction,
                    totalCommission = matchResult.nagadTotalCommission,
                    accentColor = NagadOrange,
                    softBgColor = if (isDark) NagadSoftBgDark else NagadSoftBgLight,
                    borderColor = if (isDark) NagadBorderDark else NagadBorderLight,
                    emptyText = "কোনো নগদ নাম্বার ম্যাচ হয়নি",
                    onCopyClick = {
                        onCopyNumbers("নগদ নাম্বার", matchResult.nagadMatches.map { it.phoneNumber })
                    },
                    modifier = cardMod.testTag("nagad_results_card"),
                )
            }

            if (isWideScreen) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    bkashCard(Modifier.weight(1f))
                    nagadCard(Modifier.weight(1f))
                }
            } else {
                bkashCard(Modifier.fillMaxWidth())
                nagadCard(Modifier.fillMaxWidth())
            }
        }

        if (matchResult.unknownMatches.isNotEmpty()) {
            UnknownMatchesCard(
                items = matchResult.unknownMatches,
                onAssignProvider = onAssignProvider,
            )
        }

        if (matchResult.unmatchedNumbers.isNotEmpty()) {
            UnmatchedNumbersCard(
                unmatched = matchResult.unmatchedNumbers,
                onCopyClick = {
                    onCopyNumbers("অমিল নাম্বার", matchResult.unmatchedNumbers.map { it.phoneNumber })
                },
            )
        }
    }
}

@Composable
private fun SummaryStatCard(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = value,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EmptyMatchesCard(
    hasExtractedText: Boolean,
    hasTargetNumbers: Boolean,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Default.FindInPage,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            val title = when {
                !hasExtractedText && !hasTargetNumbers -> "শুরু করতে ছবি/পিডিএফ ইমপোর্ট ও নাম্বার পেস্ট করুন"
                !hasExtractedText -> "ধাপ ১: ছবি বা পিডিএফ ইমপোর্ট করে টেক্সট বের করুন"
                !hasTargetNumbers -> "ধাপ ২: আপনার বিকাশ ও নগদ নাম্বারগুলো পেস্ট করুন"
                else -> "কোনো নাম্বার মেলেনি"
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "দুই পাশের নাম্বার মিলে গেলে বিকাশ ও নগদ আলাদাভাবে লেনদেন ও কমিশনসহ এখানে এবং ১ পৃষ্ঠার পিডিএফে দেখাবে।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ProviderResultsCard(
    title: String,
    items: List<MatchedTransaction>,
    totalTransaction: Double,
    totalCommission: Double,
    accentColor: Color,
    softBgColor: Color,
    borderColor: Color,
    emptyText: String,
    onCopyClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, borderColor),
    ) {
        Column {
            // Card Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(accentColor)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "$title (${items.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (items.isNotEmpty()) {
                    IconButton(
                        onClick = onCopyClick,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "সব নাম্বার কপি করুন",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            if (items.isEmpty()) {
                Text(
                    text = emptyText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(18.dp),
                )
            } else {
                // Table Column Header: নং/নাম্বার | লেনদেন | কমিশন
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(softBgColor)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "নাম্বার",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        modifier = Modifier.weight(1.45f),
                    )
                    Text(
                        text = "লেনদেন",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.9f),
                    )
                    Text(
                        text = "কমিশন",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.75f),
                    )
                }
                HorizontalDivider(color = borderColor.copy(alpha = 0.65f))

                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                    items.forEachIndexed { index, item ->
                        MatchedTransactionRow(
                            index = index + 1,
                            item = item,
                            accentColor = accentColor,
                            stripeColor = if (index % 2 == 1) softBgColor else Color.Transparent,
                        )
                    }
                }

                // Totals Footer Row
                HorizontalDivider(color = borderColor)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(softBgColor)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "মোট (${items.size} টি)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1.45f),
                    )
                    Text(
                        text = if (totalTransaction > 0) TransactionMatcher.formatMoney(totalTransaction) else "—",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(0.9f),
                    )
                    Text(
                        text = if (totalCommission > 0) TransactionMatcher.formatMoney(totalCommission) else "—",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        color = accentColor,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(0.75f),
                    )
                }
            }
        }
    }
}

@Composable
private fun MatchedTransactionRow(
    index: Int,
    item: MatchedTransaction,
    accentColor: Color,
    stripeColor: Color,
) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(stripeColor, RoundedCornerShape(8.dp))
            .clickable { expanded = !expanded }
            .padding(horizontal = 6.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1.45f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = String.format("%02d.", index),
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(26.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = item.phoneNumber,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (item.matchCountInSource > 1) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = accentColor.copy(alpha = 0.14f),
                            ) {
                                Text(
                                    text = "×${item.matchCountInSource}",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp,
                                    color = accentColor,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                    val subText = listOfNotNull(
                        item.trxId?.let { "Trx: $it" },
                        item.pastedNote,
                    ).joinToString(" • ")
                    if (subText.isNotEmpty()) {
                        Text(
                            text = subText,
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // লেনদেন (Transaction)
            Text(
                text = item.transactionText ?: "—",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(0.9f)
                    .padding(start = 4.dp),
            )

            // কমিশন (Commission)
            Text(
                text = item.commissionText ?: "—",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = if (item.commissionText != null) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(0.75f)
                    .padding(start = 4.dp),
            )
        }

        AnimatedVisibility(visible = expanded && item.rawLines.isNotEmpty()) {
            Column(modifier = Modifier.padding(start = 26.dp, top = 6.dp)) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                Spacer(modifier = Modifier.height(6.dp))
                item.rawLines.forEach { rawLine ->
                    Text(
                        text = rawLine,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun UnknownMatchesCard(
    items: List<MatchedTransaction>,
    onAssignProvider: (String, WalletProvider) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "অনির্ধারিত ম্যাচ (${items.size} টি) — বিকাশ বা নগদ সিলেক্ট করুন",
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            items.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.phoneNumber,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                        )
                        val info = listOfNotNull(
                            item.transactionText?.let { "লেনদেন: $it" },
                            item.commissionText?.let { "কমিশন: $it" },
                        ).joinToString(" • ")
                        if (info.isNotEmpty()) {
                            Text(
                                text = info,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    AssistChip(
                        onClick = { onAssignProvider(item.phoneNumber, WalletProvider.BKASH) },
                        label = { Text("বিকাশ", color = BkashPink, fontWeight = FontWeight.Bold) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = BkashPink.copy(alpha = 0.08f),
                        ),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    AssistChip(
                        onClick = { onAssignProvider(item.phoneNumber, WalletProvider.NAGAD) },
                        label = { Text("নগদ", color = NagadOrange, fontWeight = FontWeight.Bold) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = NagadOrange.copy(alpha = 0.08f),
                        ),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnmatchedNumbersCard(
    unmatched: List<UnmatchedNumber>,
    onCopyClick: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.45f)),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "পিডিএফ/ছবিতে মেলেনি (${unmatched.size} টি)",
                    style = MaterialTheme.typography.titleSmall,
                    color = WarningAmber,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onCopyClick) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("কপি")
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "বন্ধ করুন" else "দেখুন",
                        tint = WarningAmber,
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                FlowRow(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    unmatched.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = item.phoneNumber,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
