package et.ethiobridge.app.ui.screens.auth

import android.accounts.AccountManager
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import et.ethiobridge.app.R
import et.ethiobridge.app.ui.components.EthioBridgeLogo
import et.ethiobridge.app.ui.components.LanguageToggleButton
import et.ethiobridge.app.ui.theme.*

@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    onLoginSuccess: () -> Unit,
    onNavigateToRegister: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    var passwordVisible by remember { mutableStateOf(false) }
    var socialDialogProvider by remember { mutableStateOf<String?>(null) }
    var socialEmail by remember { mutableStateOf("") }
    var socialName by remember { mutableStateOf("") }
    var showForgotDialog by remember { mutableStateOf(false) }
    var forgotEmail by remember { mutableStateOf("") }
    var showPhoneOtpDialog by remember { mutableStateOf(false) }
    var otpPhone by remember { mutableStateOf("+251 9") }
    var otpCode by remember { mutableStateOf("") }

    val googleAccountLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val accountName = result.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
            if (!accountName.isNullOrBlank()) {
                viewModel.socialLogin("Google", accountName, accountName.substringBefore("@"))
                return@rememberLauncherForActivityResult
            }
        }
        socialDialogProvider = "Google"
    }

    if (state.isSuccess) {
        onLoginSuccess()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AlabasterBackground)
            .padding(24.dp)
    ) {
        LanguageToggleButton(modifier = Modifier.align(Alignment.TopEnd))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(36.dp))

            // App Logo & Title
            EthioBridgeLogo(size = 72.dp)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineLarge,
                color = DeepCharcoal,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = SlateSteelBlue
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Main Auth Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    // Continue with Google button
                    Surface(
                        color = SurfaceWhite,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, WarmTaupe.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .clickable(enabled = !state.isLoading) {
                                try {
                                    @Suppress("DEPRECATION")
                                    val intent = AccountManager.newChooseAccountIntent(
                                        null, null, arrayOf("com.google"),
                                        false, null, null, null, null
                                    )
                                    googleAccountLauncher.launch(intent)
                                } catch (_: Exception) {
                                    socialDialogProvider = "Google"
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF4285F4)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("G", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.continue_google),
                                color = DeepCharcoal,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Continue with Facebook button
                    Surface(
                        color = SurfaceWhite,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, WarmTaupe.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .clickable(enabled = !state.isLoading) {
                                socialDialogProvider = "Facebook"
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1877F2)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("f", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.continue_facebook),
                                color = DeepCharcoal,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Continue with Phone SMS OTP button
                    Surface(
                        color = SurfaceWhite,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, JewelCyan.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .clickable(enabled = !state.isLoading) {
                                showPhoneOtpDialog = true
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Phone,
                                contentDescription = null,
                                tint = JewelCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Continue with Phone SMS OTP",
                                color = JewelCyan,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // OR divider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = WarmTaupe.copy(alpha = 0.4f))
                        Text(
                            text = "  ${stringResource(R.string.or_divider)}  ",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = SlateSteelBlue
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), color = WarmTaupe.copy(alpha = 0.4f))
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = state.emailOrUsername,
                        onValueChange = { viewModel.onEmailChange(it) },
                        label = { Text(stringResource(R.string.email_or_username)) },
                        placeholder = { Text("seeker1@ethiobridge.et") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = state.password,
                        onValueChange = { viewModel.onPasswordChange(it) },
                        label = { Text(stringResource(R.string.password)) },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = "Toggle password",
                                    tint = SlateSteelBlue
                                )
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Remember me + Forgot Password?
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { viewModel.onRememberMeChange(!state.rememberMe) }
                        ) {
                            Checkbox(
                                checked = state.rememberMe,
                                onCheckedChange = { viewModel.onRememberMeChange(it) }
                            )
                            Text(
                                text = stringResource(R.string.remember_me),
                                fontSize = 12.sp,
                                color = DeepCharcoal
                            )
                        }
                        TextButton(onClick = {
                            forgotEmail = state.emailOrUsername
                            showForgotDialog = true
                        }) {
                            Text(
                                text = stringResource(R.string.forgot_password),
                                fontSize = 12.sp,
                                color = JewelCyan,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (state.errorMessage != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = state.errorMessage!!,
                            color = DangerRed,
                            fontSize = 12.sp
                        )
                    }
                    if (state.infoMessage != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = state.infoMessage!!,
                            color = SuccessGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { viewModel.login() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = JewelCyan),
                        enabled = !state.isLoading
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(color = SurfaceWhite, modifier = Modifier.size(20.dp))
                        } else {
                            Text(stringResource(R.string.sign_in), color = SurfaceWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Quick Personas Helper
            Text(
                text = stringResource(R.string.quick_test_prompt),
                style = MaterialTheme.typography.labelSmall,
                color = SlateSteelBlue
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(viewModel.testPersonas) { p ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(SurfaceWhite)
                            .border(1.dp, WarmTaupe.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .clickable { viewModel.quickLoginAs(p.id) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = p.name,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DeepCharcoal
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            TextButton(onClick = onNavigateToRegister) {
                Text(stringResource(R.string.no_account_register), color = JewelCyan, fontSize = 13.sp)
            }
        }
    }

    // Social Login Account Dialog (Google / Facebook fallback if no device account chosen)
    if (socialDialogProvider != null) {
        val provider = socialDialogProvider!!
        AlertDialog(
            onDismissRequest = { socialDialogProvider = null },
            title = { Text("Continue with $provider", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = socialName,
                        onValueChange = { socialName = it },
                        label = { Text(stringResource(R.string.full_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = socialEmail,
                        onValueChange = { socialEmail = it },
                        label = { Text(stringResource(R.string.email_address)) },
                        placeholder = { Text("user@gmail.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val emailVal = socialEmail.trim()
                        val nameVal = socialName.trim()
                        socialDialogProvider = null
                        viewModel.socialLogin(provider, emailVal, nameVal)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = JewelCyan)
                ) {
                    Text(stringResource(R.string.sign_in), color = SurfaceWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { socialDialogProvider = null }) {
                    Text(stringResource(R.string.dismiss))
                }
            }
        )
    }

    // Forgot Password Dialog
    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            title = { Text(stringResource(R.string.forgot_password), fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = forgotEmail,
                    onValueChange = { forgotEmail = it },
                    label = { Text(stringResource(R.string.email_or_username)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showForgotDialog = false
                        viewModel.sendForgotPassword(forgotEmail)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = JewelCyan)
                ) {
                    Text("Send Reset", color = SurfaceWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotDialog = false }) {
                    Text(stringResource(R.string.dismiss))
                }
            }
        )
    }

    // Phone SMS OTP Login Dialog
    if (showPhoneOtpDialog) {
        AlertDialog(
            onDismissRequest = { showPhoneOtpDialog = false },
            title = { Text("Phone SMS OTP Sign In", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = otpPhone,
                        onValueChange = { otpPhone = it },
                        label = { Text(stringResource(R.string.phone_number)) },
                        placeholder = { Text("0911223344 or +251 9...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { viewModel.sendPhoneLoginOtp(otpPhone) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Send SMS OTP", color = JewelCyan, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedTextField(
                        value = otpCode,
                        onValueChange = { otpCode = it },
                        label = { Text("6-Digit OTP Code") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPhoneOtpDialog = false
                        viewModel.loginWithPhoneOtp(otpPhone, otpCode)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = JewelCyan)
                ) {
                    Text(stringResource(R.string.sign_in), color = SurfaceWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPhoneOtpDialog = false }) {
                    Text(stringResource(R.string.dismiss))
                }
            }
        )
    }
}
