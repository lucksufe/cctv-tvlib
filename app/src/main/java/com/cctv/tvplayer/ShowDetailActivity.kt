package com.cctv.tvplayer

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.FragmentActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.request.target.Target
import com.cctv.tvplayer.model.Show
import com.cctv.tvplayer.util.FavoritesManager
import com.cctv.tvplayer.util.HistoryManager
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class ShowDetailActivity : FragmentActivity() {

    companion object {
        const val EXTRA_SHOW = "extra_show"
        const val EXTRA_LAST_EPISODE = "extra_last_episode"
    }

    private lateinit var show: Show
    private lateinit var favoriteBtn: ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)

        show = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra(EXTRA_SHOW, Show::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getSerializableExtra(EXTRA_SHOW) as? Show
        } ?: run {
            finish()
            return
        }

        setupShowInfo(show)
        setupFavoriteButton(show)
        setupEpisodeList(show)
    }

    private fun setupShowInfo(show: Show) {
        findViewById<ImageView>(R.id.detail_image)?.let { imageView ->
            Glide.with(this)
                .load(show.image)
                .dontTransform()
                .override(Target.SIZE_ORIGINAL)
                .diskCacheStrategy(DiskCacheStrategy.NONE)
                .placeholder(R.drawable.card_image_placeholder)
                .into(imageView)
        }

        findViewById<TextView>(R.id.detail_title)?.text = show.title.replace(Regex("[《》]"), "")

        val meta = buildString {
            append(show.year).append("年")
            if (show.channel.isNotBlank()) append(" · ").append(show.channel)
            if (show.count.isNotBlank()) append(" · 共").append(show.count).append("集")
        }
        findViewById<TextView>(R.id.detail_meta)?.text = meta

        // Rating display
        val ratingView = findViewById<TextView>(R.id.detail_rating)
        val rating = show.rating.toDoubleOrNull()
        if (rating != null) {
            ratingView.text = "评分: ${show.rating}"
            ratingView.visibility = View.VISIBLE
        } else {
            ratingView.visibility = View.GONE
        }

        findViewById<TextView>(R.id.detail_actors)?.text =
            if (show.actors.isNotBlank()) "主演：${show.actors}" else ""

        findViewById<TextView>(R.id.detail_brief)?.text =
            if (show.brief.isNotBlank()) show.brief else ""
    }

    private fun setupFavoriteButton(show: Show) {
        favoriteBtn = findViewById(R.id.detail_favorite)
        updateFavoriteIcon()

        favoriteBtn.setOnFocusChangeListener { v, hasFocus ->
            v.setBackgroundColor(
                if (hasFocus) getColor(R.color.episode_focused) else 0x00000000
            )
        }

        favoriteBtn.setOnClickListener {
            val added = FavoritesManager.toggleFavorite(this, show)
            updateFavoriteIcon()
            Toast.makeText(
                this,
                if (added) "已收藏" else "已取消收藏",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun updateFavoriteIcon() {
        val isFav = FavoritesManager.isFavorite(this, show.vsetid)
        favoriteBtn.setImageResource(
            if (isFav) R.drawable.ic_star_filled else R.drawable.ic_star_outline
        )
    }

    private fun setupEpisodeList(show: Show) {
        val episodeCount = show.count.toIntOrNull() ?: 1
        val lastEpisode = intent.getIntExtra(EXTRA_LAST_EPISODE, -1)

        val recyclerView = findViewById<RecyclerView>(R.id.episode_list)
        val layoutManager = GridLayoutManager(this, 4)
        recyclerView.layoutManager = layoutManager
        recyclerView.adapter = EpisodeAdapter(episodeCount, lastEpisode) { episodeNumber ->
            HistoryManager.addHistory(this, show, episodeNumber)
            openPlayback(show, episodeNumber)
        }

        // Scroll to last watched episode or focus first episode
        recyclerView.post {
            if (lastEpisode in 1..episodeCount) {
                val targetPos = lastEpisode - 1
                layoutManager.scrollToPositionWithOffset(targetPos, 0)
                recyclerView.findViewHolderForAdapterPosition(targetPos)?.itemView?.requestFocus()
            } else {
                recyclerView.findViewHolderForAdapterPosition(0)?.itemView?.requestFocus()
            }
        }
    }

    private fun openPlayback(show: Show, episodeNumber: Int) {
        if (show.fc == "电视剧") {
            // 电视剧：直接使用video.url
            startPlayback(show.title, episodeNumber, show.vsetid, show.video?.url ?: show.url)
        } else {
            // 动画片、纪录片：抓取show.url页面HTML，解析剧集列表获取播放地址
            fetchEpisodeUrl(show, episodeNumber)
        }
    }

    private fun fetchEpisodeUrl(show: Show, episodeNumber: Int) {
        val uiHandler = Handler(Looper.getMainLooper())
        thread {
            try {
                val conn = URL(show.url).openConnection() as HttpURLConnection
                conn.connectTimeout = 15000
                conn.readTimeout = 15000
                conn.setRequestProperty("User-Agent",
                    "Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 Chrome/120.0.0.0 Safari/537.36")
                val html = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()

                // 从HTML中解析剧集链接
                val episodeLinks = parseEpisodeLinks(html)
                val episodeUrl = if (episodeNumber in 1..episodeLinks.size) {
                    episodeLinks[episodeNumber - 1]
                } else if (episodeLinks.isNotEmpty()) {
                    episodeLinks[0]
                } else ""

                uiHandler.post {
                    if (episodeUrl.isNotBlank()) {
                        startPlayback(show.title, episodeNumber, show.vsetid, episodeUrl)
                    } else {
                        Toast.makeText(this, "未找到第${episodeNumber}集的播放地址", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                uiHandler.post {
                    Toast.makeText(this, "获取剧集信息失败: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun parseEpisodeLinks(html: String): List<String> {
        val links = mutableListOf<String>()
        // 剧集URL在JS变量 jsonData/jsonData1/jsonData2 中，格式: 'url':'...'
        val regex = Regex("""'url'\s*:\s*'(https?://tv\.cctv\.(?:com|cn)/\d{4}/\d{2}/\d{2}/\w+\.shtml)'""")
        regex.findAll(html).forEach { match ->
            links.add(match.groupValues[1])
        }
        return links
    }

    private fun startPlayback(title: String, episodeNumber: Int, vsetid: String, url: String) {
        val intent = Intent(this, PlaybackActivity::class.java).apply {
            putExtra(PlaybackActivity.EXTRA_SHOW_TITLE, title)
            putExtra(PlaybackActivity.EXTRA_EPISODE_NUMBER, episodeNumber)
            putExtra(PlaybackActivity.EXTRA_VSETID, vsetid)
            putExtra(PlaybackActivity.EXTRA_BASE_URL, url)
        }
        startActivity(intent)
    }

    private class EpisodeAdapter(
        private val count: Int,
        private val highlightEpisode: Int,
        private val onClick: (Int) -> Unit
    ) : RecyclerView.Adapter<EpisodeAdapter.EpisodeViewHolder>() {

        inner class EpisodeViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val textView: TextView = view.findViewById(R.id.episode_number)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EpisodeViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_episode, parent, false)
            return EpisodeViewHolder(view)
        }

        override fun onBindViewHolder(holder: EpisodeViewHolder, position: Int) {
            val episodeNumber = position + 1
            holder.textView.text = "$episodeNumber"

            holder.itemView.setOnClickListener { onClick(episodeNumber) }

            // Set background: highlighted for last-watched, default selector otherwise
            if (episodeNumber == highlightEpisode) {
                holder.itemView.setBackgroundResource(R.drawable.episode_highlight_bg)
            } else {
                holder.itemView.setBackgroundResource(R.drawable.episode_background)
            }

            holder.itemView.setOnFocusChangeListener { v, hasFocus ->
                if (hasFocus) {
                    v.setBackgroundResource(R.drawable.episode_focused_bg)
                } else if (episodeNumber == highlightEpisode) {
                    v.setBackgroundResource(R.drawable.episode_highlight_bg)
                } else {
                    v.setBackgroundResource(R.drawable.episode_background)
                }
            }
        }

        override fun getItemCount() = count
    }
}
