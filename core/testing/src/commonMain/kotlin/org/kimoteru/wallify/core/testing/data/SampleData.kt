package org.kimoteru.wallify.core.testing.data

import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoCoordinates
import org.kimoteru.wallify.core.model.photo.PhotoExif
import org.kimoteru.wallify.core.model.settings.AnimationSpeed
import org.kimoteru.wallify.core.model.settings.GlassMode
import org.kimoteru.wallify.core.model.settings.GlassSettings
import org.kimoteru.wallify.core.model.settings.GraphicsMode
import org.kimoteru.wallify.core.model.settings.HapticSettings
import org.kimoteru.wallify.core.model.settings.HapticStrength
import org.kimoteru.wallify.core.model.settings.MotionSettings
import org.kimoteru.wallify.core.model.settings.PhotoLayout
import org.kimoteru.wallify.core.model.settings.ScreenLayout
import org.kimoteru.wallify.core.model.settings.SupportedLanguages
import org.kimoteru.wallify.core.model.settings.ThemeMode
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.model.stats.DailyRequests
import org.kimoteru.wallify.core.model.stats.EndpointStat
import org.kimoteru.wallify.core.model.stats.RateLimit
import org.kimoteru.wallify.core.model.stats.RequestStats
import org.kimoteru.wallify.core.model.stats.StatPoint
import org.kimoteru.wallify.core.model.stats.StatSeries
import org.kimoteru.wallify.core.model.stats.Statistics
import org.kimoteru.wallify.core.model.topic.Topic
import org.kimoteru.wallify.core.model.user.ProfileImage
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.core.model.window.WindowGeometry

/**
 * A small photo service in memory: what the fake repositories answer with when a test sets nothing else. The parts fit
 * together (the author of a photo is one of [users], its collections are among [collections]) and cover the edges: a
 * photo without anything optional, very tall and very wide ones, a private collection, a topic of drawings, a user
 * without a picture. Everything is made up; no real account, token or address is here.
 */
object SampleData {

    /** A token of a signed-in session, not a real one. */
    const val AUTH_TOKEN: String = "sample-token"

    /** The signed-in user: the only one whose email the service tells. */
    val currentUser: User = User(
        id = "u1",
        username = "jane",
        name = "Jane Example",
        firstName = "Jane",
        lastName = "Example",
        bio = "Mountains and rain",
        location = "Oslo",
        portfolioUrl = "https://example.com/jane",
        instagramUsername = "jane.example",
        email = "jane@example.com",
        totalPhotos = 12,
        totalCollections = 2,
        profileImage = profileImage("u1"),
        profileUrl = "https://example.com/@jane"
    )

    /** Every user the service knows, the signed-in one first. */
    val users: List<User> = listOf(
        currentUser,
        user(id = "u2", username = "kim", name = "Kim Sample", profileImage = profileImage("u2")),
        user(id = "u3", username = "lee", name = "Lee Placeholder", location = "Seoul", totalPhotos = 3),
        user(id = "u4", username = "nobody", name = "No Body")
    )

    /** Photos of every shape, the last one without anything optional. */
    val photos: List<Photo> = listOf(
        photo(
            id = "lake",
            width = 6000,
            height = 4000,
            color = "#26404D",
            description = "A lake before the rain",
            altDescription = "gray clouds over calm water",
            createdAt = "2024-05-03T11:00:28Z",
            updatedAt = "2024-07-10T11:00:01Z",
            promotedAt = "2024-05-04T09:30:00Z",
            isPublicDomain = false,
            htmlUrl = "https://example.com/photos/lake",
            location = "Oslo, Norway",
            coordinates = PhotoCoordinates(latitude = 59.9139, longitude = 10.7522),
            tags = listOf("lake", "rain", "morning"),
            downloads = 12_345,
            exif = PhotoExif(
                make = "Sample",
                model = "One",
                exposureTime = "1/250",
                aperture = "2.8",
                focalLength = "35.0",
                iso = 200
            ),
            collectionIds = listOf("7"),
            user = currentUser
        ),
        photo(id = "street", width = 4000, height = 6000, color = "#D9A441", tags = listOf("street"), user = users[1]),
        photo(id = "wall", width = 3000, height = 3000, color = "#C0C0C0", description = "A wall", user = users[1]),
        photo(id = "tower", width = 1000, height = 5000, color = "#0B0B0B", downloads = 7, user = users[2]),
        photo(id = "horizon", width = 9000, height = 1500, color = "#F3F3F3", downloads = 900, user = users[2]),
        // Nothing the service may leave out.
        photo(id = "bare")
    )

