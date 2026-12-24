package com.netnegahban.app.ui.ping

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.netnegahban.app.core.ffi.CancelHandle
import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.core.model.PingProgressData
import com.netnegahban.app.core.model.PingResultData
import com.netnegahban.app.core.model.PingRunOutcome
import com.netnegahban.app.core.model.PingSessionConfig
import com.netnegahban.app.core.model.PingTarget
import com.netnegahban.app.core.model.PingValidation
import com.netnegahban.app.core.model.TargetError
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface PingUiState {
    data class PreTest(
        val target: PingTarget? = null,
        val customHost: String = "",
        val customError: TargetError? = null,
    ) : PingUiState

    data class Running(
        val target: PingTarget,
        val progress: PingProgressData? = null,
        val liveRtts: List<Float> = emptyList(),
    ) : PingUiState

    data class Result(val target: PingTarget, val result: PingResultData) : PingUiState
    data class Failed(val target: PingTarget, val code: Int, val errorKey: String) : PingUiState
}

class PingViewModel(application: Application) : AndroidViewModel(application) {
    private val _state = MutableStateFlow<PingUiState>(PingUiState.PreTest())
    val state: StateFlow<PingUiState> = _state.asStateFlow()
    private var job: Job? = null
    private var handle: CancelHandle? = null

    fun selectTarget(target: PingTarget) {
        _state.value = PingUiState.PreTest(target = target)
    }

    fun updateCustomHost(value: String) {
        val current = _state.value as? PingUiState.PreTest ?: return
        _state.value = current.copy(
            target = current.target?.takeIf { it.id != "custom" },
            customHost = value.take(253),
            customError = null,
        )
    }

    fun start(target: PingTarget) {
        if (job?.isActive == true) return
        val config = PingSessionConfig(
            targetLabel = target.id,
            host = target.host,
            port = target.port,
            count = 10,
            intervalMs = 500,
            timeoutMs = 1_000,
            preferUdp = target.preferUdp,
        )
        _state.value = PingUiState.Running(target = target)
        job = viewModelScope.launch {
            val h = CoreFacade.createCancelHandle()
            handle = h
            val outcome = CoreFacade.runPingSession(
                config = config,
                onProgress = { p ->
                    val current = _state.value
                    if (current is PingUiState.Running) {
                        val next = current.liveRtts + ((p.rttUs ?: 0L) / 1000.0).toFloat()
                        _state.value = current.copy(
                            progress = p,
                            liveRtts = if (next.size > 60) next.takeLast(60) else next,
                        )
                    }
                },
                handle = h,
            )
            handle = null
            _state.value = when (outcome) {
                is PingRunOutcome.Completed -> PingUiState.Result(target, outcome.result)
                is PingRunOutcome.Cancelled -> PingUiState.PreTest(target = target)
                is PingRunOutcome.Failed -> PingUiState.Failed(target, outcome.code, outcome.i18nKey)
            }
        }
    }

    fun startCustom() {
        val current = _state.value as? PingUiState.PreTest ?: return
        val error = PingValidation.validateHost(current.customHost)
        if (error != null) {
            _state.value = current.copy(customError = error)
            return
        }
        start(PingTarget("custom", current.customHost.trim(), 443, false))
    }

    fun cancel() {
        handle?.cancel()
    }

    fun reset() {
        val target = when (val s = _state.value) {
            is PingUiState.PreTest -> s.target
            is PingUiState.Running -> s.target
            is PingUiState.Result -> s.target
            is PingUiState.Failed -> s.target
        }
        handle?.cancel()
        handle = null
        _state.value = PingUiState.PreTest(target = target)
    }

    override fun onCleared() {
        handle?.cancel()
        super.onCleared()
    }
}
