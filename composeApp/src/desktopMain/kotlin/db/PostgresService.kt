package db

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.sql.Connection
import java.sql.DriverManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

class PostgresService {
    private var connection: Connection? = null
    private var isDemoMode: Boolean = false
    private val demoList = mutableListOf<DbItem>()
    private var demoIdCounter: Long = 1L

    private fun getCurrentTimestamp(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        return sdf.format(Date())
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
            connection = conn

            conn.createStatement().use { stmt ->
                stmt.execute(
                    """
                    CREATE TABLE IF NOT EXISTS demo_items (
                        id BIGSERIAL PRIMARY KEY,
                        content TEXT NOT NULL,
                        created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
                    );
                    """.trimIndent()
                )
            }
            Unit
        }
    }

    suspend fun enableDemoMode(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            disconnect()
            isDemoMode = true
            demoList.clear()
            demoIdCounter = 1L
            demoList.add(DbItem(demoIdCounter++, "Welcome to PostgreSQL screen example!", getCurrentTimestamp()))
            demoList.add(DbItem(demoIdCounter++, "This row is fetched from demo_items table", getCurrentTimestamp()))
            demoList.add(DbItem(demoIdCounter++, "You can delete any item or add a new one below", getCurrentTimestamp()))
            delay(150.milliseconds)
        }
    }

    suspend fun fetchItems(): Result<List<DbItem>> = withContext(Dispatchers.IO) {
        runCatching {
            if (isDemoMode) {
                delay(200.milliseconds)
                return@runCatching demoList.toList()
            }

            val conn = connection ?: throw IllegalStateException("No active database connection.")
            val items = mutableListOf<DbItem>()
            val sql = """
                SELECT id, content, to_char(created_at, 'YYYY-MM-DD HH24:MI:SS') as formatted_date
                FROM demo_items
                ORDER BY id ASC;
            """.trimIndent()

            conn.createStatement().use { stmt ->
                stmt.executeQuery(sql).use { rs ->
                    while (rs.next()) {
                        val id = rs.getLong("id")
                        val content = rs.getString("content")
                        val createdAt = rs.getString("formatted_date") ?: ""
                        items.add(DbItem(id, content, createdAt))
                    }
                }
            }
            items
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

            val conn = connection ?: throw IllegalStateException("No active database connection.")
            val sql = """
                INSERT INTO demo_items (content)
                VALUES (?)
                RETURNING id, content, to_char(created_at, 'YYYY-MM-DD HH24:MI:SS') as formatted_date;
            """.trimIndent()

            conn.prepareStatement(sql).use { stmt ->
                stmt.setString(1, trimmed)
                stmt.executeQuery().use { rs ->
                    if (rs.next()) {
                        val id = rs.getLong("id")
                        val rowContent = rs.getString("content")
                        val createdAt = rs.getString("formatted_date") ?: ""
                        DbItem(id, rowContent, createdAt)
                    } else {
                        throw IllegalStateException("Failed to retrieve created record from database.")
                    }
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

            val conn = connection ?: throw IllegalStateException("No active database connection.")
            val sql = "DELETE FROM demo_items WHERE id = ?;"
            conn.prepareStatement(sql).use { stmt ->
                stmt.setLong(1, id)
                val affected = stmt.executeUpdate()
                if (affected == 0) {
                    throw IllegalStateException("Record with ID $id was not found in database.")
                }
            }
        }
    }

    suspend fun disconnect() = withContext(Dispatchers.IO) {
        try {
            connection?.close()
        } catch (_: Exception) {}
        connection = null
        isDemoMode = false
    }

    fun isConnected(): Boolean = (connection != null && !connection!!.isClosed) || isDemoMode
    fun isDemo(): Boolean = isDemoMode
}
