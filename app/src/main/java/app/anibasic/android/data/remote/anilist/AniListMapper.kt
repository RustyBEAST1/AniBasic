package app.anibasic.android.data.remote.anilist

import app.anibasic.android.data.remote.arr
import app.anibasic.android.data.remote.bool
import app.anibasic.android.data.remote.double
import app.anibasic.android.data.remote.int
import app.anibasic.android.data.remote.long
import app.anibasic.android.data.remote.obj
import app.anibasic.android.data.remote.objOrNull
import app.anibasic.android.data.remote.str
import app.anibasic.android.data.remote.stringOrNull
import app.anibasic.android.domain.artwork.ArtworkPolicy
import app.anibasic.android.domain.model.AiringStatus
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeDetailsExtras
import app.anibasic.android.domain.model.AnimeFormat
import app.anibasic.android.domain.model.AnimeRanking
import app.anibasic.android.domain.model.AnimeSeason
import app.anibasic.android.domain.model.CharacterCredit
import app.anibasic.android.domain.model.CreditCharacter
import app.anibasic.android.domain.model.CreditKind
import app.anibasic.android.domain.model.CreditProfile
import app.anibasic.android.domain.model.CreditWork
import app.anibasic.android.domain.model.ExternalLink
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.RelatedAnime
import app.anibasic.android.domain.model.RemoteTrack
import app.anibasic.android.domain.model.StaffCredit
import app.anibasic.android.domain.model.TrackingStatus
import app.anibasic.android.domain.model.TrailerInfo
import app.anibasic.android.domain.model.VoiceActorCredit
import app.anibasic.android.domain.model.mediaSourceLabel
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.LocalDate
import java.time.YearMonth

internal object AniListMapper {
    fun toAnime(json: JsonObject): Anime? {
        val id = json.int("id") ?: return null
        val titleObj = json.obj("title")
        val romaji = titleObj?.str("romaji")?.takeIf { it.isNotBlank() }
        val english = titleObj?.str("english")?.takeIf { it.isNotBlank() }
        val native = titleObj?.str("native")?.takeIf { it.isNotBlank() }
        val cover = json.obj("coverImage")
        val extraLarge = cover?.str("extraLarge")?.takeIf { url -> ArtworkPolicy.isValidImageUrl(url) }
        val large = cover?.str("large")?.takeIf { url -> ArtworkPolicy.isValidImageUrl(url) }
        val medium = cover?.str("medium")?.takeIf { url -> ArtworkPolicy.isValidImageUrl(url) }
        val banner = json.str("bannerImage")?.takeIf { url -> ArtworkPolicy.isValidImageUrl(url) }
        val status = when (json.str("status")) {
            "RELEASING" -> AiringStatus.AIRING
            "FINISHED" -> AiringStatus.FINISHED
            "NOT_YET_RELEASED" -> AiringStatus.NOT_YET_AIRED
            "CANCELLED" -> AiringStatus.CANCELLED
            "HIATUS" -> AiringStatus.HIATUS
            else -> AiringStatus.UNKNOWN
        }
        return Anime(
            anilistId = id,
            malId = json.int("idMal"),
            title = romaji ?: english ?: native ?: "Untitled",
            englishTitle = english,
            japaneseTitle = native,
            alternativeTitles = json.arr("synonyms")?.mapNotNull { it.stringOrNull() }?.filter { it.isNotBlank() } ?: emptyList(),
            synopsis = json.str("description")?.takeIf { it.isNotBlank() },
            genres = json.arr("genres")?.mapNotNull { it.stringOrNull() } ?: emptyList(),
            tags = json.arr("tags")?.mapNotNull { it.objOrNull()?.str("name") } ?: emptyList(),
            format = AnimeFormat.fromLabel(json.str("format")),
            releaseYear = json.int("seasonYear"),
            season = AnimeSeason.fromKey(json.str("season")),
            episodeCount = json.int("episodes"),
            airingStatus = status,
            studios = json.obj("studios")?.arr("nodes")?.mapNotNull { it.objOrNull()?.str("name") } ?: emptyList(),
            averageRating = (json.double("averageScore") ?: json.double("meanScore"))?.div(10.0),
            coverImage = extraLarge ?: large ?: medium,
            posterImage = extraLarge ?: large ?: medium,
            bannerImage = banner,
            sourceProvider = Provider.ANILIST,
            siteUrl = json.str("siteUrl"),
            extras = toExtras(json),
            updatedAt = (json.long("updatedAt") ?: 0L) * 1000L,
        )
    }

