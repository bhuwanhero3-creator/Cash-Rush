package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.Participant
import com.example.data.TeamType
import com.example.data.Tournament
import com.example.data.TournamentMode
import com.example.data.TournamentStatus
import com.example.data.UiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.MetricChip
import com.example.ui.components.ModePill
import com.example.ui.components.ShimmerLoadingList
import com.example.ui.components.StatusPill
import com.example.ui.theme.AdminCyan
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.EsewaGreen
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminRoomsScreen(
    tournamentsState: UiState<List<Tournament>>,
    rosterState: UiState<List<Participant>>,
    defaultGlobalRules: String,
    isRefreshing: Boolean,
    isBusy: Boolean,
    onRefresh: () -> Unit,
    onSaveTournament: (Tournament, String?, () -> Unit) -> Unit,
    onStatusChange: (String, TournamentStatus) -> Unit,
    onReleaseCredentials: (String, String, String, String, () -> Unit) -> Unit,
    onDeleteTournament: (String) -> Unit,
    onSelectRosterTournament: (String?) -> Unit,
    onAwardParticipant: (Tournament, Participant, String, String, String, Boolean, () -> Unit) -> Unit
) {
    var editingTournament by remember { mutableStateOf<Tournament?>(null) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var secretTarget by remember { mutableStateOf<Tournament?>(null) }
    var rosterTarget by remember { mutableStateOf<Tournament?>(null) }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg)
        ) {
            item {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text("CUSTOM ROOMS", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        Text("Create Full Map & Clash Squad matches", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Button(
                        onClick = {
                            editingTournament = null
                            showCreateSheet = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AdminCyan, contentColor = ObsidianBg),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("admin_create_room_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("NEW ROOM", fontWeight = FontWeight.Bold)
                    }
                }
            }

            when (tournamentsState) {
                is UiState.Loading -> item { ShimmerLoadingList(3) }
                is UiState.Error -> item {
                    EmptyStatePanel(Icons.Rounded.SportsEsports, "Error loading rooms", tournamentsState.message)
                }
                is UiState.Success -> {
                    if (tournamentsState.data.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                Icons.Rounded.SportsEsports,
                                "No custom rooms created",
                                "Tap 'NEW ROOM' to publish your first Free Fire tournament!"
                            )
                        }
                    } else {
                        items(tournamentsState.data, key = { it.id }) { t ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ObsidianCard,
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            ModePill(t.modeEnum)
                                            StatusPill(t.statusEnum)
                                        }
                                        Row {
                                            IconButton(onClick = {
                                                editingTournament = t
                                                showCreateSheet = true
                                            }) {
                                                Icon(Icons.Rounded.Edit, contentDescription = "Edit room", tint = AdminCyan, modifier = Modifier.size(20.dp))
                                            }
                                            IconButton(onClick = { onDeleteTournament(t.id) }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "Delete room", tint = LiveCrimson, modifier = Modifier.size(20.dp))
                                            }
                                        }
                                    }

                                    Text(t.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                    Text("${t.mapName} • ${t.teamTypeEnum.label} • ${t.matchTimeLabel}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        MetricChip("Slots", "${t.filledSlots}/${t.maxSlots}", TextPrimary, Modifier.weight(1f))
                                        MetricChip("Entry", "Rs.${t.entryFee}", AdminCyan, Modifier.weight(1f))
                                        MetricChip("Prize", "Rs.${t.prizePool}", ChampionshipGold, Modifier.weight(1f))
                                    }

                                    // Quick Status Pills
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.horizontalScroll(rememberScrollState())
                                    ) {
                                        TournamentStatus.entries.forEach { st ->
                                            FilterChip(
                                                selected = t.statusEnum == st,
                                                onClick = { onStatusChange(t.id, st) },
                                                label = { Text(st.label) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = AdminCyan,
                                                    selectedLabelColor = ObsidianBg
                                                )
                                            )
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Button(
                                            onClick = { secretTarget = t },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = EsewaGreen,
                                                contentColor = ObsidianBg
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(if (t.roomReleased) "UPDATE ID" else "RELEASE ID", fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                rosterTarget = t
                                                onSelectRosterTournament(t.id)
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.6f)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Groups, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("ROSTER & PRIZE", color = ChampionshipGold, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        CreateEditRoomSheet(
            initial = editingTournament,
            defaultGlobalRules = defaultGlobalRules,
            isBusy = isBusy,
            onDismiss = { showCreateSheet = false },
            onSave = { updated ->
                onSaveTournament(updated, editingTournament?.id) {
                    showCreateSheet = false
                }
            }
        )
    }

    secretTarget?.let { t ->
        ReleaseCredentialsSheet(
            tournament = t,
            isBusy = isBusy,
            onDismiss = { secretTarget = null },
            onRelease = { id, pass, note ->
                onReleaseCredentials(t.id, id, pass, note) {
                    secretTarget = null
                }
            }
        )
    }

    rosterTarget?.let { t ->
        RosterAndPrizeSheet(
            tournament = t,
            rosterState = rosterState,
            isBusy = isBusy,
            onDismiss = {
                rosterTarget = null
                onSelectRosterTournament(null)
            },
            onAward = { p, kills, place, prize, winner, done ->
                onAwardParticipant(t, p, kills, place, prize, winner, done)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateEditRoomSheet(
    initial: Tournament?,
    defaultGlobalRules: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (Tournament) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(initial?.title ?: "Evening Bermuda Solo") }
    var mode by remember { mutableStateOf(initial?.modeEnum ?: TournamentMode.FULL_MAP) }
    var teamType by remember { mutableStateOf(initial?.teamTypeEnum ?: TeamType.SOLO) }
    var mapName by remember { mutableStateOf(initial?.mapName ?: "Bermuda") }
    var entryFee by remember { mutableStateOf((initial?.entryFee ?: 30L).toString()) }
    var prizePool by remember { mutableStateOf((initial?.prizePool ?: 1200L).toString()) }
    var perKill by remember { mutableStateOf((initial?.perKillPrize ?: 15L).toString()) }
    var maxSlots by remember { mutableStateOf((initial?.maxSlots ?: 48L).toString()) }
    var timeLabel by remember { mutableStateOf(initial?.matchTimeLabel ?: "Today, 8:00 PM NPT") }
    var rulesText by remember {
        mutableStateOf(
            initial?.rulesText?.ifBlank { defaultGlobalRules }
                ?: defaultGlobalRules.ifBlank { "Mobile only. No hacks or teaming. Join 10 min early." }
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = ObsidianCard) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                if (initial == null) "CREATE CUSTOM ROOM" else "EDIT ROOM",
                style = MaterialTheme.typography.headlineMedium,
                color = AdminCyan
            )
            if (initial == null) {
                Text("Quick Templates", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    FilterChip(
                        selected = false,
                        onClick = {
                            title = "Evening Bermuda Solo"
                            mode = TournamentMode.FULL_MAP
                            teamType = TeamType.SOLO
                            mapName = "Bermuda"
                            maxSlots = "48"
                            entryFee = "30"
                            prizePool = "1200"
                            perKill = "15"
                            timeLabel = "Today, 8:00 PM NPT"
                        },
                        label = { Text("Bermuda Solo") }
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            title = "Night Squad Scrims"
                            mode = TournamentMode.FULL_MAP
                            teamType = TeamType.SQUAD
                            mapName = "Purgatory"
                            maxSlots = "48"
                            entryFee = "100"
                            prizePool = "1800"
                            perKill = "25"
                            timeLabel = "Today, 9:30 PM NPT"
                        },
                        label = { Text("Bermuda Squad") }
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            title = "CS 4v4 Unlimited Gloo"
                            mode = TournamentMode.CLASH_SQUAD
                            teamType = TeamType.SQUAD
                            mapName = "Bermuda CS"
                            maxSlots = "8"
                            entryFee = "50"
                            prizePool = "350"
                            perKill = "0"
                            timeLabel = "Today, 7:00 PM NPT"
                        },
                        label = { Text("CS 4v4") }
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            title = "Lone Wolf 1v1 Rush"
                            mode = TournamentMode.LONE_WOLF
                            teamType = TeamType.SOLO
                            mapName = "Iron Cage"
                            maxSlots = "2"
                            entryFee = "50"
                            prizePool = "90"
                            perKill = "0"
                            timeLabel = "Today, 6:30 PM NPT"
                        },
                        label = { Text("Lone Wolf 1v1") }
                    )
                }
            }
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Room Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            Text("Mode", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                TournamentMode.entries.forEach { m ->
                    FilterChip(
                        selected = mode == m,
                        onClick = {
                            mode = m
                            if (m == TournamentMode.CLASH_SQUAD && initial == null) {
                                teamType = TeamType.SQUAD
                                maxSlots = "8"
                                mapName = "Factory Roof"
                            } else if (m == TournamentMode.LONE_WOLF && initial == null) {
                                teamType = TeamType.SOLO
                                maxSlots = "2"
                                mapName = "Iron Cage"
                            }
                        },
                        label = { Text(m.label) }
                    )
                }
            }

            Text("Team Format", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TeamType.entries.forEach { tt ->
                    FilterChip(selected = teamType == tt, onClick = { teamType = tt }, label = { Text(tt.label) })
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = mapName, onValueChange = { mapName = it }, label = { Text("Map Name") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = maxSlots, onValueChange = { maxSlots = it.filter(Char::isDigit) }, label = { Text("Max Slots") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = entryFee, onValueChange = { entryFee = it.filter(Char::isDigit) }, label = { Text("Entry (Rs)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = prizePool, onValueChange = { prizePool = it.filter(Char::isDigit) }, label = { Text("Prize (Rs)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = perKill, onValueChange = { perKill = it.filter(Char::isDigit) }, label = { Text("Kill (Rs)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
            }

            OutlinedTextField(value = timeLabel, onValueChange = { timeLabel = it }, label = { Text("Match Time (e.g. Today, 8:00 PM NPT)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Game Rules (editable per room)", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                if (defaultGlobalRules.isNotBlank()) {
                    OutlinedButton(onClick = { rulesText = defaultGlobalRules.take(1000) }) {
                        Text("Use Global Rules", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            OutlinedTextField(value = rulesText, onValueChange = { rulesText = it.take(1000) }, label = { Text("Rules & Instructions") }, minLines = 3, maxLines = 6, modifier = Modifier.fillMaxWidth())

            Button(
                onClick = {
                    onSave(
                        Tournament(
                            id = initial?.id.orEmpty(),
                            title = title,
                            mode = mode.name,
                            mapName = mapName,
                            teamType = teamType.name,
                            entryFee = entryFee.toLongOrNull() ?: 0L,
                            prizePool = prizePool.toLongOrNull() ?: 0L,
                            perKillPrize = perKill.toLongOrNull() ?: 0L,
                            maxSlots = maxSlots.toLongOrNull() ?: 48L,
                            filledSlots = initial?.filledSlots ?: 0L,
                            status = initial?.status ?: TournamentStatus.OPEN.name,
                            matchTimeLabel = timeLabel,
                            matchTimeMillis = initial?.matchTimeMillis ?: System.currentTimeMillis(),
                            rulesText = rulesText,
                            roomReleased = initial?.roomReleased ?: false
                        )
                    )
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AdminCyan, contentColor = ObsidianBg),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_room_button")
            ) {
                if (isBusy) CircularProgressIndicator(Modifier.size(20.dp), ObsidianBg, strokeWidth = 2.dp)
                else Text(if (initial == null) "PUBLISH ROOM" else "SAVE CHANGES", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReleaseCredentialsSheet(
    tournament: Tournament,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onRelease: (String, String, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var roomId by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("Match starts strictly on time. Do not share ID!") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = ObsidianCard) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text("RELEASE ROOM ID & PASSWORD", style = MaterialTheme.typography.headlineSmall, color = EsewaGreen)
            Text("Only players who paid & joined '${tournament.title}' can view these credentials.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            OutlinedTextField(value = roomId, onValueChange = { roomId = it }, label = { Text("Custom Room ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Room Password") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Optional Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = { onRelease(roomId, password, note) },
                enabled = !isBusy && roomId.isNotBlank() && password.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EsewaGreen, contentColor = ObsidianBg),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                if (isBusy) CircularProgressIndicator(Modifier.size(20.dp), ObsidianBg, strokeWidth = 2.dp)
                else Text("RELEASE TO JOINED PLAYERS", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RosterAndPrizeSheet(
    tournament: Tournament,
    rosterState: UiState<List<Participant>>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onAward: (Participant, String, String, String, Boolean, () -> Unit) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var awardingParticipant by remember { mutableStateOf<Participant?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = ObsidianCard) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text("ROSTER & PRIZE PAYOUT", style = MaterialTheme.typography.headlineSmall, color = ChampionshipGold)
            Text(tournament.title, style = MaterialTheme.typography.bodySmall, color = TextSecondary)

            when (rosterState) {
                is UiState.Loading -> ShimmerLoadingList(1)
                is UiState.Error -> Text(rosterState.message, color = LiveCrimson)
                is UiState.Success -> {
                    if (rosterState.data.isEmpty()) {
                        EmptyStatePanel(Icons.Rounded.Groups, "No players joined yet", "Players who register for this room will appear here.")
                    } else {
                        rosterState.data.forEach { p ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ObsidianBg,
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Slot #${p.slotNumber} • ${p.freeFireName}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text("UID: ${p.freeFireUid} • Kills: ${p.kills} • Won: Rs.${p.prizeWon}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                    }
                                    OutlinedButton(onClick = { awardingParticipant = p }) {
                                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Award", color = ChampionshipGold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            awardingParticipant?.let { p ->
                var kills by remember(p.userId) { mutableStateOf(p.kills.toString()) }
                var placement by remember(p.userId) { mutableStateOf(p.placement.toString()) }
                var prize by remember(p.userId) { mutableStateOf(p.prizeWon.toString()) }
                var isWinner by remember(p.userId) { mutableStateOf(p.placement == 1L) }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ChampionshipGold.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                        Text("Award ${p.freeFireName}", style = MaterialTheme.typography.titleMedium, color = ChampionshipGold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = kills, onValueChange = { kills = it.filter(Char::isDigit) }, label = { Text("Kills") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = placement, onValueChange = { placement = it.filter(Char::isDigit) }, label = { Text("Rank") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = prize, onValueChange = { prize = it.filter(Char::isDigit) }, label = { Text("Prize Rs") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = isWinner, onCheckedChange = { isWinner = it })
                            Text("Count as Booyah Winner (+1 win)", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        }
                        Button(
                            onClick = {
                                onAward(p, kills, placement, prize, isWinner) { awardingParticipant = null }
                            },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = ChampionshipGold, contentColor = ObsidianBg),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("CREDIT PRIZE TO WINNING WALLET", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
