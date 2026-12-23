package com.example.ui.admin

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.example.MainActivity
import com.example.R
import com.example.data.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.data.TournamentRepository
import com.example.data.TournamentStatus
import com.example.data.TxStatus
import com.example.data.TxType
import com.example.data.UiState
import com.example.data.signOutUser
import com.example.ui.components.AnimatedSplashScreen
import com.example.ui.components.MetricChip
import com.example.ui.components.RefreshIconButton
import com.example.ui.theme.AdminCyan
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.EsewaGreen
import com.example.ui.theme.FireOrange
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private data class AdminNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val adminTabs = listOf(
    AdminNavTab("overview", "Stats", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    AdminNavTab("rooms", "Rooms", Icons.Rounded.SportsEsports, Icons.Outlined.SportsEsports),
    AdminNavTab("payments", "eSewa", Icons.Rounded.Payments, Icons.Outlined.Payments),
    AdminNavTab("players", "Users", Icons.Rounded.People, Icons.Outlined.People),
    AdminNavTab("settings", "Config", Icons.Rounded.Settings, Icons.Outlined.Settings)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminApp(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val vm: AdminViewModel = viewModel(
        key = "admin_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                AdminViewModel(TournamentRepository(db), currentUserId)
            }
        }
    )

    val accessState by vm.accessState.collectAsStateWithLifecycle()

    when (accessState) {
        AdminAccessState.Checking -> {
            AnimatedSplashScreen(
                title = "FIRE ADMIN",
                subtitle = "Verifying admin permissions...",
                isAdmin = true
            )
            return
        }
        AdminAccessState.Denied -> {
            val signedEmail = Firebase.auth.currentUser?.email ?: "Unknown"
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBg)
                    .padding(24.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = LiveCrimson, modifier = Modifier.size(48.dp))
                        Text("ADMIN ACCESS DENIED", style = MaterialTheme.typography.headlineSmall, color = LiveCrimson)
                        Text(
                            text = "Signed in as:\n$signedEmail\n\nOnly authorized admin Google accounts ($BOOTSTRAPPED_ADMIN_EMAIL or accounts added under /admins) can open Fire Admin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = {
                                context.startActivity(Intent(context, MainActivity::class.java))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = FireOrange),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("OPEN PLAYER APP", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { signOutUser(credentialManager, scope) },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Switch Google Account")
                        }
                    }
                }
            }
            return
        }
        AdminAccessState.Authorized -> Unit
    }

    val tournamentsState by vm.tournaments.collectAsStateWithLifecycle()
    val txState by vm.allTransactions.collectAsStateWithLifecycle()
    val usersState by vm.allUsers.collectAsStateWithLifecycle()
    val appSettings by vm.appSettings.collectAsStateWithLifecycle()
    val rosterState by vm.rosterParticipants.collectAsStateWithLifecycle()
    val isRefreshing by vm.isRefreshing.collectAsStateWithLifecycle()
    val isBusy by vm.busyAction.collectAsStateWithLifecycle()

    LaunchedEffect(vm) {
        vm.events.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: "overview"

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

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
                    Text("FIRE ADMIN", style = MaterialTheme.typography.titleLarge, color = AdminCyan)
                },
                actions = {
                    RefreshIconButton(isRefreshing = isRefreshing, onClick = { vm.refreshAll() })
                    IconButton(
                        onClick = {
                            context.startActivity(Intent(context, MainActivity::class.java))
                        }
                    ) {
                        Icon(Icons.Rounded.SportsEsports, contentDescription = "Open Player App", tint = FireOrange)
                    }
                    IconButton(onClick = { signOutUser(credentialManager, scope) }) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Sign out", tint = TextSecondary)
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = ObsidianSurface) {
                adminTabs.forEach { tab ->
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
                        label = { Text(tab.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AdminCyan,
                            selectedTextColor = AdminCyan,
                            indicatorColor = AdminCyan.copy(alpha = 0.16f),
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted
                        ),
                        modifier = Modifier.testTag("admin_nav_${tab.route}")
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "overview",
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable("overview") {
                val tList = (tournamentsState as? UiState.Success)?.data.orEmpty()
                val txList = (txState as? UiState.Success)?.data.orEmpty()
                val uList = (usersState as? UiState.Success)?.data.orEmpty()
                val pendingDep = txList.count { it.typeEnum == TxType.DEPOSIT && it.statusEnum == TxStatus.PENDING }
                val pendingWdr = txList.count { it.typeEnum == TxType.WITHDRAW && it.statusEnum == TxStatus.PENDING }
                val openRooms = tList.count { it.statusEnum == TournamentStatus.OPEN || it.statusEnum == TournamentStatus.LIVE }
                val totalUserFunds = uList.sumOf { it.totalBalance }

                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = { vm.refreshAll() },
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize().background(ObsidianBg)
                    ) {
                        item {
                            Text("CONTROL DASHBOARD", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                            Text("Connected live to Fire Arena NP Player App", style = MaterialTheme.typography.bodySmall, color = AdminCyan)
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                MetricChip("Active Rooms", "$openRooms", AdminCyan, Modifier.weight(1f))
                                MetricChip("Total Players", "${uList.size}", TextPrimary, Modifier.weight(1f))
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                MetricChip("Pending Dep", "$pendingDep", EsewaGreen, Modifier.weight(1f))
                                MetricChip("Pending Wdr", "$pendingWdr", ChampionshipGold, Modifier.weight(1f))
                            }
                        }
                        item {
                            MetricChip(
                                label = "Total Player Wallet Liability",
                                value = "Rs. $totalUserFunds",
                                valueColor = EsewaGreen,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ObsidianCard,
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
                                    Text("QUICK ACTIONS", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Button(
                                        onClick = { navigateToTab("rooms") },
                                        colors = ButtonDefaults.buttonColors(containerColor = AdminCyan, contentColor = ObsidianBg),
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) {
                                        Text("CREATE / MANAGE CUSTOM ROOMS", fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = { navigateToTab("payments") },
                                        border = BorderStroke(1.dp, EsewaGreen),
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) {
                                        Text("REVIEW ESEWA REQUESTS (${pendingDep + pendingWdr})", color = EsewaGreen, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = { navigateToTab("settings") },
                                        border = BorderStroke(1.dp, ChampionshipGold),
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) {
                                        Text("SUPPORT WHATSAPP: ${appSettings.supportWhatsapp}", color = ChampionshipGold, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            composable("rooms") {
                AdminRoomsScreen(
                    tournamentsState = tournamentsState,
                    rosterState = rosterState,
                    defaultGlobalRules = appSettings.globalGameRules,
                    isRefreshing = isRefreshing,
                    isBusy = isBusy,
                    onRefresh = { vm.refreshAll() },
                    onSaveTournament = { t, id, done -> vm.saveTournament(t, id, done) },
                    onStatusChange = { id, status -> vm.updateTournamentStatus(id, status) },
                    onReleaseCredentials = { tid, rid, pass, note, done ->
                        vm.releaseRoomCredentials(tid, rid, pass, note, done)
                    },
                    onDeleteTournament = { vm.deleteTournament(it) },
                    onSelectRosterTournament = { vm.selectRosterTournament(it) },
                    onAwardParticipant = { t, p, k, pl, pr, w, done ->
                        vm.awardParticipant(t, p, k, pl, pr, w, done)
                    }
                )
            }
            composable("payments") {
                AdminPaymentsScreen(
                    transactionsState = txState,
                    isRefreshing = isRefreshing,
                    isBusy = isBusy,
                    onRefresh = { vm.refreshAll() },
                    onProcessTransaction = { id, approve, note ->
                        vm.processTransaction(id, approve, note)
                    }
                )
            }
            composable("players") {
                AdminPlayersScreen(
                    usersState = usersState,
                    isRefreshing = isRefreshing,
                    isBusy = isBusy,
                    onRefresh = { vm.refreshAll() },
                    onAdjustWallet = { u, isDep, isCredit, amt, reason, done ->
                        vm.adjustUserWallet(u, isDep, isCredit, amt, reason, done)
                    },
                    onToggleBan = { vm.toggleUserBan(it) }
                )
            }
            composable("settings") {
                AdminSettingsScreen(
                    settings = appSettings,
                    isRefreshing = isRefreshing,
                    isBusy = isBusy,
                    onRefresh = { vm.refreshAll() },
                    onSave = { vm.saveAppSettings(it) }
                )
            }
        }
    }
}
