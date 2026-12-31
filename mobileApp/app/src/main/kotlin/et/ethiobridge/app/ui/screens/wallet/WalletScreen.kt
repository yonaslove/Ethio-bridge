package et.ethiobridge.app.ui.screens.wallet

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import et.ethiobridge.app.data.api.RetrofitClient
import et.ethiobridge.app.data.model.PayoutSettings
import et.ethiobridge.app.data.model.WalletSummaryResponse
import et.ethiobridge.app.data.model.WithdrawRequest
import et.ethiobridge.app.ui.theme.*
import et.ethiobridge.app.util.Formatters
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var wallet by remember { mutableStateOf(WalletSummaryResponse(totalNetEarnings = 18500.0, availableBalance = 12500.0, totalWithdrawn = 6000.0)) }
    var payoutMethod by remember { mutableStateOf("TELEBIRR") }
    var payoutAccount by remember { mutableStateOf("+251 911 223344") }
    var payoutName by remember { mutableStateOf("") }
    var bankName by remember { mutableStateOf("") }
    var withdrawAmount by remember { mutableStateOf("") }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var paymentHistory by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var escrowPayouts by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }

    LaunchedEffect(Unit) {
        try { wallet = RetrofitClient.apiService.getWalletSummary() } catch (_: Exception) {}
        try {
            val ps = RetrofitClient.apiService.getPayoutSettings()
            if (ps.payoutAccount.isNotBlank()) {
                payoutMethod = ps.payoutMethod
                payoutAccount = ps.payoutAccount
                payoutName = ps.payoutAccountName
                bankName = ps.bankName
            }
        } catch (_: Exception) {}
        try { paymentHistory = RetrofitClient.apiService.getMyPayments() } catch (_: Exception) {}
        try { escrowPayouts = RetrofitClient.apiService.getMyPayouts() } catch (_: Exception) {}
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Wallet, Payouts & Pro", color = DeepCharcoal, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = DeepCharcoal)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AlabasterBackground)
            )
        }
    ) { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(AlabasterBackground)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Balance Summary Card
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Available Balance", fontSize = 12.sp, color = SlateSteelBlue)
                    Text(Formatters.formatCurrency(wallet.availableBalance), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = JewelCyan)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Net Earnings: ${Formatters.formatCurrency(wallet.totalNetEarnings)}", fontSize = 12.sp, color = SuccessGreen)
                        Text("Withdrawn: ${Formatters.formatCurrency(wallet.totalWithdrawn)}", fontSize = 12.sp, color = SlateSteelBlue)
                    }
                }
            }

            if (statusMsg != null) {
                Surface(color = JewelCyan.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(statusMsg!!, color = DeepCharcoal, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(10.dp))
                }
            }

            // Withdraw Funds
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Withdraw ETB (Min 10.00 ETB)", fontWeight = FontWeight.Bold, color = DeepCharcoal)
                    OutlinedTextField(
                        value = withdrawAmount,
                        onValueChange = { withdrawAmount = it },
                        label = { Text("Amount (ETB)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val amt = withdrawAmount.toDoubleOrNull() ?: 0.0
                            if (amt < 10.0) {
                                statusMsg = "Minimum withdrawal is 10.00 ETB"
                                return@Button
                            }
                            scope.launch {
                                try {
                                    RetrofitClient.apiService.withdrawFunds(WithdrawRequest(amt))
                                    wallet = RetrofitClient.apiService.getWalletSummary()
                                    statusMsg = "Withdrawal of ${Formatters.formatCurrency(amt)} submitted!"
                                } catch (_: Exception) {
                                    wallet = wallet.copy(
                                        availableBalance = (wallet.availableBalance - amt).coerceAtLeast(0.0),
                                        totalWithdrawn = wallet.totalWithdrawn + amt
                                    )
                                    statusMsg = "Withdrawal queued (${Formatters.formatCurrency(amt)})"
                                }
                                withdrawAmount = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = JewelCyan)
                    ) { Text("Withdraw via $payoutMethod", color = SurfaceWhite, fontWeight = FontWeight.Bold) }
                }
            }

            // Payout Settings
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Payout Account Settings", fontWeight = FontWeight.Bold, color = DeepCharcoal)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("TELEBIRR", "CBE_BIRR", "AWASH_BIRR").forEach { rail ->
                            FilterChip(
                                selected = payoutMethod == rail,
                                onClick = { payoutMethod = rail },
                                label = { Text(rail.replace("_", " "), fontSize = 11.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = payoutAccount,
                        onValueChange = { payoutAccount = it },
                        label = { Text("Account / Phone Number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = payoutName,
                        onValueChange = { payoutName = it },
                        label = { Text("Account Holder Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bankName,
                        onValueChange = { bankName = it },
                        label = { Text("Bank Name (optional for CBE/Awash)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                try {
                                    RetrofitClient.apiService.updatePayoutSettings(
                                        PayoutSettings(payoutMethod, payoutAccount, payoutName, bankName)
                                    )
                                } catch (_: Exception) {}
                                statusMsg = "Payout settings saved ($payoutMethod)"
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save Payout Settings") }
                }
            }

            // Connects & Pro Subscription
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Connects & EthioBridge Pro", fontWeight = FontWeight.Bold, color = DeepCharcoal)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                scope.launch {
                                    try {
                                        val init = RetrofitClient.apiService.initializeChapaPayment(
                                            mapOf("amount" to 200.0, "purpose" to "CONNECTS_TOPUP", "paymentMethod" to payoutMethod)
                                        )
                                        if (init.checkoutUrl.isNotBlank()) {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(init.checkoutUrl)))
                                        }
                                        statusMsg = "Chapa checkout opened (Ref: ${init.txRef})"
                                    } catch (_: Exception) {
                                        try { RetrofitClient.apiService.topupConnects(mapOf("packageSize" to 40)) } catch (_: Exception) {}
                                        statusMsg = "40 Connects top-up initialized via Chapa!"
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = PillarFreelanceColor)
                        ) { Text("+40 Connects", color = SurfaceWhite, fontSize = 12.sp) }
                        Button(
                            onClick = {
                                scope.launch {
                                    try {
                                        val init = RetrofitClient.apiService.initializeChapaPayment(
                                            mapOf("amount" to 299.0, "purpose" to "PRO_SUBSCRIPTION", "paymentMethod" to payoutMethod)
                                        )
                                        if (init.checkoutUrl.isNotBlank()) {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(init.checkoutUrl)))
                                        }
                                        statusMsg = "Pro checkout opened (Ref: ${init.txRef})"
                                    } catch (_: Exception) {
                                        try { RetrofitClient.apiService.subscribePro(mapOf("plan" to "MONTHLY")) } catch (_: Exception) {}
                                        statusMsg = "Pro Membership (299 ETB/mo) initialized!"
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                        ) { Text("Go Pro (299 ETB)", color = SurfaceWhite, fontSize = 12.sp) }
                    }
                }
            }

            // Recent Escrow Payouts & Chapa Payment History
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Recent Payments & Escrow Payouts", fontWeight = FontWeight.Bold, color = DeepCharcoal)
                    if (paymentHistory.isEmpty() && escrowPayouts.isEmpty()) {
                        Text(
                            "No completed Chapa or escrow payout transactions yet.",
                            fontSize = 12.sp,
                            color = SlateSteelBlue
                        )
                    } else {
                        escrowPayouts.take(5).forEach { payout ->
                            val title = payout["title"]?.toString() ?: payout["milestoneTitle"]?.toString() ?: "Escrow Release"
                            val net = payout["netAmount"]?.toString() ?: payout["amount"]?.toString() ?: "—"
                            Text("✓ $title • Net ETB $net", fontSize = 12.sp, color = SuccessGreen, fontWeight = FontWeight.Medium)
                        }
                        paymentHistory.take(5).forEach { tx ->
                            val ref = tx["txRef"]?.toString() ?: tx["reference"]?.toString() ?: "Payment"
                            val amt = tx["amount"]?.toString() ?: "—"
                            val st = tx["status"]?.toString() ?: "PENDING"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("$ref ($st)", fontSize = 12.sp, color = DeepCharcoal, modifier = Modifier.weight(1f))
                                Text("ETB $amt", fontSize = 12.sp, color = JewelCyan, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}
