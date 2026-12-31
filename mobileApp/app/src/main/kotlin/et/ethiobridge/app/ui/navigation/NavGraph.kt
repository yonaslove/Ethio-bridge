package et.ethiobridge.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import et.ethiobridge.app.ui.screens.admin.AdminScreen
import et.ethiobridge.app.ui.screens.admin.AdminTab
import et.ethiobridge.app.ui.screens.admin.AdminViewModel
import et.ethiobridge.app.ui.screens.admin.EvaluationScreen

object AppNavDeepLink {
    var browseTab: Int? = null
    var adminTab: AdminTab? = null
}
import et.ethiobridge.app.ui.screens.applications.ApplicationsScreen
import et.ethiobridge.app.ui.screens.applications.ApplicationsViewModel
import et.ethiobridge.app.ui.screens.assessments.AssessmentsScreen
import et.ethiobridge.app.ui.screens.auth.AuthViewModel
import et.ethiobridge.app.ui.screens.auth.LoginScreen
import et.ethiobridge.app.ui.screens.auth.RegisterScreen
import et.ethiobridge.app.ui.screens.browse.BrowseScreen
import et.ethiobridge.app.ui.screens.browse.BrowseViewModel
import et.ethiobridge.app.ui.screens.candidates.CandidatesScreen
import et.ethiobridge.app.ui.screens.candidates.CandidatesViewModel
import et.ethiobridge.app.ui.screens.contracts.ContractsScreen
import et.ethiobridge.app.ui.screens.contracts.ContractsViewModel
import et.ethiobridge.app.ui.screens.extras.WorkspaceExtrasScreen
import et.ethiobridge.app.ui.screens.home.HomeScreen
import et.ethiobridge.app.ui.screens.home.HomeViewModel
import et.ethiobridge.app.ui.screens.home.RecommendedListingsScreen
import et.ethiobridge.app.ui.screens.listings.CreateListingScreen
import et.ethiobridge.app.ui.screens.listings.CreateListingViewModel
import et.ethiobridge.app.ui.screens.listings.ListingDetailScreen
import et.ethiobridge.app.ui.screens.listings.ListingDetailViewModel
import et.ethiobridge.app.ui.screens.listings.MyListingsScreen
import et.ethiobridge.app.ui.screens.messages.MessagesScreen
import et.ethiobridge.app.ui.screens.profile.ProfileScreen
import et.ethiobridge.app.ui.screens.profile.SkillsManagementScreen
import et.ethiobridge.app.ui.screens.providers.ProvidersScreen
import et.ethiobridge.app.ui.screens.saved.SavedAndBookingsScreen
import et.ethiobridge.app.ui.screens.verification.FaydaVerificationScreen
import et.ethiobridge.app.ui.screens.wallet.WalletScreen

