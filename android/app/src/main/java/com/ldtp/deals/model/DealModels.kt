package com.ldtp.deals.model

data class DealCategory(
    val id: Int,
    val name: String,
    val slug: String,
    val count: Int = 0
)

data class Deal(
    val id: Int,
    val title: String,
    val cleanTitle: String,
    val price: String,
    val numericPrice: Double,
    val originalPrice: String,
    val discountPercent: Int,
    val dealStore: String,
    val image: String,
    val buyUrl: String,
    val sourceUrl: String,
    val date: String,
    val dateFormatted: String,
    val excerpt: String,
    val categories: List<DealCategory>
)

data class CacheMetadata(
    val lastSyncMillis: Long = 0L,
    val totalDeals: Int = 0,
    val estimatedSizeKb: Int = 0
)

enum class ThemeMode(val label: String, val subtitle: String) {
    AMOLED("AMOLED", "Pure black"),
    DARK("Dark", "Slate"),
    LIGHT("Light", "Daylight")
}

enum class AccentPalette(
    val label: String,
    val hex: Long,
    val darkHex: Long
) {
    CRIMSON("Crimson Flame", 0xFFE11D48, 0xFFBE123C),
    EMERALD("Cyber Emerald", 0xFF059669, 0xFF047857),
    BLUE("Electric Blue", 0xFF0284C7, 0xFF0369A1),
    VIOLET("Neon Violet", 0xFF7C3AED, 0xFF6D28D9),
    AMBER("Solar Gold", 0xFFD97706, 0xFFB45309)
}

enum class SortOption(val label: String) {
    LATEST("Latest"),
    DISCOUNT("Top % Off"),
    PRICE_LOW("Lowest $")
}

enum class PriceFilter(val label: String) {
    ALL("All"),
    UNDER_25("Under $25"),
    UNDER_50("Under $50"),
    DEEP_DISCOUNT("50%+ Off")
}

enum class AppTab(val label: String) {
    FEED("Deals"),
    CATEGORIES("Categories"),
    SETTINGS("Settings")
}
