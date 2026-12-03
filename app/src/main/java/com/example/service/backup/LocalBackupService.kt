package com.example.service.backup

import androidx.room.withTransaction
import com.example.core.util.JalaliDateUtil
import com.example.data.local.ArmanDatabase
import com.example.data.local.DatabaseMigrations
import com.example.data.local.entity.CalendarOccasionEntity
import com.example.data.local.entity.CampaignEntity
import com.example.data.local.entity.CampaignProjectCrossRefEntity
import com.example.data.local.entity.ContentItemEntity
import com.example.data.local.entity.CustomContentTypeEntity
import com.example.data.local.entity.EmployeeActivityLogEntity
import com.example.data.local.entity.ProductionStageRecordEntity
import com.example.data.local.entity.ProjectEntity
import com.example.data.local.entity.ProjectMemberAssignmentEntity
import com.example.data.local.entity.ProjectOccasionVisibilityEntity
import com.example.data.local.entity.StageTemplateEntity
import com.example.data.local.entity.TeamMemberEntity
import com.example.data.model.AssignmentStatus
import com.example.data.model.CampaignStatus
import com.example.data.model.ContentStatus
import com.example.data.model.DataSourceType
import com.example.data.model.MemberStatus
import com.example.data.model.MonthlyContentTarget
import com.example.data.model.OccasionCategory
import com.example.data.model.OccasionImportance
import com.example.data.model.ProductionStageStatus
import com.example.data.model.ProjectStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

data class BackupPreviewSummary(
    val schemaVersion: Int,
    val exportedAtEpochMillis: Long,
    val exportedAtJalali: String,
    val memberCount: Int,
    val projectCount: Int,
    val assignmentCount: Int,
    val occasionCount: Int,
    val activityLogCount: Int,
    val contentItemCount: Int = 0,
    val productionStageCount: Int = 0,
    val campaignCount: Int = 0
)

data class ParsedBackupPayload(
    val summary: BackupPreviewSummary,
    val members: List<TeamMemberEntity>,
    val projects: List<ProjectEntity>,
    val assignments: List<ProjectMemberAssignmentEntity>,
    val occasions: List<CalendarOccasionEntity>,
    val activityLogs: List<EmployeeActivityLogEntity>,
    val contentTypes: List<CustomContentTypeEntity> = emptyList(),
    val stageTemplates: List<StageTemplateEntity> = emptyList(),
    val contentItems: List<ContentItemEntity> = emptyList(),
    val productionStages: List<ProductionStageRecordEntity> = emptyList(),
    val campaigns: List<CampaignEntity> = emptyList(),
    val campaignProjects: List<CampaignProjectCrossRefEntity> = emptyList(),
    val projectOccasionLinks: List<ProjectOccasionVisibilityEntity> = emptyList()
)

sealed interface BackupValidationResult {
    data class Valid(val payload: ParsedBackupPayload) : BackupValidationResult
    data class Invalid(val errorCode: BackupErrorCode, val details: String = "") : BackupValidationResult
}

enum class BackupErrorCode {
    EMPTY_FILE,
    MALFORMED_JSON,
    UNSUPPORTED_APP_SIGNATURE,
    UNSUPPORTED_SCHEMA_VERSION,
    CHECKSUM_MISMATCH,
    BROKEN_REFERENTIAL_INTEGRITY,
    INVALID_RECORD_DATA
}

class LocalBackupService(private val database: ArmanDatabase) {

    companion object {
        const val APP_SIGNATURE = "ARMAN_AGENT_LOCAL_BACKUP"
        const val CURRENT_SCHEMA_VERSION = 2
    }