    /** Maps the optional details block; page queries omit it and simply produce empty extras. */
    fun toExtras(json: JsonObject): AnimeDetailsExtras {
        val relations = json.obj("relations")?.arr("edges")?.mapNotNull { element ->
            val edge = element.objOrNull() ?: return@mapNotNull null
            val relationType = edge.str("relationType") ?: return@mapNotNull null
            val node = edge.obj("node") ?: return@mapNotNull null
            val titleObj = node.obj("title")
            val title = titleObj?.str("romaji")?.takeIf { it.isNotBlank() }
                ?: titleObj?.str("english")?.takeIf { it.isNotBlank() }
                ?: titleObj?.str("native")?.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            RelatedAnime(
                relationType = relationType,
                anilistId = node.int("id"),
                malId = node.int("idMal"),
                title = title,
                format = node.str("format")?.let { raw ->
                    AnimeFormat.fromLabel(raw).takeIf { it != AnimeFormat.UNKNOWN }?.label ?: raw
                },
                releaseYear = node.int("seasonYear"),
                episodeCount = node.int("episodes"),
                averageRating = (node.double("averageScore") ?: node.double("meanScore"))?.div(10.0),
                posterImage = node.obj("coverImage")?.let { it.str("large") ?: it.str("medium") }
                    ?.takeIf { url -> ArtworkPolicy.isValidImageUrl(url) },
                airingStatus = mediaStatusLabel(node.str("status")),
            )
        }?.distinctBy { it.anilistId ?: it.title }?.take(24) ?: emptyList()

        val characters = json.obj("characters")?.arr("edges")?.mapNotNull { element ->
            val edge = element.objOrNull() ?: return@mapNotNull null
            val node = edge.obj("node") ?: return@mapNotNull null
            val name = node.obj("name")?.str("full")?.takeIf { it.isNotBlank() }
                ?: node.obj("name")?.str("native")?.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            val voiceActors = edge.arr("voiceActors")?.mapNotNull { vaEl ->
                val va = vaEl.objOrNull() ?: return@mapNotNull null
                val vaName = va.obj("name")?.str("full")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                VoiceActorCredit(
                    name = vaName,
                    language = va.str("languageV2")?.takeIf { it.isNotBlank() } ?: "Japanese",
                    imageUrl = va.obj("image")?.str("large")?.takeIf { url -> ArtworkPolicy.isValidImageUrl(url) },
                    remoteId = va.int("id"),
                )
            } ?: emptyList()
            CharacterCredit(
                name = name,
                role = edge.str("role"),
                imageUrl = node.obj("image")?.str("large")?.takeIf { url -> ArtworkPolicy.isValidImageUrl(url) },
                voiceActors = voiceActors,
                remoteId = node.int("id"),
            )
        } ?: emptyList()

        val staff = json.obj("staff")?.arr("edges")?.mapNotNull { element ->
            val edge = element.objOrNull() ?: return@mapNotNull null
            val node = edge.obj("node") ?: return@mapNotNull null
            val name = node.obj("name")?.str("full")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val role = edge.str("role")?.takeIf { it.isNotBlank() } ?: "Staff"
            StaffCredit(
                name = name,
                role = role,
                imageUrl = node.obj("image")?.str("large")?.takeIf { url -> ArtworkPolicy.isValidImageUrl(url) },
                remoteId = node.int("id"),
            )
        } ?: emptyList()

        val trailer = json.obj("trailer")?.let { t ->
            val id = t.str("id")?.takeIf { it.isNotBlank() }
            val site = t.str("site")?.takeIf { it.isNotBlank() }
            val thumb = t.str("thumbnail")?.takeIf { url -> ArtworkPolicy.isValidImageUrl(url) }
            if (id == null && site == null) null else TrailerInfo(id = id, site = site, thumbnailUrl = thumb)
        }

        val externalLinks = json.arr("externalLinks")?.mapNotNull { element ->
            val link = element.objOrNull() ?: return@mapNotNull null
            val url = link.str("url")?.takeIf { it.startsWith("https://") || it.startsWith("http://") } ?: return@mapNotNull null
            ExternalLink(site = link.str("site") ?: "Website", url = url, type = link.str("type"))
        }?.distinctBy { it.url }?.take(12) ?: emptyList()

        val studioIds = json.obj("studios")?.arr("nodes")?.mapNotNull { element ->
            val node = element.objOrNull() ?: return@mapNotNull null
            val id = node.int("id") ?: return@mapNotNull null
            val name = node.str("name")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            name to id
        }?.toMap() ?: emptyMap()

        val rankings = json.arr("rankings")?.mapNotNull { element ->
            val entry = element.objOrNull() ?: return@mapNotNull null
            val rank = entry.int("rank")?.takeIf { it > 0 } ?: return@mapNotNull null
            AnimeRanking(
                rank = rank,
                type = entry.str("type")?.takeIf { it.isNotBlank() },
                format = entry.str("format")?.takeIf { it.isNotBlank() },
                year = entry.int("year"),
                season = entry.str("season")?.takeIf { it.isNotBlank() },
                allTime = entry.bool("allTime") == true,
                context = entry.str("context")?.takeIf { it.isNotBlank() },
            )
        }?.distinctBy { listOf(it.type, it.allTime, it.year, it.season, it.rank) }?.take(24) ?: emptyList()

        return AnimeDetailsExtras(
            relations = relations,
            characters = characters,
            staff = staff,
            trailer = trailer,
            sourceMaterial = mediaSourceLabel(json.str("source")),
            externalLinks = externalLinks,
            studioIds = studioIds,
            rankings = rankings,
            favourites = json.int("favourites")?.takeIf { it >= 0 },
        )
    }

