package com.example.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.RoomSecret
import com.example.data.Tournament
import com.example.data.TournamentStatus
import com.example.data.UserProfile
import com.example.ui.components.MetricChip
import com.example.ui.components.ModePill
import com.example.ui.components.StatusPill
import com.example.ui.components.copyToClipboard
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.EsewaGreen
import com.example.ui.theme.FireOrange
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomDetailSheet(
    tournament: Tournament,
    globalRules: String,
    userProfile: UserProfile?,
    isJoined: Boolean,
    joinedSlot: Long?,
    roomSecret: RoomSecret?,
    isLoadingSecret: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onJoin: (String, String) -> Unit,
    onRevealSecret: () -> Unit,
    onOpenWallet: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var ign by remember(userProfile?.freeFireName) { mutableStateOf(userProfile?.freeFireName.orEmpty()) }
    var ffUid by remember(userProfile?.freeFireUid) { mutableStateOf(userProfile?.freeFireUid.orEmpty()) }
    val userTotalBalance = userProfile?.totalBalance ?: 0L
    val canAfford = userTotalBalance >= tournament.entryFee

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianCard
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ModePill(tournament.modeEnum)
                StatusPill(tournament.statusEnum)
                Text(
                    text = "${tournament.mapName} • ${tournament.teamTypeEnum.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            Text(
                text = tournament.title,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )

            Text(
                text = "Match Time: ${tournament.matchTimeLabel}",
                style = MaterialTheme.typography.bodyMedium,
                color = ChampionshipGold
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                MetricChip("Prize Pool", "Rs. ${tournament.prizePool}", ChampionshipGold, Modifier.weight(1f))
                MetricChip("Per Kill", "Rs. ${tournament.perKillPrize}", EsewaGreen, Modifier.weight(1f))
                MetricChip("Entry", "Rs. ${tournament.entryFee}", FireOrange, Modifier.weight(1f))
            }

            // Rules Box
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ObsidianBg,
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "TOURNAMENT RULES",
                        style = MaterialTheme.typography.labelMedium,
                        color = ChampionshipGold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = tournament.rulesText.ifBlank {
                            globalRules.ifBlank {
                                "• No hacks, scripts, or teaming allowed.\n• Join the custom room 10 minutes before match time.\n• Screenshot your final scoreboard for prize verification."
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            if (isJoined) {
                // Joined Room Credentials Reveal Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = EsewaGreen.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, EsewaGreen.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = null,
                                tint = EsewaGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "YOU ARE REGISTERED${joinedSlot?.let { " • SLOT #$it" } ?: ""}",
                                style = MaterialTheme.typography.labelLarge,
                                color = EsewaGreen
                            )
                        }

                        if (roomSecret != null) {
                            CredentialRow(
                                label = "Custom Room ID",
                                value = roomSecret.roomId,
                                onCopy = { copyToClipboard(context, "Room ID", roomSecret.roomId) }
                            )
                            CredentialRow(
                                label = "Room Password",
                                value = roomSecret.roomPassword,
                                onCopy = { copyToClipboard(context, "Room Password", roomSecret.roomPassword) }
                            )
                            if (roomSecret.note.isNotBlank()) {
                                Text(
                                    text = "Admin Note: ${roomSecret.note}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ChampionshipGold
                                )
                            }
                        } else {
                            Text(
                                text = if (tournament.roomReleased) {
                                    "Room credentials are live! Tap below to unlock them."
                                } else {
                                    "Admin will release Room ID & Password 10–15 minutes before the match starts."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Button(
                                onClick = onRevealSecret,
                                enabled = !isLoadingSecret,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EsewaGreen,
                                    contentColor = ObsidianBg
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("reveal_room_credentials_button")
                            ) {
                                if (isLoadingSecret) {
                                    CircularProgressIndicator(Modifier.size(20.dp), ObsidianBg, strokeWidth = 2.dp)
                                } else {
                                    Text("REVEAL ROOM ID & PASSWORD", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            } else if (tournament.statusEnum == TournamentStatus.OPEN && !tournament.isFull) {
                // Registration Form
                Text(
                    text = "PLAYER REGISTRATION",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )

                OutlinedTextField(
                    value = ign,
                    onValueChange = { ign = it },
                    label = { Text("Free Fire Game Name (IGN) *") },
                    supportingText = {
                        Text(
                            if (ign.isNotEmpty() && ign.trim().length < 2) "Enter at least 2 characters"
                            else "Saved automatically for future matches"
                        )
                    },
                    isError = ign.isNotEmpty() && ign.trim().length < 2,
                    leadingIcon = { Icon(Icons.Rounded.SportsEsports, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("join_ign_input")
                )

                OutlinedTextField(
                    value = ffUid,
                    onValueChange = { ffUid = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Free Fire Player UID *") },
                    supportingText = {
                        Text(
                            if (ffUid.isNotEmpty() && ffUid.trim().length < 5) "Enter your numeric UID (at least 5 digits)"
                            else "Exact numeric ID from your Free Fire profile"
                        )
                    },
                    isError = ffUid.isNotEmpty() && ffUid.trim().length < 5,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("join_uid_input")
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianCardElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Column {
                            Text("Your Wallet Balance", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                            Text("Rs. $userTotalBalance", style = MaterialTheme.typography.titleMedium, color = EsewaGreen)
                        }
                        if (!canAfford) {
                            OutlinedButton(onClick = onOpenWallet) {
                                Text("Add via eSewa")
                            }
                        }
                    }
                }

                Button(
                    onClick = { onJoin(ign, ffUid) },
                    enabled = !isBusy && canAfford && ign.trim().length >= 2 && ffUid.trim().length >= 5,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FireOrange,
                        contentColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("confirm_join_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(Modifier.size(20.dp), TextPrimary, strokeWidth = 2.dp)
                    } else {
                        Text(
                            if (canAfford) "PAY RS. ${tournament.entryFee} & JOIN SLOT" else "INSUFFICIENT BALANCE",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = TextMuted)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (tournament.isFull) "This room is full." else "Registration is closed (${tournament.statusEnum.label}).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CredentialRow(
    label: String,
    value: String,
    onCopy: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ObsidianBg,
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp)
        ) {
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text(value, style = MaterialTheme.typography.titleLarge, color = ChampionshipGold)
            }
            IconButton(onClick = onCopy) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Copy $label",
                    tint = TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
