package app.revanced.manager.patcher

import app.revanced.library.ApkUtils.applyTo
import app.revanced.manager.patcher.Session.Companion.component1
import app.revanced.manager.patcher.Session.Companion.component2
import app.revanced.manager.patcher.logger.LogLevel
import app.revanced.manager.patcher.logger.Logger
import app.revanced.manager.patcher.logger.forStep
import app.revanced.manager.patcher.logger.withJavaLogging
import app.revanced.patcher.PatchesResult
import app.revanced.patcher.patch.Patch
import app.revanced.patcher.patch.PatchResult
import app.revanced.patcher.patcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

internal typealias PatchList = List<Patch>
private typealias Patcher = (emit: (PatchResult) -> Unit) -> PatchesResult

class Session(
    cacheDir: String,
    private val frameworkDir: String,
    private val aaptPath: String,
    private val logger: Logger,
    private val input: File,
    private val onEvent: (ProgressEvent) -> Unit,
    private val minLogLevel: LogLevel,
    private val autoSkipFailedPatches: Boolean = true,
) : Closeable {
    private val tempDir = File(cacheDir).resolve("patcher").also { it.mkdirs() }


    private suspend fun applyPatchesVerbose(
        patcher: Patcher,
        indices: Map<Patch, Int>,
        phaseLogger: Logger,
        failed: MutableList<Pair<Patch, Exception>>?,
    ) =
        withContext(
            Dispatchers.Default
        ) {
            val context = currentCoroutineContext()
            patcher { (patch, exception) ->
                // Make the patching process cancelable.
                context.ensureActive()

                val index = indices[patch] ?: return@patcher

                if (exception != null) {
                    onEvent(
                        ProgressEvent.Failed(
                            StepId.ExecutePatch(index),
                            exception.toRemoteError(),
                        )
                    )
                    phaseLogger.error("${patch.name} failed:")
                    phaseLogger.error(exception.stackTraceToString())

                    // Collect the failure and keep going, so all broken patches are found in a single pass.
                    if (failed != null) {
                        failed += patch to exception
                        return@patcher
                    }

                    throw exception
                }

                onEvent(
                    ProgressEvent.Completed(
                        StepId.ExecutePatch(index),
                    )
                )
            }
        }

    private fun createPatcher(patches: PatchList): Patcher = patcher(
        apkFile = input,
        temporaryFilesPath = tempDir,
        frameworkFileDirectory = frameworkDir,
        aaptBinaryPath = File(aaptPath)
    ) { _packageName, _version ->
        patches.toSet()
    }

    suspend fun run(output: File, selectedPatches: PatchList) {
        val indices = HashMap<Patch, Int>(selectedPatches.size)
        selectedPatches.forEachIndexed { idx, patch -> indices[patch] = idx }

        val prepareLogger = logger.forStep(StepId.ReadAPK, minLogLevel, onEvent)
        val patchingLogger = logger.forStep(StepId.ExecutePatches, minLogLevel, onEvent)
        val writingLogger = logger.forStep(StepId.WriteAPK, minLogLevel, onEvent)

        var remainingPatches = selectedPatches

        var patcher = runStep(StepId.ReadAPK, onEvent) {
            prepareLogger.withJavaLogging {
                createPatcher(remainingPatches)
            }
        }

        val result = runStep(StepId.ExecutePatches, onEvent) {
            patchingLogger.withJavaLogging {
                val skipped = mutableListOf<Patch>()
                var attempt = 1

                while (true) {
                    currentCoroutineContext().ensureActive()
                    patchingLogger.info(
                        if (attempt == 1) "Applying patches..."
                        else "Attempt $attempt: applying ${remainingPatches.size} patches from a clean state..."
                    )

                    val failed = if (autoSkipFailedPatches) mutableListOf<Pair<Patch, Exception>>() else null
                    val patchesResult = applyPatchesVerbose(patcher, indices, patchingLogger, failed)

                    if (failed.isNullOrEmpty()) {
                        if (skipped.isNotEmpty()) {
                            patchingLogger.warn(
                                "Done. ${skipped.size} patch(es) failed and were skipped: " +
                                        skipped.joinToString { it.name.toString() }
                            )
                        }
                        return@withJavaLogging patchesResult
                    }

                    val failedPatches = failed.map { it.first }.toSet()
                    val stillRemaining = remainingPatches.filter { it !in failedPatches }

                    // Repatch: when most patches fail, the patches do not support this app version
                    // (usually a shared base patch broke). A result with a handful of patches is useless,
                    // so stop with a clear explanation instead.
                    if (failedPatches.size * 2 > remainingPatches.size) {
                        throw UnsupportedAppVersionException(failedPatches.size, remainingPatches.size)
                    }

                    // Nothing would be left to apply or something keeps breaking: give up like upstream does.
                    if (stillRemaining.isEmpty() || attempt >= MAX_ATTEMPTS) {
                        throw failed.first().second
                    }

                    failedPatches.forEach {
                        patchingLogger.warn("Skipping \"${it.name}\" because it failed on this app version.")
                    }
                    skipped += failedPatches
                    remainingPatches = stillRemaining
                    attempt++

                    // A failed patch may have left half-applied changes behind,
                    // so start again from the original APK instead of continuing.
                    patcher = createPatcher(remainingPatches)
                }

                @Suppress("UNREACHABLE_CODE")
                error("unreachable")
            }
        }

        runStep(StepId.WriteAPK, onEvent) {
            writingLogger.withJavaLogging {
                writingLogger.info("Writing patched files...")

                val patched = tempDir.resolve("result.apk")
                withContext(Dispatchers.IO) {
                    Files.copy(input.toPath(), patched.toPath(), StandardCopyOption.REPLACE_EXISTING)
                }
                result.applyTo(patched)

                writingLogger.info("Patched apk saved to $patched")

                withContext(Dispatchers.IO) {
                    Files.move(patched.toPath(), output.toPath(), StandardCopyOption.REPLACE_EXISTING)
                }
            }
        }
    }

    override fun close() {
        tempDir.deleteRecursively()
    }

    class UnsupportedAppVersionException(failed: Int, total: Int) : Exception(
        "$failed de $total parches fallaron: los parches que tienes todavía no son compatibles con esta " +
                "versión de la app. Usa la versión sugerida, espera a que salgan parches nuevos o añade " +
                "una fuente de parches que ya la soporte. Comprueba también que el APK sea el original y no uno ya parcheado."
    )

    companion object {
        private const val MAX_ATTEMPTS = 5

        operator fun PatchResult.component1() = patch
        operator fun PatchResult.component2() = exception
    }
}