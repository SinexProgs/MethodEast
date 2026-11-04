package data.db

import app.cash.sqldelight.EnumColumnAdapter
import app.cash.sqldelight.Query
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.JdbcDriver
import db.AppDatabase
import db.Project_stages
import db.Projects
import db.Users
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.sql.Connection
import java.sql.DriverManager

class SingleConnectionDriver(
    private val connection: Connection
) : JdbcDriver() {
    override fun getConnection(): Connection = connection

    override fun closeConnection(connection: Connection) {
        // closed in close()
    }

    override fun close() {
        try {
            connection.close()
        } catch (_: Exception) {
        }
    }

    override fun addListener(vararg queryKeys: String, listener: Query.Listener) {}
    override fun removeListener(vararg queryKeys: String, listener: Query.Listener) {}
    override fun notifyListeners(vararg queryKeys: String) {}
}

class PostgresService {
    private var driver: SqlDriver? = null
    var database: AppDatabase? = null
        private set

    suspend fun connect(config: PostgresConfig): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            disconnect()

            Class.forName("org.postgresql.Driver")
            val conn = DriverManager.getConnection(
                config.jdbcUrl,
                config.user,
                config.password
            )
            val sqlDriver = SingleConnectionDriver(conn)
            AppDatabase.Schema.create(sqlDriver)
            val appDb = AppDatabase.Companion(
                driver = sqlDriver,
                project_stagesAdapter = Project_stages.Adapter(
                    statusAdapter = EnumColumnAdapter()
                ),
                projectsAdapter = Projects.Adapter(
                    statusAdapter = EnumColumnAdapter()
                ),
                usersAdapter = Users.Adapter(
                    statusAdapter = EnumColumnAdapter()
                )
            )

            driver = sqlDriver
            database = appDb
        }
    }

    suspend fun disconnect() = withContext(Dispatchers.IO) {
        try {
            driver?.close()
        } catch (_: Exception) {
        }
        driver = null
        database = null
    }

    fun isConnected(): Boolean = (driver != null)
}
