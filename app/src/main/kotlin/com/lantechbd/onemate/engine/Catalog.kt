package com.lantechbd.onemate.engine

/**
 * One calculator of the catalog. [link] names the tool of the app that already does the work ("eng@3" is a kind inside a
 * tool); a leading '~' means the tool covers only a part of it, and an empty link means it is not built yet.
 * [warn] marks a calculator that an expert has to check before it is built.
 */
data class CatalogItem(
    val code: String, val en: String, val bn: String, val icon: String, val link: String, val warn: Boolean,
) {
    val ready: Boolean get() = link.isNotEmpty() && !link.startsWith("~")
    val partial: Boolean get() = link.startsWith("~")
    /** The tool to open, or "" when there is nothing to open. */
    val target: String get() = link.removePrefix("~")
}

/** A sub-category of a mode, or (mode "eng") the list of one engineering department. */
data class CatalogSection(
    val mode: String, val key: String, val en: String, val bn: String,
    val basic: List<String>, val more: List<String>, val icon: String,
)

/** A division of the engineering mode. */
data class CatalogDivision(val id: String, val en: String, val bn: String, val icon: String)

/** A department name inside a division; [page] is the key of the list it opens (several names may share one list). */
data class CatalogDept(val division: String, val id: String, val en: String, val bn: String, val page: String)

/** The names of all calculators of the modes, read from the asset file "catalog.tsv". Plain Kotlin, no Android parts. */
class Catalog(
    val items: Map<String, CatalogItem>,
    val sections: List<CatalogSection>,
    val divisions: List<CatalogDivision>,
    val depts: List<CatalogDept>,
) {
    /** The sub-categories of a mode in their order. */
    fun sectionsOf(mode: String): List<CatalogSection> = sections.filter { it.mode == mode }

    fun section(mode: String, key: String): CatalogSection? = sections.firstOrNull { it.mode == mode && it.key == key }

    fun deptsOf(division: String): List<CatalogDept> = depts.filter { it.division == division }

    fun items(codes: List<String>): List<CatalogItem> = codes.mapNotNull { items[it] }

    /** The most used calculators of a list of sections, in serial order. */
    fun basicOf(list: List<CatalogSection>): List<CatalogItem> = serial(list.flatMap { it.basic })

    /** Everything of a list of sections (the basic ones included), each once, in serial order. */
    fun allOf(list: List<CatalogSection>): List<CatalogItem> = serial(list.flatMap { it.basic + it.more })

    /** Every calculator a mode covers; for "eng" this is everything the departments list. */
    fun modeItems(mode: String): List<CatalogItem> = allOf(sectionsOf(mode))

    /** Orders codes by family (in order of first appearance) and by number inside the family; repeats are dropped. */
    private fun serial(codes: List<String>): List<CatalogItem> {
        val unique = codes.distinct()
        val families = unique.map { familyOf(it) }.distinct()
        return items(unique.sortedWith(compareBy<String> { families.indexOf(familyOf(it)) }.thenBy { numberOf(it) }))
    }

    /**
     * Calculators matching [query] by code, English name or Bengali name. An exact code comes first, then names that
     * start with the words, then the rest; every word of the query has to be found.
     */
    fun search(pool: List<CatalogItem>, query: String): List<CatalogItem> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        val words = q.split(Regex("\\s+"))
        return pool.filter { item ->
            val text = item.code.lowercase() + " " + item.en.lowercase() + " " + item.bn.lowercase()
            words.all { it in text }
        }.sortedBy { item ->
            when {
                item.code.lowercase() == q -> 0
                item.en.lowercase().startsWith(q) || item.bn.startsWith(q) -> 1
                else -> 2
            }
        }
    }

    companion object {
        /** v0.1.284: false leaves every calculator that is not built yet ("Soon") out of all lists and searches; the names stay in catalog.tsv. */
        const val SHOW_UNBUILT = false

        /** The calculators a list may show: all of them, or only those that open a tool. */
        fun shown(list: List<CatalogItem>): List<CatalogItem> = if (SHOW_UNBUILT) list else list.filter { it.target.isNotEmpty() }

        /** The letters of a code: "EL12" gives "EL". */
        fun familyOf(code: String): String = code.takeWhile { it.isLetter() }

        fun numberOf(code: String): Int = code.dropWhile { it.isLetter() }.toIntOrNull() ?: 0

        /** Reads the tab separated text of the asset; unknown and short lines are skipped. */
        fun parse(text: String): Catalog {
            val items = LinkedHashMap<String, CatalogItem>()
            val sections = ArrayList<CatalogSection>()
            val divisions = ArrayList<CatalogDivision>()
            val depts = ArrayList<CatalogDept>()
            fun codes(s: String) = s.split(' ').filter { it.isNotEmpty() }
            for (line in text.lineSequence()) {
                val f = line.trimEnd('\r').split('\t')
                when (f[0]) {
                    "I" -> if (f.size >= 7) items[f[1]] = CatalogItem(f[1], f[2], f[3], f[4], f[5], f[6] == "1")
                    "S" -> if (f.size >= 8) sections.add(CatalogSection(f[1], f[2], f[3], f[4], codes(f[5]), codes(f[6]), f[7]))
                    "V" -> if (f.size >= 5) divisions.add(CatalogDivision(f[1], f[2], f[3], f[4]))
                    "D" -> if (f.size >= 6) depts.add(CatalogDept(f[1], f[2], f[3], f[4], f[5]))
                }
            }
            return Catalog(items, sections, divisions, depts)
        }
    }
}