    suspend fun exportToJson(): String = withContext(Dispatchers.IO) {
        val members = database.teamMemberDao().getAllMembersOnce()
        val projects = database.projectDao().getAllProjectsOnce()
        val assignments = database.projectAssignmentDao().getAllAssignmentsOnce()
        val occasions = database.calendarOccasionDao().getAllOccasionsOnce()
        val activityLogs = database.futureModuleDao().getAllActivityLogsOnce()
        val contentTypes = database.contentProductionDao().getAllContentTypesOnce()
        val stageTemplates = database.contentProductionDao().getStageTemplatesOnce()
        val contentItems = database.contentProductionDao().getAllContentItemsOnce()
        val productionStages = database.contentProductionDao().getAllStagesOnce()
        val campaigns = database.campaignDao().getAllCampaignsOnce()
        val campaignProjects = database.campaignDao().getAllCampaignProjectsOnce()
        val projectOccasionLinks = database.campaignDao().getAllProjectOccasionLinksOnce()

        val dataObj = JSONObject().apply {
            put("team_members", JSONArray().apply { members.forEach { put(memberToJson(it)) } })
            put("projects", JSONArray().apply { projects.forEach { put(projectToJson(it)) } })
            put("project_member_assignments", JSONArray().apply { assignments.forEach { put(assignmentToJson(it)) } })
            put("calendar_occasions", JSONArray().apply { occasions.forEach { put(occasionToJson(it)) } })
            put("employee_activity_history", JSONArray().apply { activityLogs.forEach { put(activityToJson(it)) } })
            // Phase 02 modules
            put("custom_content_types", JSONArray().apply { contentTypes.forEach { put(contentTypeToJson(it)) } })
            put("stage_templates", JSONArray().apply { stageTemplates.forEach { put(stageTemplateToJson(it)) } })
            put("content_items", JSONArray().apply { contentItems.forEach { put(contentItemToJson(it)) } })
            put("production_stages", JSONArray().apply { productionStages.forEach { put(productionStageToJson(it)) } })
            put("campaigns", JSONArray().apply { campaigns.forEach { put(campaignToJson(it)) } })
            put("campaign_projects", JSONArray().apply { campaignProjects.forEach { put(campaignProjectToJson(it)) } })
            put("project_occasion_visibility", JSONArray().apply { projectOccasionLinks.forEach { put(projectOccasionLinkToJson(it)) } })
            // Extensible slots reserved for Phase 03/04 modules
            put("planned_tasks", JSONArray())
            put("approved_work_records", JSONArray())
            put("financial_records", JSONArray())
            put("local_reminders", JSONArray())
        }

        val now = System.currentTimeMillis()
        val dataCanonical = dataObj.toString()
        val checksum = sha256Hex(dataCanonical)

        val root = JSONObject().apply {
            put("appSignature", APP_SIGNATURE)
            put("schemaVersion", CURRENT_SCHEMA_VERSION)
            put("exportedAtEpochMillis", now)
            put("exportedAtJalali", JalaliDateUtil.formatJalali(now, false))
            put("checksumSha256", checksum)
            put("data", dataObj)
        }
        root.toString(2)
    }

