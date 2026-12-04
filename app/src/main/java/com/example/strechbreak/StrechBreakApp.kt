package com.example.strechbreak

import android.app.Application
import com.example.strechbreak.data.health.HealthConnectManager
import com.example.strechbreak.data.local.AppDatabase
import com.example.strechbreak.data.preferences.UserPreferencesRepository
import com.example.strechbreak.data.repository.CardioRepository
import com.example.strechbreak.data.repository.StrengthRepository
import com.example.strechbreak.data.repository.StretchRepository
import com.example.strechbreak.domain.usecase.CalculateMuscleRecoveryUseCase
import com.example.strechbreak.domain.usecase.GenerateCardioSummaryUseCase
import com.example.strechbreak.service.MonitorStateHolder
import com.example.strechbreak.service.NotificationHelper

class AppContainer(val application: Application) {
    private val database: AppDatabase by lazy { AppDatabase.getInstance(application) }

    val preferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(application)
    }

    val strengthRepository: StrengthRepository by lazy {
        StrengthRepository(database.strengthDao())
    }

    val cardioRepository: CardioRepository by lazy {
        CardioRepository(database.cardioDao())
    }

    val stretchRepository: StretchRepository by lazy {
        StretchRepository(database.stretchDao())
    }

    val healthConnectManager: HealthConnectManager by lazy {
        HealthConnectManager(application)
    }

    val monitorStateHolder: MonitorStateHolder by lazy {
        MonitorStateHolder()
    }

    val calculateMuscleRecoveryUseCase: CalculateMuscleRecoveryUseCase by lazy {
        CalculateMuscleRecoveryUseCase()
    }

    val generateCardioSummaryUseCase: GenerateCardioSummaryUseCase by lazy {
        GenerateCardioSummaryUseCase()
    }
}

class StrechBreakApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.ensureChannels(this)
    }
}
