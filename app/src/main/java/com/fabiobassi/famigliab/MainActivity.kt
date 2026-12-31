package com.fabiobassi.famigliab

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AirlineSeatLegroomNormal
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.createGraph
import com.fabiobassi.famigliab.ui.components.FOLDABLE_WIDE_BREAKPOINT
import com.fabiobassi.famigliab.ui.features.budgeting.BudgetingScreen
import com.fabiobassi.famigliab.ui.features.calendar.PersonalCalendarScreen
import com.fabiobassi.famigliab.ui.features.miscellaneus.MiscellaneousScreenContainer
import com.fabiobassi.famigliab.ui.features.poop_tracker.PoopTrackerScreenContainer
import com.fabiobassi.famigliab.ui.features.settings.SettingsScreen
import com.fabiobassi.famigliab.ui.theme.FamigliABTheme
import com.fabiobassi.famigliab.wearsync.WearSyncManager
import com.fabiobassi.famigliab.widget.CalendarAgendaWidget
import com.fabiobassi.famigliab.widget.CalendarMonthWidget
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    
    private var navigateToState by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        navigateToState = intent.getStringExtra("navigate_to")
        setContent {
            FamigliABTheme {
                MainScreen(initialPageRoute = navigateToState)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        WearSyncManager.pushSnapshotAsync(applicationContext)
        CalendarAgendaWidget.triggerUpdateAsync(applicationContext)
        CalendarMonthWidget.triggerUpdateAsync(applicationContext)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        navigateToState = intent.getStringExtra("navigate_to")
    }
}

sealed class NavItem(val titleResId: Int, val icon: ImageVector, val route: String) {
    object Settings : NavItem(R.string.settings, Icons.Default.Settings, "settings")
    object Budgeting : NavItem(R.string.budgeting, Icons.Default.Analytics, "budgeting")
    object Calendar : NavItem(R.string.calendar_section_title, Icons.Default.CalendarMonth, "calendar")
    object PoopTracker : NavItem(R.string.poop_tracker, Icons.Default.AirlineSeatLegroomNormal, "poop_tracker")
    object Miscellaneous : NavItem(R.string.miscellaneous, Icons.Default.Apps, "miscellaneous")
}

