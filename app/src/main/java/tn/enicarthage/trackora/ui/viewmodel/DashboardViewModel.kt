package tn.enicarthage.trackora.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import tn.enicarthage.trackora.TrackoraApp
import tn.enicarthage.trackora.data.repository.DashboardRepository
import tn.enicarthage.trackora.data.repository.DashboardSnapshot
import tn.enicarthage.trackora.util.DateUtils

data class DashboardUiState(
    val dateFrom: String = DateUtils.today(),
    val dateTo: String = DateUtils.today(),
    val snapshot: DashboardSnapshot? = null,
    val loading: Boolean = false,
    val error: String? = null
)

class DashboardViewModel(
    private val dashboardRepository: DashboardRepository
) : ViewModel() {

    private val _state = MutableStateFlow(DashboardUiState())
    val state: StateFlow<DashboardUiState> = _state.asStateFlow()

    init { load() }

    fun setRange(dateFrom: String, dateTo: String) {
        _state.value = _state.value.copy(dateFrom = dateFrom, dateTo = dateTo)
        load()
    }

    fun load() {
        val s = _state.value
        _state.value = s.copy(loading = true, error = null)
        viewModelScope.launch {
            try {
                val snap = dashboardRepository.snapshot(s.dateFrom, s.dateTo)
                _state.value = _state.value.copy(snapshot = snap, loading = false)
            } catch (e: Exception) {
                _state.value = _state.value.copy(loading = false, error = e.message ?: "Erreur de chargement")
            }
        }
    }

    companion object {
        val Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return DashboardViewModel(TrackoraApp.get().container.dashboardRepository) as T
            }
        }
    }
}
