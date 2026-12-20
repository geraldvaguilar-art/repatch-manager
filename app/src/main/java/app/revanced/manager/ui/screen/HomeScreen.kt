package app.revanced.manager.ui.screen

import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Source
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.revanced.manager.R
import app.revanced.manager.domain.repository.PatchBundleRepository
import app.revanced.manager.ui.component.AppIcon
import app.revanced.manager.util.friendlyAppName
import app.revanced.manager.util.knownAppName
import org.koin.compose.koinInject

private const val YOUTUBE = "com.google.android.youtube"

private data class PatchableApp(
    val packageName: String,
    val name: String,
    val patchCount: Int,
    val suggestedVersion: String?,
    val packageInfo: PackageInfo?,
)

/**
 * Repatch: a minimal start page. One big action for the most common case, a few shortcuts and the patch status.
 */
@Composable
fun HomeScreen(
    sourcesNotDownloaded: Boolean,
    sourceUpdatesAvailable: Boolean,
    onPatchApp: (packageName: String) -> Unit,
    onDownloadSources: () -> Unit,
    onOpenPatches: () -> Unit,
    onOpenApps: () -> Unit,
    patchBundleRepository: PatchBundleRepository = koinInject(),
) {
    val context = LocalContext.current
    val bundleInfo by patchBundleRepository.bundleInfoFlow.collectAsStateWithLifecycle(emptyMap())
    val suggestedVersions by patchBundleRepository.suggestedVersions.collectAsStateWithLifecycle(emptyMap())

    val apps = remember(bundleInfo, suggestedVersions) {
        bundleInfo.values
            .flatMap { it.patches }
            .flatMap { patch -> patch.compatiblePackages.orEmpty().map { it.packageName } }
            .groupingBy { it }
            .eachCount()
            .map { (pkg, count) ->
                PatchableApp(
                    packageName = pkg,
                    name = knownAppName(pkg) ?: context.appLabel(pkg),
                    patchCount = count,
                    suggestedVersion = suggestedVersions[pkg],
                    packageInfo = context.packageInfoOrNull(pkg),
                )
            }
            .sortedByDescending { it.patchCount }
    }
    val totalPatches = remember(bundleInfo) { bundleInfo.values.sumOf { it.patches.size } }

    val hero = apps.firstOrNull { it.packageName == YOUTUBE }
        ?: PatchableApp(YOUTUBE, "YouTube", 0, null, null)
    val others = apps.filter { it.packageName != YOUTUBE }.take(6)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(Modifier.padding(top = 4.dp, bottom = 4.dp)) {
                Text(
                    text = stringResource(R.string.home_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.home_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            HeroCard(
                app = hero,
                enabled = !sourcesNotDownloaded,
                onClick = { onPatchApp(hero.packageName) }
            )
        }

        item {
            StatusCard(
                sourcesNotDownloaded = sourcesNotDownloaded,
                sourceUpdatesAvailable = sourceUpdatesAvailable,
                sourceCount = bundleInfo.size,
                totalPatches = totalPatches,
                onDownloadSources = onDownloadSources,
                onOpenPatches = onOpenPatches
            )
        }

        if (others.isNotEmpty()) {
            item {
                SectionTitle(stringResource(R.string.home_other_apps))
            }
            items(others, key = { it.packageName }) { app ->
                AppRow(app = app, onClick = { onPatchApp(app.packageName) })
            }
        }

        item {
            FilledTonalButton(
                onClick = onOpenApps,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.home_all_apps))
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(18.dp))
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun HeroCard(app: PatchableApp, enabled: Boolean, onClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppAvatar(
                    app = app,
                    size = 56,
                    container = MaterialTheme.colorScheme.primary,
                    content = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(
                        text = app.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = app.details(),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onClick,
                enabled = enabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(18.dp),
            ) {
                Icon(Icons.Filled.AutoFixHigh, null)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.home_patch_app, app.name),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
private fun StatusCard(
    sourcesNotDownloaded: Boolean,
    sourceUpdatesAvailable: Boolean,
    sourceCount: Int,
    totalPatches: Int,
    onDownloadSources: () -> Unit,
    onOpenPatches: () -> Unit,
) {
    val needsAction = sourcesNotDownloaded || sourceUpdatesAvailable
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (needsAction) MaterialTheme.colorScheme.tertiaryContainer
            else MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = if (needsAction) onDownloadSources else onOpenPatches)
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = when {
                    needsAction -> Icons.Outlined.CloudDownload
                    else -> Icons.Outlined.CheckCircle
                },
                contentDescription = null,
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(
                        when {
                            sourcesNotDownloaded -> R.string.home_status_not_downloaded
                            sourceUpdatesAvailable -> R.string.home_status_update
                            else -> R.string.home_status_ready
                        }
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (!sourcesNotDownloaded) {
                    Text(
                        text = pluralStringResource(R.plurals.home_status_patches, totalPatches, totalPatches) +
                                " · " +
                                pluralStringResource(R.plurals.home_status_sources, sourceCount, sourceCount),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (needsAction) {
                Button(
                    onClick = onDownloadSources,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary
                    )
                ) {
                    Text(stringResource(R.string.home_status_download))
                }
            } else {
                Icon(Icons.Outlined.Source, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun AppRow(app: PatchableApp, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppAvatar(
                app = app,
                size = 40,
                container = MaterialTheme.colorScheme.secondaryContainer,
                content = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = app.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = app.details(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp, start = 4.dp)
    )
}

/** The real app icon when the app is installed, otherwise its first letter. */
@Composable
private fun AppAvatar(app: PatchableApp, size: Int, container: Color, content: Color) {
    if (app.packageInfo != null) {
        AppIcon(
            packageInfo = app.packageInfo,
            contentDescription = null,
            modifier = Modifier.size(size.dp)
        )
    } else {
        LetterAvatar(app.name, size, container, content)
    }
}

@Composable
private fun LetterAvatar(name: String, size: Int, container: Color, content: Color) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(container),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name.firstOrNull()?.uppercase() ?: "?",
            color = content,
            style = if (size >= 48) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun PatchableApp.details(): String {
    val patches = pluralStringResource(R.plurals.home_status_patches, patchCount, patchCount)
    return suggestedVersion?.let { stringResource(R.string.home_app_details, patches, it) } ?: patches
}

private fun android.content.Context.appLabel(packageName: String): String = try {
    packageManager.getApplicationLabel(packageManager.getApplicationInfo(packageName, 0)).toString()
} catch (_: PackageManager.NameNotFoundException) {
    friendlyAppName(packageName)
}

private fun android.content.Context.packageInfoOrNull(packageName: String): PackageInfo? = try {
    packageManager.getPackageInfo(packageName, 0)
} catch (_: PackageManager.NameNotFoundException) {
    null
}
