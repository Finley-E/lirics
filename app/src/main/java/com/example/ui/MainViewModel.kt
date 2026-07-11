package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.UserMetric
import com.example.data.UserMetricRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class CompanionState {
    THRIVING,    // Neon Cyan #00FFFF
    STABLE,      // Amber #FFBF00
    STRUGGLING,  // Dim Blue #4D79FF
    CRITICAL     // Grayscale #808080
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getDatabase(application)
    private val repository = UserMetricRepository(database.userMetricDao())

    val allLogs: StateFlow<List<UserMetric>> = repository.allLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val latestLog: StateFlow<UserMetric?> = repository.latestLog
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Current calculation of companion state based on metrics and elapsed time
    val companionState: StateFlow<CompanionState> = latestLog.map { log ->
        calculateCompanionState(log)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CompanionState.STABLE)

    // Transient companion expression state (idle, happy, sad, tired, dancing, sleeping)
    private val _expressionOverride = MutableStateFlow<String?>(null)
    val expression: StateFlow<String> = combine(companionState, _expressionOverride) { state, override ->
        if (override != null) return@combine override
        
        // Default time-based and level-based mapping
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        when {
            hour in 22..23 || hour in 0..5 -> "sleeping"
            state == CompanionState.THRIVING -> "dancing"
            state == CompanionState.STABLE -> "idle"
            state == CompanionState.STRUGGLING -> "tired"
            state == CompanionState.CRITICAL -> "sad"
            else -> "idle"
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "idle")

    init {
        // Seed initial log if database is empty
        viewModelScope.launch {
            repository.latestLog.first()?.let {
                // Already seeded
            } ?: run {
                seedInitialLog()
            }
        }
    }

    private suspend fun seedInitialLog() {
        val defaultLog = UserMetric(
            timestamp = System.currentTimeMillis(),
            energyLevel = 0.65f,
            mood = "STABLE",
            questProgress = 0.4f,
            sleepHours = 7.5f,
            focusLevel = 0.7f,
            stressLevel = 0.3f,
            cash = 120f,
            drift = false,
            activeQuest = "Complete Thai language basics study"
        )
        repository.insert(defaultLog)
    }

    fun calculateCompanionState(log: UserMetric?): CompanionState {
        if (log == null) return CompanionState.STABLE

        val elapsedMs = System.currentTimeMillis() - log.timestamp
        val elapsedHours = elapsedMs / (1000f * 60f * 60f)

        return when {
            // Unlogged for critical amount of time or hard-drift active
            elapsedHours >= 48f || log.drift || log.energyLevel < 0.15f -> CompanionState.CRITICAL
            // Unlogged for 24 hours study or high stress / low energy
            elapsedHours >= 24f || log.energyLevel < 0.40f || log.stressLevel >= 0.75f -> CompanionState.STRUGGLING
            // High energy and complete focus
            log.energyLevel >= 0.75f && log.focusLevel >= 0.7f && log.stressLevel < 0.4f -> CompanionState.THRIVING
            // General stable baseline
            else -> CompanionState.STABLE
        }
    }

    // Insert customized logs
    fun logMetrics(
        energyLevel: Float,
        sleepHours: Float,
        mood: String,
        focusLevel: Float,
        stressLevel: Float,
        questProgress: Float,
        cash: Float,
        drift: Boolean,
        activeQuest: String
    ) {
        viewModelScope.launch {
            val log = UserMetric(
                timestamp = System.currentTimeMillis(),
                energyLevel = energyLevel,
                sleepHours = sleepHours,
                mood = mood,
                focusLevel = focusLevel,
                stressLevel = stressLevel,
                questProgress = questProgress,
                cash = cash,
                drift = drift,
                activeQuest = activeQuest
            )
            repository.insert(log)
            
            // Trigger diagnostic temporary happy reaction!
            triggerTemporaryExpression(if (energyLevel >= 0.7f) "happy" else "idle")
        }
    }

    fun logQuickMetrics(energyLevel: Float, mood: String, questCompleted: Boolean) {
        viewModelScope.launch {
            val current = repository.getLatest() ?: UserMetric()
            val newProgress = if (questCompleted) (current.questProgress + 0.15f).coerceAtMost(1.0f) else current.questProgress
            val updatedLog = current.copy(
                id = 0, // Insert as new history item
                timestamp = System.currentTimeMillis(),
                energyLevel = energyLevel,
                mood = mood,
                questProgress = newProgress,
                drift = if (questCompleted) false else current.drift
            )
            repository.insert(updatedLog)
            triggerTemporaryExpression(if (questCompleted) "happy" else "happy")
        }
    }

    fun feedCompanion() {
        viewModelScope.launch {
            val current = repository.getLatest() ?: UserMetric()
            val updatedLog = current.copy(
                id = 0,
                timestamp = System.currentTimeMillis(),
                energyLevel = (current.energyLevel + 0.20f).coerceAtMost(1.0f),
                focusLevel = (current.focusLevel + 0.10f).coerceAtMost(1.0f),
                stressLevel = (current.stressLevel - 0.10f).coerceAtLeast(0.0f),
                drift = false
            )
            repository.insert(updatedLog)
            triggerTemporaryExpression("happy")
        }
    }

    private fun triggerTemporaryExpression(expr: String) {
        viewModelScope.launch {
            _expressionOverride.value = expr
            kotlinx.coroutines.delay(2500)
            _expressionOverride.value = null
        }
    }

    fun clearAllLogs() {
        viewModelScope.launch {
            repository.clear()
            seedInitialLog()
        }
    }
}
