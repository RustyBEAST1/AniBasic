package app.anibasic.android.data.local.mapper

import app.anibasic.android.data.artwork.BetterPosterUrl
import app.anibasic.android.data.local.entity.AnimeEntity
import app.anibasic.android.data.local.entity.CachedArtworkEntity
import app.anibasic.android.data.local.entity.ConnectedAccountEntity
import app.anibasic.android.data.local.entity.EpisodeProgressEntity
import app.anibasic.android.data.local.entity.LibraryEntryEntity
import app.anibasic.android.data.local.entity.LibraryEntryWithAnime
import app.anibasic.android.data.local.entity.LibraryTombstoneEntity
import app.anibasic.android.data.local.entity.SyncBaselineEntity
import app.anibasic.android.data.local.entity.SyncConflictEntity
import app.anibasic.android.data.local.entity.SyncHistoryEntity
import app.anibasic.android.data.local.entity.UserPreferencesEntity
import app.anibasic.android.domain.artwork.ArtworkSelection
import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeDetailsExtras
import app.anibasic.android.domain.model.ConnectedAccount
import app.anibasic.android.domain.model.EpisodeProgress
import app.anibasic.android.domain.model.LibraryEntry
import app.anibasic.android.domain.model.LibraryItem
import app.anibasic.android.domain.model.LibraryTombstone
import app.anibasic.android.domain.model.SyncBaseline
import app.anibasic.android.domain.model.SyncConflict
import app.anibasic.android.domain.model.SyncRecord
import app.anibasic.android.domain.model.TrackState
import app.anibasic.android.domain.model.UserPreferences
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate

fun AnimeEntity.toDomain(): Anime = Anime(
    id = id,
    anilistId = anilistId,
    malId = malId,
    kitsuId = kitsuId,
    imdbId = imdbId,
    title = title,
    englishTitle = englishTitle,
    japaneseTitle = japaneseTitle,
    alternativeTitles = alternativeTitles,
    synopsis = synopsis,
    genres = genres,
    tags = tags,
    format = format,
    releaseYear = releaseYear,
    season = season,
    episodeCount = episodeCount,
    airingStatus = airingStatus,
    studios = studios,
    averageRating = averageRating,
    coverImage = coverImage,
    posterImage = posterImage ?: coverImage,
    bannerImage = bannerImage,
    sourceProvider = sourceProvider,
    siteUrl = siteUrl,
    extras = decodeAnimeExtras(extrasJson),
    updatedAt = updatedAt,
)

fun Anime.toEntity(): AnimeEntity = AnimeEntity(
    id = id,
    anilistId = anilistId,
    malId = malId,
    kitsuId = kitsuId,
    imdbId = imdbId,
    title = title,
    englishTitle = englishTitle,
    japaneseTitle = japaneseTitle,
    alternativeTitles = alternativeTitles,
    synopsis = synopsis,
    genres = genres,
    tags = tags,
    format = format,
    releaseYear = releaseYear,
    season = season,
    episodeCount = episodeCount,
    airingStatus = airingStatus,
    studios = studios,
    averageRating = averageRating,
    coverImage = coverImage,
    posterImage = posterImage,
    bannerImage = bannerImage,
    sourceProvider = sourceProvider,
    siteUrl = siteUrl,
    extrasJson = encodeAnimeExtras(extras),
    updatedAt = updatedAt,
)

fun LibraryEntryEntity.toDomain(): LibraryEntry = LibraryEntry(
    id = id,
    animeId = animeId,
    status = status,
    currentEpisode = currentEpisode,
    totalEpisodes = totalEpisodes,
    personalRating = personalRating,
    isFavourite = isFavourite,
    startDate = startDate,
    finishDate = finishDate,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt,
    dirtyProviders = dirtyProviders,
    lastModifiedProvider = lastModifiedProvider,
)

fun LibraryEntry.toEntity(): LibraryEntryEntity = LibraryEntryEntity(
    id = id,
    animeId = animeId,
    status = status,
    currentEpisode = currentEpisode,
    totalEpisodes = totalEpisodes,
    personalRating = personalRating,
    isFavourite = isFavourite,
    startDate = startDate,
    finishDate = finishDate,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt,
    dirtyProviders = dirtyProviders,
    lastModifiedProvider = lastModifiedProvider,
)

fun LibraryEntryWithAnime.toDomain(): LibraryItem {
    val domainAnime = anime.toDomain()
    return LibraryItem(
        entry = entry.toDomain(),
        anime = domainAnime,
        primaryArtwork = BetterPosterUrl.forImdb(domainAnime.imdbId)
            ?: domainAnime.posterImage
            ?: domainAnime.coverImage,
        bannerArtwork = domainAnime.bannerImage,
    )
}

fun EpisodeProgressEntity.toDomain(): EpisodeProgress = EpisodeProgress(id, animeId, episodeNumber, watchedAt)

fun ConnectedAccountEntity.toDomain(): ConnectedAccount = ConnectedAccount(
    provider = provider,
    remoteUserId = remoteUserId,
    username = username,
    avatarUrl = avatarUrl,
    tokenExpiresAt = tokenExpiresAt,
    connectedAt = connectedAt,
    scopes = scopes,
)

fun ConnectedAccount.toEntity(): ConnectedAccountEntity = ConnectedAccountEntity(
    provider = provider,
    remoteUserId = remoteUserId,
    username = username,
    avatarUrl = avatarUrl,
    tokenExpiresAt = tokenExpiresAt,
    connectedAt = connectedAt,
    scopes = scopes,
)

