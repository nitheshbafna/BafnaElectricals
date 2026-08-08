package com.stockflow.app.ocr

/** A single draft row produced from scanned or pasted text, before the user confirms it. */
data class DraftEntry(
    val name: String,
    val quantity: Int = 1,
    val price: Double = 0.0,
    val sku: String = "",
    val source: String = ""
)

/**
 * Turns free-form text (OCR output, a pasted delivery note, a typed list) into draft rows.
 *
 * Recognised shapes per line, in any combination:
 *   "12 x Widget A @ 4.50"   "Widget A x12  4,50"   "SKU-7781 Widget A 12"   "Widget A,12,4.50"
 */
object EntryParser {

    private val SKU_PATTERN = Regex("""^(?=.*\d)[A-Z0-9]{2,}(?:[-_/][A-Z0-9]+)+$""")
    private val LEADING_QTY = Regex("""^(\d{1,6})\s*(?:x|X|\*)\s+""")
    private val TRAILING_QTY = Regex("""\s(?:x|X|\*|qty|QTY|Qty)\s*(\d{1,6})\b""")
    private val PRICE_MARKED = Regex("""(?:@|₹|\$|£|€|rs\.?|Rs\.?|RS\.?)\s*(\d{1,9}(?:[.,]\d{1,2})?)""")
    private val NUMBER = Regex("""\b\d{1,9}(?:[.,]\d{1,2})?\b""")
    private val HAS_LETTER = Regex("""\p{L}""")

    fun parse(rawText: String): List<DraftEntry> =
        rawText.lineSequence()
            .flatMap { it.split('\t', ';', '|').asSequence() }
            .mapNotNull { parseLine(it) }
            .toList()

    fun parseLine(rawLine: String): DraftEntry? {
        val line = rawLine.replace(',', ' ').trim().replace(Regex("""\s{2,}"""), " ")
        if (line.length < 2 || !HAS_LETTER.containsMatchIn(line)) return null

        var working = line
        var quantity: Int? = null
        var price: Double? = null

        PRICE_MARKED.find(working)?.let { match ->
            price = match.groupValues[1].replace(',', '.').toDoubleOrNull()
            working = working.removeRange(match.range).trim()
        }

        LEADING_QTY.find(working)?.let { match ->
            quantity = match.groupValues[1].toIntOrNull()
            working = working.removeRange(match.range).trim()
        }

        if (quantity == null) {
            TRAILING_QTY.find(working)?.let { match ->
                quantity = match.groupValues[1].toIntOrNull()
                working = working.removeRange(match.range).trim()
            }
        }

        val sku = working.split(' ').firstOrNull { SKU_PATTERN.matches(it) }.orEmpty()
        if (sku.isNotEmpty()) working = working.replaceFirst(sku, "").trim()

        // Remaining bare numbers: a decimal is a price, a plain integer is a quantity.
        for (match in NUMBER.findAll(working).toList().asReversed()) {
            val token = match.value
            val isDecimal = token.contains('.') || token.contains(',')
            when {
                isDecimal && price == null -> price = token.replace(',', '.').toDoubleOrNull()
                !isDecimal && quantity == null -> quantity = token.toIntOrNull()
                else -> continue
            }
            working = working.removeRange(match.range)
        }

        val name = working.replace(Regex("""[\s\-–—:.]+$"""), "")
            .replace(Regex("""^[\s\-–—:.]+"""), "")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
        if (name.isEmpty() || !HAS_LETTER.containsMatchIn(name)) return null

        return DraftEntry(
            name = name,
            quantity = quantity ?: 1,
            price = price ?: 0.0,
            sku = sku,
            source = rawLine.trim()
        )
    }
}
