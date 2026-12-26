package org.kimoteru.wallify.core.platform.managers.files

import android.app.Application
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.ProviderInfo
import android.media.MediaScannerConnection
import android.provider.MediaStore
import android.provider.MediaStore.Images.Media
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.io.path.createTempFile
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchersImpl
import org.kimoteru.wallify.core.common.response.Response
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowContentResolver

/** The gallery is [FakeGallery]: how the real one shows the photo is looked at on a phone. */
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

    @Test
    fun savedPhotoIsInTheGalleryWholeAndUnderItsName() = withGallery { gallery ->
        val location = assertIs<Response.Success<String>>(store.save(picture.path, "lake.jpg")).data

        val saved = gallery.pictures.values.single()
        assertEquals("lake.jpg", saved.getAsString(Media.DISPLAY_NAME))
        assertEquals("Pictures/Wallify", saved.getAsString(Media.RELATIVE_PATH))
        assertEquals(0, saved.getAsInteger(Media.IS_PENDING))
        assertEquals("picture", gallery.fileOf(1).readText())
        assertTrue(store.exists(location))
        assertEquals(location, store.find("lake.jpg"))
        assertNull(store.find("another.jpg"))
    }

    /** Otherwise the gallery would keep an empty picture nobody can open. */
    @Test
    fun photoThatDidNotFitLeavesNothingBehind() = withGallery { gallery ->
        gallery.isFull = true

        assertIs<Response.Error>(store.save(picture.path, "lake.jpg"))

        assertTrue(gallery.pictures.isEmpty())
    }

    @Test
    fun rowOfADeletedPictureIsNotAPhoto() = withGallery { gallery ->
        store.save(picture.path, "lake.jpg")
        gallery.fileOf(1).delete()

        assertNull(store.find("lake.jpg"))
    }

    /** Before Android 10 the photo goes to the folder of the app, and the gallery is told to look at it. */
    @Test
    @Config(sdk = [28], shadows = [FakeMediaScanner::class])
    fun oldPhoneIsToldAboutTheNewPicture() = withGallery { gallery ->
        FakeMediaScanner.gallery = gallery

        val location = assertIs<Response.Success<String>>(store.save(picture.path, "lake.jpg")).data

        val file = File(FakeMediaScanner.scanned.orEmpty())
        assertEquals("picture", file.readText())
        assertEquals("Wallify", file.parentFile?.name)
        assertEquals(LOCATION.replaceAfterLast('/', "1"), location)

        gallery.fileOf(1).writeText("picture")
        assertEquals(location, store.find("lake.jpg"))
    }

    @Test
    @Config(sdk = [28], shadows = [FakeMediaScanner::class])
    fun pictureTheOldGalleryDidNotTakeIsAnError() = withGallery {
        FakeMediaScanner.gallery = null

        assertIs<Response.Error>(store.save(picture.path, "lake.jpg"))
    }

    private fun withGallery(check: suspend (gallery: FakeGallery) -> Unit) = runBlocking {
        val folder = createTempDirectory("gallery").toFile()
        val gallery = FakeGallery(folder)
        gallery.attachInfo(
            context,
            ProviderInfo().apply {
                authority = MediaStore.AUTHORITY
                exported = true
            }
        )
        ShadowContentResolver.registerProviderInternal(MediaStore.AUTHORITY, gallery)
        try {
            check(gallery)
        } finally {
            folder.deleteRecursively()
        }
    }

    /** The scanner of the system: it puts the file into the [gallery], or answers nothing without one. */
    // Robolectric takes only a class as a shadow, not an object.
    @Suppress("UtilityClassWithPublicConstructor")
    @Implements(MediaScannerConnection::class)
    class FakeMediaScanner {
        companion object {
            internal var gallery: FakeGallery? = null
            var scanned: String? = null
                private set

            @JvmStatic
            @Implementation
            fun scanFile(
                context: Context,
                paths: Array<String>,
                mimeTypes: Array<String>,
                callback: MediaScannerConnection.OnScanCompletedListener
            ) {
                val path = paths.single().also { scanned = it }
                val row = ContentValues().apply {
                    @Suppress("DEPRECATION")
                    put(Media.DATA, path)
                    put(Media.DISPLAY_NAME, File(path).name)
                }

                callback.onScanCompleted(path, gallery?.insert(Media.EXTERNAL_CONTENT_URI, row))
            }
        }
    }

    private companion object {
        const val LOCATION = "content://media/external/images/media/7"
    }
}