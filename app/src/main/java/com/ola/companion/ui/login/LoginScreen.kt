package com.ola.companion.ui.login

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ElectricMoped
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ola.companion.R
import com.ola.companion.data.OlaRepository
import com.ola.companion.data.Result
import com.ola.companion.ui.common.ExpressiveCard
import com.ola.companion.ui.common.EyebrowRow
import com.ola.companion.ui.common.ScallopedBurstShape
import com.ola.companion.ui.common.bouncyClickable
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(repo: OlaRepository, onContinue: () -> Unit) {
    val setupContext = androidx.compose.ui.platform.LocalContext.current
    var configured by remember { mutableStateOf(com.ola.companion.data.Graph.isConfigured(setupContext)) }
    if (!configured) {
        BackendSetupScreen()
        return
    }
    val cs = MaterialTheme.colorScheme
    var mobile by remember { mutableStateOf("") }
    var otpStep by remember { mutableStateOf(false) }
    var verificationId by remember { mutableStateOf("") }
    var otp by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var signedIn by remember(repo) { mutableStateOf(repo.isLive) }
    val scope = rememberCoroutineScope()

    if (signedIn) {
        VehicleSelectionScreen(
            repo = repo,
            onVehicleSelected = onContinue,
            onNoVehicles = onContinue,
            autoSelectSingle = true,
            onSignOut = {
                repo.signOut()
                signedIn = false
                otpStep = false
                verificationId = ""
                otp = ""
                mobile = ""
                message = null
            },
        )
        return
    }

    val inf = rememberInfiniteTransition(label = "brandBurst")
    val spin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(24000, easing = LinearEasing)),
        label = "spin",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.surface)
            .systemBarsPadding()
            .padding(22.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = spin }
                        .clip(ScallopedBurstShape)
                        .background(cs.primaryContainer),
                )
                Icon(
                    Icons.Rounded.ElectricMoped,
                    contentDescription = null,
                    tint = cs.onPrimaryContainer,
                    modifier = Modifier.size(26.dp),
                )
            }
            Column {
                Text(
                    androidx.compose.ui.res.stringResource(com.ola.companion.R.string.app_name),
                    style = MaterialTheme.typography.headlineLarge,
                    color = cs.onSurface,
                )
                Text("Independent Ola S1 Client", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            }
        }

        Spacer(Modifier.height(24.dp))

        ExpressiveCard(Modifier.fillMaxWidth(), cornerRadius = 30.dp, padding = 22.dp) {
            EyebrowRow(left = if (otpStep) "Step 2 of 2 · Verify OTP" else "Step 1 of 2 · Sign in")
            Spacer(Modifier.height(8.dp))
            Text(
                if (otpStep) "Enter the one-time code sent to +91 $mobile." else "Sign in with the mobile number registered to your Ola S1.",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))

            AnimatedContent(
                targetState = otpStep,
                transitionSpec = {
                    (slideInHorizontally { it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 3 } + fadeOut())
                },
                label = "loginStep",
            ) { isOtp ->
                if (!isOtp) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            Modifier
                                .height(56.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(cs.surfaceContainerHigh)
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("+91", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                        }
                        OutlinedTextField(
                            value = mobile,
                            onValueChange = { mobile = it.filter(Char::isDigit).take(10) },
                            enabled = !busy,
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            placeholder = { Text("10-digit mobile", color = cs.outline) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = cs.surfaceContainerHighest,
                                unfocusedContainerColor = cs.surfaceContainerHigh,
                                focusedBorderColor = cs.primary,
                                unfocusedBorderColor = Color.Transparent,
                                focusedTextColor = cs.onSurface,
                                unfocusedTextColor = cs.onSurface,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    Column {
                        OutlinedTextField(
                            value = otp,
                            onValueChange = { otp = it.filter(Char::isDigit).take(6) },
                            enabled = !busy,
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            placeholder = { Text("6-digit OTP code", color = cs.outline) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = cs.surfaceContainerHighest,
                                unfocusedContainerColor = cs.surfaceContainerHigh,
                                focusedBorderColor = cs.primary,
                                unfocusedBorderColor = Color.Transparent,
                                focusedTextColor = cs.onSurface,
                                unfocusedTextColor = cs.onSurface,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Change phone number",
                            style = MaterialTheme.typography.labelLarge,
                            color = cs.primary,
                            modifier = Modifier.bouncyClickable(enabled = !busy) {
                                otpStep = false
                                otp = ""
                                message = null
                            },
                        )
                    }
                }
            }

            message?.let {
                Spacer(Modifier.height(12.dp))
                Text(it, style = MaterialTheme.typography.bodyMedium, color = cs.tertiary)
            }

            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(CircleShape)
                    .background(cs.primary)
                    .bouncyClickable(enabled = !busy) {
                        scope.launch {
                            message = null
                            busy = true
                            try {
                                if (!otpStep) {
                                    if (mobile.length != 10) {
                                        message = "Enter a 10-digit number."
                                        return@launch
                                    }
                                    val init = repo.initializeSession()
                                    if (init is Result.Err) {
                                        message = "Could not start session: ${init.message}"
                                        return@launch
                                    }
                                    when (val r = repo.requestOtp(mobile)) {
                                        is Result.Ok -> {
                                            val id = r.value.verificationId
                                            if (id == null) {
                                                message = r.value.text ?: "No verification code was requested. Try again."
                                                return@launch
                                            }
                                            verificationId = id.toString()
                                            otpStep = true
                                            message = r.value.text ?: "Code sent."
                                        }
                                        is Result.Err -> message = r.message
                                    }
                                } else {
                                    if (otp.length != 6) {
                                        message = "Enter the 6-digit code."
                                        return@launch
                                    }
                                    when (val r = repo.verifyOtp(mobile, verificationId, otp)) {
                                        is Result.Ok -> signedIn = true
                                        is Result.Err -> message = r.message
                                    }
                                }
                            } finally {
                                busy = false
                            }
                        }
                    },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    if (otpStep) Icons.Rounded.Verified else Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = cs.onPrimary,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    when {
                        busy -> "Working…"
                        otpStep -> "Verify & continue"
                        else -> "Send one-time code"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onPrimary,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Spacer(Modifier.height(18.dp))
        Image(
            painter = painterResource(R.drawable.hero_teal),
            contentDescription = "Ola S1",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxWidth().height(112.dp),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "Not affiliated with Ola Electric · talks to your configured backend with local encrypted token storage.",
            style = MaterialTheme.typography.bodyMedium,
            color = cs.outline,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun BackendSetupScreen() {
    val cs = MaterialTheme.colorScheme
    val context = androidx.compose.ui.platform.LocalContext.current
    var host by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.surface)
            .systemBarsPadding()
            .padding(22.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            androidx.compose.ui.res.stringResource(com.ola.companion.R.string.app_name),
            style = MaterialTheme.typography.headlineLarge,
            color = cs.onSurface,
        )
        Text("First-time setup", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
        Spacer(Modifier.height(20.dp))

        ExpressiveCard(Modifier.fillMaxWidth(), cornerRadius = 30.dp, padding = 22.dp) {
            Text("Backend host", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
            Spacer(Modifier.height(8.dp))
            Text(
                "Enter the base URL of the vehicle backend this app should talk to " +
                    "(for example https://your-host.example.com/). It's stored only on this device.",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = host,
                onValueChange = { host = it.trim(); error = null },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                placeholder = { Text("https://host/", color = cs.outline) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = cs.surfaceContainerHighest,
                    unfocusedContainerColor = cs.surfaceContainerHigh,
                    focusedBorderColor = cs.primary,
                    unfocusedBorderColor = Color.Transparent,
                    focusedTextColor = cs.onSurface,
                    unfocusedTextColor = cs.onSurface,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            error?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, style = MaterialTheme.typography.bodyMedium, color = cs.error)
            }
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(CircleShape)
                    .background(cs.primary)
                    .bouncyClickable {
                        val normalized = com.ola.companion.data.Graph.normalizeBaseUrl(host)
                        if (normalized.isBlank()) {
                            error = "Enter a valid URL."
                            return@bouncyClickable
                        }
                        com.ola.companion.data.Graph.tokenStore(context).backendBaseUrl = normalized
                        com.ola.companion.data.Graph.resetRepository()
                        (context as? android.app.Activity)?.recreate()
                    },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Save & continue",
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onPrimary,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