    /**
     * Maps a credit profile response (Staff / Studio / Character root field). Returns null when
     * the provider answered without the object (deleted or unknown id).
     */
    fun toCreditProfile(kind: CreditKind, data: JsonObject): CreditProfile? {
        val root = data.obj(kind.rootField) ?: return null
        val remoteId = root.int("id") ?: return null
        val nameObj = root.obj("name")
        val name = if (kind == CreditKind.STUDIO) {
            root.str("name")?.takeIf { it.isNotBlank() } ?: ""
        } else {
            nameObj?.str("full")?.takeIf { it.isNotBlank() }
                ?: nameObj?.str("native")?.takeIf { it.isNotBlank() }
                ?: ""
        }
        // Staff works live in `staffMedia`, studios and characters in `media`. Top works stay in
        // the provider's own popularity order; nothing is re-sorted here.
        val worksConnection = if (kind == CreditKind.STAFF) root.obj("staffMedia") else root.obj("media")
        val topWorks = worksConnection?.arr("nodes")?.mapNotNull { element ->
            element.objOrNull()?.let(::toCreditWork)
        }?.distinctBy { it.remoteId }?.take(12) ?: emptyList()

        val characters = if (kind == CreditKind.STAFF) {
            root.obj("characters")?.arr("nodes")?.mapNotNull { element ->
                val node = element.objOrNull() ?: return@mapNotNull null
                val fullName = node.obj("name")?.str("full")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                CreditCharacter(
                    remoteId = node.int("id"),
                    name = fullName,
                    imageUrl = node.obj("image")?.str("large")?.takeIf { url -> ArtworkPolicy.isValidImageUrl(url) },
                )
            }?.distinctBy { it.remoteId ?: it.name }?.take(12) ?: emptyList()
        } else {
            emptyList()
        }

        val occupations = root.arr("primaryOccupations")
            ?.mapNotNull { it.stringOrNull()?.trim()?.takeIf { occupation -> occupation.isNotEmpty() } }
            ?.distinct()
            ?: emptyList()

        return CreditProfile(
            kind = kind,
            remoteId = remoteId,
            name = name,
            description = cleanCreditDescription(root.str("description")),
            occupations = occupations,
            topWorks = topWorks,
            characters = characters,
        )
    }

