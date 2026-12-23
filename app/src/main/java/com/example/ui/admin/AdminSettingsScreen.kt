package com.example.ui.admin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppSettings
import com.example.data.EsewaEnv
import com.example.ui.components.decodeBase64ToImageBitmap
import com.example.ui.components.encodeQrImageUriToBase64
import com.example.ui.theme.AdminCyan
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.EsewaGreen
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WhatsAppGreen
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminSettingsScreen(
    settings: AppSettings,
    isRefreshing: Boolean,
    isBusy: Boolean,
    onRefresh: () -> Unit,
    onSave: (AppSettings) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var whatsapp by remember(settings.supportWhatsapp) { mutableStateOf(settings.supportWhatsapp) }
    var email by remember(settings.supportEmail) { mutableStateOf(settings.supportEmail) }
    var hours by remember(settings.supportHours) { mutableStateOf(settings.supportHours) }
    var merchantNumber by remember(settings.esewaMerchantNumber) { mutableStateOf(settings.esewaMerchantNumber) }
    var merchantName by remember(settings.esewaMerchantName) { mutableStateOf(settings.esewaMerchantName) }
    var merchantCode by remember(settings.esewaMerchantCode) { mutableStateOf(settings.esewaMerchantCode) }
    var esewaEnv by remember(settings.esewaEnvironment) { mutableStateOf(settings.esewaEnvEnum) }
    var qrBase64 by remember(settings.esewaQrBase64) { mutableStateOf(settings.esewaQrBase64) }
    var globalRules by remember(settings.globalGameRules) { mutableStateOf(settings.globalGameRules) }
    var minDeposit by remember(settings.minDeposit) { mutableStateOf(settings.minDeposit.toString()) }
    var minWithdraw by remember(settings.minWithdraw) { mutableStateOf(settings.minWithdraw.toString()) }
    var banner by remember(settings.announcementBanner) { mutableStateOf(settings.announcementBanner) }
    var maintenance by remember(settings.maintenanceMode) { mutableStateOf(settings.maintenanceMode) }
    var isProcessingQr by remember { mutableStateOf(false) }
    var qrError by remember { mutableStateOf<String?>(null) }

    val qrPreviewBitmap = remember(qrBase64) { decodeBase64ToImageBitmap(qrBase64) }

    // Zero-permission Android Photo Picker for uploading Admin's payment QR code
    val pickQrLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessingQr = true
                qrError = null
                val result = encodeQrImageUriToBase64(context, uri)
                isProcessingQr = false
                result.onSuccess { encoded ->
                    qrBase64 = encoded
                }.onFailure { err ->
                    qrError = err.message ?: "Could not process QR image."
                }
            }
        }
    }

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
        ) {
            item {
                Text("APP CONFIGURATION", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text("Changes sync live to every Fire Arena NP player.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }

            // Payment QR Code Upload Card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, EsewaGreen.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = EsewaGreen)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("PAYMENT QR CODE (ESEWA / FONEPAY)", style = MaterialTheme.typography.titleMedium, color = EsewaGreen)
                        }
                        Text(
                            text = "Upload your QR code image so players can scan & pay directly when depositing funds. Remember to tap 'Publish Live Settings' below to save.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )

                        if (qrPreviewBitmap != null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            ) {
                                Image(
                                    bitmap = qrPreviewBitmap,
                                    contentDescription = "Uploaded payment QR preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(200.dp)
                                        .padding(10.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ObsidianBg,
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(20.dp)
                                ) {
                                    Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(36.dp))
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("No QR code uploaded yet", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                        }

                        if (qrError != null) {
                            Text(qrError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = LiveCrimson)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    pickQrLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !isProcessingQr,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EsewaGreen, contentColor = ObsidianBg),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("upload_qr_button")
                            ) {
                                if (isProcessingQr) {
                                    CircularProgressIndicator(Modifier.size(18.dp), ObsidianBg, strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (qrPreviewBitmap != null) "REPLACE QR" else "UPLOAD QR", fontWeight = FontWeight.Bold)
                                }
                            }
                            if (qrBase64.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { qrBase64 = "" },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.6f)),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove QR", tint = LiveCrimson, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Global Tournament Rules Card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Gavel, contentDescription = null, tint = ChampionshipGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("GLOBAL GAME RULES", style = MaterialTheme.typography.titleMedium, color = ChampionshipGold)
                        }
                        Text(
                            text = "These rules appear in every tournament room by default. You can also customize rules per room inside the Rooms tab.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        OutlinedTextField(
                            value = globalRules,
                            onValueChange = { globalRules = it.take(1500) },
                            label = { Text("Rules shown to players") },
                            minLines = 4,
                            maxLines = 8,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("global_rules_input")
                        )
                    }
                }
            }

            // WhatsApp Support Config
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, WhatsAppGreen.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = WhatsAppGreen)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("CUSTOMER SERVICE (WHATSAPP)", style = MaterialTheme.typography.titleMedium, color = WhatsAppGreen)
                        }
                        OutlinedTextField(value = whatsapp, onValueChange = { whatsapp = it }, label = { Text("WhatsApp Support Number") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Support Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = hours, onValueChange = { hours = it }, label = { Text("Support Hours") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            // eSewa Gateway Config
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, EsewaGreen.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = EsewaGreen)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ESEWA WALLET DETAILS", style = MaterialTheme.typography.titleMedium, color = EsewaGreen)
                        }
                        OutlinedTextField(value = merchantNumber, onValueChange = { merchantNumber = it.filter(Char::isDigit) }, label = { Text("eSewa Receiver Number") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = merchantName, onValueChange = { merchantName = it }, label = { Text("Merchant / Account Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = merchantCode, onValueChange = { merchantCode = it }, label = { Text("eSewa Product / Merchant Code") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                        Text("Gateway Mode", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            EsewaEnv.entries.forEach { env ->
                                FilterChip(
                                    selected = esewaEnv == env,
                                    onClick = { esewaEnv = env },
                                    label = { Text(env.name) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = EsewaGreen, selectedLabelColor = ObsidianBg)
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = minDeposit, onValueChange = { minDeposit = it.filter(Char::isDigit) }, label = { Text("Min Deposit (Rs)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = minWithdraw, onValueChange = { minWithdraw = it.filter(Char::isDigit) }, label = { Text("Min Withdraw (Rs)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Broadcast & Maintenance
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                        Text("ANNOUNCEMENT & CONTROLS", style = MaterialTheme.typography.titleMedium, color = AdminCyan)
                        OutlinedTextField(value = banner, onValueChange = { banner = it }, label = { Text("Live Ticker Banner") }, minLines = 2, maxLines = 3, modifier = Modifier.fillMaxWidth())
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Maintenance Mode", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text("Displays warning banner in Player App", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Switch(checked = maintenance, onCheckedChange = { maintenance = it })
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        onSave(
                            AppSettings(
                                supportWhatsapp = whatsapp,
                                supportEmail = email,
                                supportHours = hours,
                                esewaMerchantNumber = merchantNumber,
                                esewaMerchantName = merchantName,
                                esewaMerchantCode = merchantCode,
                                esewaEnvironment = esewaEnv.name,
                                esewaQrBase64 = qrBase64,
                                globalGameRules = globalRules,
                                minDeposit = minDeposit.toLongOrNull() ?: 50L,
                                minWithdraw = minWithdraw.toLongOrNull() ?: 100L,
                                announcementBanner = banner,
                                maintenanceMode = maintenance
                            )
                        )
                    },
                    enabled = !isBusy && !isProcessingQr,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AdminCyan, contentColor = ObsidianBg),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_admin_settings_button")
                ) {
                    if (isBusy) CircularProgressIndicator(Modifier.size(20.dp), ObsidianBg, strokeWidth = 2.dp)
                    else {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("PUBLISH LIVE SETTINGS", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
