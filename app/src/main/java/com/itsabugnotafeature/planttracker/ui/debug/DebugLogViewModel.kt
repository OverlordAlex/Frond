package com.itsabugnotafeature.planttracker.ui.debug

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.itsabugnotafeature.planttracker.data.entity.AiDiagnosisLog
import com.itsabugnotafeature.planttracker.data.entity.AuditLog
import com.itsabugnotafeature.planttracker.data.repository.PlantRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

enum class DebugTab { AUDIT, AI_LOG }

class DebugLogViewModel(
    repository: PlantRepository
) : ViewModel() {

    var selectedTab by mutableStateOf(DebugTab.AUDIT)

    val auditLogs: StateFlow<List<AuditLog>> = repository.getAllAuditLogs()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val aiLogs: StateFlow<List<AiDiagnosisLog>> = repository.getAllDiagnosisLogs()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    companion object {
        fun factory(repository: PlantRepository) =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DebugLogViewModel(repository) as T
                }
            }
    }
}
