package com.healthapp.liftiq

import android.content.Context
import com.healthapp.liftiq.data.ai.MlKitGeminiNanoCoachService
import com.healthapp.liftiq.data.ai.OnDeviceCoachService
import com.healthapp.liftiq.data.backup.AndroidDataBackupService
import com.healthapp.liftiq.data.backup.DataBackupService
import com.healthapp.liftiq.data.health.AndroidHealthConnectDataSource
import com.healthapp.liftiq.data.health.DefaultRecoveryRepository
import com.healthapp.liftiq.data.health.HealthDataSource
import com.healthapp.liftiq.data.health.RecoveryRepository
import com.healthapp.liftiq.data.local.LiftIqDatabase
import com.healthapp.liftiq.data.preferences.SharedPreferencesThemeStore
import com.healthapp.liftiq.data.preferences.SharedPreferencesTrainingGoalStore
import com.healthapp.liftiq.data.preferences.SharedPreferencesWeightUnitStore
import com.healthapp.liftiq.data.preferences.ThemePreferenceStore
import com.healthapp.liftiq.data.preferences.TrainingGoalPreferenceStore
import com.healthapp.liftiq.data.preferences.WeightUnitPreferenceStore
import com.healthapp.liftiq.data.repository.RoomWorkoutRepository
import com.healthapp.liftiq.data.repository.WorkoutRepository
import com.healthapp.liftiq.data.timer.LiveUpdateRestTimerNotifier
import com.healthapp.liftiq.data.timer.RestTimerManager
import com.healthapp.liftiq.data.timer.RestTimerNotifier
import com.healthapp.liftiq.domain.usecase.WorkoutRecommendationEngine

class AppContainer(context: Context) {
    private val appContext: Context = context.applicationContext

    val database: LiftIqDatabase by lazy {
        LiftIqDatabase.getInstance(appContext)
    }

    val workoutRepository: WorkoutRepository by lazy {
        RoomWorkoutRepository(
            exerciseDao = database.exerciseDao(),
            workoutSessionDao = database.workoutSessionDao(),
            workoutSetDao = database.workoutSetDao(),
            routineDao = database.routineDao(),
            database = database
        )
    }

    val healthDataSource: HealthDataSource by lazy {
        AndroidHealthConnectDataSource(appContext)
    }

    val recoveryRepository: RecoveryRepository by lazy {
        DefaultRecoveryRepository(
            context = appContext,
            healthDataSource = healthDataSource
        )
    }

    val dataBackupService: DataBackupService by lazy {
        AndroidDataBackupService(
            context = appContext,
            database = database,
            recoveryRepository = recoveryRepository
        )
    }

    val themePreferenceStore: ThemePreferenceStore by lazy {
        SharedPreferencesThemeStore(appContext)
    }

    val weightUnitPreferenceStore: WeightUnitPreferenceStore by lazy {
        SharedPreferencesWeightUnitStore(appContext)
    }

    val trainingGoalPreferenceStore: TrainingGoalPreferenceStore by lazy {
        SharedPreferencesTrainingGoalStore(appContext)
    }

    val recommendationEngine: WorkoutRecommendationEngine by lazy {
        WorkoutRecommendationEngine()
    }

    val onDeviceCoachService: OnDeviceCoachService by lazy {
        MlKitGeminiNanoCoachService()
    }

    val restTimerNotifier: RestTimerNotifier by lazy {
        LiveUpdateRestTimerNotifier(appContext)
    }

    val restTimerManager: RestTimerManager by lazy {
        RestTimerManager(notifier = restTimerNotifier)
    }

    fun close() {
        restTimerManager.stop()
        onDeviceCoachService.close()
    }
}
