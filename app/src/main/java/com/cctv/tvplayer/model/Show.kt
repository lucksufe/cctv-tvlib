package com.cctv.tvplayer.model

import java.io.Serializable

data class Show(
    val title: String = "",
    val brief: String = "",
    val image: String = "",
    val year: String = "",
    val vsetid: String = "",
    val channel: String = "",
    val count: String = "1",
    val video: Episode? = null,
    val fc: String = "其他",
    val sc: String = "",
    val actors: String = "",
    val url: String = "",
    val rating: String = "",
    val titleInitials: String = "",
    val fullInitials: String = "",
    val fullPinyin: String = ""
) : Serializable

data class Episode(
    val id: String = "",
    val title: String = "",
    val url: String = "",
    val image: String = ""
) : Serializable