    suspend fun validateBackupJson(rawJson: String): BackupValidationResult = withContext(Dispatchers.IO) {
        if (rawJson.isBlank()) {
            return@withContext BackupValidationResult.Invalid(BackupErrorCode.EMPTY_FILE)
        }
        val root = try {
            JSONObject(rawJson)
        } catch (e: Exception) {
            return@withContext BackupValidationResult.Invalid(
                BackupErrorCode.MALFORMED_JSON,
                e.message.orEmpty()
            )
        }

        if (root.optString("appSignature") != APP_SIGNATURE) {
            return@withContext BackupValidationResult.Invalid(BackupErrorCode.UNSUPPORTED_APP_SIGNATURE)
        }

        val schemaVersion = root.optInt("schemaVersion", -1)
        if (schemaVersion !in 1..CURRENT_SCHEMA_VERSION) {
            return@withContext BackupValidationResult.Invalid(
                BackupErrorCode.UNSUPPORTED_SCHEMA_VERSION,
                "schemaVersion=$schemaVersion"
            )
        }

        val dataObj = root.optJSONObject("data")
            ?: return@withContext BackupValidationResult.Invalid(BackupErrorCode.MALFORMED_JSON, "Missing data")

        val expectedChecksum = root.optString("checksumSha256", "")
        val actualChecksum = sha256Hex(dataObj.toString())
        if (expectedChecksum.isBlank() || expectedChecksum != actualChecksum) {
            return@withContext BackupValidationResult.Invalid(BackupErrorCode.CHECKSUM_MISMATCH)
        }

        return@withContext try {
            val members = parseMembers(dataObj.optJSONArray("team_members") ?: JSONArray())
            val projects = parseProjects(dataObj.optJSONArray("projects") ?: JSONArray())
            val assignments = parseAssignments(dataObj.optJSONArray("project_member_assignments") ?: JSONArray())
            val occasions = parseOccasions(dataObj.optJSONArray("calendar_occasions") ?: JSONArray())
            val logs = parseActivityLogs(dataObj.optJSONArray("employee_activity_history") ?: JSONArray())

            val contentTypes = parseContentTypes(dataObj.optJSONArray("custom_content_types") ?: JSONArray())
            val stageTemplates = parseStageTemplates(dataObj.optJSONArray("stage_templates") ?: JSONArray())
            val contentItems = parseContentItems(dataObj.optJSONArray("content_items") ?: JSONArray())
            val productionStages = parseProductionStages(dataObj.optJSONArray("production_stages") ?: JSONArray())
            val campaigns = parseCampaigns(dataObj.optJSONArray("campaigns") ?: JSONArray())
            val campaignProjects = parseCampaignProjects(dataObj.optJSONArray("campaign_projects") ?: JSONArray())
            val projectOccasionLinks = parseProjectOccasionLinks(dataObj.optJSONArray("project_occasion_visibility") ?: JSONArray())

            val memberIds = members.map { it.id }.toSet()
            val projectIds = projects.map { it.id }.toSet()
            val occasionIds = occasions.map { it.id }.toSet()
            val campaignIds = campaigns.map { it.id }.toSet()
            val contentIds = contentItems.map { it.id }.toSet()

            val brokenAssignment = assignments.any {
                it.memberId !in memberIds || it.projectId !in projectIds
            }
            val brokenContent = contentItems.any {
                it.projectId !in projectIds ||
                    (it.occasionId != null && it.occasionId !in occasionIds) ||
                    (it.campaignId != null && it.campaignId !in campaignIds)
            }
            val brokenStage = productionStages.any {
                it.contentItemId !in contentIds ||
                    (it.assignedMemberId != null && it.assignedMemberId !in memberIds)
            }
            val brokenCampaign = campaigns.any {
                it.occasionId != null && it.occasionId !in occasionIds
            }
            val brokenCampaignRef = campaignProjects.any {
                it.campaignId !in campaignIds || it.projectId !in projectIds
            }
            val brokenVisibility = projectOccasionLinks.any {
                it.projectId !in projectIds || it.occasionId !in occasionIds
            }

            if (brokenAssignment || brokenContent || brokenStage || brokenCampaign || brokenCampaignRef || brokenVisibility) {
                return@withContext BackupValidationResult.Invalid(BackupErrorCode.BROKEN_REFERENTIAL_INTEGRITY)
            }

            val exportedAt = root.optLong("exportedAtEpochMillis", System.currentTimeMillis())
            val exportedJalali = root.optString(
                "exportedAtJalali",
                JalaliDateUtil.formatJalali(exportedAt, false)
            )
            val summary = BackupPreviewSummary(
                schemaVersion = schemaVersion,
                exportedAtEpochMillis = exportedAt,
                exportedAtJalali = exportedJalali,
                memberCount = members.size,
                projectCount = projects.size,
                assignmentCount = assignments.size,
                occasionCount = occasions.size,
                activityLogCount = logs.size,
                contentItemCount = contentItems.size,
                productionStageCount = productionStages.size,
                campaignCount = campaigns.size
            )
            BackupValidationResult.Valid(
                ParsedBackupPayload(
                    summary = summary,
                    members = members,
                    projects = projects,
                    assignments = assignments,
                    occasions = occasions,
                    activityLogs = logs,
                    contentTypes = contentTypes,
                    stageTemplates = stageTemplates,
                    contentItems = contentItems,
                    productionStages = productionStages,
                    campaigns = campaigns,
                    campaignProjects = campaignProjects,
                    projectOccasionLinks = projectOccasionLinks
                )
            )
        } catch (e: Exception) {
            BackupValidationResult.Invalid(
                BackupErrorCode.INVALID_RECORD_DATA,
                e.message.orEmpty()
            )
        }
    }

    suspend fun restoreFromValidatedPayload(payload: ParsedBackupPayload) {
        database.withTransaction {
            database.futureModuleDao().deleteAllActivityLogs()
            database.campaignDao().deleteAllProjectOccasionLinks()
            database.campaignDao().deleteAllCampaignProjects()
            database.contentProductionDao().deleteAllStages()
            database.contentProductionDao().deleteAllContentItems()
            database.campaignDao().deleteAllCampaigns()
            database.projectAssignmentDao().deleteAll()
            database.projectDao().deleteAll()
            database.teamMemberDao().deleteAll()
            database.calendarOccasionDao().deleteAll()

            if (payload.contentTypes.isNotEmpty()) {
                database.contentProductionDao().deleteAllContentTypes()
                database.contentProductionDao().upsertAllContentTypes(payload.contentTypes)
            }
            if (payload.stageTemplates.isNotEmpty()) {
                database.contentProductionDao().deleteAllStageTemplates()
                database.contentProductionDao().upsertAllStageTemplates(payload.stageTemplates)
            }

            database.teamMemberDao().upsertAll(payload.members)
            database.projectDao().upsertAll(payload.projects)
            database.projectAssignmentDao().upsertAll(payload.assignments)
            database.calendarOccasionDao().upsertAll(payload.occasions)
            database.campaignDao().upsertAllCampaigns(payload.campaigns)
            database.campaignDao().upsertCampaignProjects(payload.campaignProjects)
            database.campaignDao().upsertAllProjectOccasionLinks(payload.projectOccasionLinks)
            database.contentProductionDao().upsertAllContentItems(payload.contentItems)
            database.contentProductionDao().upsertAllStages(payload.productionStages)
            database.futureModuleDao().upsertAllActivityLogs(payload.activityLogs)

            // Ensure default catalogs remain available when restoring a Phase 01 backup
            if (payload.contentTypes.isEmpty() || payload.stageTemplates.isEmpty()) {
                DatabaseMigrations.seedDefaultCatalogs(database.openHelper.writableDatabase)
            }
        }
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hash = digest.digest(input.toByteArray(Charsets.UTF_8))
        return hash.joinToString("") { "%02x".format(it) }
    }

