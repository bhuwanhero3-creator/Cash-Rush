package com.example.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.formatPhoneE164
import com.example.data.isValidPhoneForCountry
import com.example.ui.theme.EsewaGreen
import com.example.ui.theme.FireOrange
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

enum class AuthMode {
    LOGIN,
    REGISTER
}

private data class CountryDialOption(val code: String, val label: String)

private val countryOptions = listOf(
    CountryDialOption("+977", "NP +977"),
    CountryDialOption("+91", "IN +91"),
    CountryDialOption("+1", "US +1")
)

@Composable
fun PlayerAuthCard(
    authMode: AuthMode,
    onAuthModeChange: (AuthMode) -> Unit,
    isLoading: Boolean,
    errorMessage: String?,
    onContinueWithGoogle: (displayName: String, phoneE164: String, localDigits: String) -> Unit
) {
    var displayName by remember { mutableStateOf("") }
    var selectedCountry by remember { mutableStateOf(countryOptions.first()) }
    var phoneDigits by remember { mutableStateOf("") }
    var phoneValidationError by remember { mutableStateOf<String?>(null) }

    fun submitWithOptionalPhone(requirePhone: Boolean) {
        val digits = phoneDigits.filter { it.isDigit() }
        if (requirePhone || digits.isNotEmpty()) {
            if (!isValidPhoneForCountry(selectedCountry.code, digits)) {
                phoneValidationError = if (selectedCountry.code == "+977") {
                    "Enter a valid 10-digit Nepali mobile number."
                } else {
                    "Enter a valid mobile number."
                }
                return
            }
            onContinueWithGoogle(
                displayName,
                formatPhoneE164(selectedCountry.code, digits),
                digits
            )
        } else {
            onContinueWithGoogle(displayName, "", "")
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ObsidianCard.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(18.dp)
        ) {
            // Segmented Login / Register switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianBg)
                    .padding(4.dp)
            ) {
                AuthModeTab(
                    label = "LOGIN",
                    selected = authMode == AuthMode.LOGIN,
                    enabled = !isLoading,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("auth_tab_login"),
                    onClick = { onAuthModeChange(AuthMode.LOGIN) }
                )
                AuthModeTab(
                    label = "REGISTER",
                    selected = authMode == AuthMode.REGISTER,
                    enabled = !isLoading,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("auth_tab_register"),
                    onClick = { onAuthModeChange(AuthMode.REGISTER) }
                )
            }

            if (errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LiveCrimson.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = LiveCrimson,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Text(
                text = if (authMode == AuthMode.LOGIN) {
                    "Sign in with your Google account or link your mobile number to continue."
                } else {
                    "Create your player account with Google. Add your mobile number to auto-save it for eSewa payouts."
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            if (authMode == AuthMode.REGISTER) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it.take(40) },
                    label = { Text("Player Name (optional)") },
                    placeholder = { Text("e.g. Bikash FF") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = FireOrange)
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    colors = authFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_name_input")
                )
            }

            // Primary instant Google Sign-In / Register button
            Button(
                onClick = { submitWithOptionalPhone(requirePhone = false) },
                enabled = !isLoading,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF141821)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("google_sign_in_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color(0xFF141821),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("SIGNING IN...", style = MaterialTheme.typography.labelLarge)
                } else {
                    Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = null,
                        tint = FireOrange,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (authMode == AuthMode.LOGIN) {
                            "CONTINUE WITH GOOGLE"
                        } else {
                            "REGISTER WITH GOOGLE"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = ObsidianBorder)
                Text(
                    text = "  OR LINK MOBILE NUMBER  ",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = ObsidianBorder)
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                countryOptions.forEach { option ->
                    FilterChip(
                        selected = selectedCountry.code == option.code,
                        onClick = {
                            selectedCountry = option
                            phoneValidationError = null
                        },
                        label = { Text(option.label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FireOrange.copy(alpha = 0.2f),
                            selectedLabelColor = FireOrange,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedCountry.code == option.code,
                            borderColor = ObsidianBorder,
                            selectedBorderColor = FireOrange
                        ),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }

            OutlinedTextField(
                value = phoneDigits,
                onValueChange = { raw ->
                    phoneDigits = raw.filter { it.isDigit() }.take(15)
                    phoneValidationError = null
                },
                label = { Text("Mobile Number (eSewa / Contact)") },
                placeholder = {
                    Text(if (selectedCountry.code == "+977") "98XXXXXXXX" else "Enter mobile number")
                },
                leadingIcon = {
                    Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = EsewaGreen)
                },
                prefix = {
                    Text(
                        text = "${selectedCountry.code} ",
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                isError = phoneValidationError != null,
                supportingText = phoneValidationError?.let { msg ->
                    { Text(msg, color = LiveCrimson) }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (!isLoading) submitWithOptionalPhone(requirePhone = true)
                    }
                ),
                colors = authFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("phone_number_input")
            )

            Button(
                onClick = { submitWithOptionalPhone(requirePhone = true) },
                enabled = !isLoading,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FireOrange,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("continue_with_phone_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhoneAndroid,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (authMode == AuthMode.LOGIN) {
                        "SAVE MOBILE & SIGN IN"
                    } else {
                        "REGISTER WITH MOBILE"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = EsewaGreen.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, EsewaGreen.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = EsewaGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Your mobile number is saved to your profile & eSewa ID, and verified via Google Sign-In so you never need a password or SMS OTP.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthModeTab(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = if (selected) FireOrange else Color.Transparent
    val textColor = if (selected) Color.White else TextSecondary

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = textColor
        )
    }
}

@Composable
private fun authFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = FireOrange,
    unfocusedBorderColor = ObsidianBorder,
    focusedLabelColor = FireOrange,
    unfocusedLabelColor = TextSecondary,
    cursorColor = FireOrange,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary
)
