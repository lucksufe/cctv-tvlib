package com.cctv.tvplayer.util

import android.content.Context
import com.cctv.tvplayer.model.Show
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File

object ShowRepository {

    private const val CACHE_FILE = "shows_cached.json"

    private var allShows: List<Show>? = null
    private var categorized: Map<String, List<Show>>? = null

    private val yearsCache = mutableMapOf<String, List<String>>()
    private val genresCache = mutableMapOf<String, List<String>>()
    private val channelsCache = mutableMapOf<String, List<String>>()
    private val ratingsCache = mutableMapOf<String, List<String>>()

    fun init(context: Context) {
        if (allShows != null) return

        val cacheFile = File(context.filesDir, CACHE_FILE)
        val assetJson = context.assets.open("data.json").bufferedReader().use { it.readText() }
        val rawShows = loadFromJson(assetJson)

        val shows = if (cacheFile.exists()) {
            val cached = loadFromJson(cacheFile.readText())
            if (cached.size == rawShows.size) {
                cached
            } else {
                // Data changed, rebuild cache
                val enriched = enrichShows(rawShows)
                cacheFile.writeText(Gson().toJson(enriched))
                enriched
            }
        } else {
            val enriched = enrichShows(rawShows)
            cacheFile.writeText(Gson().toJson(enriched))
            enriched
        }

        allShows = shows
        categorized = shows.groupBy { it.fc.ifBlank { "其他" } }
    }

    private fun enrichShows(shows: List<Show>): List<Show> {
        return shows.map { show ->
            if (show.fullPinyin.isNotEmpty()) show
            else show.copy(
                titleInitials = PinyinUtil.getFirstCharInitials(show.title).joinToString(""),
                fullInitials = PinyinUtil.getInitials(show.title),
                fullPinyin = PinyinUtil.getFullPinyin(show.title)
            )
        }
    }

    private fun loadFromJson(json: String): List<Show> {
        val type = object : TypeToken<List<Show>>() {}.type
        return Gson().fromJson(json, type) ?: emptyList()
    }

    fun getAllShows(): List<Show> = allShows ?: emptyList()

    fun getCategories(): List<String> {
        val order = listOf("电视剧", "纪录片", "动画片", "专题片", "其他")
        return categorized?.keys?.sortedWith(compareBy { key ->
            val i = order.indexOf(key)
            if (i == -1) order.size else i
        }) ?: emptyList()
    }

    fun getCategoryShows(category: String): List<Show> {
        return if (category.isBlank()) getAllShows()
        else categorized?.get(category) ?: emptyList()
    }

    fun getCategoryPage(category: String, page: Int, pageSize: Int = 20): List<Show> {
        val list = getCategoryShows(category)
        val start = page * pageSize
        return if (start >= list.size) emptyList()
        else list.subList(start, minOf(start + pageSize, list.size))
    }

    fun getCategoryCount(category: String): Int = getCategoryShows(category).size

    fun search(keyword: String): List<Show> {
        if (keyword.isBlank()) return emptyList()
        val kw = keyword.lowercase()
        return getAllShows().filter { show ->
            show.title.lowercase().contains(kw) ||
            show.actors.lowercase().contains(kw) ||
            show.sc.lowercase().contains(kw)
        }
    }

    fun getFiltered(
        category: String,
        year: String? = null,
        genre: String? = null,
        channel: String? = null,
        pinyin: String? = null,
        searchPinyin: String? = null,
        rating: String? = null,
        sortBy: SortBy = SortBy.YEAR_DESC
    ): List<Show> {
        var list = getCategoryShows(category)

        if (!year.isNullOrBlank()) {
            list = list.filter { it.year == year }
        }
        if (!genre.isNullOrBlank()) {
            list = list.filter { it.sc.contains(genre) }
        }
        if (!channel.isNullOrBlank()) {
            list = list.filter { it.channel.contains(channel) }
        }
        if (!rating.isNullOrBlank()) {
            val min = rating.toIntOrNull()
            if (min != null) {
                list = list.filter { show ->
                    val r = show.rating.toDoubleOrNull() ?: return@filter false
                    r.toInt() == min
                }
            }
        }
        if (!pinyin.isNullOrBlank()) {
            val letter = pinyin.lowercase()
            list = list.filter { letter in it.titleInitials }
        }
        if (!searchPinyin.isNullOrBlank()) {
            val query = searchPinyin.lowercase()
            list = list.filter { it.fullInitials.startsWith(query) }
        }

        return when (sortBy) {
            SortBy.YEAR_DESC -> list.sortedByDescending { it.year.toIntOrNull() ?: 0 }
            SortBy.YEAR_ASC -> list.sortedBy { it.year.toIntOrNull() ?: 0 }
            SortBy.TITLE -> list.sortedBy { it.fullPinyin }
        }
    }

    fun getYears(category: String): List<String> {
        return yearsCache.getOrPut(category) {
            getCategoryShows(category)
                .mapNotNull { it.year.takeIf { y -> y.isNotBlank() } }
                .distinct()
                .sortedDescending()
        }
    }

    fun getGenres(category: String): List<String> {
        return genresCache.getOrPut(category) {
            getCategoryShows(category)
                .flatMap { it.sc.split(",", "，").map { g -> g.trim() } }
                .filter { it.isNotBlank() }
                .distinct()
                .sorted()
        }
    }

    fun getChannels(category: String): List<String> {
        return channelsCache.getOrPut(category) {
            getCategoryShows(category)
                .mapNotNull { it.channel.takeIf { c -> c.isNotBlank() } }
                .distinct()
                .sorted()
        }
    }

    fun getRatings(category: String): List<String> {
        return ratingsCache.getOrPut(category) {
            getCategoryShows(category)
                .mapNotNull { show ->
                    val r = show.rating.toDoubleOrNull() ?: return@mapNotNull null
                    r.toInt().toString()
                }
                .distinct()
                .sortedDescending()
        }
    }

    enum class SortBy(val label: String) {
        YEAR_DESC("最新优先"),
        YEAR_ASC("最早优先"),
        TITLE("按标题")
    }
}
