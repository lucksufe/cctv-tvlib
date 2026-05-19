package com.cctv.tvplayer.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.leanback.widget.Presenter
import com.cctv.tvplayer.R

class EpisodeItem(val number: Int, val title: String, val url: String)

class EpisodePresenter : Presenter() {

    override fun onCreateViewHolder(parent: ViewGroup): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_episode, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(viewHolder: ViewHolder, item: Any) {
        val episode = item as EpisodeItem
        val textView = viewHolder.view.findViewById<TextView>(R.id.episode_number)
        textView.text = "第 ${episode.number} 集"
    }

    override fun onUnbindViewHolder(viewHolder: ViewHolder) {
    }
}
