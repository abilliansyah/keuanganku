package com.keuanganku.app.ui.summary

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.keuanganku.app.data.CategorySummaryItem
import com.keuanganku.app.data.TransactionType
import com.keuanganku.app.formatting.RupiahFormatter
import com.keuanganku.app.ui.components.CategoryIcons
import com.keuanganku.app.ui.components.MonthSelectorBar
import com.keuanganku.app.ui.theme.KeuangankuColors
import com.keuanganku.app.ui.theme.TabularNumericFeature
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SummaryScreen(
    uiState: SummaryUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onBreakdownTypeChange: (TransactionType) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = KeuangankuColors
    val isIncomeMode = uiState.breakdownType == TransactionType.INCOME
    val accentColor = if (isIncomeMode) semantic.income else semantic.expense
    val badgeBg = if (isIncomeMode) semantic.incomeContainer else semantic.expenseContainer

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "month_selector") {
            MonthSelectorBar(
                yearMonth = uiState.selectedMonth,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth
            )
        }

        item(key = "summary_overview") {
            MonthlyOverviewCard(
                totalIncome = uiState.totalIncome,
                totalExpense = uiState.totalExpense,
                netAmount = uiState.netAmount
            )
        }

        item(key = "breakdown_toggle") {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = uiState.breakdownType == TransactionType.EXPENSE,
                    onClick = { onBreakdownTypeChange(TransactionType.EXPENSE) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = semantic.expenseContainer,
                        activeContentColor = semantic.expense
                    ),
                    label = { Text("Pengeluaran") }
                )
                SegmentedButton(
                    selected = uiState.breakdownType == TransactionType.INCOME,
                    onClick = { onBreakdownTypeChange(TransactionType.INCOME) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = semantic.incomeContainer,
                        activeContentColor = semantic.income
                    ),
                    label = { Text("Pemasukan") }
                )
            }
        }

        item(key = "section_title") {
            Text(
                text = if (isIncomeMode) "Rincian Pemasukan per Kategori" else "Rincian Pengeluaran per Kategori",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (!uiState.isLoading && uiState.categoryBreakdown.isEmpty()) {
            item(key = "empty_breakdown") {
                EmptyBreakdownCard(isIncomeMode = isIncomeMode)
            }
        } else {
            items(
                items = uiState.categoryBreakdown,
                key = { it.categoryId }
            ) { item ->
                CategoryBreakdownCard(
                    item = item,
                    type = uiState.breakdownType,
                    accentColor = accentColor,
                    badgeBackground = badgeBg
                )
            }
        }
    }
}

@Composable
private fun MonthlyOverviewCard(
    totalIncome: Long,
    totalExpense: Long,
    netAmount: Long
) {
    val semantic = KeuangankuColors
    val netColor = when {
        netAmount > 0L -> semantic.income
        netAmount < 0L -> semantic.expense
        else -> MaterialTheme.colorScheme.onSurface
    }
    val netText = when {
        netAmount > 0L -> RupiahFormatter.formatSignedRupiah(netAmount, isIncome = true)
        netAmount < 0L -> RupiahFormatter.formatRupiah(netAmount)
        else -> RupiahFormatter.formatRupiah(0L)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OverviewLine(
                label = "Total Masuk",
                value = RupiahFormatter.formatSignedRupiah(totalIncome, isIncome = true),
                valueColor = semantic.income
            )
            OverviewLine(
                label = "Total Keluar",
                value = RupiahFormatter.formatSignedRupiah(totalExpense, isIncome = false),
                valueColor = semantic.expense
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            OverviewLine(
                label = "Selisih Bulan Ini",
                value = netText,
                valueColor = netColor,
                emphasized = true
            )
        }
    }
}

@Composable
private fun OverviewLine(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    emphasized: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (emphasized) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
            color = if (emphasized) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = (if (emphasized) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium).copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = TabularNumericFeature
            ),
            color = valueColor,
            maxLines = 1
        )
    }
}

@Composable
private fun CategoryBreakdownCard(
    item: CategorySummaryItem,
    type: TransactionType,
    accentColor: androidx.compose.ui.graphics.Color,
    badgeBackground: androidx.compose.ui.graphics.Color
) {
    val pctLabel = "${(item.percentage * 100f).roundToInt()}%"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(badgeBackground),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = CategoryIcons.iconFor(item.categoryName, type),
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.categoryName,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = pctLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = TabularNumericFeature
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = RupiahFormatter.formatRupiah(item.totalAmount),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = TabularNumericFeature
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }

            LinearProgressIndicator(
                progress = { item.percentage.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = accentColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun EmptyBreakdownCard(isIncomeMode: Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.DonutLarge,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = if (isIncomeMode) "Belum ada pemasukan di bulan ini" else "Belum ada pengeluaran di bulan ini",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
