package com.sysgas.app.presentation.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sysgas.app.core.AppContainer
import com.sysgas.app.core.runCatchingCancellable
import com.sysgas.app.core.toUserMessage
import com.sysgas.app.data.repository.PassportRepository
import com.sysgas.app.domain.model.PassportData
import com.sysgas.app.domain.model.extractCylinderCode
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ScanResult {
    data object Idle : ScanResult
    data class Searching(val code: String) : ScanResult
    data class Found(val passport: PassportData) : ScanResult
    data class NotFound(val code: String) : ScanResult
    data class Failed(val code: String, val message: String) : ScanResult
}

data class ScannerUiState(
    val manualCode: String = "",
    val result: ScanResult = ScanResult.Idle,
)

class ScannerViewModel(
    private val repository: PassportRepository = AppContainer.passportRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScannerUiState())
    val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()
    private var lookup: Job? = null

    fun onManualCodeChange(value: String) = _uiState.update { it.copy(manualCode = value.take(80)) }

    /** La cámara entrega el mismo QR muchas veces por segundo: solo se busca si es un código nuevo. */
    fun onQrDetected(raw: String) {
        val code = extractCylinderCode(raw)
        val current = _uiState.value.result
        val sameCode = when (current) {
            is ScanResult.Searching -> current.code == code
            is ScanResult.Found -> current.passport.cylinderCode == code
            is ScanResult.NotFound -> current.code == code
            else -> false
        }
        if (!sameCode) search(code)
    }

    fun searchManual() {
        val code = _uiState.value.manualCode.trim()
        if (code.isNotEmpty()) search(extractCylinderCode(code))
    }

    fun retry() {
        (_uiState.value.result as? ScanResult.Failed)?.let { search(it.code) }
    }

    fun clear() {
        lookup?.cancel()
        _uiState.update { it.copy(result = ScanResult.Idle) }
    }

    private fun search(code: String) {
        lookup?.cancel()
        _uiState.update { it.copy(result = ScanResult.Searching(code)) }
        lookup = viewModelScope.launch {
            val result = runCatchingCancellable { repository.getPassport(code) }
            _uiState.update {
                it.copy(
                    result = result.fold(
                        onSuccess = { found -> if (found != null) ScanResult.Found(found) else ScanResult.NotFound(code) },
                        onFailure = { e -> ScanResult.Failed(code, e.toUserMessage("No pudimos consultar el pasaporte.")) },
                    ),
                )
            }
        }
    }
}
