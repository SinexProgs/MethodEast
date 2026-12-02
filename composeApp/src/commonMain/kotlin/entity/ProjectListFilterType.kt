package entity

enum class ProjectListFilterType(val displayName: String) {
    ALL_EXCEPT_ARCHIVED("Все (неархивированные)"),
    DRAFT("Черновики"),
    SCHEDULED("Запланированные"),
    IN_PROGRESS("В работе"),
    COMPLETED("Завершённые"),
    CANCELLED("Отменённые"),
    ARCHIVED("Заархивированные");

    companion object {
        val ALL = ALL_EXCEPT_ARCHIVED
    }
}
