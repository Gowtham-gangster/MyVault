package com.myvault.personal.ui.screens.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.myvault.personal.R
import com.myvault.personal.ui.components.PinDotsIndicator
import com.myvault.personal.ui.components.PinPad
import com.myvault.personal.ui.theme.DangerRed
import kotlinx.coroutines.delay

@Composable
fun PinLockScreen(
    viewModel: AuthViewModel,
    onUnlockSuccess: () -> Unit
) {
    val pinInput by viewModel.pinInput.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val isError by viewModel.isError.collectAsState()
    val isProcessingPin by viewModel.isProcessingPin.collectAsState()
    val remainingLockoutSeconds by viewModel.remainingLockoutSeconds.collectAsState()
    val context = LocalContext.current
    val activity = context as? FragmentActivity

    // Check lockout on start and trigger biometric prompt only if NOT locked out
    LaunchedEffect(Unit) {
        viewModel.checkAndStartLockoutCountdown()
        if (activity != null && viewModel.isBiometricAvailable && viewModel.isBiometricEnabled && remainingLockoutSeconds <= 0L) {
            viewModel.triggerBiometricPrompt(activity, onUnlockSuccess)
        }
    }

    // State-driven PIN validation:
    // When the 4th digit is entered, Compose immediately recomposes and renders the 4th filled dot.
    // LaunchedEffect then waits a short, intentional 200ms before validating,
    // guaranteeing all 4 dots (● ● ● ●) are clearly seen by the user before navigation.
    LaunchedEffect(pinInput) {
        if (pinInput.length == 4 && !isProcessingPin && remainingLockoutSeconds <= 0L) {
            delay(200)
            viewModel.validateUnlockPin(onUnlockSuccess)
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 36.dp),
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
                    modifier = Modifier.size(80.dp),
                    contentScale = ContentScale.Fit
                )

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "Unlock MyVault",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (remainingLockoutSeconds > 0L) {
                        "Vault locked due to repeated failed attempts"
                    } else {
                        "Enter your 4-digit PIN to access documents"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (remainingLockoutSeconds > 0L) DangerRed else MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(32.dp))

                PinDotsIndicator(
                    pinLength = 4,
                    currentLength = pinInput.length,
                    isError = isError
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (remainingLockoutSeconds > 0L) {
                    Text(
                        text = "Too many incorrect attempts.\nTry again in ${remainingLockoutSeconds}s.",
                        color = DangerRed,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                } else if (errorMessage != null) {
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
                    viewModel.onDigit(digit)
                },
                onDeleteClick = {
                    viewModel.onDelete()
                },
                isEnabled = !isProcessingPin && pinInput.length < 4 && remainingLockoutSeconds <= 0L,
                showBiometric = viewModel.isBiometricAvailable && viewModel.isBiometricEnabled && remainingLockoutSeconds <= 0L,
                onBiometricClick = {
                    activity?.let {
                        viewModel.triggerBiometricPrompt(it, onUnlockSuccess)
                    }
                }
            )
        }
    }
}
