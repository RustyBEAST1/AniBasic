package app.anibasic.android.ui.components

/** A run of synopsis text with inline emphasis flags. */
data class SynopsisSegment(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
)

/** One paragraph of a synopsis (a blank line or a block-level HTML tag separates paragraphs). */
data class SynopsisBlock(val segments: List<SynopsisSegment>) {
    val plainText: String get() = segments.joinToString("") { it.text }
}

/**
 * Converts provider synopsis markup (AniList/MAL return HTML: `<br>`, `<p>`, `<b>`, `<i>`,
 * entities, occasional `<a>`/`<span>` wrappers) into clean paragraphs with bold/italic runs.
 *
 * Rules:
 * - `<br>` variants become line breaks; `<p>`/`</p>`/`<div>` become paragraph breaks.
 * - Supported entities (named + decimal + hex numeric) are decoded, including `&amp;` last so
 *   `&amp;lt;` does not turn into a tag.
 * - `<b>/<strong>` and `<i>/<em>` toggle inline emphasis; every other tag is stripped while its
 *   text content is kept.
 * - Runs of whitespace collapse to one space; blank lines are dropped, never emitted literally.
 */
object SynopsisParser {
    private val brRegex = Regex("(?i)<br\\s*/?\\s*>")
    private val paragraphOpenRegex = Regex("(?i)<p(\\s[^>]*)?>")
    private val blockCloseRegex = Regex("(?i)</(p|div|li|ul|ol|h[1-6])\\s*>")
    private val divOpenRegex = Regex("(?i)<div(\\s[^>]*)?>")
    private val listItemOpenRegex = Regex("(?i)<li(\\s[^>]*)?>")
    private val commentRegex = Regex("(?s)<!--.*?-->")
    private val tagRegex = Regex("<[^>]+>")
    private val numericEntityRegex = Regex("&#(x?)([0-9a-fA-F]+);")
    private val whitespaceRegex = Regex("[\\s\\u00A0]+")

    private val namedEntities = mapOf(
        "amp" to "&",
        "lt" to "<",
        "gt" to ">",
        "quot" to "\"",
        "apos" to "'",
        "nbsp" to " ",
        "mdash" to "\u2014",
        "ndash" to "\u2013",
        "hellip" to "\u2026",
        "lsquo" to "\u2018",
        "rsquo" to "\u2019",
        "ldquo" to "\u201C",
        "rdquo" to "\u201D",
        "apos" to "'",
        "times" to "\u00D7",
        "copy" to "\u00A9",
        "reg" to "\u00AE",
        "trade" to "\u2122",
        "eacute" to "\u00E9",
        "egrave" to "\u00E8",
        "agrave" to "\u00E0",
        "aacute" to "\u00E1",
        "ouml" to "\u00F6",
        "uuml" to "\u00FC",
        "auml" to "\u00E4",
        "deg" to "\u00B0",
        "middot" to "\u00B7",
        "bull" to "\u2022",
        "prime" to "\u2032",
        "Prime" to "\u2033",
    )
    private val namedEntityRegex = Regex("&([a-zA-Z][a-zA-Z0-9]{1,10});")

    fun parse(raw: String?): List<SynopsisBlock> {
        if (raw.isNullOrBlank()) return emptyList()
        var text = raw.replace("\r\n", "\n").replace('\r', '\n')
        text = commentRegex.replace(text, "")
        text = brRegex.replace(text, "\n")
        text = paragraphOpenRegex.replace(text, "\n\n")
        text = listItemOpenRegex.replace(text, "\n\n")
        text = divOpenRegex.replace(text, "\n\n")
        text = blockCloseRegex.replace(text, "\n\n")
        // Strip markup first so escaped markup such as `&lt;b&gt;` survives as literal text.
        text = text.replace(Regex("(?i)</?(b|strong)\\s*>"), "\u0001")
        text = text.replace(Regex("(?i)</?(i|em)\\s*>"), "\u0002")
        text = text.replace(Regex("(?i)</?(u|span|a|small|sup|sub|font)(\\s[^>]*)?>"), "")
        text = text.replace(tagRegex, "")
        text = decodeEntities(text)

        val blocks = mutableListOf<SynopsisBlock>()
        text.split('\n').forEach { rawLine ->
            val line = whitespaceRegex.replace(rawLine, " ").trim()
            if (line.isEmpty()) return@forEach
            val segments = buildSegments(line)
            if (segments.isNotEmpty()) blocks += SynopsisBlock(segments)
        }
        return blocks
    }

    /** Plain-text synopsis with paragraphs separated by a blank line. */
    fun plainText(raw: String?): String? =
        parse(raw).joinToString("\n\n") { it.plainText }.takeIf { it.isNotBlank() }

    private fun buildSegments(line: String): List<SynopsisSegment> {
        val result = mutableListOf<SynopsisSegment>()
        var bold = false
        var italic = false
        val buffer = StringBuilder()

        fun flush() {
            if (buffer.isNotEmpty()) {
                val cleaned = whitespaceRegex.replace(buffer.toString(), " ")
                if (cleaned.isNotBlank()) {
                    // Keep interior leading/trailing spaces: trimming here would glue styled runs
                    // together ("A <b>bold</b> and <i>italic</i>" -> "A boldand italic").
                    val seg = SynopsisSegment(cleaned, bold = bold, italic = italic)
                    val last = result.lastOrNull()
                    if (last != null && last.bold == seg.bold && last.italic == seg.italic) {
                        result[result.lastIndex] = last.copy(text = last.text + seg.text)
                    } else {
                        result += seg
                    }
                } else if (result.isNotEmpty()) {
                    // Whitespace sitting between two differently styled runs is still a separator.
                    val last = result.last()
                    if (!last.text.endsWith(" ")) {
                        result[result.lastIndex] = last.copy(text = last.text + " ")
                    }
                }
                buffer.setLength(0)
            }
        }

        for (ch in line) {
            when (ch) {
                '\u0001' -> { flush(); bold = !bold }
                '\u0002' -> { flush(); italic = !italic }
                else -> buffer.append(ch)
            }
        }
        flush()
        return result.mapIndexed { index, seg ->
            if (index == result.lastIndex) seg.copy(text = seg.text.trimEnd()) else seg
        }.filter { it.text.isNotEmpty() }
    }

    private fun decodeEntities(input: String): String {
        var out = numericEntityRegex.replace(input) { match ->
            val hex = match.groupValues[1].isNotEmpty()
            val code = match.groupValues[2].toIntOrNull(if (hex) 16 else 10)
            if (code != null && Character.isValidCodePoint(code)) String(Character.toChars(code)) else match.value
        }
        // Named entities: decode in two passes, &amp; last, so "&amp;quot;" becomes "&quot;"
        // (literal) rather than a quote.
        val ampToken = "\u0003"
        out = out.replace("&amp;", ampToken).replace("&AMP;", ampToken)
        out = namedEntityRegex.replace(out) { match ->
            namedEntities[match.groupValues[1]] ?: match.value
        }
        return out.replace(ampToken, "&")
    }
}

/** Clean plain-text synopsis: paragraphs preserved, no markup or literal `BR` artefacts. */
fun String?.asSynopsis(): String? = SynopsisParser.plainText(this)
