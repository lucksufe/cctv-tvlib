package com.cctv.tvplayer.util

import android.content.Context
import android.content.SharedPreferences
import com.cctv.tvplayer.model.Show
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

object FavoritesManager {

    private const val PREF_NAME = "favorites"
    private const val KEY_LIST = "favorites_list"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    fun toggleFavorite(context: Context, show: Show): Boolean {
        return if (isFavorite(context, show.vsetid)) {
            removeFavorite(context, show.vsetid)
            false
        } else {
            addFavorite(context, show)
            true
        }
    }

    fun addFavorite(context: Context, show: Show) {
        val prefs = getPrefs(context)
        val gson = Gson()
        val type = object : TypeToken<MutableList<FavoriteItem>>() {}.type
        val list: MutableList<FavoriteItem> = try {
            val raw = prefs.getString(KEY_LIST, "[]") ?: "[]"
            gson.fromJson(raw, type)
        } catch (e: Exception) {
            mutableListOf()
        }

        if (list.any { it.show.vsetid == show.vsetid }) return

        list.add(0, FavoriteItem(show, System.currentTimeMillis()))
        prefs.edit().putString(KEY_LIST, gson.toJson(list)).apply()
    }

    fun removeFavorite(context: Context, vsetid: String) {
        val prefs = getPrefs(context)
        val gson = Gson()
        val type = object : TypeToken<MutableList<FavoriteItem>>() {}.type
        val list: MutableList<FavoriteItem> = try {
            val raw = prefs.getString(KEY_LIST, "[]") ?: "[]"
            gson.fromJson(raw, type)
        } catch (e: Exception) {
            return
        }

        list.removeAll { it.show.vsetid == vsetid }
        prefs.edit().putString(KEY_LIST, gson.toJson(list)).apply()
    }

    fun isFavorite(context: Context, vsetid: String): Boolean {
        val prefs = getPrefs(context)
        val gson = Gson()
        val type = object : TypeToken<List<FavoriteItem>>() {}.type
        val list: List<FavoriteItem> = try {
            val raw = prefs.getString(KEY_LIST, "[]") ?: "[]"
            gson.fromJson(raw, type)
        } catch (e: Exception) {
            emptyList()
        }
        return list.any { it.show.vsetid == vsetid }
    }

    fun getFavorites(context: Context): List<FavoriteItem> {
        val prefs = getPrefs(context)
        val gson = Gson()
        val type = object : TypeToken<List<FavoriteItem>>() {}.type
        return try {
            val raw = prefs.getString(KEY_LIST, "[]") ?: "[]"
            gson.fromJson(raw, type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    data class FavoriteItem(
        val show: Show,
        val timestamp: Long
    )
}
