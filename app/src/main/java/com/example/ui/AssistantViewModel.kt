package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import com.example.core.AssistantRepository
import com.example.core.AssistantUiState
import kotlinx.coroutines.flow.StateFlow

class AssistantViewModel : ViewModel() {
  val uiState: StateFlow<AssistantUiState> = AssistantRepository.state

  fun refreshPermissions(context: Context) {
    AssistantRepository.init(context)
  }

  fun startAssistant() {
    AssistantRepository.startMonitoring()
  }

  fun stopAssistant() {
    AssistantRepository.stopMonitoring()
  }

  fun resetCounter() {
    AssistantRepository.resetCompletedLikes()
  }

  fun updatePackageFilter(filter: String) {
    AssistantRepository.updatePackageFilter(filter)
  }

  fun clearLogs() {
    AssistantRepository.clearLogs()
  }
}
