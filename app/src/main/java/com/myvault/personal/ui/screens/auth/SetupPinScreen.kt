package com.myvault.personal.ui.screens.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myvault.personal.R
import com.myvault.personal.ui.components.PinDotsIndicator
import com.myvault.personal.ui.components.PinPad
import com.myvault.personal.ui.theme.DangerRed
import kotlinx.coroutines.delay

@Composable
fun SetupPinScreen(
    viewModel: AuthViewModel,
    onSetupComplete: () -> Unit
) {
    val step by viewModel.setupStep.collectAsState()
    val pinInput by viewModel.pinInput.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val isError by viewModel.isError.collectAsState()
    val isProcessingPin by viewModel.isProcessingPin.collectAsState()

    // State-driven Setup PIN step transition & confirmation:
    // When 4 digits are entered, Compose immediately recomposes and renders the 4th filled dot.
    // LaunchedEffect then waits a short, intentional 200ms before advancing to Confirm PIN or completing setup,
    // guaranteeing all 4 dots (● ● ● ●) are clearly seen by the user before screen transitions.
    LaunchedEffect(pinInput, step) {
        if (pinInput.length == 4 && !isProcessingPin) {
            when (step) {
                AuthViewModel.SetupStep.ENTER_PIN -> {
                    delay(200)
                    viewModel.completeEnterPinStep()
                }
                AuthViewModel.SetupStep.CONFIRM_PIN -> {
                    delay(200)
                    viewModel.validateConfirmPin(onSetupComplete)
                }
                else -> {}
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        if (step == AuthViewModel.SetupStep.ENABLE_BIOMETRIC) {
            // Biometric opt-in prompt
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Fingerprint,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(52.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Enable fingerprint authentication?",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Unlock your personal vault faster and securely with your fingerprint.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(36.dp))

                Button(
                    onClick = { viewModel.setBiometricEnabled(true, onSetupComplete) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Enable", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = { viewModel.setBiometricEnabled(false, onSetupComplete) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Skip", fontSize = 16.sp, fontWeight = FontWeight.Normal)
                }
            }
        } else {
            // PIN Entry & Confirmation
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 24.dp)
                ) {
                    // Exact Original MyVault App Icon
                    Image(
                        painter = painterResource(id = R.drawable.app_icon),
                        contentDescription = "MyVault App Icon",
                        modifier = Modifier.size(76.dp),
                        contentScale = ContentScale.Fit
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = if (step == AuthViewModel.SetupStep.ENTER_PIN) "Create PIN" else "Confirm PIN",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = if (step == AuthViewModel.SetupStep.ENTER_PIN) "Enter a 4-digit PIN for your vault" else "Re-enter your 4-digit PIN to confirm",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(32.dp))

                    PinDotsIndicator(
                        pinLength = 4,
                        currentLength = pinInput.length,
                        isError = isError
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage!!,
                            color = DangerRed,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                PinPad(
                    onDigitClick = { digit ->
                        viewModel.onSetupDigit(digit)
                    },
                    onDeleteClick = {
                        viewModel.onDelete()
                    },
                    isEnabled = !isProcessingPin && pinInput.length < 4,
                    showBiometric = false
                )
            }
        }
    }
}
