package entity

enum class UserStatus(val displayName: String) {
    ACTIVE("Активен"),
    ON_LEAVE("В отпуске"),
    SICK_LEAVE("На больничном"),
    FIRED("Уволен")
}