package com.cctv.tvplayer

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.FragmentActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.cctv.tvplayer.model.Show
import com.cctv.tvplayer.util.FavoritesManager
import com.cctv.tvplayer.util.ShowRepository

class CategoryActivity : FragmentActivity() {

    companion object {
        const val EXTRA_CATEGORY = "extra_category"
        const val EXTRA_FAVORITES = "extra_favorites"
    }

    private var isFavoritesMode = false

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: CategoryAdapter
    private lateinit var resultCount: TextView

    private var selectedCategory = ""
    private var selectedYear: String? = null
    private var selectedGenre: String? = null
    private var selectedChannel: String? = null
    private var selectedPinyin: String? = null
    private var selectedSearchPinyin: String? = null
    private var selectedRating: String? = null
    private var selectedSort = ShowRepository.SortBy.YEAR_DESC

    // Track which button had focus before rebuild
    private var pendingFocusRowId: Int = 0
    private var pendingFocusTag: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_category)

        selectedCategory = intent.getStringExtra(EXTRA_CATEGORY) ?: ""
        isFavoritesMode = intent.getBooleanExtra(EXTRA_FAVORITES, false)
        resultCount = findViewById(R.id.result_count)
        recyclerView = findViewById(R.id.category_grid)
        recyclerView.layoutManager = GridLayoutManager(this, 6)

        adapter = CategoryAdapter { show ->
            val intent = Intent(this, ShowDetailActivity::class.java)
            intent.putExtra(ShowDetailActivity.EXTRA_SHOW, show)
            startActivity(intent)
        }
        recyclerView.adapter = adapter

        if (isFavoritesMode) {
            findViewById<TextView>(R.id.category_title).text = "我的收藏"
            // Hide filters and search in favorites mode
            findViewById<View>(R.id.search_input).visibility = View.GONE
            findViewById<LinearLayout>(R.id.filter_category_row).visibility = View.GONE
            findViewById<View>(R.id.filter_genre_row).parent.let { (it as? View)?.visibility = View.GONE }
            findViewById<View>(R.id.filter_pinyin_row).parent.let { (it as? View)?.visibility = View.GONE }
            findViewById<View>(R.id.filter_rating_row).parent.let { (it as? View)?.visibility = View.GONE }
            findViewById<View>(R.id.filter_year_sort_container).visibility = View.GONE
            loadData()
        } else {
            val searchInput = findViewById<EditText>(R.id.search_input)
            searchInput.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    val text = s?.toString()?.trim() ?: ""
                    selectedSearchPinyin = text.ifBlank { null }
                    loadData()
                }
            })

            findViewById<TextView>(R.id.category_title).text =
                if (selectedCategory.isBlank()) "全部" else selectedCategory

            setupFilters()
            loadData()
        }
    }

    override fun onResume() {
        super.onResume()
        if (isFavoritesMode) loadData()
    }

    private fun setupFilters() {
        // Category buttons
        val categoryRow = findViewById<LinearLayout>(R.id.filter_category_row)
        val categories = listOf("全部") + ShowRepository.getCategories()
        setupFilterButtons(categoryRow, categories, selectedCategory.ifBlank { "全部" }, "分类") { value ->
            selectedCategory = if (value == "全部") "" else value
            selectedYear = null
            selectedGenre = null
            selectedChannel = null
            selectedPinyin = null
            selectedSearchPinyin = null
            selectedRating = null
            findViewById<TextView>(R.id.category_title).text = value
            findViewById<EditText>(R.id.search_input).text.clear()
            refreshAll()
        }

        // Genre buttons
        val genreRow = findViewById<LinearLayout>(R.id.filter_genre_row)
        val genres = listOf("全部") + ShowRepository.getGenres(selectedCategory)
        if (selectedGenre != null && selectedGenre !in genres) selectedGenre = null
        setupFilterButtons(genreRow, genres, selectedGenre ?: "全部", "类型") { value ->
            selectedGenre = if (value == "全部") null else value
            refreshAll()
        }

        // Pinyin initial buttons
        val pinyinRow = findViewById<LinearLayout>(R.id.filter_pinyin_row)
        val letters = listOf("全部") + ('A'..'Z').map { it.toString() }
        setupFilterButtons(pinyinRow, letters, selectedPinyin ?: "全部", "首字") { value ->
            selectedPinyin = if (value == "全部") null else value
            refreshAll()
        }

        // Rating buttons
        val ratingRow = findViewById<LinearLayout>(R.id.filter_rating_row)
        val ratings = listOf("全部") + ShowRepository.getRatings(selectedCategory)
        if (selectedRating != null && selectedRating !in ratings) selectedRating = null
        val ratingContainer = ratingRow.parent as? View
        if (ratings.size > 1) {
            ratingContainer?.visibility = View.VISIBLE
            setupFilterButtons(ratingRow, ratings, selectedRating ?: "全部", "评分") { value ->
                selectedRating = if (value == "全部") null else value
                refreshAll()
            }
        } else {
            ratingContainer?.visibility = View.GONE
            selectedRating = null
        }

        // Year buttons (show first 15 years + "全部")
        val yearRow = findViewById<LinearLayout>(R.id.filter_year_row)
        val years = listOf("全部") + ShowRepository.getYears(selectedCategory).take(15)
        if (selectedYear != null && selectedYear !in years) selectedYear = null
        setupFilterButtons(yearRow, years, selectedYear ?: "全部", "年份") { value ->
            selectedYear = if (value == "全部") null else value
            refreshAll()
        }

        // Sort buttons
        val sortRow = findViewById<LinearLayout>(R.id.sort_row)
        val sorts = ShowRepository.SortBy.entries
        setupFilterButtons(sortRow, sorts.map { it.label }, selectedSort.label, "排序") { value ->
            selectedSort = sorts.first { it.label == value }
            refreshAll()
        }
    }

    private fun refreshAll() {
        // Remember which button currently has focus and which row it's in
        val focused = currentFocus
        if (focused is TextView && focused.parent is LinearLayout) {
            pendingFocusRowId = (focused.parent as View).id
            pendingFocusTag = focused.text.toString()
        } else {
            pendingFocusTag = null
        }

        setupFilters()
        loadData()

        // Restore focus only in the same row
        if (pendingFocusTag != null) {
            restoreFocus(findViewById(pendingFocusRowId))
            pendingFocusTag = null
        }
    }

    private fun restoreFocus(row: View?) {
        if (row !is LinearLayout || pendingFocusTag == null) return
        for (i in 0 until row.childCount) {
            val child = row.getChildAt(i)
            if (child is TextView && child.text.toString() == pendingFocusTag) {
                child.requestFocus()
                return
            }
        }
    }

    private fun setupFilterButtons(
        container: LinearLayout,
        items: List<String>,
        selected: String,
        label: String = "",
        onSelect: (String) -> Unit
    ) {
        container.removeAllViews()
        if (label.isNotBlank()) {
            val labelView = TextView(this).apply {
                text = label
                textSize = 13f
                setPadding(8, 12, 16, 12)
                setTextColor(getColor(R.color.text_secondary))
                isFocusable = false
            }
            container.addView(labelView)
        }
        items.forEach { item ->
            val btn = TextView(this).apply {
                text = item
                textSize = 13f
                setPadding(24, 12, 24, 12)
                isFocusable = true
                isFocusableInTouchMode = true
                applyFilterStyle(this, item == selected, false)

                setOnFocusChangeListener { v, hasFocus ->
                    applyFilterStyle(v as TextView, item == selected, hasFocus)
                }
                setOnClickListener { onSelect(item) }
            }
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = 8 }
            container.addView(btn, lp)
        }
    }

    private fun applyFilterStyle(view: TextView, isSelected: Boolean, isFocused: Boolean) {
        when {
            isFocused -> {
                // Focus always has highest visual priority
                view.setTextColor(getColor(R.color.text_primary))
                view.setBackgroundColor(
                    if (isSelected) getColor(R.color.filter_focused)
                    else getColor(R.color.filter_focused)
                )
                view.elevation = 8f
            }
            isSelected -> {
                view.setTextColor(getColor(R.color.text_primary))
                view.setBackgroundColor(getColor(R.color.filter_selected))
                view.elevation = 0f
            }
            else -> {
                view.setTextColor(getColor(R.color.text_secondary))
                view.setBackgroundColor(getColor(R.color.filter_normal))
                view.elevation = 0f
            }
        }
    }

    private fun loadData() {
        val shows = if (isFavoritesMode) {
            FavoritesManager.getFavorites(this).map { it.show }
        } else {
            ShowRepository.getFiltered(
                selectedCategory, selectedYear, selectedGenre, selectedChannel,
                selectedPinyin, selectedSearchPinyin, selectedRating, selectedSort
            )
        }
        adapter.submitList(shows)
        resultCount.text = "共 ${shows.size} 部"
    }

    private class CategoryAdapter(
        private val onClick: (Show) -> Unit
    ) : RecyclerView.Adapter<CategoryAdapter.ShowViewHolder>() {

        private var items: List<Show> = emptyList()

        fun submitList(newItems: List<Show>) {
            items = newItems
            notifyDataSetChanged()
        }

        inner class ShowViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val image: ImageView = view.findViewById(R.id.card_image)
            val title: TextView = view.findViewById(R.id.card_title)
            val subtitle: TextView = view.findViewById(R.id.card_subtitle)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ShowViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.card_show_grid, parent, false)
            return ShowViewHolder(view)
        }

        override fun onBindViewHolder(holder: ShowViewHolder, position: Int) {
            val show = items[position]
            holder.title.text = show.title.replace(Regex("[《》]"), "")
            holder.subtitle.text = "${show.year}年 · ${show.fc}"

            Glide.with(holder.image.context)
                .load(show.image)
                .centerCrop()
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .placeholder(R.drawable.card_image_placeholder)
                .into(holder.image)

            holder.itemView.setOnClickListener { onClick(show) }
            holder.itemView.setOnFocusChangeListener { v, hasFocus ->
                v.setBackgroundColor(
                    if (hasFocus) v.context.getColor(R.color.card_focused)
                    else v.context.getColor(R.color.card_background)
                )
            }
        }

        override fun getItemCount() = items.size
    }
}
