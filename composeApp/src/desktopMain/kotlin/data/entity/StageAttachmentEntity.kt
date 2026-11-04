package data.entity

import java.time.LocalDate

data class StageAttachmentEntity(
    val id: Int,
    val stageId: Int,
    val fileName: String,
    val createdDate: LocalDate,
    val userId: Int,
    val userFullName: String,
    val fileSizeBytes: Long
) {
    val fileSizeFormatted: String
        get() {
            val kb = fileSizeBytes / 1024.0
            return if (kb >= 1024.0) {
                val mb = kb / 1024.0
                "Размер: %.1f Мб".format(mb)
            } else {
                "Размер: %.0f Кб".format(kb)
            }
        }
}
