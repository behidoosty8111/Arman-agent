package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.localization.LocalAppStrings
import com.example.data.model.DashboardSummary
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.OfflineBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.components.memberStatusColor
import com.example.ui.components.projectStatusColor
import com.example.ui.viewmodel.DashboardUiState

@Composable
fun DashboardScreen(
    state: DashboardUiState,
    onCreateProjectClick: () -> Unit,
    onCreateMemberClick: () -> Unit,
    onCreateContentClick: () -> Unit = {},
    onOpenCalendarClick: () -> Unit = {},
    onBackupClick: () -> Unit,
    onOpenProjectDetail: (String) -> Unit,
    onOpenMemberDetail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    when (state) {
        DashboardUiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = strings.loadingText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        is DashboardUiState.Ready -> {
            val summary = state.summary
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .testTag("dashboard_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item {
                    Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth()) {
                        HeroAgencyCard(
                            title = strings.dashboardHeaderTitle,
                            subtitle = strings.dashboardHeaderSubtitle
                        )
                    }
                }

                // Core KPIs from real local database
                item {
                    Column(
                        modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricTile(
                                title = strings.metricActiveProjects,
                                value = strings.formatInt(summary.activeProjectCount),
                                icon = Icons.Outlined.FolderOpen,
                                accent = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("metric_active_projects")
                            )
                            MetricTile(
                                title = strings.metricActiveMembers,
                                value = strings.formatInt(summary.activeMemberCount),
                                icon = Icons.Outlined.Group,
                                accent = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("metric_active_members")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricTile(
                                title = strings.metricPausedProjects,
                                value = strings.formatInt(summary.pausedProjectCount),
                                icon = Icons.Outlined.PauseCircle,
                                accent = Color(0xFFFBBF24),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("metric_paused_projects")
                            )
                            MetricTile(
                                title = strings.metricArchivedOrCompleted,
                                value = strings.formatInt(summary.completedProjectCount + summary.archivedProjectCount),
                                icon = Icons.Outlined.CheckCircle,
                                accent = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("metric_archived_completed")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricTile(
                                title = strings.metricContentItems,
                                value = strings.formatInt(summary.totalContentItemsCount),
                                icon = Icons.Outlined.MovieCreation,
                                accent = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("metric_content_items")
                            )
                            MetricTile(
                                title = strings.metricActiveCampaigns,
                                value = strings.formatInt(summary.activeCampaignsCount),
                                icon = Icons.Outlined.Campaign,
                                accent = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("metric_active_campaigns")
                            )
                        }
                    }
                }

                // Quick Actions
                item {
                    Column(
                        modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeader(title = strings.quickActionsTitle)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickActionTile(
                                label = strings.quickActionNewProject,
                                icon = Icons.Outlined.Add,
                                onClick = onCreateProjectClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_new_project")
                            )
                            QuickActionTile(
                                label = strings.quickActionNewContent,
                                icon = Icons.Outlined.MovieCreation,
                                onClick = onCreateContentClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_new_content")
                            )
                            QuickActionTile(
                                label = strings.quickActionCalendar,
                                icon = Icons.Outlined.CalendarMonth,
                                onClick = onOpenCalendarClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_open_calendar")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickActionTile(
                                label = strings.quickActionNewMember,
                                icon = Icons.Outlined.PersonAdd,
                                onClick = onCreateMemberClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_new_member")
                            )
                            QuickActionTile(
                                label = strings.quickActionBackup,
                                icon = Icons.Outlined.Backup,
                                onClick = onBackupClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_backup")
                            )
                        }
                    }
                }

                // Project Overview & Team Distribution
                item {
                    Column(
                        modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeader(title = strings.sectionTeamDistribution)
                        if (summary.teamDistribution.isEmpty()) {
                            EmptyStateCard(
                                icon = Icons.Outlined.FolderOpen,
                                title = strings.emptyProjectsDashboard,
                                subtitle = strings.emptyProjectsSubtitle
                            )
                        } else {
                            StudioCard {
                                val maxAssigned = summary.teamDistribution.maxOf { it.activeMemberCount }.coerceAtLeast(1)
                                summary.teamDistribution.forEachIndexed { idx, dist ->
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = dist.projectName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = dist.clientName,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            StatusPill(
                                                label = strings.assignedCountFormat.format(
                                                    strings.formatInt(dist.activeMemberCount)
                                                ),
                                                accentColor = projectStatusColor(dist.status)
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { dist.activeMemberCount.toFloat() / maxAssigned.toFloat() },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp),
                                            color = projectStatusColor(dist.status),
                                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                        )
                                        if (dist.rolesSummary.isNotEmpty()) {
                                            Text(
                                                text = dist.rolesSummary.joinToString(" • "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (idx < summary.teamDistribution.lastIndex) {
                                        Spacer(modifier = Modifier.height(14.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Recent Projects
                item {
                    SectionHeader(
                        title = strings.sectionRecentProjects,
                        modifier = Modifier.widthIn(max = 920.dp)
                    )
                }
                if (summary.recentProjects.isEmpty()) {
                    item {
                        Box(modifier = Modifier.widthIn(max = 920.dp)) {
                            StudioCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                                Text(
                                    text = strings.emptyProjectsDashboard,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(summary.recentProjects, key = { "dash_proj_${it.project.id}" }) { item ->
                        Box(modifier = Modifier.widthIn(max = 920.dp)) {
                            StudioCard(onClick = { onOpenProjectDetail(item.project.id) }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.project.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${item.project.clientName} • ${strings.formatDigits(item.project.startDateJalali)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill(
                                        label = strings.projectStatusLabel(item.project.status),
                                        accentColor = projectStatusColor(item.project.status)
                                    )
                                }
                            }
                        }
                    }
                }

                // Recent Members
                item {
                    SectionHeader(
                        title = strings.sectionRecentMembers,
                        modifier = Modifier.widthIn(max = 920.dp)
                    )
                }
                if (summary.recentMembers.isEmpty()) {
                    item {
                        Box(modifier = Modifier.widthIn(max = 920.dp)) {
                            StudioCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                                Text(
                                    text = strings.emptyMembersDashboard,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(summary.recentMembers, key = { "dash_mem_${it.id}" }) { member ->
                        Box(modifier = Modifier.widthIn(max = 920.dp)) {
                            StudioCard(onClick = { onOpenMemberDetail(member.id) }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    MemberAvatar(
                                        fullName = member.fullName,
                                        avatarUri = member.avatarUri,
                                        isActive = member.status == com.example.data.model.MemberStatus.ACTIVE
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = member.fullName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = member.phone.ifBlank { member.email }.ifBlank {
                                                strings.formatDigits(member.createdAtJalali)
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill(
                                        label = strings.memberStatusLabel(member.status),
                                        accentColor = memberStatusColor(member.status)
                                    )
                                }
                            }
                        }
                    }
                }

                // Prepared Future Architecture Slots (real DB status, zero fabricated metrics)
                item {
                    Column(
                        modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeader(
                            title = strings.sectionPreparedFuturePipeline,
                            trailingText = strings.futureModuleBadge
                        )
                        PreparedFutureSlotsGrid(summary = summary)
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroAgencyCard(title: String, subtitle: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_agency_banner_1796323382289),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.background.copy(alpha = 0.50f),
                                MaterialTheme.colorScheme.background.copy(alpha = 0.92f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OfflineBadge()
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = LocalAppStrings.current.phaseBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    StudioCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    StudioCard(
        modifier = modifier.minimumInteractiveComponentSize(),
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PreparedFutureSlotsGrid(summary: DashboardSummary) {
    val strings = LocalAppStrings.current
    val slots = listOf(
        Triple(strings.futureSlotTodayTasks, summary.todayTasksCount?.let { strings.formatInt(it) } ?: strings.futureSlotNotEnabledYet, Icons.Outlined.TaskAlt),
        Triple(strings.futureSlotTomorrowTasks, summary.tomorrowTasksCount?.let { strings.formatInt(it) } ?: strings.futureSlotNotEnabledYet, Icons.Outlined.Schedule),
        Triple(strings.futureSlotOverdueTasks, summary.overdueTasksCount?.let { strings.formatInt(it) } ?: strings.futureSlotNotEnabledYet, Icons.Outlined.WarningAmber),
        Triple(strings.futureSlotUpcomingOccasions, strings.formatInt(summary.upcomingOccasionsCount), Icons.Outlined.CalendarMonth),
        Triple(strings.futureSlotPendingApprovals, summary.pendingApprovalsCount?.let { strings.formatInt(it) } ?: strings.futureSlotNotEnabledYet, Icons.Outlined.PendingActions),
        Triple(strings.futureSlotFinancialOverview, strings.formatInt(summary.financialRecordsCount), Icons.Outlined.Payments)
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        slots.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { (title, valueText, icon) ->
                    StudioCard(
                        modifier = Modifier.weight(1f),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = title,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = valueText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}
