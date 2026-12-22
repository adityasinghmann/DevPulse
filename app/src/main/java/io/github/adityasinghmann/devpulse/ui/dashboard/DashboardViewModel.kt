package io.github.adityasinghmann.devpulse.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.adityasinghmann.devpulse.data.repository.DevPulseRepository
import io.github.adityasinghmann.devpulse.domain.PlatformSnapshot
import io.github.adityasinghmann.devpulse.domain.RatingPoint
import io.github.adityasinghmann.devpulse.domain.StreakCalculator
import io.github.adityasinghmann.devpulse.domain.StreakStats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

data class DashboardUiState(
    val loaded: Boolean = false,
    val isRefreshing: Boolean = false,
    val hasHandles: Boolean = true,
    val today: LocalDate = LocalDate.MIN,
    val streak: StreakStats = StreakStats(),
    val snapshots: List<PlatformSnapshot> = emptyList(),
    val activity: Map<LocalDate, Int> = emptyMap(),
    val rating: List<RatingPoint> = emptyList(),
    val lastSyncedMillis: Long? = null,
    val errors: List<String> = emptyList(),
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val repository: DevPulseRepository,
    private val clock: Clock,
) : ViewModel() {

    private val refreshing = MutableStateFlow(false)
    private val errors = MutableStateFlow<List<String>>(emptyList())

    val state: StateFlow<DashboardUiState> = combine(
        repository.dashboard,
        repository.handles,
        refreshing,
        errors,
    ) { data, handles, isRefreshing, errorList ->
        val today = LocalDate.now(clock)
        DashboardUiState(
            loaded = true,
            isRefreshing = isRefreshing,
            hasHandles = !handles.isEmpty,
            today = today,
            streak = StreakCalculator.compute(data.activity, today),
            snapshots = data.snapshots,
            activity = data.activity,
            rating = data.rating,
            lastSyncedMillis = data.lastSyncedMillis,
            errors = errorList,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(today = LocalDate.now(clock)),
    )

    init {
        // Refresh on open, and again whenever the user edits their handles in Settings.
        viewModelScope.launch {
            repository.handles.distinctUntilChanged().collect { handles ->
                if (!handles.isEmpty) refresh()
            }
        }
    }

    fun refresh() {
        if (refreshing.value) return
        refreshing.value = true
        viewModelScope.launch {
            try {
                val report = repository.sync()
                errors.value = report.failures.map { (platform, message) -> "${platform.displayName}: $message" }
            } finally {
                refreshing.value = false
            }
        }
    }

    fun dismissErrors() {
        errors.value = emptyList()
    }
}
