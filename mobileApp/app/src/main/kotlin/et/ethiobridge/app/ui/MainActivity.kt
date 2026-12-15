package et.ethiobridge.app.ui

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import et.ethiobridge.app.R
import et.ethiobridge.app.data.api.RealtimeSocketManager
import et.ethiobridge.app.data.api.RetrofitClient
import et.ethiobridge.app.data.model.NotificationItem
import et.ethiobridge.app.data.repository.AuthRepository
import et.ethiobridge.app.ui.components.BottomNavBar
import et.ethiobridge.app.ui.components.EthioBridgeLogo
import et.ethiobridge.app.ui.components.LanguageToggleButton
import et.ethiobridge.app.ui.navigation.AppNavGraph
import et.ethiobridge.app.ui.navigation.Screen
import et.ethiobridge.app.ui.theme.*
import et.ethiobridge.app.util.LocaleManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleManager.wrapContext(newBase))
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LocaleManager.applySavedLocale(this)
        setContent {
            EthioBridgeTheme {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route
                val currentUser by AuthRepository.currentUser.collectAsState()
                val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
                val scope = rememberCoroutineScope()

                // Auth guard: redirect to login if not authenticated
                val protectedRoutes = listOf(
                    Screen.Home.route, Screen.Browse.route, Screen.Messages.route,
                    Screen.Contracts.route, Screen.Profile.route, Screen.Applications.route,
                    Screen.SkillsManagement.route, Screen.FaydaVerification.route,
                    Screen.CreateListing.route, Screen.Admin.route
                )
                val isOnProtectedRoute = protectedRoutes.any { currentRoute?.startsWith(it.substringBefore("{")) == true }
                LaunchedEffect(currentUser, isOnProtectedRoute) {
                    if (currentUser == null && isOnProtectedRoute) {
                        navController.navigate(Screen.Login.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }

                // Determine start destination
                val startDest = if (currentUser != null) Screen.Home.route else Screen.Login.route

                val isMainScreen = currentRoute in listOf(
                    Screen.Home.route,
                    Screen.Browse.route,
                    Screen.Messages.route,
                    Screen.Contracts.route,
                    Screen.Profile.route,
                    Screen.Admin.route
                )
                val roles = currentUser?.roles ?: emptyList()
                val isAdmin = roles.any { it.equals("ADMIN", ignoreCase = true) }
                val isSeeker = roles.any { it.equals("SEEKER", ignoreCase = true) || it.equals("DUAL", ignoreCase = true) }
                val isProvider = roles.any { it.equals("PROVIDER", ignoreCase = true) || it.equals("DUAL", ignoreCase = true) }
                val workspaceLabel = when {
                    isAdmin -> "System Admin"
                    isSeeker && isProvider -> "Dual Workspace"
                    isSeeker -> "Employer Workspace"
                    isProvider -> "Provider Workspace"
                    else -> "Member"
                }

                var showSplash by remember { mutableStateOf(savedInstanceState == null) }
                LaunchedEffect(Unit) {
                    // Cold-start warmup ping for Render backend while splash is shown
                    launch {
                        try { RetrofitClient.apiService.getHealth() } catch (_: Exception) {}
                    }
                    delay(1200)
                    showSplash = false
                }

                var showNotificationsDialog by remember { mutableStateOf(false) }
                var notifications by remember { mutableStateOf<List<NotificationItem>>(emptyList()) }
                var unreadNotifCount by remember { mutableStateOf(0) }

                LaunchedEffect(Unit) {
                    RealtimeSocketManager.events.collect { ev ->
                        if (ev.type == "NOTIFICATION") {
                            unreadNotifCount += 1
                        }
                    }
                }

                LaunchedEffect(currentUser?.userId) {
                    if (currentUser != null) {
                        try {
                            unreadNotifCount = RetrofitClient.apiService.getUnreadNotificationCount().count
                        } catch (_: Exception) {}
                    } else {
                        unreadNotifCount = 0
                        notifications = emptyList()
                    }
                }

                fun navigateFromDrawer(route: String) {
                    scope.launch { drawerState.close() }
                    navController.navigate(route) {
                        launchSingleTop = true
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    ModalNavigationDrawer(
                        drawerState = drawerState,
                        gesturesEnabled = isMainScreen,
                        drawerContent = {
                            ModalDrawerSheet(
                                drawerContainerColor = SurfaceWhite,
                                modifier = Modifier.width(290.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .verticalScroll(rememberScrollState())
                                        .padding(16.dp)
                                ) {
                                    // Brand Header
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        EthioBridgeLogo(size = 40.dp)
                                        Column {
                                            Text(
                                                text = stringResource(R.string.app_name),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp,
                                                color = DeepCharcoal
                                            )
                                            Surface(
                                                color = if (isAdmin) PillarFreelanceColor.copy(alpha = 0.14f) else JewelCyan.copy(alpha = 0.14f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = workspaceLabel,
                                                    color = if (isAdmin) PillarFreelanceColor else JewelCyan,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))
                                    HorizontalDivider(color = AlabasterBackground)
                                    Spacer(modifier = Modifier.height(12.dp))

                                    if (isAdmin) {
                                        DrawerSectionLabel(stringResource(R.string.drawer_sys_admin))
                                        DrawerNavItem(
                                            label = stringResource(R.string.drawer_moderation_users),
                                            selected = currentRoute == Screen.Admin.route,
                                            onClick = { navigateFromDrawer(Screen.Admin.route) }
                                        )
                                        DrawerNavItem(
                                            label = stringResource(R.string.drawer_id_queue),
                                            selected = false,
                                            onClick = { navigateFromDrawer(Screen.Admin.route) }
                                        )
                                        DrawerNavItem(
                                            label = stringResource(R.string.drawer_escrow_disputes),
                                            selected = false,
                                            onClick = { navigateFromDrawer(Screen.Admin.route) }
                                        )
                                        DrawerNavItem(
                                            label = stringResource(R.string.drawer_sys_comms),
                                            selected = currentRoute == Screen.Messages.route,
                                            onClick = { navigateFromDrawer(Screen.Messages.route) }
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                    }

                                    if (isSeeker && !isAdmin) {
                                        DrawerSectionLabel("EMPLOYER RESPONSIBILITIES")
                                        DrawerNavItem(
                                            label = "Post Opportunity",
                                            selected = currentRoute == Screen.CreateListing.route,
                                            onClick = { navigateFromDrawer(Screen.CreateListing.route) }
                                        )
                                        DrawerNavItem(
                                            label = "My Listings",
                                            selected = currentRoute == Screen.Home.route,
                                            onClick = { navigateFromDrawer(Screen.Home.route) }
                                        )
                                        DrawerNavItem(
                                            label = stringResource(R.string.drawer_contracts_escrow),
                                            selected = currentRoute == Screen.Contracts.route,
                                            onClick = { navigateFromDrawer(Screen.Contracts.route) }
                                        )
                                        DrawerNavItem(
                                            label = "Candidate Messaging",
                                            selected = currentRoute == Screen.Messages.route,
                                            onClick = { navigateFromDrawer(Screen.Messages.route) }
                                        )
                                        DrawerNavItem(
                                            label = "Employer Profile",
                                            selected = currentRoute == Screen.Profile.route,
                                            onClick = { navigateFromDrawer(Screen.Profile.route) }
                                        )
                                        DrawerNavItem(
                                            label = "Employer Verification",
                                            selected = currentRoute == Screen.FaydaVerification.route,
                                            onClick = { navigateFromDrawer(Screen.FaydaVerification.route) }
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                    }

                                    if (isProvider && !isAdmin) {
                                        DrawerSectionLabel("PROVIDER RESPONSIBILITIES")
                                        DrawerNavItem(
                                            label = "Find Opportunities",
                                            selected = currentRoute == Screen.Browse.route,
                                            onClick = { navigateFromDrawer(Screen.Browse.route) }
                                        )
                                        DrawerNavItem(
                                            label = stringResource(R.string.drawer_applications),
                                            selected = currentRoute == Screen.Applications.route,
                                            onClick = { navigateFromDrawer(Screen.Applications.route) }
                                        )
                                        DrawerNavItem(
                                            label = stringResource(R.string.drawer_contracts_escrow),
                                            selected = currentRoute == Screen.Contracts.route,
                                            onClick = { navigateFromDrawer(Screen.Contracts.route) }
                                        )
                                        DrawerNavItem(
                                            label = "Client Messaging",
                                            selected = currentRoute == Screen.Messages.route,
                                            onClick = { navigateFromDrawer(Screen.Messages.route) }
                                        )
                                        DrawerNavItem(
                                            label = "Skills & Bio",
                                            selected = currentRoute == Screen.SkillsManagement.route,
                                            onClick = { navigateFromDrawer(Screen.SkillsManagement.route) }
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                    }

                                    DrawerSectionLabel(stringResource(R.string.drawer_marketplace))
                                    DrawerNavItem(
                                        label = stringResource(R.string.nav_home),
                                        selected = currentRoute == Screen.Home.route,
                                        onClick = { navigateFromDrawer(Screen.Home.route) }
                                    )
                                    DrawerNavItem(
                                        label = stringResource(R.string.drawer_browse_market),
                                        selected = currentRoute == Screen.Browse.route,
                                        onClick = { navigateFromDrawer(Screen.Browse.route) }
                                    )
                                    DrawerNavItem(
                                        label = stringResource(R.string.drawer_contracts_escrow),
                                        selected = currentRoute == Screen.Contracts.route,
                                        onClick = { navigateFromDrawer(Screen.Contracts.route) }
                                    )
                                    DrawerNavItem(
                                        label = stringResource(R.string.drawer_applications),
                                        selected = currentRoute == Screen.Applications.route,
                                        onClick = { navigateFromDrawer(Screen.Applications.route) }
                                    )

                                    Spacer(modifier = Modifier.height(12.dp))
                                    DrawerSectionLabel(stringResource(R.string.drawer_account_trust))
                                    DrawerNavItem(
                                        label = stringResource(R.string.drawer_profile_settings),
                                        selected = currentRoute == Screen.Profile.route,
                                        onClick = { navigateFromDrawer(Screen.Profile.route) }
                                    )
                                    DrawerNavItem(
                                        label = stringResource(R.string.drawer_fayda_verification),
                                        selected = currentRoute == Screen.FaydaVerification.route,
                                        onClick = { navigateFromDrawer(Screen.FaydaVerification.route) }
                                    )
                                    DrawerNavItem(
                                        label = stringResource(R.string.sign_out),
                                        selected = false,
                                        onClick = {
                                            scope.launch { drawerState.close() }
                                            AuthRepository.logout()
                                        }
                                    )
                                }
                            }
                        }
                    ) {
                        Scaffold(
                            topBar = {
                                if (isMainScreen) {
                                    TopAppBar(
                                        navigationIcon = {
                                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                                Icon(
                                                    imageVector = Icons.Default.Menu,
                                                    contentDescription = "Open Menu",
                                                    tint = DeepCharcoal
                                                )
                                            }
                                        },
                                        title = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                EthioBridgeLogo(size = 26.dp)
                                                Text(
                                                    text = stringResource(R.string.app_name),
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = DeepCharcoal,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        },
                                        actions = {
                                            LanguageToggleButton(modifier = Modifier.padding(end = 2.dp))
                                            IconButton(onClick = {
                                                showNotificationsDialog = true
                                                scope.launch {
                                                    try {
                                                        notifications = RetrofitClient.apiService.getNotifications()
                                                    } catch (_: Exception) {}
                                                }
                                            }) {
                                                BadgedBox(
                                                    badge = {
                                                        if (unreadNotifCount > 0) {
                                                            Badge(containerColor = DangerRed) {
                                                                Text(
                                                                    text = if (unreadNotifCount > 9) "9+" else unreadNotifCount.toString(),
                                                                    color = SurfaceWhite,
                                                                    fontSize = 9.sp
                                                                )
                                                            }
                                                        }
                                                    }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Notifications,
                                                        contentDescription = "Notifications",
                                                        tint = DeepCharcoal
                                                    )
                                                }
                                            }
                                            if (isAdmin) {
                                                Surface(
                                                    color = JewelCyan.copy(alpha = 0.14f),
                                                    shape = RoundedCornerShape(16.dp),
                                                    modifier = Modifier
                                                        .padding(end = 4.dp)
                                                        .clickable { navigateFromDrawer(Screen.Admin.route) }
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Shield,
                                                            contentDescription = null,
                                                            tint = JewelCyan,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                        Text(
                                                            text = stringResource(R.string.admin_console),
                                                            color = JewelCyan,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            } else if (isSeeker) {
                                                Surface(
                                                    color = JewelCyan.copy(alpha = 0.14f),
                                                    shape = RoundedCornerShape(16.dp),
                                                    modifier = Modifier
                                                        .padding(end = 4.dp)
                                                        .clickable { navigateFromDrawer(Screen.CreateListing.route) }
                                                ) {
                                                    Text(
                                                        text = "+ Post",
                                                        color = JewelCyan,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                                    )
                                                }
                                            }
                                            if (currentUser != null) {
                                                Surface(
                                                    color = DeepCharcoal,
                                                    shape = RoundedCornerShape(50),
                                                    modifier = Modifier
                                                        .padding(end = 8.dp)
                                                        .size(30.dp)
                                                        .clickable { navigateFromDrawer(Screen.Profile.route) }
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = currentUser!!.fullName.take(1).uppercase(),
                                                            color = SurfaceWhite,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                        colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
                                    )
                                }
                            },
                            bottomBar = {
                                if (isMainScreen) {
                                    BottomNavBar(navController = navController)
                                }
                            }
                        ) { innerPadding ->
                            AppNavGraph(
                                navController = navController,
                                startDestination = startDest,
                                modifier = Modifier.padding(innerPadding)
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = showSplash,
                        exit = fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(AlabasterBackground),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            EthioBridgeLogo(size = 96.dp)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "EthioBridge",
                                style = MaterialTheme.typography.headlineLarge,
                                color = DeepCharcoal,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Ethiopia's Unified Talent Marketplace",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SlateSteelBlue
                            )
                        }
                    }

                    if (showNotificationsDialog) {
                        AlertDialog(
                            onDismissRequest = { showNotificationsDialog = false },
                            title = { Text("Notifications", fontWeight = FontWeight.Bold, color = DeepCharcoal) },
                            text = {
                                if (notifications.isEmpty()) {
                                    Text("You're all caught up! No new notifications.", color = SlateSteelBlue, fontSize = 13.sp)
                                } else {
                                    Column(
                                        modifier = Modifier.verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        notifications.take(8).forEach { n ->
                                            Surface(
                                                color = if (n.isRead) AlabasterBackground else JewelCyan.copy(alpha = 0.08f),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(modifier = Modifier.padding(10.dp)) {
                                                    Text(n.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = DeepCharcoal)
                                                    Text(n.message, fontSize = 12.sp, color = SlateSteelBlue)
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                if (notifications.isNotEmpty()) {
                                    TextButton(onClick = {
                                        scope.launch {
                                            try { RetrofitClient.apiService.markAllNotificationsRead() } catch (_: Exception) {}
                                            unreadNotifCount = 0
                                            notifications = notifications.map { it.copy(isRead = true) }
                                        }
                                    }) {
                                        Text("Mark All Read", color = JewelCyan)
                                    }
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showNotificationsDialog = false }) {
                                    Text(stringResource(R.string.dismiss), color = DeepCharcoal)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerSectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = SlateSteelBlue,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

@Composable
private fun DrawerNavItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) JewelCyan.copy(alpha = 0.14f) else SurfaceWhite,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) JewelCyan else DeepCharcoal,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}
