package entity

enum class UserListSortType(val displayName: String) {
    NAME("ФИО"),
    ROLE("Должность"),
    HIRE_DATE("Дата найма"),
    STATUS("Статус")
}