package com.netnegahban.app.ui.outage

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.netnegahban.app.R
import com.netnegahban.app.core.data.OutageStore
import com.netnegahban.app.core.ffi.CoreFacade
import com.netnegahban.app.core.model.OutageEpisodeData
import com.netnegahban.app.ui.components.NnCard
import com.netnegahban.app.ui.components.NnChip
import com.netnegahban.app.ui.components.NnTopBar
import com.netnegahban.app.ui.i18n.Formatters
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.theme.NnSpacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun OutageRoute(onBack: () -> Unit) {
    val context = LocalContext.current
    var episodes by remember { mutableStateOf<List<OutageEpisodeData>>(emptyList()) }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val samples = runCatching { OutageStore(context.applicationContext).readAll() }.getOrDefault(emptyList())
            episodes = CoreFacade.detectOutageEpisodes(samples)
        }
    }
    OutageScreenContent(episodes = episodes, onBack = onBack)
}

@Composable
fun OutageScreenContent(
    episodes: List<OutageEpisodeData>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings = LocalAppSettings.current
    val formatter = remember(settings.language, settings.numerals) { Formatters(settings.language, settings.numerals) }
    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        NnTopBar(title = stringResource(R.string.outage_title), onBack = onBack)
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = NnSpacing.screenHorizontal, vertical = NnSpacing.md),
            verticalArrangement = Arrangement.spacedBy(NnSpacing.lg),
        ) {
            if (episodes.isEmpty()) {
                NnCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text(
                            text = stringResource(R.string.outage_empty),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.semantics { heading() },
                        )
                        Spacer(Modifier.height(NnSpacing.sm))
                        Text(
                            text = stringResource(R.string.outage_empty_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.outage_summary, formatter.digits(episodes.size.toString())),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                episodes.reversed().forEach { ep ->
                    val kindRes = when (ep.kind) {
                        "transport_loss" -> R.string.outage_kind_transport
                        "captive_portal" -> R.string.outage_kind_captive
                        "quality_drop" -> R.string.outage_kind_quality
                        else -> R.string.outage_kind_internet
                    }
                    NnCard(modifier = Modifier.fillMaxWidth()) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = stringResource(kindRes),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                if (ep.endMs == null) {
                                    NnChip(text = stringResource(R.string.outage_ongoing), selected = true)
                                }
                                if (ep.inferred) {
                                    NnChip(text = stringResource(R.string.outage_inferred))
                                }
                            }
                            Spacer(Modifier.height(NnSpacing.xs))
                            val date = CoreFacade.jalaliForMillis(ep.startMs)
                            if (date != null) {
                                Text(
                                    text = formatter.jalali(com.netnegahban.app.ui.i18n.JalaliParts(date.first, date.second, date.third)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (ep.endMs != null) {
                                val mins = ((ep.endMs - ep.startMs).coerceAtLeast(0L) / 60000L)
                                Text(
                                    text = stringResource(R.string.outage_duration, formatter.digits(mins.toString())),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
            Text(
                text = stringResource(R.string.outage_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(NnSpacing.xl))
        }
    }
}
