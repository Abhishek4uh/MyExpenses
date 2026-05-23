package com.example.myexpenses

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.example.myexpenses.core.navigation.graph.RootNavGraph
import com.example.myexpenses.core.navigation.route.DEEP_LINK_SCHEME
import com.example.myexpenses.core.navigation.route.Graph
import com.example.myexpenses.core.navigation.route.TopLevel
import com.example.myexpenses.core.ui.theme.MyExpensesTheme
import com.example.myexpenses.widget.ACTION_WIDGET_ADD_TX
import com.example.myexpenses.widget.ACTION_WIDGET_OPEN_HOME
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    //Replayed inside the composable so we can drive the NavController. Carries
    //widget custom actions on cold + warm, and URI deep links on warm only —
    //cold URI deep links are auto-routed by NavHost via composable deepLinks.
    private val pendingIntent = MutableStateFlow<IntentRequest?>(null)
    // Decided once in onCreate. Drives the NavHost's startDestination so a
    // deep-link cold launch skips Splash entirely: the user lands on Main
    // (with the target pushed on top), back lands on Home, then exits.
    private var coldStartedFromDeepLink = false

    private sealed interface IntentRequest {
        data class WidgetAction(val action: String) : IntentRequest
        data class UriDeepLink(val intent: Intent) : IntentRequest
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Skip dispatch on recreation (rotation, theme change, process restore).
        // Replaying the launch intent on rotation would re-fire the widget
        // action on top of whichever screen the user has since navigated to.
        val isFreshLaunch = savedInstanceState == null
        coldStartedFromDeepLink = isFreshLaunch && isDeepLinkLaunch(intent)
        if (isFreshLaunch) capture(intent, isCold = true)

        setContent {
            MyExpensesTheme {
                val navController = rememberNavController()
                val pending by pendingIntent.collectAsState()
                LaunchedEffect(pending) {
                    val request = pending ?: return@LaunchedEffect
                    // Wait until Splash has handed off before touching the
                    // back stack. No-op on deep-link cold start where
                    // startDestination is already Main.
                    snapshotFlow {
                        navController.currentDestination?.route
                    }.filterNotNull().first {
                        it != TopLevel.Splash.route
                    }
                    route(navController, request)
                    pendingIntent.value = null
                }

                RootNavGraph(
                    navController = navController,
                    startDestination = if (coldStartedFromDeepLink){
                        Graph.Main.route
                    }
                    else {
                        TopLevel.Splash.route
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        capture(intent, isCold = false)
    }

    private fun isDeepLinkLaunch(intent: Intent?): Boolean {
        val action = intent?.action ?: return false
        return when (action) {
            ACTION_WIDGET_OPEN_HOME, ACTION_WIDGET_ADD_TX -> true
            Intent.ACTION_VIEW -> intent.data?.scheme == DEEP_LINK_SCHEME
            else -> false
        }
    }

    private fun capture(intent: Intent?, isCold: Boolean) {
        when (intent?.action) {
            ACTION_WIDGET_OPEN_HOME, ACTION_WIDGET_ADD_TX ->
                pendingIntent.value = IntentRequest.WidgetAction(intent.action!!)
            Intent.ACTION_VIEW -> {
                // Cold-start URI deep links are handled by NavHost's deepLink
                // wiring on first composition (with our forced Main startDest,
                // the synthetic stack is [Main, target]). Only warm intents
                // need us to relay manually.
                if (!isCold && intent.data?.scheme == DEEP_LINK_SCHEME) {
                    pendingIntent.value = IntentRequest.UriDeepLink(intent)
                }
            }
        }
    }

    /**
     * Apply the target on top of the existing back stack — never clear it.
     * Cold deep-link: stack is just [Main], so result is [Main, Target] and
     * back lands on Home then exits. Warm: existing entries are preserved, so
     * back returns to the user's previous screen.
     */
    private fun route(nav: NavHostController, request: IntentRequest) {
        when (request) {
            is IntentRequest.WidgetAction -> when (request.action) {
                ACTION_WIDGET_OPEN_HOME ->
                    // Target IS Home — collapse any detail screens above Main.
                    nav.popBackStack(Graph.Main.route, inclusive = false)
                ACTION_WIDGET_ADD_TX ->
                    nav.navigate(TopLevel.HomeDetail.createRoute("new")) {
                        launchSingleTop = true
                    }
            }
            is IntentRequest.UriDeepLink ->
                nav.handleDeepLink(request.intent)
        }
    }
}
