package app.revanced.manager.network.github

import app.revanced.manager.network.dto.ReVancedAsset
import app.revanced.manager.network.service.HttpService
import app.revanced.manager.network.utils.getOrThrow
import io.ktor.client.request.header
import io.ktor.client.request.url
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
data class GitHubRelease(
    @SerialName("tag_name") val tagName: String,
    val body: String? = null,
    @SerialName("published_at") val publishedAt: String? = null,
    @SerialName("created_at") val createdAt: String,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubReleaseAsset> = emptyList(),
)

@Serializable
data class GitHubReleaseAsset(
    val name: String,
    @SerialName("browser_download_url") val downloadUrl: String,
)

/**
 * Lets a plain GitHub repository link (e.g. https://github.com/owner/repo) be used as a source.
 * The newest release that carries a matching asset is converted into a [ReVancedAsset].
 */
object GitHubReleases {
    private val repoUrl = Regex(
        """^https?://(?:www\.)?github\.com/([A-Za-z0-9_.-]+)/([A-Za-z0-9_.-]+?)(?:\.git)?(?:/releases(?:/latest)?)?/?$"""
    )

    /** File extensions in order of preference. */
    private val assetExtensions = listOf(".rvp", ".mpp", ".jar", ".apk")

    fun parse(url: String): Pair<String, String>? =
        repoUrl.matchEntire(url.trim())?.destructured?.let { (owner, repo) -> owner to repo }

    fun isGitHubRepoUrl(url: String) = parse(url) != null

    suspend fun HttpService.latestRelease(
        owner: String,
        repo: String,
        includePrereleases: Boolean = false,
    ): GitHubRelease = request<List<GitHubRelease>> {
        url("https://api.github.com/repos/$owner/$repo/releases?per_page=15")
        header("Accept", "application/vnd.github+json")
    }.getOrThrow()
        .filter { !it.draft && (includePrereleases || !it.prerelease) }
        .firstOrNull { it.findAsset() != null }
        ?: throw IllegalStateException("No release with a patches file was found in $owner/$repo")

    fun GitHubRelease.findAsset(): GitHubReleaseAsset? =
        assetExtensions.firstNotNullOfOrNull { ext ->
            assets.firstOrNull { it.name.endsWith(ext, ignoreCase = true) }
        }

    fun GitHubRelease.toAsset(): ReVancedAsset {
        val asset = findAsset() ?: throw IllegalStateException("Release $tagName has no patches file")
        return ReVancedAsset(
            downloadUrl = asset.downloadUrl,
            createdAt = Instant.parse(publishedAt ?: createdAt).toLocalDateTime(TimeZone.UTC),
            signatureDownloadUrl = null,
            description = body.orEmpty(),
            version = tagName,
        )
    }

    suspend fun HttpService.latestAsset(url: String, includePrereleases: Boolean = false): ReVancedAsset {
        val (owner, repo) = parse(url) ?: throw IllegalArgumentException("Not a GitHub repository: $url")
        return latestRelease(owner, repo, includePrereleases).toAsset()
    }
}
