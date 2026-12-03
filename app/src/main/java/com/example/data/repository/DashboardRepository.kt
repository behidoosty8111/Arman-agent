package com.example.data.repository

import com.example.data.local.dao.CalendarOccasionDao
import com.example.data.local.dao.CampaignDao
import com.example.data.local.dao.ContentProductionDao
import com.example.data.local.dao.FutureModuleDao
import com.example.data.local.dao.ProjectAssignmentDao
import com.example.data.local.dao.ProjectDao
import com.example.data.local.dao.TeamMemberDao
import com.example.data.model.AssignmentStatus
import com.example.data.model.CampaignStatus
import com.example.data.model.DashboardSummary
import com.example.data.model.MemberStatus
import com.example.data.model.ProjectAssignmentWithMember
import com.example.data.model.ProjectStatus
import com.example.data.model.ProjectTeamDistributionItem
import com.example.data.model.ProjectWithAssignments
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class DashboardRepository(
    private val projectDao: ProjectDao,
    private val teamMemberDao: TeamMemberDao,
    private val assignmentDao: ProjectAssignmentDao,
    private val calendarOccasionDao: CalendarOccasionDao,
    private val futureModuleDao: FutureModuleDao,
    private val contentProductionDao: ContentProductionDao? = null,
    private val campaignDao: CampaignDao? = null
) {
    fun observeDashboardSummary(): Flow<DashboardSummary> {
        val coreFlow = combine(
            projectDao.observeAllProjects(),
            teamMemberDao.observeAllMembers(),
            assignmentDao.observeAllAssignments(),
            calendarOccasionDao.observeAllOccasions(),
            futureModuleDao.observeFinancialRecordCount()
        ) { projects, members, assignments, occasions, financialCount ->
            val memberMap = members.associateBy { it.id }
            val assignmentsByProject = assignments.groupBy { it.projectId }

            val recentProjects = projects.take(5).map { project ->
                val projectAssignments = assignmentsByProject[project.id].orEmpty().mapNotNull { assignment ->
                    val member = memberMap[assignment.memberId] ?: return@mapNotNull null
                    ProjectAssignmentWithMember(assignment = assignment, member = member)
                }
                ProjectWithAssignments(project = project, assignments = projectAssignments)
            }

            val distribution = projects
                .filter { it.status != ProjectStatus.ARCHIVED }
                .map { project ->
                    val projAssignments = assignmentsByProject[project.id].orEmpty()
                    val activeAssignments = projAssignments.filter { it.status == AssignmentStatus.ACTIVE }
                    ProjectTeamDistributionItem(
                        projectId = project.id,
                        projectName = project.name,
                        clientName = project.clientName,
                        status = project.status,
                        activeMemberCount = activeAssignments.size,
                        totalAssignedCount = projAssignments.size,
                        rolesSummary = activeAssignments.map { it.role }.distinct()
                    )
                }

            DashboardSummary(
                activeProjectCount = projects.count { it.status == ProjectStatus.ACTIVE },
                pausedProjectCount = projects.count { it.status == ProjectStatus.PAUSED },
                completedProjectCount = projects.count { it.status == ProjectStatus.COMPLETED },
                archivedProjectCount = projects.count { it.status == ProjectStatus.ARCHIVED },
                activeMemberCount = members.count { it.status == MemberStatus.ACTIVE },
                inactiveMemberCount = members.count { it.status == MemberStatus.INACTIVE },
                recentProjects = recentProjects,
                recentMembers = members.take(5),
                teamDistribution = distribution,
                todayTasksCount = null,
                tomorrowTasksCount = null,
                overdueTasksCount = null,
                upcomingOccasionsCount = occasions.count { it.isVisible },
                pendingApprovalsCount = null,
                financialRecordsCount = financialCount,
                recentOccasions = occasions.filter { it.isVisible }.take(5)
            )
        }

        val cDao = contentProductionDao ?: return coreFlow
        val campDao = campaignDao ?: return coreFlow

        return combine(
            coreFlow,
            cDao.observeAllContentItems(),
            campDao.observeAllCampaigns()
        ) { summary, contentItems, campaigns ->
            summary.copy(
                totalContentItemsCount = contentItems.size,
                activeCampaignsCount = campaigns.count {
                    it.status == CampaignStatus.ACTIVE || it.status == CampaignStatus.PLANNED
                }
            )
        }
    }
}
