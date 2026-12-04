package et.ethiobridge.app.data.local

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import et.ethiobridge.app.data.model.*

/**
 * Native Android SQL Relational Database for EthioBridge Mobile.
 * Provides offline-first local SQL storage, caching, and MySQL compatibility
 * on Android devices using native SQL engine.
 */
class EthioBridgeSqlDatabase(context: Context) : SQLiteOpenHelper(
    context,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
) {

    companion object {
        const val DATABASE_NAME = "ethiobridge_mobile.db"
        const val DATABASE_VERSION = 1

        // Table: Listings
        const val TABLE_LISTINGS = "listings"
        const val COL_LISTING_ID = "id"
        const val COL_LISTING_TITLE = "title"
        const val COL_LISTING_DESC = "description"
        const val COL_LISTING_TYPE = "listing_type"
        const val COL_LISTING_REMOTE = "is_remote"
        const val COL_LISTING_BUDGET = "budget_max"
        const val COL_LISTING_LOCATION = "location_name"
        const val COL_LISTING_AVAILABILITY = "availability_required"

        // Table: Contracts
        const val TABLE_CONTRACTS = "contracts"
        const val COL_CONTRACT_ID = "id"
        const val COL_CONTRACT_LISTING_ID = "listing_id"
        const val COL_CONTRACT_LISTING_TITLE = "listing_title"
        const val COL_CONTRACT_CLIENT_ID = "client_user_id"
        const val COL_CONTRACT_CLIENT_NAME = "client_name"
        const val COL_CONTRACT_PROVIDER_ID = "provider_user_id"
        const val COL_CONTRACT_PROVIDER_NAME = "provider_name"
        const val COL_CONTRACT_TOTAL = "total_amount"
        const val COL_CONTRACT_CURRENCY = "currency"
        const val COL_CONTRACT_STATUS = "status"

        // Table: Milestones
        const val TABLE_MILESTONES = "milestones"
        const val COL_MILESTONE_ID = "id"
        const val COL_MILESTONE_CONTRACT_ID = "contract_id"
        const val COL_MILESTONE_TITLE = "title"
        const val COL_MILESTONE_AMOUNT = "amount"
        const val COL_MILESTONE_STATUS = "status"

        // Table: Applications
        const val TABLE_APPLICATIONS = "applications"
        const val COL_APP_ID = "id"
        const val COL_APP_LISTING_ID = "listing_id"
        const val COL_APP_LISTING_TITLE = "listing_title"
        const val COL_APP_APPLICANT_NAME = "applicant_name"
        const val COL_APP_HEADLINE = "headline"
        const val COL_APP_COVER_NOTE = "cover_note"
        const val COL_APP_PROPOSED_RATE = "proposed_rate"
        const val COL_APP_STATUS = "status"
        const val COL_APP_CREATED_AT = "created_at"

        // Table: User Session
        const val TABLE_USER = "cached_user"
        const val COL_USER_ID = "user_id"
        const val COL_USER_EMAIL = "email"
        const val COL_USER_NAME = "full_name"
        const val COL_USER_ROLES = "roles"
        const val COL_USER_CONNECTS = "connects_balance"
        const val COL_USER_TRUST = "trust_score"
        const val COL_USER_VERIFIED = "is_verified"
    }

    override fun onCreate(db: SQLiteDatabase) {
        // Listings Table
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_LISTINGS (
                $COL_LISTING_ID TEXT PRIMARY KEY,
                $COL_LISTING_TITLE TEXT NOT NULL,
                $COL_LISTING_DESC TEXT,
                $COL_LISTING_TYPE TEXT NOT NULL,
                $COL_LISTING_REMOTE INTEGER DEFAULT 0,
                $COL_LISTING_BUDGET REAL,
                $COL_LISTING_LOCATION TEXT,
                $COL_LISTING_AVAILABILITY TEXT
            )
            """.trimIndent()
        )

        // Contracts Table
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_CONTRACTS (
                $COL_CONTRACT_ID TEXT PRIMARY KEY,
                $COL_CONTRACT_LISTING_ID TEXT,
                $COL_CONTRACT_LISTING_TITLE TEXT,
                $COL_CONTRACT_CLIENT_ID TEXT,
                $COL_CONTRACT_CLIENT_NAME TEXT,
                $COL_CONTRACT_PROVIDER_ID TEXT,
                $COL_CONTRACT_PROVIDER_NAME TEXT,
                $COL_CONTRACT_TOTAL REAL,
                $COL_CONTRACT_CURRENCY TEXT DEFAULT 'ETB',
                $COL_CONTRACT_STATUS TEXT DEFAULT 'ACTIVE'
            )
            """.trimIndent()
        )

        // Milestones Table
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_MILESTONES (
                $COL_MILESTONE_ID TEXT PRIMARY KEY,
                $COL_MILESTONE_CONTRACT_ID TEXT,
                $COL_MILESTONE_TITLE TEXT NOT NULL,
                $COL_MILESTONE_AMOUNT REAL NOT NULL,
                $COL_MILESTONE_STATUS TEXT DEFAULT 'PENDING'
            )
            """.trimIndent()
        )

        // Applications Table
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_APPLICATIONS (
                $COL_APP_ID TEXT PRIMARY KEY,
                $COL_APP_LISTING_ID TEXT,
                $COL_APP_LISTING_TITLE TEXT,
                $COL_APP_APPLICANT_NAME TEXT,
                $COL_APP_HEADLINE TEXT,
                $COL_APP_COVER_NOTE TEXT,
                $COL_APP_PROPOSED_RATE REAL,
                $COL_APP_STATUS TEXT DEFAULT 'SUBMITTED',
                $COL_APP_CREATED_AT TEXT
            )
            """.trimIndent()
        )

        // User Cache Table
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_USER (
                $COL_USER_ID TEXT PRIMARY KEY,
                $COL_USER_EMAIL TEXT NOT NULL,
                $COL_USER_NAME TEXT NOT NULL,
                $COL_USER_ROLES TEXT,
                $COL_USER_CONNECTS INTEGER DEFAULT 40,
                $COL_USER_TRUST INTEGER DEFAULT 100,
                $COL_USER_VERIFIED INTEGER DEFAULT 0
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_LISTINGS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_CONTRACTS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_MILESTONES")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_APPLICATIONS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_USER")
        onCreate(db)
    }

    // ==========================================
    // Listings CRUD
    // ==========================================

    fun saveListings(listings: List<Listing>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (listing in listings) {
                val values = ContentValues().apply {
                    put(COL_LISTING_ID, listing.id)
                    put(COL_LISTING_TITLE, listing.title)
                    put(COL_LISTING_DESC, listing.description)
                    put(COL_LISTING_TYPE, listing.listingType.name)
                    put(COL_LISTING_REMOTE, if (listing.isRemote) 1 else 0)
                    put(COL_LISTING_BUDGET, listing.budgetMax)
                    put(COL_LISTING_LOCATION, listing.locationName)
                    put(COL_LISTING_AVAILABILITY, listing.availabilityRequired)
                }
                db.insertWithOnConflict(TABLE_LISTINGS, null, values, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getListings(type: ListingType? = null): List<Listing> {
        val list = mutableListOf<Listing>()
        val db = readableDatabase
        val selection = if (type != null) "$COL_LISTING_TYPE = ?" else null
        val selectionArgs = if (type != null) arrayOf(type.name) else null

        val cursor = db.query(
            TABLE_LISTINGS,
            null,
            selection,
            selectionArgs,
            null,
            null,
            null
        )

        cursor.use { c ->
            while (c.moveToNext()) {
                list.add(cursorToListing(c))
            }
        }
        return list
    }

    fun getListingById(id: String): Listing? {
        val db = readableDatabase
        val cursor = db.query(
            TABLE_LISTINGS,
            null,
            "$COL_LISTING_ID = ?",
            arrayOf(id),
            null,
            null,
            null
        )
        return cursor.use { c ->
            if (c.moveToFirst()) cursorToListing(c) else null
        }
    }

    private fun cursorToListing(c: Cursor): Listing {
        val typeStr = c.getString(c.getColumnIndexOrThrow(COL_LISTING_TYPE))
        val listingType = try {
            ListingType.valueOf(typeStr)
        } catch (_: Exception) {
            ListingType.JOB
        }

        return Listing(
            id = c.getString(c.getColumnIndexOrThrow(COL_LISTING_ID)),
            title = c.getString(c.getColumnIndexOrThrow(COL_LISTING_TITLE)),
            description = c.getString(c.getColumnIndexOrThrow(COL_LISTING_DESC)) ?: "",
            listingType = listingType,
            isRemote = c.getInt(c.getColumnIndexOrThrow(COL_LISTING_REMOTE)) == 1,
            budgetMax = if (!c.isNull(c.getColumnIndexOrThrow(COL_LISTING_BUDGET))) {
                c.getDouble(c.getColumnIndexOrThrow(COL_LISTING_BUDGET))
            } else null,
            locationName = c.getString(c.getColumnIndexOrThrow(COL_LISTING_LOCATION)),
            availabilityRequired = c.getString(c.getColumnIndexOrThrow(COL_LISTING_AVAILABILITY)) ?: "Full-time"
        )
    }

    // ==========================================
    // Contracts & Milestones CRUD
    // ==========================================

    fun saveContracts(contracts: List<Contract>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (contract in contracts) {
                val cv = ContentValues().apply {
                    put(COL_CONTRACT_ID, contract.id)
                    put(COL_CONTRACT_LISTING_ID, contract.listingId)
                    put(COL_CONTRACT_LISTING_TITLE, contract.listingTitle)
                    put(COL_CONTRACT_CLIENT_ID, contract.clientUserId)
                    put(COL_CONTRACT_CLIENT_NAME, contract.clientName)
                    put(COL_CONTRACT_PROVIDER_ID, contract.providerUserId)
                    put(COL_CONTRACT_PROVIDER_NAME, contract.providerName)
                    put(COL_CONTRACT_TOTAL, contract.totalAmount)
                    put(COL_CONTRACT_CURRENCY, contract.currency)
                    put(COL_CONTRACT_STATUS, contract.status)
                }
                db.insertWithOnConflict(TABLE_CONTRACTS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)

                // Save Milestones
                for (ms in contract.milestones) {
                    val mcv = ContentValues().apply {
                        put(COL_MILESTONE_ID, ms.id)
                        put(COL_MILESTONE_CONTRACT_ID, contract.id)
                        put(COL_MILESTONE_TITLE, ms.title)
                        put(COL_MILESTONE_AMOUNT, ms.amount)
                        put(COL_MILESTONE_STATUS, ms.status)
                    }
                    db.insertWithOnConflict(TABLE_MILESTONES, null, mcv, SQLiteDatabase.CONFLICT_REPLACE)
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getContracts(): List<Contract> {
        val contracts = mutableListOf<Contract>()
        val db = readableDatabase
        val cursor = db.query(TABLE_CONTRACTS, null, null, null, null, null, null)

        cursor.use { c ->
            while (c.moveToNext()) {
                val contractId = c.getString(c.getColumnIndexOrThrow(COL_CONTRACT_ID))
                val milestones = getMilestonesForContract(db, contractId)

                contracts.add(
                    Contract(
                        id = contractId,
                        listingId = c.getString(c.getColumnIndexOrThrow(COL_CONTRACT_LISTING_ID)) ?: "",
                        listingTitle = c.getString(c.getColumnIndexOrThrow(COL_CONTRACT_LISTING_TITLE)) ?: "",
                        clientUserId = c.getString(c.getColumnIndexOrThrow(COL_CONTRACT_CLIENT_ID)) ?: "",
                        clientName = c.getString(c.getColumnIndexOrThrow(COL_CONTRACT_CLIENT_NAME)) ?: "",
                        providerUserId = c.getString(c.getColumnIndexOrThrow(COL_CONTRACT_PROVIDER_ID)) ?: "",
                        providerName = c.getString(c.getColumnIndexOrThrow(COL_CONTRACT_PROVIDER_NAME)) ?: "",
                        totalAmount = c.getDouble(c.getColumnIndexOrThrow(COL_CONTRACT_TOTAL)),
                        currency = c.getString(c.getColumnIndexOrThrow(COL_CONTRACT_CURRENCY)) ?: "ETB",
                        status = c.getString(c.getColumnIndexOrThrow(COL_CONTRACT_STATUS)) ?: "ACTIVE",
                        milestones = milestones
                    )
                )
            }
        }
        return contracts
    }

    private fun getMilestonesForContract(db: SQLiteDatabase, contractId: String): List<Milestone> {
        val milestones = mutableListOf<Milestone>()
        val cursor = db.query(
            TABLE_MILESTONES,
            null,
            "$COL_MILESTONE_CONTRACT_ID = ?",
            arrayOf(contractId),
            null,
            null,
            null
        )
        cursor.use { c ->
            while (c.moveToNext()) {
                milestones.add(
                    Milestone(
                        id = c.getString(c.getColumnIndexOrThrow(COL_MILESTONE_ID)),
                        title = c.getString(c.getColumnIndexOrThrow(COL_MILESTONE_TITLE)),
                        amount = c.getDouble(c.getColumnIndexOrThrow(COL_MILESTONE_AMOUNT)),
                        status = c.getString(c.getColumnIndexOrThrow(COL_MILESTONE_STATUS)) ?: "PENDING"
                    )
                )
            }
        }
        return milestones
    }

    // ==========================================
    // Applications CRUD
    // ==========================================

    fun saveApplications(apps: List<Application>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (app in apps) {
                val cv = ContentValues().apply {
                    put(COL_APP_ID, app.id)
                    put(COL_APP_LISTING_ID, app.listingId)
                    put(COL_APP_LISTING_TITLE, app.listingTitle)
                    put(COL_APP_APPLICANT_NAME, app.applicantName)
                    put(COL_APP_HEADLINE, app.headline)
                    put(COL_APP_COVER_NOTE, app.coverNote)
                    put(COL_APP_PROPOSED_RATE, app.proposedRate)
                    put(COL_APP_STATUS, app.status)
                    put(COL_APP_CREATED_AT, app.createdAt)
                }
                db.insertWithOnConflict(TABLE_APPLICATIONS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getApplications(): List<Application> {
        val apps = mutableListOf<Application>()
        val db = readableDatabase
        val cursor = db.query(TABLE_APPLICATIONS, null, null, null, null, null, null)

        cursor.use { c ->
            while (c.moveToNext()) {
                apps.add(
                    Application(
                        id = c.getString(c.getColumnIndexOrThrow(COL_APP_ID)),
                        listingId = c.getString(c.getColumnIndexOrThrow(COL_APP_LISTING_ID)),
                        listingTitle = c.getString(c.getColumnIndexOrThrow(COL_APP_LISTING_TITLE)),
                        applicantName = c.getString(c.getColumnIndexOrThrow(COL_APP_APPLICANT_NAME)),
                        headline = c.getString(c.getColumnIndexOrThrow(COL_APP_HEADLINE)),
                        coverNote = c.getString(c.getColumnIndexOrThrow(COL_APP_COVER_NOTE)),
                        proposedRate = if (!c.isNull(c.getColumnIndexOrThrow(COL_APP_PROPOSED_RATE))) {
                            c.getDouble(c.getColumnIndexOrThrow(COL_APP_PROPOSED_RATE))
                        } else null,
                        status = c.getString(c.getColumnIndexOrThrow(COL_APP_STATUS)) ?: "SUBMITTED",
                        createdAt = c.getString(c.getColumnIndexOrThrow(COL_APP_CREATED_AT))
                    )
                )
            }
        }
        return apps
    }
}
