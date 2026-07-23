package com.example.myexpenses.feature.main.presentation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.example.myexpenses.core.navigation.graph.analyticsTabGraph
import com.example.myexpenses.core.navigation.graph.homeTabGraph
import com.example.myexpenses.core.navigation.graph.settingsTabGraph
import com.example.myexpenses.core.navigation.ext.navigateToDetail
import com.example.myexpenses.core.navigation.ext.navigateToTab
import com.example.myexpenses.core.navigation.route.Graph
import com.example.myexpenses.core.navigation.route.TopLevel
import com.example.myexpenses.core.ui.theme.AppColors
import com.example.myexpenses.core.ui.theme.BgBase

/**
 * Owns the inner NavController + BottomNavBar.
 * Detail navigation always goes via rootNavController, pushing the detail onto
 * the ROOT back stack — which removes MainScreen from composition entirely and
 * makes the BottomBar disappear structurally (no show/hide hacks needed).
 */
@Composable
fun MainScreen(rootNavController: NavHostController){

    val innerNavController = rememberNavController()

    // Box overlay: glass nav bar floats *above* the content area. The
    // InnerNavHost fills the full screen height — content scrolls behind the
    // bar visually. Each screen handles its own bottom contentPadding via
    // the [BottomNavBarReservedHeight] constant + its own
    // WindowInsets.navigationBars handling so the last list item is always
    // accessible (not trapped under the bar).
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)){
        InnerNavHost(
            innerNavController = innerNavController,
            rootNavController = rootNavController,
            modifier = Modifier.fillMaxSize(),
        )
        BottomNavBar(
            modifier = Modifier.align(Alignment.BottomCenter),
            navController = innerNavController,
            onTabSelected = {item ->
                innerNavController.navigateToTab(item)
            }
        )
    }
}

@Composable
private fun InnerNavHost(
    innerNavController: NavHostController,
    rootNavController: NavHostController,
    modifier: Modifier = Modifier){

    NavHost(
        navController = innerNavController,
        startDestination = Graph.HomeTab.route,
        modifier = modifier.background(BgBase),
        // Tab switches snap instantly — no enter/exit transitions. The 220ms
        // cross-fade we had before caused a visible "flash" on the first visit
        // to a tab: during the fade-through, the just-composed screen hadn't
        // rendered content yet, so the NavHost's BgBase bled through at the
        // alpha cross-over. Snap kills the bleed and feels snappier — which is
        // also the standard pattern for bottom-nav tabs (Material, iOS, etc).
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None }) {
        homeTabGraph(
            innerNavController = innerNavController,
            onNavigateToDetail = { id ->
                rootNavController.navigateToDetail(TopLevel.HomeDetail.createRoute(id))
            },
            onNavigateToAllTransactions = {
                rootNavController.navigateToDetail(TopLevel.AllTransactions.route)
            },
            onNavigateToEditProfile = {
                // Profile edit lives at root level as SettingsDetail("profile") —
                // same destination the Settings screen routes to. Reused so we
                // don't end up with two implementations to keep in sync.
                rootNavController.navigateToDetail(TopLevel.SettingsDetail.createRoute("profile"))
            },
            onNavigateToPendingSms = {
                rootNavController.navigateToDetail(TopLevel.PendingSms.route)
            },
        )

        analyticsTabGraph(
            innerNavController = innerNavController,
            onNavigateToCategoryDetail = { groupId ->
                rootNavController.navigateToDetail(TopLevel.CategoryDetail.createRoute(groupId))
            }
        )

        settingsTabGraph(
            innerNavController = innerNavController,
            onNavigateToDetail = { key ->
                rootNavController.navigateToDetail(TopLevel.SettingsDetail.createRoute(key))
            }
        )
    }
}
