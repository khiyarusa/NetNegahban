package com.netnegahban.app.ui.help

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.netnegahban.app.R
import com.netnegahban.app.ui.components.NnCard
import com.netnegahban.app.ui.components.NnEmptyState
import com.netnegahban.app.ui.components.NnSecondaryButton
import com.netnegahban.app.ui.components.NnTopBar
import com.netnegahban.app.ui.i18n.LocalAppSettings
import com.netnegahban.app.ui.theme.NnSpacing

@Composable
fun HelpRoute(
    onBack: () -> Unit,
    initialArticleId: String? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val settings = LocalAppSettings.current
    val systemLanguage = LocalConfiguration.current.locales[0]?.language ?: "fa"
    val language = HelpRepository.resolveLanguage(settings.language, systemLanguage)
    val content = remember(language) { HelpRepository.load(context, language) }
    var selectedId by remember { mutableStateOf(initialArticleId?.takeIf { HelpRepository.find(content, it) != null }) }
    val selected = selectedId?.let { HelpRepository.find(content, it) }
    if (selected != null) {
        HelpArticleScreen(
            content = content,
            article = selected,
            onBack = { selectedId = null },
            onRelated = { selectedId = it },
            modifier = modifier,
        )
    } else {
        HelpListScreen(
            content = content,
            onBack = onBack,
            onOpenArticle = { selectedId = it },
            modifier = modifier,
        )
    }
}

@Composable
private fun HelpListScreen(
    content: HelpContent,
    onBack: () -> Unit,
    onOpenArticle: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    val results = remember(content, query) { HelpRepository.search(content, query) }
    val searching = query.isNotBlank()
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        NnTopBar(title = stringResource(R.string.help_title), onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = NnSpacing.screenHorizontal, vertical = NnSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(NnSpacing.lg),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it.take(80) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(stringResource(R.string.help_search_hint)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                shape = MaterialTheme.shapes.large,
            )
            if (searching) {
                if (results.isEmpty()) {
                    NnEmptyState(
                        icon = Icons.Default.Search,
                        title = stringResource(R.string.help_search_empty_title),
                        body = stringResource(R.string.help_search_empty_body),
                    )
                } else {
                    results.forEach { article ->
                        ArticleCard(content, article, onOpenArticle)
                    }
                }
            } else {
                content.categories.forEach { category ->
                    Text(
                        text = category.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = NnSpacing.sm)
                            .semantics { heading() },
                    )
                    content.articles.filter { it.categoryId == category.id }.forEach { article ->
                        ArticleCard(content, article, onOpenArticle)
                    }
                }
            }
        }
    }
}

@Composable
private fun ArticleCard(content: HelpContent, article: HelpArticle, onClick: (String) -> Unit) {
    NnCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = { onClick(article.id) },
        contentPadding = PaddingValues(NnSpacing.lg),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(NnSpacing.xs)) {
            Text(
                text = article.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = article.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HelpArticleScreen(
    content: HelpContent,
    article: HelpArticle,
    onBack: () -> Unit,
    onRelated: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        NnTopBar(title = stringResource(R.string.help_title), onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = NnSpacing.screenHorizontal, vertical = NnSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(NnSpacing.lg),
        ) {
            Text(
                text = content.categoryTitle(article.categoryId),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = article.title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = article.summary,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            article.body.forEachIndexed { index, paragraph ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(NnSpacing.md),
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = (index + 1).toString(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Text(
                        text = paragraph,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            if (article.related.isNotEmpty()) {
                Spacer(Modifier.height(NnSpacing.sm))
                Text(
                    text = stringResource(R.string.help_related),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() },
                )
                article.related.mapNotNull { HelpRepository.find(content, it) }.forEach { related ->
                    NnSecondaryButton(
                        text = related.title,
                        onClick = { onRelated(related.id) },
                    )
                }
            }
            Spacer(Modifier.height(NnSpacing.xl))
        }
    }
}
