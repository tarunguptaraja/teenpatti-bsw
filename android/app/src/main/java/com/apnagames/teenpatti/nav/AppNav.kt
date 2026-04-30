package com.apnagames.teenpatti.nav

import android.app.Activity
import android.widget.Toast
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.apnagames.teenpatti.data.BackendConfig
import com.apnagames.teenpatti.data.EngineProvider
import com.apnagames.teenpatti.data.LoginSessionStore
import com.apnagames.teenpatti.data.MissionsApi
import com.apnagames.teenpatti.data.WalletRepository
import com.apnagames.teenpatti.data.ads.AdConfigManager
import com.apnagames.teenpatti.data.ads.AdRewardManager
import com.apnagames.teenpatti.data.ads.InterstitialAdManager
import com.apnagames.teenpatti.data.auth.AuthManager
import com.apnagames.teenpatti.data.auth.AuthTokenStore
import com.apnagames.teenpatti.domain.bot.BotDifficulty
import com.apnagames.teenpatti.domain.model.GameVariation
import com.apnagames.teenpatti.domain.model.TableTierId
import com.apnagames.teenpatti.presentation.MainActivity
import com.apnagames.teenpatti.presentation.dailychallenges.DailyChallengesViewModel
import com.apnagames.teenpatti.presentation.gullak.GullakViewModel
import com.apnagames.teenpatti.presentation.leaderboard.LeaderboardViewModel
import com.apnagames.teenpatti.presentation.profile.ProfileViewModel
import com.apnagames.teenpatti.presentation.referral.ReferralViewModel
import com.apnagames.teenpatti.presentation.shop.ShopViewModel
import com.apnagames.teenpatti.presentation.wallet.WalletViewModel
import com.apnagames.teenpatti.ui.common.AccountBannedDialog
import com.apnagames.teenpatti.ui.dailyreward.DailyRewardRoute
import com.apnagames.teenpatti.ui.gullak.GullakRoute
import com.apnagames.teenpatti.ui.home.HomeRoute
import com.apnagames.teenpatti.ui.home.LastResultsScreen
import com.apnagames.teenpatti.ui.homehub.FreeChipsRoute
import com.apnagames.teenpatti.ui.homehub.HomeHubRoute
import com.apnagames.teenpatti.ui.inbox.InboxRoute
import com.apnagames.teenpatti.ui.inbox.InboxViewModel
import com.apnagames.teenpatti.ui.leaderboard.LeaderboardRoute
import com.apnagames.teenpatti.ui.login.LoginRoute
import com.apnagames.teenpatti.ui.luckycards.LuckyCardsRoute
import com.apnagames.teenpatti.ui.missions.MissionsRoute
import com.apnagames.teenpatti.ui.persona.PersonaRoute
import com.apnagames.teenpatti.ui.privatetable.PrivateTableLobbyRoute
import com.apnagames.teenpatti.ui.profile.ProfileRoute
import com.apnagames.teenpatti.ui.referral.ReferralRoute
import com.apnagames.teenpatti.ui.shop.ShopRoute
import com.apnagames.teenpatti.ui.social.SocialRoute
import com.apnagames.teenpatti.ui.spinwheel.SpinWheelRoute
import com.apnagames.teenpatti.ui.splash.SplashRoute
import com.apnagames.teenpatti.ui.streak.StreakRoute
import com.apnagames.teenpatti.ui.table.TableRoute
import com.apnagames.teenpatti.ui.wallettx.WalletTxRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val APP_DEEP_LINK_SCHEME = "teenpatti"
private const val APP_DEEP_LINK_HOST = "open"

private fun deepLinksFor(vararg paths: String) = paths.map { path ->
    navDeepLink { uriPattern = "$APP_DEEP_LINK_SCHEME://$APP_DEEP_LINK_HOST/$path" }
}

