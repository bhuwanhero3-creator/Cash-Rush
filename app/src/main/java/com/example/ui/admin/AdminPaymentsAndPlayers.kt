package com.example.ui.admin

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.TxStatus
import com.example.data.TxType
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WalletTransaction
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.MetricChip
import com.example.ui.components.ShimmerLoadingList
import com.example.ui.components.TxStatusPill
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
fun AdminPaymentsScreen(
    transactionsState: UiState<List<WalletTransaction>>,
    isRefreshing: Boolean,
    isBusy: Boolean,
    onRefresh: () -> Unit,
    onProcessTransaction: (String, Boolean, String) -> Unit
) {
    var filterPendingOnly by remember { mutableStateOf(true) }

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
                Text("ESEWA PAYMENTS & REQUESTS", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text("Verify eSewa reference codes and approve player withdrawals.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = filterPendingOnly,
                        onClick = { filterPendingOnly = true },
                        label = { Text("Pending Requests") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampionshipGold, selectedLabelColor = ObsidianBg)
                    )
                    FilterChip(
                        selected = !filterPendingOnly,
                        onClick = { filterPendingOnly = false },
                        label = { Text("All Ledger") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AdminCyan, selectedLabelColor = ObsidianBg)
                    )
                }
            }

            when (transactionsState) {
                is UiState.Loading -> item { ShimmerLoadingList(3) }
                is UiState.Error -> item { EmptyStatePanel(Icons.Rounded.ReceiptLong, "Failed to load", transactionsState.message) }
                is UiState.Success -> {
                    val itemsList = transactionsState.data.filter {
                        !filterPendingOnly || it.statusEnum == TxStatus.PENDING
                    }
                    if (itemsList.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                Icons.Rounded.ReceiptLong,
                                if (filterPendingOnly) "All caught up!" else "No transactions yet",
                                "eSewa deposit and withdrawal requests from players appear here live."
                            )
                        }
                    } else {
                        items(itemsList, key = { it.id }) { tx ->
                            val isDeposit = tx.typeEnum == TxType.DEPOSIT
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ObsidianCard,
                                border = BorderStroke(
                                    1.dp,
                                    if (tx.statusEnum == TxStatus.PENDING) ChampionshipGold.copy(alpha = 0.5f) else ObsidianBorder
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "${tx.typeEnum.label} • Rs. ${tx.amount}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (isDeposit) EsewaGreen else ChampionshipGold
                                        )
                                        TxStatusPill(tx.statusEnum)
                                    }

                                    Text("Player: ${tx.userDisplayName}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    if (tx.esewaId.isNotBlank()) {
                                        Text("eSewa ID: ${tx.esewaId}", style = MaterialTheme.typography.bodySmall, color = EsewaGreen)
                                    }
                                    if (tx.referenceCode.isNotBlank()) {
                                        Text("Ref / Txn Code: ${tx.referenceCode}", style = MaterialTheme.typography.bodySmall, color = AdminCyan)
                                    }
                                    if (tx.note.isNotBlank()) {
                                        Text(tx.note, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    }

                                    if (tx.statusEnum == TxStatus.PENDING) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            Button(
                                                onClick = {
                                                    onProcessTransaction(
                                                        tx.id,
                                                        true,
                                                        if (isDeposit) "eSewa deposit verified & credited" else "eSewa payout sent"
                                                    )
                                                },
                                                enabled = !isBusy,
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = EsewaGreen, contentColor = ObsidianBg),
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) {
                                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("APPROVE", fontWeight = FontWeight.Bold)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    onProcessTransaction(tx.id, false, "Declined after review. Contact WhatsApp support.")
                                                },
                                                enabled = !isBusy,
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.6f)),
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) {
                                                Icon(Icons.Rounded.Close, contentDescription = null, tint = LiveCrimson, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("REJECT", color = LiveCrimson, fontWeight = FontWeight.Bold)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPlayersScreen(
    usersState: UiState<List<UserProfile>>,
    isRefreshing: Boolean,
    isBusy: Boolean,
    onRefresh: () -> Unit,
    onAdjustWallet: (UserProfile, Boolean, Boolean, String, String, () -> Unit) -> Unit,
    onToggleBan: (UserProfile) -> Unit
) {
    var walletTarget by remember { mutableStateOf<UserProfile?>(null) }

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
                Text("PLAYERS & WALLETS", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text("Credit/debit NPR balances or manage player account access.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }

            when (usersState) {
                is UiState.Loading -> item { ShimmerLoadingList(3) }
                is UiState.Error -> item { EmptyStatePanel(Icons.Rounded.People, "Failed to load players", usersState.message) }
                is UiState.Success -> {
                    if (usersState.data.isEmpty()) {
                        item { EmptyStatePanel(Icons.Rounded.People, "No registered players", "Players will show here after signing in with Google or mobile number.") }
                    } else {
                        items(usersState.data, key = { it.userId }) { user ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ObsidianCard,
                                border = BorderStroke(
                                    1.dp,
                                    if (user.banned) LiveCrimson.copy(alpha = 0.55f) else ObsidianBorder
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(user.displayName.ifBlank { "Player" }, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                            val contactLine = listOf(user.email, user.phoneNumber)
                                                .filter { it.isNotBlank() }
                                                .joinToString(" • ")
                                            if (contactLine.isNotBlank()) {
                                                Text(contactLine, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                            }
                                            if (user.freeFireName.isNotBlank() || user.freeFireUid.isNotBlank()) {
                                                Text("IGN: ${user.freeFireName} • UID: ${user.freeFireUid}", style = MaterialTheme.typography.labelSmall, color = AdminCyan)
                                            }
                                        }
                                        if (user.banned) {
                                            Surface(shape = RoundedCornerShape(6.dp), color = LiveCrimson.copy(alpha = 0.16f)) {
                                                Text("BANNED", style = MaterialTheme.typography.labelMedium, color = LiveCrimson, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                            }
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        MetricChip("Deposit", "Rs.${user.depositBalance}", EsewaGreen, Modifier.weight(1f))
                                        MetricChip("Winning", "Rs.${user.winningBalance}", ChampionshipGold, Modifier.weight(1f))
                                        MetricChip("Matches", "${user.matchesPlayed}", TextPrimary, Modifier.weight(1f))
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Button(
                                            onClick = { walletTarget = user },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = AdminCyan, contentColor = ObsidianBg),
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("MANAGE WALLET", fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = { onToggleBan(user) },
                                            enabled = !isBusy,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, if (user.banned) EsewaGreen else LiveCrimson),
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Block, contentDescription = null, tint = if (user.banned) EsewaGreen else LiveCrimson, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (user.banned) "UNBAN" else "BAN", color = if (user.banned) EsewaGreen else LiveCrimson)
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

    walletTarget?.let { user ->
        AdjustWalletSheet(
            user = user,
            isBusy = isBusy,
            onDismiss = { walletTarget = null },
            onSubmit = { isDep, isCredit, amt, reason ->
                onAdjustWallet(user, isDep, isCredit, amt, reason) { walletTarget = null }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdjustWalletSheet(
    user: UserProfile,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (Boolean, Boolean, String, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isDepositWallet by remember { mutableStateOf(true) }
    var isCredit by remember { mutableStateOf(true) }
    var amount by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = ObsidianCard) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text("MANAGE WALLET", style = MaterialTheme.typography.headlineSmall, color = AdminCyan)
            Text("${user.displayName} (Dep: Rs.${user.depositBalance} | Win: Rs.${user.winningBalance})", style = MaterialTheme.typography.bodySmall, color = TextSecondary)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = isDepositWallet, onClick = { isDepositWallet = true }, label = { Text("Deposit Wallet") })
                FilterChip(selected = !isDepositWallet, onClick = { isDepositWallet = false }, label = { Text("Winning Wallet") })
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = isCredit, onClick = { isCredit = true }, label = { Text("+ Credit") })
                FilterChip(selected = !isCredit, onClick = { isCredit = false }, label = { Text("- Deduct") })
            }

            OutlinedTextField(value = amount, onValueChange = { amount = it.filter(Char::isDigit) }, label = { Text("Amount (NPR)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason / Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            Button(
                onClick = { onSubmit(isDepositWallet, isCredit, amount, reason) },
                enabled = !isBusy && (amount.toLongOrNull() ?: 0L) > 0L,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isCredit) EsewaGreen else LiveCrimson,
                    contentColor = ObsidianBg
                ),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text(if (isCredit) "CREDIT BALANCE" else "DEDUCT BALANCE", fontWeight = FontWeight.Bold)
            }
        }
    }
}
