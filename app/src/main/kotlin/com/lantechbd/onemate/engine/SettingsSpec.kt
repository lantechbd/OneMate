package com.lantechbd.onemate.engine

/**
 * The list of app settings that follow the user's account: their names, groups, allowed values and defaults.
 * Everything is text, so the same map can be saved on the phone and in the cloud account and checked on the way in.
 */
object SettingsSpec {
    enum class Kind { BOOL, INT, FLOAT, CHOICE, PACK, PAGES }

    /** One setting: [min] and [max] limit numbers; [choices] lists the allowed texts of a CHOICE. */
    class Item(
        val key: String, val category: String, val kind: Kind, val default: String,
        val min: Double = 0.0, val max: Double = 0.0, val choices: List<String> = emptyList(),
    )

    const val LOOK = "look"
    const val LANGUAGE = "language"
    const val KEYPAD = "keypad"
    const val SCIKEYPAD = "scikeypad"
    const val SOUND = "sound"
    const val RESULTS = "results"
    const val UNITS = "units"
    const val MOUSE = "mouse"
    const val PAGES = "pages"
    /** The look of the Settings page itself. */
    const val PAGE_LOOK = "pagelook"
    /** The one setting that holds the settings of single pages. */
    const val PAGES_KEY = "pages"
    /** The one setting that holds every mouse setting. */
    const val MOUSE_KEY = "mouse"

    /** Order of the groups on the Settings page. */
    val CATEGORIES = listOf(LOOK, LANGUAGE, KEYPAD, SCIKEYPAD, SOUND, RESULTS, UNITS, MOUSE, PAGES, PAGE_LOOK)

    /** Highest numbers of the mouse choices: pad design, typing behaviour and wheel look. */
    const val PAD_DESIGN_MAX = 6
    const val PAD_TYPING_MAX = 3
    const val WHEEL_STYLE_MAX = 2
    const val PAD_COLOR_MAX = 14
    const val MOUSE_ICON_MAX = 14
    /** Looks of the blinking mouse key: 0 a ring, 1 a ring on a purple circle. */
    const val MOUSE_BLINK_MAX = 1

    private fun percent(key: String, default: String = "50.0") = Item(key, MOUSE, Kind.FLOAT, default, 0.0, 100.0)
    private fun flag(key: String, default: Boolean) = Item(key, MOUSE, Kind.BOOL, default.toString())

    /** Smallest and largest keyboard size factor (the standard size is the smallest). */
    const val KEY_SCALE_MIN = 1.0859
    const val KEY_SCALE_MAX = 2.4

    /** Highest skin number (the UI list has the standard look plus 38 skins) and highest accent number (42 accent colours). */
    const val SKIN_MAX = 38
    const val ACCENT_MAX = 41
    /** Highest blink colour number (10 colours). */
    const val BLINK_COLOR_MAX = 9
    /** Highest More button colour number (10 colours). */
    const val MORE_COLOR_MAX = 9

    /** The settings inside the packed "mouse" value. */
    val MOUSE_ITEMS: List<Item> = listOf(
        percent("mouseSpeed"), percent("mouseAccel"), percent("mouseDouble"), percent("mouseScroll"), percent("mouseSize"),
        flag("mouseTap", false), flag("mouseRight", false),
        Item("padDesign", MOUSE, Kind.INT, "6", 0.0, PAD_DESIGN_MAX.toDouble()),
        percent("padWide"), percent("padTall"), percent("padX"), percent("padY", "100.0"),
        Item("padTyping", MOUSE, Kind.INT, "0", 0.0, PAD_TYPING_MAX.toDouble()),
        flag("padSwap", true),
        Item("wheelStyle", MOUSE, Kind.INT, "0", 0.0, WHEEL_STYLE_MAX.toDouble()),
        // Extra features F1 to F8
        flag("padFold", true), flag("padKeyRow", false), flag("padEditRow", true), flag("padLoupe", false),
        flag("padFade", false), flag("padTuck", false), flag("padTwoTap", true), flag("padMagnet", false),
        Item("mouseBlink", MOUSE, Kind.INT, "0", 0.0, MOUSE_BLINK_MAX.toDouble()),
        // Colours of the pad: 0 porcelain white, 1 graphite black (standard), 2 white with amber buttons
        Item("padColor", MOUSE, Kind.INT, "1", 0.0, PAD_COLOR_MAX.toDouble()),
        // The mouse sign of the mouse key, with or without stroke, and the pad with or without outlines
        Item("mouseIcon", MOUSE, Kind.INT, "0", 0.0, MOUSE_ICON_MAX.toDouble()),
        flag("mouseIconSolid", false), flag("padStroke", false),
    )

    /** Writes several settings as one text: "name:value,name:value". */
    fun pack(values: Map<String, String>): String = values.entries.joinToString(",") { it.key + ":" + it.value }

