package com.kinetra.app.ui.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kinetra.app.community.model.AiAnalysisRequest
import com.kinetra.app.community.model.AiFitnessAnalysisDto
import com.kinetra.app.community.model.AiHistoryItemDto
import com.kinetra.app.community.model.CyclingDemoDto
import com.kinetra.app.data.RetrofitClient
import com.kinetra.app.data.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject

data class AiIntelligenceUiState(
    val selectedType: String = "comprehensive",
    val isLoadingHistory: Boolean = false,
    val isGenerating: Boolean = false,
    val currentAnalysis: AiFitnessAnalysisDto? = null,
    val history: List<AiHistoryItemDto> = emptyList(),
    val lastGeneratedAt: String? = null,
    val isCached: Boolean = false,
    val showCyclingDemo: Boolean = false,
    val isLoadingDemo: Boolean = false,
    val cyclingDemo: CyclingDemoDto? = null,
    val errorMessage: String? = null
)

class AiIntelligenceViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(AiIntelligenceUiState())
    val uiState: StateFlow<AiIntelligenceUiState> = _uiState.asStateFlow()

    fun selectType(type: String) {
        _uiState.update { it.copy(selectedType = type) }
    }

    fun selectHistoryItem(item: AiHistoryItemDto) {
        _uiState.update {
            it.copy(
                currentAnalysis = item.analysis,
                lastGeneratedAt = item.created_at,
                isCached = true,
                errorMessage = null
            )
        }
    }

    fun loadHistory() {
        if (!SessionManager.isAuthenticated()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingHistory = true, errorMessage = null) }
            try {
                val resp = RetrofitClient.communityApi.getAiAnalysisHistory()
                val body = resp.body()
                if (resp.isSuccessful && body != null && body.success) {
                    _uiState.update {
                        it.copy(
                            isLoadingHistory = false,
                            currentAnalysis = body.latest ?: it.currentAnalysis,
                            lastGeneratedAt = body.latest_created_at ?: body.latest?.generated_at,
                            history = body.history,
                            errorMessage = null
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoadingHistory = false) }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingHistory = false,
                        errorMessage = e.localizedMessage ?: "Unable to load previous AI analyses."
                    )
                }
            }
        }
    }

    fun generateAnalysis(forceRefresh: Boolean = false) {
        if (!SessionManager.isAuthenticated()) {
            _uiState.update { it.copy(errorMessage = "Please sign in to generate AI fitness insights.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isGenerating = true, errorMessage = null) }
            try {
                val resp = RetrofitClient.communityApi.generateAiAnalysis(
                    AiAnalysisRequest(
                        analysis_type = _uiState.value.selectedType,
                        force_refresh = forceRefresh
                    )
                )
                val body = resp.body()
                if (resp.isSuccessful && body != null && body.success && body.analysis != null) {
                    _uiState.update {
                        it.copy(
                            isGenerating = false,
                            currentAnalysis = body.analysis,
                            history = body.history,
                            lastGeneratedAt = body.analysis.generated_at,
                            isCached = body.cached,
                            errorMessage = null
                        )
                    }
                } else {
                    val errText = try {
                        val raw = resp.errorBody()?.string()
                        if (!raw.isNullOrBlank()) JSONObject(raw).optString("message", "AI analysis unavailable.") else "AI analysis unavailable."
                    } catch (_: Exception) {
                        body?.message ?: "AI analysis unavailable (${resp.code()})."
                    }
                    _uiState.update {
                        it.copy(isGenerating = false, errorMessage = errText)
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        errorMessage = e.localizedMessage ?: "Unable to reach KINETRA AI backend."
                    )
                }
            }
        }
    }

    fun openCyclingDemo() {
        _uiState.update { it.copy(showCyclingDemo = true, errorMessage = null) }
        if (_uiState.value.cyclingDemo != null) return
        if (!SessionManager.isAuthenticated()) {
            _uiState.update { it.copy(errorMessage = "Please sign in to load Cycling Demo Analysis.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingDemo = true, errorMessage = null) }
            try {
                val resp = RetrofitClient.communityApi.getCyclingDemoAnalysis()
                val body = resp.body()
                if (resp.isSuccessful && body != null && body.success && body.demo != null) {
                    _uiState.update {
                        it.copy(isLoadingDemo = false, cyclingDemo = body.demo, errorMessage = null)
                    }
                } else {
                    val errText = try {
                        val raw = resp.errorBody()?.string()
                        if (!raw.isNullOrBlank()) JSONObject(raw).optString("message", "Cycling demo unavailable.") else "Cycling demo unavailable."
                    } catch (_: Exception) {
                        body?.message ?: "Cycling demo unavailable (${resp.code()})."
                    }
                    _uiState.update { it.copy(isLoadingDemo = false, errorMessage = errText) }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingDemo = false,
                        errorMessage = e.localizedMessage ?: "Unable to reach KINETRA AI backend."
                    )
                }
            }
        }
    }

    fun closeCyclingDemo() {
        _uiState.update { it.copy(showCyclingDemo = false, errorMessage = null) }
    }
}
