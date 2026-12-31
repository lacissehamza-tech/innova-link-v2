package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.i18n.AppLanguage
import com.example.data.remote.AiAssistantTask
import com.example.data.remote.AiRepository
import com.example.data.remote.AiStreamChunk
import com.example.data.remote.StructuredIdeaAnalysis
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "AiAssistantVM"

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String) : AiUiState
    data class TextSuccess(val text: String) : AiUiState
    data class StructuredSuccess(val analysis: StructuredIdeaAnalysis) : AiUiState
    data class Error(val message: String) : AiUiState
}

class AiAssistantViewModel(
    private val aiRepository: AiRepository = AiRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    fun runStructuredOrganizer(ideaInput: String, language: AppLanguage) {
        if (ideaInput.isBlank()) return
        viewModelScope.launch {
            _uiState.value = AiUiState.Loading
            try {
                val analysis = aiRepository.analyzeStructuredIdea(ideaInput, language)
                _uiState.value = AiUiState.StructuredSuccess(analysis)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Structured AI analysis timed out", e)
                _uiState.value = AiUiState.Error("AI request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Structured AI analysis failed", e)
                _uiState.value = AiUiState.Error(e.localizedMessage ?: "AI analysis failed.")
            }
        }
    }

    fun runStreamingTask(task: AiAssistantTask, ideaInput: String, language: AppLanguage) {
        if (ideaInput.isBlank()) return
        viewModelScope.launch {
            _uiState.value = AiUiState.Loading
            try {
                var finalResult = ""
                aiRepository.streamTaskResponse(task, ideaInput, language).collect { chunk ->
                    when (chunk) {
                        is AiStreamChunk.Delta -> {
                            _uiState.value = AiUiState.Streaming(chunk.accumulatedText)
                        }
                        is AiStreamChunk.Completed -> {
                            finalResult = chunk.fullText
                        }
                    }
                }
                if (finalResult.isNotBlank()) {
                    _uiState.value = AiUiState.TextSuccess(finalResult)
                } else {
                    _uiState.value = AiUiState.Error("AI returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Streaming AI task timed out", e)
                _uiState.value = AiUiState.Error("AI request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Streaming AI task failed", e)
                _uiState.value = AiUiState.Error(e.localizedMessage ?: "AI request failed.")
            }
        }
    }

    fun resetState() {
        _uiState.value = AiUiState.Idle
    }
}
