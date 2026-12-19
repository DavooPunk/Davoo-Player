package com.example.model

/**
 * Splits multi-artist metadata strings (`feat.`, `ft.`, `/`, `;`, `,`, `&`) into individual
 * credited artists while preserving iconic bands/duos in built-in and user whitelists.
 */
object ArtistSplitter {

    val BUILT_IN_EXCEPTIONS: List<String> = listOf(
        "AC/DC",
        "Simon & Garfunkel",
        "Earth, Wind & Fire",
        "Guns N' Roses",
        "Run-D.M.C.",
        "P!nk",
        "Tears for Fears",
        "Florence + the Machine",
        "Hall & Oates",
        "Daryl Hall & John Oates",
        "Crosby, Stills & Nash",
        "Crosby, Stills, Nash & Young",
        "Kool & the Gang",
        "Of Monsters and Men",
        "Peter, Paul and Mary",
        "Brooks & Dunn",
        "Belle & Sebastian",
        "Coheed and Cambria",
        "Tegan and Sara",
        "Angus & Julia Stone",
        "Hootie & the Blowfish",
        "Echo & the Bunnymen",
        "Iron & Wine",
        "Mumford & Sons",
        "Above & Beyond",
        "Chase & Status",
        "Wisin & Yandel",
        "Zion & Lennox",
        "Jowell & Randy",
        "RKM & Ken-Y",
        "Jesse & Joy",
        "Aly & AJ",
        "She & Him",
        "Huey Lewis & the News",
        "Tyler, The Creator"
    )

    private val featRegex = Regex(
        pattern = """(?i)(?:\s*[(\[]\s*(?:feat\.?|ft\.?|featuring)\s+|\s+(?:feat\.?|ft\.?|featuring)\s+)"""
    )

    private val exceptionRegexCache = java.util.concurrent.ConcurrentHashMap<String, Regex>()
    private val delimiterRegexCache = java.util.concurrent.ConcurrentHashMap<Int, Regex>()

    private fun exceptionRegexFor(exception: String): Regex {
        val key = exception.lowercase()
        return exceptionRegexCache.getOrPut(key) {
            Regex("(?i)(?<![\\p{L}\\p{N}])${Regex.escape(exception)}(?![\\p{L}\\p{N}])")
        }
    }

    private fun delimiterRegexFor(settings: ArtistSplitSettings): Regex? {
        var mask = 0
        if (settings.splitOnSemicolon) mask = mask or 1
        if (settings.splitOnSlash) mask = mask or 2
        if (settings.splitOnComma) mask = mask or 4
        if (settings.splitOnAmpersand) mask = mask or 8
        if (mask == 0) return null
        return delimiterRegexCache.getOrPut(mask) {
            val patterns = buildList {
                if (mask and 1 != 0) add("\\s*;\\s*")
                if (mask and 2 != 0) add("\\s*/\\s*")
                if (mask and 4 != 0) add("\\s*,\\s*")
                if (mask and 8 != 0) add("\\s*&\\s*")
            }
            Regex(patterns.joinToString("|"))
        }
    }

    fun splitArtists(
        rawArtist: String,
        settings: ArtistSplitSettings = ArtistSplitSettings()
    ): List<String> {
        val trimmed = rawArtist.trim()
        if (trimmed.isBlank()) return listOf("Artista desconocido")
        if (!settings.enabled) return listOf(trimmed)

        val protectedNames = buildProtectedExceptionList(settings)
        val placeholderToOriginal = LinkedHashMap<String, String>()
        var working = trimmed

        for (idx in protectedNames.indices) {
            val exception = protectedNames[idx]
            if (exception.isBlank() || !working.contains(exception, ignoreCase = true)) continue
            val regex = exceptionRegexFor(exception)
            if (regex.containsMatchIn(working)) {
                val token = "\uE000ARTEXC${idx}\uE001"
                placeholderToOriginal[token] = exception
                working = regex.replace(working) { matchResult ->
                    // Preserve original casing from tag if it matches
                    placeholderToOriginal[token] = matchResult.value
                    token
                }
            }
        }

        val chunks = mutableListOf(working)

        if (settings.splitOnFeat) {
            val next = mutableListOf<String>()
            for (chunk in chunks) {
                val parts = chunk.split(featRegex)
                parts.forEachIndexed { idx, part ->
                    var cleaned = part.trim()
                    if (idx > 0) {
                        cleaned = cleaned.trimEnd(')', ']').trim()
                    }
                    if (cleaned.isNotEmpty()) next.add(cleaned)
                }
            }
            chunks.clear()
            chunks.addAll(next)
        }

        val combinedRegex = delimiterRegexFor(settings)
        if (combinedRegex != null) {
            val next = mutableListOf<String>()
            for (chunk in chunks) {
                chunk.split(combinedRegex).forEach { part ->
                    val cleaned = part.trim().trim('(', ')')
                    if (cleaned.isNotEmpty()) next.add(cleaned)
                }
            }
            chunks.clear()
            chunks.addAll(next)
        }

        val deduplicated = LinkedHashMap<String, String>()
        for (rawPart in chunks) {
            var restored = rawPart
            placeholderToOriginal.forEach { (token, original) ->
                restored = restored.replace(token, original)
            }
            restored = restored.trim()
                .trim(',', ';', '/', '&')
                .trim()
            if (restored.isNotEmpty()) {
                val key = restored.lowercase()
                if (!deduplicated.containsKey(key)) {
                    deduplicated[key] = restored
                }
            }
        }

        return if (deduplicated.isEmpty()) listOf(trimmed) else deduplicated.values.toList()
    }

    fun buildProtectedExceptionList(settings: ArtistSplitSettings): List<String> {
        val seen = LinkedHashMap<String, String>()
        (BUILT_IN_EXCEPTIONS + settings.customExceptions).forEach { raw ->
            val clean = raw.trim()
            if (clean.isNotEmpty()) {
                val key = clean.lowercase()
                if (!seen.containsKey(key)) {
                    seen[key] = clean
                }
            }
        }
        // Longer phrases first so e.g. "Crosby, Stills, Nash & Young" matches before "Crosby, Stills & Nash"
        return seen.values.sortedByDescending { it.length }
    }
}