    fun unpack(text: String): Map<String, String> =
        text.split(",").mapNotNull { e -> e.indexOf(':').takeIf { it > 0 }?.let { e.substring(0, it) to e.substring(it + 1) } }.toMap()

    val ITEMS: List<Item> = listOf(
        Item("dark", LOOK, Kind.BOOL, "false"),
        Item("skin", LOOK, Kind.INT, "0", 0.0, SKIN_MAX.toDouble()),
        Item("accent", LOOK, Kind.INT, "0", 0.0, ACCENT_MAX.toDouble()),
        Item("bangla", LANGUAGE, Kind.CHOICE, "system", choices = listOf("system", "true", "false")),
        Item("keyScale", KEYPAD, Kind.FLOAT, KEY_SCALE_MIN.toString(), KEY_SCALE_MIN, KEY_SCALE_MAX),
        Item("handSide", KEYPAD, Kind.INT, "0", 0.0, 2.0),
        Item("bubbles", KEYPAD, Kind.BOOL, "false"),
        Item("blink", KEYPAD, Kind.BOOL, "true"),
        Item("blinkColor", KEYPAD, Kind.INT, "0", 0.0, BLINK_COLOR_MAX.toDouble()),
        // Background colour of the More button (10 colours, 0 = purple)
        Item("moreColor", KEYPAD, Kind.INT, "0", 0.0, MORE_COLOR_MAX.toDouble()),
        Item("autoRotate", KEYPAD, Kind.BOOL, "true"),
        // The animation of a keypad swipe (see FlipMath): 1 the light sweep (standard), 0 the page turn, 2 to 6 the others
        Item("flip", KEYPAD, Kind.INT, FlipMath.SWEEP.toString(), 0.0, FlipMath.MAX.toDouble()),
        Item("keypadStyle", SCIKEYPAD, Kind.INT, "0", 0.0, 1.0),
        Item("sound", SOUND, Kind.BOOL, "false"),
        Item("angle", RESULTS, Kind.INT, "0", 0.0, 2.0),
        Item("resultStyle", RESULTS, Kind.INT, "0", 0.0, 2.0),
        Item("si", RESULTS, Kind.BOOL, "false"),
        Item("digits", RESULTS, Kind.INT, "10", 6.0, 15.0),
        Item("lengthUnit", UNITS, Kind.CHOICE, "mm", choices = MeasureMath.UNITS.map { it.first }),
        // All mouse settings travel as one value, so the settings document stays small (see MOUSE_ITEMS)
        Item(MOUSE_KEY, MOUSE, Kind.PACK, pack(MOUSE_ITEMS.associate { it.key to it.default })),
        // The settings of single pages (see PageStyles); empty while every page follows the whole app
        Item(PAGES_KEY, PAGES, Kind.PAGES, ""),
        // The gear of single pages in the top bar: hidden until the user adds it
        Item("pageGear", PAGES, Kind.BOOL, "false"),
        // The look of the Settings page: 0 list, 1 tabs, 2 fold (see SettingsLayout)
        Item("setLook", PAGE_LOOK, Kind.INT, SettingsLayout.FOLD.toString(), 0.0, SettingsLayout.MAX.toDouble()),
    )

    private val byKey = ITEMS.associateBy { it.key }

    /** The default values of one group, or of every setting when [category] is null. */
    fun defaults(category: String? = null): Map<String, String> =
        ITEMS.filter { category == null || it.category == category }.associate { it.key to it.default }

    /** Keeps only known settings with valid values; a wrong value falls back to the default (numbers are held inside their limits). */
    private fun clean(item: Item, value: String): String = when (item.kind) {
        Kind.BOOL -> if (value == "true" || value == "false") value else item.default
        Kind.INT -> value.toIntOrNull()?.coerceIn(item.min.toInt(), item.max.toInt())?.toString() ?: item.default
        Kind.FLOAT -> value.toDoubleOrNull()?.takeIf { it.isFinite() }?.coerceIn(item.min, item.max)?.toString() ?: item.default
        Kind.CHOICE -> if (value in item.choices) value else item.default
        Kind.PACK -> cleanPack(value)
        Kind.PAGES -> PageStyles.encode(PageStyles.decode(value))
    }

    /** The known settings of a packed value, each held inside its limits, always in the same order. */
    private fun cleanPack(text: String): String {
        val raw = unpack(text)
        return pack(
            MOUSE_ITEMS.mapNotNull { item -> raw[item.key]?.let { item.key to clean(item, it) } }.toMap(),
        )
    }

    fun sanitize(raw: Map<String, String>): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        for ((key, value) in raw) {
            val item = byKey[key] ?: continue
            out[key] = clean(item, value)
        }
        return out
    }

    /** The settings of [a] that differ from [b] (a missing key counts as the default). */
    fun differences(a: Map<String, String>, b: Map<String, String>): List<String> =
        ITEMS.map { it.key }.filter { (a[it] ?: byKey.getValue(it).default) != (b[it] ?: byKey.getValue(it).default) }
}
