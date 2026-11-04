package entity

enum class StageStatus(val displayName: String) {
    SCHEDULED("Запланирован"),
    IN_PROGRESS("В работе"),
    ON_HOLD("На паузе"),
    UNDER_REVIEW("На проверке"),
    COMPLETED("Завершён"),
    CANCELLED("Отменён")
}