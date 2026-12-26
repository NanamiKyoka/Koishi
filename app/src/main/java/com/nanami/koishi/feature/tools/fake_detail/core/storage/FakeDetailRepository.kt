package com.nanami.koishi.feature.tools.fake_detail.core.storage

import com.nanami.koishi.core.data.storage.BaseToolRepository
import com.nanami.koishi.core.data.storage.ToolStorageDao
import com.nanami.koishi.feature.tools.fake_detail.core.model.FakeDetailProject
import com.nanami.koishi.feature.tools.fake_detail.core.model.FakeDetailStorageData
import com.nanami.koishi.feature.tools.fake_detail.core.model.GeneratorId

class FakeDetailRepository(
    dao: ToolStorageDao,
) : BaseToolRepository<FakeDetailStorageData>(
    toolId = TOOL_ID,
    serializer = FakeDetailStorageData.serializer(),
    dao = dao,
    defaultData = FakeDetailStorageData(),
) {

    suspend fun upsertProject(project: FakeDetailProject, setAsActive: Boolean = true): FakeDetailStorageData =
        updateData { current ->
            val stamped = project.copy(updatedAt = System.currentTimeMillis())
            val remaining = current.projects.filterNot { it.id == stamped.id }
            val nextProjects = (listOf(stamped) + remaining)
                .sortedByDescending { it.updatedAt }
                .take(MAX_PROJECTS)
            val nextActive = if (setAsActive) {
                current.activeProjectIds + (stamped.generatorId.name to stamped.id)
            } else {
                current.activeProjectIds
            }
            current.copy(
                projects = nextProjects,
                activeProjectIds = nextActive,
                lastGeneratorId = stamped.generatorId,
            )
        }

    suspend fun deleteProject(projectId: String): FakeDetailStorageData =
        updateData { current ->
            val target = current.projects.find { it.id == projectId } ?: return@updateData current
            val nextProjects = current.projects.filterNot { it.id == projectId }
            val key = target.generatorId.name
            val nextActive = if (current.activeProjectIds[key] == projectId) {
                val fallback = nextProjects.firstOrNull { it.generatorId == target.generatorId }
                if (fallback != null) {
                    current.activeProjectIds + (key to fallback.id)
                } else {
                    current.activeProjectIds - key
                }
            } else {
                current.activeProjectIds
            }
            current.copy(
                projects = nextProjects,
                activeProjectIds = nextActive,
            )
        }

    suspend fun selectActiveProject(generatorId: GeneratorId, projectId: String): FakeDetailStorageData =
        updateData { current ->
            current.copy(
                activeProjectIds = current.activeProjectIds + (generatorId.name to projectId),
                lastGeneratorId = generatorId,
            )
        }

    companion object {
        const val TOOL_ID = "fake_detail"
        private const val MAX_PROJECTS = 60
    }
}