    /** Collections: a full one, a private one, one of another user and an empty one. */
    val collections: List<PhotoCollection> = listOf(
        collection(
            id = "7",
            title = "Sea",
            description = "Waves and boats",
            totalPhotos = 2,
            coverPhoto = photos[0],
            user = currentUser
        ),
        collection(id = "8", title = "Drafts", isPrivate = true, user = currentUser),
        collection(id = "9", title = "City", totalPhotos = 3, coverPhoto = photos[1], user = users[1]),
        collection(id = "Y2TLaTf4YAs", title = "Empty")
    )

    /** Topics of photos and one of drawings. */
    val topics: List<Topic> = listOf(
        topic("nature", title = "Nature", description = "Forests and lakes", totalPhotos = 3, coverPhoto = photos[0]),
        topic("travel", title = "Travel", totalPhotos = 2, coverPhoto = photos[4]),
        topic("drawings", title = "Drawings", isIllustration = true)
    )

    /** Downloads and views of a photo or a user over a month. */
    val statistics: Statistics = Statistics(
        downloads = series(total = 1_234_567, perDay = 10),
        views = series(total = 98_765_432, perDay = 1_000)
    )

    /** Requests the app has made: by endpoint, by day and against the limit. */
    val requestStats: RequestStats = RequestStats(
        total = 13,
        endpoints = listOf(
            EndpointStat(endpoint = "GET /photos", count = 8),
            EndpointStat(endpoint = "GET /photos/{id}", count = 4),
            EndpointStat(endpoint = "PUT /me", count = 1)
        ),
        rateLimit = RateLimit(limit = 50, remaining = 37),
        daily = listOf(DailyRequests(day = 20_000, count = 4), DailyRequests(day = 20_001, count = 9))
    )

    /** Settings of a user who has changed every one of them. */
    val userSettings: UserSettings = UserSettings(
        graphicsMode = GraphicsMode.Balanced,
        languageTag = SupportedLanguages.last().tag,
        themeMode = ThemeMode.Night,
        glassMode = GlassMode.Frosted,
        glass = GlassSettings(transparency = 80, blur = 20, refraction = 65, highlight = 0),
        animationSpeed = AnimationSpeed.Fast,
        motion = MotionSettings(
            isEnabledTransitions = false,
            isEnabledEntrances = false,
            isEnabledPresses = false,
            isEnabledParallax = false
        ),
        haptics = HapticSettings(strength = HapticStrength.Strong, isEnabledPresses = false),
        photoLayout = PhotoLayout.Grid,
        photoColumns = 3,
        screenLayout = ScreenLayout.Expanded,
        listImageQuality = ImageQuality.Low,
        detailImageQuality = ImageQuality.Original,
        downloadImageQuality = ImageQuality.High
    )

    /** A desktop window the user has moved and resized. */
    val windowGeometry: WindowGeometry = WindowGeometry(width = 1_100f, height = 800f, x = 40f, y = 60f)

    /** Avatar addresses of a sample user. */
    private fun profileImage(id: String): ProfileImage = ProfileImage(
        small = "https://images.example.com/$id/small",
        medium = "https://images.example.com/$id/medium",
        large = "https://images.example.com/$id/large"
    )

    /** Thirty days of statistics with the same number each day. */
    private fun series(total: Long, perDay: Long): StatSeries {
        val values = List(30) { index ->
            val day = (index + 1).toString().padStart(2, '0')
            StatPoint(date = "2026-01-$day", value = perDay)
        }
        return StatSeries(total = total, change = values.sumOf { it.value }, values = values)
    }
}