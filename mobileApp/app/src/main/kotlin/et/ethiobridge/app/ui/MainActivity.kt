package et.ethiobridge.app.ui

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import et.ethiobridge.app.ui.navigation.AppNavDeepLink
import et.ethiobridge.app.ui.navigation.AppNavGraph
import et.ethiobridge.app.ui.navigation.Screen
import et.ethiobridge.app.ui.screens.admin.AdminTab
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
                    Screen.CreateListing.route, Screen.Admin.route,
                    Screen.Wallet.route, Screen.SavedAndBookings.route,
                    Screen.Assessments.route, Screen.WorkspaceExtras.route,
                    Screen.Providers.route, Screen.Evaluation.route,
                    Screen.MyListings.route, Screen.RecommendedListings.route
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
                val isAdmin = roles.any {
                    it.equals("ADMIN", ignoreCase = true) ||
                        it.equals("SUPER_ADMIN", ignoreCase = true)
                }
                val isSeeker = roles.any { it.equals("SEEKER", ignoreCase = true) || it.equals("DUAL", ignoreCase = true) }
                val isProvider = roles.any { it.equals("PROVIDER", ignoreCase = true) || it.equals("DUAL", ignoreCase = true) }
                val workspaceLabel = when {
                    isAdmin -> "System Admin"
                    isSeeker && isProvider -> "Dual Workspace"
                    isSeeker -> "Employer Workspace"
                    isProvider -> "Provider Workspace"
                    else -> "Member"
                }
                var policyDialogTitle by remember { mutableStateOf<String?>(null) }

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
                                modifier = Modifier.width(300.dp)
                            ) {
                                Column(modifier = Modifier.fillMaxHeight()) {
                                    // Top Cyan-Blue Gradient Header matching mockup
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    colors = listOf(Color(0xFF0284C7), JewelCyan)
                                                )
                                            )
                                            .clickable { navigateFromDrawer(Screen.Profile.route) }
                                            .padding(horizontal = 20.dp, vertical = 24.dp)
                                    ) {
                                        Column {
                                            Box(
                                                modifier = Modifier
                                                    .size(64.dp)
                                                    .clip(CircleShape)
                                                    .background(SurfaceWhite.copy(alpha = 0.22f))
                                                    .border(2.dp, SurfaceWhite, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = currentUser?.fullName?.take(1)?.uppercase() ?: "E",
                                                    color = SurfaceWhite,
                                                    fontSize = 26.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(14.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = currentUser?.fullName ?: "EthioBridge User",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 17.sp,
                                                        color = SurfaceWhite,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = workspaceLabel,
                                                        fontSize = 13.sp,
                                                        color = SurfaceWhite.copy(alpha = 0.9f)
                                                    )
                                                }
                                                Icon(
                                                    imageVector = Icons.Default.ChevronRight,
                                                    contentDescription = null,
                                                    tint = SurfaceWhite
                                                )
                                            }
                                        }
                                    }

                                    // Scrollable Menu Items with Icons
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .verticalScroll(rememberScrollState())
                                            .padding(horizontal = 12.dp, vertical = 12.dp)
                                    ) {
                                        if (isAdmin) {
                                            DrawerSectionLabel("SYSTEM ADMINISTRATION")
                                            DrawerNavItem(
                                                icon = Icons.Default.AdminPanelSettings,
                                                label = "Moderation & Users",
                                                selected = currentRoute == Screen.Admin.route,
                                                onClick = {
                                                    AppNavDeepLink.adminTab = AdminTab.FINANCIAL
                                                    navigateFromDrawer(Screen.Admin.route)
                                                }
                                            )
                                            DrawerNavItem(
                                                icon = Icons.Default.Analytics,
                                                label = "AI Benchmark Audit",
                                                selected = currentRoute == Screen.Evaluation.route,
                                                onClick = { navigateFromDrawer(Screen.Evaluation.route) }
                                            )
                                            DrawerNavItem(
                                                icon = Icons.Default.Badge,
                                                label = "ID Approvals Queue",
                                                selected = false,
                                                onClick = {
                                                    AppNavDeepLink.adminTab = AdminTab.VERIFICATIONS
                                                    navigateFromDrawer(Screen.Admin.route)
                                                }
                                            )
                                            DrawerNavItem(
                                                icon = Icons.Default.Chat,
                                                label = "System Communications",
                                                selected = currentRoute == Screen.Messages.route,
                                                onClick = { navigateFromDrawer(Screen.Messages.route) }
                                            )

                                            Spacer(modifier = Modifier.height(8.dp))
                                            HorizontalDivider(color = AlabasterBackground)
                                            Spacer(modifier = Modifier.height(8.dp))

                                            DrawerSectionLabel("MARKETPLACE DISCOVERY")
                                            DrawerNavItem(
                                                icon = Icons.Default.Search,
                                                label = "Browse Marketplace",
                                                selected = currentRoute == Screen.Browse.route,
                                                onClick = {
                                                    AppNavDeepLink.browseTab = 0
                                                    navigateFromDrawer(Screen.Browse.route)
                                                }
                                            )
                                            DrawerNavItem(
                                                icon = Icons.Default.LocationOn,
                                                label = "Live Ethiopian Map",
                                                selected = false,
                                                onClick = {
                                                    AppNavDeepLink.browseTab = 2
                                                    navigateFromDrawer(Screen.Browse.route)
                                                }
                                            )
                                            DrawerNavItem(
                                                icon = Icons.Default.Bookmark,
                                                label = "Saved & Job Alerts",
                                                selected = currentRoute == Screen.SavedAndBookings.route,
                                                onClick = { navigateFromDrawer(Screen.SavedAndBookings.route) }
                                            )

                                            Spacer(modifier = Modifier.height(8.dp))
                                            HorizontalDivider(color = AlabasterBackground)
                                            Spacer(modifier = Modifier.height(8.dp))

                                            DrawerSectionLabel("TRUST & POLICIES")
                                            DrawerNavItem(
                                                icon = Icons.Default.Description,
                                                label = "Terms of Service",
                                                selected = false,
                                                onClick = {
                                                    scope.launch { drawerState.close() }
                                                    policyDialogTitle = "Terms of Service"
                                                }
                                            )
                                            DrawerNavItem(
                                                icon = Icons.Default.VerifiedUser,
                                                label = "Privacy Policy",
                                                selected = false,
                                                onClick = {
                                                    scope.launch { drawerState.close() }
                                                    policyDialogTitle = "Privacy Policy"
                                                }
                                            )

                                            Spacer(modifier = Modifier.height(12.dp))
                                            Surface(
                                                color = AlabasterBackground,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                                            ) {
                                                Column(modifier = Modifier.padding(10.dp)) {
                                                    Text(
                                                        text = currentUser?.fullName ?: "System Administrator",
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = DeepCharcoal
                                                    )
                                                    Text(
                                                        text = "SUPER_ADMIN & ADMIN (Verified)",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = SuccessGreen
                                                    )
                                                }
                                            }
                                        } else {

                                        if (isSeeker && !isAdmin) {
                                            DrawerNavItem(
                                                icon = Icons.Default.Home,
                                                label = stringResource(R.string.nav_home),
                                                selected = currentRoute == Screen.Home.route,
                                                onClick = { navigateFromDrawer(Screen.Home.route) }
                                            )
                                            DrawerNavItem(
                                                icon = Icons.Default.Work,
                                                label = "My Listings",
                                                selected = currentRoute == Screen.MyListings.route,
                                                onClick = { navigateFromDrawer(Screen.MyListings.route) }
                                            )
                                            DrawerNavItem(
                                                icon = Icons.Default.AddCircleOutline,
                                                label = "Post Opportunity",
                                                selected = currentRoute == Screen.CreateListing.route,
                                                onClick = { navigateFromDrawer(Screen.CreateListing.route) }
                                            )
                                            DrawerNavItem(
                                                icon = Icons.Default.VerifiedUser,
                                                label = stringResource(R.string.drawer_contracts_escrow),
                                                selected = currentRoute == Screen.Contracts.route,
                                                onClick = { navigateFromDrawer(Screen.Contracts.route) }
                                            )
                                            DrawerNavItem(
                                                icon = Icons.Default.Chat,
                                                label = "Candidate Messaging",
                                                selected = currentRoute == Screen.Messages.route,
                                                onClick = { navigateFromDrawer(Screen.Messages.route) }
                                            )
                                            DrawerNavItem(
                                                icon = Icons.Default.Person,
                                                label = "Employer Profile",
                                                selected = currentRoute == Screen.Profile.route,
                                                onClick = { navigateFromDrawer(Screen.Profile.route) }
                                            )
                                            DrawerNavItem(
                                                icon = Icons.Default.Shield,
                                                label = "Employer Verification",
                                                selected = currentRoute == Screen.FaydaVerification.route,
                                                onClick = { navigateFromDrawer(Screen.FaydaVerification.route) }
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                        }

                                        if (isProvider && !isAdmin) {
                                            DrawerNavItem(
                                                icon = Icons.Default.Home,
                                                label = stringResource(R.string.nav_home),
                                                selected = currentRoute == Screen.Home.route,
                                                onClick = { navigateFromDrawer(Screen.Home.route) }
                                            )
                                            DrawerNavItem(
                                                icon = Icons.Default.Search,
                                                label = "Find Opportunities",
                                                selected = currentRoute == Screen.Browse.route,
                                                onClick = { navigateFromDrawer(Screen.Browse.route) }
                                            )
                                            DrawerNavItem(
                                                icon = Icons.Default.AutoAwesome,
                                                label = "AI Recommended Jobs",
                                                selected = currentRoute == Screen.RecommendedListings.route,
                                                onClick = { navigateFromDrawer(Screen.RecommendedListings.route) }
                                            )
                                            DrawerNavItem(
                                                icon = Icons.Default.Assignment,
                                                label = stringResource(R.string.drawer_applications),
                                                selected = currentRoute == Screen.Applications.route,
                                                onClick = { navigateFromDrawer(Screen.Applications.route) }
                                            )
                                            DrawerNavItem(
                                                icon = Icons.Default.VerifiedUser,
                                                label = stringResource(R.string.drawer_contracts_escrow),
                                                selected = currentRoute == Screen.Contracts.route,
                                                onClick = { navigateFromDrawer(Screen.Contracts.route) }
                                            )
                                            DrawerNavItem(
                                                icon = Icons.Default.Chat,
                                                label = "Client Messaging",
                                                selected = currentRoute == Screen.Messages.route,
                                                onClick = { navigateFromDrawer(Screen.Messages.route) }
                                            )
                                            DrawerNavItem(
                                                icon = Icons.Default.Build,
                                                label = "Skills & Bio",
                                                selected = currentRoute == Screen.SkillsManagement.route,
                                                onClick = { navigateFromDrawer(Screen.SkillsManagement.route) }
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                        }

                                        HorizontalDivider(color = AlabasterBackground)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        DrawerSectionLabel(stringResource(R.string.drawer_marketplace))
                                        DrawerNavItem(
                                            icon = Icons.Default.Search,
                                            label = stringResource(R.string.drawer_browse_market),
                                            selected = currentRoute == Screen.Browse.route,
                                            onClick = { navigateFromDrawer(Screen.Browse.route) }
                                        )
                                        DrawerNavItem(
                                            icon = Icons.Default.Groups,
                                            label = "Browse Talent & Providers",
                                            selected = currentRoute == Screen.Providers.route,
                                            onClick = { navigateFromDrawer(Screen.Providers.route) }
                                        )
                                        DrawerNavItem(
                                            icon = Icons.Default.GridView,
                                            label = stringResource(R.string.drawer_applications),
                                            selected = currentRoute == Screen.Applications.route,
                                            onClick = { navigateFromDrawer(Screen.Applications.route) }
                                        )
                                        DrawerNavItem(
                                            icon = Icons.Default.Bookmark,
                                            label = "Saved, Alerts & Bookings",
                                            selected = currentRoute == Screen.SavedAndBookings.route,
                                            onClick = { navigateFromDrawer(Screen.SavedAndBookings.route) }
                                        )
                                        DrawerNavItem(
                                            icon = Icons.Default.AccountBalanceWallet,
                                            label = "Wallet, Payouts & Pro",
                                            selected = currentRoute == Screen.Wallet.route,
                                            onClick = { navigateFromDrawer(Screen.Wallet.route) }
                                        )
                                        DrawerNavItem(
                                            icon = Icons.Default.School,
                                            label = "Skill Assessments & CV AI",
                                            selected = currentRoute == Screen.Assessments.route,
                                            onClick = { navigateFromDrawer(Screen.Assessments.route) }
                                        )
                                        DrawerNavItem(
                                            icon = Icons.Default.VideoCall,
                                            label = "Interviews, Team & Sessions",
                                            selected = currentRoute == Screen.WorkspaceExtras.route,
                                            onClick = { navigateFromDrawer(Screen.WorkspaceExtras.route) }
                                        )

                                        Spacer(modifier = Modifier.height(8.dp))
                                        HorizontalDivider(color = AlabasterBackground)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        DrawerSectionLabel(stringResource(R.string.drawer_account_trust))
                                        DrawerNavItem(
                                            icon = Icons.Default.Settings,
                                            label = stringResource(R.string.drawer_profile_settings),
                                            selected = currentRoute == Screen.Profile.route,
                                            onClick = { navigateFromDrawer(Screen.Profile.route) }
                                        )
                                        DrawerNavItem(
                                            icon = Icons.Default.SupportAgent,
                                            label = stringResource(R.string.drawer_fayda_verification),
                                            selected = currentRoute == Screen.FaydaVerification.route,
                                            onClick = { navigateFromDrawer(Screen.FaydaVerification.route) }
                                        )
                                        DrawerNavItem(
                                            icon = Icons.Default.LocationOn,
                                            label = "Live Ethiopian Map",
                                            selected = false,
                                            onClick = {
                                                AppNavDeepLink.browseTab = 2
                                                navigateFromDrawer(Screen.Browse.route)
                                            }
                                        )
                                        DrawerNavItem(
                                            icon = Icons.Default.Description,
                                            label = "Terms of Service",
                                            selected = false,
                                            onClick = {
                                                scope.launch { drawerState.close() }
                                                policyDialogTitle = "Terms of Service"
                                            }
                                        )
                                        DrawerNavItem(
                                            icon = Icons.Default.VerifiedUser,
                                            label = "Privacy Policy",
                                            selected = false,
                                            onClick = {
                                                scope.launch { drawerState.close() }
                                                policyDialogTitle = "Privacy Policy"
                                            }
                                        )
                                        }
                                    }

                                    // Bottom Outlined Sign Out Button
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                scope.launch { drawerState.close() }
                                                AuthRepository.logout()
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, WarmTaupe.copy(alpha = 0.5f))
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Logout,
                                                contentDescription = null,
                                                tint = DangerRed,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = stringResource(R.string.sign_out),
                                                color = DeepCharcoal,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp
                                            )
                                        }
                                    }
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

                    policyDialogTitle?.let { title ->
                        AlertDialog(
                            onDismissRequest = { policyDialogTitle = null },
                            title = { Text(title, fontWeight = FontWeight.Bold, color = DeepCharcoal) },
                            text = {
                                Text(
                                    text = if (title == "Terms of Service") {
                                        "EthioBridge connects verified Ethiopian employers, freelancers, and local service providers. All escrow contracts, Fayda ID verifications, and Chapa payments are governed by Ethiopian commercial and digital transaction standards."
                                    } else {
                                        "EthioBridge protects your national ID documents, phone number, and messages using encrypted transport (HTTPS/TLS) and role-based access control. Verification documents are reviewed only by authorized administrators."
                                    },
                                    fontSize = 13.sp,
                                    color = SlateSteelBlue
                                )
                            },
                            confirmButton = {
                                TextButton(onClick = { policyDialogTitle = null }) {
                                    Text("Close", color = JewelCyan, fontWeight = FontWeight.SemiBold)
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
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) JewelCyan.copy(alpha = 0.14f) else SurfaceWhite,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color(0xFF0284C7) else DeepCharcoal,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color(0xFF0284C7) else DeepCharcoal
            )
        }
    }
}
