package app.anibasic.android.ui.screens.details

import app.anibasic.android.domain.model.Anime
import app.anibasic.android.domain.model.AnimeDetailsExtras
import app.anibasic.android.domain.model.CharacterCredit
import app.anibasic.android.domain.model.CreditKind
import app.anibasic.android.domain.model.StaffCredit
import app.anibasic.android.domain.model.VoiceActorCredit
import app.anibasic.android.domain.model.mediaSourceLabel
import java.net.URLEncoder

/** Segments always offered by the Staff & Credits screen, in display order. */
enum class CreditsTab(val label: String) {
    STAFF("Main Staff"),
    CAST("Cast"),
    PRODUCTION("Production"),
}

/** Copy for a category the provider genuinely has no entries for. */
data class CreditsEmptyCopy(
    val title: String,
    val message: String,
)

/** Result of applying the local credits search to the Production category. */
data class ProductionSearchResult(
    val studios: List<String>,
    val source: String?,
)

private val OriginalCreatorRegex = Regex(
    "(?i)\\b(?:original\\s+(?:creator|story|author|manga|novel)|creator|story|author|manga|novel)\\b",
)
private val DirectorRegex = Regex(
    "(?i)^(?:co[-\\s]?)?(?:chief\\s+|series\\s+|general\\s+|supervising\\s+|overall\\s+)?director$",
)

/**
 * True for provider staff roles that credit the original creator or source story. Uses word
 * boundaries so roles like "Storyboard" or "Original Character Design" are not misclassified.
 */
internal fun isOriginalOrCreatorRole(role: String): Boolean =
    OriginalCreatorRegex.containsMatchIn(role)

/**
 * Display priority for featured staff, derived only from real provider role wording:
 * 0 original creator/story, 1 primary director (Director/Chief/Series/General/Supervising/
 * Overall/Co-director), 2 series composition/writing, 3 character design, 4 production credit,
 * 5 everything else (including animation/episode/assistant/sound/art/department directing).
 * Lower is more prominent.
 */
internal fun staffRolePriority(role: String): Int {
    val lower = role.trim().lowercase()
    if (lower.isEmpty()) return 5
    if (isOriginalOrCreatorRole(lower)) return 0
    if (DirectorRegex.matches(lower)) return 1
    if ("series composition" in lower || "composition" in lower || "screenplay" in lower || "script" in lower) return 2
    if ("character design" in lower || "character designer" in lower) return 3
    if ("production" in lower || "producer" in lower) return 4
    return 5
}

/**
 * Groups one person's multiple real staff credits by name while preserving the catalog's order
 * and each person's role order. No synthetic people or roles are added.
 */
internal fun groupStaffCredits(staff: List<StaffCredit>): List<List<StaffCredit>> {
    val grouped = LinkedHashMap<String, MutableList<StaffCredit>>()
    staff.filter { it.name.isNotBlank() }.forEach { credit ->
        grouped.getOrPut(credit.name.trim().lowercase()) { mutableListOf() }.add(credit)
    }
    return grouped.values.toList()
}

internal data class FeaturedStaffSplit(
    val featured: List<List<StaffCredit>>,
    val remaining: List<List<StaffCredit>>,
)

/**
 * Picks up to [count] featured staff people by real role semantics first (original creator/story,
 * director, series composition, character design, production credit), then catalog order. The
 * featured order follows that priority; everyone else stays in catalog order so nobody is
 * duplicated or dropped.
 */
internal fun splitFeaturedStaff(
    groups: List<List<StaffCredit>>,
    count: Int = 2,
): FeaturedStaffSplit {
    val limit = count.coerceAtLeast(0)
    if (limit == 0 || groups.isEmpty()) return FeaturedStaffSplit(emptyList(), groups)
    val ranked = groups.mapIndexed { index, credits ->
        val priority = credits.minOfOrNull { staffRolePriority(it.role) } ?: 5
        Triple(index, priority, credits)
    }.sortedWith(compareBy({ it.second }, { it.first }))
    val picked = ranked.take(limit).map { it.first }.toSet()
    return FeaturedStaffSplit(
        featured = ranked.take(limit).map { it.third },
        remaining = groups.filterIndexed { index, _ -> index !in picked },
    )
}

