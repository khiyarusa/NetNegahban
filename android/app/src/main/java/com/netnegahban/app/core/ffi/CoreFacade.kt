package com.netnegahban.app.core.ffi

import uniffi.netnegahban_core.CoreException
import uniffi.netnegahban_core.CoreConfig
import uniffi.netnegahban_core.LogLevel
import uniffi.netnegahban_core.coreVersion
import uniffi.netnegahban_core.ffiSchemaVersion
import uniffi.netnegahban_core.initCore

/** Result mapped at the single FFI boundary; UI never sees raw Rust/JNA exception text. */
sealed interface CoreResult<out T> {
    data class Ok<T>(val value: T) : CoreResult<T>
    data class Err(val code: Int, val i18nKey: String) : CoreResult<Nothing>
}

/** Handle over the Rust cancellation token; UI never touches generated UniFFI types. */
class CancelHandle internal constructor(internal val token: uniffi.netnegahban_core.CancelToken) {
    fun cancel() {
        runCatching { CoreFacade.cancelToken(token) }
    }
}

sealed interface SpeedRunOutcome {
    data class Completed(val result: com.netnegahban.app.core.model.SpeedResult) : SpeedRunOutcome
    data class Cancelled(val partialBps: Long?) : SpeedRunOutcome
    data class Failed(val code: Int, val i18nKey: String) : SpeedRunOutcome
}

object CoreFacade {
    const val EXPECTED_SCHEMA_VERSION: Int = 1

    fun coreVersion(): CoreResult<String> = try {
        CoreResult.Ok(uniffi.netnegahban_core.coreVersion())
    } catch (e: CoreException) {
        mapError(e)
    } catch (_: Throwable) {
        CoreResult.Err(1099, "error.internal")
    }

    fun schemaVersion(): CoreResult<Int> = try {
        CoreResult.Ok(ffiSchemaVersion().toInt())
    } catch (e: CoreException) {
        mapError(e)
    } catch (_: Throwable) {
        CoreResult.Err(1099, "error.native_load")
    }

    fun initialize(weakPhoneMode: Boolean = false): CoreResult<Unit> = try {
        initCore(
            CoreConfig(
                logLevel = LogLevel.WARN,
                workerThreads = 0u,
                weakPhoneMode = weakPhoneMode,
                dataSaver = false,
            ),
        )
        CoreResult.Ok(Unit)
    } catch (e: CoreException) {
        mapError(e)
    } catch (_: Throwable) {
        CoreResult.Err(1099, "error.native_load")
    }

    fun createCancelHandle(): CancelHandle = CancelHandle(uniffi.netnegahban_core.CancelToken())

    internal fun cancelToken(token: uniffi.netnegahban_core.CancelToken) {
        uniffi.netnegahban_core.cancel(token)
    }

    fun listServers(): List<com.netnegahban.app.core.model.SpeedServer> = runCatching {
        uniffi.netnegahban_core.listServers().map {
            com.netnegahban.app.core.model.SpeedServer(
                id = it.id,
                nameKey = it.nameKey,
                city = it.city,
                host = it.host,
                protocol = it.protocol,
                tls = it.tls,
            )
        }
    }.getOrDefault(emptyList())

