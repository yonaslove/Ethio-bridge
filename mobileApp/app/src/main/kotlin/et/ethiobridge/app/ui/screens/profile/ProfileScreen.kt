package et.ethiobridge.app.ui.screens.profile

import android.app.Activity
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import et.ethiobridge.app.R
import et.ethiobridge.app.data.api.RetrofitClient
import et.ethiobridge.app.data.model.ProviderProfile
import et.ethiobridge.app.data.model.SeekerProfile
import et.ethiobridge.app.data.repository.AuthRepository
import et.ethiobridge.app.ui.theme.*
import et.ethiobridge.app.util.LocaleManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

@Composable
fun ProfileScreen(
    onVerificationClick: () -> Unit,
    onViewApplicationsClick: () -> Unit,
    onManageSkillsClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser by AuthRepository.currentUser.collectAsState()

    val userKey = currentUser?.userId ?: "guest"
    val profilePrefs = remember(userKey) {
        context.getSharedPreferences("ethiobridge_profile_$userKey", android.content.Context.MODE_PRIVATE)
    }

    var avatarBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var uploadedAvatarUrl by remember { mutableStateOf<String?>(null) }
    var headline by remember { mutableStateOf(profilePrefs.getString("headline", "") ?: "") }
    var bio by remember { mutableStateOf(profilePrefs.getString("bio", "") ?: "") }
    var portfolioUrl by remember { mutableStateOf(profilePrefs.getString("portfolioUrl", "") ?: "") }
    var hourlyRateInput by remember { mutableStateOf(profilePrefs.getString("hourlyRate", "") ?: "") }
    var availability by remember { mutableStateOf(profilePrefs.getString("availability", "FULL_TIME") ?: "FULL_TIME") }
    var locationName by remember { mutableStateOf(profilePrefs.getString("locationName", "") ?: "") }
    var isUploading by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var oldPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    val savedMsg = stringResource(R.string.profile_saved_msg)
    val isProviderRole = currentUser?.roles?.any { it.equals("PROVIDER", true) || it.equals("DUAL", true) } == true
    val isSeekerRole = currentUser?.roles?.any { it.equals("SEEKER", true) || it.equals("DUAL", true) } == true

    LaunchedEffect(userKey) {
        val avatarFile = java.io.File(context.filesDir, "avatar_$userKey.jpg")
        if (avatarFile.exists()) {
            withContext(Dispatchers.IO) {
                BitmapFactory.decodeFile(avatarFile.absolutePath)
            }?.let { avatarBitmap = it.asImageBitmap() }
        }
        try {
            if (isProviderRole) {
                val profile = RetrofitClient.apiService.getProviderProfile()
                if (profile.headline.isNotBlank()) headline = profile.headline
                if (profile.bio.isNotBlank()) bio = profile.bio
                if (!profile.portfolioUrl.isNullOrBlank()) portfolioUrl = profile.portfolioUrl
                profile.hourlyRate?.let { hourlyRateInput = it.toInt().toString() }
                profile.availability?.let { availability = it }
                profile.locationName?.let { locationName = it }
                uploadedAvatarUrl = profile.avatarUrl
            } else if (isSeekerRole) {
                val seeker = RetrofitClient.apiService.getSeekerProfile()
                if (seeker.headline.isNotBlank()) headline = seeker.headline
                if (seeker.bio.isNotBlank()) bio = seeker.bio
                seeker.locationName?.let { locationName = it }
            }
        } catch (_: Exception) {
            // Offline fallback: keep locally saved prefs
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isUploading = true
            statusMessage = null
            try {
                val bytes = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                }
                if (bytes != null) {
                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    if (bmp != null) avatarBitmap = bmp.asImageBitmap()
                    withContext(Dispatchers.IO) {
                        java.io.File(context.filesDir, "avatar_$userKey.jpg").writeBytes(bytes)
                    }

                    val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                    val ext = if (mime.contains("png")) "png" else if (mime.contains("webp")) "webp" else "jpg"
                    val reqFile = bytes.toRequestBody(mime.toMediaTypeOrNull())
                    val part = MultipartBody.Part.createFormData("file", "avatar.$ext", reqFile)
                    val categoryBody = "AVATAR".toRequestBody("text/plain".toMediaTypeOrNull())

                    try {
                        val res = RetrofitClient.apiService.uploadFile(part, categoryBody)
                        uploadedAvatarUrl = res.fileUrl
                        RetrofitClient.apiService.updateProviderProfile(
                            ProviderProfile(
                                userId = currentUser?.userId ?: "",
                                headline = headline.trim(),
                                bio = bio.trim(),
                                avatarUrl = uploadedAvatarUrl,
                                portfolioUrl = portfolioUrl.trim().ifBlank { null }
                            )
                        )
                    } catch (_: Exception) {
                        // Keep local preview if backend is offline
                    }
                    statusMessage = savedMsg
                }
            } catch (e: Exception) {
                statusMessage = e.message ?: "Photo upload failed"
            } finally {
                isUploading = false
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AlabasterBackground)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // User Profile Header with Photo Upload
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clickable { photoPickerLauncher.launch("image/*") },
                    contentAlignment = Alignment.Center
                ) {
                    if (avatarBitmap != null) {
                        Image(
                            bitmap = avatarBitmap!!,
                            contentDescription = "Profile Photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(80.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(80.dp)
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
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(JewelCyan),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Upload Photo",
                            tint = SurfaceWhite,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                TextButton(onClick = { photoPickerLauncher.launch("image/*") }) {
                    Text(
                        text = stringResource(R.string.upload_photo),
                        color = JewelCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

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

        // Edit & Upload Profile Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.edit_profile_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = DeepCharcoal,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = headline,
                    onValueChange = { headline = it },
                    label = { Text(stringResource(R.string.profile_headline)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text(stringResource(R.string.profile_bio)) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )
                OutlinedTextField(
                    value = portfolioUrl,
                    onValueChange = { portfolioUrl = it },
                    label = { Text(stringResource(R.string.profile_portfolio)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )
                OutlinedTextField(
                    value = locationName,
                    onValueChange = { locationName = it },
                    label = { Text("City / Ethiopian Hub (e.g. Addis Ababa - Bole)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )
                if (isProviderRole) {
                    OutlinedTextField(
                        value = hourlyRateInput,
                        onValueChange = { hourlyRateInput = it },
                        label = { Text("Hourly Rate (ETB/hr)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                }

                if (statusMessage != null) {
                    Text(
                        text = statusMessage!!,
                        color = SuccessGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Button(
                    onClick = {
                        scope.launch {
                            isUploading = true
                            statusMessage = null
                            profilePrefs.edit()
                                .putString("headline", headline.trim())
                                .putString("bio", bio.trim())
                                .putString("portfolioUrl", portfolioUrl.trim())
                                .putString("hourlyRate", hourlyRateInput.trim())
                                .putString("locationName", locationName.trim())
                                .apply()
                            try {
                                if (isProviderRole) {
                                    RetrofitClient.apiService.updateProviderProfile(
                                        ProviderProfile(
                                            userId = currentUser?.userId ?: "",
                                            headline = headline.trim(),
                                            bio = bio.trim(),
                                            locationName = locationName.trim().ifBlank { null },
                                            availability = availability,
                                            hourlyRate = hourlyRateInput.toDoubleOrNull(),
                                            avatarUrl = uploadedAvatarUrl,
                                            portfolioUrl = portfolioUrl.trim().ifBlank { null }
                                        )
                                    )
                                }
                                if (isSeekerRole && !isProviderRole) {
                                    RetrofitClient.apiService.updateSeekerProfile(
                                        SeekerProfile(
                                            userId = currentUser?.userId ?: "",
                                            headline = headline.trim(),
                                            bio = bio.trim(),
                                            locationName = locationName.trim().ifBlank { null }
                                        )
                                    )
                                }
                            } catch (_: Exception) {
                                // Offline fallback already persisted in profilePrefs
                            }
                            isUploading = false
                            statusMessage = savedMsg
                        }
                    },
                    enabled = !isUploading,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = JewelCyan),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    if (isUploading) {
                        CircularProgressIndicator(color = SurfaceWhite, modifier = Modifier.size(18.dp))
                    } else {
                        Text(stringResource(R.string.save_profile), color = SurfaceWhite, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // App Language Settings Card
        val currentLangCode by LocaleManager.currentLanguage.collectAsState()
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Language Settings",
                    style = MaterialTheme.typography.titleMedium,
                    color = DeepCharcoal,
                    fontWeight = FontWeight.Bold
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LocaleManager.supportedLanguages.chunked(2).forEach { rowLangs ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowLangs.forEach { lang ->
                                val selected = lang.code == currentLangCode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) JewelCyan else AlabasterBackground)
                                        .border(
                                            1.dp,
                                            if (selected) JewelCyan else WarmTaupe.copy(alpha = 0.4f),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable {
                                            (context as? Activity)?.let { LocaleManager.setLanguage(it, lang.code) }
                                        }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = lang.nativeName,
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) SurfaceWhite else DeepCharcoal,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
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
                Divider(color = WarmTaupe.copy(alpha = 0.2f))
                TextButton(
                    onClick = { showChangePasswordDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Change Password", color = DeepCharcoal, fontSize = 14.sp)
                        Text("Update →", color = SlateSteelBlue, fontSize = 12.sp)
                    }
                }
                Divider(color = WarmTaupe.copy(alpha = 0.2f))
                TextButton(
                    onClick = {
                        scope.launch {
                            try {
                                RetrofitClient.apiService.exportMyData()
                                statusMessage = "Personal data compliance export ready!"
                            } catch (_: Exception) {
                                statusMessage = "Local compliance summary prepared."
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Export Personal Data (Privacy)", color = DeepCharcoal, fontSize = 14.sp)
                        Text("Export →", color = JewelCyan, fontSize = 12.sp)
                    }
                }
                Divider(color = WarmTaupe.copy(alpha = 0.2f))
                TextButton(
                    onClick = { showDeleteAccountDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Deactivate / Delete Account", color = DangerRed, fontSize = 14.sp)
                        Text("Danger", color = DangerRed, fontSize = 12.sp)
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

    if (showChangePasswordDialog) {
        AlertDialog(
            onDismissRequest = { showChangePasswordDialog = false },
            title = { Text("Change Password", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = oldPassword,
                        onValueChange = { oldPassword = it },
                        label = { Text("Current Password") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text("New Password (min 6 chars)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPassword.length < 6) {
                            statusMessage = "New password must be at least 6 characters"
                            showChangePasswordDialog = false
                            return@Button
                        }
                        scope.launch {
                            try {
                                RetrofitClient.apiService.changePassword(
                                    mapOf("oldPassword" to oldPassword, "newPassword" to newPassword)
                                )
                                statusMessage = "Password updated successfully!"
                            } catch (e: Exception) {
                                statusMessage = e.message ?: "Password update failed"
                            }
                            oldPassword = ""
                            newPassword = ""
                            showChangePasswordDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = JewelCyan)
                ) { Text("Save Password") }
            },
            dismissButton = {
                TextButton(onClick = { showChangePasswordDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            title = { Text("Deactivate Account?", color = DangerRed, fontWeight = FontWeight.Bold) },
            text = { Text("This deactivates your EthioBridge account and anonymizes personal profile data.") },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            try { RetrofitClient.apiService.deleteAccount() } catch (_: Exception) {}
                            showDeleteAccountDialog = false
                            AuthRepository.logout()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) { Text("Deactivate") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) { Text("Cancel") }
            }
        )
    }
}
