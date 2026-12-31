package com.fabiobassi.famigliab.ui.features.miscellaneus

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Speed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fabiobassi.famigliab.R

@Composable
fun MiscellaneousSelectionScreen(
    paddingValues: PaddingValues,
    onSelectionChange: (Int) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp)
        ) {
            item {
                MiscellaneousSection(
                    title = stringResource(R.string.toyota_chr),
                    icon = Icons.Default.DirectionsCar
                ) {
                    MiscellaneousItem(
                        title = stringResource(R.string.mileage),
                        subtitle = stringResource(R.string.chr_mileage_subtitle),
                        icon = Icons.Default.Speed,
                        onClick = { onSelectionChange(1) }
                    )
                }
            }
        }
    }
}
