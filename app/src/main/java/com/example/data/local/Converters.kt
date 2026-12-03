package com.example.data.local

import androidx.room.TypeConverter
import com.example.data.model.ApprovalStatus
import com.example.data.model.AssignmentStatus
import com.example.data.model.CampaignStatus
import com.example.data.model.ContentStatus
import com.example.data.model.DataSourceType
import com.example.data.model.FinancialRecordType
import com.example.data.model.MemberStatus
import com.example.data.model.OccasionCategory
import com.example.data.model.OccasionImportance
import com.example.data.model.ProductionStageStatus
import com.example.data.model.ProjectStatus
import com.example.data.model.TaskStatus

class Converters {
    @TypeConverter fun fromMemberStatus(value: MemberStatus): String = value.name
    @TypeConverter fun toMemberStatus(value: String): MemberStatus = MemberStatus.valueOf(value)

    @TypeConverter fun fromProjectStatus(value: ProjectStatus): String = value.name
    @TypeConverter fun toProjectStatus(value: String): ProjectStatus = ProjectStatus.valueOf(value)

    @TypeConverter fun fromAssignmentStatus(value: AssignmentStatus): String = value.name
    @TypeConverter fun toAssignmentStatus(value: String): AssignmentStatus = AssignmentStatus.valueOf(value)

    @TypeConverter fun fromOccasionCategory(value: OccasionCategory): String = value.name
    @TypeConverter fun toOccasionCategory(value: String): OccasionCategory = OccasionCategory.valueOf(value)

    @TypeConverter fun fromOccasionImportance(value: OccasionImportance): String = value.name
    @TypeConverter fun toOccasionImportance(value: String): OccasionImportance = OccasionImportance.valueOf(value)

    @TypeConverter fun fromDataSourceType(value: DataSourceType): String = value.name
    @TypeConverter fun toDataSourceType(value: String): DataSourceType = DataSourceType.valueOf(value)

    @TypeConverter fun fromContentStatus(value: ContentStatus): String = value.name
    @TypeConverter fun toContentStatus(value: String): ContentStatus = ContentStatus.valueOf(value)

    @TypeConverter fun fromProductionStageStatus(value: ProductionStageStatus): String = value.name
    @TypeConverter fun toProductionStageStatus(value: String): ProductionStageStatus = ProductionStageStatus.valueOf(value)

    @TypeConverter fun fromCampaignStatus(value: CampaignStatus): String = value.name
    @TypeConverter fun toCampaignStatus(value: String): CampaignStatus = CampaignStatus.valueOf(value)

    @TypeConverter fun fromTaskStatus(value: TaskStatus): String = value.name
    @TypeConverter fun toTaskStatus(value: String): TaskStatus = TaskStatus.valueOf(value)

    @TypeConverter fun fromApprovalStatus(value: ApprovalStatus): String = value.name
    @TypeConverter fun toApprovalStatus(value: String): ApprovalStatus = ApprovalStatus.valueOf(value)

    @TypeConverter fun fromFinancialRecordType(value: FinancialRecordType): String = value.name
    @TypeConverter fun toFinancialRecordType(value: String): FinancialRecordType = FinancialRecordType.valueOf(value)
}
