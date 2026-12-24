package com.netnegahban.app.ui.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.netnegahban.app.R
import com.netnegahban.app.core.data.AppLocaleContext
import com.netnegahban.app.core.data.AppLanguage
import com.netnegahban.app.core.model.ShareCardData
import com.netnegahban.app.ui.theme.NnRadius
import com.netnegahban.app.ui.theme.NnSpacing
import com.netnegahban.app.ui.theme.NetNegahbanTheme
import java.io.File

@Composable
fun ShareCardContent(data: ShareCardData, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val cardDescription = stringResource(R.string.share_card_description, data.heroLabel, data.heroValue, data.line1)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NnRadius.hero))
            .background(colors.primaryContainer)
            .padding(NnSpacing.xl)
            .semantics { contentDescription = cardDescription },
        verticalArrangement = Arrangement.spacedBy(NnSpacing.md),
    ) {
        Text(
            text = stringResource(if (data.kind == "speed") R.string.share_speed_title else if (data.kind == "plan") R.string.share_plan_title else R.string.share_outage_title),
            style = MaterialTheme.typography.titleMedium,
            color = colors.onPrimaryContainer,
        )
        Text(
            text = data.heroValue,
            style = MaterialTheme.typography.displayMedium,
            color = colors.onPrimaryContainer,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = data.heroLabel,
            style = MaterialTheme.typography.titleSmall,
            color = colors.onPrimaryContainer,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(NnSpacing.sm))
        Text(data.line1, style = MaterialTheme.typography.bodyLarge, color = colors.onPrimaryContainer)
        Text(data.line2, style = MaterialTheme.typography.bodyMedium, color = colors.onPrimaryContainer)
        Text(data.line3, style = MaterialTheme.typography.bodyMedium, color = colors.onPrimaryContainer)
        Text(data.contextLabel, style = MaterialTheme.typography.bodySmall, color = colors.onPrimaryContainer.copy(alpha = 0.8f))
        Text(
            text = stringResource(R.string.share_mark),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onPrimaryContainer.copy(alpha = 0.75f),
        )
    }
}

object ShareCardRenderer {
    const val WIDTH_PX = 1080
    const val HEIGHT_PX = 720

    fun render(context: Context, language: AppLanguage, data: ShareCardData, dark: Boolean): Bitmap {
        val localized = AppLocaleContext.forLanguage(context, language)
        val view = ComposeView(localized).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                NetNegahbanTheme(darkTheme = dark, motionEnabled = false) {
                    ShareCardContent(data)
                }
            }
        }
        val widthSpec = android.view.View.MeasureSpec.makeMeasureSpec(WIDTH_PX, android.view.View.MeasureSpec.EXACTLY)
        val heightSpec = android.view.View.MeasureSpec.makeMeasureSpec(HEIGHT_PX, android.view.View.MeasureSpec.EXACTLY)
        view.measure(widthSpec, heightSpec)
        view.layout(0, 0, WIDTH_PX, HEIGHT_PX)
        val bitmap = Bitmap.createBitmap(WIDTH_PX, HEIGHT_PX, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        return bitmap
    }

    fun cacheFile(context: Context, bitmap: Bitmap, name: String = "netnegahban-card.png"): File {
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        val file = File(dir, name)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return file
    }

    fun shareIntent(context: Context, uri: Uri, text: String): Intent =
        Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
}
