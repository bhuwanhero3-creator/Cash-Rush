package com.example.ui.player

import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.AdminActivity
import com.example.R
import com.example.data.Tournament
import com.example.data.TournamentRepository
import com.example.data.UiState
import com.example.data.signOutUser
import com.example.ui.components.RefreshIconButton
import com.example.ui.components.WalletBalancePill
import com.example.ui.theme.FireOrange
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.google.firebase.firestore.FirebaseFirestore

private data class PlayerNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val playerTabs = listOf(
    PlayerNavTab("arena", "Arena", Icons.Rounded.SportsEsports, Icons.Outlined.SportsEsports),
    PlayerNavTab("matches", "My Rooms", Icons.Rounded.EmojiEvents, Icons.Outlined.EmojiEvents),
    PlayerNavTab("wallet", "Wallet", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    PlayerNavTab("support", "Support", Icons.Rounded.SupportAgent, Icons.Outlined.SupportAgent),
    PlayerNavTab("profile", "Profile", Icons.Rounded.Person, Icons.Outlined.Person)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerApp(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val vm: PlayerViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                PlayerViewModel(TournamentRepository(db), currentUserId)
            }
        }
    )

    val profileState by vm.userProfile.collectAsStateWithLifecycle()
    val userProfile = (profileState as? UiState.Success)?.data
    val appSettings by vm.appSettings.collectAsStateWithLifecycle()
    val tournamentsState by vm.tournaments.collectAsStateWithLifecycle()
    val joinedMatchesState by vm.joinedMatches.collectAsStateWithLifecycle()
    val transactionsState by vm.transactions.collectAsStateWithLifecycle()
    val isRefreshing by vm.isRefreshing.collectAsStateWithLifecycle()
    val isBusy by vm.busyAction.collectAsStateWithLifecycle()
    val isAdmin by vm.isAdmin.collectAsStateWithLifecycle()
    val roomSecrets by vm.roomSecretCache.collectAsStateWithLifecycle()
    val secretLoadingIds by vm.secretLoadingIds.collectAsStateWithLifecycle()

    var selectedTournament by remember { mutableStateOf<Tournament?>(null) }

    LaunchedEffect(vm) {
        vm.events.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: "arena"

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = ObsidianBg,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = ObsidianSurface,
                        titleContentColor = TextPrimary
                    ),
                    title = {
                        Text(
                            text = "FIRE ARENA NP",
                            style = MaterialTheme.typography.titleLarge,
                            color = FireOrange,
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    actions = {
                        RefreshIconButton(
                            isRefreshing = isRefreshing,
                            onClick = { vm.refreshAll() }
                        )
                        WalletBalancePill(
                            balance = userProfile?.totalBalance ?: 0L,
                            onClick = { navigateToTab("wallet") },
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = ObsidianSurface) {
                        playerTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = FireOrange,
                                    selectedTextColor = FireOrange,
                                    indicatorColor = FireOrange.copy(alpha = 0.16f),
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = ObsidianSurface) {
                        playerTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize()
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = "arena",
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp)
                    ) {
                        composable("arena") {
                            ArenaScreen(
                                tournamentsState = tournamentsState,
                                joinedMatchesState = joinedMatchesState,
                                appSettings = appSettings,
                                isRefreshing = isRefreshing,
                                onRefresh = { vm.refreshAll() },
                                onSelectTournament = { selectedTournament = it },
                                onOpenWallet = { navigateToTab("wallet") },
                                onOpenMatches = { navigateToTab("matches") },
                                onOpenSupport = { navigateToTab("support") }
                            )
                        }
                        composable("matches") {
                            MyMatchesScreen(
                                joinedMatchesState = joinedMatchesState,
                                roomSecrets = roomSecrets,
                                loadingSecretIds = secretLoadingIds,
                                isRefreshing = isRefreshing,
                                onRefresh = { vm.refreshAll() },
                                onLoadSecret = { vm.loadRoomSecret(it) }
                            )
                        }
                        composable("wallet") {
                            WalletScreen(
                                userProfile = userProfile,
                                transactionsState = transactionsState,
                                appSettings = appSettings,
                                isRefreshing = isRefreshing,
                                isBusy = isBusy,
                                onRefresh = { vm.refreshAll() },
                                onSubmitDeposit = { amt, sender, ref, done ->
                                    vm.submitDeposit(amt, sender, ref, done)
                                },
                                onSubmitWithdraw = { amt, receiver, available, done ->
                                    vm.submitWithdraw(amt, receiver, available, done)
                                }
                            )
                        }
                        composable("support") {
                            SupportScreen(
                                appSettings = appSettings,
                                userDisplayName = userProfile?.displayName ?: "Player",
                                isRefreshing = isRefreshing,
                                onRefresh = { vm.refreshAll() }
                            )
                        }
                        composable("profile") {
                            ProfileScreen(
                                userProfile = userProfile,
                                isAdmin = isAdmin,
                                isRefreshing = isRefreshing,
                                isBusy = isBusy,
                                onRefresh = { vm.refreshAll() },
                                onSaveProfile = { name, ign, ffUid, esewa ->
                                    vm.saveProfile(name, ign, ffUid, esewa)
                                },
                                onOpenAdminApp = {
                                    context.startActivity(Intent(context, AdminActivity::class.java))
                                },
                                onSignOut = {
                                    signOutUser(credentialManager, scope)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    selectedTournament?.let { t ->
        val latestTournament = (tournamentsState as? UiState.Success)?.data
            ?.firstOrNull { it.id == t.id } ?: t
        val joinedList = (joinedMatchesState as? UiState.Success)?.data ?: emptyList()
        val matched = joinedList.firstOrNull { it.tournamentId == t.id }

        RoomDetailSheet(
            tournament = latestTournament,
            globalRules = appSettings.globalGameRules,
            userProfile = userProfile,
            isJoined = matched != null,
            joinedSlot = matched?.slotNumber,
            roomSecret = roomSecrets[t.id],
            isLoadingSecret = secretLoadingIds.contains(t.id),
            isBusy = isBusy,
            onDismiss = { selectedTournament = null },
            onJoin = { ign, ffUid ->
                vm.joinTournament(t.id, ign, ffUid) {
                    vm.loadRoomSecret(t.id)
                }
            },
            onRevealSecret = { vm.loadRoomSecret(t.id) },
            onOpenWallet = {
                selectedTournament = null
                navigateToTab("wallet")
            }
        )
    }
}
