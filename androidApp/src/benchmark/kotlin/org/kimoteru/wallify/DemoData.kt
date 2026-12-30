package org.kimoteru.wallify

import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.download.DownloadStatus
import org.kimoteru.wallify.core.model.download.PhotoDownload
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoCoordinates
import org.kimoteru.wallify.core.model.photo.PhotoExif
import org.kimoteru.wallify.core.model.stats.DailyRequests
import org.kimoteru.wallify.core.model.stats.EndpointStat
import org.kimoteru.wallify.core.model.stats.RateLimit
import org.kimoteru.wallify.core.model.stats.RequestStats
import org.kimoteru.wallify.core.model.stats.StatPoint
import org.kimoteru.wallify.core.model.stats.StatSeries
import org.kimoteru.wallify.core.model.stats.Statistics
import org.kimoteru.wallify.core.model.topic.Topic
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.core.testing.data.SampleData
import org.kimoteru.wallify.core.testing.data.collection
import org.kimoteru.wallify.core.testing.data.photo
import org.kimoteru.wallify.core.testing.data.topic
import org.kimoteru.wallify.core.testing.data.user

/** Photos of the feed: enough for a long scroll. */
private const val PHOTOS = 120

/** Days of the statistics charts. */
private const val DAYS = 30

/** The first day of the request history, counted from 1970. */
private const val FIRST_DAY = 20_000L

/** Bytes in a megabyte, for the sizes of the downloads. */
private const val MEGABYTE = 1_000_000L

/** Where a demo photo was taken. */
private class Place(val name: String, val latitude: Double, val longitude: Double)

/** Places the photos take in turn. */
private val Places = listOf(
    Place("Oslo, Norway", latitude = 59.9139, longitude = 10.7522),
    Place("Bishkek, Kyrgyzstan", latitude = 42.8746, longitude = 74.5698),
    Place("Seoul, South Korea", latitude = 37.5665, longitude = 126.978),
    Place("Lisbon, Portugal", latitude = 38.7223, longitude = -9.1393)
)

/** Descriptions of the photos and collections, taken in turn. */
private val Descriptions = listOf(
    "A lake before the rain", "Morning over the mountains", "Lights of the night city", "Waves on the shore",
    "A road through the forest", "Snow on the peaks"
)

/** Sets of tags, taken in turn, for the search to find. */
private val Subjects = listOf(
    listOf("lake", "rain", "morning"), listOf("mountains", "snow"), listOf("city", "night", "street"),
    listOf("sea", "waves"), listOf("forest", "road"), listOf("winter", "peaks")
)

/** Titles of the many collections that make their lists long. */
private val CollectionNames = listOf(
    "Mountains", "Night city", "Forest", "Winter morning", "Architecture", "Minimalism", "Flowers", "Roads", "Desert",
    "Autumn", "Animals", "Textures", "Stars", "Rain", "Coffee", "Old streets", "Bridges", "Sunsets", "Islands", "Fog"
)

/**
 * What the app shows instead of the backend in the builds for measurements and for a demonstration: every screen is
 * full, every optional field is met somewhere, and a few things are empty on purpose, for they are met in life too.
 * Everything is made up.
 */
internal class DemoData(pictures: DemoPictures) {

    /** The signed-in user of the demo. */
    val currentUser: User = SampleData.currentUser.copy(
        totalPhotos = PHOTOS / 2,
        totalCollections = CollectionNames.size,
        profileImage = pictures.avatar(0)
    )

    /** Half of the photos are by the signed-in user: their profile is as long as the feed. */
    private val others: List<User> = listOf(
        user("u2", "kim", "Kim Sample", "Streets and people", "Seoul", totalPhotos = 20, totalCollections = 3),
        user("u3", "lee", "Lee Placeholder", "Only film", "Lisbon", totalPhotos = 20, totalCollections = 2),
        user("u4", "maya", "Maya Specimen", bio = "Lakes of Kyrgyzstan", location = "Bishkek", totalPhotos = 20)
    ).mapIndexed { index, user -> user.copy(profileImage = pictures.avatar(index + 1)) }

    /** Everyone a screen can open. */
    val users: List<User> = listOf(currentUser) + others

    /** The photos of the feed, the search, the topics and the profiles. */
    val photos: List<Photo> = List(PHOTOS) { index ->
        val place = Places[index % Places.size]
        val day = (index % 28 + 1).toString().padStart(2, '0')

        photo(
            id = "sample-$index",
            width = pictures.width,
            height = pictures.heightOf(index % DemoPictures.PHOTOS),
            color = pictures.colorOf(index),
            description = Descriptions[index % Descriptions.size],
            createdAt = "2025-05-${day}T11:00:28Z",
            updatedAt = "2025-07-${day}T11:00:01Z",
            promotedAt = "2025-05-${day}T09:30:00Z".takeIf { index % 3 == 0 },
            isPublicDomain = index % 5 == 0,
            htmlUrl = "https://example.com/photos/sample-$index",
            location = place.name,
            coordinates = PhotoCoordinates(latitude = place.latitude, longitude = place.longitude),
            // Every photo is found by these two: the results of a search are as long as the feed.
            tags = (Subjects[index % Subjects.size] + listOf("wallpaper", "lake")).distinct(),
            downloads = 1_200 + index * 137,
            // Some photographers do not share it.
            exif = exif(index).takeIf { index % 4 != 3 },
            collectionIds = if (index == 0) listOf("7") else emptyList(),
            user = if (index % 2 == 0) currentUser else others[index / 2 % others.size]
        ).copy(urls = pictures.photo(index % DemoPictures.PHOTOS))
    }

