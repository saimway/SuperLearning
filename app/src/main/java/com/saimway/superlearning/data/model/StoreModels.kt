package com.saimway.superlearning.data.model

enum class StoreItemCategory(val label: String) {
    CONSUMABLE("Tactical Power-Ups"),
    THEME("HUD Skins"),
    TITLE("Apex Titles"),
}

data class StoreItemSpec(
    val id: String,
    val name: String,
    val description: String,
    val costCoins: Int,
    val category: StoreItemCategory,
    val badgeTag: String,
)

object StoreCatalog {
    const val ITEM_STREAK_SHIELD = "streak_freeze"
    const val ITEM_TIME_WARP = "time_warp"
    const val ITEM_DOUBLE_SPARK = "double_spark"
    const val ITEM_ARMOR_PIERCER = "armor_piercer"

    const val THEME_OBSIDIAN = "theme_obsidian"
    const val THEME_CRIMSON = "theme_crimson"
    const val THEME_EMERALD = "theme_emerald"
    const val THEME_SOLAR = "theme_solar"

    const val TITLE_INITIATE = "title_initiate"
    const val TITLE_NIGHT_OWL = "title_night_owl"
    const val TITLE_SLAYER = "title_slayer"
    const val TITLE_TITAN = "title_titan"
    const val TITLE_APEX = "title_apex"

    val items: List<StoreItemSpec> = listOf(
        StoreItemSpec(
            id = ITEM_STREAK_SHIELD,
            name = "Cryo Streak Shield",
            description = "Automatically saves your Fire Streak once if life interrupts a study day.",
            costCoins = 150,
            category = StoreItemCategory.CONSUMABLE,
            badgeTag = "FIRE GUARD",
        ),
        StoreItemSpec(
            id = ITEM_TIME_WARP,
            name = "Parkinson Time-Warp (+12h)",
            description = "Emergency chrono-scroll: injects +12 hours into an active Chapter Challenge.",
            costCoins = 180,
            category = StoreItemCategory.CONSUMABLE,
            badgeTag = "+12 HOURS",
        ),
        StoreItemSpec(
            id = ITEM_DOUBLE_SPARK,
            name = "2x Spark Elixir (24h)",
            description = "Doubles ALL Coins and XP earned from classes and quizzes for 24 hours.",
            costCoins = 240,
            category = StoreItemCategory.CONSUMABLE,
            badgeTag = "2X LOOT",
        ),
        StoreItemSpec(
            id = ITEM_ARMOR_PIERCER,
            name = "Boss Armor Piercer (50/50)",
            description = "Shatters 2 wrong answers during any tough Boss Attack Quiz.",
            costCoins = 80,
            category = StoreItemCategory.CONSUMABLE,
            badgeTag = "QUIZ AID",
        ),
        StoreItemSpec(
            id = THEME_OBSIDIAN,
            name = "Obsidian Cyber HUD",
            description = "Default deep-space obsidian palette with electric cyan and emerald accents.",
            costCoins = 0,
            category = StoreItemCategory.THEME,
            badgeTag = "DEFAULT",
        ),
        StoreItemSpec(
            id = THEME_CRIMSON,
            name = "Crimson Monarch HUD",
            description = "High-intensity blood ruby & molten gold combat cockpit skin.",
            costCoins = 320,
            category = StoreItemCategory.THEME,
            badgeTag = "MONARCH",
        ),
        StoreItemSpec(
            id = THEME_EMERALD,
            name = "Emerald Matrix HUD",
            description = "Radioactive mint & toxic jade bio-lab focus interface.",
            costCoins = 380,
            category = StoreItemCategory.THEME,
            badgeTag = "BIO-LAB",
        ),
        StoreItemSpec(
            id = THEME_SOLAR,
            name = "Solar Sovereign HUD",
            description = "Imperial gold & plasma amber prestige skin for disciplined finishers.",
            costCoins = 480,
            category = StoreItemCategory.THEME,
            badgeTag = "PRESTIGE",
        ),
        StoreItemSpec(
            id = TITLE_INITIATE,
            name = "HSC Challenger",
            description = "Starter operative badge.",
            costCoins = 0,
            category = StoreItemCategory.TITLE,
            badgeTag = "TITLE",
        ),
        StoreItemSpec(
            id = TITLE_NIGHT_OWL,
            name = "Midnight Sprinter",
            description = "Badge for late-night recorded class grinders.",
            costCoins = 120,
            category = StoreItemCategory.TITLE,
            badgeTag = "TITLE",
        ),
        StoreItemSpec(
            id = TITLE_SLAYER,
            name = "Parkinson Slayer",
            description = "Proves you crush chapters before deadlines expire.",
            costCoins = 260,
            category = StoreItemCategory.TITLE,
            badgeTag = "TITLE",
        ),
        StoreItemSpec(
            id = TITLE_TITAN,
            name = "PCMB Titan",
            description = "Master of Physics, Chemistry, Math & Biology.",
            costCoins = 420,
            category = StoreItemCategory.TITLE,
            badgeTag = "TITLE",
        ),
        StoreItemSpec(
            id = TITLE_APEX,
            name = "HSC 28 Monarch",
            description = "Ultimate badge of elite consistency.",
            costCoins = 650,
            category = StoreItemCategory.TITLE,
            badgeTag = "MYTHIC",
        ),
    )

    fun titleLabel(titleId: String): String =
        items.firstOrNull { it.id == titleId && it.category == StoreItemCategory.TITLE }?.name
            ?: "HSC Challenger"
}
