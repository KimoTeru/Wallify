package org.kimoteru.wallify.core.common.log

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class LogTest {

    private val writers = Logger.config.logWriterList

    @AfterTest
    fun returnWriters() = Logger.setLogWriters(writers)

    @Test
    fun lineWithoutATagIsFoundByTheNameOfTheApp() {
        val lines = mutableListOf<String>()
        Logger.setLogWriters(
            object : LogWriter() {
                override fun log(severity: Severity, message: String, tag: String, throwable: Throwable?) {
                    lines += "$tag: $message"
                }
            }
        )

        log { "started" }
        log(tag = "Api") { "answered" }

        assertEquals(listOf("Wallify: started", "Api: answered"), lines)
    }
}