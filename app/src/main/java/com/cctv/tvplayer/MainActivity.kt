package com.cctv.tvplayer

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.leanback.app.BrowseSupportFragment
import androidx.leanback.widget.ArrayObjectAdapter
import androidx.leanback.widget.HeaderItem
import androidx.leanback.widget.ListRow
import androidx.leanback.widget.ListRowPresenter
import androidx.leanback.widget.OnItemViewClickedListener
import androidx.fragment.app.FragmentActivity
import com.cctv.tvplayer.adapter.ShowCardPresenter
import com.cctv.tvplayer.model.Show
import com.cctv.tvplayer.util.FavoritesManager
import com.cctv.tvplayer.util.HistoryManager
import com.cctv.tvplayer.util.ShowRepository

class MainActivity : FragmentActivity() {

    companion object {
        private const val PAGE_SIZE = 6
        private const val HEADER_ID_FILTER = -100L
        private const val HEADER_ID_HISTORY = -1L
    }

    private var browseFragment: BrowseSupportFragment? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        ShowRepository.init(this)

        if (savedInstanceState == null) {
            browseFragment = BrowseSupportFragment()
            supportFragmentManager.beginTransaction()
                .replace(R.id.main_container, browseFragment!!)
                .commit()
        }
    }

    override fun onResume() {
        super.onResume()
        browseFragment?.let { setupBrowseFragment(it) }
    }

    private fun setupBrowseFragment(fragment: BrowseSupportFragment) {
        fragment.title = getString(R.string.browse_title)
        fragment.headersState = BrowseSupportFragment.HEADERS_ENABLED
        fragment.isHeadersTransitionOnBackEnabled = true

        val rowsAdapter = ArrayObjectAdapter(ListRowPresenter())

        // Filter + Favorites entry row
        val entryAdapter = ArrayObjectAdapter(ShowCardPresenter())
        entryAdapter.add(FilterEntry)
        entryAdapter.add(FavoritesEntry)
        rowsAdapter.add(ListRow(HeaderItem(HEADER_ID_FILTER, "筛选"), entryAdapter))

        // History row
        val history = HistoryManager.getHistory(this)
        if (history.isNotEmpty()) {
            val historyAdapter = ArrayObjectAdapter(ShowCardPresenter())
            history.forEach { historyAdapter.add(it.show) }
            rowsAdapter.add(ListRow(HeaderItem(HEADER_ID_HISTORY, "最近播放 (${history.size})"), historyAdapter))
        }

        // Category rows with random 6 + refresh + more
        val categories = ShowRepository.getCategories()
        categories.forEachIndexed { index, category ->
            val totalCount = ShowRepository.getCategoryCount(category)
            val randomShows = ShowRepository.getCategoryShows(category).shuffled().take(PAGE_SIZE)

            val cardAdapter = ArrayObjectAdapter(ShowCardPresenter())
            cardAdapter.add(RefreshEntry(category))
            randomShows.forEach { cardAdapter.add(it) }

            if (totalCount > PAGE_SIZE) {
                cardAdapter.add(MoreEntry(category, totalCount))
            }

            val header = HeaderItem(index.toLong(), "$category ($totalCount)")
            rowsAdapter.add(ListRow(header, cardAdapter))
        }

        fragment.adapter = rowsAdapter

        fragment.onItemViewClickedListener = OnItemViewClickedListener { _, item, _, _ ->
            when (item) {
                is FilterEntry -> {
                    startActivity(Intent(this, CategoryActivity::class.java).apply {
                        putExtra(CategoryActivity.EXTRA_CATEGORY, "")
                    })
                }
                is FavoritesEntry -> {
                    startActivity(Intent(this, CategoryActivity::class.java).apply {
                        putExtra(CategoryActivity.EXTRA_FAVORITES, true)
                    })
                }
                is RefreshEntry -> {
                    setupBrowseFragment(fragment)
                }
                is MoreEntry -> {
                    startActivity(Intent(this, CategoryActivity::class.java).apply {
                        putExtra(CategoryActivity.EXTRA_CATEGORY, item.category)
                    })
                }
                is Show -> {
                    val historyItem = history.find { it.show.vsetid == item.vsetid }
                    startActivity(Intent(this, ShowDetailActivity::class.java).apply {
                        putExtra(ShowDetailActivity.EXTRA_SHOW, item)
                        if (historyItem != null) {
                            putExtra(ShowDetailActivity.EXTRA_LAST_EPISODE, historyItem.episodeNumber)
                        }
                    })
                }
            }
        }

        // Long press on Show cards to toggle favorite
        ShowCardPresenter.onShowLongClick = { show ->
            val added = FavoritesManager.toggleFavorite(this, show)
            Toast.makeText(
                this,
                if (added) "已收藏：${show.title.replace(Regex("[《》]"), "")}"
                else "已取消收藏",
                Toast.LENGTH_SHORT
            ).show()
            setupBrowseFragment(fragment)
        }
    }

    object FilterEntry
    object FavoritesEntry
    data class RefreshEntry(val category: String)
    data class MoreEntry(val category: String, val totalCount: Int)
}
