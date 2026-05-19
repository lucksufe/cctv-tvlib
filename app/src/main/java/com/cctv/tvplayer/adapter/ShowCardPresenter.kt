package com.cctv.tvplayer.adapter

import android.view.Gravity
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.leanback.widget.ImageCardView
import androidx.leanback.widget.Presenter
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.cctv.tvplayer.MainActivity
import com.cctv.tvplayer.R
import com.cctv.tvplayer.model.Show
import com.cctv.tvplayer.util.FavoritesManager

class ShowCardPresenter : Presenter() {

    companion object {
        private const val CARD_WIDTH = 200
        private const val CARD_HEIGHT = 300
        var onShowLongClick: ((Show) -> Unit)? = null
    }

    override fun onCreateViewHolder(parent: ViewGroup): ViewHolder {
        val cardView = ImageCardView(parent.context).apply {
            isFocusable = true
            isFocusableInTouchMode = true
            setMainImageDimensions(CARD_WIDTH, CARD_HEIGHT)
            setBackgroundColor(parent.context.getColor(R.color.card_background))
            setInfoVisibility(ImageCardView.CARD_REGION_VISIBLE_ALWAYS)
        }
        return ViewHolder(cardView)
    }

    override fun onBindViewHolder(viewHolder: ViewHolder, item: Any) {
        val cardView = viewHolder.view as ImageCardView
        cardView.setBackgroundColor(cardView.context.getColor(R.color.card_background))

        when (item) {
            is Show -> {
                val isFav = FavoritesManager.isFavorite(cardView.context, item.vsetid)
                cardView.titleText = if (isFav) "★ ${item.title.replace(Regex("[《》]"), "")}"
                    else item.title.replace(Regex("[《》]"), "")
                cardView.contentText = "${item.year}年 · ${item.fc}"

                Glide.with(cardView.context)
                    .load(item.image)
                    .centerCrop()
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .placeholder(R.drawable.card_image_placeholder)
                    .into(cardView.mainImageView)

                cardView.setOnLongClickListener {
                    onShowLongClick?.invoke(item)
                    true
                }
            }
            is MainActivity.FilterEntry -> {
                cardView.titleText = "筛选浏览"
                cardView.contentText = ""
                centerCardText(cardView)
                cardView.mainImageView.setImageDrawable(
                    ContextCompat.getDrawable(cardView.context, R.drawable.ic_filter)
                )
            }
            is MainActivity.FavoritesEntry -> {
                cardView.titleText = "我的收藏"
                cardView.contentText = ""
                centerCardText(cardView)
                cardView.mainImageView.setImageDrawable(
                    ContextCompat.getDrawable(cardView.context, R.drawable.ic_star)
                )
            }
            is MainActivity.RefreshEntry -> {
                cardView.titleText = ""
                cardView.contentText = "随机刷新"
                centerCardText(cardView)
                cardView.mainImageView.setImageDrawable(
                    ContextCompat.getDrawable(cardView.context, R.drawable.ic_refresh)
                )
            }
            is MainActivity.MoreEntry -> {
                cardView.titleText = "更多 >"
                cardView.contentText = "共 ${item.totalCount} 部"
                cardView.mainImage = null
            }
        }
    }

    private fun centerCardText(cardView: ImageCardView) {
        centerTextViews(cardView)
    }

    private fun centerTextViews(view: android.view.View) {
        if (view is TextView) {
            view.gravity = Gravity.CENTER_HORIZONTAL
        } else if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                centerTextViews(view.getChildAt(i))
            }
        }
    }

    override fun onUnbindViewHolder(viewHolder: ViewHolder) {
        val cardView = viewHolder.view as ImageCardView
        cardView.mainImage = null
    }
}
