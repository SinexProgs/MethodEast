package entity

enum class UserStatus(val displayName: String) {
    ACTIVE("Активен(-на)"),
    ON_LEAVE("В отпуске"),
    SICK_LEAVE("На больничном"),
    FIRED("Уволен(-а)")
}