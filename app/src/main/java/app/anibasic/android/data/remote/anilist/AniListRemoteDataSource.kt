package app.anibasic.android.data.remote.anilist

import app.anibasic.android.core.AppError
import app.anibasic.android.core.ProviderException
import app.anibasic.android.data.remote.EmptyJsonObject
import app.anibasic.android.data.remote.arr
import app.anibasic.android.data.remote.bool
import app.anibasic.android.data.remote.int
import app.anibasic.android.data.remote.long
import app.anibasic.android.data.remote.obj
import app.anibasic.android.data.remote.objOrNull
import app.anibasic.android.data.remote.str
import app.anibasic.android.data.remote.stringOrNull
import app.anibasic.android.domain.artwork.ArtworkPolicy
import app.anibasic.android.domain.model.AiringEpisode
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimePage
import app.anibasic.android.domain.model.AiringStatus
import app.anibasic.android.domain.model.AnimeSeason
import app.anibasic.android.domain.model.CreditKind
import app.anibasic.android.domain.model.CreditProfile
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.SearchFilters
import app.anibasic.android.domain.model.SearchSort
import app.anibasic.android.domain.model.RemoteAccount
import app.anibasic.android.domain.model.RemoteLibraryDataSource
import app.anibasic.android.domain.model.RemoteListUpdate
import app.anibasic.android.domain.model.RemoteTrack
import app.anibasic.android.domain.repository.ProviderDataSource
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/**
 * Live AniList catalog and library client. Public catalog queries need no credentials; library
 * operations require an OAuth access token that is only held in memory for the duration of a call.
 */
