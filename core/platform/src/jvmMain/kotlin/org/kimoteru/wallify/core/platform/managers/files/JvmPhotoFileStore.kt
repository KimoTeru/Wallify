package org.kimoteru.wallify.core.platform.managers.files

import java.awt.Desktop
import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlinx.coroutines.withContext
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.responseOf
import org.koin.core.annotation.Singleton

/** `Downloads/Wallify` in the folder of the user: the name of the folder on the disk is the same in any language. */
@Singleton
class JvmPhotoFileStore(
    private val desktop: Lazy<Desktop>,
    private val dispatchers: AppDispatchers
) : PhotoFileStore {

    override val canReveal: Boolean = true

    override suspend fun save(filePath: String, fileName: String): Response<String> = withContext(dispatchers.io) {
        responseOf {
            val folder = folder()
            check(folder.isDirectory || folder.mkdirs()) { "The folder cannot be created: $folder" }

            val target = folder.freeFile(fileName)
            // A part left by a killed app is written over.
            target.writeWhole { part -> File(filePath).copyTo(part, overwrite = true) }
            target.absolutePath
        }
    }

    override suspend fun find(fileName: String): String? = withContext(dispatchers.io) {
        File(folder(), fileName).takeIf { file -> file.isFile }?.absolutePath
    }

    override suspend fun exists(location: String): Boolean = withContext(dispatchers.io) { File(location).isFile }

    override suspend fun open(location: String): Response<Unit> = withContext(dispatchers.io) {
        responseOf { desktop.value.open(File(location)) }
    }

    override suspend fun reveal(location: String): Response<Unit> = withContext(dispatchers.io) {
        responseOf {
            val command = revealCommand(osName = System.getProperty("os.name"), file = File(location))

            // The answer is not waited for: Explorer ends with an error code even when it has shown the file.
            if (command == null) desktop.value.open(File(location).parentFile) else ProcessBuilder(command).start()
            Unit
        }
    }

    /** The folder of the app inside the downloads of the user. */
    private fun folder() = File(System.getProperty("user.home"), FOLDER)

    private companion object {
        /** Where the photos of the app lie, relative to the home of the user. */
        val FOLDER = "Downloads${File.separator}Wallify"
    }
}

/** Selects [file] in its folder; `null` where only the folder itself can be opened (Linux). */
internal fun revealCommand(osName: String, file: File): List<String>? = when {
    osName.startsWith("Mac") -> listOf("open", "-R", file.absolutePath)
    osName.startsWith("Windows") -> listOf("explorer.exe", "/select,", file.absolutePath)
    else -> null
}

/**
 * Gives this file its name only when [write] has filled it: it writes into `name.part` next to it. So a full disk or a
 * closed app never leaves a half of a photo that is later found by the name.
 */
internal fun File.writeWhole(write: (part: File) -> Unit) {
    val part = File(parentFile, "$name.part")
    try {
        write(part)
        part.moveTo(this)
    } finally {
        part.delete()
    }
}

/** Renames in one step; where the file system cannot do that, moves the usual way. */
private fun File.moveTo(target: File) {
    try {
        Files.move(toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE)
    } catch (_: AtomicMoveNotSupportedException) {
        // A network or a foreign disk: the file is whole already, so a plain move is good enough.
        Files.move(toPath(), target.toPath())
    }
}

/** `lake.jpg`, then `lake (2).jpg` and so on. */
internal fun File.freeFile(fileName: String): File {
    val name = fileName.substringBeforeLast('.')
    val extension = fileName.substringAfterLast('.')

    return generateSequence(1) { number -> number.inc() }
        .map { number -> File(this, if (number == 1) fileName else "$name ($number).$extension") }
        .first { file -> !file.exists() }
}