package com.example.core.di

import android.content.Context
import com.example.data.local.ArmanDatabase
import com.example.data.repository.CalendarOccasionRepository
import com.example.data.repository.CampaignRepository
import com.example.data.repository.ContentProductionRepository
import com.example.data.repository.DashboardRepository
import com.example.data.repository.ProjectRepository
import com.example.data.repository.SettingsRepository
import com.example.data.repository.TeamRepository
import com.example.service.backup.LocalBackupService
import com.example.service.calendar.CalendarOccasionSyncService
import com.example.service.calendar.OccasionSyncCoordinator

class AppContainer(context: Context) {
    val database: ArmanDatabase = ArmanDatabase.getInstance(context)

    val teamRepository = TeamRepository(
        teamMemberDao = database.teamMemberDao(),
        assignmentDao = database.projectAssignmentDao(),
        projectDao = database.projectDao(),
        futureModuleDao = database.futureModuleDao()
    )

    val projectRepository = ProjectRepository(
        projectDao = database.projectDao(),
        assignmentDao = database.projectAssignmentDao(),
        teamMemberDao = database.teamMemberDao(),
        futureModuleDao = database.futureModuleDao()
    )

    val calendarOccasionRepository = CalendarOccasionRepository(
        occasionDao = database.calendarOccasionDao(),
        database = database
    )

    val contentProductionRepository = ContentProductionRepository(
        contentDao = database.contentProductionDao(),
        projectDao = database.projectDao(),
        teamMemberDao = database.teamMemberDao(),
        occasionDao = database.calendarOccasionDao(),
        campaignDao = database.campaignDao(),
        futureModuleDao = database.futureModuleDao()
    )

    val campaignRepository = CampaignRepository(
        database = database,
        campaignDao = database.campaignDao(),
        occasionDao = database.calendarOccasionDao(),
        projectDao = database.projectDao(),
        contentRepository = contentProductionRepository
    )

    val dashboardRepository = DashboardRepository(
        projectDao = database.projectDao(),
        teamMemberDao = database.teamMemberDao(),
        assignmentDao = database.projectAssignmentDao(),
        calendarOccasionDao = database.calendarOccasionDao(),
        futureModuleDao = database.futureModuleDao(),
        contentProductionDao = database.contentProductionDao(),
        campaignDao = database.campaignDao()
    )

    val settingsRepository = SettingsRepository(context)
    val localBackupService = LocalBackupService(database)
    val calendarSyncService: CalendarOccasionSyncService = OccasionSyncCoordinator(
        context = context,
        occasionRepository = calendarOccasionRepository,
        settingsRepository = settingsRepository,
        providers = OccasionSyncCoordinator.buildDefaultProviders(settingsRepository)
    )
}