/** Exact provider roles for one person, in catalog order, joined for compact display. */
internal fun staffRoleSummary(credits: List<StaffCredit>): String =
    credits.map { it.role.trim() }.filter { it.isNotEmpty() }.joinToString(" \u00B7 ")

internal fun creditsInitials(name: String): String {
    val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (words.isEmpty()) return "?"
    return if (words.size == 1) {
        words.first().take(2).uppercase()
    } else {
        (words.first().take(1) + words.last().take(1)).uppercase()
    }
}

/** Human label for a provider character role ("MAIN"/"SUPPORTING"/"BACKGROUND" or raw text). */
internal fun characterRoleLabel(raw: String?): String? {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return null
    return when (trimmed.uppercase()) {
        "MAIN" -> "Main character"
        "SUPPORTING" -> "Supporting character"
        "BACKGROUND" -> "Background character"
        else -> trimmed.lowercase().replaceFirstChar { it.uppercase() }
    }
}

/** Explicit voice language from the catalog; never guesses when the stored value is blank. */
internal fun voiceActorLanguage(va: VoiceActorCredit): String =
    va.language.trim().ifEmpty { "Language not listed" }

internal fun emptyCopyFor(tab: CreditsTab): CreditsEmptyCopy = when (tab) {
    CreditsTab.STAFF -> CreditsEmptyCopy(
        title = "No staff listed",
        message = "The catalog doesn't list main staff for this title.",
    )
    CreditsTab.CAST -> CreditsEmptyCopy(
        title = "No cast listed",
        message = "The catalog doesn't list characters or voice actors for this title.",
    )
    CreditsTab.PRODUCTION -> CreditsEmptyCopy(
        title = "No production details listed",
        message = "The catalog doesn't list studios or source material for this title.",
    )
}

internal fun creditsSearchEmptyMessage(query: String): String =
    "No credits match \"${query.trim()}\"."

internal fun filterStaffGroups(
    groups: List<List<StaffCredit>>,
    query: String,
): List<List<StaffCredit>> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return groups
    return groups.filter { credits ->
        credits.any { credit ->
            credit.name.lowercase().contains(q) || credit.role.lowercase().contains(q)
        }
    }
}

internal fun filterCastCredits(
    cast: List<CharacterCredit>,
    query: String,
): List<CharacterCredit> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return cast
    return cast.filter { character ->
        character.name.lowercase().contains(q) ||
            character.role?.lowercase()?.contains(q) == true ||
            character.voiceActors.any { va ->
                va.name.lowercase().contains(q) || voiceActorLanguage(va).lowercase().contains(q)
            }
    }
}

/** Trimmed, non-blank provider studio names in catalog order without duplicates. */
internal fun productionStudios(studios: List<String>): List<String> =
    studios.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }

/** Provider source-material label when present; blank values are omitted. */
internal fun productionSource(extras: AnimeDetailsExtras): String? =
    mediaSourceLabel(extras.sourceMaterial)?.trim()?.takeIf { it.isNotEmpty() }

/**
 * Filters Production by real studio names/role wording and the real source-material label.
 * Search is local and never invents companies or relationships.
 */
internal fun filterProduction(
    studios: List<String>,
    source: String?,
    query: String,
): ProductionSearchResult {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return ProductionSearchResult(studios, source)
    val filteredStudios = studios.filter { studio ->
        studio.lowercase().contains(q) || "animation studio".contains(q)
    }
    val sourceMatches = source != null && (
        source.lowercase().contains(q) ||
            "source material".contains(q) ||
            "production".contains(q)
        )
    return ProductionSearchResult(
        studios = filteredStudios,
        source = if (sourceMatches) source else null,
    )
}

internal fun staffGroupKey(index: Int, credits: List<StaffCredit>): String {
    val lead = credits.firstOrNull()
    return "staff_${lead?.name?.trim()?.lowercase()?.hashCode() ?: index}"
}

internal fun castCharacterKey(index: Int, character: CharacterCredit): String =
    "cast_${character.remoteId ?: index}_${character.name.trim().lowercase().hashCode()}"

internal fun voiceActorKey(character: CharacterCredit, va: VoiceActorCredit, index: Int): String =
    "va_${character.remoteId ?: character.name.hashCode()}_${va.remoteId ?: index}_${va.name.trim().lowercase().hashCode()}"

internal fun productionStudioKey(studio: String): String =
    "studio_${studio.trim().lowercase().hashCode()}"

