package domain

import data.entity.UserEntity

interface ProjectStageMembersRepository {
    suspend fun getAllStageMembers(): Result<List<Pair<Int, Int>>>
    suspend fun getMembersByStageId(stageId: Int): Result<List<UserEntity>>
    suspend fun addMember(stageId: Int, userId: Int): Result<Unit>
    suspend fun removeMember(stageId: Int, userId: Int): Result<Unit>
}
