package org.kimoteru.wallify.core.platform.managers.files

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.ProviderInfo
import android.media.MediaScannerConnection
import android.net.Uri
import android.provider.MediaStore
import android.provider.MediaStore.Images.Media
import java.io.File
import java.io.IOException
import kotlin.io.path.createTempDirectory
import kotlin.io.path.createTempFile
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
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

    /**
     * Before Android 10 the photo goes to the folder of the app. A gallery address of it needs a permission, so the
     * app gives its own one, and the gallery is only told to look at the file.
     */
    @Test
    @Config(sdk = [28], shadows = [FakeMediaScanner::class])
    fun oldPhoneKeepsThePhotoUnderAnAddressOfTheApp() = runBlocking {
        val location = assertIs<Response.Success<String>>(store.save(picture.path, "lake.jpg")).data

        assertEquals("content://${context.packageName}.files/album/lake.jpg", location)
        val read = checkNotNull(context.contentResolver.openInputStream(Uri.parse(location)))
        assertEquals("picture", read.use { input -> input.reader().readText() })
        val file = File(FakeMediaScanner.scanned.orEmpty())
        assertEquals("Wallify", file.parentFile?.name)
        assertEquals(listOf("lake.jpg"), file.parentFile?.list()?.toList())
        assertTrue(store.exists(location))
        assertEquals(location, store.find("lake.jpg"))

        file.delete()
        assertFalse(store.exists(location))
        assertNull(store.find("lake.jpg"))
    }

    @Test
    fun halfWrittenFileNeverGetsTheName() {
        val folder = createTempDirectory("album").toFile()
        val target = File(folder, "lake.jpg")

        assertFailsWith<IOException> {
            target.writeWhole { part ->
                part.writeText("half")
                throw IOException("No space left")
            }
        }

        assertEquals(emptyList(), folder.list()?.toList())
        folder.deleteRecursively()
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

    /** The scanner of the system: it only remembers what it was told to look at. */
    // Robolectric takes only a class as a shadow, not an object.
    @Suppress("UtilityClassWithPublicConstructor")
    @Implements(MediaScannerConnection::class)
    class FakeMediaScanner {
        companion object {
            /** The last file the scanner was told about. */
            var scanned: String? = null
                private set

            @JvmStatic
            @Implementation
            fun scanFile(
                context: Context,
                paths: Array<String>,
                mimeTypes: Array<String>,
                callback: MediaScannerConnection.OnScanCompletedListener?
            ) {
                scanned = paths.single()
            }
        }
    }

    private companion object {
        const val LOCATION = "content://media/external/images/media/7"
    }
}