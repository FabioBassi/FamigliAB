package com.fabiobassi.famigliab.ui.features.budgeting.annual

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import com.fabiobassi.famigliab.R
import com.fabiobassi.famigliab.data.Category
import com.fabiobassi.famigliab.data.Payment
import com.fabiobassi.famigliab.data.Person
import com.fabiobassi.famigliab.data.SettingsDataStore
import com.fabiobassi.famigliab.data.Voucher
import com.fabiobassi.famigliab.ui.components.FOLDABLE_WIDE_BREAKPOINT
import com.fabiobassi.famigliab.ui.theme.FamigliABTheme
import com.fabiobassi.famigliab.ui.theme.categoryColors
import java.util.Calendar

@Composable
fun AnnualBudgetScreen(
    year: Int,
    payments: List<Payment>,
    fabMonthlyIncomes: List<Double>,
    sabMonthlyIncomes: List<Double>,
    vouchersByMonth: List<List<Voucher>>,
    previousYearTotals: PreviousYearTotals?,
    onOpenMonth: (Int) -> Unit,
    modifier: Modifier = Modifier,
    initialTab: AnnualBudgetTab = AnnualBudgetTab.OVERVIEW
) {
    val context = LocalContext.current
    val settingsDataStore = remember(context) { SettingsDataStore(context) }
    val fabColorHex by settingsDataStore.getColorFor(Person.FAB.name).collectAsState(initial = "")
    val sabColorHex by settingsDataStore.getColorFor(Person.SAB.name).collectAsState(initial = "")

    val fabColor = if (fabColorHex.isNotEmpty()) {
        runCatching { Color(fabColorHex.toColorInt()) }.getOrElse { MaterialTheme.colorScheme.primary }
    } else {
        MaterialTheme.colorScheme.primary
    }
    val sabColor = if (sabColorHex.isNotEmpty()) {
        runCatching { Color(sabColorHex.toColorInt()) }.getOrElse { MaterialTheme.colorScheme.tertiary }
    } else {
        MaterialTheme.colorScheme.tertiary
    }

    var selectedFilter by rememberSaveable { mutableStateOf(AnnualPersonFilter.ALL) }
    var selectedTab by rememberSaveable { mutableStateOf(initialTab) }

    val report = remember(
        year,
        selectedFilter,
        payments,
        fabMonthlyIncomes,
        sabMonthlyIncomes,
        vouchersByMonth,
        previousYearTotals
    ) {
        computeAnnualReport(
            year = year,
            filter = selectedFilter,
            payments = payments,
            fabMonthlyIncomes = fabMonthlyIncomes,
            sabMonthlyIncomes = sabMonthlyIncomes,
            vouchersByMonth = vouchersByMonth,
            previousYearTotals = previousYearTotals
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= FOLDABLE_WIDE_BREAKPOINT

        Column(modifier = Modifier.fillMaxSize()) {
            val tabs = listOf(
                Triple(AnnualBudgetTab.OVERVIEW, stringResource(R.string.annual_tab_overview), Icons.Filled.Dashboard),
                Triple(AnnualBudgetTab.TRENDS, stringResource(R.string.annual_tab_trends), Icons.Filled.BarChart),
                Triple(AnnualBudgetTab.CATEGORIES, stringResource(R.string.annual_tab_categories), Icons.Filled.PieChart),
                Triple(AnnualBudgetTab.MONTHS, stringResource(R.string.annual_tab_months), Icons.Filled.CalendarMonth)
            )

            if (isWide) {
                // Single unified header strip on unfolded 4:3 foldable: Tabs on left, Person Filter on right
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    PrimaryTabRow(
                        selectedTabIndex = selectedTab.ordinal,
                        containerColor = Color.Transparent,
                        modifier = Modifier.weight(1f)
                    ) {
                        tabs.forEach { (tab, title, icon) ->
                            AnnualSectionTab(
                                selected = selectedTab == tab,
                                title = title,
                                icon = icon,
                                onClick = { selectedTab = tab }
                            )
                        }
                    }

                    AnnualPersonFilterBar(
                        selectedFilter = selectedFilter,
                        fabColor = fabColor,
                        sabColor = sabColor,
                        onFilterSelected = { selectedFilter = it },
                        modifier = Modifier.widthIn(min = 240.dp, max = 280.dp)
                    )
                }
            } else {
                // Stacked compact phone layout
                AnnualPersonFilterBar(
                    selectedFilter = selectedFilter,
                    fabColor = fabColor,
                    sabColor = sabColor,
                    onFilterSelected = { selectedFilter = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 10.dp)
                )

                PrimaryTabRow(
                    selectedTabIndex = selectedTab.ordinal,
                    containerColor = Color.Transparent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    tabs.forEach { (tab, title, icon) ->
                        AnnualSectionTab(
                            selected = selectedTab == tab,
                            title = title,
                            icon = icon,
                            onClick = { selectedTab = tab }
                        )
                    }
                }
            }

            // Tab Content
            if (!report.hasAnyData) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyAnnualStateCard(year = year)
                }
            } else {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "AnnualTabTransition",
                    modifier = Modifier.weight(1f)
                ) { tab ->
                    if (tab == AnnualBudgetTab.CATEGORIES) {
                        // Categories tab owns its own sticky-donut two-pane scrolling
                        AnnualCategoriesTab(
                            report = report,
                            fabColor = fabColor,
                            sabColor = sabColor,
                            categoryColors = categoryColors
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 16.dp,
                                bottom = 28.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            item(key = "${tab.name}_${selectedFilter.name}_$year") {
                                when (tab) {
                                    AnnualBudgetTab.OVERVIEW -> {
                                        AnnualOverviewTab(
                                            report = report,
                                            fabColor = fabColor,
                                            sabColor = sabColor,
                                            categoryColors = categoryColors,
                                            onNavigateToCategories = { selectedTab = AnnualBudgetTab.CATEGORIES },
                                            onNavigateToMonths = { selectedTab = AnnualBudgetTab.MONTHS }
                                        )
                                    }
                                    AnnualBudgetTab.TRENDS -> {
                                        AnnualTrendsTab(
                                            report = report,
                                            fabColor = fabColor,
                                            sabColor = sabColor
                                        )
                                    }
                                    AnnualBudgetTab.MONTHS -> {
                                        AnnualMonthsTab(
                                            report = report,
                                            fabColor = fabColor,
                                            sabColor = sabColor,
                                            categoryColors = categoryColors,
                                            onOpenMonth = onOpenMonth
                                        )
                                    }
                                    AnnualBudgetTab.CATEGORIES -> Unit
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AnnualPersonFilterBar(
    selectedFilter: AnnualPersonFilter,
    fabColor: Color,
    sabColor: Color,
    onFilterSelected: (AnnualPersonFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val options = listOf(
        Triple(AnnualPersonFilter.ALL, stringResource(R.string.annual_filter_all), null),
        Triple(AnnualPersonFilter.FAB, "Fab", fabColor),
        Triple(AnnualPersonFilter.SAB, "Sab", sabColor)
    )

    SingleChoiceSegmentedButtonRow(modifier = modifier) {
        options.forEachIndexed { index, (filter, label, dotColor) ->
            SegmentedButton(
                selected = selectedFilter == filter,
                onClick = { onFilterSelected(filter) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                icon = {}
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (dotColor != null) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun AnnualSectionTab(
    selected: Boolean,
    title: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Tab(
        selected = selected,
        onClick = onClick,
        text = {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
    )
}

@Composable
private fun EmptyAnnualStateCard(year: Int) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.QueryStats,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = stringResource(R.string.annual_no_year_data_title, year),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.annual_no_year_data_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun sampleAnnualPayments(year: Int): List<Payment> {
    fun dateOf(month: Int, day: Int) = Calendar.getInstance().apply {
        set(year, month, day, 12, 0, 0)
    }.time

    return listOf(
        Payment(date = dateOf(0, 5), description = "Affitto", amount = 950.0, paidBy = Person.FAB, category = Category.CASA),
        Payment(date = dateOf(0, 14), description = "Spesa Esselunga", amount = 240.0, paidBy = Person.SAB, category = Category.CIBO),
        Payment(date = dateOf(0, 20), description = "Bolletta Luce", amount = 135.0, paidBy = Person.FAB, category = Category.BOLLETTE),
        Payment(date = dateOf(1, 5), description = "Affitto", amount = 950.0, paidBy = Person.FAB, category = Category.CASA),
        Payment(date = dateOf(1, 12), description = "Tagliando Auto", amount = 380.0, paidBy = Person.FAB, category = Category.MACCHINA),
        Payment(date = dateOf(1, 22), description = "ETF MSCI World", amount = 500.0, paidBy = Person.SAB, category = Category.INVESTIMENTI),
        Payment(date = dateOf(2, 5), description = "Affitto", amount = 950.0, paidBy = Person.FAB, category = Category.CASA),
        Payment(date = dateOf(2, 18), description = "Cena anniversario", amount = 145.0, paidBy = Person.SAB, category = Category.RISTORAZIONE),
        Payment(date = dateOf(3, 5), description = "Affitto", amount = 950.0, paidBy = Person.FAB, category = Category.CASA),
        Payment(date = dateOf(3, 19), description = "Spesa mensile", amount = 310.0, paidBy = Person.SAB, category = Category.CIBO),
        Payment(date = dateOf(4, 5), description = "Affitto", amount = 950.0, paidBy = Person.FAB, category = Category.CASA),
        Payment(date = dateOf(4, 21), description = "Voli estate", amount = 620.0, paidBy = Person.SAB, category = Category.TURISMO),
        Payment(date = dateOf(5, 5), description = "Affitto", amount = 950.0, paidBy = Person.FAB, category = Category.CASA),
        Payment(date = dateOf(5, 16), description = "Palestra annuale", amount = 420.0, paidBy = Person.FAB, category = Category.SPORT),
        Payment(date = dateOf(6, 5), description = "Affitto", amount = 950.0, paidBy = Person.FAB, category = Category.CASA),
        Payment(date = dateOf(7, 10), description = "Hotel Sardegna", amount = 1280.0, paidBy = Person.SAB, category = Category.TURISMO),
        Payment(date = dateOf(8, 5), description = "Affitto", amount = 950.0, paidBy = Person.FAB, category = Category.CASA),
        Payment(date = dateOf(8, 20), description = "ETF MSCI World", amount = 500.0, paidBy = Person.FAB, category = Category.INVESTIMENTI),
        Payment(date = dateOf(9, 5), description = "Affitto", amount = 950.0, paidBy = Person.FAB, category = Category.CASA),
        Payment(date = dateOf(10, 12), description = "Cappotto invernale", amount = 220.0, paidBy = Person.SAB, category = Category.ABBIGLIAMENTO),
        Payment(date = dateOf(11, 18), description = "Regali di Natale", amount = 460.0, paidBy = Person.SAB, category = Category.REGALI),
        Payment(date = dateOf(11, 24), description = "Cena Vigilia", amount = 180.0, paidBy = Person.FAB, category = Category.RISTORAZIONE)
    )
}

@Preview(name = "Annual Overview Light", showBackground = true, heightDp = 920)
@Preview(name = "Annual Overview Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true, heightDp = 920)
@Preview(name = "Annual Overview Foldable 4:3", showBackground = true, widthDp = 800, heightDp = 600)
@Composable
fun AnnualBudgetScreenOverviewPreview() {
    val year = 2026
    val fabInc = listOf(2200.0, 2200.0, 2200.0, 2200.0, 2200.0, 2600.0, 2200.0, 2200.0, 2200.0, 2200.0, 2200.0, 3400.0)
    val sabInc = listOf(1800.0, 1800.0, 1800.0, 1800.0, 1800.0, 2100.0, 1800.0, 1800.0, 1800.0, 1800.0, 1800.0, 2700.0)
    val vouchers = List(12) {
        listOf(
            Voucher(value = 8.0, numberUsed = 18, whose = Person.FAB),
            Voucher(value = 7.0, numberUsed = 15, whose = Person.SAB)
        )
    }
    FamigliABTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AnnualBudgetScreen(
                year = year,
                payments = sampleAnnualPayments(year),
                fabMonthlyIncomes = fabInc,
                sabMonthlyIncomes = sabInc,
                vouchersByMonth = vouchers,
                previousYearTotals = PreviousYearTotals(
                    year = 2025,
                    fabIncome = 26500.0,
                    sabIncome = 21500.0,
                    fabExpenses = 9800.0,
                    sabExpenses = 5100.0
                ),
                onOpenMonth = {},
                initialTab = AnnualBudgetTab.OVERVIEW
            )
        }
    }
}

@Preview(name = "Annual Trends Light", showBackground = true, heightDp = 920)
@Preview(name = "Annual Trends Foldable 4:3", showBackground = true, widthDp = 800, heightDp = 600)
@Composable
fun AnnualBudgetScreenTrendsPreview() {
    val year = 2026
    val fabInc = listOf(2200.0, 2200.0, 2200.0, 2200.0, 2200.0, 2600.0, 2200.0, 2200.0, 2200.0, 2200.0, 2200.0, 3400.0)
    val sabInc = listOf(1800.0, 1800.0, 1800.0, 1800.0, 1800.0, 2100.0, 1800.0, 1800.0, 1800.0, 1800.0, 1800.0, 2700.0)
    FamigliABTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AnnualBudgetScreen(
                year = year,
                payments = sampleAnnualPayments(year),
                fabMonthlyIncomes = fabInc,
                sabMonthlyIncomes = sabInc,
                vouchersByMonth = List(12) { emptyList() },
                previousYearTotals = null,
                onOpenMonth = {},
                initialTab = AnnualBudgetTab.TRENDS
            )
        }
    }
}

@Preview(name = "Annual Categories Light", showBackground = true, heightDp = 920)
@Preview(name = "Annual Categories Foldable 4:3", showBackground = true, widthDp = 800, heightDp = 600)
@Composable
fun AnnualBudgetScreenCategoriesPreview() {
    val year = 2026
    val fabInc = List(12) { 2200.0 }
    val sabInc = List(12) { 1800.0 }
    FamigliABTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AnnualBudgetScreen(
                year = year,
                payments = sampleAnnualPayments(year),
                fabMonthlyIncomes = fabInc,
                sabMonthlyIncomes = sabInc,
                vouchersByMonth = List(12) { emptyList() },
                previousYearTotals = null,
                onOpenMonth = {},
                initialTab = AnnualBudgetTab.CATEGORIES
            )
        }
    }
}

@Preview(name = "Annual Months Light", showBackground = true, heightDp = 920)
@Preview(name = "Annual Months Foldable 4:3", showBackground = true, widthDp = 800, heightDp = 600)
@Composable
fun AnnualBudgetScreenMonthsPreview() {
    val year = 2026
    val fabInc = List(12) { 2200.0 }
    val sabInc = List(12) { 1800.0 }
    FamigliABTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AnnualBudgetScreen(
                year = year,
                payments = sampleAnnualPayments(year),
                fabMonthlyIncomes = fabInc,
                sabMonthlyIncomes = sabInc,
                vouchersByMonth = List(12) { emptyList() },
                previousYearTotals = null,
                onOpenMonth = {},
                initialTab = AnnualBudgetTab.MONTHS
            )
        }
    }
}
