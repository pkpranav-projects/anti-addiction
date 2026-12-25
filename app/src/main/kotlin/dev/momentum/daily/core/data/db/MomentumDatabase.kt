package dev.momentum.daily.core.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        EarningDayEntity::class,
        ActivityEventEntity::class,
        StreakProjectionEntity::class,
        ProjectEntity::class,
        MilestoneEntity::class,
        TaskEntity::class,
        TaskOccurrenceEntity::class,
        AppGroupEntity::class,
        AppGroupMemberEntity::class,
        ProtectionScheduleEntity::class,
        SessionOutcomeEntity::class,
        UsageSliceEntity::class,
        LedgerEntryEntity::class,
        RewardShelfEntity::class,
        AlternativePrefEntity::class,
        AlternativeFeedbackEntity::class,
        WatchToBuildEntity::class,
        WidgetConfigEntity::class,
        EffectOutboxEntity::class,
        ConsentRecordEntity::class,
        ActiveFocusSnapshotEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class MomentumDatabase : RoomDatabase() {
    abstract fun dao(): MomentumDao

    companion object {
        const val DB_NAME = "momentum.db"

        fun create(context: Context): MomentumDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                MomentumDatabase::class.java,
                DB_NAME,
            )
                // Never use fallbackToDestructiveMigration for real user data (Section 14)
                .build()

        fun createInMemory(context: Context): MomentumDatabase =
            Room.inMemoryDatabaseBuilder(
                context.applicationContext,
                MomentumDatabase::class.java,
            ).allowMainThreadQueries().build()
    }
}
