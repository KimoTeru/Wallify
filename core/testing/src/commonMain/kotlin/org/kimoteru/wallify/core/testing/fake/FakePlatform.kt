package org.kimoteru.wallify.core.testing.fake

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.model.wallpaper.LockScreenWallpaper
import org.kimoteru.wallify.core.model.wallpaper.WallpaperPlacement
import org.kimoteru.wallify.core.platform.managers.auth.AuthBrowser
import org.kimoteru.wallify.core.platform.managers.clipboard.ClipboardManager
import org.kimoteru.wallify.core.platform.managers.files.PhotoFileStore
import org.kimoteru.wallify.core.platform.managers.image.ImageCacheManager
import org.kimoteru.wallify.core.platform.managers.image.PhotoTop
import org.kimoteru.wallify.core.platform.managers.image.PhotoTopReader
import org.kimoteru.wallify.core.platform.managers.intent.IntentNavigator
import org.kimoteru.wallify.core.platform.managers.share.ShareManager
import org.kimoteru.wallify.core.platform.managers.system.DeviceTier
import org.kimoteru.wallify.core.platform.managers.system.SystemFeatures
import org.kimoteru.wallify.core.platform.managers.wallpaper.WallpaperSetter
import org.kimoteru.wallify.core.platform.time.ClockFormat
import org.kimoteru.wallify.core.platform.time.TimeProvider
import org.kimoteru.wallify.core.platform.time.TimeZoneProvider

/** Everything runs on the dispatcher of the test. */
class FakeAppDispatchers(dispatcher: CoroutineDispatcher) : AppDispatchers {
    override val io: CoroutineDispatcher = dispatcher
    override val main: CoroutineDispatcher = dispatcher
    override val default: CoroutineDispatcher = dispatcher
    override val unconfined: CoroutineDispatcher = dispatcher
}

/** A clock that stands still until the test moves [now]. */
class FakeTimeProvider(var now: Long = 0L) : TimeProvider {
    override fun nowEpochMillis(): Long = now
}

/** The 12 or 24 hour clock of the test, not of the computer that runs it. */
class FakeClockFormat(override val is24Hour: Boolean = true) : ClockFormat

/** The same offset all year round; UTC by default. */
class FakeTimeZoneProvider(var offsetMillis: Long = 0L) : TimeZoneProvider {
    override fun offsetMillis(epochMillis: Long): Long = offsetMillis
}

/**
 * A user who comes back from the authorization page at once with the address [redirectedTo], or never (`null`).
 * [failure] is thrown instead: a browser that did not open, a cancelled sign-in.
 */
class FakeAuthBrowser(
    private val redirectedTo: String? = "$REDIRECT_URI?code=sample-code",
    private val failure: Throwable? = null
) : AuthBrowser {
    /** The authorization page that was opened, `null` while none was. */
    var openedUrl: String? = null
        private set

    override val redirectUri: String = REDIRECT_URI

    override suspend fun open(
        authorizationUrl: String,
        isAnswer: (String) -> Boolean
    ): String? {
        openedUrl = authorizationUrl
        failure?.let { throw it }
        return redirectedTo?.takeIf(isAnswer)
    }

    companion object {
        /** The return address of the fake, for a test to build an answer on. */
        const val REDIRECT_URI: String = "wallify://oauth/callback"
    }
}

/** Asks the app to confirm every copy, like a system without its own message. */
class FakeClipboardManager : ClipboardManager {
    /** What was put on the clipboard, in order. */
    val copiedTexts = mutableListOf<String>()

    override fun copyText(text: String, onCopied: () -> Unit) {
        copiedTexts += text
        onCopied()
    }
}

/** Counts how many times the image cache was emptied. */
class FakeImageCacheManager : ImageCacheManager {
    /** For a test to check that the pictures of a user do not outlive the session. */
    var clearCalls = 0
        private set

    override suspend fun clear() {
        clearCalls++
    }
}

/** The tops of the photos by their addresses; any other photo cannot be loaded. */
class FakePhotoTopReader : PhotoTopReader {
    /** The tops the test has given, by the address of the photo. */
    val tops = mutableMapOf<String, PhotoTop>()

    override suspend fun read(url: String): PhotoTop? = tops[url]
}

/** A folder of the user in memory: the names of the saved files with what [readSaved] finds in them. */
class FakePhotoFileStore(
    override val canReveal: Boolean = true,
    private val readSaved: (path: String) -> String = { path -> path }
) : PhotoFileStore {
    /** The saved files: the name and what [readSaved] has read at the time of saving. */
    val saved = mutableMapOf<String, String>()

    /** Files asked to be opened, in order. */
    val opened = mutableListOf<String>()

    /** Files asked to be shown in their folder, in order. */
    val revealed = mutableListOf<String>()

    override suspend fun save(filePath: String, fileName: String): Response<String> {
        saved[fileName] = readSaved(filePath)
        return Response.Success(fileName)
    }

    override suspend fun find(fileName: String): String? = fileName.takeIf { it in saved }

    override suspend fun exists(location: String): Boolean = location in saved

    override suspend fun open(location: String): Response<Unit> {
        opened += location
        return Response.Success(Unit)
    }

    override suspend fun reveal(location: String): Response<Unit> {
        revealed += location
        return Response.Success(Unit)
    }
}

/** Remembers the files instead of changing the desktop. */
class FakeWallpaperSetter : WallpaperSetter {
    override val lockScreen: LockScreenWallpaper = LockScreenWallpaper.Own
    override val screenRatio: Float = 0.5f

    /** Files that have become the wallpaper, in order. */
    val setFiles = mutableListOf<String>()

    /** Where each of [setFiles] was put. */
    val placements = mutableListOf<WallpaperPlacement>()

    /** Answer instead of a success. */
    var failure: ResponseError? = null

    /** The system is busy with the picture until the test completes it. */
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun set(location: String, name: String, placement: WallpaperPlacement): Response<Unit> {
        gate?.await()
        failure?.let { return Response.Error(it) }
        setFiles += location
        placements += placement
        return Response.Success(Unit)
    }

    override suspend fun openLockScreenSettings(): Response<Unit> = Response.Success(Unit)
}

/** Remembers the links instead of opening the menu of the system. */
class FakeShareManager : ShareManager {
    /** The shared links, in order. */
    val sharedUrls = MutableStateFlow(emptyList<String>())

    /** Answer instead of a success: the system has no share menu. */
    var failure: ResponseError? = null

    override suspend fun shareLink(url: String, title: String): Response<Unit> {
        failure?.let { return Response.Error(it) }
        sharedUrls.update { it + url }
        return Response.Success(Unit)
    }
}

/** A system where the app draws the window itself, unless the test says otherwise. */
class FakeSystemFeatures(
    override val hasSystemFrame: Boolean = false,
    override val hasCommandKey: Boolean = false,
    override val hasSystemSplash: Boolean = false,
    override val deviceTier: DeviceTier = DeviceTier.High
) : SystemFeatures

/** Remembers the addresses instead of opening a browser. */
class FakeIntentNavigator : IntentNavigator {
    /** The addresses asked to be opened, in order. */
    val openedUrls = mutableListOf<String>()

    override fun openAppSettings() = Unit

    override fun openNotificationSettings() = Unit

    override fun openUrl(url: String) {
        openedUrls += url
    }
}