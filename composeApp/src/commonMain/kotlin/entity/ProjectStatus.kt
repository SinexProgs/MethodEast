package entity

enum class ProjectStatus(val displayName: String) {
    DRAFT("Черновик"),
    SCHEDULED("Запланирован"),
    IN_PROGRESS("В работе"),
    COMPLETED("Завершён"),
    CANCELLED("Отменён")
}