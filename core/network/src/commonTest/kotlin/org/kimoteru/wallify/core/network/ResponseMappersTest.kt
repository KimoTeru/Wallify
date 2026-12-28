package org.kimoteru.wallify.core.network

import io.ktor.http.Url
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.kimoteru.wallify.core.model.photo.ContentFilter
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.PhotoColor
import org.kimoteru.wallify.core.model.photo.PhotoCoordinates
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.PhotosOrder
import org.kimoteru.wallify.core.model.photo.SearchOrder
import org.kimoteru.wallify.core.model.photo.UserPhotosOrder
import org.kimoteru.wallify.core.model.user.UpdateUserParams
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.core.network.api.toQuery
import org.kimoteru.wallify.core.network.json.networkJson
import org.kimoteru.wallify.core.network.model.request.user.UpdateUserRequest
import org.kimoteru.wallify.core.network.model.request.user.toRequest
import org.kimoteru.wallify.core.network.model.response.auth.TokenResponse
import org.kimoteru.wallify.core.network.model.response.collection.CollectionLinksResponse
import org.kimoteru.wallify.core.network.model.response.collection.CollectionResponse
import org.kimoteru.wallify.core.network.model.response.collection.toDomain
import org.kimoteru.wallify.core.network.model.response.photo.ExifResponse
import org.kimoteru.wallify.core.network.model.response.photo.PhotoDownloadResponse
import org.kimoteru.wallify.core.network.model.response.photo.PhotoLinksResponse
import org.kimoteru.wallify.core.network.model.response.photo.PhotoLocationResponse
import org.kimoteru.wallify.core.network.model.response.photo.PhotoResponse
import org.kimoteru.wallify.core.network.model.response.photo.PhotoUrlsResponse
import org.kimoteru.wallify.core.network.model.response.photo.PositionResponse
import org.kimoteru.wallify.core.network.model.response.photo.TagResponse
import org.kimoteru.wallify.core.network.model.response.photo.toDomain
import org.kimoteru.wallify.core.network.model.response.photo.toFileUrl
import org.kimoteru.wallify.core.network.model.response.search.SearchCollectionsResponse
import org.kimoteru.wallify.core.network.model.response.search.SearchPhotosResponse
import org.kimoteru.wallify.core.network.model.response.search.SearchUsersResponse
import org.kimoteru.wallify.core.network.model.response.search.toDomain
import org.kimoteru.wallify.core.network.model.response.stats.HistoricalStatResponse
import org.kimoteru.wallify.core.network.model.response.stats.PhotoStatisticsResponse
import org.kimoteru.wallify.core.network.model.response.stats.StatSeriesResponse
import org.kimoteru.wallify.core.network.model.response.stats.StatValueResponse
import org.kimoteru.wallify.core.network.model.response.stats.UserStatisticsResponse
import org.kimoteru.wallify.core.network.model.response.stats.toDomain
import org.kimoteru.wallify.core.network.model.response.topic.TopicLinksResponse
import org.kimoteru.wallify.core.network.model.response.user.ProfileImageResponse
import org.kimoteru.wallify.core.network.model.response.user.UserBadgeResponse
import org.kimoteru.wallify.core.network.model.response.user.UserLinksResponse
import org.kimoteru.wallify.core.network.model.response.user.UserResponse
import org.kimoteru.wallify.core.network.model.response.user.UserSocialResponse
import org.kimoteru.wallify.core.network.model.response.user.toDomain

class ResponseMappersTest {

    @Test
    fun photoKeepsOnlyWhatTheAppNeeds() {
        val photo = PhotoResponse(
            id = "p1",
            width = 100,
            height = 50,
            description = " ",
            altDescription = "man drinking coffee",
            location = PhotoLocationResponse(city = "Montreal", country = "Canada"),
            tags = listOf(TagResponse("man"), TagResponse("coffee")),
            urls = PhotoUrlsResponse(raw = "raw", regular = "regular"),
            links = PhotoLinksResponse(html = "page", downloadLocation = "track")
        ).toDomain()

        assertEquals("man drinking coffee", photo.description)
        assertEquals("Montreal, Canada", photo.location)
        assertEquals(listOf("man", "coffee"), photo.tags)
        assertEquals("page?utm_source=Wallify&utm_medium=referral", photo.htmlUrl)
        assertEquals("track", photo.downloadLocation)
        assertNull(photo.downloads)
        assertNull(photo.exif)
        assertEquals(emptyList(), photo.currentUserCollectionIds)
        assertNull(photo.user)
    }

    @Test
    fun photoKeepsItsDatesPlaceAndLicense() {
        val photo = PhotoResponse(
            id = "p1",
            createdAt = "2016-05-03T11:00:28-04:00",
            updatedAt = "2016-07-10T11:00:01-05:00",
            promotedAt = "2016-05-04T11:00:28-04:00",
            publicDomain = true,
            description = "Morning",
            altDescription = "man drinking coffee",
            location = PhotoLocationResponse(position = PositionResponse(latitude = 45.47, longitude = -73.63)),
            urls = PhotoUrlsResponse(raw = "raw")
        ).toDomain()

        assertEquals("2016-05-03T11:00:28-04:00", photo.createdAt)
        assertEquals("2016-07-10T11:00:01-05:00", photo.updatedAt)
        assertEquals("2016-05-04T11:00:28-04:00", photo.promotedAt)
        assertEquals(true, photo.isPublicDomain)
        assertEquals("Morning", photo.description)
        assertEquals("man drinking coffee", photo.altDescription)
        assertEquals(PhotoCoordinates(latitude = 45.47, longitude = -73.63), photo.coordinates)
    }