    private fun memberToJson(m: TeamMemberEntity) = JSONObject().apply {
        put("id", m.id)
        put("fullName", m.fullName)
        put("avatarUri", m.avatarUri ?: JSONObject.NULL)
        put("email", m.email)
        put("phone", m.phone)
        put("contactInfo", m.contactInfo)
        put("internalNotes", m.internalNotes)
        put("status", m.status.name)
        put("createdAtEpochMillis", m.createdAtEpochMillis)
        put("createdAtJalali", m.createdAtJalali)
        put("updatedAtEpochMillis", m.updatedAtEpochMillis)
    }

    private fun projectToJson(p: ProjectEntity) = JSONObject().apply {
        put("id", p.id)
        put("name", p.name)
        put("clientName", p.clientName)
        put("description", p.description)
        put("status", p.status.name)
        put("startDateEpochMillis", p.startDateEpochMillis)
        put("startDateJalali", p.startDateJalali)
        put("endDateEpochMillis", p.endDateEpochMillis ?: JSONObject.NULL)
        put("endDateJalali", p.endDateJalali ?: JSONObject.NULL)
        put("internalNotes", p.internalNotes)
        put("monthlyTargets", JSONObject().apply {
            put("reelsTarget", p.monthlyTargets.reelsTarget)
            put("postsTarget", p.monthlyTargets.postsTarget)
            put("storiesTarget", p.monthlyTargets.storiesTarget)
            put("motionTarget", p.monthlyTargets.motionTarget)
            put("notes", p.monthlyTargets.notes)
        })
        put("createdAtEpochMillis", p.createdAtEpochMillis)
        put("updatedAtEpochMillis", p.updatedAtEpochMillis)
    }

    private fun assignmentToJson(a: ProjectMemberAssignmentEntity) = JSONObject().apply {
        put("id", a.id)
        put("projectId", a.projectId)
        put("memberId", a.memberId)
        put("role", a.role)
        put("responsibilities", a.responsibilities)
        put("assignmentDateEpochMillis", a.assignmentDateEpochMillis)
        put("assignmentDateJalali", a.assignmentDateJalali)
        put("status", a.status.name)
        put("internalNotes", a.internalNotes)
        put("updatedAtEpochMillis", a.updatedAtEpochMillis)
    }

    private fun occasionToJson(o: CalendarOccasionEntity) = JSONObject().apply {
        put("id", o.id)
        put("externalKey", o.externalKey ?: JSONObject.NULL)
        put("titleFa", o.titleFa)
        put("titleEn", o.titleEn)
        put("category", o.category.name)
        put("importance", o.importance.name)
        put("description", o.description)
        put("isHoliday", o.isHoliday)
        put("isLunar", o.isLunar)
        put("jalaliYear", o.jalaliYear)
        put("jalaliMonth", o.jalaliMonth)
        put("jalaliDay", o.jalaliDay)
        put("gregorianDateIso", o.gregorianDateIso)
        put("sourceType", o.sourceType.name)
        put("sourceName", o.sourceName)
        put("externalSourceId", o.externalSourceId ?: JSONObject.NULL)
        put("syncYear", o.syncYear ?: JSONObject.NULL)
        put("lastSyncedAtEpochMillis", o.lastSyncedAtEpochMillis ?: JSONObject.NULL)
        put("sourceUpdatedAtEpochMillis", o.sourceUpdatedAtEpochMillis ?: JSONObject.NULL)
        put("createdAtEpochMillis", o.createdAtEpochMillis)
        put("updatedAtEpochMillis", o.updatedAtEpochMillis)
        put("isVisible", o.isVisible)
        put("notes", o.notes)
    }

    private fun activityToJson(l: EmployeeActivityLogEntity) = JSONObject().apply {
        put("id", l.id)
        put("memberId", l.memberId)
        put("projectId", l.projectId ?: JSONObject.NULL)
        put("actionType", l.actionType)
        put("summary", l.summary)
        put("occurredAtEpochMillis", l.occurredAtEpochMillis)
        put("occurredAtJalali", l.occurredAtJalali)
    }

    private fun contentTypeToJson(t: CustomContentTypeEntity) = JSONObject().apply {
        put("id", t.id)
        put("nameFa", t.nameFa)
        put("nameEn", t.nameEn)
        put("isBuiltIn", t.isBuiltIn)
        put("isActive", t.isActive)
        put("createdAtEpochMillis", t.createdAtEpochMillis)
    }

