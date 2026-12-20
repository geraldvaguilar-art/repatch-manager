package app.revanced.manager.ui.component.patcher

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.revanced.manager.R

/**
 * Repatch: big status card at the top of the patcher screen.
 *
 * @param succeeded null while patching, true when done, false when it failed.
 */
@Composable
fun PatcherHeroCard(
    progress: Float,
    succeeded: Boolean?,
    currentStep: String?,
    skippedPatches: Int,
    canInstall: Boolean,
    installed: Boolean,
    onInstallOrOpen: () -> Unit,
) {
    val failed = succeeded == false
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (failed) MaterialTheme.colorScheme.errorContainer
            else MaterialTheme.colorScheme.primaryContainer,
            contentColor = if (failed) MaterialTheme.colorScheme.onErrorContainer
            else MaterialTheme.colorScheme.onPrimaryContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(72.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when (succeeded) {
                        null -> {
                            CircularProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.size(72.dp),
                                strokeWidth = 6.dp,
                                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                            )
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        true -> Icon(Icons.Outlined.CheckCircle, null, Modifier.size(56.dp))
                        false -> Icon(Icons.Outlined.ErrorOutline, null, Modifier.size(56.dp))
                    }
                }
                Spacer(Modifier.width(20.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            when (succeeded) {
                                null -> R.string.patcher_hero_running
                                true -> R.string.patcher_hero_done
                                false -> R.string.patcher_hero_failed
                            }
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    val subtitle = when {
                        succeeded == null -> currentStep
                        failed -> stringResource(R.string.patcher_hero_failed_description)
                        skippedPatches > 0 -> pluralStringResource(
                            R.plurals.patcher_hero_skipped, skippedPatches, skippedPatches
                        )
                        else -> stringResource(R.string.patcher_hero_done_description)
                    }
                    subtitle?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (canInstall) {
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = onInstallOrOpen,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Icon(
                        if (installed) Icons.AutoMirrored.Outlined.OpenInNew else Icons.Outlined.FileDownload,
                        null
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        stringResource(if (installed) R.string.open_app else R.string.install_app),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}
