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

    fun initialize(): CoreResult<Unit> = try {
        initCore(
            CoreConfig(
                logLevel = LogLevel.WARN,
                workerThreads = 0u,
                weakPhoneMode = false,
                dataSaver = false,
            ),
        )
        CoreResult.Ok(Unit)
    } catch (e: CoreException) {
        mapError(e)
    } catch (_: Throwable) {
        CoreResult.Err(1099, "error.native_load")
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
        is CoreException.Internal -> CoreResult.Err(1099, "error.internal")
    }
}
