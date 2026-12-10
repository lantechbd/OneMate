package com.lantechbd.onemate.engine

/**
 * Free / premium tiers of the app's features.
 *
 * Every feature belongs to one category. The admin edits two Remote Config values in the Firebase Console:
 *  - `enforce_premium` ("true" / "false"): the master switch; while it is false everything is free, whatever the categories say;
 *  - `premium_categories`: the categories that are premium, separated by commas, for example "ai,history_filter".
 * Changing a value and publishing it moves a whole category, with no app update.
 */
object Features {
    const val AI = "ai"
    const val HISTORY_FILTER = "history_filter"
    const val SCREEN_TOOLS = "screen_tools"
    const val THEMES = "themes"
    const val TOOLS_ADVANCED = "tools_advanced"

    /** All categories the admin can put in `premium_categories`. */
    val ALL = listOf(AI, HISTORY_FILTER, SCREEN_TOOLS, THEMES, TOOLS_ADVANCED)

    /** The master switch and the premium categories as last read from Remote Config (or the saved copy). */
    data class Config(val enforce: Boolean = false, val premium: Set<String> = emptySet())

    @Volatile
    var config: Config = Config()

    /** Whether the signed-in user holds premium; set by the account layer when a purchase or an admin grant is known. */
    @Volatile
    var premiumUser: Boolean = false

    /** Splits the `premium_categories` text; blanks and unknown spellings are dropped, case is ignored. */
    fun parseCategories(text: String?): Set<String> =
        (text ?: "").split(',', ';', ' ').map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()

    fun parse(enforce: String?, categories: String?): Config =
        Config(enforce = enforce?.trim()?.lowercase() == "true", premium = parseCategories(categories))

    /** True when [category] is marked premium (shown with a PRO label), whether or not it is enforced yet. */
    fun isPremiumCategory(category: String, cfg: Config = config): Boolean = category.lowercase() in cfg.premium

    /** True when the user may use a feature of [category] right now. */
    fun allowed(category: String, cfg: Config = config, premium: Boolean = premiumUser): Boolean =
        !cfg.enforce || !isPremiumCategory(category, cfg) || premium
}
