package et.ethiobridge.app.data.local

import et.ethiobridge.app.EthioBridgeApp

/**
 * Mobile Configuration for MySQL and Local SQL Database Operations.
 *
 * For Android Emulator:
 * - Host '10.0.2.2' maps to 'localhost' on the developer computer where MySQL runs on port 3306.
 * - User: root
 * - Password: MyPassword123
 * - Local SQL storage uses native SQLite (compatible with standard MySQL schema definitions).
 */
object MySqlConfig {
    // MySQL Server Settings for Android Emulator & Local Dev
    const val DEFAULT_MYSQL_HOST = "10.0.2.2"
    const val DEFAULT_MYSQL_PORT = 3306
    const val DEFAULT_MYSQL_DATABASE = "ethiobridge"
    const val DEFAULT_MYSQL_USER = "root"
    const val DEFAULT_MYSQL_PASSWORD = "MyPassword123"

    val jdbcUrl: String
        get() = "jdbc:mysql://$DEFAULT_MYSQL_HOST:$DEFAULT_MYSQL_PORT/$DEFAULT_MYSQL_DATABASE?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"

    // Local Mobile SQL Database Instance
    val localDatabase: EthioBridgeSqlDatabase? by lazy {
        try {
            EthioBridgeSqlDatabase(EthioBridgeApp.instance)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Returns true if local SQL database is initialized and ready for offline queries.
     */
    fun isLocalSqlReady(): Boolean = localDatabase != null
}
