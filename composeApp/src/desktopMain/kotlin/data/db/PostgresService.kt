package data.db

import app.cash.sqldelight.EnumColumnAdapter
import app.cash.sqldelight.Query
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.JdbcDriver
import db.AppDatabase
import db.Project_stages
import db.Projects
import db.Users
import entity.UserStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.sql.Connection
import java.sql.DriverManager
import java.text.SimpleDateFormat
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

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
    private var isDemoMode: Boolean = false
    private val demoList = mutableListOf<DbItem>()
    private var demoIdCounter: Long = 1L

    private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

    private fun getCurrentTimestamp(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        return sdf.format(Date())
    }

    private fun formatTimestamp(offsetDateTime: OffsetDateTime?): String {
        if (offsetDateTime == null) return ""
        return try {
            offsetDateTime.format(dateFormatter)
        } catch (_: Exception) {
            offsetDateTime.toString()
        }
    }

    suspend fun connect(config: PostgresConfig): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            disconnect()
            isDemoMode = false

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

    suspend fun enableDemoMode(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            disconnect()
            isDemoMode = true
            demoList.clear()
            demoIdCounter = 1L
            demoList.add(
                DbItem(
                    demoIdCounter++,
                    "Welcome to PostgreSQL ui example (SQLDelight)!",
                    getCurrentTimestamp()
                )
            )
            demoList.add(DbItem(demoIdCounter++, "This row is fetched from demo_items table", getCurrentTimestamp()))
            demoList.add(
                DbItem(
                    demoIdCounter++,
                    "You can delete any item or add a new one below",
                    getCurrentTimestamp()
                )
            )
            delay(150.milliseconds)
        }
    }

    suspend fun fetchItems(): Result<List<DbItem>> = withContext(Dispatchers.IO) {
        runCatching {
            if (isDemoMode) {
                delay(200.milliseconds)
                return@runCatching demoList.toList()
            }

            val db = database ?: throw IllegalStateException("No active database connection.")
            db.demoItemsQueries.selectAll { id, content, createdAt ->
                DbItem(
                    id = id,
                    content = content,
                    createdAt = formatTimestamp(createdAt)
                )
            }.executeAsList()
        }
    }

    suspend fun addItem(content: String): Result<DbItem> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = content.trim()
            require(trimmed.isNotEmpty()) { "Content cannot be empty" }

            if (isDemoMode) {
                delay(300.milliseconds)
                val newItem = DbItem(demoIdCounter++, trimmed, getCurrentTimestamp())
                demoList.add(newItem)
                return@runCatching newItem
            }

            val db = database ?: throw IllegalStateException("No active database connection.")
            db.demoItemsQueries.insertItem(trimmed) { id, rowContent, createdAt ->
                DbItem(
                    id = id,
                    content = rowContent,
                    createdAt = formatTimestamp(createdAt)
                )
            }.executeAsOne()
        }
    }

    suspend fun insertItems(contents: List<String>): Result<List<DbItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val validContents = contents.map { it.trim() }.filter { it.isNotEmpty() }
            require(validContents.isNotEmpty()) { "Contents list cannot be empty" }

            if (isDemoMode) {
                delay(300.milliseconds)
                val newItems = validContents.map { content ->
                    DbItem(demoIdCounter++, content, getCurrentTimestamp())
                }
                demoList.addAll(newItems)
                return@runCatching newItems
            }

            val db = database ?: throw IllegalStateException("No active database connection.")
            db.transactionWithResult {
                validContents.map { content ->
                    db.demoItemsQueries.insertItem(content) { id, rowContent, createdAt ->
                        DbItem(
                            id = id,
                            content = rowContent,
                            createdAt = formatTimestamp(createdAt)
                        )
                    }.executeAsOne()
                }
            }
        }
    }

    suspend fun deleteItem(id: Long): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (isDemoMode) {
                delay(250.milliseconds)
                demoList.removeAll { it.id == id }
                return@runCatching
            }

            val db = database ?: throw IllegalStateException("No active database connection.")
            db.demoItemsQueries.deleteItem(id)
        }
    }

    suspend fun disconnect() = withContext(Dispatchers.IO) {
        try {
            driver?.close()
        } catch (_: Exception) {
        }
        driver = null
        database = null
        isDemoMode = false
    }

    fun isConnected(): Boolean = (driver != null) || isDemoMode
    fun isDemo(): Boolean = isDemoMode
}
