package com.example.data.model

import com.example.data.local.entity.CalendarOccasionEntity
import com.example.data.local.entity.CampaignEntity
import com.example.data.local.entity.ContentItemEntity
import com.example.data.local.entity.EmployeeActivityLogEntity
import com.example.data.local.entity.ProductionStageRecordEntity
import com.example.data.local.entity.ProjectEntity
import com.example.data.local.entity.ProjectMemberAssignmentEntity
import com.example.data.local.entity.TeamMemberEntity

data class ProjectAssignmentWithMember(
    val assignment: ProjectMemberAssignmentEntity,
    val member: TeamMemberEntity
)

data class MemberAssignmentWithProject(
    val assignment: ProjectMemberAssignmentEntity,
    val project: ProjectEntity
)

data class ProjectWithAssignments(
    val project: ProjectEntity,
    val assignments: List<ProjectAssignmentWithMember>
) {
    val activeMemberCount: Int
        get() = assignments.count { it.assignment.status == AssignmentStatus.ACTIVE }
}

data class MemberWithAssignments(
    val member: TeamMemberEntity,
    val assignments: List<MemberAssignmentWithProject>,
    val activityLogs: List<EmployeeActivityLogEntity> = emptyList()
) {
    val activeProjectCount: Int
        get() = assignments.count { it.assignment.status == AssignmentStatus.ACTIVE }
}

data class ProjectTeamDistributionItem(
    val projectId: String,
    val projectName: String,
    val clientName: String,
    val status: ProjectStatus,
    val activeMemberCount: Int,
    val totalAssignedCount: Int,
    val rolesSummary: List<String>
)

data class StageWithAssignee(
    val stage: ProductionStageRecordEntity,
    val assignee: TeamMemberEntity?
)

data class ContentItemWithDetails(
    val item: ContentItemEntity,
    val project: ProjectEntity,
    val stages: List<StageWithAssignee>,
    val occasion: CalendarOccasionEntity? = null,
    val campaign: CampaignEntity? = null
) {
    val activeResponsibleMembers: List<TeamMemberEntity>
        get() = stages.mapNotNull { it.assignee }.distinctBy { it.id }

    val completedStageCount: Int
        get() = stages.count {
            it.stage.status == ProductionStageStatus.COMPLETED ||
                it.stage.status == ProductionStageStatus.APPROVED
        }
}

data class CampaignWithDetails(
    val campaign: CampaignEntity,
    val occasion: CalendarOccasionEntity?,
    val projects: List<ProjectEntity>,
    val contentItems: List<ContentItemWithDetails>
)

data class CalendarEventItem(
    val id: String,
    val kind: CalendarEventKind,
    val title: String,
    val subtitle: String,
    val jalaliDate: String,
    val jalaliYear: Int,
    val jalaliMonth: Int,
    val jalaliDay: Int,
    val projectId: String? = null,
    val projectName: String? = null,
    val memberId: String? = null,
    val memberName: String? = null,
    val contentId: String? = null,
    val stageId: String? = null,
    val occasionId: String? = null,
    val campaignId: String? = null,
    val contentType: String? = null,
    val stageName: String? = null,
    val contentStatus: ContentStatus? = null,
    val stageStatus: ProductionStageStatus? = null,
    val occasionCategory: OccasionCategory? = null,
    val occasionImportance: OccasionImportance? = null,
    val plannedDateJalali: String? = null,
    val deadlineJalali: String? = null,
    val actualDateJalali: String? = null,
    val isHoliday: Boolean = false,
    val isDelayed: Boolean = false
)

data class DashboardSummary(
    val activeProjectCount: Int = 0,
    val pausedProjectCount: Int = 0,
    val completedProjectCount: Int = 0,
    val archivedProjectCount: Int = 0,
    val activeMemberCount: Int = 0,
    val inactiveMemberCount: Int = 0,
    val recentProjects: List<ProjectWithAssignments> = emptyList(),
    val recentMembers: List<TeamMemberEntity> = emptyList(),
    val teamDistribution: List<ProjectTeamDistributionItem> = emptyList(),
    val totalContentItemsCount: Int = 0,
    val activeCampaignsCount: Int = 0,
    // Prepared real DB slots for Phase 03/04 modules (zero fabricated stats)
    val todayTasksCount: Int? = null,
    val tomorrowTasksCount: Int? = null,
    val overdueTasksCount: Int? = null,
    val upcomingOccasionsCount: Int = 0,
    val pendingApprovalsCount: Int? = null,
    val financialRecordsCount: Int = 0,
    val recentOccasions: List<CalendarOccasionEntity> = emptyList()
)
