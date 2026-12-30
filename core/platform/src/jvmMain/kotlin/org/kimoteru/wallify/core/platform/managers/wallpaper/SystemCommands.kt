package org.kimoteru.wallify.core.platform.managers.wallpaper

import java.io.File
import java.util.concurrent.TimeUnit
import org.koin.core.annotation.Singleton

/** A command that has not ended by then hangs and is killed. */
private const val TIMEOUT_SECONDS = 20L

/** Programs of the system the app runs. Behind an interface, so that a test does not change the desktop of its user. */
fun interface SystemCommands {
    /** Waits for [command] and throws what it has said when it fails; it finds [picture] in its environment. */
    fun run(command: List<String>, picture: File?)
}

/** Runs the commands as processes of the system. */
@Singleton
class ProcessSystemCommands : SystemCommands {
    override fun run(command: List<String>, picture: File?) {
        val process = ProcessBuilder(command)
            .redirectErrorStream(true)
            .apply { picture?.let { environment()[PICTURE_VARIABLE] = it.absolutePath } }
            .start()
        process.outputStream.close()

        if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
            process.destroyForcibly()
            error("${command.first()} did not finish in time")
        }

        val output = process.inputStream.bufferedReader().readText()
        check(process.exitValue() == 0) { "${command.first()} failed: $output" }
    }
}