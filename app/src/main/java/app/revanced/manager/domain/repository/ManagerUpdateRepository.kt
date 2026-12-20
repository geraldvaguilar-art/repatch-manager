package app.revanced.manager.domain.repository

import app.revanced.manager.BuildConfig
import app.revanced.manager.domain.manager.PreferencesManager
import app.revanced.manager.network.dto.ReVancedAsset
import app.revanced.manager.network.github.GitHubReleases
import app.revanced.manager.network.service.HttpService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.LocalDateTime

/**
 * Repatch: updates of the manager itself come from this fork's GitHub releases.
 */
class ManagerUpdateRepository(
    private val http: HttpService,
    private val prefs: PreferencesManager,
) {
    private val asset: ReVancedAsset? = null
    private val _releasedAt = MutableStateFlow<LocalDateTime?>(null)
    private val _version = MutableStateFlow<String?>(null)
    private val _hasUpdate = MutableStateFlow(false)

    val releasedAt = _releasedAt.asStateFlow()
    val hasUpdate = _hasUpdate.asStateFlow()
    val version = _version.asStateFlow()

    suspend fun refresh(): ReVancedAsset {
        val (owner, repo) = BuildConfig.GITHUB_REPOSITORY.split('/', limit = 2)
        val update = with(GitHubReleases) {
            http.latestRelease(owner, repo, prefs.useManagerPrereleases.get()).toAsset()
        }

        _releasedAt.value = update.createdAt
        _version.value = update.version
        _hasUpdate.value = update.version.removePrefix("v") != BuildConfig.VERSION_NAME

        return update
    }

    suspend fun getUpdateOrNull(refetch: Boolean = false): ReVancedAsset? {
        val asset = if (refetch || asset == null) refresh() else null
        return asset.takeIf { _hasUpdate.value }
    }

    fun clearState() {
        _releasedAt.value = null
        _version.value = null
        _hasUpdate.value = false
    }
}