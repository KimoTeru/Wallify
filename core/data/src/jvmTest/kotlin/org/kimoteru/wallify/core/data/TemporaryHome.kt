package org.kimoteru.wallify.core.data

import java.io.File
import kotlin.io.path.createTempDirectory

/** Moves the folder of the app into a temporary one, so a test never touches the files of the installed app. */
internal class TemporaryHome : AutoCloseable {
    private val realHome: String = System.getProperty(HOME)
    private val directory: File = createTempDirectory("wallify-home").toFile()

    init {
        System.setProperty(HOME, directory.absolutePath)
    }

    fun files(): List<String> = directory.walk().filter { it.isFile }.map { it.name }.toList()

    override fun close() {
        System.setProperty(HOME, realHome)
        directory.deleteRecursively()
    }

    private companion object {
        const val HOME = "user.home"
    }
}