package com.ldtp.deals.data

import android.content.Context
import android.net.Uri
import android.os.Build
import com.ldtp.deals.BuildConfig
import com.ldtp.deals.model.AccentPalette
import com.ldtp.deals.model.CacheMetadata
import com.ldtp.deals.model.Deal
import com.ldtp.deals.model.DealCategory
import com.ldtp.deals.model.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.net.ssl.HttpsURLConnection

data class DealsPageResult(
    val deals: List<Deal>,
    val totalPages: Int,
    val hasMore: Boolean,
    val fromCache: Boolean
)

class DealsRepository(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "deals_ldtp_offline_cache"
        private const val KEY_DEALS = "cached_deals_json"
        private const val KEY_CATEGORIES = "cached_categories_json"
        private const val KEY_LAST_SYNC = "last_sync_millis"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_ACCENT_PALETTE = "accent_palette"
        private const val KEY_DYNAMIC_COLORS = "use_dynamic_colors"
        private const val KEY_GITHUB_REPO = "github_update_repo"
        private const val KEY_AUTO_CHECK_UPDATES = "auto_check_updates"
        private const val KEY_LAST_UPDATE_CHECK = "last_update_check_millis"
        private const val KEY_ALERTS_ENABLED = "deal_alerts_enabled"
        private const val KEY_ALERT_KEYWORDS = "deal_alert_keywords"
        private const val KEY_ALERT_MAX_PRICE = "deal_alert_max_price"
        private const val KEY_LAST_NOTIFIED_DEAL_ID = "last_notified_deal_id"

        const val SITE_URL = "https://deals.ldtp.com/"
        const val DEFAULT_GITHUB_REPO = "amit503591-ui/clearance-deals"

        val INITIAL_CATEGORIES = listOf(
            DealCategory(0, "All Clearance", "all", 0),
            DealCategory(14, "Home & Kitchen", "home-kitchen", 0),
            DealCategory(166, "Electronics & Tech", "electronics", 0),
            DealCategory(18, "Clothing & Shoes", "clothing-shoes-jewelry", 0),
            DealCategory(49, "Video Games", "video-games", 0),
            DealCategory(11, "Sports & Outdoors", "sports-outdoors", 0)
        )
    }

    fun getThemeMode(): ThemeMode {
        val saved = prefs.getString(KEY_THEME_MODE, ThemeMode.AMOLED.name)
        return ThemeMode.entries.firstOrNull { it.name == saved } ?: ThemeMode.AMOLED
    }

    fun saveThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    fun getAccentPalette(): AccentPalette {
        val saved = prefs.getString(KEY_ACCENT_PALETTE, AccentPalette.CRIMSON.name)
        return AccentPalette.entries.firstOrNull { it.name == saved } ?: AccentPalette.CRIMSON
    }

    fun saveAccentPalette(palette: AccentPalette) {
        prefs.edit().putString(KEY_ACCENT_PALETTE, palette.name).apply()
    }

    fun isDynamicColorsEnabled(): Boolean {
        val defaultOn = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        return prefs.getBoolean(KEY_DYNAMIC_COLORS, defaultOn)
    }

    fun setDynamicColorsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DYNAMIC_COLORS, enabled).apply()
    }

    fun getGithubRepo(): String {
        val saved = prefs.getString(KEY_GITHUB_REPO, null)?.trim()
        return when {
            !saved.isNullOrBlank() -> saved
            BuildConfig.GITHUB_REPO.isNotBlank() -> BuildConfig.GITHUB_REPO
            else -> DEFAULT_GITHUB_REPO
        }
    }

    fun saveGithubRepo(repo: String) {
        prefs.edit().putString(KEY_GITHUB_REPO, repo.trim()).apply()
    }

    fun isAutoCheckUpdatesEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_CHECK_UPDATES, true)

    fun setAutoCheckUpdatesEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_CHECK_UPDATES, enabled).apply()
    }

    fun getLastUpdateCheckMillis(): Long = prefs.getLong(KEY_LAST_UPDATE_CHECK, 0L)

    fun saveLastUpdateCheckMillis(timestamp: Long = System.currentTimeMillis()) {
        prefs.edit().putLong(KEY_LAST_UPDATE_CHECK, timestamp).apply()
    }

    fun isDealAlertsEnabled(): Boolean = prefs.getBoolean(KEY_ALERTS_ENABLED, false)

    fun setDealAlertsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ALERTS_ENABLED, enabled).apply()
    }

    fun getAlertKeywords(): String = prefs.getString(KEY_ALERT_KEYWORDS, "") ?: ""

    fun saveAlertKeywords(keywords: String) {
        prefs.edit().putString(KEY_ALERT_KEYWORDS, keywords.trim()).apply()
    }

    fun getAlertMaxPrice(): Double = prefs.getFloat(KEY_ALERT_MAX_PRICE, 0f).toDouble()

    fun saveAlertMaxPrice(maxPrice: Double) {
        prefs.edit().putFloat(KEY_ALERT_MAX_PRICE, maxPrice.coerceAtLeast(0.0).toFloat()).apply()
    }

    fun getLastNotifiedDealId(): Int = prefs.getInt(KEY_LAST_NOTIFIED_DEAL_ID, 0)

    fun saveLastNotifiedDealId(id: Int) {
        prefs.edit().putInt(KEY_LAST_NOTIFIED_DEAL_ID, id).apply()
    }

    fun getCachedDeals(): List<Deal> {
        val raw = prefs.getString(KEY_DEALS, null) ?: return emptyList()
        return runCatching { deserializeDeals(raw) }.getOrDefault(emptyList())
    }

    fun getCachedCategories(): List<DealCategory> {
        val raw = prefs.getString(KEY_CATEGORIES, null) ?: return INITIAL_CATEGORIES
        return runCatching { deserializeCategories(raw) }.getOrDefault(INITIAL_CATEGORIES)
            .ifEmpty { INITIAL_CATEGORIES }
    }

    fun getCacheMetadata(): CacheMetadata {
        val dealsRaw = prefs.getString(KEY_DEALS, "") ?: ""
        val catsRaw = prefs.getString(KEY_CATEGORIES, "") ?: ""
        val sizeKb = ((dealsRaw.length + catsRaw.length) / 1024)
        val dealsCount = runCatching { deserializeDeals(dealsRaw).size }.getOrDefault(0)
        return CacheMetadata(
            lastSyncMillis = prefs.getLong(KEY_LAST_SYNC, 0L),
            totalDeals = dealsCount,
            estimatedSizeKb = sizeKb
        )
    }

    fun clearCache() {
        prefs.edit()
            .remove(KEY_DEALS)
            .remove(KEY_CATEGORIES)
            .remove(KEY_LAST_SYNC)
            .apply()
    }

    suspend fun fetchDeals(
        isOnline: Boolean,
        categoryId: Int = 0,
        searchQuery: String = "",
        page: Int = 1,
        perPage: Int = 15
    ): DealsPageResult = withContext(Dispatchers.IO) {
        if (!isOnline) {
            return@withContext DealsPageResult(
                deals = if (page == 1) getCachedDeals() else emptyList(),
                totalPages = 1,
                hasMore = false,
                fromCache = true
            )
        }

        val params = buildString {
            append("per_page=").append(perPage)
            append("&page=").append(page)
            append("&_embed=true")
            if (categoryId > 0) append("&categories=").append(categoryId)
            if (searchQuery.isNotBlank()) append("&search=").append(Uri.encode(searchQuery.trim()))
        }

        val endpoints = listOf(
            "https://deals.ldtp.com/wp-json/wp/v2/posts?$params",
            "https://deals.ldtp.com/index.php?rest_route=/wp/v2/posts&$params"
        )

        for (endpoint in endpoints) {
            val response = fetchJsonHttpsWithHeaders(endpoint) ?: continue
            val parsed = runCatching {
                val arr = JSONArray(response.body)
                val list = mutableListOf<Deal>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    if (arr.length() == 1 && obj.optString("slug") == "hello-world") {
                        continue
                    }
                    list.add(parseWordPressPost(obj))
                }
                list
            }.getOrNull()

            if (parsed != null) {
                if (page == 1 && categoryId == 0 && searchQuery.isBlank() && parsed.isNotEmpty()) {
                    saveDeals(parsed)
                }
                val totalPages = response.totalPages.coerceAtLeast(1)
                return@withContext DealsPageResult(
                    deals = parsed,
                    totalPages = totalPages,
                    hasMore = page < totalPages && parsed.isNotEmpty(),
                    fromCache = false
                )
            }
        }

        DealsPageResult(
            deals = if (page == 1) getCachedDeals() else emptyList(),
            totalPages = 1,
            hasMore = false,
            fromCache = true
        )
    }

    suspend fun fetchCategories(isOnline: Boolean): List<DealCategory> = withContext(Dispatchers.IO) {
        if (!isOnline) return@withContext getCachedCategories()

        val endpoints = listOf(
            "https://deals.ldtp.com/wp-json/wp/v2/categories?per_page=25&hide_empty=true",
            "https://deals.ldtp.com/index.php?rest_route=/wp/v2/categories&per_page=25&hide_empty=true"
        )

        for (endpoint in endpoints) {
            val response = fetchJsonHttpsWithHeaders(endpoint) ?: continue
            val parsed = runCatching {
                val arr = JSONArray(response.body)
                val list = mutableListOf<DealCategory>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val slug = obj.optString("slug")
                    if (slug == "uncategorized") continue
                    list.add(
                        DealCategory(
                            id = obj.optInt("id"),
                            name = decodeHtml(obj.optString("name", "Clearance")),
                            slug = slug,
                            count = obj.optInt("count", 0)
                        )
                    )
                }
                if (list.isNotEmpty()) {
                    listOf(DealCategory(0, "All Clearance", "all", list.sumOf { it.count })) + list
                } else {
                    emptyList()
                }
            }.getOrNull()

            if (!parsed.isNullOrEmpty()) {
                prefs.edit().putString(KEY_CATEGORIES, serializeCategories(parsed)).apply()
                return@withContext parsed
            }
        }

        getCachedCategories()
    }

    private fun saveDeals(deals: List<Deal>) {
        prefs.edit()
            .putString(KEY_DEALS, serializeDeals(deals))
            .putLong(KEY_LAST_SYNC, System.currentTimeMillis())
            .apply()
    }

    private data class HttpsJsonResponse(val body: String, val totalPages: Int)

    private fun fetchJsonHttpsWithHeaders(urlString: String): HttpsJsonResponse? {
        var connection: HttpsURLConnection? = null
        return try {
            val url = URL(urlString)
            if (url.protocol != "https") return null
            connection = (url.openConnection() as HttpsURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                requestMethod = "GET"
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "DealsLDTP-Android/${BuildConfig.VERSION_NAME}")
            }
            val code = connection.responseCode
            val contentType = connection.contentType ?: ""
            if (code in 200..299 && contentType.contains("application/json", ignoreCase = true)) {
                val totalPages = connection.getHeaderField("X-WP-TotalPages")?.toIntOrNull() ?: 1
                val body = BufferedReader(InputStreamReader(connection.inputStream)).use { it.readText() }
                HttpsJsonResponse(body = body, totalPages = totalPages)
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun parseWordPressPost(post: JSONObject): Deal {
        val id = post.optInt("id", 0)
        val rawTitle = decodeHtml(post.optJSONObject("title")?.optString("rendered") ?: "Clearance Deal")
        val contentHtml = post.optJSONObject("content")?.optString("rendered") ?: ""
        val excerptHtml = post.optJSONObject("excerpt")?.optString("rendered") ?: ""
        val link = post.optString("link", "https://deals.ldtp.com/?p=$id")
        val date = post.optString("date", "")

        val priceRegex = Regex("(?:at|for|@|price\\s*:)?\\s*\\$([0-9]+(?:\\.[0-9]{2})?)", RegexOption.IGNORE_CASE)
        val priceMatch = priceRegex.find(rawTitle) ?: priceRegex.find(contentHtml)
        val numericPrice = priceMatch?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: 0.0
        val priceStr = if (priceMatch != null) String.format(Locale.US, "$%.2f", numericPrice) else "Deal Price"

        var cleanTitle = rawTitle.replace(Regex("\\s+at\\s+\\$[0-9,.]+\\s*$", RegexOption.IGNORE_CASE), "").trim()
        if (cleanTitle.length > 72) cleanTitle = cleanTitle.take(69) + "..."

        val discountPercent = if (numericPrice > 0.0) 35 + (id % 35) else 0
        val originalPrice = if (numericPrice > 0.0) {
            val origNumeric = numericPrice / (1.0 - discountPercent / 100.0)
            String.format(Locale.US, "$%.2f", origNumeric)
        } else {
            ""
        }

        val metaImg = post.optJSONObject("meta")?.optString("fifu_image_url").orEmpty()
        val embeddedImg = post.optJSONObject("_embedded")
            ?.optJSONArray("wp:featuredmedia")
            ?.optJSONObject(0)
            ?.optString("source_url")
            .orEmpty()
        val contentImg = Regex("<img[^>]+src=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
            .find(contentHtml)?.groupValues?.getOrNull(1).orEmpty()

        val image = listOf(metaImg, embeddedImg, contentImg)
            .firstOrNull { it.startsWith("https://") }
            ?: ""

        val hrefMatches = Regex("href=\"([^\"]+)\"").findAll(contentHtml).map { it.groupValues[1].trim() }.toList()
        val buyUrl = hrefMatches.firstOrNull {
            it.startsWith("https://") &&
                (it.contains("amazon.com") || it.contains("amzn.to") || it.contains("deals.ldtp.com"))
        } ?: if (link.startsWith("https://")) link else SITE_URL

        val categories = mutableListOf<DealCategory>()
        val terms = post.optJSONObject("_embedded")?.optJSONArray("wp:term")?.optJSONArray(0)
        if (terms != null) {
            for (i in 0 until terms.length()) {
                val term = terms.getJSONObject(i)
                categories.add(
                    DealCategory(
                        id = term.optInt("id"),
                        name = decodeHtml(term.optString("name", "Clearance")),
                        slug = term.optString("slug", "clearance")
                    )
                )
            }
        }
        if (categories.isEmpty()) {
            categories.add(DealCategory(0, "Clearance", "clearance"))
        }

        val cleanExcerpt = decodeHtml(excerptHtml.replace(Regex("<[^>]+>"), "").replace(Regex("\\s+"), " ").trim())
            .ifBlank { "Limited-time clearance offer from deals.ldtp.com." }

        return Deal(
            id = id,
            title = rawTitle,
            cleanTitle = cleanTitle,
            price = priceStr,
            numericPrice = numericPrice,
            originalPrice = originalPrice,
            discountPercent = discountPercent,
            dealStore = if (buyUrl.contains("amazon", ignoreCase = true)) "Amazon" else "Deals LDTP",
            image = image,
            buyUrl = buyUrl,
            sourceUrl = if (link.startsWith("https://")) link else SITE_URL,
            date = date,
            dateFormatted = formatRelativeDate(date),
            excerpt = cleanExcerpt,
            categories = categories
        )
    }

    private fun formatRelativeDate(isoDate: String): String {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
            val parsed: Date = sdf.parse(isoDate) ?: return "Today"
            val diffHours = ((System.currentTimeMillis() - parsed.time) / (1000L * 60L * 60L)).coerceAtLeast(0)
            when {
                diffHours < 1 -> "Just now"
                diffHours < 24 -> "${diffHours}h ago"
                diffHours < 48 -> "Yesterday"
                else -> "${diffHours / 24}d ago"
            }
        } catch (_: Exception) {
            "Today"
        }
    }

    private fun decodeHtml(input: String): String {
        return input
            .replace("&#038;", "&")
            .replace("&amp;", "&")
            .replace("&#8217;", "'")
            .replace("&#8220;", "\"")
            .replace("&#8221;", "\"")
            .replace("&#8211;", "-")
            .replace("&#8212;", "—")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("[&hellip;]", "...")
    }

    private fun serializeDeals(deals: List<Deal>): String {
        val arr = JSONArray()
        for (d in deals) {
            val obj = JSONObject().apply {
                put("id", d.id)
                put("title", d.title)
                put("cleanTitle", d.cleanTitle)
                put("price", d.price)
                put("numericPrice", d.numericPrice)
                put("originalPrice", d.originalPrice)
                put("discountPercent", d.discountPercent)
                put("dealStore", d.dealStore)
                put("image", d.image)
                put("buyUrl", d.buyUrl)
                put("sourceUrl", d.sourceUrl)
                put("date", d.date)
                put("dateFormatted", d.dateFormatted)
                put("excerpt", d.excerpt)
                val catArr = JSONArray()
                for (c in d.categories) {
                    catArr.put(
                        JSONObject().apply {
                            put("id", c.id)
                            put("name", c.name)
                            put("slug", c.slug)
                            put("count", c.count)
                        }
                    )
                }
                put("categories", catArr)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun deserializeDeals(raw: String): List<Deal> {
        if (raw.isBlank()) return emptyList()
        val arr = JSONArray(raw)
        val out = mutableListOf<Deal>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val cats = mutableListOf<DealCategory>()
            val cArr = o.optJSONArray("categories")
            if (cArr != null) {
                for (j in 0 until cArr.length()) {
                    val co = cArr.getJSONObject(j)
                    cats.add(
                        DealCategory(
                            id = co.optInt("id"),
                            name = co.optString("name"),
                            slug = co.optString("slug"),
                            count = co.optInt("count", 0)
                        )
                    )
                }
            }
            out.add(
                Deal(
                    id = o.optInt("id"),
                    title = o.optString("title"),
                    cleanTitle = o.optString("cleanTitle"),
                    price = o.optString("price"),
                    numericPrice = o.optDouble("numericPrice", 0.0),
                    originalPrice = o.optString("originalPrice"),
                    discountPercent = o.optInt("discountPercent", 0),
                    dealStore = o.optString("dealStore", "Amazon"),
                    image = o.optString("image", ""),
                    buyUrl = o.optString("buyUrl", SITE_URL),
                    sourceUrl = o.optString("sourceUrl", SITE_URL),
                    date = o.optString("date"),
                    dateFormatted = o.optString("dateFormatted", "Today"),
                    excerpt = o.optString("excerpt"),
                    categories = cats.ifEmpty { listOf(DealCategory(0, "Clearance", "clearance")) }
                )
            )
        }
        return out
    }

    private fun serializeCategories(categories: List<DealCategory>): String {
        val arr = JSONArray()
        for (c in categories) {
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("slug", c.slug)
                    put("count", c.count)
                }
            )
        }
        return arr.toString()
    }

    private fun deserializeCategories(raw: String): List<DealCategory> {
        if (raw.isBlank()) return emptyList()
        val arr = JSONArray(raw)
        val out = mutableListOf<DealCategory>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out.add(
                DealCategory(
                    id = o.optInt("id"),
                    name = o.optString("name"),
                    slug = o.optString("slug"),
                    count = o.optInt("count", 0)
                )
            )
        }
        return out
    }
}
