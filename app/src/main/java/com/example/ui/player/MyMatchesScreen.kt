package com.example.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.JoinedMatch
import com.example.data.RoomSecret
import com.example.data.UiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.MetricChip
import com.example.ui.components.ModePill
import com.example.ui.components.ShimmerLoadingList
import com.example.ui.components.copyToClipboard
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.EsewaGreen
import com.example.ui.theme.FireOrange
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyMatchesScreen(
    joinedMatchesState: UiState<List<JoinedMatch>>,
    roomSecrets: Map<String, RoomSecret?>,
    loadingSecretIds: Set<String>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onLoadSecret: (String) -> Unit
) {
    val context = LocalContext.current
    var showResultsOnly by remember { mutableStateOf(false) }
    val allJoined = remember(joinedMatchesState) {
        (joinedMatchesState as? UiState.Success)?.data ?: emptyList()
    }
    val totalKills = remember(allJoined) { allJoined.sumOf { it.kills } }
    val totalWon = remember(allJoined) { allJoined.sumOf { it.prizeWon } }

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
                .testTag("my_matches_list")
        ) {
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(bottom = 2.dp)
                ) {
                    Column {
                        Text(
                            text = "MY JOINED ROOMS",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Tap 'Reveal Room ID & Pass' 10 minutes before match time.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MetricChip("Joined", "${allJoined.size}", FireOrange, Modifier.weight(1f))
                        MetricChip("Kills", "$totalKills", ChampionshipGold, Modifier.weight(1f))
                        MetricChip("Won", "Rs. $totalWon", EsewaGreen, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !showResultsOnly,
                            onClick = { showResultsOnly = false },
                            label = { Text("All Rooms") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FireOrange,
                                selectedLabelColor = ObsidianBg
                            ),
                            modifier = Modifier.testTag("my_rooms_filter_all")
                        )
                        FilterChip(
                            selected = showResultsOnly,
                            onClick = { showResultsOnly = true },
                            label = { Text("Prize / Results") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ChampionshipGold,
                                selectedLabelColor = ObsidianBg
                            ),
                            modifier = Modifier.testTag("my_rooms_filter_results")
                        )
                    }
                }
            }

            when (joinedMatchesState) {
                is UiState.Loading -> item { ShimmerLoadingList(2) }
                is UiState.Error -> item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.Warning,
                        title = "Unable to load matches",
                        subtitle = joinedMatchesState.message
                    )
                }
                is UiState.Success -> {
                    val displayedMatches = joinedMatchesState.data.filter {
                        !showResultsOnly || it.kills > 0L || it.prizeWon > 0L
                    }
                    if (displayedMatches.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Rounded.SportsEsports,
                                title = if (showResultsOnly) "No match results yet" else "No rooms joined yet",
                                subtitle = if (showResultsOnly) {
                                    "Your kills and eSewa prizes appear here after the admin posts match results."
                                } else {
                                    "Pick a Full Map or Clash Squad custom from the Arena tab to enter."
                                }
                            )
                        }
                    } else {
                        items(displayedMatches, key = { it.tournamentId }) { match ->
                            val secret = roomSecrets[match.tournamentId]
                            val loading = loadingSecretIds.contains(match.tournamentId)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ObsidianCard,
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(16.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        ModePill(match.modeEnum)
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = FireOrange.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = "SLOT #${match.slotNumber}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = FireOrange,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = match.tournamentTitle,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "${match.mapName} • ${match.matchTimeLabel} • IGN: ${match.freeFireName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        MetricChip("Entry", "Rs. ${match.entryFeePaid}", TextPrimary, Modifier.weight(1f))
                                        MetricChip("Kills", "${match.kills}", ChampionshipGold, Modifier.weight(1f))
                                        MetricChip("Won", "Rs. ${match.prizeWon}", EsewaGreen, Modifier.weight(1f))
                                    }

                                    if (secret != null) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = EsewaGreen.copy(alpha = 0.1f),
                                            border = BorderStroke(1.dp, EsewaGreen.copy(alpha = 0.45f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp)
                                            ) {
                                                Column {
                                                    Text("ID: ${secret.roomId}", style = MaterialTheme.typography.titleMedium, color = ChampionshipGold)
                                                    Text("PASS: ${secret.roomPassword}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                                    if (secret.note.isNotBlank()) {
                                                        Text(secret.note, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                                    }
                                                }
                                                IconButton(
                                                    onClick = {
                                                        copyToClipboard(
                                                            context,
                                                            "Room ID & Pass",
                                                            "ID: ${secret.roomId} | Pass: ${secret.roomPassword}"
                                                        )
                                                    }
                                                ) {
                                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy credentials", tint = EsewaGreen)
                                                }
                                            }
                                        }
                                    } else {
                                        Button(
                                            onClick = { onLoadSecret(match.tournamentId) },
                                            enabled = !loading,
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = EsewaGreen,
                                                contentColor = ObsidianBg
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                        ) {
                                            if (loading) {
                                                CircularProgressIndicator(Modifier.size(18.dp), ObsidianBg, strokeWidth = 2.dp)
                                            } else {
                                                Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("REVEAL ROOM ID & PASS", fontWeight = FontWeight.Bold)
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
    }
}
