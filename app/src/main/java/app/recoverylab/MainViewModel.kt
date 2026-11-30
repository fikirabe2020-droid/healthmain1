package app.recoverylab

import android.app.Application
import androidx.health.connect.client.HealthConnectClient
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.recoverylab.data.HealthRepository
import app.recoverylab.domain.Analytics
import app.recoverylab.domain.Dashboard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.coroutines.cancellation.CancellationException

sealed interface UiState {
    data object Loading : UiState
    data class Unavailable(val updateRequired: Boolean) : UiState
    data object NeedsPermission : UiState
    data class Ready(val dashboard: Dashboard) : UiState
    data class Error(val message: String) : UiState
}

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = HealthRepository(app)

    private val _state = MutableStateFlow<UiState>(UiState.Loading)
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val _date = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _date.asStateFlow()

    private var job: Job? = null

    fun selectDate(date: LocalDate) {
        _date.value = date
    }

    fun refresh() {
        if (job?.isActive == true) return
        job = viewModelScope.launch {
            val ctx = getApplication<Application>()
            if (_state.value !is UiState.Ready) _state.value = UiState.Loading

            val status = HealthRepository.sdkStatus(ctx)
            if (status != HealthConnectClient.SDK_AVAILABLE) {
                _state.value = UiState.Unavailable(
                    updateRequired = status == HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED
                )
                return@launch
            }

            try {
                if (repo.grantedPermissions().isEmpty()) {
                    _state.value = UiState.NeedsPermission
                    return@launch
                }
                val raw = repo.load()
                val dash = withContext(Dispatchers.Default) { Analytics(raw).dashboard() }
                _state.value = UiState.Ready(dash)
                if (_date.value.isAfter(LocalDate.now())) _date.value = LocalDate.now()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (_state.value !is UiState.Ready) {
                    _state.value = UiState.Error(e.message ?: "Couldn't read Health Connect.")
                }
            }
        }
    }
}
