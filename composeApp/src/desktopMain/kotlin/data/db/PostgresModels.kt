package data.db

data class PostgresConfig(
    val host: String = "localhost",
    val port: Int = 5432,
    val database: String = "postgres",
    val user: String = "postgres",
    val password: String = "postgres",
    val ssl: Boolean = false
) {
    val jdbcUrl: String
        get() {
            val sslParam = if (ssl) "?ssl=true" else "?sslmode=disable"
            return "jdbc:postgresql://$host:$port/$database$sslParam"
        }
}

data class DbItem(
    val id: Long,
    val content: String,
    val createdAt: String
)

sealed interface ConnectionStatus {
    data object Disconnected : ConnectionStatus
    data object Connecting : ConnectionStatus
    data class Connected(val info: String, val isDemo: Boolean = false) : ConnectionStatus
    data class Error(val message: String) : ConnectionStatus
}
