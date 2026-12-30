package org.kimoteru.wallify.core.common.files

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.attribute.PosixFileAttributeView
import java.nio.file.attribute.PosixFilePermissions
import org.kimoteru.wallify.core.common.log.log

/** Name of the app's folder in the home of the user. */
private const val APP_DIRECTORY_NAME = ".wallify"

/** POSIX permissions that let in only the owner. */
private const val OWNER_ONLY = "rwx------"

/**
 * Directory of the desktop app: the database, the DataStore file with the session token and the downloaded files.
 * It is created when missing and closed to the other users of the computer on every call, so a directory left by an
 * older version is closed too. On Windows there are no such permissions: the user's folder is private there already.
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