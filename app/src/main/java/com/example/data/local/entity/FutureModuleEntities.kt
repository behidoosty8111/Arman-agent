package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.ApprovalStatus
import com.example.data.model.ContentStatus
import com.example.data.model.FinancialRecordType
import com.example.data.model.ProductionStageStatus
import com.example.data.model.TaskStatus

@Entity(
    tableName = "content_items",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = CalendarOccasionEntity::class,
            parentColumns = ["id"],
            childColumns = ["occasionId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = CampaignEntity::class,
            parentColumns = ["id"],
            childColumns = ["campaignId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("projectId"),
        Index("status"),
        Index("occasionId"),
        Index("campaignId")
    ]
)
data class ContentItemEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val title: String,
    val contentType: String,
    val contentTypeId: String? = null,
    val description: String = "",
    val occasionId: String? = null,
    val campaignId: String? = null,
    val currentStage: String = "",
    val status: ContentStatus = ContentStatus.PLANNED,
    // Legacy Phase 01 summary planned/actual fields kept in sync with plannedProduction/actualProduction
    val plannedDateEpochMillis: Long? = null,
    val plannedDateJalali: String? = null,
    val actualCompletionEpochMillis: Long? = null,
    val actualCompletionJalali: String? = null,
    // Separate Phase 02 Planned vs Actual milestone dates
    val plannedProductionEpochMillis: Long? = null,
    val plannedProductionJalali: String? = null,
    val plannedDeliveryEpochMillis: Long? = null,
    val plannedDeliveryJalali: String? = null,
    val plannedPublicationEpochMillis: Long? = null,
    val plannedPublicationJalali: String? = null,
    val actualProductionEpochMillis: Long? = null,
    val actualProductionJalali: String? = null,
    val actualDeliveryEpochMillis: Long? = null,
    val actualDeliveryJalali: String? = null,
    val actualPublicationEpochMillis: Long? = null,
    val actualPublicationJalali: String? = null,
    val internalNotes: String = "",
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long = createdAtEpochMillis
)

@Entity(
    tableName = "production_stages",
    foreignKeys = [
        ForeignKey(
            entity = ContentItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["contentItemId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TeamMemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["assignedMemberId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("contentItemId"), Index("assignedMemberId"), Index("status")]
)
data class ProductionStageRecordEntity(
    @PrimaryKey val id: String,
    val contentItemId: String,
    val stageTemplateId: String? = null,
    val stageName: String,
    val assignedMemberId: String? = null,
    val sequenceOrder: Int,
    val status: ProductionStageStatus = ProductionStageStatus.NOT_STARTED,
    val plannedStartDateEpochMillis: Long? = null,
    val plannedStartDateJalali: String? = null,
    val plannedDateEpochMillis: Long? = null, // Planned deadline epoch
    val plannedDateJalali: String? = null, // Planned deadline Jalali
    val actualCompletionEpochMillis: Long? = null,
    val actualCompletionJalali: String? = null,
    val notes: String = "",
    // Cost preparation snapshot (Phase 04 readiness — no automatic financial transactions)
    val plannedFeeIrr: Long? = null,
    val activityQuantity: Double = 1.0,
    val isExtraActivity: Boolean = false,
    val preparedForApproval: Boolean = false,
    val updatedAtEpochMillis: Long = 0L
)

@Entity(
    tableName = "planned_tasks",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ContentItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["contentItemId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = ProductionStageRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["stageId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = TeamMemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["assignedMemberId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index("projectId"),
        Index("contentItemId"),
        Index("stageId"),
        Index("assignedMemberId"),
        Index("status"),
        Index("approvalStatus")
    ]
)
data class PlannedTaskEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val contentItemId: String? = null,
    val stageId: String? = null,
    val assignedMemberId: String,
    val title: String,
    val plannedDateEpochMillis: Long,
    val plannedDateJalali: String,
    val actualCompletionEpochMillis: Long? = null,
    val actualCompletionJalali: String? = null,
    val status: TaskStatus = TaskStatus.TODO,
    val approvalStatus: ApprovalStatus = ApprovalStatus.PENDING,
    val approvedAtEpochMillis: Long? = null
)

@Entity(
    tableName = "approved_work_records",
    foreignKeys = [
        ForeignKey(
            entity = PlannedTaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TeamMemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("taskId"), Index("projectId"), Index("memberId")]
)
data class ApprovedWorkRecordEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val projectId: String,
    val memberId: String,
    val workUnits: Double = 1.0,
    val approvedAtEpochMillis: Long,
    val approvedAtJalali: String,
    val notes: String = ""
)

@Entity(
    tableName = "financial_records",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = TeamMemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = ApprovedWorkRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["approvedWorkRecordId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("projectId"), Index("memberId"), Index("approvedWorkRecordId")]
)
data class FinancialRecordEntity(
    @PrimaryKey val id: String,
    val projectId: String? = null,
    val memberId: String? = null,
    val approvedWorkRecordId: String? = null,
    val recordType: FinancialRecordType,
    val amountIrr: Long,
    val recordDateEpochMillis: Long,
    val recordDateJalali: String,
    val notes: String = ""
)

@Entity(
    tableName = "local_reminders",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TeamMemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = PlannedTaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = CalendarOccasionEntity::class,
            parentColumns = ["id"],
            childColumns = ["occasionId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("projectId"), Index("memberId"), Index("taskId"), Index("occasionId")]
)
data class LocalReminderEntity(
    @PrimaryKey val id: String,
    val projectId: String? = null,
    val memberId: String? = null,
    val taskId: String? = null,
    val occasionId: String? = null,
    val title: String,
    val triggerAtEpochMillis: Long,
    val triggerDateJalali: String,
    val isCompleted: Boolean = false,
    val createdAtEpochMillis: Long
)

@Entity(
    tableName = "employee_activity_history",
    foreignKeys = [
        ForeignKey(
            entity = TeamMemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("memberId"), Index("projectId"), Index("occurredAtEpochMillis")]
)
data class EmployeeActivityLogEntity(
    @PrimaryKey val id: String,
    val memberId: String,
    val projectId: String? = null,
    val actionType: String,
    val summary: String,
    val occurredAtEpochMillis: Long,
    val occurredAtJalali: String
)
