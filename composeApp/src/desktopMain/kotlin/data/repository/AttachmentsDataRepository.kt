package data.repository

import data.db.PostgresService
import data.entity.StageAttachmentEntity
import domain.AttachmentsRepository
import service.ServiceLocator
import java.time.LocalDate

class AttachmentsDataRepository(
    private val postgresService: PostgresService = ServiceLocator.get()
) : AttachmentsRepository {
    override suspend fun getAttachmentsByStageId(stageId: Int): Result<List<StageAttachmentEntity>> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")
            database.attachmentsQueries.selectAttachmentsByStageId(stageId) { id, sId, fileName, createdDate, userId, fileSizeBytes, userFirstName, userLastName, userMiddleName ->
                val fullName = getFullName(userLastName, userFirstName, userMiddleName)
                StageAttachmentEntity(
                    id = id,
                    stageId = sId,
                    fileName = fileName,
                    createdDate = createdDate,
                    userId = userId,
                    userFullName = fullName,
                    fileSizeBytes = fileSizeBytes.toLong()
                )
            }.executeAsList()
        }
    }

    override suspend fun getAttachmentsByProjectId(projectId: Int): Result<List<StageAttachmentEntity>> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")
            database.attachmentsQueries.selectAttachmentsByProjectId(projectId) { id, sId, fileName, createdDate, userId, fileSizeBytes, userFirstName, userLastName, userMiddleName ->
                val fullName = getFullName(userLastName, userFirstName, userMiddleName)
                StageAttachmentEntity(
                    id = id,
                    stageId = sId,
                    fileName = fileName,
                    createdDate = createdDate,
                    userId = userId,
                    userFullName = fullName,
                    fileSizeBytes = fileSizeBytes.toLong()
                )
            }.executeAsList()
        }
    }

    override suspend fun getAttachmentsByAuthorId(authorId: Int): Result<List<StageAttachmentEntity>> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")
            database.attachmentsQueries.selectAttachmentsByAuthorId(authorId) { id, sId, fileName, createdDate, userId, fileSizeBytes, userFirstName, userLastName, userMiddleName ->
                val fullName = getFullName(userLastName, userFirstName, userMiddleName)
                StageAttachmentEntity(
                    id = id,
                    stageId = sId,
                    fileName = fileName,
                    createdDate = createdDate,
                    userId = userId,
                    userFullName = fullName,
                    fileSizeBytes = fileSizeBytes.toLong()
                )
            }.executeAsList()
        }
    }

    override suspend fun getAttachmentContent(id: Int): Result<Pair<String, ByteArray>> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")
            val row = database.attachmentsQueries.selectAttachmentContentById(id).executeAsOne()
            Pair(row.file_name, row.content)
        }
    }

    override suspend fun insertAttachment(
        stageId: Int,
        fileName: String,
        content: ByteArray,
        userId: Int,
        createdDate: LocalDate
    ): Result<Int> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")
            database.attachmentsQueries.insertAttachment(
                stageId = stageId,
                fileName = fileName,
                content = content,
                createdDate = createdDate,
                userId = userId
            ).executeAsOne()
        }
    }

    override suspend fun deleteAttachment(id: Int): Result<Unit> {
        return runCatching {
            val database = postgresService.database ?: throw NullPointerException("База данных не инициализирована")
            database.attachmentsQueries.deleteAttachment(id)
        }
    }

    private fun getFullName(lastName: String, firstName: String, middleName: String?): String {
        return "$lastName $firstName".let {
            if (middleName == null) it else "$it $middleName"
        }
    }
}
