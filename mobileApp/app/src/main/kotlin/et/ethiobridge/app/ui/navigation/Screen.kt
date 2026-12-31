package et.ethiobridge.app.ui.navigation

sealed class Screen(val route: String, val title: String) {
    // Bottom Tab Destinations
    object Home : Screen("home", "Discover")
    object Browse : Screen("browse", "Marketplace")
    object Messages : Screen("messages", "Messages")
    object Contracts : Screen("contracts", "Contracts")
    object Profile : Screen("profile", "Profile")

    // Auth Screens
    object Login : Screen("login", "Sign In")
    object Register : Screen("register", "Create Account")

    // Detail & Action Screens
    object ListingDetail : Screen("listing_detail/{listingId}", "Listing Detail") {
        fun createRoute(listingId: String) = "listing_detail/$listingId"
    }
    object Candidates : Screen("candidates/{listingId}/{listingTitle}", "AI Candidates") {
        fun createRoute(listingId: String, listingTitle: String) = "candidates/$listingId/$listingTitle"
    }
    object CreateListing : Screen("create_listing", "Post Opportunity")
    object Applications : Screen("applications", "Applications")
    object SkillsManagement : Screen("skills_management", "Skills Management")
    object FaydaVerification : Screen("fayda_verification", "National ID Verification")
    object Admin : Screen("admin", "Admin Console")
    object Wallet : Screen("wallet", "Wallet & Payouts")
    object SavedAndBookings : Screen("saved_bookings", "Saved & Bookings")
    object Assessments : Screen("assessments", "Skill Assessments")
    object WorkspaceExtras : Screen("workspace_extras", "Interviews & Team")
    object Providers : Screen("providers", "Browse Talent")
    object Evaluation : Screen("evaluation", "AI Benchmark Audit")
    object MyListings : Screen("my_listings", "My Listings")
    object RecommendedListings : Screen("recommended_listings", "AI Recommended Jobs")
}
