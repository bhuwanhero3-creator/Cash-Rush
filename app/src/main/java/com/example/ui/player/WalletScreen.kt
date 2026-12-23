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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.AppSettings
import com.example.data.TxType
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WalletTransaction
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.MetricChip
import com.example.ui.components.ShimmerLoadingList
import com.example.ui.components.TxStatusPill
import com.example.ui.components.copyToClipboard
import com.example.ui.components.decodeBase64ToImageBitmap
import com.example.ui.components.openEsewaApp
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
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletScreen(
    userProfile: UserProfile?,
    transactionsState: UiState<List<WalletTransaction>>,
    appSettings: AppSettings,
    isRefreshing: Boolean,
    isBusy: Boolean,
    onRefresh: () -> Unit,
    onSubmitDeposit: (String, String, String, () -> Unit) -> Unit,
    onSubmitWithdraw: (String, String, Long, () -> Unit) -> Unit
) {
    var showDepositSheet by remember { mutableStateOf(false) }
    var showWithdrawSheet by remember { mutableStateOf(false) }
    val dateFormatter = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }

    val depositBal = userProfile?.depositBalance ?: 0L
    val winningBal = userProfile?.winningBalance ?: 0L
    val totalBal = depositBal + winningBal

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg)
                .testTag("wallet_list")
        ) {
            // Hero Wallet Balance Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, EsewaGreen.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        EsewaGreen.copy(alpha = 0.16f),
                                        ObsidianCard
                                    )
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(
                                    text = "TOTAL WALLET BALANCE",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EsewaGreen
                                )
                                Text(
                                    text = "Rs. $totalBal",
                                    style = MaterialTheme.typography.displayLarge,
                                    color = TextPrimary
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = EsewaGreen.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, EsewaGreen.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = EsewaGreen,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "eSewa",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = EsewaGreen
                                    )
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            MetricChip(
                                label = "Deposit Cash",
                                value = "Rs. $depositBal",
                                valueColor = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            MetricChip(
                                label = "Withdrawable",
                                value = "Rs. $winningBal",
                                valueColor = ChampionshipGold,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = { showDepositSheet = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EsewaGreen,
                                    contentColor = ObsidianBg
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("deposit_esewa_button")
                            ) {
                                Icon(Icons.Rounded.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("DEPOSIT", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { showWithdrawSheet = true },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("withdraw_esewa_button")
                            ) {
                                Icon(
                                    Icons.Rounded.ArrowUpward,
                                    contentDescription = null,
                                    tint = ChampionshipGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("WITHDRAW", color = ChampionshipGold, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Gateway status strip
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianCardElevated,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = EsewaGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Gateway: ${appSettings.esewaEnvEnum.label}",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "Min Deposit: Rs. ${appSettings.minDeposit} • Min Withdraw: Rs. ${appSettings.minWithdraw}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "TRANSACTION HISTORY",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            when (transactionsState) {
                is UiState.Loading -> item { ShimmerLoadingList(2) }
                is UiState.Error -> item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.ReceiptLong,
                        title = "Unable to load history",
                        subtitle = transactionsState.message
                    )
                }
                is UiState.Success -> {
                    if (transactionsState.data.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Rounded.ReceiptLong,
                                title = "No transactions yet",
                                subtitle = "Deposit funds via eSewa or join a custom tournament room to see activity here."
                            )
                        }
                    } else {
                        items(transactionsState.data, key = { it.id }) { tx ->
                            TransactionRowCard(tx = tx, dateFormatter = dateFormatter)
                        }
                    }
                }
            }
        }
    }

    if (showDepositSheet) {
        EsewaDepositSheet(
            appSettings = appSettings,
            defaultEsewaId = userProfile?.esewaId.orEmpty(),
            isBusy = isBusy,
            onDismiss = { showDepositSheet = false },
            onSubmit = { amt, sender, ref ->
                onSubmitDeposit(amt, sender, ref) { showDepositSheet = false }
            }
        )
    }

    if (showWithdrawSheet) {
        EsewaWithdrawSheet(
            appSettings = appSettings,
            availableWinning = winningBal,
            defaultEsewaId = userProfile?.esewaId.orEmpty(),
            isBusy = isBusy,
            onDismiss = { showWithdrawSheet = false },
            onSubmit = { amt, receiver ->
                onSubmitWithdraw(amt, receiver, winningBal) { showWithdrawSheet = false }
            }
        )
    }
}