    private fun toCreditWork(node: JsonObject): CreditWork? {
        val remoteId = node.int("id") ?: return null
        // Studio.media cannot filter by type server-side, so non-anime entries are dropped here.
        val type = node.str("type")
        if (type != null && !type.equals("ANIME", ignoreCase = true)) return null
        val titleObj = node.obj("title")
        val title = titleObj?.str("romaji")?.takeIf { it.isNotBlank() }
            ?: titleObj?.str("english")?.takeIf { it.isNotBlank() }
            ?: return null
        val formatRaw = node.str("format")
        return CreditWork(
            remoteId = remoteId,
            title = title,
            format = formatRaw?.let { raw ->
                AnimeFormat.fromLabel(raw).takeIf { it != AnimeFormat.UNKNOWN }?.label ?: raw
            },
            releaseYear = node.obj("startDate")?.int("year")?.takeIf { it > 0 },
            averageRating = (node.double("averageScore") ?: node.double("meanScore"))?.div(10.0),
            posterImage = node.obj("coverImage")?.let { it.str("large") ?: it.str("medium") }
                ?.takeIf { url -> ArtworkPolicy.isValidImageUrl(url) },
            siteUrl = node.str("siteUrl")?.takeIf { it.startsWith("https://") },
        )
    }

    private const val CREDIT_DESCRIPTION_MAX_CHARS = 360
    private val SPOILER_BLOCK = Regex("~!.*?!~", RegexOption.DOT_MATCHES_ALL)
    private val MARKDOWN_LINK = Regex("\\[([^\\]]+)]\\([^)]+\\)")
    private val HTML_BREAK = Regex("<br\\s*/?>", RegexOption.IGNORE_CASE)
    private val HTML_TAG = Regex("<[^>]+>")
    private val ITALIC_MARK = Regex("(?<![A-Za-z0-9])_([^_\\n]+)_(?![A-Za-z0-9])")
    private val INLINE_SPACES = Regex("[ \\t\\u00A0]+")

