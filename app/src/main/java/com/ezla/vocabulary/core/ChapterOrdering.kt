package com.ezla.vocabulary.core

private val leadingDigitsRegex = Regex("""^(\d+)(.*)$""")

/**
 * Sorts chapter labels by their numeric prefix when present (e.g. 1a, 5b, 10a),
 * falling back to case-insensitive alphabetical order for the remainder of the
 * value or for labels without a number.
 */
fun List<String>.sortedByChapterOrder(): List<String> {
    if (size <= 1) return this.toList()
    return sortedWith { left, right -> compareChapterValues(left, right) }
}

private fun compareChapterValues(left: String, right: String): Int {
    val leftParts = left.toChapterParts()
    val rightParts = right.toChapterParts()
    return when {
        leftParts.number != null && rightParts.number != null -> {
            val numberCompare = leftParts.number.compareTo(rightParts.number)
            if (numberCompare != 0) {
                numberCompare
            } else {
                val suffixCompare =
                    leftParts.suffix.compareTo(rightParts.suffix, ignoreCase = true)
                if (suffixCompare != 0) {
                    suffixCompare
                } else {
                    leftParts.normalized.compareTo(rightParts.normalized, ignoreCase = true)
                        .takeIf { it != 0 } ?: left.compareTo(right)
                }
            }
        }

        leftParts.number != null -> -1
        rightParts.number != null -> 1
        else -> leftParts.normalized.compareTo(rightParts.normalized, ignoreCase = true)
            .takeIf { it != 0 } ?: left.compareTo(right)
    }
}

private fun String.toChapterParts(): ChapterParts {
    val trimmed = trim()
    val match = leadingDigitsRegex.find(trimmed)
    return if (match != null) {
        val number = match.groupValues[1].toLongOrNull()
        val suffix = match.groupValues[2].trimStart()
        ChapterParts(number = number, suffix = suffix, normalized = trimmed)
    } else {
        ChapterParts(number = null, suffix = trimmed, normalized = trimmed)
    }
}

private data class ChapterParts(
    val number: Long?,
    val suffix: String,
    val normalized: String,
)
