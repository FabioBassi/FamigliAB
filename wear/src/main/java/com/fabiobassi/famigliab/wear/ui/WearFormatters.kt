package com.fabiobassi.famigliab.wear.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.material3.MaterialTheme
import com.fabiobassi.famigliab.wear.R
import com.fabiobassi.famigliab.wear.theme.WearCategoryColors
import java.util.Locale
import kotlin.math.abs

val AllExpenseCategories: List<String> = listOf(
    "CIBO",
    "RISTORAZIONE",
    "CASA",
    "BOLLETTE",
    "MACCHINA",
    "SVAGO",
    "ABBIGLIAMENTO",
    "SALUTE",
    "SPORT",
    "TURISMO",
    "REGALI",
    "INVESTIMENTI",
    "VARIE",
)

@StringRes
fun categoryLabelRes(category: String): Int = when (category.uppercase(Locale.US)) {
    "ABBIGLIAMENTO" -> R.string.cat_abbigliamento
    "BOLLETTE" -> R.string.cat_bollette
    "CASA" -> R.string.cat_casa
    "CIBO" -> R.string.cat_cibo
    "MACCHINA" -> R.string.cat_macchina
    "SALUTE" -> R.string.cat_salute
    "SPORT" -> R.string.cat_sport
    "SVAGO" -> R.string.cat_svago
    "REGALI" -> R.string.cat_regali
    "TURISMO" -> R.string.cat_turismo
    "RISTORAZIONE" -> R.string.cat_ristorazione
    "INVESTIMENTI" -> R.string.cat_investimenti
    else -> R.string.cat_varie
}

@Composable
fun categoryDisplayName(category: String): String = stringResource(categoryLabelRes(category))

@Composable
fun categoryColor(category: String): Color =
    WearCategoryColors[category.uppercase(Locale.US)] ?: MaterialTheme.colorScheme.secondary

fun formatEuroInput(amount: Double): String =
    String.format(Locale.getDefault(), "%.2f €", abs(amount))
