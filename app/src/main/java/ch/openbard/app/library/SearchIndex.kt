package ch.openbard.app.library

import androidx.compose.runtime.Immutable
import java.text.Normalizer
import java.util.Locale

@Immutable
class SearchIndex<T> private constructor(
    private val entries: List<Entry<T>>,
) {
    fun search(query: String): List<T> {
        val terms = normalizeSearchQuery(query)
        if (terms.isEmpty()) {
            return entries.map { entry -> entry.key }
        }

        return buildList {
            entries.forEach { entry ->
                if (entry.matches(terms)) {
                    add(entry.key)
                }
            }
        }
    }

    companion object {
        fun <T> of(documents: List<SearchDocument<T>>): SearchIndex<T> =
            SearchIndex(
                documents.map { document ->
                    Entry(
                        key = document.key,
                        fields =
                            document.searchableFields
                                .mapNotNull { field ->
                                    field?.let(::normalizeSearchText)
                                }.filter { field -> field.isNotEmpty() },
                    )
                },
            )
    }

    private data class Entry<T>(
        val key: T,
        val fields: List<String>,
    ) {
        fun matches(terms: List<String>): Boolean =
            terms.all { term ->
                fields.any { field -> field.contains(term) }
            }
    }
}

class SearchDocument<T>(
    val key: T,
    val searchableFields: List<String?>,
)

internal fun normalizeSearchText(value: String): String {
    val normalized =
        Normalizer
            .normalize(value, Normalizer.Form.NFKD)
            .lowercase(Locale.ROOT)
    val result = StringBuilder(normalized.length)
    var pendingSpace = false

    normalized.forEach { character ->
        when {
            character.isCombiningMark() -> {
                Unit
            }

            character.isWhitespace() -> {
                pendingSpace = result.isNotEmpty()
            }

            else -> {
                if (pendingSpace) {
                    result.append(' ')
                    pendingSpace = false
                }
                result.append(character)
            }
        }
    }

    return result.toString()
}

private fun normalizeSearchQuery(query: String): List<String> =
    normalizeSearchText(query)
        .split(' ')
        .filter { term -> term.isNotEmpty() }

private fun Char.isCombiningMark(): Boolean =
    when (Character.getType(this)) {
        Character.NON_SPACING_MARK.toInt(),
        Character.COMBINING_SPACING_MARK.toInt(),
        Character.ENCLOSING_MARK.toInt(),
        -> true

        else -> false
    }
