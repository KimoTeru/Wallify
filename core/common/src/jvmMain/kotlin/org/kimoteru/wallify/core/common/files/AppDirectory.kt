package org.kimoteru.wallify.core.common.files

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.attribute.PosixFileAttributeView
import java.nio.file.attribute.PosixFilePermissions
import org.kimoteru.wallify.core.common.log.log

private const val APP_DIRECTORY_NAME = ".wallify"

private const val OWNER_ONLY = "rwx------"

/**
 * Holds the session token, so it is closed to other users on every call: a directory left by an older version is
 * closed too. Windows has no such permissions, the user's folder is private there already.
 */
fun appDirectory(home: File = File(System.getProperty("user.home"))): File {
    val directory = File(home, APP_DIRECTORY_NAME)
    directory.mkdirs()

    try {
        Files.getFileAttributeView(directory.toPath(), PosixFileAttributeView::class.java)
            ?.setPermissions(PosixFilePermissions.fromString(OWNER_ONLY))
    } catch (exception: IOException) {
        log { "The app directory stays open to other users: ${exception.message}" }
    }

    return directory
}