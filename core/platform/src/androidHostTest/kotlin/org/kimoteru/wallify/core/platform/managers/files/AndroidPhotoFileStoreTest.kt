package org.kimoteru.wallify.core.platform.managers.files

import android.app.Application
import android.content.Intent
import java.io.File
import kotlin.io.path.createTempFile
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchersImpl
import org.kimoteru.wallify.core.common.response.Response
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

/**
 * Only what does not need a real gallery: Robolectric has no `MediaStore` behind its resolver, so a saved photo is
 * looked at on a phone.
 */
@RunWith(RobolectricTestRunner::class)
class AndroidPhotoFileStoreTest {

    private val context: Application = RuntimeEnvironment.getApplication()
    private val store = AndroidPhotoFileStore(context, AppDispatchersImpl())
    private val picture: File = createTempFile("lake", ".jpg").toFile().apply { writeText("picture") }

    @AfterTest
    fun deletePicture() {
        picture.delete()
    }

    @Test
    fun galleryOpensThePictureInsteadOfItsFolder() = runBlocking {
        assertFalse(store.canReveal)

        listOf(store.open(LOCATION), store.reveal(LOCATION)).forEach { answer ->
            assertIs<Response.Success<Unit>>(answer)

            val started = checkNotNull(shadowOf(context).nextStartedActivity)
            assertEquals(Intent.ACTION_VIEW, started.action)
            assertEquals(LOCATION, started.dataString)
            assertEquals("image/jpeg", started.type)
        }
    }

    @Test
    fun deletedPictureIsNotThere() = runBlocking {
        assertFalse(store.exists(LOCATION))
        assertEquals(null, store.find("lake.jpg"))
    }

    @Test
    fun missingFileIsAnErrorAndNotACrash() = runBlocking<Unit> {
        assertIs<Response.Error>(store.save("${picture.path}.gone", "lake.jpg"))
    }

    private companion object {
        const val LOCATION = "content://media/external/images/media/7"
    }
}