    /** A few collections with meant cases (private, empty) and many for a long list. */
    val collections: List<PhotoCollection> = listOf(
        collection("7", "Sea", "Waves and boats", totalPhotos = 24, coverPhoto = photos[3], user = currentUser),
        collection("8", "Drafts", totalPhotos = 5, isPrivate = true, coverPhoto = photos[5], user = currentUser),
        collection("9", "City", "Lights and streets", totalPhotos = 48, coverPhoto = photos[2], user = others[0]),
        collection("10", "Empty", user = currentUser)
    ) + List(CollectionNames.size * 2) { index ->
        val name = CollectionNames[index % CollectionNames.size]

        collection(
            id = "sample-$index",
            title = if (index < CollectionNames.size) name else "$name II",
            description = Descriptions[index % Descriptions.size],
            totalPhotos = 12 + index * 3,
            coverPhoto = photos[index + 6],
            user = users[index % users.size]
        )
    }

    /** The topics of the topics screen. */
    val topics: List<Topic> = listOf(
        "Nature" to "Forests and lakes", "Travel" to "Roads and far places", "Architecture" to "Lines and light",
        "Street" to "People of the city", "Winter" to "Snow and silence", "Textures" to "Patterns up close",
        "Animals" to "Wild and at home", "Film" to "Grain and soft colors"
    ).mapIndexed { index, (title, description) ->
        topic(
            slug = title.lowercase(),
            title = title,
            description = description,
            totalPhotos = PHOTOS + index * 40,
            coverPhoto = photos[index + 1]
        )
    }

    /** Downloads and views of the profile statistics. */
    val statistics: Statistics = Statistics(
        downloads = series(total = 1_234_567, perDay = 900),
        views = series(total = 98_765_432, perDay = 42_000)
    )

    /** Requests of each day, for the chart of the request statistics. */
    val days: List<DailyRequests> = List(DAYS) { index ->
        DailyRequests(day = FIRST_DAY + index, count = 4L + index * 7 % 23)
    }

    /** The request statistics of the settings. */
    val requestStats: RequestStats = RequestStats(
        total = 486,
        endpoints = listOf(
            EndpointStat(endpoint = "GET /photos", count = 214),
            EndpointStat(endpoint = "GET /photos/{id}", count = 121),
            EndpointStat(endpoint = "GET /search/photos", count = 74),
            EndpointStat(endpoint = "GET /topics/{id}/photos", count = 52),
            EndpointStat(endpoint = "PUT /me", count = 25)
        ),
        rateLimit = RateLimit(limit = 50, remaining = 37),
        daily = days
    )

    /** One of every state. */
    val downloads: List<PhotoDownload> = listOf(
        download(photos[1], DownloadStatus.Running, receivedBytes = 3 * MEGABYTE),
        download(photos[2], DownloadStatus.Failed),
        download(photos[4], DownloadStatus.Done, receivedBytes = 8 * MEGABYTE),
        download(photos[6], DownloadStatus.Done, receivedBytes = 8 * MEGABYTE)
    )

    /** Camera facts of the photo at [index]. */
    private fun exif(index: Int): PhotoExif = PhotoExif(
        make = "Sample",
        model = if (index % 2 == 0) "One" else "Two",
        exposureTime = "1/${125 * (index % 4 + 1)}",
        aperture = "2.8",
        focalLength = "35.0",
        iso = 100 * (index % 4 + 1)
    )

    /** A download of [photo] in the given state. */
    private fun download(photo: Photo, status: DownloadStatus, receivedBytes: Long = 0L) = PhotoDownload(
        id = PhotoDownload.idOf(photo.id, ImageQuality.High),
        photoId = photo.id,
        author = photo.user?.name.orEmpty(),
        previewUrl = photo.urls.small,
        quality = ImageQuality.High,
        status = status,
        receivedBytes = receivedBytes,
        totalBytes = 8 * MEGABYTE
    )

    /** A chart of [DAYS] days around [perDay], uneven so that it looks alive. */
    private fun series(total: Long, perDay: Long): StatSeries {
        val values = List(DAYS) { index ->
            val day = (index + 1).toString().padStart(2, '0')
            StatPoint(date = "2026-01-$day", value = perDay + perDay * (index * 7 % 11) / 10)
        }

        return StatSeries(total = total, change = values.sumOf { it.value }, values = values)
    }
}