package com.netnegahban.app.ui.speed

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.netnegahban.app.core.data.SpeedHistorySkeleton
import com.netnegahban.app.widget.WidgetUpdateBus
import com.netnegahban.app.core.ffi.CancelHandle
import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.core.ffi.SpeedRunOutcome
import com.netnegahban.app.core.model.SpeedModeOption
import com.netnegahban.app.core.model.SpeedRunConfig
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SpeedViewModel(application: Application) : AndroidViewModel(application) {
    private val historyStore = SpeedHistorySkeleton(application.applicationContext)
    private val _state = MutableStateFlow<SpeedUiState>(SpeedUiState.PreTest())
    val state: StateFlow<SpeedUiState> = _state.asStateFlow()

    private var runJob: Job? = null
    private var cancelHandle: CancelHandle? = null

    fun selectMode(mode: SpeedModeOption) {
        _state.update { current ->
            if (current is SpeedUiState.PreTest) current.copy(mode = mode) else current
        }
    }

    fun start() {
        val pre = _state.value as? SpeedUiState.PreTest ?: return
        if (runJob?.isActive == true) return
        val mode = pre.mode
        val config = SpeedRunConfig(
            serverId = pre.serverId,
            mode = mode,
            maxConnections = 4,
            phaseTimeoutMs = 15_000L,
            meteredConfirmed = true,
        )
        _state.value = SpeedUiState.Running(mode = mode)
        runJob = viewModelScope.launch {
            val handle = CoreFacade.createCancelHandle()
            cancelHandle = handle
            val outcome = CoreFacade.runSpeedTest(
                config = config,
                onProgress = { progress ->
                    _state.update { current ->
                        if (current is SpeedUiState.Running) {
                            val next = current.history + (progress.instantBps / 1_000_000.0).toFloat()
                            current.copy(
                                progress = progress,
                                history = if (next.size > 120) next.takeLast(120) else next,
                            )
                        } else {
                            current
                        }
                    }
                },
                handle = handle,
            )
            cancelHandle = null
            when (outcome) {
                is SpeedRunOutcome.Completed -> {
                    runCatching { historyStore.append(outcome.result) }
                    WidgetUpdateBus.requestRefresh(getApplication(), force = true)
                    _state.value = SpeedUiState.Result(
                        mode = mode,
                        result = outcome.result,
                        verdict = SpeedVerdicts.verdictForBps(outcome.result.downloadBps),
                    )
                }
                is SpeedRunOutcome.Cancelled -> {
                    _state.value = SpeedUiState.Partial(mode = mode, partialBps = outcome.partialBps)
                }
                is SpeedRunOutcome.Failed -> {
                    _state.value = SpeedUiState.Failed(
                        mode = mode,
                        code = outcome.code,
                        errorKey = outcome.i18nKey,
                    )
                }
            }
        }
    }

    fun cancel() {
        cancelHandle?.cancel()
    }

    fun resetToPreTest() {
        val mode = when (val current = _state.value) {
            is SpeedUiState.PreTest -> current.mode
            is SpeedUiState.Running -> current.mode
            is SpeedUiState.Result -> current.mode
            is SpeedUiState.Partial -> current.mode
            is SpeedUiState.Failed -> current.mode
        }
        cancelHandle?.cancel()
        cancelHandle = null
        _state.value = SpeedUiState.PreTest(mode = mode)
    }

    override fun onCleared() {
        cancelHandle?.cancel()
        super.onCleared()
    }
}
