package org.kimoteru.wallify.core.platform.managers.files

import java.awt.Desktop
import java.io.File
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
            File(filePath).copyTo(target)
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

    private fun folder() = File(System.getProperty("user.home"), FOLDER)

    private companion object {
        val FOLDER = "Downloads${File.separator}Wallify"
    }
}

/** Selects [file] in its folder; `null` where only the folder itself can be opened (Linux). */
internal fun revealCommand(osName: String, file: File): List<String>? = when {
    osName.startsWith("Mac") -> listOf("open", "-R", file.absolutePath)
    osName.startsWith("Windows") -> listOf("explorer.exe", "/select,", file.absolutePath)
    else -> null
}

/** `lake.jpg`, then `lake (2).jpg` and so on. */
internal fun File.freeFile(fileName: String): File {
    val name = fileName.substringBeforeLast('.')
    val extension = fileName.substringAfterLast('.')

    return generateSequence(1) { number -> number.inc() }
        .map { number -> File(this, if (number == 1) fileName else "$name ($number).$extension") }
        .first { file -> !file.exists() }
}