package com.netnegahban.app.core

import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.core.ffi.CoreResult

/**
 * Manual DI graph (docs/01 §5.5): few dependencies, fast cold start, no annotation processing.
 * Features receive interfaces/snapshots; they never call platform or FFI singletons directly.
 */
class AppGraph {
    fun coreVersionLabel(): String =
        when (val r = CoreFacade.coreVersion()) {
            is CoreResult.Ok -> r.value
            is CoreResult.Err -> ""
        }

    fun initCore(weakPhoneMode: Boolean = false): Boolean {
        val schema = CoreFacade.schemaVersion()
        if (schema !is CoreResult.Ok || schema.value != CoreFacade.EXPECTED_SCHEMA_VERSION) {
            return false
        }
        return CoreFacade.initialize(weakPhoneMode) is CoreResult.Ok
    }
}
