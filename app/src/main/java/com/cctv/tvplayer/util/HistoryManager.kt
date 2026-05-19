package com.cctv.tvplayer.util

import android.content.Context
import android.content.SharedPreferences
import com.cctv.tvplayer.model.Show
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

object HistoryManager {

    private const val PREF_NAME = "play_history"
    private const val KEY_HISTORY = "history_list"
    private const val MAX_HISTORY = 20

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    fun addHistory(context: Context, show: Show, episodeNumber: Int) {
        val prefs = getPrefs(context)
        val gson = Gson()
        val type = object : TypeToken<MutableList<HistoryItem>>() {}.type
        val list: MutableList<HistoryItem> = try {
            val raw = prefs.getString(KEY_HISTORY, "[]") ?: "[]"
            gson.fromJson(raw, type)
        } catch (e: Exception) {
            mutableListOf()
        }

        // Remove existing entry of the same show
        list.removeAll { it.show.vsetid == show.vsetid }

        // Add to front
        list.add(0, HistoryItem(show, episodeNumber, System.currentTimeMillis()))

        // Trim to max
        while (list.size > MAX_HISTORY) {
            list.removeAt(list.size - 1)
        }

        prefs.edit().putString(KEY_HISTORY, gson.toJson(list)).apply()
    }

    fun getHistory(context: Context): List<HistoryItem> {
        val prefs = getPrefs(context)
        val gson = Gson()
        val type = object : TypeToken<List<HistoryItem>>() {}.type
        return try {
            val raw = prefs.getString(KEY_HISTORY, "[]") ?: "[]"
            gson.fromJson(raw, type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    data class HistoryItem(
        val show: Show,
        val episodeNumber: Int,
        val timestamp: Long
    )
}