    private fun stageTemplateToJson(s: StageTemplateEntity) = JSONObject().apply {
        put("id", s.id)
        put("nameFa", s.nameFa)
        put("nameEn", s.nameEn)
        put("sortOrder", s.sortOrder)
        put("isBuiltIn", s.isBuiltIn)
        put("isEnabledForFutureContent", s.isEnabledForFutureContent)
        put("defaultPlannedFeeIrr", s.defaultPlannedFeeIrr ?: JSONObject.NULL)
        put("updatedAtEpochMillis", s.updatedAtEpochMillis)
    }

    private fun contentItemToJson(c: ContentItemEntity) = JSONObject().apply {
        put("id", c.id)
        put("projectId", c.projectId)
        put("title", c.title)
        put("contentType", c.contentType)
        put("contentTypeId", c.contentTypeId ?: JSONObject.NULL)
        put("description", c.description)
        put("occasionId", c.occasionId ?: JSONObject.NULL)
        put("campaignId", c.campaignId ?: JSONObject.NULL)
        put("currentStage", c.currentStage)
        put("status", c.status.name)
        put("plannedDateEpochMillis", c.plannedDateEpochMillis ?: JSONObject.NULL)
        put("plannedDateJalali", c.plannedDateJalali ?: JSONObject.NULL)
        put("actualCompletionEpochMillis", c.actualCompletionEpochMillis ?: JSONObject.NULL)
        put("actualCompletionJalali", c.actualCompletionJalali ?: JSONObject.NULL)
        put("plannedProductionEpochMillis", c.plannedProductionEpochMillis ?: JSONObject.NULL)
        put("plannedProductionJalali", c.plannedProductionJalali ?: JSONObject.NULL)
        put("plannedDeliveryEpochMillis", c.plannedDeliveryEpochMillis ?: JSONObject.NULL)
        put("plannedDeliveryJalali", c.plannedDeliveryJalali ?: JSONObject.NULL)
        put("plannedPublicationEpochMillis", c.plannedPublicationEpochMillis ?: JSONObject.NULL)
        put("plannedPublicationJalali", c.plannedPublicationJalali ?: JSONObject.NULL)
        put("actualProductionEpochMillis", c.actualProductionEpochMillis ?: JSONObject.NULL)
        put("actualProductionJalali", c.actualProductionJalali ?: JSONObject.NULL)
        put("actualDeliveryEpochMillis", c.actualDeliveryEpochMillis ?: JSONObject.NULL)
        put("actualDeliveryJalali", c.actualDeliveryJalali ?: JSONObject.NULL)
        put("actualPublicationEpochMillis", c.actualPublicationEpochMillis ?: JSONObject.NULL)
        put("actualPublicationJalali", c.actualPublicationJalali ?: JSONObject.NULL)
        put("internalNotes", c.internalNotes)
        put("createdAtEpochMillis", c.createdAtEpochMillis)
        put("updatedAtEpochMillis", c.updatedAtEpochMillis)
    }

    private fun productionStageToJson(s: ProductionStageRecordEntity) = JSONObject().apply {
        put("id", s.id)
        put("contentItemId", s.contentItemId)
        put("stageTemplateId", s.stageTemplateId ?: JSONObject.NULL)
        put("stageName", s.stageName)
        put("assignedMemberId", s.assignedMemberId ?: JSONObject.NULL)
        put("sequenceOrder", s.sequenceOrder)
        put("status", s.status.name)
        put("plannedStartDateEpochMillis", s.plannedStartDateEpochMillis ?: JSONObject.NULL)
        put("plannedStartDateJalali", s.plannedStartDateJalali ?: JSONObject.NULL)
        put("plannedDateEpochMillis", s.plannedDateEpochMillis ?: JSONObject.NULL)
        put("plannedDateJalali", s.plannedDateJalali ?: JSONObject.NULL)
        put("actualCompletionEpochMillis", s.actualCompletionEpochMillis ?: JSONObject.NULL)
        put("actualCompletionJalali", s.actualCompletionJalali ?: JSONObject.NULL)
        put("notes", s.notes)
        put("plannedFeeIrr", s.plannedFeeIrr ?: JSONObject.NULL)
        put("activityQuantity", s.activityQuantity)
        put("isExtraActivity", s.isExtraActivity)
        put("preparedForApproval", s.preparedForApproval)
        put("updatedAtEpochMillis", s.updatedAtEpochMillis)
    }

    private fun campaignToJson(c: CampaignEntity) = JSONObject().apply {
        put("id", c.id)
        put("occasionId", c.occasionId ?: JSONObject.NULL)
        put("title", c.title)
        put("description", c.description)
        put("targetDateEpochMillis", c.targetDateEpochMillis)
        put("targetDateJalali", c.targetDateJalali)
        put("status", c.status.name)
        put("notes", c.notes)
        put("createdAtEpochMillis", c.createdAtEpochMillis)
        put("updatedAtEpochMillis", c.updatedAtEpochMillis)
    }

