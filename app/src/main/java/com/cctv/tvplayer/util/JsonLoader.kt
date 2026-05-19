package com.cctv.tvplayer.util

import android.content.Context
import com.cctv.tvplayer.model.Show
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.IOException

object JsonLoader {

    fun loadShows(context: Context, fileName: String = "data.json"): List<Show> {
        return try {
            val json = context.assets.open(fileName).bufferedReader().use { it.readText() }
            val type = object : TypeToken<List<Show>>() {}.type
            Gson().fromJson(json, type)
        } catch (e: IOException) {
            e.printStackTrace()
            emptyList()
        }
    }

    fun groupByCategory(shows: List<Show>): Map<String, List<Show>> {
        return shows.groupBy { it.fc.ifBlank { "其他" } }
    }
}
