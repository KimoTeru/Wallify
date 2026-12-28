package org.kimoteru.wallify.core.network

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.Json
import org.kimoteru.wallify.core.network.model.response.auth.TokenResponse
import org.kimoteru.wallify.core.network.model.response.collection.CollectionPhotoChangeResponse
import org.kimoteru.wallify.core.network.model.response.stats.UserStatisticsResponse
import org.kimoteru.wallify.core.network.model.response.topic.TopicLinksResponse
import org.kimoteru.wallify.core.network.model.response.user.UserBadgeResponse

/** The names of the backend: a misspelt one is silently `null`, for these fields are optional. */
class ResponseFieldsTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun changeOfACollectionTellsWhoAndWhenDidIt() {
        val answer = json.decodeFromString<CollectionPhotoChangeResponse>(
            """
            {
              "photo": {"id": "lake", "urls": $URLS},
              "collection": {
                "id": "sea",
                "title": "Sea",
                "links": {"self": "self", "html": "html", "photos": "photos", "related": "related"}
              },
              "user": {"id": "jane", "username": "jane"},
              "created_at": "2026-01-02"
            }
            """
        )

        assertEquals("lake", answer.photo.id)
        assertEquals("jane", answer.user?.username)
        assertEquals("2026-01-02", answer.createdAt)
        assertEquals(
            listOf("self", "html", "photos", "related"),
            answer.collection.links?.run { listOf(self, html, photos, related) }
        )
    }

    @Test
    fun linksOfATopicAreRead() {
        val links = json.decodeFromString<TopicLinksResponse>(
            """{"self": "self", "html": "html", "photos": "photos"}"""
        )

        assertEquals(listOf("self", "html", "photos"), links.run { listOf(self, html, photos) })
    }

    @Test
    fun badgeOfAnAuthorIsRead() {
        val badge = json.decodeFromString<UserBadgeResponse>(
            """{"title": "Book contributor", "primary": true, "slug": "book", "link": "https://example.com"}"""
        )

        assertEquals(UserBadgeResponse("Book contributor", true, "book", "https://example.com"), badge)
        assertEquals(
            listOf("Book contributor", true, "book", "https://example.com"),
            badge.run { listOf(title, primary, slug, link) }
        )
    }

    @Test
    fun tokenComesWithItsRights() {
        val token = json.decodeFromString<TokenResponse>(
            """{"access_token": "sample", "token_type": "bearer", "scope": "public", "created_at": 7}"""
        )

        assertEquals(listOf("sample", "bearer", "public", 7L), token.run {
            listOf(accessToken, tokenType, scope, createdAt)
        })
    }

    @Test
    fun statisticsNameTheirAuthor() {
        assertEquals("jane", json.decodeFromString<UserStatisticsResponse>("""{"username": "jane"}""").username)
    }

    private companion object {
        const val URLS = """{"raw": "raw", "full": "full", "regular": "regular", "small": "small", "thumb": "thumb"}"""
    }
}