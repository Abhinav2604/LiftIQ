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
    version = 3,
    exportSchema = false
)
abstract class LiftIqDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun workoutSessionDao(): WorkoutSessionDao
    abstract fun workoutSetDao(): WorkoutSetDao
    abstract fun routineDao(): RoutineDao
    abstract fun backupDao(): BackupDao

    companion object {
        private const val DATABASE_NAME = "liftiq.db"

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

        @Volatile
        private var instance: LiftIqDatabase? = null

        fun getInstance(context: Context): LiftIqDatabase =
            instance ?: synchronized(this) {
                instance ?: buildDatabase(context.applicationContext).also { instance = it }
            }

        private fun buildDatabase(context: Context): LiftIqDatabase =
            Room.databaseBuilder(context, LiftIqDatabase::class.java, DATABASE_NAME)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .addCallback(
                    object : Callback() {
                        // Idempotent: inserts newly added starter exercises and refreshes metadata
                        // (patterns, targets, how-to steps) for existing ones. Never touches custom rows.
                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            seedStarterExercises(db)
                        }
                    }
                )
                .build()

        private fun seedStarterExercises(db: SupportSQLiteDatabase) {
            db.beginTransaction()
            try {
                StarterExercises.all.forEach { exercise ->
                    val primaryCsv = exercise.primaryTargets.joinToString(",") { it.name }
                    val secondaryCsv = exercise.secondaryTargets.joinToString(",") { it.name }
                    val instructionsText = ExerciseEntity.encodeInstructions(exercise.instructions)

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
                    }
                    db.insert("exercises", SQLiteDatabase.CONFLICT_IGNORE, insertValues)

                    val updateValues = ContentValues().apply {
                        put("movementPattern", exercise.movementPattern.name)
                        put("primaryTargets", primaryCsv)
                        put("secondaryTargets", secondaryCsv)
                        put("emphasis", exercise.emphasis)
                        put("instructions", instructionsText)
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
