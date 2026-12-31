package com.fabiobassi.famigliab.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Width threshold where an opened 4:3 foldable (e.g. ~673dp–840dp) or tablet switches
 * from compact single-column phone layouts to side-by-side two-pane layouts.
 */
val FOLDABLE_WIDE_BREAKPOINT: Dp = 600.dp

/**
 * Adaptive two-pane container that switches seamlessly between:
 * - Single-column layout on compact screens (< 600dp)
 * - Side-by-side two-pane layout on unfolded 4:3 foldables and tablets (>= 600dp)
 */
@Composable
fun AdaptiveTwoPane(
    modifier: Modifier = Modifier,
    breakpoint: Dp = FOLDABLE_WIDE_BREAKPOINT,
    paneSpacing: Dp = 16.dp,
    leftWeight: Float = 0.48f,
    rightWeight: Float = 0.52f,
    compactContent: @Composable () -> Unit,
    leftPane: @Composable () -> Unit,
    rightPane: @Composable () -> Unit
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        if (maxWidth >= breakpoint) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(paneSpacing)
            ) {
                Box(
                    modifier = Modifier
                        .weight(leftWeight)
                        .fillMaxHeight()
                ) {
                    leftPane()
                }
                Box(
                    modifier = Modifier
                        .weight(rightWeight)
                        .fillMaxHeight()
                ) {
                    rightPane()
                }
            }
        } else {
            compactContent()
        }
    }
}

/**
 * Adaptive two-column block for use inside scrollable columns (e.g. dashboard cards).
 * Places [leftContent] and [rightContent] side-by-side on unfolded foldables (>= 600dp),
 * or stacks them vertically on compact phones.
 */
@Composable
fun AdaptiveTwoColumnBlock(
    modifier: Modifier = Modifier,
    breakpoint: Dp = FOLDABLE_WIDE_BREAKPOINT,
    horizontalSpacing: Dp = 16.dp,
    verticalSpacing: Dp = 16.dp,
    leftWeight: Float = 1f,
    rightWeight: Float = 1f,
    leftContent: @Composable ColumnScope.() -> Unit,
    rightContent: @Composable ColumnScope.() -> Unit
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        if (maxWidth >= breakpoint) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(horizontalSpacing)
            ) {
                Column(
                    modifier = Modifier.weight(leftWeight),
                    verticalArrangement = Arrangement.spacedBy(verticalSpacing),
                    content = leftContent
                )
                Column(
                    modifier = Modifier.weight(rightWeight),
                    verticalArrangement = Arrangement.spacedBy(verticalSpacing),
                    content = rightContent
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(verticalSpacing)
            ) {
                leftContent()
                rightContent()
            }
        }
    }
}
