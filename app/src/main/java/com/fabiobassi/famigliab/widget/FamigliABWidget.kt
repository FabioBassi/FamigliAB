package com.fabiobassi.famigliab.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.size
import com.fabiobassi.famigliab.MainActivity
import com.fabiobassi.famigliab.R

/**
 * A simple 1x1 widget that navigates to a specific section of the app.
 */
class SingleSectionWidget(private val route: String, private val iconRes: Int) : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            GlanceTheme {
                WidgetContent(route, iconRes)
            }
        }
    }

    @Composable
    private fun WidgetContent(route: String, iconRes: Int) {
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(GlanceTheme.colors.secondaryContainer)
                .cornerRadius(28.dp)
                .clickable(
                    actionStartActivity<MainActivity>(
                        actionParametersOf(
                            NavigationAction.NavigationKey to route
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                provider = ImageProvider(iconRes),
                contentDescription = null,
                modifier = GlanceModifier.size(32.dp),
                colorFilter = ColorFilter.tint(GlanceTheme.colors.onSecondaryContainer)
            )
        }
    }
}

object NavigationAction {
    val NavigationKey = ActionParameters.Key<String>("navigate_to")
}

// Receivers for each section

class BudgetingWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SingleSectionWidget("budgeting", R.drawable.ic_budgeting)
}

class PoopTrackerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SingleSectionWidget("poop_tracker", R.drawable.ic_poop)
}

class MedicationsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SingleSectionWidget("medications", R.drawable.ic_medications)
}

class PasswordsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SingleSectionWidget("passwords", R.drawable.ic_passwords)
}

class MiscellaneousWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SingleSectionWidget("miscellaneous", R.drawable.ic_miscellaneous)
}

class SettingsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SingleSectionWidget("settings", R.drawable.ic_settings)
}
