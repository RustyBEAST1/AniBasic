package app.anibasic.android.domain.phase3

/** Encodes the set of anime hidden from the Release Calendar for the DataStore [KEY] entry. */
object CalendarHiddenIds {
    const val KEY = "calendar_hidden_ids"

    fun decode(raw: String?): Set<Long> =
        raw?.split(',')?.mapNotNull { it.trim().toLongOrNull() }?.toSet() ?: emptySet()

    fun encode(ids: Set<Long>): String = ids.sorted().joinToString(",")
}
