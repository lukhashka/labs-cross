package ua.chnu.campustix.mapper

import ua.chnu.campustix.core.DataError
import ua.chnu.campustix.data.local.entity.PostEntity
import ua.chnu.campustix.data.local.entity.PostNoteEntity
import ua.chnu.campustix.data.local.entity.TagEntity
import ua.chnu.campustix.data.local.mapper.toDomain
import ua.chnu.campustix.data.local.mapper.toEntity
import ua.chnu.campustix.data.local.relation.SavedPostDetails
import ua.chnu.campustix.data.posts.model.PostResponse
import ua.chnu.campustix.data.posts.model.PostsResponse
import ua.chnu.campustix.data.posts.model.ReactionsResponse
import ua.chnu.campustix.data.posts.model.toDomain
import ua.chnu.campustix.data.user.UserResponse
import ua.chnu.campustix.data.user.toDomain
import ua.chnu.campustix.domain.posts.Post
import ua.chnu.campustix.presentation.ui.messageRes
import ua.chnu.campustix.resources.Res
import ua.chnu.campustix.resources.error_no_internet
import ua.chnu.campustix.resources.error_server
import ua.chnu.campustix.resources.error_unauthorized
import ua.chnu.campustix.resources.error_unknown
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// Mappers = functions that turn one data structure into another:
// API response -> domain, domain -> database entity, database relation -> domain, error -> text.
class MappersTest {

    private val response = PostResponse(
        id = 3,
        title = "Hackathon",
        body = "Who is in?",
        tags = listOf("it", "campus"),
        reactions = ReactionsResponse(likes = 20, dislikes = 2),
        views = 200,
        userId = 8,
    )

    private val post = Post(
        id = 3,
        title = "Hackathon",
        body = "Who is in?",
        tags = listOf("it", "campus"),
        likes = 20,
        dislikes = 2,
        views = 200,
        authorId = 8,
    )

    // ---- network -> domain ----

    @Test
    fun postResponse_toDomain_flattensReactionsAndRenamesUserId() {
        assertEquals(post, response.toDomain())
    }

    @Test
    fun postResponse_withoutOptionalFields_usesDefaults() {
        val minimal = PostResponse(id = 1, title = "t", body = "b", userId = 2)

        val result = minimal.toDomain()

        assertEquals(emptyList(), result.tags)
        assertEquals(0, result.likes)
        assertEquals(0, result.dislikes)
        assertEquals(0, result.views)
    }

    @Test
    fun postsResponse_toDomain_keepsPagingNumbersAndMapsEveryPost() {
        val page = PostsResponse(posts = listOf(response, response.copy(id = 4)), total = 251, skip = 15, limit = 2)
            .toDomain()

        assertEquals(listOf(3, 4), page.posts.map { it.id })
        assertEquals(15, page.skip)
        assertEquals(251, page.total)
    }

    @Test
    fun userResponse_toDomain_joinsFirstAndLastName() {
        val user = UserResponse(id = 1, username = "emilys", firstName = "Emily", lastName = "Johnson").toDomain()

        assertEquals("Emily Johnson", user.fullName)
        assertEquals("emilys", user.username)
        assertEquals(1, user.id)
    }

    // ---- domain -> database ----

    @Test
    fun post_toEntity_copiesFieldsAndAddsSaveTime() {
        val entity = post.toEntity(savedAt = 1234)

        assertEquals(
            PostEntity(
                id = 3,
                title = "Hackathon",
                content = "Who is in?",
                authorId = 8,
                likes = 20,
                dislikes = 2,
                views = 200,
                savedAt = 1234,
            ),
            entity,
        )
    }

    // ---- database -> domain ----

    @Test
    fun savedPostDetails_toDomain_collectsTagsAndNote() {
        val details = SavedPostDetails(
            post = post.toEntity(savedAt = 99),
            tags = listOf(TagEntity(id = 1, name = "it"), TagEntity(id = 2, name = "campus")),
            note = PostNoteEntity(postId = 3, text = "Go with the team", updatedAt = 100),
        )

        val saved = details.toDomain()

        assertEquals(post, saved.post)
        assertEquals("Go with the team", saved.note)
        assertEquals(99, saved.savedAt)
    }

    @Test
    fun savedPostDetails_withoutNote_hasNullNote() {
        val details = SavedPostDetails(post = post.toEntity(savedAt = 1), tags = emptyList(), note = null)

        val saved = details.toDomain()

        assertNull(saved.note)
        assertEquals(emptyList(), saved.post.tags)
    }

    @Test
    fun domainToEntityAndBack_givesTheSamePost() {
        val tags = post.tags.mapIndexed { index, name -> TagEntity(id = index + 1L, name = name) }
        val back = SavedPostDetails(post.toEntity(savedAt = 5), tags, note = null).toDomain().post

        assertEquals(post, back)
    }

    // ---- error -> text resource ----

    @Test
    fun dataError_messageRes_mapsEveryError() {
        assertEquals(Res.string.error_unauthorized, DataError.Unauthorized.messageRes())
        assertEquals(Res.string.error_no_internet, DataError.NoInternet.messageRes())
        assertEquals(Res.string.error_server, DataError.Server.messageRes())
        assertEquals(Res.string.error_unknown, DataError.Serialization.messageRes())
        assertEquals(Res.string.error_unknown, DataError.Unknown.messageRes())
    }
}