    @Test
    fun unknownPlaceHasNoCoordinates() {
        val unknown = listOf(
            PositionResponse(),
            PositionResponse(latitude = 0.0, longitude = 0.0),
            PositionResponse(latitude = 45.47)
        )

        unknown.forEach { position ->
            val photo = PhotoResponse(
                id = "p1",
                location = PhotoLocationResponse(position = position),
                urls = PhotoUrlsResponse(raw = "raw")
            ).toDomain()

            assertNull(photo.coordinates)
        }
    }

    @Test
    fun referralIsAppendedToLinksThatAlreadyHaveAQuery() {
        val photo = PhotoResponse(
            id = "p2",
            urls = PhotoUrlsResponse(raw = "raw"),
            links = PhotoLinksResponse(html = "page?a=b")
        ).toDomain()

        assertEquals("page?a=b&utm_source=Wallify&utm_medium=referral", photo.htmlUrl)
    }

    @Test
    fun missingUrlSizesFallBackToRaw() {
        val urls = PhotoUrlsResponse(raw = "raw", thumb = "thumb").toDomain()

        assertEquals("raw", urls.full)
        assertEquals("raw", urls.regular)
        assertEquals("thumb", urls.thumb)
    }

    @Test
    fun largeSizeIsAskedOfTheImageServiceAndKeepsTheTracking() {
        val urls = PhotoUrlsResponse(raw = "https://images.example.com/lake?ixid=abc&ixlib=rb").toDomain()

        assertEquals("https://images.example.com/lake?ixid=abc&ixlib=rb&w=2560&fit=max&q=85&fm=jpg", urls.large)
    }

    @Test
    fun userNameIsBuiltFromFirstAndLastNameForCurrentUser() {
        val user = UserResponse(id = "u1", username = "jimmy", firstName = "James", lastName = "Example").toDomain()

        assertEquals("James Example", user.name)
    }

    @Test
    fun userFallsBackToUsernameAndMissingAvatarSizes() {
        val response = UserResponse(
            id = "u1",
            username = "jimmy",
            profileImage = ProfileImageResponse(medium = "medium")
        )

        val user = response.toDomain()

        assertEquals("jimmy", user.name)
        assertEquals("medium", user.profileImage?.large)
        assertEquals(0, user.totalPhotos)
    }

    @Test
    fun fullProfileKeepsEveryFieldAndLinksWithTheReferral() {
        val user = UserResponse(
            id = "u1",
            username = "jane",
            name = "Jane Example",
            bio = "Rain",
            location = "Oslo",
            email = "jane@example.com",
            totalPhotos = 12,
            totalCollections = 2,
            social = UserSocialResponse(instagramUsername = "jane.example", portfolioUrl = "https://example.com"),
            links = UserLinksResponse(html = "page")
        ).toDomain()

        assertEquals(
            User(
                id = "u1",
                username = "jane",
                name = "Jane Example",
                firstName = null,
                lastName = null,
                bio = "Rain",
                location = "Oslo",
                portfolioUrl = "https://example.com",
                instagramUsername = "jane.example",
                email = "jane@example.com",
                totalPhotos = 12,
                totalCollections = 2,
                profileImage = null,
                profileUrl = "page?utm_source=Wallify&utm_medium=referral"
            ),
            user
        )
    }

    @Test
    fun blankCameraFieldsAreMissingOnes() {
        val exif = ExifResponse(make = "Sample", model = " ", aperture = "2.8", iso = 200).toDomain()

        assertEquals("Sample", exif.make)
        assertNull(exif.model)
        assertEquals("2.8", exif.aperture)
        assertEquals(200, exif.iso)
    }

    @Test
    fun idOfACollectionIsTextAndNotANumber() {
        val answer = """[{"id":"Y2TLaTf4YAs","title":"Sea"},{"id":"1580860","title":"Old one"}]"""

        val collections = networkJson.decodeFromString<List<CollectionResponse>>(answer).map { it.toDomain() }

        assertEquals(listOf("Y2TLaTf4YAs", "1580860"), collections.map { it.id })
    }

    @Test
    fun shortFormOfACollectionIsPublicAndEmpty() {
        val collection = CollectionResponse(id = "7", title = "Sea").toDomain()

        assertEquals(0, collection.totalPhotos)
        assertEquals(false, collection.isPrivate)
        assertNull(collection.coverPhoto)
        assertNull(collection.user)
    }

