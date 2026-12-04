package et.ethiobridge.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import et.ethiobridge.app.R
import et.ethiobridge.app.ui.navigation.Screen
import et.ethiobridge.app.ui.theme.*

data class BottomNavItem(
    val screen: Screen,
    val icon: ImageVector,
    val label: String,
    val showBadge: Boolean = false,
    val badgeCount: Int = 0
)

@Composable
fun BottomNavBar(navController: NavController) {
    val unreadCount by produceState(initialValue = 0) {
        // Poll unread count every time the composable is active (lightweight)
        try {
            val api = et.ethiobridge.app.data.api.RetrofitClient.apiService
            val resp = api.getUnreadNotificationCount()
            value = resp.count
        } catch (_: Exception) {
            value = 0
        }
    }

    val items = listOf(
        BottomNavItem(Screen.Home, Icons.Default.Home, stringResource(R.string.nav_home)),
        BottomNavItem(Screen.Browse, Icons.Default.Search, stringResource(R.string.nav_browse)),
        BottomNavItem(
            Screen.Messages,
            Icons.Default.Chat,
            stringResource(R.string.nav_messages),
            showBadge = unreadCount > 0,
            badgeCount = unreadCount
        ),
        BottomNavItem(Screen.Contracts, Icons.Default.AccountBalanceWallet, stringResource(R.string.nav_my_work)),
        BottomNavItem(Screen.Profile, Icons.Default.Person, stringResource(R.string.nav_profile))
    )

    val navBackStackEntry = navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry.value?.destination?.route

    NavigationBar(
        containerColor = SurfaceWhite,
        tonalElevation = 8.dp
    ) {
        items.forEach { item ->
            val isSelected = currentRoute == item.screen.route
            NavigationBarItem(
                icon = {
                    if (item.showBadge && item.badgeCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge(containerColor = DangerRed) {
                                    Text(
                                        text = if (item.badgeCount > 9) "9+" else item.badgeCount.toString(),
                                        color = SurfaceWhite,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = if (isSelected) JewelCyan else SlateSteelBlue
                            )
                        }
                    } else {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = if (isSelected) JewelCyan else SlateSteelBlue
                        )
                    }
                },
                label = {
                    Text(
                        text = item.label,
                        color = if (isSelected) JewelCyan else SlateSteelBlue,
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                selected = isSelected,
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = JewelCyan.copy(alpha = 0.15f)
                ),
                onClick = {
                    if (currentRoute != item.screen.route) {
                        navController.navigate(item.screen.route) {
                            popUpTo(Screen.Home.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }
            )
        }
    }
}
