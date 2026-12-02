package domain

import data.entity.StageAttachmentEntity
import java.time.LocalDate

interface AttachmentsRepository {
    suspend fun getAttachmentsByStageId(stageId: Int): Result<List<StageAttachmentEntity>>
    suspend fun getAttachmentsByProjectId(projectId: Int): Result<List<StageAttachmentEntity>>
    suspend fun getAttachmentsByAuthorId(authorId: Int): Result<List<StageAttachmentEntity>>
    suspend fun getAttachmentContent(id: Int): Result<Pair<String, ByteArray>>
    suspend fun insertAttachment(
        stageId: Int,
        fileName: String,
        content: ByteArray,
        userId: Int,
        createdDate: LocalDate = LocalDate.now()
    ): Result<Int>
    suspend fun deleteAttachment(id: Int): Result<Unit>
}