@Composable
fun MainScreen(initialPageRoute: String? = null) {
    val items = listOf(
        NavItem.Settings,
        NavItem.Budgeting,
        NavItem.Calendar,
        NavItem.PoopTracker,
        NavItem.Miscellaneous
    )

    val navController = rememberNavController()

    // Initialize the navigation graph
    navController.graph = remember(items) {
        navController.createGraph(startDestination = items[1].route) {
            items.forEach { item ->
                composable(item.route) {
                    // Empty because UI is handled by HorizontalPager
                }
            }
        }
    }

    val scope = rememberCoroutineScope()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    
    val lazyListState = rememberLazyListState()
    
    val initialPageIndex = remember {
        val index = items.indexOfFirst { it.route == initialPageRoute }
        if (index != -1) index else 1
    }
    val pagerState = rememberPagerState(initialPage = initialPageIndex, pageCount = { items.size })

    // Handle deep link / widget navigation after initial composition
    LaunchedEffect(initialPageRoute) {
        if (initialPageRoute != null) {
            val index = items.indexOfFirst { it.route == initialPageRoute }
            if (index != -1 && index != pagerState.currentPage) {
                pagerState.animateScrollToPage(index)
            }
        }
    }

    // Synchronize Pager with Navigation
    LaunchedEffect(pagerState.currentPage) {
        val targetRoute = items[pagerState.currentPage].route
        if (currentRoute != targetRoute) {
            navController.navigate(targetRoute) {
                popUpTo(navController.graph.startDestinationId) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    // Synchronize Navigation with Pager
    LaunchedEffect(currentRoute) {
        val index = items.indexOfFirst { it.route == currentRoute }
        if (index != -1 && index != pagerState.currentPage) {
            pagerState.animateScrollToPage(index)
        }
    }

    // Scroll the pill list when the pager changes
    LaunchedEffect(pagerState.currentPage) {
        lazyListState.animateScrollToItem(pagerState.currentPage)
    }

    val currentNavItem = items.getOrElse(pagerState.currentPage) { NavItem.Budgeting }

    Scaffold { innerPadding ->
        MainNavigationShell(
            items = items,
            selectedItem = currentNavItem,
            selectedRoute = currentRoute,
            lazyListState = lazyListState,
            topInsetPadding = innerPadding.calculateTopPadding(),
            onItemClick = { index, selected ->
                if (!selected) {
                    scope.launch {
                        pagerState.animateScrollToPage(index)
                    }
                }
            }
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 1
            ) { page ->
                val screenPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding())
                when (items[page]) {
                    NavItem.Settings -> SettingsScreen(screenPadding)
                    NavItem.Budgeting -> BudgetingScreen(screenPadding)
                    NavItem.Calendar -> PersonalCalendarScreen(screenPadding)
                    NavItem.PoopTracker -> PoopTrackerScreenContainer(screenPadding)
                    NavItem.Miscellaneous -> MiscellaneousScreenContainer(screenPadding)
                }
            }
        }
    }
}

@Composable
private fun MainNavigationShell(
    items: List<NavItem>,
    selectedItem: NavItem,
    selectedRoute: String?,
    lazyListState: androidx.compose.foundation.lazy.LazyListState,
    topInsetPadding: androidx.compose.ui.unit.Dp,
    onItemClick: (index: Int, alreadySelected: Boolean) -> Unit,
    content: @Composable () -> Unit
) {
    val targetHeaderBase = when (selectedItem) {
        NavItem.Settings -> MaterialTheme.colorScheme.secondaryContainer
        NavItem.Budgeting -> MaterialTheme.colorScheme.primaryContainer
        NavItem.Calendar -> MaterialTheme.colorScheme.tertiaryContainer
        NavItem.PoopTracker -> MaterialTheme.colorScheme.secondaryContainer
        NavItem.Miscellaneous -> MaterialTheme.colorScheme.primaryContainer
    }
    val targetHeaderAccent = when (selectedItem) {
        NavItem.Settings -> MaterialTheme.colorScheme.secondary
        NavItem.Budgeting -> MaterialTheme.colorScheme.primary
        NavItem.Calendar -> MaterialTheme.colorScheme.tertiary
        NavItem.PoopTracker -> MaterialTheme.colorScheme.secondary
        NavItem.Miscellaneous -> MaterialTheme.colorScheme.primary
    }
    val headerBaseColor by animateColorAsState(
        targetValue = targetHeaderBase,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "headerBase"
    )
    val headerAccentColor by animateColorAsState(
        targetValue = targetHeaderAccent,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "headerAccent"
    )
    val headerTopColor = lerp(headerBaseColor, headerAccentColor, 0.22f)
    val headerBrush = Brush.verticalGradient(
        colors = listOf(headerTopColor, headerBaseColor)
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(headerBrush)
    ) {
        val isWide = maxWidth >= FOLDABLE_WIDE_BREAKPOINT

        Column(modifier = Modifier.fillMaxSize()) {
            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = topInsetPadding + 8.dp,
                            bottom = 10.dp,
                            start = 20.dp,
                            end = 20.dp
                        ),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEachIndexed { index, item ->
                        val selected = selectedRoute == item.route
                        PillNavigationItem(
                            item = item,
                            selected = selected,
                            onClick = { onItemClick(index, selected) }
                        )
                    }
                }
            } else {
                LazyRow(
                    state = lazyListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = topInsetPadding + 8.dp, bottom = 10.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    itemsIndexed(items) { index, item ->
                        val selected = selectedRoute == item.route
                        PillNavigationItem(
                            item = item,
                            selected = selected,
                            onClick = { onItemClick(index, selected) }
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                shadowElevation = 0.dp,
                content = content
            )
        }
    }
}

@Composable
fun PillNavigationItem(
    item: NavItem,
    selected: Boolean,
    onClick: () -> Unit
) {
    val selectedBgColor = when (item) {
        NavItem.Settings, NavItem.PoopTracker -> MaterialTheme.colorScheme.secondary
        NavItem.Budgeting, NavItem.Miscellaneous -> MaterialTheme.colorScheme.primary
        NavItem.Calendar -> MaterialTheme.colorScheme.tertiary
    }
    val selectedContentColor = when (item) {
        NavItem.Settings, NavItem.PoopTracker -> MaterialTheme.colorScheme.onSecondary
        NavItem.Budgeting, NavItem.Miscellaneous -> MaterialTheme.colorScheme.onPrimary
        NavItem.Calendar -> MaterialTheme.colorScheme.onTertiary
    }

    val unselectedBgColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
    val unselectedContentColor = MaterialTheme.colorScheme.onSurface

    val backgroundColor by animateColorAsState(
        targetValue = if (selected) selectedBgColor else unselectedBgColor,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pillBackground"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) selectedContentColor else unselectedContentColor,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pillContent"
    )
    val horizontalPadding by animateDpAsState(
        targetValue = if (selected) 16.dp else 12.dp,
        label = "pillPadding"
    )
    val height by animateDpAsState(
        targetValue = if (selected) 42.dp else 38.dp,
        label = "pillHeight"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = backgroundColor,
        contentColor = contentColor,
        border = if (selected) {
            null
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
        },
        modifier = Modifier.height(height)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = horizontalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                modifier = Modifier.size(if (selected) 20.dp else 17.dp)
            )
            Text(
                text = stringResource(id = item.titleResId),
                fontSize = if (selected) 15.sp else 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                style = MaterialTheme.typography.titleSmall
            )
        }
    }
}

@Preview(name = "Main Header Light", showBackground = true, heightDp = 160)
@Preview(name = "Main Header Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true, heightDp = 160)
@Preview(name = "Main Header Foldable 4:3", showBackground = true, widthDp = 800, heightDp = 160)
@Composable
fun MainScreenPreview() {
    val items = listOf(
        NavItem.Settings,
        NavItem.Budgeting,
        NavItem.Calendar,
        NavItem.PoopTracker,
        NavItem.Miscellaneous
    )
    FamigliABTheme(dynamicColor = false) {
        MainNavigationShell(
            items = items,
            selectedItem = NavItem.Budgeting,
            selectedRoute = NavItem.Budgeting.route,
            lazyListState = rememberLazyListState(),
            topInsetPadding = 12.dp,
            onItemClick = { _, _ -> }
        ) {}
    }
}
