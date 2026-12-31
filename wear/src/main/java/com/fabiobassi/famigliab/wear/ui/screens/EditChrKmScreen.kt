package com.fabiobassi.famigliab.wear.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.fabiobassi.famigliab.wear.ChrUiState
import com.fabiobassi.famigliab.wear.R
import com.fabiobassi.famigliab.wear.ui.components.WearNumericKeypadScreen

@Composable
fun EditChrKmScreen(
    chr: ChrUiState,
    onSave: (week: Int, actualKm: Int) -> Unit,
) {
    val targetWeek = chr.nextPendingWeek ?: chr.latestWeek ?: 1

    WearNumericKeypadScreen(
        title = stringResource(R.string.chr_enter_km),
        initialValue = chr.initialInputKm,
        suffix = "km",
        allowDecimal = false,
        onConfirm = { kmStr ->
            val km = kmStr.toIntOrNull()
            if (km != null) {
                onSave(targetWeek, km)
            }
        },
    )
}
