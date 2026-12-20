package app.revanced.manager.util

/**
 * Repatch: readable names for apps that are commonly patched, used when the app is not installed
 * and its real label is not available.
 */
private val knownAppNames = mapOf(
    "com.google.android.youtube" to "YouTube",
    "com.google.android.apps.youtube.music" to "YouTube Music",
    "com.reddit.frontpage" to "Reddit",
    "com.zhiliaoapp.musically" to "TikTok",
    "com.ss.android.ugc.trill" to "TikTok (Trill)",
    "com.instagram.android" to "Instagram",
    "com.facebook.orca" to "Messenger",
    "com.spotify.music" to "Spotify",
    "com.twitter.android" to "X",
    "com.google.android.apps.photos" to "Google Photos",
    "tv.twitch.android.app" to "Twitch",
    "com.duolingo" to "Duolingo",
    "com.strava" to "Strava",
    "ch.protonmail.android" to "Proton Mail",
    "com.laurencedawson.reddit_sync" to "Sync for Reddit",
    "com.rubenmayayo.reddit" to "Boost for Reddit",
    "com.andrewshu.android.reddit" to "Reddit is Fun",
    "ml.docilealligator.infinityforreddit" to "Infinity for Reddit",
    "com.amazon.mShop.android.shopping" to "Amazon",
    "com.tumblr" to "Tumblr",
    "com.myfitnesspal.android" to "MyFitnessPal",
    "com.google.android.apps.recorder" to "Recorder",
    "jp.pxv.android" to "Pixiv",
    "com.crunchyroll.crunchyroid" to "Crunchyroll",
)

fun knownAppName(packageName: String): String? = knownAppNames[packageName]

/** A readable name: the known name, otherwise the last part of the package name. */
fun friendlyAppName(packageName: String): String =
    knownAppNames[packageName]
        ?: packageName.substringAfterLast('.').replace('_', ' ').replaceFirstChar { it.uppercase() }
