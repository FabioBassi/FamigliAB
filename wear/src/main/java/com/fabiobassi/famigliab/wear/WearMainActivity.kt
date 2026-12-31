package com.fabiobassi.famigliab.wear

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import androidx.wear.compose.foundation.LocalAmbientModeManager
import androidx.wear.compose.foundation.rememberAmbientModeManager
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.ConfirmationDialogDefaults
import androidx.wear.compose.material3.FailureConfirmationDialog
import androidx.wear.compose.material3.SuccessConfirmationDialog
import androidx.wear.compose.material3.confirmationDialogCurvedText
import androidx.wear.compose.navigation3.rememberSwipeDismissableSceneStrategy
import com.fabiobassi.famigliab.wear.theme.FamigliABWearTheme
import com.fabiobassi.famigliab.wear.ui.AddExpenseRoute
import com.fabiobassi.famigliab.wear.ui.AddPoopRoute
import com.fabiobassi.famigliab.wear.ui.BudgetingRoute
import com.fabiobassi.famigliab.wear.ui.ChrUsageRoute
import com.fabiobassi.famigliab.wear.ui.EditChrKmRoute
import com.fabiobassi.famigliab.wear.ui.HomeRoute
import com.fabiobassi.famigliab.wear.ui.PoopTrackerRoute
import com.fabiobassi.famigliab.wear.ui.screens.AddExpenseScreen
import com.fabiobassi.famigliab.wear.ui.screens.AddPoopScreen
import com.fabiobassi.famigliab.wear.ui.screens.BudgetingScreen
import com.fabiobassi.famigliab.wear.ui.screens.ChrUsageScreen
import com.fabiobassi.famigliab.wear.ui.screens.EditChrKmScreen
import com.fabiobassi.famigliab.wear.ui.screens.HomeScreen
import com.fabiobassi.famigliab.wear.ui.screens.PoopTrackerScreen

class WearMainActivity : ComponentActivity() {

    private val viewModel: WearAppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val ambientModeManager = rememberAmbientModeManager()
            CompositionLocalProvider(LocalAmbientModeManager provides ambientModeManager) {
                FamigliABWearTheme {
                    FamigliABWearApp(viewModel = viewModel)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshConnectionAndSync()
    }
}

@Composable
fun FamigliABWearApp(viewModel: WearAppViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val backStack = rememberNavBackStack(HomeRoute)

    AppScaffold {
        NavDisplay(
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            sceneStrategies = listOf(rememberSwipeDismissableSceneStrategy()),
            entryProvider = entryProvider {
                entry<HomeRoute> {
                    HomeScreen(
                        uiState = uiState,
                        onOpenBudgeting = { backStack.add(BudgetingRoute) },
                        onOpenPoopTracker = { backStack.add(PoopTrackerRoute) },
                        onOpenChrUsage = { backStack.add(ChrUsageRoute) },
                        onQuickAddExpense = { backStack.add(AddExpenseRoute) },
                        onQuickAddPoop = { backStack.add(AddPoopRoute) },
                        onSyncNow = viewModel::syncNow,
                    )
                }

                entry<BudgetingRoute> {
                    BudgetingScreen(
                        monthHeader = uiState.monthHeader,
                        budget = uiState.budget,
                        fabColor = uiState.fabColor,
                        sabColor = uiState.sabColor,
                        onAddExpense = { backStack.add(AddExpenseRoute) },
                    )
                }

                entry<PoopTrackerRoute> {
                    PoopTrackerScreen(
                        poop = uiState.poopTracker,
                        onAddPoop = { backStack.add(AddPoopRoute) },
                    )
                }

                entry<ChrUsageRoute> {
                    ChrUsageScreen(
                        chr = uiState.chrUsage,
                        onLogKm = { backStack.add(EditChrKmRoute) },
                    )
                }

                entry<AddExpenseRoute> {
                    AddExpenseScreen(
                        onSave = { amount, desc, cat, paidBy, dateMillis ->
                            viewModel.addExpense(amount, desc, cat, paidBy, dateMillis)
                            backStack.removeLastOrNull()
                        },
                    )
                }

                entry<AddPoopRoute> {
                    AddPoopScreen(
                        onSave = { date, hour, quality, person ->
                            viewModel.addPoop(date, hour, quality, person)
                            backStack.removeLastOrNull()
                        },
                    )
                }

                entry<EditChrKmRoute> {
                    EditChrKmScreen(
                        chr = uiState.chrUsage,
                        onSave = { week, actualKm ->
                            viewModel.updateChrKm(week, actualKm)
                            backStack.removeLastOrNull()
                        },
                    )
                }
            },
        )

        val curvedTextStyle = ConfirmationDialogDefaults.curvedTextStyle
        val syncedLabel = stringResource(R.string.saved_synced)
        val offlineLabel = stringResource(R.string.saved_offline)
        val failedLabel = stringResource(R.string.save_failed)

        SuccessConfirmationDialog(
            visible = uiState.feedback == WearSyncFeedback.Synced ||
                uiState.feedback == WearSyncFeedback.SavedOffline,
            onDismissRequest = viewModel::dismissFeedback,
            curvedText = {
                confirmationDialogCurvedText(
                    text = if (uiState.feedback == WearSyncFeedback.Synced) syncedLabel else offlineLabel,
                    style = curvedTextStyle,
                )
            },
        )

        FailureConfirmationDialog(
            visible = uiState.feedback == WearSyncFeedback.Failed,
            onDismissRequest = viewModel::dismissFeedback,
            curvedText = {
                confirmationDialogCurvedText(
                    text = failedLabel,
                    style = curvedTextStyle,
                )
            },
        )
    }
}
