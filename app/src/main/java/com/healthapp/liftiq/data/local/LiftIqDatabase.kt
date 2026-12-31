package com.healthapp.liftiq.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.healthapp.liftiq.data.backup.BackupDao
import com.healthapp.liftiq.data.local.dao.ExerciseDao
import com.healthapp.liftiq.data.local.dao.RoutineDao
import com.healthapp.liftiq.data.local.dao.WorkoutSessionDao
import com.healthapp.liftiq.data.local.dao.WorkoutSetDao
import com.healthapp.liftiq.data.local.entity.ExerciseEntity
import com.healthapp.liftiq.data.local.entity.RoutineEntity
import com.healthapp.liftiq.data.local.entity.RoutineExerciseEntity
import com.healthapp.liftiq.data.local.entity.WorkoutSessionEntity
import com.healthapp.liftiq.data.local.entity.WorkoutSetEntity
import com.healthapp.liftiq.domain.catalog.StarterExercises

@Database(
    entities = [
        ExerciseEntity::class,
        WorkoutSessionEntity::class,
        WorkoutSetEntity::class,
        RoutineEntity::class,
        RoutineExerciseEntity::class
    ],
    version = 6,
    exportSchema = true
)
abstract class LiftIqDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun workoutSessionDao(): WorkoutSessionDao
    abstract fun workoutSetDao(): WorkoutSetDao
    abstract fun routineDao(): RoutineDao
    abstract fun backupDao(): BackupDao

    companion object {
        private const val DATABASE_NAME = "liftiq.db"
        private const val DB_META_PREFS = "liftiq_db_meta"
        private const val KEY_SEEDED_CATALOG_VERSION = "seeded_catalog_version"
        const val CATALOG_VERSION = 3

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE exercises ADD COLUMN movementPattern TEXT")
                db.execSQL("ALTER TABLE exercises ADD COLUMN primaryTargets TEXT")
                db.execSQL("ALTER TABLE exercises ADD COLUMN secondaryTargets TEXT")
                db.execSQL("ALTER TABLE exercises ADD COLUMN emphasis TEXT")
                db.execSQL("ALTER TABLE workout_sessions ADD COLUMN routineId TEXT")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `routines` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `createdAtEpochMs` INTEGER NOT NULL, `updatedAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `routine_exercises` (`routineId` TEXT NOT NULL, `position` INTEGER NOT NULL, `exerciseId` TEXT NOT NULL, `targetSets` INTEGER NOT NULL, PRIMARY KEY(`routineId`, `position`))"
                )
                // Starter catalog is (re)seeded in onOpen once every column exists.
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE exercises ADD COLUMN instructions TEXT")
            }
        }

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_workout_sessions_endedAtEpochMs_startedAtEpochMs ON workout_sessions(endedAtEpochMs, startedAtEpochMs)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_workout_sets_sessionId_performedAtEpochMs ON workout_sets(sessionId, performedAtEpochMs)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_workout_sets_exerciseId_performedAtEpochMs ON workout_sets(exerciseId, performedAtEpochMs)"
                )
            }
        }

        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE routine_exercises ADD COLUMN restSeconds INTEGER NOT NULL DEFAULT 90"
                )
                db.execSQL(
                    "ALTER TABLE routine_exercises ADD COLUMN setTemplatesJson TEXT"
                )
            }
        }

        val MIGRATION_5_6: Migration = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE exercises ADD COLUMN parentExerciseId TEXT")
                db.execSQL("ALTER TABLE exercises ADD COLUMN variationLabel TEXT")
            }
        }

        @Volatile
        private var instance: LiftIqDatabase? = null

        fun getInstance(context: Context): LiftIqDatabase =
            instance ?: synchronized(this) {
                instance ?: buildDatabase(context.applicationContext).also { instance = it }
            }

        private fun buildDatabase(context: Context): LiftIqDatabase {
            val metaPrefs = context.getSharedPreferences(DB_META_PREFS, Context.MODE_PRIVATE)
            return Room.databaseBuilder(context, LiftIqDatabase::class.java, DATABASE_NAME)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                .addCallback(
                    object : Callback() {
                        // Seeds on first launch, when CATALOG_VERSION bumps, or if starter rows are missing.
                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            val seededVersion = metaPrefs.getInt(KEY_SEEDED_CATALOG_VERSION, 0)
                            val starterCount = countStarterExercises(db)
                            if (seededVersion < CATALOG_VERSION || starterCount < StarterExercises.all.size) {
                                seedStarterExercises(db)
                                metaPrefs.edit()
                                    .putInt(KEY_SEEDED_CATALOG_VERSION, CATALOG_VERSION)
                                    .apply()
                            }
                        }
                    }
                )
                .build()
        }

        private fun countStarterExercises(db: SupportSQLiteDatabase): Int {
            return db.query("SELECT COUNT(*) FROM exercises WHERE isCustom = 0").use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else 0
            }
        }

        private fun seedStarterExercises(db: SupportSQLiteDatabase) {
            db.beginTransaction()
            try {
                StarterExercises.all.forEach { exercise ->
                    val primaryCsv = exercise.primaryTargets.joinToString(",") { it.name }
                    val secondaryCsv = exercise.secondaryTargets.joinToString(",") { it.name }
                    val instructionsText = ExerciseEntity.encodeInstructions(exercise.instructions)
                    val parentId = exercise.parentExerciseId?.trim()?.ifEmpty { null }
                    val varLabel = exercise.variationLabel?.trim()?.ifEmpty { null }

                    val insertValues = ContentValues().apply {
                        put("id", exercise.id)
                        put("name", exercise.name)
                        put("muscleGroup", exercise.muscleGroup.name)
                        put("equipment", exercise.equipment)
                        put("isCustom", if (exercise.isCustom) 1 else 0)
                        put("movementPattern", exercise.movementPattern.name)
                        put("primaryTargets", primaryCsv)
                        put("secondaryTargets", secondaryCsv)
                        put("emphasis", exercise.emphasis)
                        put("instructions", instructionsText)
                        if (parentId != null) put("parentExerciseId", parentId) else putNull("parentExerciseId")
                        if (varLabel != null) put("variationLabel", varLabel) else putNull("variationLabel")
                    }
                    db.insert("exercises", SQLiteDatabase.CONFLICT_IGNORE, insertValues)

                    val updateValues = ContentValues().apply {
                        put("name", exercise.name)
                        put("muscleGroup", exercise.muscleGroup.name)
                        put("equipment", exercise.equipment)
                        put("isCustom", 0)
                        put("movementPattern", exercise.movementPattern.name)
                        put("primaryTargets", primaryCsv)
                        put("secondaryTargets", secondaryCsv)
                        put("emphasis", exercise.emphasis)
                        put("instructions", instructionsText)
                        if (parentId != null) put("parentExerciseId", parentId) else putNull("parentExerciseId")
                        if (varLabel != null) put("variationLabel", varLabel) else putNull("variationLabel")
                    }
                    db.update(
                        "exercises",
                        SQLiteDatabase.CONFLICT_IGNORE,
                        updateValues,
                        "id = ?",
                        arrayOf(exercise.id)
                    )
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }
}