@Composable
fun AppNav() {
    val nav = rememberNavController()
    val backStackEntry by nav.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route.orEmpty()
    val isAuthenticated by AuthTokenStore.authenticated.collectAsState(initial = AuthManager.isAuthenticated)
    val isGameRoute = currentRoute.startsWith("table")
    val isImmersiveRoute =
        isGameRoute || currentRoute == Routes.SPLASH || currentRoute == Routes.LOGIN
    GameScreenSystemUi(isGameRoute = isImmersiveRoute)

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Initialize Remote Config (fetches ad unit IDs), then pre-load all ad formats.
    LaunchedEffect(Unit) {
        AdConfigManager.init()                  // fetch Remote Config ad unit IDs
        AdRewardManager.init(context)           // pre-load rewarded ad
        InterstitialAdManager.init(context)     // pre-load interstitial ad
    }

    // Server connect + guest auth dialog — shown when Teen Patti is tapped without a session.
    val scope = rememberCoroutineScope()
    var showConnectDialog by remember { mutableStateOf(false) }
    var serverUrlInput by remember { mutableStateOf(BackendConfig.httpUrl()) }
    var referralCodeInput by remember { mutableStateOf("") }
    var connectLoading by remember { mutableStateOf(false) }
    var connectError by remember { mutableStateOf<String?>(null) }
    var startupRoutingInProgress by remember { mutableStateOf(false) }
    var showBanDialog by remember { mutableStateOf(false) }
    var currentBanReason by remember { mutableStateOf("") }

    LaunchedEffect(currentRoute, isAuthenticated) {
        if (currentRoute.isBlank()) return@LaunchedEffect
        if (isAuthRequiredRoute(currentRoute) && !isAuthenticated) {
            EngineProvider.clearCachedEngines()
            nav.navigate(Routes.LOGIN) {
                popUpTo(nav.graph.findStartDestination().id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(currentRoute) {
        if (shouldRefreshWalletOnRoute(currentRoute)) {
            // Use stale check: skip if data is < 30 s old to avoid a fetch on every nav tap.
            WalletRepository.refreshIfStale(maxAgeMs = 30_000L)
        }
    }

    DisposableEffect(lifecycleOwner, isAuthenticated) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START && isAuthenticated) {
                // Refresh on app resume only if data is > 60 s old.
                WalletRepository.refreshIfStale(maxAgeMs = 60_000L)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(), contentWindowInsets = WindowInsets(0.dp)
    ) { contentPadding ->
        NavHost(
            navController = nav,
            startDestination = Routes.SPLASH,
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
        ) {
            composable(
                route = Routes.SPLASH, deepLinks = deepLinksFor("splash")
            ) {
                SplashRoute(
                    onFinished = {
                        if (!startupRoutingInProgress) {
                            startupRoutingInProgress = true
                            scope.launch {
                                val validSession = AuthManager.ensureValidSession()
                                if (validSession && AuthTokenStore.isBanned) {
                                    // Authenticated but banned — show blocking dialog on splash.
                                    currentBanReason = AuthTokenStore.banReason
                                    showBanDialog = true
                                    startupRoutingInProgress = false
                                    return@launch
                                }
                                val destination = if (validSession) {
                                    WalletRepository.invalidate()   // clear any stale pre-auth data
                                    WalletRepository.requestRefresh()
                                    Routes.HOME_HUB
                                } else {
                                    Routes.LOGIN
                                }
                                nav.navigate(destination) {
                                    popUpTo(Routes.SPLASH) { inclusive = true }
                                    launchSingleTop = true
                                }
                                startupRoutingInProgress = false
                            }
                        }
                    })
            }

            composable(
                route = Routes.LOGIN, deepLinks = deepLinksFor("login")
            ) {
                LoginRoute(onLoginPlayGames = {
                    if (AuthTokenStore.isBanned) {
                        currentBanReason = AuthTokenStore.banReason
                        showBanDialog = true
                    } else {
                        nav.navigate(Routes.HOME_HUB) {
                            popUpTo(Routes.LOGIN) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }, onLoginFacebook = {
                    LoginSessionStore.markAccepted("facebook")
                    nav.navigate(Routes.HOME_HUB) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                        launchSingleTop = true
                    }
                }, onContinueGuest = {
                    if (AuthTokenStore.isBanned) {
                        currentBanReason = AuthTokenStore.banReason
                        showBanDialog = true
                    } else {
                        LoginSessionStore.markAccepted("guest")
                        nav.navigate(Routes.HOME_HUB) {
                            popUpTo(Routes.LOGIN) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                })
            }

            composable(
                route = Routes.HOME_HUB_WITH_POPUP, arguments = listOf(
                navArgument("popup") {
                    type = NavType.StringType
                    defaultValue = ""
                }), deepLinks = deepLinksFor("home_hub", "home_hub?popup={popup}")) { backStack ->
                val popup = backStack.arguments?.getString("popup").orEmpty()
                LaunchedEffect(popup) {
                    when (popup.trim().lowercase()) {
                        "connect" -> {
                            serverUrlInput = BackendConfig.httpUrl()
                            referralCodeInput = ""
                            connectError = null
                            showConnectDialog = true
                        }

                        else -> Unit
                    }
                }
                HomeHubRoute(
                    onOpenTeenPatti = {
                    if (AuthManager.isAuthenticated) {
                        // Already have a session — go straight in.
                        nav.navigate(Routes.HOME) { launchSingleTop = true }
                    } else {
                        // Need to pick server URL and authenticate first.
                        serverUrlInput = BackendConfig.httpUrl()
                        referralCodeInput = ""
                        connectError = null
                        showConnectDialog = true
                    }
                }, onOpenDailyReward = {
                    nav.navigate(Routes.DAILY_REWARD)
                }, onOpenGoolak = {
                    nav.navigate(Routes.GULLAK)
                }, onOpenMissions = {
                    nav.navigate(Routes.MISSIONS)
                }, onOpenLuckyCards = {
                    nav.navigate(Routes.LUCKY_CARDS)
                }, onOpenLeaderboard = {
                    nav.navigate(Routes.LEADERBOARD)
                }, onOpenWalletTx = {
                    nav.navigate(Routes.WALLET_TX)
                }, onOpenProfile = {
                    nav.navigate(Routes.PROFILE)
                }, onOpenReferral = {
                    nav.navigate(Routes.REFERRAL)
                }, onOpenShop = {
                    nav.navigate(Routes.SHOP)
                }, onOpenStreak = {
                    nav.navigate(Routes.STREAK)
                }, onOpenPersona = {
                    nav.navigate(Routes.PERSONA)
                }, onOpenInbox = {
                    nav.navigate(Routes.INBOX)
                }, onOpenSocial = {
                    nav.navigate(Routes.SOCIAL)
                }, onOpenSpinWheel = {
                    nav.navigate(Routes.SPIN_WHEEL)
                }, onOpenFreeChips = {
                    nav.navigate(Routes.FREE_CHIPS)
                }, initialPopup = popup
                )
            }

            composable(
                route = Routes.FREE_CHIPS,
                deepLinks = deepLinksFor("free_chips"),
                enterTransition = { fadeIn() + slideInHorizontally(initialOffsetX = { it }) },
                exitTransition = { fadeOut() + slideOutHorizontally(targetOffsetX = { it }) }) {
                FreeChipsRoute(onBack = { nav.popBackStack() })
            }

            composable(
                route = Routes.HOME, deepLinks = deepLinksFor("home")
            ) {
                HomeRoute(onPlayTier = { tierId, difficulty ->
                    nav.navigate("table/${tierId.name}/${difficulty.name}")
                }, onAutoMatch = { difficulty ->
                    nav.navigate("table/auto/${difficulty.name}")
                },onAutoMatchVariation = { variation, difficulty ->
                    nav.navigate("table/auto/${variation.id}/${difficulty.name}")
                },
                onLastResults = {
                    nav.navigate(Routes.LAST_RESULTS)
                }, onOpenShop = {
                    nav.navigate(Routes.SHOP)
                }, onPrivateTable = {
                    nav.navigate(Routes.PRIVATE_TABLE_LOBBY)
                })
            }

            composable(
                route = Routes.LAST_RESULTS,
                deepLinks = deepLinksFor("last_results"),
                enterTransition = { fadeIn() + slideInHorizontally(initialOffsetX = { it }) },
                exitTransition = { fadeOut() + slideOutHorizontally(targetOffsetX = { it }) }) {
                LastResultsScreen(onBack = { nav.popBackStack() })
            }

            composable(
                route = Routes.TABLE_WITH_TIER,
                deepLinks = deepLinksFor("table/{tier}/{difficulty}"),
                enterTransition = { fadeIn() + slideInVertically(initialOffsetY = { it }) },
                exitTransition = { fadeOut() + slideOutVertically(targetOffsetY = { it }) }) { backStack ->
                val tierName = backStack.arguments?.getString("tier") ?: "BEGINNER"
                val difficultyName = backStack.arguments?.getString("difficulty") ?: "EASY"
                val tierId = TableTierId.valueOf(tierName)
                val difficulty = BotDifficulty.valueOf(difficultyName)

                TableRoute(tierId = tierId, difficulty = difficulty, onOpenShop = {
                    nav.navigate(Routes.SHOP) { launchSingleTop = true }
                }, onExit = {
                    EngineProvider.clearCachedEngines()
                    WalletRepository.requestRefresh()   // sync balance on HomeHub + Profile
                    nav.navigate(Routes.HOME) {
                        launchSingleTop = true
                        popUpTo(Routes.HOME) { inclusive = false }
                    }
                }, onSwitchTable = {
                    EngineProvider.clearCachedEngines()
                    WalletRepository.requestRefresh()
                    nav.navigate("table/auto/${difficulty.name}") {
                        launchSingleTop = true
                        popUpTo(Routes.HOME) { inclusive = false }
                    }
                })
            }

            // Auto-matchmaking route: server picks the best tier based on player's chip balance.
            composable(
                route = Routes.TABLE_AUTO,
                deepLinks = deepLinksFor("table/auto/{difficulty}"),
                enterTransition = { fadeIn() + slideInVertically(initialOffsetY = { it }) },
                exitTransition = { fadeOut() + slideOutVertically(targetOffsetY = { it }) }) { backStack ->
                val difficultyName = backStack.arguments?.getString("difficulty") ?: "EASY"
                val difficulty = BotDifficulty.valueOf(difficultyName)

                TableRoute(
                    tierId = TableTierId.BEGINNER, // placeholder — server picks the real tier
                    difficulty = difficulty, autoJoin = true, onOpenShop = {
                        nav.navigate(Routes.SHOP) { launchSingleTop = true }
                    }, onExit = {
                        EngineProvider.clearCachedEngines()
                        WalletRepository.requestRefresh()   // sync balance on HomeHub + Profile
                        nav.navigate(Routes.HOME) {
                            launchSingleTop = true
                            popUpTo(Routes.HOME) { inclusive = false }
                        }
                    }, onSwitchTable = {
                        EngineProvider.clearCachedEngines()
                        WalletRepository.requestRefresh()
                        nav.navigate("table/auto/${difficulty.name}") {
                            launchSingleTop = true
                            popUpTo(Routes.HOME) { inclusive = false }
                        }
                    })
            }

        // Variation-aware auto-matchmaking: server picks best tier within the chosen variation.
        composable(
            route = Routes.TABLE_AUTO_VARIATION,
            deepLinks = deepLinksFor("table/auto/{variation}/{difficulty}"),
            enterTransition = { fadeIn() + slideInVertically(initialOffsetY = { it }) },
            exitTransition  = { fadeOut() + slideOutVertically(targetOffsetY = { it }) }
        ) { backStack ->
            val variationId    = backStack.arguments?.getString("variation") ?: "classic"
            val difficultyName = backStack.arguments?.getString("difficulty") ?: "EASY"
            val difficulty     = BotDifficulty.valueOf(difficultyName)

            TableRoute(
                tierId            = TableTierId.BEGINNER, // placeholder — server picks the real tier
                difficulty        = difficulty,
                autoJoin          = true,
                autoJoinVariation = variationId,
                onOpenShop = {
                    nav.navigate(Routes.SHOP) { launchSingleTop = true }
                },
                onExit = {
                    EngineProvider.clearCachedEngines()
                    WalletRepository.requestRefresh()
                    nav.navigate(Routes.HOME) {
                        launchSingleTop = true
                        popUpTo(Routes.HOME) { inclusive = false }
                    }
                },
                onSwitchTable = {
                    EngineProvider.clearCachedEngines()
                    WalletRepository.requestRefresh()
                    nav.navigate("table/auto/$variationId/${difficulty.name}") {
                        launchSingleTop = true
                        popUpTo(Routes.HOME) { inclusive = false }
                    }
                }
            )
        }

            // Private table lobby — host creates or guest joins by code.
            composable(
                route = Routes.PRIVATE_TABLE_LOBBY,
                deepLinks = deepLinksFor("private_table_lobby"),
                enterTransition = { fadeIn() + slideInHorizontally(initialOffsetX = { it }) },
                exitTransition = { fadeOut() + slideOutHorizontally(targetOffsetX = { it }) }) {
                PrivateTableLobbyRoute(onNavigateToTable = { tableId, joinCode, isHost ->
                    nav.navigate("table/private/$tableId/$joinCode/$isHost") {
                        launchSingleTop = true
                    }
                }, onBack = { nav.popBackStack() })
            }

            // Private table game screen.
            composable(
                route = Routes.TABLE_PRIVATE,
                arguments = listOf(
                    navArgument("table_id") { type = NavType.StringType },
                    navArgument("join_code") { type = NavType.StringType },
                    navArgument("is_host") {
                        type = NavType.StringType
                        defaultValue = "false"
                    }),
                enterTransition = { fadeIn() + slideInVertically(initialOffsetY = { it }) },
                exitTransition = { fadeOut() + slideOutVertically(targetOffsetY = { it }) }) { backStack ->
                val tableId = backStack.arguments?.getString("table_id").orEmpty()
                val joinCode = backStack.arguments?.getString("join_code").orEmpty()
                val isHost =
                    backStack.arguments?.getString("is_host").equals("true", ignoreCase = true)

                TableRoute(
                    tierId = TableTierId.BEGINNER,
                    difficulty = BotDifficulty.EASY,
                    privateTableId = tableId,
                    joinCode = joinCode,
                    isHost = isHost,
                    onOpenShop = {
                        nav.navigate(Routes.SHOP) { launchSingleTop = true }
                    },
                    onExit = {
                        EngineProvider.clearCachedEngines()
                        WalletRepository.requestRefresh()
                        nav.navigate(Routes.HOME) {
                            launchSingleTop = true
                            popUpTo(Routes.HOME) { inclusive = false }
                        }
                    })
            }

            composable(
                route = Routes.SHOP,
                deepLinks = deepLinksFor("shop"),
                enterTransition = { fadeIn() + slideInHorizontally(initialOffsetX = { it }) },
                exitTransition = { fadeOut() + slideOutHorizontally(targetOffsetX = { it }) }) { it ->
                val shopEntry = remember(it) { nav.getBackStackEntry(Routes.HOME_HUB_WITH_POPUP) }
                val shopVm: ShopViewModel = viewModel(viewModelStoreOwner = shopEntry)
                ShopRoute(onBack = { nav.popBackStack() }, vm = shopVm)
            }

            composable(
                route = Routes.DAILY_REWARD,
                deepLinks = deepLinksFor("daily_reward"),
                enterTransition = { fadeIn() + slideInHorizontally(initialOffsetX = { it }) },
                exitTransition = { fadeOut() + slideOutHorizontally(targetOffsetX = { it }) }) {
                DailyRewardRoute(onBack = { nav.popBackStack() })
            }

            composable(
                route = Routes.STREAK,
                deepLinks = deepLinksFor("streak"),
                enterTransition = { fadeIn() + slideInHorizontally(initialOffsetX = { it }) },
                exitTransition = { fadeOut() + slideOutHorizontally(targetOffsetX = { it }) }) {
                StreakRoute(onBack = { nav.popBackStack() })
            }

            composable(
                route = Routes.PERSONA,
                deepLinks = deepLinksFor("persona"),
                enterTransition = { fadeIn() + slideInHorizontally(initialOffsetX = { it }) },
                exitTransition = { fadeOut() + slideOutHorizontally(targetOffsetX = { it }) }) {
                PersonaRoute(onBack = { nav.popBackStack() })
            }

            composable(
                route = Routes.INBOX,
                deepLinks = deepLinksFor("inbox"),
                enterTransition = { fadeIn() + slideInHorizontally(initialOffsetX = { it }) },
                exitTransition = { fadeOut() + slideOutHorizontally(targetOffsetX = { it }) }) { it ->
                val inboxEntry = remember(it) { nav.getBackStackEntry(Routes.HOME_HUB_WITH_POPUP) }
                val inboxVm: InboxViewModel = viewModel(viewModelStoreOwner = inboxEntry)
                InboxRoute(
                    onBack = { nav.popBackStack() }, onNavigate = { route ->
                    // CTA route from inbox message (e.g. "leaderboard", "referral")
                    runCatching { nav.navigate(route) { launchSingleTop = true } }
                }, vm = inboxVm
                )
            }

            composable(
                route = Routes.GULLAK,
                deepLinks = deepLinksFor("gullak"),
                enterTransition = { fadeIn() + slideInHorizontally(initialOffsetX = { it }) },
                exitTransition = { fadeOut() + slideOutHorizontally(targetOffsetX = { it }) }) { it ->
                val gullakEntry = remember(it) { nav.getBackStackEntry(Routes.HOME_HUB_WITH_POPUP) }
                val gullakVm: GullakViewModel = viewModel(viewModelStoreOwner = gullakEntry)
                GullakRoute(onBack = { nav.popBackStack() }, vm = gullakVm)
            }

            composable(
                route = Routes.MISSIONS,
                deepLinks = deepLinksFor("missions"),
                enterTransition = { fadeIn() + slideInHorizontally(initialOffsetX = { it }) },
                exitTransition = { fadeOut() + slideOutHorizontally(targetOffsetX = { it }) }) { it ->
                val missionsEntry = remember(it) {
                    nav.getBackStackEntry(Routes.HOME_HUB_WITH_POPUP)
                }
                val missionsVm: DailyChallengesViewModel = viewModel(
                    viewModelStoreOwner = missionsEntry
                )
                MissionsRoute(
                    onBack = { nav.popBackStack() },
                    onPlayGame = { nav.navigate(Routes.HOME) { launchSingleTop = true } },
                    onWatchAd = {
                        val activity = context as? Activity
                        if (activity != null) {
                            AdRewardManager.show(
                                activity = activity, adContext = "missions", onRewarded = { _ ->
                                    // Record the ad-watch event so mission progress updates server-side.
                                    scope.launch(Dispatchers.IO) {
                                        runCatching { MissionsApi.recordEvent("video_watched") }
                                        // Once recorded, refresh the mission state so the progress bar updates.
                                        withContext(Dispatchers.Main) {
                                            missionsVm.notifyProgressUpdated()
                                        }
                                    }
                                    WalletRepository.requestRefresh()
                                },
                                onNoAdReady = {
                                    Toast.makeText(context, "Ad is not available right now", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    },
                    vm = missionsVm
                )
            }

            composable(
                route = Routes.LUCKY_CARDS,
                deepLinks = deepLinksFor("lucky_cards"),
                enterTransition = { fadeIn() + slideInHorizontally(initialOffsetX = { it }) },
                exitTransition = { fadeOut() + slideOutHorizontally(targetOffsetX = { it }) }) {
                LuckyCardsRoute(
                    onBack = { nav.popBackStack() },
                    onWatchAdForDouble = { onCompleted ->
                        val activity = context as? Activity
                        if (activity != null) {
                            AdRewardManager.show(
                                activity = activity,
                                adContext = "lucky_cards",
                                onRewarded = { _ ->
                                    onCompleted()
                                    WalletRepository.requestRefresh()
                                },
                                onNoAdReady = { onCompleted() } // fall back: grant double anyway
                            )
                        } else {
                            onCompleted()
                        }
                    })
            }

            composable(
                route = Routes.LEADERBOARD,
                deepLinks = deepLinksFor("leaderboard"),
                enterTransition = { fadeIn() + slideInHorizontally(initialOffsetX = { it }) },
                exitTransition = { fadeOut() + slideOutHorizontally(targetOffsetX = { it }) }) { it ->
                val leaderboardEntry =
                    remember(it) { nav.getBackStackEntry(Routes.HOME_HUB_WITH_POPUP) }
                val leaderboardVm: LeaderboardViewModel =
                    viewModel(viewModelStoreOwner = leaderboardEntry)
                LeaderboardRoute(onBack = { nav.popBackStack() }, vm = leaderboardVm)
            }

            composable(
                route = Routes.WALLET_TX,
                deepLinks = deepLinksFor("wallet_tx"),
                enterTransition = { fadeIn() + slideInHorizontally(initialOffsetX = { it }) },
                exitTransition = { fadeOut() + slideOutHorizontally(targetOffsetX = { it }) }) {
                WalletTxRoute(onBack = { nav.popBackStack() })
            }

            composable(
                route = Routes.PROFILE,
                deepLinks = deepLinksFor("profile"),
                enterTransition = { fadeIn() + slideInHorizontally(initialOffsetX = { it }) },
                exitTransition = { fadeOut() + slideOutHorizontally(targetOffsetX = { it }) }) { it ->
                val profileEntry =
                    remember(it) { nav.getBackStackEntry(Routes.HOME_HUB_WITH_POPUP) }
                val profileVm: ProfileViewModel = viewModel(viewModelStoreOwner = profileEntry)
                val walletVm: WalletViewModel = viewModel(viewModelStoreOwner = profileEntry)
                ProfileRoute(
                    onBack = { nav.popBackStack() }, vm = profileVm, walletVm = walletVm
                )
            }

            composable(
                route = Routes.REFERRAL,
                deepLinks = deepLinksFor("referral"),
                enterTransition = { fadeIn() + slideInHorizontally(initialOffsetX = { it }) },
                exitTransition = { fadeOut() + slideOutHorizontally(targetOffsetX = { it }) }) { it ->
                val referralEntry =
                    remember(it) { nav.getBackStackEntry(Routes.HOME_HUB_WITH_POPUP) }
                val referralVm: ReferralViewModel = viewModel(viewModelStoreOwner = referralEntry)
                ReferralRoute(onBack = { nav.popBackStack() }, vm = referralVm)
            }

            composable(
                route = Routes.SOCIAL,
                deepLinks = deepLinksFor("social"),
                enterTransition = { fadeIn() + slideInHorizontally(initialOffsetX = { it }) },
                exitTransition = { fadeOut() + slideOutHorizontally(targetOffsetX = { it }) }) {
                SocialRoute(onBack = { nav.popBackStack() })
            }

            composable(
                route = Routes.SPIN_WHEEL,
                deepLinks = deepLinksFor("spin_wheel"),
                enterTransition = { fadeIn() + slideInHorizontally(initialOffsetX = { it }) },
                exitTransition = { fadeOut() + slideOutHorizontally(targetOffsetX = { it }) }) {
                SpinWheelRoute(onBack = { nav.popBackStack() })
            }
        }
    }

    // Connect dialog: shown before first Teen Patti session to set server URL + authenticate.
    if (showConnectDialog) {
        AlertDialog(
            onDismissRequest = { if (!connectLoading) showConnectDialog = false },
            title = { Text("Connect to Server") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = serverUrlInput,
                        onValueChange = { serverUrlInput = it },
                        label = { Text("http://host:port") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = referralCodeInput,
                        onValueChange = { referralCodeInput = it },
                        label = { Text("Referral Code (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Use 10.0.2.2 for emulator, or your LAN IP for a real device",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (connectLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp))
                    }
                    connectError?.let { err ->
                        Text(
                            text = err,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !connectLoading, onClick = {
                        BackendConfig.updateHttpUrl(serverUrlInput)
                        connectLoading = true
                        connectError = null
                        scope.launch {
                            runCatching {
                                AuthManager.ensureGuestLogin(
                                    referralCode = referralCodeInput.trim().ifBlank { null })
                            }.fold(onSuccess = {
                                connectLoading = false
                                showConnectDialog = false
                                referralCodeInput = ""
                                // Signal WalletViewModel (on HomeHub) to re-fetch
                                // now that auth is established.
                                WalletRepository.invalidate()   // clear any stale pre-auth data
                                WalletRepository.requestRefresh()
                                nav.navigate(Routes.HOME) { launchSingleTop = true }
                            }, onFailure = { err ->
                                connectLoading = false
                                connectError = err.message ?: "Connection failed"
                            })
                        }
                    }) { Text("Connect") }
            },
            dismissButton = {
                TextButton(
                    enabled = !connectLoading,
                    onClick = { showConnectDialog = false }) { Text("Cancel") }
            })
    }

    // ── Account-banned overlay — shown above all navigation when user is banned ──
    if (showBanDialog) {
        AccountBannedDialog(reason = currentBanReason)
    }
}

@Composable
private fun GameScreenSystemUi(isGameRoute: Boolean) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = context as? MainActivity ?: return

    DisposableEffect(isGameRoute, activity, view) {
        val controller = WindowInsetsControllerCompat(activity.window, view)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.statusBars())
        if (isGameRoute) {
            controller.hide(WindowInsetsCompat.Type.navigationBars())
        } else {
            controller.show(WindowInsetsCompat.Type.navigationBars())
        }
        onDispose {
            if (isGameRoute) {
                controller.show(WindowInsetsCompat.Type.navigationBars())
            }
        }
    }
}

private fun isAuthRequiredRoute(route: String): Boolean {
    if (route.startsWith("table")) return true
    return route == Routes.HOME || route == Routes.SHOP || route == Routes.DAILY_REWARD || route == Routes.STREAK || route == Routes.GULLAK || route == Routes.MISSIONS || route == Routes.LUCKY_CARDS || route == Routes.LEADERBOARD || route == Routes.WALLET_TX || route == Routes.PROFILE || route == Routes.REFERRAL || route == Routes.PERSONA || route == Routes.SOCIAL || route == Routes.SPIN_WHEEL
}

private fun shouldRefreshWalletOnRoute(route: String): Boolean {
    return route.startsWith(Routes.HOME_HUB) || route == Routes.HOME || route == Routes.PROFILE || route == Routes.SHOP || route == Routes.DAILY_REWARD || route == Routes.STREAK || route == Routes.GULLAK || route == Routes.MISSIONS || route == Routes.LUCKY_CARDS || route == Routes.REFERRAL
}
