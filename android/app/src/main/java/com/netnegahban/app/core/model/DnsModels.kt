package com.netnegahban.app.core.model

enum class DnsMethodOption { UDP, TCP_FALLBACK, SKIPPED }

data class ResolverInfoData(
    val id: String,
    val nameKey: String,
    val purposeKey: String,
    val privacyKey: String,
    val address: String,
    val protocol: String,
)

data class DnsResolverResultData(
    val resolverId: String,
    val method: DnsMethodOption,
    val medianUs: Long?,
    val worstUs: Long?,
    val successes: Int,
    val failures: Int,
    val hijackSuspected: Boolean,
    val skippedReason: String?,
)

sealed interface DnsRunOutcome {
    data class Completed(val results: List<DnsResolverResultData>) : DnsRunOutcome
    object Cancelled : DnsRunOutcome
    data class Failed(val code: Int, val i18nKey: String) : DnsRunOutcome
}

/** Pure ranking logic shared by UI/tests: successful, non-suspicious resolvers first by median. */
object DnsRanking {
    fun rank(results: List<DnsResolverResultData>): List<DnsResolverResultData> =
        results.sortedWith(
            compareBy<DnsResolverResultData> { it.medianUs == null || it.hijackSuspected }
                .thenBy { it.medianUs ?: Long.MAX_VALUE }
                .thenBy { it.resolverId },
        )

    fun recommend(results: List<DnsResolverResultData>, catalogue: List<ResolverInfoData>): ResolverInfoData? {
        val best = rank(results).firstOrNull {
            it.medianUs != null && it.successes > 0 && !it.hijackSuspected
        } ?: return null
        return catalogue.firstOrNull { it.id == best.resolverId }
    }
}
