package com.example.ui.navigation

object ArmanRoutes {
    const val DASHBOARD = "dashboard"
    const val PROJECTS = "projects"
    const val MEMBERS = "members"
    const val CONTENT_PRODUCTION = "content_production"
    const val CALENDAR = "calendar"
    const val FINANCIALS = "financials"
    const val SETTINGS = "settings"

    const val PROJECT_DETAIL = "project_detail/{projectId}"
    const val MEMBER_DETAIL = "member_detail/{memberId}"
    const val CONTENT_DETAIL = "content_detail/{contentId}"

    fun projectDetail(projectId: String): String = "project_detail/$projectId"
    fun memberDetail(memberId: String): String = "member_detail/$memberId"
    fun contentDetail(contentId: String): String = "content_detail/$contentId"
}

enum class MainSection(
    val route: String,
    val isActive: Boolean
) {
    DASHBOARD(ArmanRoutes.DASHBOARD, true),
    PROJECTS(ArmanRoutes.PROJECTS, true),
    CONTENT_PRODUCTION(ArmanRoutes.CONTENT_PRODUCTION, true),
    CALENDAR(ArmanRoutes.CALENDAR, true),
    MEMBERS(ArmanRoutes.MEMBERS, true),
    FINANCIALS(ArmanRoutes.FINANCIALS, false),
    SETTINGS(ArmanRoutes.SETTINGS, true)
}