    /**
     * Provider descriptions are markdown-ish and often carry spoiler blocks (`~!...!~`) and HTML
     * line breaks. The sheet shows a short, plain-text excerpt: spoilers removed, markup stripped,
     * entities decoded, whitespace folded and long text cut at a word boundary.
     */
    internal fun cleanCreditDescription(raw: String?): String? {
        val source = raw?.takeIf { it.isNotBlank() } ?: return null
        var text = SPOILER_BLOCK.replace(source, " ")
        // An unmatched spoiler opener hides everything after it rather than leaking the spoiler.
        val unmatched = text.indexOf("~!")
        if (unmatched >= 0) text = text.substring(0, unmatched)
        text = text.replace("!~", " ")
        text = MARKDOWN_LINK.replace(text, "$1")
        text = HTML_BREAK.replace(text, "\n")
        text = text.replace("**", "").replace("__", "").replace("*", "")
        text = ITALIC_MARK.replace(text, "$1")
        text = HTML_TAG.replace(text, "")
        text = text
            .replace("&nbsp;", " ")
            .replace("&#160;", " ")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace("&#39;", "'")
            .replace("&#x27;", "'")
            .replace("&apos;", "'")
            .replace("&amp;", "&")
        val cleaned = text.split('\n')
            .map { INLINE_SPACES.replace(it, " ").trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
        if (cleaned.isEmpty()) return null
        if (cleaned.length <= CREDIT_DESCRIPTION_MAX_CHARS) return cleaned
        val hard = cleaned.substring(0, CREDIT_DESCRIPTION_MAX_CHARS)
        val soft = hard.substringBeforeLast(' ', hard).trimEnd().ifEmpty { hard.trimEnd() }
        return soft.trimEnd(' ', ',', ';', ':', '-', '.') + "\u2026"
    }

    private fun mediaStatusLabel(raw: String?): String? = when (raw?.uppercase()) {
        "RELEASING" -> "Airing"
        "FINISHED" -> "Finished"
        "NOT_YET_RELEASED" -> "Not yet aired"
        "CANCELLED" -> "Cancelled"
        "HIATUS" -> "Hiatus"
        else -> null
    }

    fun parseDate(obj: JsonObject?): LocalDate? {
        val year = obj?.int("year") ?: return null
        val month = (obj.int("month") ?: 1).coerceIn(1, 12)
        val ym = YearMonth.of(year, month)
        return ym.atDay((obj.int("day") ?: 1).coerceIn(1, ym.lengthOfMonth()))
    }

    fun dateInput(date: LocalDate?): JsonObject = buildJsonObject {
        if (date == null) {
            put("year", JsonNull)
        } else {
            put("year", date.year)
            put("month", date.monthValue)
            put("day", date.dayOfMonth)
        }
    }

    fun statusToRemote(status: TrackingStatus): String = when (status) {
        TrackingStatus.WATCHING -> "CURRENT"
        TrackingStatus.COMPLETED -> "COMPLETED"
        TrackingStatus.PLANNING -> "PLANNING"
        TrackingStatus.ON_HOLD -> "PAUSED"
        TrackingStatus.DROPPED -> "DROPPED"
    }

    fun statusFromRemote(raw: String?): TrackingStatus = when (raw) {
        "CURRENT", "REPEATING" -> TrackingStatus.WATCHING
        "COMPLETED" -> TrackingStatus.COMPLETED
        "PLANNING" -> TrackingStatus.PLANNING
        "PAUSED" -> TrackingStatus.ON_HOLD
        "DROPPED" -> TrackingStatus.DROPPED
        else -> TrackingStatus.PLANNING
    }

    fun toRemoteTrack(json: JsonObject, favouriteIds: Set<Int>): RemoteTrack? {
        val mediaId = json.int("mediaId") ?: return null
        val anime = json.obj("media")?.let(::toAnime)
        return RemoteTrack(
            provider = Provider.ANILIST,
            remoteAnimeId = mediaId.toString(),
            remoteEntryId = json.int("id")?.toString(),
            anime = anime,
            status = statusFromRemote(json.str("status")),
            progress = (json.int("progress") ?: 0).coerceAtLeast(0),
            rating = json.double("score")?.takeIf { it > 0.0 },
            isFavourite = mediaId in favouriteIds,
            startDate = parseDate(json.obj("startedAt")),
            finishDate = parseDate(json.obj("completedAt")),
            notes = json.str("notes") ?: "",
            updatedAt = (json.long("updatedAt") ?: 0L) * 1000L,
        )
    }

    fun toRemoteTrackFromSaved(json: JsonObject, isFavourite: Boolean): RemoteTrack? {
        val mediaId = json.int("mediaId") ?: return null
        return RemoteTrack(
            provider = Provider.ANILIST,
            remoteAnimeId = mediaId.toString(),
            remoteEntryId = json.int("id")?.toString(),
            status = statusFromRemote(json.str("status")),
            progress = (json.int("progress") ?: 0).coerceAtLeast(0),
            rating = json.double("score")?.takeIf { it > 0.0 },
            isFavourite = isFavourite,
            startDate = parseDate(json.obj("startedAt")),
            finishDate = parseDate(json.obj("completedAt")),
            notes = json.str("notes") ?: "",
            updatedAt = (json.long("updatedAt") ?: 0L) * 1000L,
        )
    }

    fun isFavourite(json: JsonObject): Boolean = json.bool("isFavourite") == true
}