    private fun campaignProjectToJson(r: CampaignProjectCrossRefEntity) = JSONObject().apply {
        put("campaignId", r.campaignId)
        put("projectId", r.projectId)
    }

    private fun projectOccasionLinkToJson(l: ProjectOccasionVisibilityEntity) = JSONObject().apply {
        put("id", l.id)
        put("projectId", l.projectId)
        put("occasionId", l.occasionId)
        put("isAssociated", l.isAssociated)
        put("isVisibleInProject", l.isVisibleInProject)
        put("updatedAtEpochMillis", l.updatedAtEpochMillis)
    }

    private fun parseMembers(arr: JSONArray): List<TeamMemberEntity> {
        val list = ArrayList<TeamMemberEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val id = o.getString("id")
            val fullName = o.getString("fullName")
            require(id.isNotBlank() && fullName.isNotBlank())
            list.add(
                TeamMemberEntity(
                    id = id,
                    fullName = fullName,
                    avatarUri = o.optNullableString("avatarUri"),
                    email = o.optString("email", ""),
                    phone = o.optString("phone", ""),
                    contactInfo = o.optString("contactInfo", ""),
                    internalNotes = o.optString("internalNotes", ""),
                    status = MemberStatus.valueOf(o.getString("status")),
                    createdAtEpochMillis = o.getLong("createdAtEpochMillis"),
                    createdAtJalali = o.getString("createdAtJalali"),
                    updatedAtEpochMillis = o.optLong("updatedAtEpochMillis", o.getLong("createdAtEpochMillis"))
                )
            )
        }
        return list
    }

    private fun parseProjects(arr: JSONArray): List<ProjectEntity> {
        val list = ArrayList<ProjectEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val id = o.getString("id")
            val name = o.getString("name")
            val clientName = o.getString("clientName")
            require(id.isNotBlank() && name.isNotBlank() && clientName.isNotBlank())
            val targetsObj = o.optJSONObject("monthlyTargets")
            val targets = if (targetsObj != null) {
                MonthlyContentTarget(
                    reelsTarget = targetsObj.optInt("reelsTarget", 0),
                    postsTarget = targetsObj.optInt("postsTarget", 0),
                    storiesTarget = targetsObj.optInt("storiesTarget", 0),
                    motionTarget = targetsObj.optInt("motionTarget", 0),
                    notes = targetsObj.optString("notes", "")
                )
            } else MonthlyContentTarget()

            list.add(
                ProjectEntity(
                    id = id,
                    name = name,
                    clientName = clientName,
                    description = o.optString("description", ""),
                    status = ProjectStatus.valueOf(o.getString("status")),
                    startDateEpochMillis = o.getLong("startDateEpochMillis"),
                    startDateJalali = o.getString("startDateJalali"),
                    endDateEpochMillis = if (o.isNull("endDateEpochMillis")) null else o.getLong("endDateEpochMillis"),
                    endDateJalali = o.optNullableString("endDateJalali"),
                    internalNotes = o.optString("internalNotes", ""),
                    monthlyTargets = targets,
                    createdAtEpochMillis = o.getLong("createdAtEpochMillis"),
                    updatedAtEpochMillis = o.optLong("updatedAtEpochMillis", o.getLong("createdAtEpochMillis"))
                )
            )
        }
        return list
    }

    private fun parseAssignments(arr: JSONArray): List<ProjectMemberAssignmentEntity> {
        val list = ArrayList<ProjectMemberAssignmentEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                ProjectMemberAssignmentEntity(
                    id = o.getString("id"),
                    projectId = o.getString("projectId"),
                    memberId = o.getString("memberId"),
                    role = o.getString("role"),
                    responsibilities = o.optString("responsibilities", ""),
                    assignmentDateEpochMillis = o.getLong("assignmentDateEpochMillis"),
                    assignmentDateJalali = o.getString("assignmentDateJalali"),
                    status = AssignmentStatus.valueOf(o.getString("status")),
                    internalNotes = o.optString("internalNotes", ""),
                    updatedAtEpochMillis = o.optLong("updatedAtEpochMillis", o.getLong("assignmentDateEpochMillis"))
                )
            )
        }
        return list
    }

    private fun parseOccasions(arr: JSONArray): List<CalendarOccasionEntity> {
        val list = ArrayList<CalendarOccasionEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                CalendarOccasionEntity(
                    id = o.getString("id"),
                    externalKey = o.optNullableString("externalKey"),
                    titleFa = o.getString("titleFa"),
                    titleEn = o.getString("titleEn"),
                    category = OccasionCategory.valueOf(o.getString("category")),
                    importance = o.optString("importance", "").takeIf { it.isNotBlank() }
                        ?.let { OccasionImportance.valueOf(it) } ?: OccasionImportance.NORMAL,
                    description = o.optString("description", ""),
                    isHoliday = o.optBoolean("isHoliday", false),
                    isLunar = o.optBoolean("isLunar", false),
                    jalaliYear = o.getInt("jalaliYear"),
                    jalaliMonth = o.getInt("jalaliMonth"),
                    jalaliDay = o.getInt("jalaliDay"),
                    gregorianDateIso = o.getString("gregorianDateIso"),
                    sourceType = DataSourceType.valueOf(o.getString("sourceType")),
                    sourceName = o.optString("sourceName", ""),
                    externalSourceId = o.optNullableString("externalSourceId"),
                    syncYear = if (o.isNull("syncYear")) null else o.getInt("syncYear"),
                    lastSyncedAtEpochMillis = if (o.isNull("lastSyncedAtEpochMillis")) null else o.getLong("lastSyncedAtEpochMillis"),
                    sourceUpdatedAtEpochMillis = if (o.isNull("sourceUpdatedAtEpochMillis")) null else o.getLong("sourceUpdatedAtEpochMillis"),
                    createdAtEpochMillis = o.optLong("createdAtEpochMillis", 0L),
                    updatedAtEpochMillis = o.optLong("updatedAtEpochMillis", 0L),
                    isVisible = o.optBoolean("isVisible", true),
                    notes = o.optString("notes", "")
                )
            )
        }
        return list
    }

    private fun parseActivityLogs(arr: JSONArray): List<EmployeeActivityLogEntity> {
        val list = ArrayList<EmployeeActivityLogEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                EmployeeActivityLogEntity(
                    id = o.getString("id"),
                    memberId = o.getString("memberId"),
                    projectId = o.optNullableString("projectId"),
                    actionType = o.getString("actionType"),
                    summary = o.optString("summary", ""),
                    occurredAtEpochMillis = o.getLong("occurredAtEpochMillis"),
                    occurredAtJalali = o.getString("occurredAtJalali")
                )
            )
        }
        return list
    }

    private fun parseContentTypes(arr: JSONArray): List<CustomContentTypeEntity> {
        val list = ArrayList<CustomContentTypeEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                CustomContentTypeEntity(
                    id = o.getString("id"),
                    nameFa = o.getString("nameFa"),
                    nameEn = o.getString("nameEn"),
                    isBuiltIn = o.optBoolean("isBuiltIn", false),
                    isActive = o.optBoolean("isActive", true),
                    createdAtEpochMillis = o.optLong("createdAtEpochMillis", 0L)
                )
            )
        }
        return list
    }

    private fun parseStageTemplates(arr: JSONArray): List<StageTemplateEntity> {
        val list = ArrayList<StageTemplateEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                StageTemplateEntity(
                    id = o.getString("id"),
                    nameFa = o.getString("nameFa"),
                    nameEn = o.getString("nameEn"),
                    sortOrder = o.getInt("sortOrder"),
                    isBuiltIn = o.optBoolean("isBuiltIn", false),
                    isEnabledForFutureContent = o.optBoolean("isEnabledForFutureContent", true),
                    defaultPlannedFeeIrr = if (o.isNull("defaultPlannedFeeIrr")) null else o.getLong("defaultPlannedFeeIrr"),
                    updatedAtEpochMillis = o.optLong("updatedAtEpochMillis", 0L)
                )
            )
        }
        return list
    }

    private fun parseContentItems(arr: JSONArray): List<ContentItemEntity> {
        val list = ArrayList<ContentItemEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                ContentItemEntity(
                    id = o.getString("id"),
                    projectId = o.getString("projectId"),
                    title = o.getString("title"),
                    contentType = o.getString("contentType"),
                    contentTypeId = o.optNullableString("contentTypeId"),
                    description = o.optString("description", ""),
                    occasionId = o.optNullableString("occasionId"),
                    campaignId = o.optNullableString("campaignId"),
                    currentStage = o.optString("currentStage", ""),
                    status = ContentStatus.valueOf(o.getString("status")),
                    plannedDateEpochMillis = o.optNullableLong("plannedDateEpochMillis"),
                    plannedDateJalali = o.optNullableString("plannedDateJalali"),
                    actualCompletionEpochMillis = o.optNullableLong("actualCompletionEpochMillis"),
                    actualCompletionJalali = o.optNullableString("actualCompletionJalali"),
                    plannedProductionEpochMillis = o.optNullableLong("plannedProductionEpochMillis"),
                    plannedProductionJalali = o.optNullableString("plannedProductionJalali"),
                    plannedDeliveryEpochMillis = o.optNullableLong("plannedDeliveryEpochMillis"),
                    plannedDeliveryJalali = o.optNullableString("plannedDeliveryJalali"),
                    plannedPublicationEpochMillis = o.optNullableLong("plannedPublicationEpochMillis"),
                    plannedPublicationJalali = o.optNullableString("plannedPublicationJalali"),
                    actualProductionEpochMillis = o.optNullableLong("actualProductionEpochMillis"),
                    actualProductionJalali = o.optNullableString("actualProductionJalali"),
                    actualDeliveryEpochMillis = o.optNullableLong("actualDeliveryEpochMillis"),
                    actualDeliveryJalali = o.optNullableString("actualDeliveryJalali"),
                    actualPublicationEpochMillis = o.optNullableLong("actualPublicationEpochMillis"),
                    actualPublicationJalali = o.optNullableString("actualPublicationJalali"),
                    internalNotes = o.optString("internalNotes", ""),
                    createdAtEpochMillis = o.getLong("createdAtEpochMillis"),
                    updatedAtEpochMillis = o.optLong("updatedAtEpochMillis", o.getLong("createdAtEpochMillis"))
                )
            )
        }
        return list
    }

    private fun parseProductionStages(arr: JSONArray): List<ProductionStageRecordEntity> {
        val list = ArrayList<ProductionStageRecordEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                ProductionStageRecordEntity(
                    id = o.getString("id"),
                    contentItemId = o.getString("contentItemId"),
                    stageTemplateId = o.optNullableString("stageTemplateId"),
                    stageName = o.getString("stageName"),
                    assignedMemberId = o.optNullableString("assignedMemberId"),
                    sequenceOrder = o.getInt("sequenceOrder"),
                    status = ProductionStageStatus.valueOf(o.getString("status")),
                    plannedStartDateEpochMillis = o.optNullableLong("plannedStartDateEpochMillis"),
                    plannedStartDateJalali = o.optNullableString("plannedStartDateJalali"),
                    plannedDateEpochMillis = o.optNullableLong("plannedDateEpochMillis"),
                    plannedDateJalali = o.optNullableString("plannedDateJalali"),
                    actualCompletionEpochMillis = o.optNullableLong("actualCompletionEpochMillis"),
                    actualCompletionJalali = o.optNullableString("actualCompletionJalali"),
                    notes = o.optString("notes", ""),
                    plannedFeeIrr = o.optNullableLong("plannedFeeIrr"),
                    activityQuantity = o.optDouble("activityQuantity", 1.0),
                    isExtraActivity = o.optBoolean("isExtraActivity", false),
                    preparedForApproval = o.optBoolean("preparedForApproval", false),
                    updatedAtEpochMillis = o.optLong("updatedAtEpochMillis", 0L)
                )
            )
        }
        return list
    }

    private fun parseCampaigns(arr: JSONArray): List<CampaignEntity> {
        val list = ArrayList<CampaignEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                CampaignEntity(
                    id = o.getString("id"),
                    occasionId = o.optNullableString("occasionId"),
                    title = o.getString("title"),
                    description = o.optString("description", ""),
                    targetDateEpochMillis = o.getLong("targetDateEpochMillis"),
                    targetDateJalali = o.getString("targetDateJalali"),
                    status = CampaignStatus.valueOf(o.getString("status")),
                    notes = o.optString("notes", ""),
                    createdAtEpochMillis = o.getLong("createdAtEpochMillis"),
                    updatedAtEpochMillis = o.optLong("updatedAtEpochMillis")
                )
            )
        }
        return list
    }

    private fun parseCampaignProjects(arr: JSONArray): List<CampaignProjectCrossRefEntity> {
        val list = ArrayList<CampaignProjectCrossRefEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                CampaignProjectCrossRefEntity(
                    campaignId = o.getString("campaignId"),
                    projectId = o.getString("projectId")
                )
            )
        }
        return list
    }

    private fun parseProjectOccasionLinks(arr: JSONArray): List<ProjectOccasionVisibilityEntity> {
        val list = ArrayList<ProjectOccasionVisibilityEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                ProjectOccasionVisibilityEntity(
                    id = o.getString("id"),
                    projectId = o.getString("projectId"),
                    occasionId = o.getString("occasionId"),
                    isAssociated = o.optBoolean("isAssociated", true),
                    isVisibleInProject = o.optBoolean("isVisibleInProject", true),
                    updatedAtEpochMillis = o.optLong("updatedAtEpochMillis", 0L)
                )
            )
        }
        return list
    }

    private fun JSONObject.optNullableString(key: String): String? {
        return if (isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }
    }

    private fun JSONObject.optNullableLong(key: String): Long? {
        return if (!has(key) || isNull(key)) null else optLong(key)
    }
}
