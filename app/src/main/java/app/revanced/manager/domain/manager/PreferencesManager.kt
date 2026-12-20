package app.revanced.manager.domain.manager

import android.content.Context
import app.revanced.manager.domain.manager.base.BasePreferencesManager
import app.revanced.manager.patcher.logger.LogLevel
import app.revanced.manager.ui.theme.Theme
import app.revanced.manager.util.isDebuggable

class PreferencesManager(
    context: Context
) : BasePreferencesManager(context, "settings") {
    val dynamicColor = booleanPreference("dynamic_color", true)
    val pureBlackTheme = booleanPreference("pure_black_theme", false)
    val theme = enumPreference("theme", Theme.SYSTEM)

    val api = stringPreference("api_url", "https://api.revanced.app")

    val useProcessRuntime = booleanPreference("use_process_runtime", false)
    val patcherProcessMemoryLimit = intPreference("process_runtime_memory_limit", 700)
    val minPatcherLogLevel = enumPreference("min_patcher_log_level", LogLevel.INFO)

    val keystoreAlias = stringPreference("keystore_alias", KeystoreManager.DEFAULT)
    val keystorePass = stringPreference("keystore_pass", KeystoreManager.DEFAULT)

    val completedOnboarding = booleanPreference("completed_onboarding", false)
    val readAnnouncements = longSetPreference("read_announcements", emptySet())
    val selectedAnnouncementTags = stringSetPreference("selected_announcement_tags", setOf("revanced", "manager"))
    val managerAutoUpdates = booleanPreference("manager_auto_updates", true)
    val showManagerUpdateDialogOnLaunch = booleanPreference("show_manager_update_dialog_on_launch", true)
    val useManagerPrereleases = booleanPreference("manager_prereleases", false)
    val usePatchesPrereleases = booleanPreference("patches_prereleases", false)
    val useDownloaderPrerelease = booleanPreference("downloader_prereleases", false)

    // Repatch: the safeguards are relaxed by default so the latest app versions can be patched right away.
    val disablePatchVersionCompatCheck = booleanPreference("disable_patch_version_compatibility_check", true)
    val disableSelectionWarning = booleanPreference("disable_selection_warning", true)
    val disableUniversalPatchCheck = booleanPreference("disable_patch_universal_check", false)
    val suggestedVersionSafeguard = booleanPreference("suggested_version_safeguard", false)

    // Repatch: skip patches that fail and patch again from a clean state with the rest.
    val autoSkipFailedPatches = booleanPreference("auto_skip_failed_patches", true)

    // Repatch: periodically check patch sources for updates and post a notification.
    val patchUpdateNotifications = booleanPreference("patch_update_notifications", true)
    val lastNotifiedPatchUpdates = stringSetPreference("last_notified_patch_updates", emptySet())
    val askedNotificationPermission = booleanPreference("asked_notification_permission", false)

    val showDeveloperSettings = booleanPreference("show_developer_settings", context.isDebuggable)

    val allowMeteredNetworks = booleanPreference("allow_metered_networks", false)

    val pinnedApps = stringSetPreference("pinned_apps", emptySet())
}
