package entity

enum class ProjectListSortType(val displayName: String) {
    NAME("Название"),
    STATUS("Статус"),
    START_DATE("Дата создания"),
    END_DATE("Дата завершения");

    companion object {
        val CREATED_DATE = START_DATE
        val FINISHED_DATE = END_DATE
    }
}
