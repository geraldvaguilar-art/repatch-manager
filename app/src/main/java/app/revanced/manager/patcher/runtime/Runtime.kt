package app.revanced.manager.patcher.runtime

import android.content.Context
import android.os.Build
import android.util.Log
import app.revanced.manager.data.platform.Filesystem
import app.revanced.manager.domain.manager.PreferencesManager
import app.revanced.manager.domain.repository.PatchBundleRepository
import app.revanced.manager.patcher.ProgressEvent
import app.revanced.manager.patcher.aapt.Aapt
import app.revanced.manager.patcher.logger.Logger
import app.revanced.manager.util.Options
import app.revanced.manager.util.PatchSelection
import kotlinx.coroutines.flow.first
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import app.revanced.manager.util.tag
import java.io.File
import java.io.FileNotFoundException

sealed class Runtime(context: Context) : KoinComponent {
    private val fs: Filesystem by inject()
    private val patchBundlesRepo: PatchBundleRepository by inject()
    protected val prefs: PreferencesManager by inject()

    protected val cacheDir: String = fs.tempDir.absolutePath
    protected val aaptPath = Aapt.binary(context)?.absolutePath
        ?: throw FileNotFoundException("Could not resolve aapt.")
    protected val frameworkPath: String =
        context.cacheDir.resolve("framework").also { it.mkdirs() }
            .also(::useDeviceFramework)
            .absolutePath

    /**
     * Repatch: new app versions use manifest attributes (e.g. android:maxMb on Android 17) that the
     * framework bundled with the patcher does not know, so aapt2 fails to compile the resources.
     * On recent Android versions, use the device's own framework, which always knows them.
     */
    private fun useDeviceFramework(frameworkDir: File) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.BAKLAVA) return

        try {
            val deviceFramework = File("/system/framework/framework-res.apk")
            if (!deviceFramework.canRead()) return

            val target = frameworkDir.resolve("1.apk")
            val marker = frameworkDir.resolve("1.apk.source")
            val fingerprint = "${Build.FINGERPRINT}:${deviceFramework.length()}:${deviceFramework.lastModified()}"

            if (target.exists() && marker.exists() && marker.readText() == fingerprint) return

            deviceFramework.copyTo(target, overwrite = true)
            marker.writeText(fingerprint)
            Log.i(tag, "Using the device framework for patching")
        } catch (e: Exception) {
            Log.w(tag, "Could not use the device framework, using the bundled one", e)
        }
    }

    protected suspend fun bundles() = patchBundlesRepo.bundles.first()

    abstract suspend fun execute(
        inputFile: String,
        outputFile: String,
        packageName: String,
        selectedPatches: PatchSelection,
        options: Options,
        logger: Logger,
        onEvent: (ProgressEvent) -> Unit,
    )
}