@Composable
fun AppNavGraph(
    navController: NavHostController,
    startDestination: String = Screen.Login.route,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        // 1. Home / Discover
        composable(Screen.Home.route) {
            val vm: HomeViewModel = viewModel()
            HomeScreen(
                viewModel = vm,
                onListingClick = { listingId ->
                    navController.navigate(Screen.ListingDetail.createRoute(listingId))
                },
                onPostListingClick = {
                    navController.navigate(Screen.CreateListing.route)
                }
            )
        }

        // 2. Browse Marketplace
        composable(Screen.Browse.route) {
            val vm: BrowseViewModel = viewModel()
            BrowseScreen(
                viewModel = vm,
                onListingClick = { listingId ->
                    navController.navigate(Screen.ListingDetail.createRoute(listingId))
                },
                onOpenMessages = {
                    navController.navigate(Screen.Messages.route)
                }
            )
        }

        // 3. Messages
        composable(Screen.Messages.route) {
            MessagesScreen()
        }

        // 4. Contracts & Escrow
        composable(Screen.Contracts.route) {
            val vm: ContractsViewModel = viewModel()
            ContractsScreen(viewModel = vm)
        }

        // 5. User Profile
        composable(Screen.Profile.route) {
            ProfileScreen(
                onVerificationClick = {
                    navController.navigate(Screen.FaydaVerification.route)
                },
                onViewApplicationsClick = {
                    navController.navigate(Screen.Applications.route)
                },
                onManageSkillsClick = {
                    navController.navigate(Screen.SkillsManagement.route)
                }
            )
        }

        // 6. Auth Screens
        composable(Screen.Login.route) {
            val vm: AuthViewModel = viewModel()
            LoginScreen(
                viewModel = vm,
                onLoginSuccess = { navController.navigate(Screen.Home.route) },
                onNavigateToRegister = { navController.navigate(Screen.Register.route) }
            )
        }

        composable(Screen.Register.route) {
            val vm: AuthViewModel = viewModel()
            RegisterScreen(
                viewModel = vm,
                onRegisterSuccess = { navController.navigate(Screen.Home.route) },
                onNavigateToLogin = { navController.navigate(Screen.Login.route) }
            )
        }

        // 7. Post Opportunity Wizard
        composable(Screen.CreateListing.route) {
            val vm: CreateListingViewModel = viewModel()
            CreateListingScreen(
                viewModel = vm,
                onBackClick = { navController.popBackStack() },
                onSuccess = { navController.navigate(Screen.Home.route) }
            )
        }

        // 8. Listing Detail
        composable(
            route = Screen.ListingDetail.route,
            arguments = listOf(navArgument("listingId") { type = NavType.StringType })
        ) { backStackEntry ->
            val listingId = backStackEntry.arguments?.getString("listingId") ?: ""
            val vm = ListingDetailViewModel(listingId)
            ListingDetailScreen(
                viewModel = vm,
                onBackClick = { navController.popBackStack() },
                onViewCandidatesClick = { id, title ->
                    navController.navigate(Screen.Candidates.createRoute(id, title))
                }
            )
        }

        // 9. AI Candidates & Explainability
        composable(
            route = Screen.Candidates.route,
            arguments = listOf(
                navArgument("listingId") { type = NavType.StringType },
                navArgument("listingTitle") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val listingId = backStackEntry.arguments?.getString("listingId") ?: ""
            val listingTitle = backStackEntry.arguments?.getString("listingTitle") ?: ""
            val vm = CandidatesViewModel(listingId, listingTitle)
            CandidatesScreen(
                viewModel = vm,
                onBackClick = { navController.popBackStack() }
            )
        }

        // 10. Applications Screen
        composable(Screen.Applications.route) {
            val vm: ApplicationsViewModel = viewModel()
            ApplicationsScreen(
                viewModel = vm,
                onListingClick = { listingId ->
                    navController.navigate(Screen.ListingDetail.createRoute(listingId))
                }
            )
        }

        // 11. Skills Management
        composable(Screen.SkillsManagement.route) {
            SkillsManagementScreen(
                onBackClick = { navController.popBackStack() }
            )
        }

        // 12. Fayda Verification
        composable(Screen.FaydaVerification.route) {
            FaydaVerificationScreen(
                onBackClick = { navController.popBackStack() }
            )
        }

        // 13. Admin Governance Console
        composable(Screen.Admin.route) {
            val vm: AdminViewModel = viewModel()
            AdminScreen(viewModel = vm)
        }

        // 14. Wallet, Payouts & Pro
        composable(Screen.Wallet.route) {
            WalletScreen(onBackClick = { navController.popBackStack() })
        }

        // 15. Saved Listings, Alerts & Bookings
        composable(Screen.SavedAndBookings.route) {
            SavedAndBookingsScreen(
                onBackClick = { navController.popBackStack() },
                onListingClick = { id -> navController.navigate(Screen.ListingDetail.createRoute(id)) },
                onBrowseClick = { navController.navigate(Screen.Browse.route) }
            )
        }

        // 16. Skill Assessments, Badges & CV AI
        composable(Screen.Assessments.route) {
            AssessmentsScreen(onBackClick = { navController.popBackStack() })
        }

        // 17. Interviews, Team Seats & Active Sessions
        composable(Screen.WorkspaceExtras.route) {
            WorkspaceExtrasScreen(onBackClick = { navController.popBackStack() })
        }

        // 18. Browse Talent & Providers
        composable(Screen.Providers.route) {
            ProvidersScreen(onBackClick = { navController.popBackStack() })
        }

        // 19. AI Benchmark Audit
        composable(Screen.Evaluation.route) {
            EvaluationScreen(onBackClick = { navController.popBackStack() })
        }

        // 20. My Listings (Seeker / Dual)
        composable(Screen.MyListings.route) {
            MyListingsScreen(
                onBackClick = { navController.popBackStack() },
                onCreateClick = { navController.navigate(Screen.CreateListing.route) },
                onListingClick = { id -> navController.navigate(Screen.ListingDetail.createRoute(id)) },
                onCandidatesClick = { id, title -> navController.navigate(Screen.Candidates.createRoute(id, title)) }
            )
        }

        // 21. AI Recommended Listings (Provider / Dual)
        composable(Screen.RecommendedListings.route) {
            RecommendedListingsScreen(
                onBackClick = { navController.popBackStack() },
                onListingClick = { id -> navController.navigate(Screen.ListingDetail.createRoute(id)) }
            )
        }
    }
}