    @Test
    fun fullCollectionBringsItsCoverAndAuthor() {
        val collection = CollectionResponse(
            id = "7",
            title = "Sea",
            totalPhotos = 3,
            isPrivate = true,
            coverPhoto = PhotoResponse(id = "p1", urls = PhotoUrlsResponse(raw = "raw")),
            user = UserResponse(id = "u1", username = "jane")
        ).toDomain()

        assertEquals(3, collection.totalPhotos)
        assertEquals(true, collection.isPrivate)
        assertEquals("p1", collection.coverPhoto?.id)
        assertEquals("jane", collection.user?.username)
    }

    @Test
    fun searchKeepsTheOrderOfTheResults() {
        val users = SearchUsersResponse(
            results = listOf(UserResponse(id = "u2", username = "kim"), UserResponse(id = "u1", username = "jane"))
        )
        val collections = SearchCollectionsResponse(
            results = listOf(CollectionResponse(id = "9", title = "City"), CollectionResponse(id = "7", title = "Sea"))
        )

        assertEquals(listOf("u2", "u1"), users.toDomain().map { it.id })
        assertEquals(listOf("9", "7"), collections.toDomain().map { it.id })
    }

    @Test
    fun fileIsAskedForInTheWidthOfItsQuality() {
        val download = PhotoDownloadResponse(url = "https://images.example.com/p1?ixid=a")

        val widths = ImageQuality.entries.associateWith { quality ->
            Url(download.toFileUrl(photoId = "p1", quality = quality)).parameters["w"]
        }

        assertEquals(
            mapOf(
                ImageQuality.Low to "200",
                ImageQuality.Medium to "400",
                ImageQuality.High to "1080",
                ImageQuality.Original to null
            ),
            widths
        )
    }

    @Test
    fun browserSavesTheFileUnderTheNameOfThePhoto() {
        val url = Url(
            PhotoDownloadResponse(url = "https://images.example.com/p1?ixid=a").toFileUrl("p1", ImageQuality.Original)
        )

        assertEquals("a", url.parameters["ixid"])
        assertEquals("p1.jpg", url.parameters["dl"])
    }

    @Test
    fun everyChangeOfTheProfileIsSentUnderItsField() {
        val request = UpdateUserParams(portfolioUrl = "https://example.com", bio = "Rain").toRequest()

        assertEquals(UpdateUserRequest(url = "https://example.com", bio = "Rain"), request)
    }

    @Test
    fun statisticsFlattenHistoryAndTolerateMissingSeries() {
        val statistics = PhotoStatisticsResponse(
            downloads = StatSeriesResponse(
                total = 49771,
                historical = HistoricalStatResponse(change = 1474, values = listOf(StatValueResponse("2017-02-27", 16)))
            )
        ).toDomain()

        assertEquals(49771L, statistics.downloads.total)
        assertEquals(1474L, statistics.downloads.change)
        assertEquals("2017-02-27", statistics.downloads.values.single().date)
        assertEquals(0L, statistics.views.total)
        assertEquals(emptyList(), statistics.views.values)
    }

    /** What the app does not show yet is still read by its name in the answer. */
    @Test
    fun everyFieldOfAnAnswerIsRead() {
        val links = """{"self":"s","html":"h","photos":"p","related":"r"}"""

        assertEquals(
            CollectionLinksResponse(self = "s", html = "h", photos = "p", related = "r"),
            networkJson.decodeFromString<CollectionLinksResponse>(links)
        )
        assertEquals(
            TopicLinksResponse(self = "s", html = "h", photos = "p"),
            networkJson.decodeFromString<TopicLinksResponse>(links)
        )
        assertEquals(
            UserBadgeResponse(title = "Book", primary = true, slug = "book", link = "l"),
            networkJson.decodeFromString<UserBadgeResponse>(
                """{"title":"Book","primary":true,"slug":"book","link":"l"}"""
            )
        )
        assertEquals(
            TokenResponse(accessToken = "sample", tokenType = "bearer", scope = "public", createdAt = 1L),
            networkJson.decodeFromString<TokenResponse>(
                """{"access_token":"sample","token_type":"bearer","scope":"public","created_at":1}"""
            )
        )
        assertEquals(
            UserStatisticsResponse(username = "jane", views = StatSeriesResponse(total = 5)),
            networkJson.decodeFromString<UserStatisticsResponse>("""{"username":"jane","views":{"total":5}}""")
        )
        assertEquals(
            SearchPhotosResponse(total = 2, totalPages = 1),
            networkJson.decodeFromString<SearchPhotosResponse>("""{"total":2,"total_pages":1,"results":[]}""")
        )
    }

    @Test
    fun choicesGoToTheBackendInItsWords() {
        assertEquals("latest", PhotosOrder.Latest.toQuery())
        assertEquals("relevant", SearchOrder.Relevant.toQuery())
        assertEquals("popular", UserPhotosOrder.Popular.toQuery())
        assertEquals("landscape", PhotoOrientation.Landscape.toQuery())
        assertEquals("high", ContentFilter.High.toQuery())
        assertEquals("black_and_white", PhotoColor.BlackAndWhite.toQuery())
        assertEquals("blue", PhotoColor.Blue.toQuery())
    }
}