@Composable
private fun TransactionRowCard(
    tx: WalletTransaction,
    dateFormatter: SimpleDateFormat
) {
    val isIncoming = tx.typeEnum in listOf(TxType.DEPOSIT, TxType.PRIZE, TxType.ADMIN_CREDIT, TxType.REFUND)
    val accent = if (isIncoming) EsewaGreen else LiveCrimson
    val dateLabel = tx.createdAt?.toDate()?.let { dateFormatter.format(it) } ?: "Syncing..."

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f))
            ) {
                Icon(
                    imageVector = if (isIncoming) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(tx.typeEnum.label, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                if (tx.note.isNotBlank()) {
                    Text(tx.note, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2)
                }
                Text(
                    text = buildString {
                        append(dateLabel)
                        if (tx.referenceCode.isNotBlank()) append(" • Ref: ${tx.referenceCode}")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${if (isIncoming) "+" else "-"}Rs. ${tx.amount}",
                    style = MaterialTheme.typography.titleMedium,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                TxStatusPill(tx.statusEnum)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EsewaDepositSheet(
    appSettings: AppSettings,
    defaultEsewaId: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var amount by remember { mutableStateOf("100") }
    var senderEsewaId by remember { mutableStateOf(defaultEsewaId) }
    var referenceCode by remember { mutableStateOf("") }
    var showZoomQr by remember { mutableStateOf(false) }
    val qrBitmap = remember(appSettings.esewaQrBase64) {
        decodeBase64ToImageBitmap(appSettings.esewaQrBase64)
    }
    val presets = listOf("50", "100", "250", "500", "1000")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianCard
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "DEPOSIT VIA ESEWA / QR",
                style = MaterialTheme.typography.headlineMedium,
                color = EsewaGreen
            )
            Text(
                text = "Step 1: Scan the QR code (or send to the eSewa number below).\nStep 2: Enter your sender number & Transaction Reference Code for verification.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            // Admin Uploaded QR Code Display
            if (qrBitmap != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(2.dp, EsewaGreen),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showZoomQr = true }
                        .testTag("deposit_qr_card")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = ObsidianBg, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "SCAN WITH ESEWA / FONEPAY",
                                style = MaterialTheme.typography.labelLarge,
                                color = ObsidianBg
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Image(
                            bitmap = qrBitmap,
                            contentDescription = "Admin eSewa payment QR code",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(210.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Tap QR code to zoom full screen",
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianCard
                        )
                    }
                }
            }

            // Merchant Info Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = EsewaGreen.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, EsewaGreen.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Text("eSewa Merchant Number", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                text = appSettings.esewaMerchantNumber,
                                style = MaterialTheme.typography.headlineSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "${appSettings.esewaMerchantName} • Code: ${appSettings.esewaMerchantCode}",
                                style = MaterialTheme.typography.bodySmall,
                                color = EsewaGreen
                            )
                        }
                        IconButton(
                            onClick = { copyToClipboard(context, "eSewa Number", appSettings.esewaMerchantNumber) }
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy eSewa number", tint = EsewaGreen)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            openEsewaApp(
                                context = context,
                                merchantCode = appSettings.esewaMerchantCode,
                                amount = amount.toLongOrNull() ?: 0L,
                                environment = appSettings.esewaEnvironment
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, EsewaGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = EsewaGreen, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("OPEN ESEWA APP / PORTAL", color = EsewaGreen, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Quick amount chips
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                presets.forEach { preset ->
                    FilterChip(
                        selected = amount == preset,
                        onClick = { amount = preset },
                        label = { Text("Rs. $preset") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EsewaGreen,
                            selectedLabelColor = ObsidianBg
                        )
                    )
                }
            }

            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it.filter { ch -> ch.isDigit() } },
                label = { Text("Amount (NPR) • Min Rs. ${appSettings.minDeposit}") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("deposit_amount_input")
            )

            OutlinedTextField(
                value = senderEsewaId,
                onValueChange = { senderEsewaId = it.filter { ch -> ch.isDigit() } },
                label = { Text("Your eSewa Mobile Number") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("deposit_esewa_id_input")
            )

            OutlinedTextField(
                value = referenceCode,
                onValueChange = { referenceCode = it },
                label = { Text("eSewa Reference / Transaction Code") },
                placeholder = { Text("e.g. 000ABCD") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("deposit_ref_code_input")
            )

            Button(
                onClick = { onSubmit(amount, senderEsewaId, referenceCode) },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EsewaGreen,
                    contentColor = ObsidianBg
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_deposit_button")
            ) {
                if (isBusy) CircularProgressIndicator(Modifier.size(20.dp), ObsidianBg, strokeWidth = 2.dp)
                else Text("SUBMIT DEPOSIT FOR VERIFICATION", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showZoomQr && qrBitmap != null) {
        Dialog(onDismissRequest = { showZoomQr = false }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                border = BorderStroke(2.dp, EsewaGreen)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(18.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(appSettings.esewaMerchantName, style = MaterialTheme.typography.titleMedium, color = ObsidianBg)
                        IconButton(onClick = { showZoomQr = false }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close QR preview", tint = ObsidianBg)
                        }
                    }
                    Image(
                        bitmap = qrBitmap,
                        contentDescription = "Full-size payment QR code",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(280.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "eSewa: ${appSettings.esewaMerchantNumber}",
                        style = MaterialTheme.typography.labelLarge,
                        color = ObsidianBg
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EsewaWithdrawSheet(
    appSettings: AppSettings,
    availableWinning: Long,
    defaultEsewaId: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var amount by remember { mutableStateOf("") }
    var receiverEsewaId by remember { mutableStateOf(defaultEsewaId) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianCard
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "WITHDRAW TO ESEWA",
                style = MaterialTheme.typography.headlineMedium,
                color = ChampionshipGold
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ObsidianBg,
                border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(14.dp)
                ) {
                    Text("Available Winnings", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Text("Rs. $availableWinning", style = MaterialTheme.typography.titleLarge, color = ChampionshipGold)
                }
            }

            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it.filter { ch -> ch.isDigit() } },
                label = { Text("Withdraw Amount (Min Rs. ${appSettings.minWithdraw})") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("withdraw_amount_input")
            )

            OutlinedTextField(
                value = receiverEsewaId,
                onValueChange = { receiverEsewaId = it.filter { ch -> ch.isDigit() } },
                label = { Text("Your eSewa Mobile Number (10 digits)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("withdraw_esewa_id_input")
            )

            Text(
                text = "Payouts are sent directly to your eSewa wallet after admin review (typically within 15–60 minutes).",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )

            Button(
                onClick = { onSubmit(amount, receiverEsewaId) },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ChampionshipGold,
                    contentColor = ObsidianBg
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_withdraw_button")
            ) {
                if (isBusy) CircularProgressIndicator(Modifier.size(20.dp), ObsidianBg, strokeWidth = 2.dp)
                else Text("REQUEST ESEWA PAYOUT", fontWeight = FontWeight.Bold)
            }
        }
    }
}
