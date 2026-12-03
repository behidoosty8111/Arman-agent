package com.example.data.model

enum class AppLanguage(val code: String, val isRtl: Boolean) {
    FA("fa", true),
    EN("en", false)
}

enum class MemberStatus {
    ACTIVE,
    INACTIVE,
    ARCHIVED
}

enum class ProjectStatus {
    ACTIVE,
    PAUSED,
    COMPLETED,
    ARCHIVED
}

enum class AssignmentStatus {
    ACTIVE,
    PAUSED,
    COMPLETED,
    REMOVED
}

enum class OccasionCategory {
    IRANIAN_NATIONAL,
    IRANIAN_RELIGIOUS,
    IRANIAN_OFFICIAL_HOLIDAY,
    IRANIAN_OFFICIAL, // Legacy Phase 01 alias preserved for backward compatibility
    INTERNATIONAL,
    COMMERCIAL_MARKETING,
    CUSTOM_ADMIN
}

enum class OccasionImportance {
    LOW,
    NORMAL,
    HIGH,
    CRITICAL
}

enum class DataSourceType {
    LOCAL_ADMIN,
    ONLINE_SYNCED
}

enum class ContentStatus {
    PLANNED,
    IN_PRODUCTION,
    AWAITING_PUBLICATION,
    PUBLISHED,
    CANCELLED,
    // Legacy Phase 01 aliases preserved for backward compatibility
    REVIEW,
    APPROVED
}

enum class ProductionStageStatus {
    NOT_STARTED,
    PLANNED,
    IN_PROGRESS,
    WAITING_FOR_REVIEW,
    APPROVED,
    COMPLETED,
    REJECTED,
    CANCELLED
}

enum class CampaignStatus {
    PLANNED,
    ACTIVE,
    COMPLETED,
    CANCELLED
}

enum class TaskStatus {
    TODO,
    IN_PROGRESS,
    COMPLETED,
    BLOCKED
}

enum class ApprovalStatus {
    PENDING,
    APPROVED,
    REVISION_REQUIRED
}

enum class FinancialRecordType {
    SALARY_ACCRUAL,
    BONUS,
    ADVANCE,
    EXPENSE,
    CLIENT_INVOICE
}

enum class CalendarViewMode {
    MONTHLY,
    WEEKLY,
    DAILY
}

enum class CalendarEventKind {
    PRODUCTION,
    DELIVERY,
    PUBLICATION,
    STAGE_DEADLINE,
    OCCASION,
    CAMPAIGN
}
