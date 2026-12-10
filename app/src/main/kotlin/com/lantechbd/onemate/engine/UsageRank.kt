package com.lantechbd.onemate.engine

/** Counts how often each tool is opened, so the most used ones can be listed first. */
object UsageRank {
    /** A tool is listed only after it was opened this many times. */
    const val MIN_USES = 3
    private const val CEILING = 200

    /** [list] is kept with the tool used last at the end. */
    fun used(list: List<Pair<String, Int>>, id: String): List<Pair<String, Int>> {
        if (id.isBlank() || id.contains('\n') || id.contains('\t')) return list
        val count = (list.firstOrNull { it.first == id }?.second ?: 0) + 1
        val next = list.filter { it.first != id } + (id to count)
        // Old habits fade: when one count grows large, all counts are halved
        return if (count < CEILING) next else next.map { it.first to it.second / 2 }.filter { it.second > 0 }
    }

    /**
     * The ids opened most often (the more recent one first among equals), at most [limit], only those in [valid] and opened
     * at least [minUses] times.
     */
    fun top(list: List<Pair<String, Int>>, valid: Set<String>, limit: Int, minUses: Int = MIN_USES): List<String> =
        list.asReversed().filter { it.second >= minUses && it.first in valid }.sortedByDescending { it.second }.take(limit).map { it.first }

    /** The name a tool opened from the catalog is counted under: a page of the finance tool counts as the finance tool. */
    fun toolKey(target: String): String = if (target.startsWith("finance@")) "finance" else target

    fun encode(list: List<Pair<String, Int>>): String = list.joinToString("\n") { it.first + "\t" + it.second }

    fun decode(text: String?): List<Pair<String, Int>> = text.orEmpty().split("\n").mapNotNull { line ->
        val parts = line.split("\t")
        val count = parts.getOrNull(1)?.toIntOrNull()
        if (parts.size != 2 || parts[0].isBlank() || count == null || count <= 0) null else parts[0] to count
    }
}
