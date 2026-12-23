package com.example.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppSettings
import com.example.data.JoinedMatch
import com.example.data.Tournament
import com.example.data.TournamentMode
import com.example.data.TournamentStatus
import com.example.data.UiState
import com.example.ui.components.ArenaQuickActionTile
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.MetricChip
import com.example.ui.components.ModePill
import com.example.ui.components.ShimmerLoadingList
import com.example.ui.components.StatusPill
import com.example.ui.theme.AdminCyan
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.EsewaGreen
import com.example.ui.theme.FireOrange
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WhatsAppGreen

private enum class ArenaStatusTab(val label: String) {
    ALL("All"),
    OPEN("Open"),
    LIVE("Live"),
    COMPLETED("Results")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArenaScreen(
    tournamentsState: UiState<List<Tournament>>,
    joinedMatchesState: UiState<List<JoinedMatch>>,
    appSettings: AppSettings,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onSelectTournament: (Tournament) -> Unit,
    onOpenWallet: () -> Unit,
    onOpenMatches: () -> Unit = {},
    onOpenSupport: () -> Unit = {}
) {
    var selectedFilter by remember { mutableStateOf<TournamentMode?>(null) }
    var selectedStatusTab by remember { mutableStateOf(ArenaStatusTab.ALL) }
    var rulesExpanded by remember { mutableStateOf(false) }
    val joinedList = remember(joinedMatchesState) {
        (joinedMatchesState as? UiState.Success)?.data ?: emptyList()
    }
    val joinedIds = remember(joinedList) {
        joinedList.map { it.tournamentId }.toSet()
    }
    val allTournaments = remember(tournamentsState) {
        (tournamentsState as? UiState.Success)?.data ?: emptyList()
    }
    val activeRoomCount = remember(allTournaments) {
        allTournaments.count { it.statusEnum == TournamentStatus.OPEN || it.statusEnum == TournamentStatus.LIVE }
    }
    val activePrizePool = remember(allTournaments) {
        allTournaments
            .filter { it.statusEnum == TournamentStatus.OPEN || it.statusEnum == TournamentStatus.LIVE }
            .sumOf { it.prizePool }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg)
                .testTag("arena_list")
        ) {
            // Maintenance banner if toggled by Admin
            if (appSettings.maintenanceMode) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = LiveCrimson.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = "Maintenance notice",
                                tint = LiveCrimson,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Scheduled maintenance in progress. Some rooms may open shortly.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            // Hero Tournament Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(176.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onOpenWallet() }
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_arena_1797932081524),
                        contentDescription = "Free Fire Tournament Arena Banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        ObsidianBg.copy(alpha = 0.92f),
                                        ObsidianBg.copy(alpha = 0.55f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = FireOrange.copy(alpha = 0.92f)
                        ) {
                            Text(
                                text = "DAILY CUSTOM ROOMS",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        Column {
                            Text(
                                text = "PLAY. DOMINATE.\nWIN REAL NPR.",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Load via eSewa & join Full Map / Clash Squad",
                                style = MaterialTheme.typography.bodySmall,
                                color = ChampionshipGold
                            )
                        }
                    }
                }
            }

            // Live Esports Hub Stats Strip (computed from real Firestore rooms)
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    MetricChip(
                        label = "Active Rooms",
                        value = "$activeRoomCount",
                        valueColor = FireOrange,
                        modifier = Modifier.weight(1f)
                    )
                    MetricChip(
                        label = "Total Prize",
                        value = "Rs. $activePrizePool",
                        valueColor = ChampionshipGold,
                        modifier = Modifier.weight(1f)
                    )
                    MetricChip(
                        label = "My Joined",
                        value = "${joinedList.size}",
                        valueColor = EsewaGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Quick Action Tiles Row
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    ArenaQuickActionTile(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        label = "Load eSewa",
                        accent = EsewaGreen,
                        onClick = onOpenWallet,
                        modifier = Modifier.weight(1f).testTag("arena_quick_esewa")
                    )
                    ArenaQuickActionTile(
                        icon = Icons.Rounded.Key,
                        label = "Room IDs",
                        accent = AdminCyan,
                        onClick = onOpenMatches,
                        modifier = Modifier.weight(1f).testTag("arena_quick_rooms")
                    )
                    ArenaQuickActionTile(
                        icon = Icons.Rounded.SupportAgent,
                        label = "WhatsApp",
                        accent = WhatsAppGreen,
                        onClick = onOpenSupport,
                        modifier = Modifier.weight(1f).testTag("arena_quick_support")
                    )
                }
            }

            // Announcement Strip from Admin Settings
            if (appSettings.announcementBanner.isNotBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ChampionshipGold.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = null,
                                tint = ChampionshipGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = appSettings.announcementBanner,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Collapsible Official Game Rules (edited live by Admin)
            if (appSettings.globalGameRules.isNotBlank()) {
                item {
                    Surface(
                        onClick = { rulesExpanded = !rulesExpanded },
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("arena_rules_card")
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Gavel,
                                        contentDescription = null,
                                        tint = FireOrange,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "OFFICIAL GAME RULES",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary
                                    )
                                }
                                Icon(
                                    imageVector = if (rulesExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (rulesExpanded) "Hide rules" else "Show rules",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            if (rulesExpanded) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = appSettings.globalGameRules,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Status Segmented Tabs (All / Open / Live / Results)
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianCard)
                        .padding(4.dp)
                ) {
                    ArenaStatusTab.entries.forEach { tab ->
                        val selected = selectedStatusTab == tab
                        Surface(
                            onClick = { selectedStatusTab = tab },
                            shape = RoundedCornerShape(9.dp),
                            color = if (selected) FireOrange else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("status_tab_${tab.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = tab.label.uppercase(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color.White else TextSecondary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // Mode Filter Chips
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                ) {
                    FilterChip(
                        selected = selectedFilter == null,
                        onClick = { selectedFilter = null },
                        label = { Text("All Modes", style = MaterialTheme.typography.labelLarge) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FireOrange,
                            selectedLabelColor = Color.White,
                            containerColor = ObsidianCard,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedFilter == null,
                            borderColor = ObsidianBorder,
                            selectedBorderColor = FireOrange
                        ),
                        modifier = Modifier.testTag("filter_all")
                    )
                    TournamentMode.entries.forEach { mode ->
                        FilterChip(
                            selected = selectedFilter == mode,
                            onClick = { selectedFilter = mode },
                            label = { Text(mode.label, style = MaterialTheme.typography.labelLarge) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FireOrange,
                                selectedLabelColor = Color.White,
                                containerColor = ObsidianCard,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedFilter == mode,
                                borderColor = ObsidianBorder,
                                selectedBorderColor = FireOrange
                            ),
                            modifier = Modifier.testTag("filter_${mode.name.lowercase()}")
                        )
                    }
                }
            }

            // Tournament List States
            when (tournamentsState) {
                is UiState.Loading -> {
                    item { ShimmerLoadingList(itemCount = 3) }
                }
                is UiState.Error -> {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.Warning,
                            title = "Could not load rooms",
                            subtitle = tournamentsState.message
                        )
                    }
                }
                is UiState.Success -> {
                    val filtered = tournamentsState.data.filter { t ->
                        val modeMatches = selectedFilter == null || t.modeEnum == selectedFilter
                        val statusMatches = when (selectedStatusTab) {
                            ArenaStatusTab.ALL -> true
                            ArenaStatusTab.OPEN -> t.statusEnum == TournamentStatus.OPEN
                            ArenaStatusTab.LIVE -> t.statusEnum == TournamentStatus.LIVE
                            ArenaStatusTab.COMPLETED -> t.statusEnum == TournamentStatus.COMPLETED
                        }
                        modeMatches && statusMatches
                    }
                    if (filtered.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Rounded.SportsEsports,
                                title = "No matching rooms right now",
                                subtitle = "Pull down to refresh, switch filter tabs, or publish a new ${selectedFilter?.label ?: "Free Fire"} custom room from Fire Admin."
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { tournament ->
                            TournamentCard(
                                tournament = tournament,
                                isJoined = joinedIds.contains(tournament.id),
                                onClick = { onSelectTournament(tournament) },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TournamentCard(
    tournament: Tournament,
    isJoined: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val artworkRes = when (tournament.modeEnum) {
        TournamentMode.CLASH_SQUAD, TournamentMode.LONE_WOLF -> R.drawable.img_clash_squad_1797932081998
        TournamentMode.FULL_MAP -> R.drawable.img_map_bermuda_1797932080848
    }
    val progress = if (tournament.maxSlots > 0) {
        (tournament.filledSlots.toFloat() / tournament.maxSlots.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = ObsidianCard,
        border = BorderStroke(
            width = 1.dp,
            color = if (isJoined) EsewaGreen.copy(alpha = 0.55f) else ObsidianBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("tournament_card_${tournament.id}")
    ) {
        Column {
            // Card Visual Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
            ) {
                Image(
                    painter = painterResource(id = artworkRes),
                    contentDescription = "${tournament.mapName} arena preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.2f),
                                    ObsidianCard.copy(alpha = 0.95f)
                                )
                            )
                        )
                )
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ModePill(tournament.modeEnum)
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ObsidianBg.copy(alpha = 0.78f)
                        ) {
                            Text(
                                text = tournament.teamTypeEnum.label.uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isJoined && tournament.roomReleased) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = EsewaGreen.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, EsewaGreen.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = "ID LIVE",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EsewaGreen,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                        StatusPill(tournament.statusEnum)
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = tournament.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Map,
                            contentDescription = null,
                            tint = ChampionshipGold,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = tournament.mapName,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = FireOrange,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = tournament.matchTimeLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Metrics & Join CTA
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(14.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MetricChip(
                        label = "Prize Pool",
                        value = "Rs. ${tournament.prizePool}",
                        valueColor = ChampionshipGold,
                        modifier = Modifier.weight(1f)
                    )
                    MetricChip(
                        label = "Per Kill",
                        value = "Rs. ${tournament.perKillPrize}",
                        valueColor = EsewaGreen,
                        modifier = Modifier.weight(1f)
                    )
                    MetricChip(
                        label = "Entry Fee",
                        value = if (tournament.entryFee == 0L) "FREE" else "Rs. ${tournament.entryFee}",
                        valueColor = if (tournament.entryFee == 0L) EsewaGreen else FireOrange,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Slot Progress Bar
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "${tournament.filledSlots} / ${tournament.maxSlots} Slots Filled",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Text(
                            text = if (tournament.isFull) "ROOM FULL" else "${tournament.maxSlots - tournament.filledSlots} left",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (tournament.isFull) LiveCrimson else ChampionshipGold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        color = if (tournament.isFull) LiveCrimson else FireOrange,
                        trackColor = ObsidianCardElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }

                Button(
                    onClick = onClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = when {
                            isJoined -> EsewaGreen
                            tournament.statusEnum == TournamentStatus.OPEN && !tournament.isFull -> FireOrange
                            else -> ObsidianCardElevated
                        },
                        contentColor = if (isJoined) ObsidianBg else TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("join_cta_${tournament.id}")
                ) {
                    if (isJoined) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("JOINED — VIEW ROOM DETAILS", fontWeight = FontWeight.Bold)
                    } else if (tournament.isFull) {
                        Text("ROOM FULL — VIEW INFO")
                    } else if (tournament.statusEnum == TournamentStatus.OPEN) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (tournament.entryFee == 0L) "JOIN FREE MATCH" else "JOIN FOR RS. ${tournament.entryFee}",
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text("${tournament.statusEnum.label.uppercase()} — VIEW DETAILS")
                    }
                }
            }
        }
    }
}