@Singleton
class AniListRemoteDataSource @Inject constructor(
    private val client: AniListClient,
) : ProviderDataSource, RemoteLibraryDataSource {
    override val provider: Provider = Provider.ANILIST

    override suspend fun search(query: String, page: Int, perPage: Int): AnimePage =
        search(query, page, perPage, SearchFilters.Default)

    override suspend fun search(query: String, page: Int, perPage: Int, filters: SearchFilters): AnimePage {
        val clean = filters.normalized()
        val sortKey = if (clean.sort == SearchSort.RELEVANCE && query.isBlank()) {
            "POPULARITY_DESC"
        } else {
            clean.sort.anilistSort
        }
        val variables = buildJsonObject {
            put("page", page.coerceAtLeast(1))
            put("perPage", perPage.coerceIn(1, 50))
            if (query.isNotBlank()) put("search", query)
            if (clean.genres.isNotEmpty()) {
                put("genres", buildJsonArray { clean.genres.forEach { add(it) } })
            }
            clean.season?.let { put("season", it.name) }
            clean.year?.let { put("year", it) }
            clean.format?.let { put("format", it.name) }
            clean.airingStatus?.let { status -> anilistMediaStatus(status)?.let { put("status", it) } }
            clean.minRating?.let { put("minScore", (it * 10.0).roundToInt() - 1) }
            put("sort", buildJsonArray { add(sortKey) })
        }
        return toPage(client.query(SEARCH_DOCUMENT, variables), page)
    }

    private fun anilistMediaStatus(status: AiringStatus): String? = when (status) {
        AiringStatus.AIRING -> "RELEASING"
        AiringStatus.FINISHED -> "FINISHED"
        AiringStatus.NOT_YET_AIRED -> "NOT_YET_RELEASED"
        AiringStatus.CANCELLED -> "CANCELLED"
        AiringStatus.HIATUS -> "HIATUS"
        AiringStatus.UNKNOWN -> null
    }

    override suspend fun details(remoteId: String): Anime = fetchDetails(remoteId, DETAILS_DOCUMENT)

    override suspend fun details(remoteId: String, includeTrailers: Boolean): Anime =
        fetchDetails(remoteId, if (includeTrailers) DETAILS_DOCUMENT else DETAILS_DOCUMENT_NO_TRAILER)

    private suspend fun fetchDetails(remoteId: String, document: String): Anime {
        val id = remoteId.toIntOrNull() ?: throw ProviderException(AppError.Validation("id", "AniList IDs are numeric."))
        val data = client.query(document, buildJsonObject { put("id", id) })
        val media = data.obj("Media") ?: throw ProviderException(AppError.NotFound(provider))
        return AniListMapper.toAnime(media) ?: throw ProviderException(AppError.Parse(provider, "AniList returned an anime without an ID."))
    }

    /**
     * Credit profile (description, top works in provider popularity order, voiced characters)
     * from the official Staff / Studio / Character root fields. Missing profiles are a NotFound.
     */
    override suspend fun creditProfile(kind: CreditKind, remoteId: Int): CreditProfile {
        val document = when (kind) {
            CreditKind.STAFF -> STAFF_PROFILE_DOCUMENT
            CreditKind.STUDIO -> STUDIO_PROFILE_DOCUMENT
            CreditKind.CHARACTER -> CHARACTER_PROFILE_DOCUMENT
        }
        val data = client.query(document, buildJsonObject { put("id", remoteId) })
        return AniListMapper.toCreditProfile(kind, data) ?: throw ProviderException(
            AppError.NotFound(provider, "That ${kind.name.lowercase()} profile could not be found."),
        )
    }

    /** Official Media.airingSchedule connection: each node's episode number and airingAt epoch seconds. */
    override suspend fun airingSchedule(remoteId: String): List<AiringEpisode> {
        val id = remoteId.toIntOrNull() ?: throw ProviderException(AppError.Validation("id", "AniList IDs are numeric."))
        val data = client.query(AIRING_SCHEDULE_DOCUMENT, buildJsonObject { put("id", id) })
        val media = data.obj("Media") ?: return emptyList()
        val nodes = media.obj("airingSchedule")?.arr("nodes") ?: return emptyList()
        return nodes.mapNotNull { node ->
            val obj = node.objOrNull() ?: return@mapNotNull null
            val episode = obj.int("episode") ?: return@mapNotNull null
            val airingAt = obj.long("airingAt") ?: return@mapNotNull null
            if (episode > 0 && airingAt > 0L) AiringEpisode(episode = episode, airingAtEpochSeconds = airingAt) else null
        }.distinctBy { it.episode }.sortedBy { it.episode }
    }

    override suspend fun trending(page: Int, perPage: Int): AnimePage =
        toPage(client.query(TRENDING_DOCUMENT, pageVariables(page, perPage)), page)

    override suspend fun popular(page: Int, perPage: Int): AnimePage =
        toPage(client.query(POPULAR_DOCUMENT, pageVariables(page, perPage)), page)

    override suspend fun seasonal(year: Int, season: AnimeSeason, page: Int, perPage: Int): AnimePage {
        if (season == AnimeSeason.UNKNOWN) return popular(page, perPage)
        val data = client.query(
            SEASONAL_DOCUMENT,
            buildJsonObject {
                put("page", page.coerceAtLeast(1))
                put("perPage", perPage.coerceIn(1, 50))
                put("season", season.name)
                put("year", year)
            },
        )
        return toPage(data, page)
    }

    override suspend fun genres(): List<String> =
        client.query(GENRES_QUERY).arr("GenreCollection")?.mapNotNull { it.stringOrNull() } ?: emptyList()

    override suspend fun tags(): List<String> =
        client.query(TAGS_QUERY).arr("MediaTagCollection")?.mapNotNull { it.objOrNull()?.str("name") } ?: emptyList()

    /**
     * Resolves the AniList cover image for a title known by AniList id, MAL id or title search.
     * Posters across AniBasic come from AniList only, regardless of the catalog provider.
     */
    suspend fun coverImageUrl(
        anilistId: Int? = null,
        malId: Int? = null,
        titles: List<String> = emptyList(),
    ): String? {
        if (anilistId != null) {
            val data = runCatching {
                client.query(COVER_BY_ID_DOCUMENT, buildJsonObject { put("id", anilistId) })
            }.getOrNull()
            coverFromMedia(data?.obj("Media"))?.let { return it }
        }
        if (malId != null) {
            val data = runCatching {
                client.query(COVER_BY_MAL_DOCUMENT, buildJsonObject { put("malId", malId) })
            }.getOrNull()
            coverFromMedia(data?.obj("Media"))?.let { return it }
        }
        val query = titles.firstOrNull { it.isNotBlank() } ?: return null
        val data = runCatching {
            client.query(COVER_SEARCH_DOCUMENT, buildJsonObject { put("search", query) })
        }.getOrNull() ?: return null
        val matches = data.obj("Page")?.arr("media").orEmpty().mapNotNull { it.objOrNull() }
        val wanted = titles.map(::normalizeCoverTitle).filter { it.isNotEmpty() }.toSet()
        val best = matches.firstOrNull { media ->
            val titleObj = media.obj("title")
            listOfNotNull(titleObj?.str("romaji"), titleObj?.str("english"), titleObj?.str("native"))
                .map(::normalizeCoverTitle)
                .any { it in wanted }
        } ?: matches.firstOrNull()
        return coverFromMedia(best)
    }

    private fun coverFromMedia(media: JsonObject?): String? {
        val cover = media?.obj("coverImage") ?: return null
        return listOf(cover.str("extraLarge"), cover.str("large"), cover.str("medium"))
            .firstOrNull { ArtworkPolicy.isValidImageUrl(it) }
    }

    private fun normalizeCoverTitle(raw: String): String =
        raw.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()

    override suspend fun fetchCurrentAccount(accessToken: String): RemoteAccount {
        val viewer = client.query(VIEWER_QUERY, accessToken = accessToken).obj("Viewer")
            ?: throw ProviderException(AppError.Unauthorized(provider))
        return RemoteAccount(
            userId = viewer.int("id")?.toString() ?: throw ProviderException(AppError.Parse(provider, "AniList viewer is missing an ID.")),
            username = viewer.str("name")?.takeIf { it.isNotBlank() } ?: "AniList user",
            avatarUrl = viewer.obj("avatar")?.str("large"),
        )
    }

    override suspend fun fetchUserLibrary(accessToken: String, remoteUserId: String): List<RemoteTrack> {
        val userId = remoteUserId.toIntOrNull() ?: throw ProviderException(AppError.Validation("userId", "AniList user IDs are numeric."))
        val favouriteIds = fetchFavouriteIds(accessToken)
        val tracks = mutableListOf<RemoteTrack>()
        var page = 1
        while (page <= MAX_PAGES) {
            val data = client.query(
                LIBRARY_DOCUMENT,
                buildJsonObject {
                    put("userId", userId)
                    put("page", page)
                    put("perPage", LIBRARY_PAGE_SIZE)
                },
                accessToken = accessToken,
            )
            val pageObj = data.obj("Page") ?: break
            pageObj.arr("mediaList")?.forEach { entry ->
                entry.objOrNull()?.let { AniListMapper.toRemoteTrack(it, favouriteIds) }?.let(tracks::add)
            }
            if (pageObj.obj("pageInfo")?.bool("hasNextPage") != true) break
            page++
        }
        return tracks.distinctBy { it.remoteAnimeId }
    }

    private suspend fun fetchFavouriteIds(accessToken: String): Set<Int> {
        val ids = mutableSetOf<Int>()
        var page = 1
        while (page <= MAX_PAGES) {
            val data = client.query(FAVOURITES_DOCUMENT, buildJsonObject { put("page", page) }, accessToken = accessToken)
            val anime = data.obj("Viewer")?.obj("favourites")?.obj("anime") ?: break
            anime.arr("nodes")?.forEach { node -> node.objOrNull()?.int("id")?.let(ids::add) }
            if (anime.obj("pageInfo")?.bool("hasNextPage") != true) break
            page++
        }
        return ids
    }

    override suspend fun pushEntry(
        accessToken: String,
        remoteAnimeId: String,
        remoteEntryId: String?,
        update: RemoteListUpdate,
    ): RemoteTrack {
        val mediaId = remoteAnimeId.toIntOrNull()
            ?: throw ProviderException(AppError.Validation("remoteAnimeId", "AniList IDs are numeric."))
        val variables = buildJsonObject {
            put("mediaId", mediaId)
            put("status", AniListMapper.statusToRemote(update.status))
            // scoreRaw is on AniList's native 0..100 scale; 0 clears the score.
            put("scoreRaw", update.rating?.let { (it.coerceIn(0.0, 10.0) * 10.0).roundToInt() } ?: 0)
            put("progress", update.progress.coerceAtLeast(0))
            put("notes", update.notes)
            put("startedAt", AniListMapper.dateInput(update.startDate))
            put("completedAt", AniListMapper.dateInput(update.finishDate))
        }
        val saved = client.query(SAVE_DOCUMENT, variables, accessToken = accessToken).obj("SaveMediaListEntry")
            ?: throw ProviderException(AppError.Parse(provider, "AniList did not return the saved list entry."))

        var favourite = false
        if (update.isFavourite != null) {
            val current = client.query(
                FAVOURITE_STATE_DOCUMENT,
                buildJsonObject { put("id", mediaId) },
                accessToken = accessToken,
            ).obj("Media")?.let(AniListMapper::isFavourite) ?: false
            if (current != update.isFavourite) {
                client.query(TOGGLE_FAVOURITE_DOCUMENT, buildJsonObject { put("animeId", mediaId) }, accessToken = accessToken)
            }
            favourite = update.isFavourite
        }
        return AniListMapper.toRemoteTrackFromSaved(saved, favourite)
            ?: throw ProviderException(AppError.Parse(provider, "AniList returned an incomplete list entry."))
    }

    override suspend fun deleteEntry(accessToken: String, remoteAnimeId: String, remoteEntryId: String?) {
        val entryId = remoteEntryId?.toIntOrNull()
            ?: throw ProviderException(AppError.Validation("remoteEntryId", "AniList deletion needs the list entry ID from a previous sync."))
        val result = client.query(DELETE_DOCUMENT, buildJsonObject { put("id", entryId) }, accessToken = accessToken)
        val deleted = result.obj("DeleteMediaListEntry")?.bool("deleted")
        if (deleted == false) throw ProviderException(AppError.Server(provider, detail = "AniList did not delete the list entry."))
    }

    private fun pageVariables(page: Int, perPage: Int): JsonObject = buildJsonObject {
        put("page", page.coerceAtLeast(1))
        put("perPage", perPage.coerceIn(1, 50))
    }

    private fun toPage(data: JsonObject, fallbackPage: Int): AnimePage {
        val pageObj = data.obj("Page") ?: return AnimePage(emptyList(), fallbackPage, false)
        val info = pageObj.obj("pageInfo")
        val items = pageObj.arr("media")?.mapNotNull { it.objOrNull()?.let(AniListMapper::toAnime) } ?: emptyList()
        return AnimePage(
            items = items,
            page = info?.int("currentPage") ?: fallbackPage,
            hasNextPage = info?.bool("hasNextPage") == true,
            total = info?.int("total"),
        )
    }

    private companion object {
        fun gql(raw: String): String = raw.replace("@", "$")
        const val LIBRARY_PAGE_SIZE = 50
        const val MAX_PAGES = 40

        val MEDIA_FIELDS = """
            fragment MediaFields on Media {
              id
              idMal
              title { romaji english native }
              synonyms
              description(asHtml: false)
              genres
              tags { name rank }
              format
              season
              seasonYear
              episodes
              status
              studios(isMain: true) { nodes { id name } }
              averageScore
              meanScore
              coverImage { extraLarge large medium }
              bannerImage
              siteUrl
              updatedAt
            }
        """.trimIndent()

        val PAGE_FIELDS = """
            fragment PageFields on Page {
              pageInfo { currentPage hasNextPage total }
              media { ...MediaFields }
            }
        """.trimIndent()

        val SEARCH_QUERY = """
            query (@page: Int, @perPage: Int, @search: String, @genres: [String], @season: MediaSeason, @year: Int, @format: MediaFormat, @status: MediaStatus, @minScore: Int, @sort: [MediaSort]) {
              Page(page: @page, perPage: @perPage) {
                pageInfo { currentPage hasNextPage total }
                media(search: @search, genre_in: @genres, season: @season, seasonYear: @year, format: @format, status: @status, averageScore_greater: @minScore, type: ANIME, sort: @sort, isAdult: false) { ...MediaFields }
              }
            }
        """.trimIndent()

        val TRENDING_QUERY = """
            query (@page: Int, @perPage: Int) {
              Page(page: @page, perPage: @perPage) {
                pageInfo { currentPage hasNextPage total }
                media(type: ANIME, sort: TRENDING_DESC, isAdult: false) { ...MediaFields }
              }
            }
        """.trimIndent()

        val POPULAR_QUERY = """
            query (@page: Int, @perPage: Int) {
              Page(page: @page, perPage: @perPage) {
                pageInfo { currentPage hasNextPage total }
                media(type: ANIME, sort: POPULARITY_DESC, isAdult: false) { ...MediaFields }
              }
            }
        """.trimIndent()

        val SEASONAL_QUERY = """
            query (@page: Int, @perPage: Int, @season: MediaSeason, @year: Int) {
              Page(page: @page, perPage: @perPage) {
                pageInfo { currentPage hasNextPage total }
                media(type: ANIME, season: @season, seasonYear: @year, sort: POPULARITY_DESC, isAdult: false) { ...MediaFields }
              }
            }
        """.trimIndent()
        // SEARCH_QUERY relies on the fragment spread below being appended by the client document.

        val DETAILS_QUERY = """
            query (@id: Int) {
              Media(id: @id, type: ANIME) { ...MediaFields ...DetailsExtras }
            }
        """.trimIndent()

        // Relations, credits, trailer, external links and source material. Official AniList
        // Media fields only: no scraping and no third-party enrichment.
        val DETAILS_EXTRAS_FIELDS = """
            fragment DetailsExtras on Media {
              relations {
                edges {
                  relationType
                  node {
                    id
                    idMal
                    title { romaji english native }
                    format
                    seasonYear
                    episodes
                    status
                    averageScore
                    meanScore
                    coverImage { large medium }
                  }
                }
              }
              characters(perPage: 12, sort: [ROLE, RELEVANCE, ID]) {
                edges {
                  role
                  node {
                    id
                    name { full native }
                    image { large }
                  }
                  voiceActors(language: JAPANESE) {
                    id
                    name { full }
                    image { large }
                    languageV2
                  }
                }
              }
              staff(perPage: 12, sort: [RELEVANCE, ID]) {
                edges {
                  role
                  node {
                    id
                    name { full }
                    image { large }
                  }
                }
              }
              trailer { id site thumbnail }
              externalLinks { id url site type }
              source
              favourites
              rankings { rank type format year season allTime context }
            }
        """.trimIndent()

        // Credit profiles: official Staff / Studio / Character root fields. Top works are requested
        // in AniList's own popularity order and voiced characters by favourites; AniBasic neither
        // re-ranks them nor invents works. `type` is projected so non-anime studio entries can be
        // dropped client-side (Studio.media has no server-side type filter).
        val CREDIT_WORK_FIELDS = """
            fragment CreditWorkFields on Media {
              id
              title { romaji english }
              format
              type
              startDate { year }
              averageScore
              meanScore
              coverImage { large medium }
              siteUrl
            }
        """.trimIndent()

        val STAFF_PROFILE_QUERY = """
            query (@id: Int) {
              Staff(id: @id) {
                id
                name { full native }
                description(asHtml: false)
                primaryOccupations
                staffMedia(page: 1, perPage: 12, sort: [POPULARITY_DESC], type: ANIME) {
                  nodes { ...CreditWorkFields }
                }
                characters(page: 1, perPage: 12, sort: [FAVOURITES_DESC]) {
                  nodes { id name { full } image { large } }
                }
              }
            }
        """.trimIndent()

        val STUDIO_PROFILE_QUERY = """
            query (@id: Int) {
              Studio(id: @id) {
                id
                name
                media(page: 1, perPage: 20, sort: [POPULARITY_DESC]) {
                  nodes { ...CreditWorkFields }
                }
              }
            }
        """.trimIndent()

        val CHARACTER_PROFILE_QUERY = """
            query (@id: Int) {
              Character(id: @id) {
                id
                name { full native }
                description(asHtml: false)
                media(page: 1, perPage: 12, sort: [POPULARITY_DESC], type: ANIME) {
                  nodes { ...CreditWorkFields }
                }
              }
            }
        """.trimIndent()

        val STAFF_PROFILE_DOCUMENT = gql(STAFF_PROFILE_QUERY) + "\n" + CREDIT_WORK_FIELDS
        val STUDIO_PROFILE_DOCUMENT = gql(STUDIO_PROFILE_QUERY) + "\n" + CREDIT_WORK_FIELDS
        val CHARACTER_PROFILE_DOCUMENT = gql(CHARACTER_PROFILE_QUERY) + "\n" + CREDIT_WORK_FIELDS

        val COVER_BY_ID_DOCUMENT = gql(
            "query (@id: Int) { Media(id: @id, type: ANIME) { id coverImage { extraLarge large medium } } }",
        )
        val COVER_BY_MAL_DOCUMENT = gql(
            "query (@malId: Int) { Media(idMal: @malId, type: ANIME) { id coverImage { extraLarge large medium } } }",
        )
        val COVER_SEARCH_DOCUMENT = gql(
            "query (@search: String) { Page(page: 1, perPage: 6) { media(search: @search, type: ANIME, isAdult: false) { id idMal title { romaji english native } coverImage { extraLarge large medium } } } }",
        )

        const val GENRES_QUERY = "query { GenreCollection }"
        const val TAGS_QUERY = "query { MediaTagCollection { name } }"
        const val VIEWER_QUERY = "query { Viewer { id name avatar { large } } }"
        const val FAVOURITE_STATE_QUERY = "query (@id: Int) { Media(id: @id, type: ANIME) { id isFavourite } }"

        val SAVE_MUTATION = """
            mutation (@mediaId: Int, @status: MediaListStatus, @scoreRaw: Int, @progress: Int, @notes: String, @startedAt: FuzzyDateInput, @completedAt: FuzzyDateInput) {
              SaveMediaListEntry(mediaId: @mediaId, status: @status, scoreRaw: @scoreRaw, progress: @progress, notes: @notes, startedAt: @startedAt, completedAt: @completedAt) {
                id
                mediaId
                status
                progress
                score(format: POINT_10_DECIMAL)
                notes
                updatedAt
                startedAt { year month day }
                completedAt { year month day }
              }
            }
        """.trimIndent()

        const val DELETE_MUTATION = "mutation (@id: Int) { DeleteMediaListEntry(id: @id) { deleted } }"
        const val TOGGLE_FAVOURITE_MUTATION = "mutation (@animeId: Int) { ToggleFavourite(animeId: @animeId) { anime { pageInfo { total } } } }"

        val FAVOURITES_QUERY = """
            query (@page: Int) {
              Viewer {
                favourites {
                  anime(page: @page, perPage: 50) {
                    pageInfo { hasNextPage }
                    nodes { id }
                  }
                }
              }
            }
        """.trimIndent()

        val LIBRARY_QUERY = """
            query (@userId: Int, @page: Int, @perPage: Int) {
              Page(page: @page, perPage: @perPage) {
                pageInfo { currentPage hasNextPage }
                mediaList(userId: @userId, type: ANIME, sort: UPDATED_TIME_DESC) {
                  id
                  mediaId
                  status
                  progress
                  score(format: POINT_10_DECIMAL)
                  notes
                  updatedAt
                  startedAt { year month day }
                  completedAt { year month day }
                  media { ...MediaFields }
                }
              }
            }
        """.trimIndent()

        val AIRING_SCHEDULE_QUERY = """
            query (@id: Int) {
              Media(id: @id, type: ANIME) {
                airingSchedule(perPage: 100) {
                  nodes { id episode airingAt }
                }
              }
            }
        """.trimIndent()

        val SEARCH_DOCUMENT = gql(SEARCH_QUERY) + "\n" + MEDIA_FIELDS
        val TRENDING_DOCUMENT = gql(TRENDING_QUERY) + "\n" + MEDIA_FIELDS
        val POPULAR_DOCUMENT = gql(POPULAR_QUERY) + "\n" + MEDIA_FIELDS
        val SEASONAL_DOCUMENT = gql(SEASONAL_QUERY) + "\n" + MEDIA_FIELDS
        val DETAILS_DOCUMENT = gql(DETAILS_QUERY) + "\n" + MEDIA_FIELDS + "\n" + DETAILS_EXTRAS_FIELDS

        /** Same details query without the trailer field, used when "Show Anime Trailers" is off. */
        val DETAILS_DOCUMENT_NO_TRAILER: String =
            DETAILS_DOCUMENT.replace("trailer { id site thumbnail }", "")
        val SAVE_DOCUMENT = gql(SAVE_MUTATION)
        val DELETE_DOCUMENT = gql(DELETE_MUTATION)
        val TOGGLE_FAVOURITE_DOCUMENT = gql(TOGGLE_FAVOURITE_MUTATION)
        val FAVOURITES_DOCUMENT = gql(FAVOURITES_QUERY)
        val LIBRARY_DOCUMENT = gql(LIBRARY_QUERY) + "\n" + MEDIA_FIELDS
        val FAVOURITE_STATE_DOCUMENT = gql(FAVOURITE_STATE_QUERY)
        val GENRES_DOCUMENT = GENRES_QUERY
        val TAGS_DOCUMENT = TAGS_QUERY
        val VIEWER_DOCUMENT = VIEWER_QUERY
        val AIRING_SCHEDULE_DOCUMENT = gql(AIRING_SCHEDULE_QUERY)
    }
}