fun UserPreferencesEntity.toDomain(): UserPreferences = UserPreferences(
    defaultCatalogProvider = defaultCatalogProvider,
    defaultLibraryProvider = defaultLibraryProvider,
    conflictPolicy = conflictPolicy,
    providerPriority = providerPriority,
    autoSyncOnConnect = autoSyncOnConnect,
    themeMode = themeMode,
    highQualityArtworkOnly = highQualityArtworkOnly,
    showTrailers = showTrailers,
    updatedAt = updatedAt,
)

fun UserPreferences.toEntity(): UserPreferencesEntity = UserPreferencesEntity(
    id = 1,
    defaultCatalogProvider = defaultCatalogProvider,
    defaultLibraryProvider = defaultLibraryProvider,
    conflictPolicy = conflictPolicy,
    providerPriority = providerPriority,
    autoSyncOnConnect = autoSyncOnConnect,
    themeMode = themeMode,
    highQualityArtworkOnly = highQualityArtworkOnly,
    showTrailers = showTrailers,
    updatedAt = updatedAt,
)

fun SyncHistoryEntity.toDomain(): SyncRecord = SyncRecord(
    id = id,
    provider = provider,
    trigger = trigger,
    status = status,
    startedAt = startedAt,
    finishedAt = finishedAt,
    importedCount = importedCount,
    pulledCount = pulledCount,
    pushedCount = pushedCount,
    deletedCount = deletedCount,
    conflictCount = conflictCount,
    skippedCount = skippedCount,
    failedCount = failedCount,
    message = message,
)

fun SyncRecord.toEntity(): SyncHistoryEntity = SyncHistoryEntity(
    id = id,
    provider = provider,
    trigger = trigger,
    status = status,
    startedAt = startedAt,
    finishedAt = finishedAt,
    importedCount = importedCount,
    pulledCount = pulledCount,
    pushedCount = pushedCount,
    deletedCount = deletedCount,
    conflictCount = conflictCount,
    skippedCount = skippedCount,
    failedCount = failedCount,
    message = message,
)

fun SyncBaselineEntity.toDomain(): SyncBaseline = SyncBaseline(provider, animeId, remoteEntryId, fingerprint, syncedAt)

fun SyncBaseline.toEntity(): SyncBaselineEntity = SyncBaselineEntity(provider, animeId, remoteEntryId, fingerprint, syncedAt)

fun LibraryTombstoneEntity.toDomain(): LibraryTombstone = LibraryTombstone(animeId, dirtyProviders, deletedAt)

fun LibraryTombstone.toEntity(): LibraryTombstoneEntity = LibraryTombstoneEntity(animeId, dirtyProviders, deletedAt)

fun CachedArtworkEntity.toSelection(): ArtworkSelection = ArtworkSelection(
    url = url,
    kind = kind,
    source = provider,
    width = width,
    height = height,
    aspectRatio = aspectRatio,
    score = qualityScore,
    isLowResolutionFallback = isLowResolution,
)

fun ArtworkSelection.toEntity(
    animeId: Long,
    selected: Boolean,
    verified: Boolean,
    now: Long,
): CachedArtworkEntity = CachedArtworkEntity(
    animeId = animeId,
    provider = source,
    kind = kind,
    url = url,
    width = width,
    height = height,
    aspectRatio = aspectRatio,
    qualityScore = score,
    isLowResolution = isLowResolutionFallback,
    isVerified = verified,
    isSelected = selected,
    lastCheckedAt = now,
)

@Serializable
private data class TrackStatePayload(
    val status: String,
    val progress: Int,
    val rating: Double? = null,
    val isFavourite: Boolean = false,
    val startDate: String? = null,
    val finishDate: String? = null,
    val notes: String = "",
)

private val payloadJson = Json { ignoreUnknownKeys = true }

fun TrackState.toPayloadJson(): String = payloadJson.encodeToString(
    TrackStatePayload(
        status = status.name,
        progress = progress,
        rating = rating,
        isFavourite = isFavourite,
        startDate = startDate?.toString(),
        finishDate = finishDate?.toString(),
        notes = notes,
    ),
)

fun decodeTrackState(payload: String?): TrackState? {
    if (payload.isNullOrBlank()) return null
    val dto = runCatching { payloadJson.decodeFromString<TrackStatePayload>(payload) }.getOrNull() ?: return null
    return TrackState(
        status = runCatching { app.anibasic.android.domain.model.TrackingStatus.valueOf(dto.status) }.getOrDefault(app.anibasic.android.domain.model.TrackingStatus.PLANNING),
        progress = dto.progress.coerceAtLeast(0),
        rating = dto.rating,
        isFavourite = dto.isFavourite,
        startDate = dto.startDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        finishDate = dto.finishDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        notes = dto.notes,
    )
}

fun SyncConflictEntity.toDomain(): SyncConflict = SyncConflict(
    id = id,
    provider = provider,
    animeId = animeId,
    animeTitle = animeTitle,
    remoteAnimeId = remoteAnimeId,
    remoteEntryId = remoteEntryId,
    reason = reason,
    localExists = localExists,
    remoteExists = remoteExists,
    localSnapshot = decodeTrackState(localPayload),
    remoteSnapshot = decodeTrackState(remotePayload),
    conflictingFields = conflictingFields,
    detectedAt = detectedAt,
    resolvedAt = resolvedAt,
    resolution = resolution,
)

private val extrasCodec = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

/** Tolerant decode: older rows (`{}`) and unknown future fields never break the Details screen. */
fun decodeAnimeExtras(raw: String?): AnimeDetailsExtras =
    if (raw.isNullOrBlank() || raw == "{}") AnimeDetailsExtras()
    else runCatching { extrasCodec.decodeFromString<AnimeDetailsExtras>(raw) }.getOrDefault(AnimeDetailsExtras())

fun encodeAnimeExtras(extras: AnimeDetailsExtras): String =
    if (extras.isEmpty) "{}" else extrasCodec.encodeToString(extras)
