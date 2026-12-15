package et.ethiobridge.app.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
    var showForgotDialog by remember { mutableStateOf(false) }
    var forgotEmail by remember { mutableStateOf("") }

    if (state.isSuccess) {
        onLoginSuccess()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AlabasterBackground)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // App Logo & Title
        EthioBridgeLogo(size = 76.dp)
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

        Spacer(modifier = Modifier.height(14.dp))

        // Centered Language Selector with "Language" label
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Language",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = DeepCharcoal
            )
            Spacer(modifier = Modifier.width(10.dp))
            LanguageToggleButton()
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Main Auth Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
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
}
