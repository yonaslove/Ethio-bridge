package et.ethiobridge.app.model

import et.ethiobridge.app.data.local.MySqlConfig
import et.ethiobridge.app.data.model.*
import et.ethiobridge.app.data.repository.AuthRepository
import org.junit.Assert.*
import org.junit.Test

class ModelSanityTest {

    @Test
    fun testListingType_hasAllThreeMarketplacePillars() {
        val pillars = ListingType.values().map { it.name }
        assertTrue("Must support formal employment", pillars.contains("JOB"))
        assertTrue("Must support freelance projects", pillars.contains("FREELANCE_PROJECT"))
        assertTrue("Must support local trades", pillars.contains("LOCAL_SERVICE_REQUEST"))
        assertEquals(3, ListingType.values().size)
    }

    @Test
    fun testTestPersonas_allFivePersonasPresent() {
        val personas = AuthRepository.testPersonas
        assertEquals(5, personas.size)

        val ids = personas.map { it.id }
        assertTrue(ids.contains("seeker1"))
        assertTrue(ids.contains("provider1"))
        assertTrue(ids.contains("provider2"))
        assertTrue(ids.contains("dualuser"))
        assertTrue(ids.contains("admin"))
    }

    @Test
    fun testUser_defaultsConnectsAndTrustScore() {
        val user = User(
            userId = "usr-01",
            email = "test@ethiobridge.et",
            fullName = "Abebe Bikila",
            roles = listOf("PROVIDER")
        )
        assertEquals(40, user.connectsBalance)
        assertEquals(100, user.trustScore)
        assertFalse(user.isVerified)
    }

    @Test
    fun testContract_milestoneComputation() {
        val contract = Contract(
            id = "c-1",
            listingId = "l-1",
            listingTitle = "Spring Boot Microservices",
            clientUserId = "seeker1",
            clientName = "Sara Bekele",
            providerUserId = "provider1",
            providerName = "Dawit Tadesse",
            totalAmount = 25000.0,
            milestones = listOf(
                Milestone("m-1", "Phase 1: DB & Auth", 10000.0, "FUNDED"),
                Milestone("m-2", "Phase 2: REST API", 15000.0, "PENDING")
            )
        )
        assertEquals("ETB", contract.currency)
        assertEquals(2, contract.milestones.size)
        assertEquals(25000.0, contract.milestones.sumOf { it.amount }, 0.01)
    }

    @Test
    fun testCandidateMatchResult_factorAttributionWeights() {
        val factors = listOf(
            Factor(name = "Semantic Fit", weight = 0.40, contribution = 0.38),
            Factor(name = "Experience", weight = 0.25, contribution = 0.24),
            Factor(name = "Fayda ID", weight = 0.20, contribution = 0.20),
            Factor(name = "Proximity", weight = 0.15, contribution = 0.12)
        )
        val sumWeights = factors.sumOf { it.weight }
        assertEquals(1.0, sumWeights, 0.001)

        val totalContribution = factors.sumOf { it.contribution }
        assertTrue(totalContribution in 0.0..1.0)
    }

    @Test
    fun testMySqlConfig_defaultSettings() {
        assertEquals("10.0.2.2", MySqlConfig.DEFAULT_MYSQL_HOST)
        assertEquals(3306, MySqlConfig.DEFAULT_MYSQL_PORT)
        assertEquals("ethiobridge", MySqlConfig.DEFAULT_MYSQL_DATABASE)
        assertEquals("root", MySqlConfig.DEFAULT_MYSQL_USER)
        assertEquals("MyPassword123", MySqlConfig.DEFAULT_MYSQL_PASSWORD)
        assertTrue(MySqlConfig.jdbcUrl.startsWith("jdbc:mysql://10.0.2.2:3306/ethiobridge"))
    }
}
