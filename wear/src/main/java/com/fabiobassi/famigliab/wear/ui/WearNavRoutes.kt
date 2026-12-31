package com.fabiobassi.famigliab.wear.ui

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute : NavKey

@Serializable
data object BudgetingRoute : NavKey

@Serializable
data object PoopTrackerRoute : NavKey

@Serializable
data object ChrUsageRoute : NavKey

@Serializable
data object CalendarRoute : NavKey

@Serializable
data object AddExpenseRoute : NavKey

@Serializable
data object AddPoopRoute : NavKey

@Serializable
data object EditChrKmRoute : NavKey