private fun encodeQuery(name: String): String =
    URLEncoder.encode(name, Charsets.UTF_8.name()).replace("+", "%20")

internal fun staffSearchUrl(name: String): String =
    "https://anilist.co/search/staff?search=${encodeQuery(name)}"

internal fun characterSearchUrl(name: String): String =
    "https://anilist.co/search/character?search=${encodeQuery(name)}"

internal fun studioSearchUrl(name: String): String =
    "https://anilist.co/search/studio?search=${encodeQuery(name)}"

/**
 * Builds the provider/local summary sheet target for a grouped staff person. Uses only real
 * roles already credited on this title and real AniList staff search/profile identifiers.
 */
internal fun staffCreditInfo(
    title: String,
    allStaff: List<StaffCredit>,
    credits: List<StaffCredit>,
): CreditInfo? {
    val lead = credits.firstOrNull() ?: return null
    val roles = staffRoleSummary(credits)
    val roleSet = credits.map { it.role.trim() }.toSet()
    return CreditInfo(
        name = lead.name,
        role = roles,
        imageUrl = credits.firstNotNullOfOrNull { it.imageUrl },
        description = if (roles.isEmpty()) {
            "Credited on \"$title\"."
        } else {
            "Credited on \"$title\" as $roles."
        },
        otherWorks = allStaff
            .filter { it.name.equals(lead.name, ignoreCase = true) && it.role.trim() !in roleSet }
            .map { "Also credited as ${it.role}" },
        sourceUrl = staffSearchUrl(lead.name),
        sourceLabel = "Open ${lead.name} on AniList",
        kind = CreditKind.STAFF,
        remoteId = credits.firstNotNullOfOrNull { it.remoteId?.takeIf { id -> id > 0 } },
    )
}

/** Builds the character sheet target; lists every real voice actor without picking a primary. */
internal fun characterCreditInfo(
    title: String,
    character: CharacterCredit,
): CreditInfo {
    val roleLabel = characterRoleLabel(character.role)
    val voices = character.voiceActors.joinToString(", ") { va ->
        "${va.name} (${voiceActorLanguage(va)})"
    }
    return CreditInfo(
        name = character.name,
        role = roleLabel ?: "Character",
        imageUrl = character.imageUrl,
        description = buildString {
            append("Character from \"$title\".")
            if (voices.isNotEmpty()) append(" Voiced by $voices.")
        },
        otherWorks = character.voiceActors.map { va ->
            "Voiced by ${va.name} (${voiceActorLanguage(va)})"
        },
        sourceUrl = characterSearchUrl(character.name),
        sourceLabel = "Open ${character.name} on AniList",
        kind = CreditKind.CHARACTER,
        remoteId = character.remoteId,
    )
}

/** Builds the voice-actor sheet target, distinct from the character target. */
internal fun voiceActorCreditInfo(
    title: String,
    character: CharacterCredit,
    va: VoiceActorCredit,
): CreditInfo {
    val language = voiceActorLanguage(va)
    return CreditInfo(
        name = va.name,
        role = "$language voice of ${character.name}",
        imageUrl = va.imageUrl,
        description = "Voiced ${character.name} in $language on \"$title\".",
        otherWorks = buildList {
            add("Voice of ${character.name} ($language)")
            characterRoleLabel(character.role)?.let { add("Character role: $it") }
        },
        sourceUrl = staffSearchUrl(va.name),
        sourceLabel = "Open ${va.name} on AniList",
        kind = CreditKind.STAFF,
        remoteId = va.remoteId,
    )
}

/** Builds the studio sheet target. Role is the provider's main-studio category only. */
internal fun studioCreditInfo(
    title: String,
    allStudios: List<String>,
    studio: String,
    studioId: Int?,
): CreditInfo = CreditInfo(
    name = studio,
    role = "Animation studio",
    description = "Listed by the catalog as an animation studio for \"$title\".",
    otherWorks = allStudios
        .filter { it != studio }
        .map { "Co-credited on \"$title\" with $it" },
    sourceUrl = studioSearchUrl(studio),
    sourceLabel = "Open $studio on AniList",
    kind = CreditKind.STUDIO,
    remoteId = studioId?.takeIf { it > 0 },
)

/** Convenience for the header subtitle: the anime's preferred title only. */
internal fun creditsSubtitle(anime: Anime): String = anime.preferredTitle
