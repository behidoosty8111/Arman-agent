package com.example.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object DatabaseMigrations {

    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // 1. Extend calendar_occasions without deleting existing rows
            db.execSQL("ALTER TABLE calendar_occasions ADD COLUMN importance TEXT NOT NULL DEFAULT 'NORMAL'")
            db.execSQL("ALTER TABLE calendar_occasions ADD COLUMN description TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE calendar_occasions ADD COLUMN sourceName TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE calendar_occasions ADD COLUMN externalSourceId TEXT")
            db.execSQL("ALTER TABLE calendar_occasions ADD COLUMN sourceUpdatedAtEpochMillis INTEGER")
            db.execSQL("ALTER TABLE calendar_occasions ADD COLUMN createdAtEpochMillis INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE calendar_occasions ADD COLUMN updatedAtEpochMillis INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE calendar_occasions ADD COLUMN isVisible INTEGER NOT NULL DEFAULT 1")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_calendar_occasions_isVisible ON calendar_occasions(isVisible)")

            // 2. Create custom_content_types
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS custom_content_types (
                    id TEXT NOT NULL PRIMARY KEY,
                    nameFa TEXT NOT NULL,
                    nameEn TEXT NOT NULL,
                    isBuiltIn INTEGER NOT NULL,
                    isActive INTEGER NOT NULL,
                    createdAtEpochMillis INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_custom_content_types_isActive ON custom_content_types(isActive)")

            // 3. Create stage_templates
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS stage_templates (
                    id TEXT NOT NULL PRIMARY KEY,
                    nameFa TEXT NOT NULL,
                    nameEn TEXT NOT NULL,
                    sortOrder INTEGER NOT NULL,
                    isBuiltIn INTEGER NOT NULL,
                    isEnabledForFutureContent INTEGER NOT NULL,
                    defaultPlannedFeeIrr INTEGER,
                    updatedAtEpochMillis INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_stage_templates_sortOrder ON stage_templates(sortOrder)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_stage_templates_isEnabledForFutureContent ON stage_templates(isEnabledForFutureContent)")

            // 4. Create project_occasion_visibility
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS project_occasion_visibility (
                    id TEXT NOT NULL PRIMARY KEY,
                    projectId TEXT NOT NULL,
                    occasionId TEXT NOT NULL,
                    isAssociated INTEGER NOT NULL,
                    isVisibleInProject INTEGER NOT NULL,
                    updatedAtEpochMillis INTEGER NOT NULL,
                    FOREIGN KEY(projectId) REFERENCES projects(id) ON DELETE CASCADE,
                    FOREIGN KEY(occasionId) REFERENCES calendar_occasions(id) ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_project_occasion_visibility_projectId ON project_occasion_visibility(projectId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_project_occasion_visibility_occasionId ON project_occasion_visibility(occasionId)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_project_occasion_visibility_projectId_occasionId ON project_occasion_visibility(projectId, occasionId)")

            // 5. Create campaigns & campaign_projects
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS campaigns (
                    id TEXT NOT NULL PRIMARY KEY,
                    occasionId TEXT,
                    title TEXT NOT NULL,
                    description TEXT NOT NULL,
                    targetDateEpochMillis INTEGER NOT NULL,
                    targetDateJalali TEXT NOT NULL,
                    status TEXT NOT NULL,
                    notes TEXT NOT NULL,
                    createdAtEpochMillis INTEGER NOT NULL,
                    updatedAtEpochMillis INTEGER NOT NULL,
                    FOREIGN KEY(occasionId) REFERENCES calendar_occasions(id) ON DELETE SET NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_campaigns_occasionId ON campaigns(occasionId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_campaigns_status ON campaigns(status)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_campaigns_targetDateEpochMillis ON campaigns(targetDateEpochMillis)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS campaign_projects (
                    campaignId TEXT NOT NULL,
                    projectId TEXT NOT NULL,
                    PRIMARY KEY(campaignId, projectId),
                    FOREIGN KEY(campaignId) REFERENCES campaigns(id) ON DELETE CASCADE,
                    FOREIGN KEY(projectId) REFERENCES projects(id) ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_campaign_projects_campaignId ON campaign_projects(campaignId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_campaign_projects_projectId ON campaign_projects(projectId)")

            // 6. Recreate content_items preserving all existing Phase 01 rows
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS content_items_new (
                    id TEXT NOT NULL PRIMARY KEY,
                    projectId TEXT NOT NULL,
                    title TEXT NOT NULL,
                    contentType TEXT NOT NULL,
                    contentTypeId TEXT,
                    description TEXT NOT NULL,
                    occasionId TEXT,
                    campaignId TEXT,
                    currentStage TEXT NOT NULL,
                    status TEXT NOT NULL,
                    plannedDateEpochMillis INTEGER,
                    plannedDateJalali TEXT,
                    actualCompletionEpochMillis INTEGER,
                    actualCompletionJalali TEXT,
                    plannedProductionEpochMillis INTEGER,
                    plannedProductionJalali TEXT,
                    plannedDeliveryEpochMillis INTEGER,
                    plannedDeliveryJalali TEXT,
                    plannedPublicationEpochMillis INTEGER,
                    plannedPublicationJalali TEXT,
                    actualProductionEpochMillis INTEGER,
                    actualProductionJalali TEXT,
                    actualDeliveryEpochMillis INTEGER,
                    actualDeliveryJalali TEXT,
                    actualPublicationEpochMillis INTEGER,
                    actualPublicationJalali TEXT,
                    internalNotes TEXT NOT NULL,
                    createdAtEpochMillis INTEGER NOT NULL,
                    updatedAtEpochMillis INTEGER NOT NULL,
                    FOREIGN KEY(projectId) REFERENCES projects(id) ON DELETE CASCADE,
                    FOREIGN KEY(occasionId) REFERENCES calendar_occasions(id) ON DELETE SET NULL,
                    FOREIGN KEY(campaignId) REFERENCES campaigns(id) ON DELETE SET NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO content_items_new (
                    id, projectId, title, contentType, contentTypeId, description,
                    occasionId, campaignId, currentStage, status,
                    plannedDateEpochMillis, plannedDateJalali,
                    actualCompletionEpochMillis, actualCompletionJalali,
                    plannedProductionEpochMillis, plannedProductionJalali,
                    plannedDeliveryEpochMillis, plannedDeliveryJalali,
                    plannedPublicationEpochMillis, plannedPublicationJalali,
                    actualProductionEpochMillis, actualProductionJalali,
                    actualDeliveryEpochMillis, actualDeliveryJalali,
                    actualPublicationEpochMillis, actualPublicationJalali,
                    internalNotes, createdAtEpochMillis, updatedAtEpochMillis
                )
                SELECT
                    id, projectId, title, contentType, NULL, '',
                    NULL, NULL, currentStage, status,
                    plannedDateEpochMillis, plannedDateJalali,
                    actualCompletionEpochMillis, actualCompletionJalali,
                    plannedDateEpochMillis, plannedDateJalali,
                    NULL, NULL,
                    NULL, NULL,
                    actualCompletionEpochMillis, actualCompletionJalali,
                    NULL, NULL,
                    NULL, NULL,
                    '', createdAtEpochMillis, createdAtEpochMillis
                FROM content_items
                """.trimIndent()
            )
            db.execSQL("DROP TABLE content_items")
            db.execSQL("ALTER TABLE content_items_new RENAME TO content_items")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_content_items_projectId ON content_items(projectId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_content_items_status ON content_items(status)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_content_items_occasionId ON content_items(occasionId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_content_items_campaignId ON content_items(campaignId)")

            // 7. Recreate production_stages preserving any existing rows and making assignedMemberId nullable
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS production_stages_new (
                    id TEXT NOT NULL PRIMARY KEY,
                    contentItemId TEXT NOT NULL,
                    stageTemplateId TEXT,
                    stageName TEXT NOT NULL,
                    assignedMemberId TEXT,
                    sequenceOrder INTEGER NOT NULL,
                    status TEXT NOT NULL,
                    plannedStartDateEpochMillis INTEGER,
                    plannedStartDateJalali TEXT,
                    plannedDateEpochMillis INTEGER,
                    plannedDateJalali TEXT,
                    actualCompletionEpochMillis INTEGER,
                    actualCompletionJalali TEXT,
                    notes TEXT NOT NULL,
                    plannedFeeIrr INTEGER,
                    activityQuantity REAL NOT NULL,
                    isExtraActivity INTEGER NOT NULL,
                    preparedForApproval INTEGER NOT NULL,
                    updatedAtEpochMillis INTEGER NOT NULL,
                    FOREIGN KEY(contentItemId) REFERENCES content_items(id) ON DELETE CASCADE,
                    FOREIGN KEY(assignedMemberId) REFERENCES team_members(id) ON DELETE SET NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO production_stages_new (
                    id, contentItemId, stageTemplateId, stageName, assignedMemberId,
                    sequenceOrder, status, plannedStartDateEpochMillis, plannedStartDateJalali,
                    plannedDateEpochMillis, plannedDateJalali, actualCompletionEpochMillis, actualCompletionJalali,
                    notes, plannedFeeIrr, activityQuantity, isExtraActivity, preparedForApproval, updatedAtEpochMillis
                )
                SELECT
                    id, contentItemId, NULL, stageName, assignedMemberId,
                    sequenceOrder,
                    CASE status
                        WHEN 'TODO' THEN 'NOT_STARTED'
                        WHEN 'BLOCKED' THEN 'REJECTED'
                        ELSE status
                    END,
                    NULL, NULL,
                    plannedDateEpochMillis, plannedDateJalali, actualCompletionEpochMillis, actualCompletionJalali,
                    '', NULL, 1.0, 0, 0, 0
                FROM production_stages
                """.trimIndent()
            )
            db.execSQL("DROP TABLE production_stages")
            db.execSQL("ALTER TABLE production_stages_new RENAME TO production_stages")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_production_stages_contentItemId ON production_stages(contentItemId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_production_stages_assignedMemberId ON production_stages(assignedMemberId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_production_stages_status ON production_stages(status)")

            // 8. Recreate planned_tasks adding optional Phase 02 contentItemId & stageId links
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS planned_tasks_new (
                    id TEXT NOT NULL PRIMARY KEY,
                    projectId TEXT NOT NULL,
                    contentItemId TEXT,
                    stageId TEXT,
                    assignedMemberId TEXT NOT NULL,
                    title TEXT NOT NULL,
                    plannedDateEpochMillis INTEGER NOT NULL,
                    plannedDateJalali TEXT NOT NULL,
                    actualCompletionEpochMillis INTEGER,
                    actualCompletionJalali TEXT,
                    status TEXT NOT NULL,
                    approvalStatus TEXT NOT NULL,
                    approvedAtEpochMillis INTEGER,
                    FOREIGN KEY(projectId) REFERENCES projects(id) ON DELETE CASCADE,
                    FOREIGN KEY(contentItemId) REFERENCES content_items(id) ON DELETE SET NULL,
                    FOREIGN KEY(stageId) REFERENCES production_stages(id) ON DELETE SET NULL,
                    FOREIGN KEY(assignedMemberId) REFERENCES team_members(id) ON DELETE RESTRICT
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO planned_tasks_new (
                    id, projectId, contentItemId, stageId, assignedMemberId, title,
                    plannedDateEpochMillis, plannedDateJalali, actualCompletionEpochMillis,
                    actualCompletionJalali, status, approvalStatus, approvedAtEpochMillis
                )
                SELECT
                    id, projectId, NULL, NULL, assignedMemberId, title,
                    plannedDateEpochMillis, plannedDateJalali, actualCompletionEpochMillis,
                    actualCompletionJalali, status, approvalStatus, approvedAtEpochMillis
                FROM planned_tasks
                """.trimIndent()
            )
            db.execSQL("DROP TABLE planned_tasks")
            db.execSQL("ALTER TABLE planned_tasks_new RENAME TO planned_tasks")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_planned_tasks_projectId ON planned_tasks(projectId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_planned_tasks_contentItemId ON planned_tasks(contentItemId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_planned_tasks_stageId ON planned_tasks(stageId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_planned_tasks_assignedMemberId ON planned_tasks(assignedMemberId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_planned_tasks_status ON planned_tasks(status)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_planned_tasks_approvalStatus ON planned_tasks(approvalStatus)")

            // 9. Seed built-in defaults
            seedDefaultCatalogs(db)
        }
    }

    fun seedDefaultCatalogs(db: SupportSQLiteDatabase) {
        val now = System.currentTimeMillis()
        val builtInTypes = listOf(
            Triple("type_reels", "ریلز", "Reels"),
            Triple("type_video", "ویدیو", "Video"),
            Triple("type_post", "پست", "Post"),
            Triple("type_story", "استوری", "Story"),
            Triple("type_carousel", "اسلاید / کاروسل", "Carousel"),
            Triple("type_cover", "طراحی کاور", "Cover Design")
        )
        builtInTypes.forEach { (id, fa, en) ->
            db.execSQL(
                "INSERT OR IGNORE INTO custom_content_types (id, nameFa, nameEn, isBuiltIn, isActive, createdAtEpochMillis) VALUES (?, ?, ?, 1, 1, ?)",
                arrayOf<Any>(id, fa, en, now)
            )
        }

        val defaultStages = listOf(
            Triple("stage_idea", "ایده‌پردازی", "Idea Development"),
            Triple("stage_script", "سناریونویسی", "Scriptwriting"),
            Triple("stage_filming", "فیلم‌برداری", "Filming"),
            Triple("stage_editing", "تدوین و پس‌تولید", "Editing and Post-production"),
            Triple("stage_cover", "طراحی کاور", "Cover Design")
        )
        defaultStages.forEachIndexed { index, (id, fa, en) ->
            db.execSQL(
                "INSERT OR IGNORE INTO stage_templates (id, nameFa, nameEn, sortOrder, isBuiltIn, isEnabledForFutureContent, defaultPlannedFeeIrr, updatedAtEpochMillis) VALUES (?, ?, ?, ?, 1, 1, NULL, ?)",
                arrayOf<Any>(id, fa, en, index + 1, now)
            )
        }
    }
}