    suspend fun runSpeedTest(
        config: com.netnegahban.app.core.model.SpeedRunConfig,
        onProgress: (com.netnegahban.app.core.model.SpeedProgress) -> Unit,
        handle: CancelHandle,
    ): SpeedRunOutcome = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val partial = java.util.concurrent.atomic.AtomicReference<Long?>(null)
        val mappedMode = when (config.mode) {
            com.netnegahban.app.core.model.SpeedModeOption.LOW ->
                uniffi.netnegahban_core.SpeedModeFfi.LOW_DATA
            com.netnegahban.app.core.model.SpeedModeOption.NORMAL ->
                uniffi.netnegahban_core.SpeedModeFfi.NORMAL
            com.netnegahban.app.core.model.SpeedModeOption.FULL ->
                uniffi.netnegahban_core.SpeedModeFfi.FULL
        }
        val mappedConfig = uniffi.netnegahban_core.FullSpeedTestConfig(
            serverId = config.serverId,
            mode = mappedMode,
            maxConnections = config.maxConnections.coerceIn(1, 8).toUInt(),
            phaseTimeoutMs = config.phaseTimeoutMs.coerceIn(5_000, 60_000).toULong(),
            meteredConfirmed = config.meteredConfirmed,
        )
        val sink = object : uniffi.netnegahban_core.ProgressSink {
            override fun onProgress(snapshot: uniffi.netnegahban_core.ProgressSnapshot) {
                val partialValue = snapshot.partialBps?.toLong()
                if (partialValue != null) partial.set(partialValue)
                runCatching {
                    onProgress(
                        com.netnegahban.app.core.model.SpeedProgress(
                            phase = when (snapshot.phase) {
                                uniffi.netnegahban_core.Phase.SELECTING_SERVER ->
                                    com.netnegahban.app.core.model.SpeedPhaseOption.SELECTING_SERVER
                                uniffi.netnegahban_core.Phase.PING ->
                                    com.netnegahban.app.core.model.SpeedPhaseOption.PING
                                uniffi.netnegahban_core.Phase.DOWNLOAD ->
                                    com.netnegahban.app.core.model.SpeedPhaseOption.DOWNLOAD
                                uniffi.netnegahban_core.Phase.UPLOAD ->
                                    com.netnegahban.app.core.model.SpeedPhaseOption.UPLOAD
                                uniffi.netnegahban_core.Phase.FINISHING ->
                                    com.netnegahban.app.core.model.SpeedPhaseOption.FINISHING
                            },
                            elapsedMs = snapshot.elapsedMs.toLong(),
                            instantBps = snapshot.instantBps.toLong(),
                            bytesSoFar = snapshot.bytesSoFar.toLong(),
                            connectionsActive = snapshot.connectionsActive.toInt(),
                            dataCapBytes = snapshot.dataCapBytes.toLong(),
                            partialBps = partialValue,
                            loadedPingUs = snapshot.loadedPingUs?.toLong(),
                        ),
                    )
                }
            }
        }
        try {
            val result = uniffi.netnegahban_core.runFullSpeedTest(mappedConfig, sink, handle.token)
            SpeedRunOutcome.Completed(
                com.netnegahban.app.core.model.SpeedResult(
                    serverId = result.serverId,
                    serverCity = result.serverCity,
                    downloadBps = result.downloadBps.toLong(),
                    samples = result.downloadSamples.toInt(),
                    bytesUsed = result.bytesUsed.toLong(),
                    durationMs = result.durationMs.toLong(),
                    confidence = when (result.confidence) {
                        uniffi.netnegahban_core.ConfidenceFfi.HIGH ->
                            com.netnegahban.app.core.model.ResultConfidence.HIGH
                        uniffi.netnegahban_core.ConfidenceFfi.MEDIUM ->
                            com.netnegahban.app.core.model.ResultConfidence.MEDIUM
                        uniffi.netnegahban_core.ConfidenceFfi.LOW ->
                            com.netnegahban.app.core.model.ResultConfidence.LOW
                    },
                    connectionsPeak = result.connectionsPeak.toInt(),
                    uploadBps = result.uploadBps?.toLong(),
                    uploadSamples = result.uploadSamples.toInt(),
                    uploadBytes = result.uploadBytes.toLong(),
                    uploadFailed = result.uploadFailed,
                    idlePingUs = result.idlePingUs?.toLong(),
                    loadedDownUs = result.loadedDownUs?.toLong(),
                    loadedUpUs = result.loadedUpUs?.toLong(),
                    bloatDeltaUs = result.bloatDeltaUs?.toLong(),
                    grade = result.grade?.let { g ->
                        when (g) {
                            uniffi.netnegahban_core.BufferbloatGradeFfi.A ->
                                com.netnegahban.app.core.model.BufferbloatGrade.A
                            uniffi.netnegahban_core.BufferbloatGradeFfi.B ->
                                com.netnegahban.app.core.model.BufferbloatGrade.B
                            uniffi.netnegahban_core.BufferbloatGradeFfi.C ->
                                com.netnegahban.app.core.model.BufferbloatGrade.C
                            uniffi.netnegahban_core.BufferbloatGradeFfi.D ->
                                com.netnegahban.app.core.model.BufferbloatGrade.D
                            uniffi.netnegahban_core.BufferbloatGradeFfi.E ->
                                com.netnegahban.app.core.model.BufferbloatGrade.E
                            uniffi.netnegahban_core.BufferbloatGradeFfi.F ->
                                com.netnegahban.app.core.model.BufferbloatGrade.F
                        }
                    },
                ),
            )
        } catch (e: CoreException) {
            if (e is CoreException.Cancelled) {
                SpeedRunOutcome.Cancelled(partial.get())
            } else {
                val mapped = mapError(e)
                SpeedRunOutcome.Failed(mapped.code, mapped.i18nKey)
            }
        } catch (_: Throwable) {
            SpeedRunOutcome.Failed(1099, "error.native_load")
        }
    }

    suspend fun runPingSession(
        config: com.netnegahban.app.core.model.PingSessionConfig,
        onProgress: (com.netnegahban.app.core.model.PingProgressData) -> Unit,
        handle: CancelHandle,
    ): com.netnegahban.app.core.model.PingRunOutcome =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val sink = object : uniffi.netnegahban_core.PingProgressSink {
                override fun onPing(progress: uniffi.netnegahban_core.PingProgressFfi) {
                    runCatching {
                        onProgress(
                            com.netnegahban.app.core.model.PingProgressData(
                                seq = progress.seq.toInt(),
                                total = progress.total.toInt(),
                                rttUs = progress.rttUs?.toLong(),
                                method = mapPingMethod(progress.method),
                                received = progress.received.toInt(),
                                sent = progress.sent.toInt(),
                            ),
                        )
                    }
                }
            }
            val ffiConfig = uniffi.netnegahban_core.PingConfigFfi(
                targetLabel = config.targetLabel,
                host = config.host,
                port = config.port.coerceIn(1, 65_535).toUShort(),
                count = config.count.coerceIn(1, 120).toUInt(),
                intervalMs = config.intervalMs.coerceIn(200, 5_000).toULong(),
                timeoutMs = config.timeoutMs.coerceIn(200, 5_000).toULong(),
                preferUdp = config.preferUdp,
            )
            try {
                val r = uniffi.netnegahban_core.runPingSession(ffiConfig, sink, handle.token)
                com.netnegahban.app.core.model.PingRunOutcome.Completed(
                    com.netnegahban.app.core.model.PingResultData(
                        targetLabel = r.targetLabel,
                        host = r.host,
                        method = mapPingMethod(r.method),
                        sent = r.sent.toInt(),
                        received = r.received.toInt(),
                        lossBp = r.lossBp.toInt(),
                        minUs = r.minUs?.toLong(),
                        p50Us = r.p50Us?.toLong(),
                        p95Us = r.p95Us?.toLong(),
                        maxUs = r.maxUs?.toLong(),
                        jitterUs = r.jitterUs,
                        samples = r.samples.map {
                            com.netnegahban.app.core.model.PingSampleData(
                                seq = it.seq.toInt(),
                                rttUs = it.rttUs?.toLong(),
                            )
                        },
                    ),
                )
            } catch (e: CoreException) {
                if (e is CoreException.Cancelled) {
                    com.netnegahban.app.core.model.PingRunOutcome.Cancelled
                } else {
                    val mapped = mapError(e)
                    com.netnegahban.app.core.model.PingRunOutcome.Failed(mapped.code, mapped.i18nKey)
                }
            } catch (_: Throwable) {
                com.netnegahban.app.core.model.PingRunOutcome.Failed(1099, "error.native_load")
            }
        }

    fun rankUsageApps(
        apps: List<com.netnegahban.app.core.platform.UsageAppRaw>,
        deviceTotalBytes: Long,
        medianAppBytes: Long,
    ): com.netnegahban.app.core.model.UsageSummaryData? = runCatching {
        val summary = uniffi.netnegahban_core.rankUsageApps(
            apps.map {
                uniffi.netnegahban_core.UsageAppFfi(
                    packageName = it.packageName,
                    totalBytes = it.totalBytes.coerceAtLeast(0).toULong(),
                    foregroundBytes = it.foregroundBytes.coerceAtLeast(0).toULong(),
                    backgroundBytes = it.backgroundBytes.coerceAtLeast(0).toULong(),
                )
            },
            deviceTotalBytes.coerceAtLeast(0).toULong(),
            medianAppBytes.coerceAtLeast(0).toULong(),
        )
        com.netnegahban.app.core.model.UsageSummaryData(
            appsTotalBytes = summary.appsTotalBytes.toLong(),
            deviceTotalBytes = summary.deviceTotalBytes.toLong(),
            reconciliationDiffBytes = summary.reconciliationDiffBytes,
            ranked = summary.ranked.map {
                com.netnegahban.app.core.model.RankedAppData(
                    packageName = it.packageName,
                    totalBytes = it.totalBytes.toLong(),
                    foregroundBytes = it.foregroundBytes.toLong(),
                    backgroundBytes = it.backgroundBytes.toLong(),
                    shareBp = it.shareBp.toInt(),
                    rank = it.rank.toInt(),
                    spike = it.spike,
                )
            },
        )
    }.getOrNull()

    fun listResolvers(): List<com.netnegahban.app.core.model.ResolverInfoData> = runCatching {
        uniffi.netnegahban_core.listResolvers().map {
            com.netnegahban.app.core.model.ResolverInfoData(
                id = it.id,
                nameKey = it.nameKey,
                purposeKey = it.purposeKey,
                privacyKey = it.privacyKey,
                address = it.address,
                protocol = it.protocol,
            )
        }
    }.getOrDefault(emptyList())

    suspend fun runDnsBenchmark(
        resolverIds: List<String>,
        handle: CancelHandle,
    ): com.netnegahban.app.core.model.DnsRunOutcome =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val config = uniffi.netnegahban_core.DnsConfigFfi(
                resolverIds = resolverIds,
                rounds = 3u,
                timeoutMs = 1_200uL,
            )
            try {
                val results = uniffi.netnegahban_core.runDnsBenchmark(config, handle.token)
                com.netnegahban.app.core.model.DnsRunOutcome.Completed(
                    results.map {
                        com.netnegahban.app.core.model.DnsResolverResultData(
                            resolverId = it.resolverId,
                            method = when (it.method) {
                                uniffi.netnegahban_core.DnsMethodFfi.UDP ->
                                    com.netnegahban.app.core.model.DnsMethodOption.UDP
                                uniffi.netnegahban_core.DnsMethodFfi.TCP_FALLBACK ->
                                    com.netnegahban.app.core.model.DnsMethodOption.TCP_FALLBACK
                                uniffi.netnegahban_core.DnsMethodFfi.SKIPPED ->
                                    com.netnegahban.app.core.model.DnsMethodOption.SKIPPED
                            },
                            medianUs = it.medianUs?.toLong(),
                            worstUs = it.worstUs?.toLong(),
                            successes = it.successes.toInt(),
                            failures = it.failures.toInt(),
                            hijackSuspected = it.hijackSuspected,
                            skippedReason = it.skippedReason,
                        )
                    },
                )
            } catch (e: CoreException) {
                if (e is CoreException.Cancelled) {
                    com.netnegahban.app.core.model.DnsRunOutcome.Cancelled
                } else {
                    val mapped = mapError(e)
                    com.netnegahban.app.core.model.DnsRunOutcome.Failed(mapped.code, mapped.i18nKey)
                }
            } catch (_: Throwable) {
                com.netnegahban.app.core.model.DnsRunOutcome.Failed(1099, "error.native_load")
            }
        }

    private fun mapPingMethod(m: uniffi.netnegahban_core.ProbeMethodFfi): com.netnegahban.app.core.model.PingMethod =
        when (m) {
            uniffi.netnegahban_core.ProbeMethodFfi.ICMP -> com.netnegahban.app.core.model.PingMethod.ICMP
            uniffi.netnegahban_core.ProbeMethodFfi.UDP_ECHO -> com.netnegahban.app.core.model.PingMethod.UDP_ECHO
            uniffi.netnegahban_core.ProbeMethodFfi.TCP_CONNECT -> com.netnegahban.app.core.model.PingMethod.TCP_CONNECT
        }

    fun mapError(e: CoreException): CoreResult.Err = when (e) {
        is CoreException.Cancelled -> CoreResult.Err(1000, "error.cancelled")
        is CoreException.InvalidInput -> CoreResult.Err(1001, "error.invalid_input")
        is CoreException.NoNetwork -> CoreResult.Err(1002, "error.no_network")
        is CoreException.DnsFailure -> CoreResult.Err(1003, "error.dns_failure")
        is CoreException.Timeout -> CoreResult.Err(1004, "error.timeout")
        is CoreException.ServerUnreachable -> CoreResult.Err(1005, "error.server_unreachable")
        is CoreException.ServerRefused -> CoreResult.Err(1006, "error.server_refused")
        is CoreException.CaptivePortalSuspected -> CoreResult.Err(1007, "error.captive_portal")
        is CoreException.PermissionMissing -> CoreResult.Err(1008, "error.permission_missing")
        is CoreException.Unsupported -> CoreResult.Err(1009, "error.unsupported")
        is CoreException.RateLimitedLocal -> CoreResult.Err(1010, "error.rate_limited_local")
        is CoreException.ImportNotBundle -> CoreResult.Err(1011, "error.import_not_bundle")
        is CoreException.ImportNewerVersion -> CoreResult.Err(1012, "error.import_newer_version")
        is CoreException.ImportCorrupt -> CoreResult.Err(1013, "error.import_corrupt")
        is CoreException.ImportTooLarge -> CoreResult.Err(1014, "error.import_too_large")
        is CoreException.Internal -> CoreResult.Err(1099, "error.internal")
    }

    fun planPresets(): List<com.netnegahban.app.core.model.PlanPresetData> = try {
        uniffi.netnegahban_core.listPlanPresets().map { p ->
            com.netnegahban.app.core.model.PlanPresetData(
                id = p.id,
                nameKey = p.nameKey,
                templateVolumeBytes = p.templateVolumeBytes.toLong(),
                templatePeriodDays = p.templatePeriodDays.toInt(),
                nightStartHour = p.nightStartHour.toInt(),
                nightEndHour = p.nightEndHour.toInt(),
                nightVolumeBytes = p.nightVolumeBytes.toLong(),
                guidanceKey = p.guidanceKey,
            )
        }
    } catch (_: Throwable) {
        emptyList()
    }

    fun computePlanStatus(
        draft: com.netnegahban.app.core.model.PlanDraft,
        todayYear: Int,
        todayMonth: Int,
        todayDay: Int,
    ): com.netnegahban.app.core.model.PlanStatusData? = try {
        val s = uniffi.netnegahban_core.computePlanStatus(
            uniffi.netnegahban_core.PlanInputFfi(
                volumeBytes = draft.volumeBytes.toULong(),
                rolloverBytes = draft.rolloverBytes.toULong(),
                rolloverCapBytes = draft.rolloverCapBytes.toULong(),
                usedBytes = draft.usedBytes.toULong(),
                manualOffsetBytes = draft.manualOffsetBytes,
                periodDays = draft.periodDays.toUShort(),
                elapsedDays = draft.elapsedDays.toUShort(),
                nightVolumeBytes = draft.nightVolumeBytes.toULong(),
                nightUsedBytes = draft.nightUsedBytes.toULong(),
            ),
            todayYear,
            todayMonth.toUByte(),
            todayDay.toUByte(),
        )
        com.netnegahban.app.core.model.PlanStatusData(
            effectiveVolumeBytes = s.effectiveVolumeBytes.toLong(),
            effectiveUsedBytes = s.effectiveUsedBytes.toLong(),
            remainingBytes = s.remainingBytes.toLong(),
            daysLeft = s.daysLeft.toInt(),
            dailyPaceBytes = s.dailyPaceBytes.toLong(),
            predictedDaysToEmpty = s.predictedDaysToEmpty.toInt(),
            requiredDailyBytes = s.requiredDailyBytes.toLong(),
            exhausted = s.exhausted,
            predictedEndYear = s.predictedEndYear,
            predictedEndMonth = s.predictedEndMonth.toInt(),
            predictedEndDay = s.predictedEndDay.toInt(),
        )
    } catch (_: Throwable) {
        null
    }

    fun evaluatePlanWarnings(
        draft: com.netnegahban.app.core.model.PlanDraft,
        todayYear: Int,
        todayMonth: Int,
        todayDay: Int,
        planKey: String,
        enabled: Boolean,
        thresholds: List<Int>,
        paceWarning: Boolean,
        quietStartHour: Int,
        quietEndHour: Int,
        alreadyWarned: List<Int>,
        paceWarned: Boolean,
        nowHour: Int,
    ): com.netnegahban.app.core.model.PlanWarningsData? = try {
        val out = uniffi.netnegahban_core.evaluatePlanWarnings(
            uniffi.netnegahban_core.PlanInputFfi(
                volumeBytes = draft.volumeBytes.coerceAtLeast(0).toULong(),
                rolloverBytes = draft.rolloverBytes.coerceAtLeast(0).toULong(),
                rolloverCapBytes = draft.rolloverCapBytes.coerceAtLeast(0).toULong(),
                usedBytes = draft.usedBytes.coerceAtLeast(0).toULong(),
                manualOffsetBytes = draft.manualOffsetBytes,
                periodDays = draft.periodDays.coerceIn(1, 400).toUShort(),
                elapsedDays = draft.elapsedDays.coerceIn(0, draft.periodDays.coerceIn(1, 400)).toUShort(),
                nightVolumeBytes = draft.nightVolumeBytes.coerceAtLeast(0).toULong(),
                nightUsedBytes = draft.nightUsedBytes.coerceAtLeast(0).toULong(),
            ),
            todayYear,
            todayMonth.toUByte(),
            todayDay.toUByte(),
            planKey,
            enabled,
            thresholds.map { it.toUInt() },
            paceWarning,
            quietStartHour.coerceIn(0, 23).toUByte(),
            quietEndHour.coerceIn(0, 23).toUByte(),
            alreadyWarned.map { it.toUInt() },
            paceWarned,
            nowHour.coerceIn(0, 23).toUByte(),
        )
        com.netnegahban.app.core.model.PlanWarningsData(
            events = out.events.map { e ->
                com.netnegahban.app.core.model.PlanWarningEventData(
                    id = e.id,
                    kind = e.kind,
                    thresholdPercent = e.thresholdPercent.toInt(),
                    deliverNotification = e.deliverNotification,
                    quietSuppressed = e.quietSuppressed,
                    critical = e.critical,
                )
            },
            newThresholds = out.newThresholds.map { it.toInt() },
            paceFired = out.paceFired,
        )
    } catch (_: Throwable) {
        null
    }

    fun aggregateSeriesBuckets(values: List<Long>, bucketDays: Int): List<Long> = try {
        uniffi.netnegahban_core.aggregateSeriesBuckets(
            values.map { it.coerceAtLeast(0L).toULong() },
            bucketDays.coerceIn(1, 400).toUInt(),
        ).map { it.toLong() }
    } catch (_: Throwable) {
        values
    }

    fun downsampleSeries(values: List<Long>, maxPoints: Int): List<Long> = try {
        uniffi.netnegahban_core.downsampleSeries(
            values.map { it.coerceAtLeast(0L).toULong() },
            maxPoints.coerceIn(1, 2000).toUInt(),
        ).map { it.toLong() }
    } catch (_: Throwable) {
        values.take(maxPoints.coerceAtLeast(1))
    }

    fun seriesTrendPercent(previous: Double, current: Double): Double? = try {
        uniffi.netnegahban_core.seriesTrendPercent(previous, current)
    } catch (_: Throwable) {
        null
    }

    fun diagnoseNetwork(input: com.netnegahban.app.core.model.DiagnosisInputData): com.netnegahban.app.core.model.DiagnosisReportData? = try {
        val out = uniffi.netnegahban_core.diagnoseNetwork(
            uniffi.netnegahban_core.DiagnosisInputFfi(
                transport = input.transport,
                validated = input.validated,
                captivePortal = input.captivePortal,
                vpn = input.vpn,
                roaming = input.roaming,
                dataSaver = input.dataSaver,
                signalPoor = input.signalPoor,
                wifiCongested = input.wifiCongested,
                dnsFailing = input.dnsFailing,
                dnsSlow = input.dnsSlow,
                pingHighUs = input.pingHighUs?.coerceAtLeast(0)?.toULong(),
                jitterHigh = input.jitterHigh,
                packetLossBp = input.packetLossBp?.coerceIn(0, 10_000)?.toUInt(),
                backgroundConsumer = input.backgroundConsumer,
                busyHour = input.busyHour,
            ),
        )
        com.netnegahban.app.core.model.DiagnosisReportData(
            healthy = out.healthy,
            causes = out.causes.map { c ->
                com.netnegahban.app.core.model.DiagnosisCauseData(
                    causeId = c.causeId,
                    confidence = c.confidence,
                    evidence = c.evidence.map {
                        com.netnegahban.app.core.model.DiagnosisEvidenceData(it.code, it.value)
                    },
                    fixStepIds = c.fixStepIds,
                )
            },
        )
    } catch (_: Throwable) {
        null
    }

    fun computeReadinessScores(
        downloadBps: Long,
        uploadBps: Long,
        pingMs: Double,
        jitterMs: Double,
        lossBp: Int,
    ): List<com.netnegahban.app.core.model.ReadinessItemData> = try {
        uniffi.netnegahban_core.computeReadinessScores(
            downloadBps.coerceAtLeast(0).toULong(),
            uploadBps.coerceAtLeast(0).toULong(),
            pingMs,
            jitterMs,
            lossBp.coerceIn(0, 10_000).toUShort(),
        ).map {
            com.netnegahban.app.core.model.ReadinessItemData(
                id = it.id,
                score = it.score.toInt(),
                verdict = it.verdict,
                limitingFactor = it.limitingFactor,
            )
        }
    } catch (_: Throwable) {
        emptyList()
    }

    fun computeGamingScore(
        pingMs: Double,
        jitterMs: Double,
        lossBp: Int,
        spikes: Int,
        samples: Int,
    ): com.netnegahban.app.core.model.GamingScoreData? = try {
        val s = uniffi.netnegahban_core.computeGamingScore(
            pingMs,
            jitterMs,
            lossBp.coerceIn(0, 10_000).toUShort(),
            spikes.coerceAtLeast(0).toUInt(),
            samples.coerceIn(1, 100_000).toUInt(),
        )
        com.netnegahban.app.core.model.GamingScoreData(
            score = s.score.toInt(),
            band = s.band,
            pingComponent = s.pingComponent.toInt(),
            jitterComponent = s.jitterComponent.toInt(),
            lossComponent = s.lossComponent.toInt(),
            spikeComponent = s.spikeComponent.toInt(),
        )
    } catch (_: Throwable) {
        null
    }

    fun recommendNetwork(input: com.netnegahban.app.core.model.DiagnosisInputData): com.netnegahban.app.core.model.RecommendationsData? = try {
        val out = uniffi.netnegahban_core.recommendNetwork(
            uniffi.netnegahban_core.DiagnosisInputFfi(
                transport = input.transport,
                validated = input.validated,
                captivePortal = input.captivePortal,
                vpn = input.vpn,
                roaming = input.roaming,
                dataSaver = input.dataSaver,
                signalPoor = input.signalPoor,
                wifiCongested = input.wifiCongested,
                dnsFailing = input.dnsFailing,
                dnsSlow = input.dnsSlow,
                pingHighUs = input.pingHighUs?.coerceAtLeast(0)?.toULong(),
                jitterHigh = input.jitterHigh,
                packetLossBp = input.packetLossBp?.coerceIn(0, 10_000)?.toUInt(),
                backgroundConsumer = input.backgroundConsumer,
                busyHour = input.busyHour,
            ),
        )
        fun map(r: uniffi.netnegahban_core.RecommendationFfi) = com.netnegahban.app.core.model.RecommendationData(
            id = r.id,
            rationaleCauseIds = r.rationaleCauseIds,
            expectedEffect = r.expectedEffect,
            effort = r.effort,
            risk = r.risk,
            stepIds = r.stepIds,
            deepLinkKind = r.deepLinkKind,
        )
        com.netnegahban.app.core.model.RecommendationsData(
            primary = out.primary.map(::map),
            more = out.more.map(::map),
        )
    } catch (_: Throwable) {
        null
    }

    fun detectOutageEpisodes(samples: List<com.netnegahban.app.core.model.OutageSampleData>): List<com.netnegahban.app.core.model.OutageEpisodeData> = try {
        uniffi.netnegahban_core.detectOutageEpisodes(
            samples.map { s ->
                uniffi.netnegahban_core.OutageSampleFfi(
                    nowMs = s.nowMs.coerceAtLeast(0).toULong(),
                    transportNone = s.transportNone,
                    validated = s.validated,
                    captivePortal = s.captivePortal,
                    signalPoor = s.signalPoor,
                    foreground = s.foreground,
                )
            },
            30_000uL,
        ).map {
            com.netnegahban.app.core.model.OutageEpisodeData(
                id = it.id,
                kind = it.kind,
                startMs = it.startMs.toLong(),
                endMs = it.endMs?.toLong(),
                inferred = it.inferred,
            )
        }
    } catch (_: Throwable) {
        emptyList()
    }

    fun analyzeSignal(sample: com.netnegahban.app.core.model.SignalSampleData): com.netnegahban.app.core.model.SignalAnalysisData? = try {
        val out = uniffi.netnegahban_core.analyzeSignal(
            uniffi.netnegahban_core.SignalSampleFfi(
                rsrpDbm = sample.rsrpDbm,
                rsrqDb = sample.rsrqDb,
                sinrDb = sample.sinrDb,
                level = sample.level?.coerceIn(0, 4)?.toUByte(),
            ),
        )
        com.netnegahban.app.core.model.SignalAnalysisData(
            verdict = out.verdict,
            rsrpBand = out.rsrpBand,
            rsrqBand = out.rsrqBand,
            sinrBand = out.sinrBand,
            levelBand = out.levelBand,
        )
    } catch (_: Throwable) {
        null
    }

    fun analyzeWifiChannels(networks: List<com.netnegahban.app.core.model.WifiNetworkData>): com.netnegahban.app.core.model.WifiAnalysisData? = try {
        val out = uniffi.netnegahban_core.analyzeWifiChannels(
            networks.map { n ->
                uniffi.netnegahban_core.WifiNetworkFfi(
                    id = n.id,
                    channel = n.channel.coerceIn(1, 196).toUByte(),
                    frequencyMhz = n.frequencyMhz.coerceIn(0, 65_535).toUShort(),
                    signalDbm = n.signalDbm.coerceIn(-120, 0),
                    widthMhz = n.widthMhz.coerceIn(1, 320).toUShort(),
                    isOwn = n.own,
                )
            },
        )
        com.netnegahban.app.core.model.WifiAnalysisData(
            scores = out.scores.map {
                com.netnegahban.app.core.model.ChannelScoreData(
                    channel = it.channel.toInt(),
                    band = it.band,
                    congestion = it.congestion,
                    ownNetwork = it.ownNetwork,
                )
            },
            recommendedChannel = out.recommendedChannel.toInt(),
            recommendedBand = out.recommendedBand,
            confidence = out.confidence,
            reason = out.reason,
        )
    } catch (_: Throwable) {
        null
    }

    fun computeMonitorPolicy(
        input: com.netnegahban.app.core.data.GuardianState,
        transport: String,
        samplesToday: Int,
    ): com.netnegahban.app.core.data.MonitorPolicyData? = try {
        val out = uniffi.netnegahban_core.computeMonitorPolicy(
            uniffi.netnegahban_core.MonitorPolicyInputFfi(
                screenOn = input.screenOn,
                charging = input.charging,
                batterySaver = input.batterySaver,
                lowBattery = input.lowBattery,
                weakPhone = input.weakPhone,
                roaming = input.roaming,
                transport = transport,
                saverMode = input.saverMode,
                quietStartHour = input.quietStartHour.coerceIn(0, 23).toUByte(),
                quietEndHour = input.quietEndHour.coerceIn(0, 23).toUByte(),
                nowHour = input.nowHour.coerceIn(0, 23).toUByte(),
                samplesToday = samplesToday.coerceAtLeast(0).toUInt(),
            ),
        )
        com.netnegahban.app.core.data.MonitorPolicyData(
            nextCheckMs = out.nextCheckMs.toLong(),
            maxLocalSamplesPerDay = out.maxLocalSamplesPerDay.toInt(),
            localSampleAllowed = out.localSampleAllowed,
            networkProbeBudgetBytes = out.networkProbeBudgetBytes.toLong(),
            alertsPaused = out.alertsPaused,
        )
    } catch (_: Throwable) {
        null
    }

    private fun toFfiBundle(input: com.netnegahban.app.core.model.ExportBundleData): uniffi.netnegahban_core.ExportBundleInputFfi =
        uniffi.netnegahban_core.ExportBundleInputFfi(
            exportedAtMs = input.exportedAtMs.coerceAtLeast(0L).toULong(),
            tests = input.tests.map { t ->
                uniffi.netnegahban_core.ExportTestFfi(
                    startedAtMs = t.startedAtMs.coerceAtLeast(0L).toULong(),
                    serverId = t.serverId.take(128),
                    serverCity = t.serverCity.take(128),
                    downloadBps = t.downloadBps.coerceAtLeast(0L).toULong(),
                    uploadBps = t.uploadBps?.coerceAtLeast(0L)?.toULong(),
                    pingUs = t.pingUs?.coerceAtLeast(0L)?.toULong(),
                    samples = t.samples.coerceAtLeast(0).toUInt(),
                    bytesUsed = t.bytesUsed.coerceAtLeast(0L).toULong(),
                    confidence = t.confidence.uppercase(),
                )
            },
            usageDays = input.usageDays.map { d ->
                uniffi.netnegahban_core.ExportUsageDayFfi(
                    epochDay = d.epochDay.coerceAtLeast(0L).toULong(),
                    mobileBytes = d.mobileBytes.coerceAtLeast(0L).toULong(),
                    wifiBytes = d.wifiBytes.coerceAtLeast(0L).toULong(),
                    backfilled = d.backfilled,
                )
            },
            plans = listOfNotNull(input.plan).map { p ->
                uniffi.netnegahban_core.ExportPlanFfi(
                    operatorId = p.operatorId.take(64),
                    volumeBytes = p.volumeBytes.coerceAtLeast(0L).toULong(),
                    rolloverBytes = p.rolloverBytes.coerceAtLeast(0L).toULong(),
                    rolloverCapBytes = p.rolloverCapBytes.coerceAtLeast(0L).toULong(),
                    usedBytes = p.usedBytes.coerceAtLeast(0L).toULong(),
                    manualOffsetBytes = p.manualOffsetBytes.coerceIn(-1_000_000_000_000_000L, 1_000_000_000_000_000L),
                    periodDays = p.periodDays.coerceIn(1, 400).toUInt(),
                    elapsedDays = p.elapsedDays.coerceIn(0, p.periodDays.coerceIn(1, 400)).toUInt(),
                    nightStartHour = p.nightStartHour.coerceIn(0, 23).toUByte(),
                    nightEndHour = p.nightEndHour.coerceIn(0, 23).toUByte(),
                    nightVolumeBytes = p.nightVolumeBytes.coerceAtLeast(0L).toULong(),
                    nightUsedBytes = p.nightUsedBytes.coerceAtLeast(0L).toULong(),
                )
            },
            outages = input.outages.map { o ->
                uniffi.netnegahban_core.ExportOutageFfi(
                    id = o.id.take(128),
                    kind = o.kind.take(128),
                    startMs = o.startMs.coerceAtLeast(0L).toULong(),
                    endMs = o.endMs?.coerceAtLeast(o.startMs)?.toULong(),
                    inferred = o.inferred,
                )
            },
            diagnoses = input.diagnoses.map { d ->
                uniffi.netnegahban_core.ExportDiagnosisFfi(
                    createdAtMs = d.createdAtMs.coerceAtLeast(0L).toULong(),
                    healthy = d.healthy,
                    primaryCauseId = d.primaryCauseId?.take(128),
                    causeIds = d.causeIds.take(16).map { it.take(128) },
                    transport = d.transport.take(16),
                )
            },
            settings = uniffi.netnegahban_core.ExportSettingsFfi(
                language = input.settings.language.uppercase(),
                numerals = input.settings.numerals.uppercase(),
                warningEnabled = input.settings.warningEnabled,
                warningThresholds = input.settings.warningThresholds
                    .filter { it in 1..100 }.take(8).map { it.toByte() }.toByteArray(),
                paceWarning = input.settings.paceWarning,
                warningQuietStartHour = input.settings.warningQuietStartHour.coerceIn(0, 23).toUByte(),
                warningQuietEndHour = input.settings.warningQuietEndHour.coerceIn(0, 23).toUByte(),
            ),
        )

    fun exportBundleJson(bundle: com.netnegahban.app.core.model.ExportBundleData): CoreResult<String> = try {
        CoreResult.Ok(uniffi.netnegahban_core.exportBundleJson(toFfiBundle(bundle)))
    } catch (e: CoreException) {
        mapError(e)
    } catch (_: Throwable) {
        CoreResult.Err(1099, "error.internal")
    }

    fun importBundleJson(
        json: String,
        existing: com.netnegahban.app.core.model.ExportBundleData,
    ): CoreResult<com.netnegahban.app.core.model.ImportSummaryData> = try {
        val out = uniffi.netnegahban_core.importBundleJson(json, toFfiBundle(existing))
        CoreResult.Ok(
            com.netnegahban.app.core.model.ImportSummaryData(
                schemaVersion = out.schemaVersion.toInt(),
                testsAdded = out.testsAdded.toInt(),
                testsDuplicates = out.testsDuplicates.toInt(),
                usageAdded = out.usageAdded.toInt(),
                usageMerged = out.usageMerged.toInt(),
                outagesAdded = out.outagesAdded.toInt(),
                outagesDuplicates = out.outagesDuplicates.toInt(),
                diagnosesAdded = out.diagnosesAdded.toInt(),
                diagnosesDuplicates = out.diagnosesDuplicates.toInt(),
                planUpdated = out.planUpdated,
                settingsUpdated = out.settingsUpdated,
                mergedJson = out.mergedJson,
            ),
        )
    } catch (e: CoreException) {
        mapError(e)
    } catch (_: Throwable) {
        CoreResult.Err(1099, "error.internal")
    }

    fun exportTestsCsv(tests: List<com.netnegahban.app.core.model.ExportTestData>): CoreResult<String> = try {
        val out = uniffi.netnegahban_core.exportTestsCsv(
            tests.map { t ->
                uniffi.netnegahban_core.ExportTestFfi(
                    startedAtMs = t.startedAtMs.coerceAtLeast(0L).toULong(),
                    serverId = t.serverId.take(128),
                    serverCity = t.serverCity.take(128),
                    downloadBps = t.downloadBps.coerceAtLeast(0L).toULong(),
                    uploadBps = t.uploadBps?.coerceAtLeast(0L)?.toULong(),
                    pingUs = t.pingUs?.coerceAtLeast(0L)?.toULong(),
                    samples = t.samples.coerceAtLeast(0).toUInt(),
                    bytesUsed = t.bytesUsed.coerceAtLeast(0L).toULong(),
                    confidence = t.confidence.uppercase(),
                )
            },
        )
        CoreResult.Ok(out)
    } catch (e: CoreException) {
        mapError(e)
    } catch (_: Throwable) {
        CoreResult.Err(1099, "error.internal")
    }

    fun exportUsageCsv(days: List<com.netnegahban.app.core.model.ExportUsageDayData>): CoreResult<String> = try {
        val out = uniffi.netnegahban_core.exportUsageCsv(
            days.map { d ->
                uniffi.netnegahban_core.ExportUsageDayFfi(
                    epochDay = d.epochDay.coerceAtLeast(0L).toULong(),
                    mobileBytes = d.mobileBytes.coerceAtLeast(0L).toULong(),
                    wifiBytes = d.wifiBytes.coerceAtLeast(0L).toULong(),
                    backfilled = d.backfilled,
                )
            },
        )
        CoreResult.Ok(out)
    } catch (e: CoreException) {
        mapError(e)
    } catch (_: Throwable) {
        CoreResult.Err(1099, "error.internal")
    }

    fun computeStatsSummary(samples: List<Double>): uniffi.netnegahban_core.StatsSummary? = try {
        uniffi.netnegahban_core.computeStatsSummary(samples)
    } catch (_: Throwable) {
        null
    }

    fun jalaliForMillis(ms: Long): Triple<Int, Int, Int>? = try {
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = ms }
        val j = uniffi.netnegahban_core.gregorianToJalaliDate(
            cal.get(java.util.Calendar.YEAR),
            (cal.get(java.util.Calendar.MONTH) + 1).toUByte(),
            cal.get(java.util.Calendar.DAY_OF_MONTH).toUByte(),
        )
        Triple(j.year, j.month.toInt(), j.day.toInt())
    } catch (_: Throwable) {
        null
    }

    fun todayJalali(): Triple<Int, Int, Int>? = try {
        val cal = java.util.Calendar.getInstance()
        val j = uniffi.netnegahban_core.gregorianToJalaliDate(
            cal.get(java.util.Calendar.YEAR),
            (cal.get(java.util.Calendar.MONTH) + 1).toUByte(),
            cal.get(java.util.Calendar.DAY_OF_MONTH).toUByte(),
        )
        Triple(j.year, j.month.toInt(), j.day.toInt())
    } catch (_: Throwable) {
        null
    }
}
