package et.ethiobridge.app.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import et.ethiobridge.app.R
import et.ethiobridge.app.data.repository.AuthRepository
import et.ethiobridge.app.ui.theme.*

@Composable
fun ProfileScreen(
    onVerificationClick: () -> Unit,
    onViewApplicationsClick: () -> Unit,
    onManageSkillsClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val currentUser by AuthRepository.currentUser.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AlabasterBackground)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // User Profile Header
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(JewelCyan.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = currentUser?.fullName?.take(1) ?: "E",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = JewelCyan
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = currentUser?.fullName ?: "Sara Bekele",
                        style = MaterialTheme.typography.titleLarge,
                        color = DeepCharcoal
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = "Verified",
                        tint = SuccessGreen,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Text(
                    text = currentUser?.email ?: "seeker1@ethiobridge.et",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateSteelBlue
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Role badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(JewelCyan.copy(alpha = 0.12f))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = currentUser?.roles?.joinToString(" • ") ?: "SEEKER",
                        color = JewelCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Connects & Pro Balance Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.connects_balance), style = MaterialTheme.typography.labelSmall, color = SlateSteelBlue)
                    Text("${currentUser?.connectsBalance ?: 40} Tokens", style = MaterialTheme.typography.titleMedium, color = JewelCyan, fontWeight = FontWeight.Bold)
                }
                Divider(modifier = Modifier.height(30.dp).width(1.dp), color = WarmTaupe.copy(alpha = 0.3f))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.trust_score), style = MaterialTheme.typography.labelSmall, color = SlateSteelBlue)
                    Text(stringResource(R.string.verified_badge), style = MaterialTheme.typography.titleMedium, color = SuccessGreen, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Action Menu Buttons
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                TextButton(
                    onClick = onVerificationClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.fayda_verification_btn), color = DeepCharcoal, fontSize = 14.sp)
                        Text("Certified ✓", color = SuccessGreen, fontSize = 12.sp)
                    }
                }
                Divider(color = WarmTaupe.copy(alpha = 0.2f))
                TextButton(
                    onClick = onManageSkillsClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.manage_skills_btn), color = DeepCharcoal, fontSize = 14.sp)
                        Text("Edit →", color = SlateSteelBlue, fontSize = 12.sp)
                    }
                }
                Divider(color = WarmTaupe.copy(alpha = 0.2f))
                TextButton(
                    onClick = onViewApplicationsClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.my_applications_btn), color = DeepCharcoal, fontSize = 14.sp)
                        Text("View →", color = SlateSteelBlue, fontSize = 12.sp)
                    }
                }
            }
        }

        // Sign Out Button
        Button(
            onClick = {
                AuthRepository.logout()
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = DangerRed.copy(alpha = 0.12f)),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
        ) {
            Text(stringResource(R.string.sign_out), color = DangerRed, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
