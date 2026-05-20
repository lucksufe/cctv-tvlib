# CCTV 片库 Android TV 项目 — 学习指南

> 基于本项目的实际代码，逐层拆解 Android TV 开发的核心概念。
> 每个知识点都会标注对应的源文件和行号，方便你边看文档边读代码。

---

## 目录

1. [项目结构总览](#1-项目结构总览)
2. [构建系统：Gradle 与依赖管理](#2-构建系统gradle-与依赖管理)
3. [Kotlin 语言基础（项目中用到的）](#3-kotlin-语言基础项目中用到的)
4. [Android 四大组件：本项目只用了 Activity](#4-android-四大组件本项目只用了-activity)
5. [AndroidManifest.xml：应用的身份证](#5-androidmanifestxml应用的身份证)
6. [布局系统：XML 与 View 树](#6-布局系统xml-与-view-树)
7. [Activity 生命周期](#7-activity-生命周期)
8. [Intent：Activity 之间的导航](#8-intentactivity-之间的导航)
9. [RecyclerView：高效列表](#9-recyclerview高效列表)
10. [Leanback 库：TV 专用 UI](#10-leanback-库tv-专用-ui)
11. [数据模型与序列化](#11-数据模型与序列化)
12. [SharedPreferences：轻量存储](#12-sharedpreferences轻量存储)
13. [JSON 解析：Gson](#13-json-解析gson)
14. [图片加载：Glide](#14-图片加载glide)
15. [WebView：嵌入网页播放器](#15-webview嵌入网页播放器)
16. [TV 遥控器事件处理：D-pad](#16-tv-遥控器事件处理d-pad)
17. [线程与异步：Handler / thread](#17-线程与异步handler--thread)
18. [资源系统：drawable / values / assets](#18-资源系统drawable--values--assets)
19. [架构分析与改进建议](#19-架构分析与改进建议)
20. [术语速查表](#20-术语速查表)

---

## 1. 项目结构总览

```
cctv-tvlib/
├── build.gradle.kts              ← 根构建文件（声明插件版本）
├── settings.gradle.kts           ← 项目设置（仓库源、模块列表）
├── gradle.properties             ← Gradle 配置参数
├── app/
│   ├── build.gradle.kts          ← 应用模块构建文件（依赖、SDK版本）
│   ├── proguard-rules.pro        ← 代码混淆规则
│   └── src/main/
│       ├── AndroidManifest.xml   ← 应用清单（注册Activity、权限）
│       ├── assets/
│       │   └── data.json         ← 内置数据（打包进APK）
│       ├── java/com/cctv/tvplayer/
│       │   ├── MainActivity.kt          ← 主界面
│       │   ├── CategoryActivity.kt      ← 筛选浏览页
│       │   ├── ShowDetailActivity.kt    ← 剧集详情页
│       │   ├── PlaybackActivity.kt      ← 播放器页
│       │   ├── model/
│       │   │   └── Show.kt              ← 数据模型定义
│       │   ├── adapter/
│       │   │   ├── ShowCardPresenter.kt ← 卡片展示器
│       │   │   └── EpisodePresenter.kt  ← 剧集展示器
│       │   └── util/
│       │       ├── ShowRepository.kt    ← 数据仓库（加载、缓存、筛选）
│       │       ├── FavoritesManager.kt  ← 收藏管理
│       │       ├── HistoryManager.kt    ← 历史记录管理
│       │       ├── JsonLoader.kt        ← JSON加载工具
│       │       └── PinyinHelper.kt      ← 拼音转换工具
│       └── res/
│           ├── layout/           ← 布局XML文件
│           ├── drawable/         ← 图形资源（图标、背景）
│           └── values/           ← 颜色、字符串、主题定义
```

**关键理解**：Android 项目有严格的目录约定，`src/main/java` 放 Kotlin/Java 代码，`res` 放资源文件，`assets` 放原始文件。编译器按约定自动找到它们。

---

## 2. 构建系统：Gradle 与依赖管理

### 2.1 三层构建文件

本项目有 3 个 `.gradle.kts` 文件（Kotlin DSL 语法）：

**根 `build.gradle.kts`**（第1-4行）— 声明全局插件版本：
```kotlin
plugins {
    id("com.android.application") version "8.2.0" apply false  // Android 构建插件
    id("org.jetbrains.kotlin.android") version "1.9.20" apply false  // Kotlin 支持
}
```

**`settings.gradle.kts`** — 配置去哪下载依赖：
```kotlin
repositories {
    maven { url = uri("https://mirrors.cloud.tencent.com/...") }  // 腾讯镜像（加速）
    google()      // Google 的 Maven 仓库（AndroidX 库）
    mavenCentral() // 中央仓库（第三方库）
}
```

**`app/build.gradle.kts`** — 应用的具体配置：
```kotlin
android {
    namespace = "com.cctv.tvplayer"   // 包名（应用唯一标识）
    compileSdk = 34                    // 编译时使用的 Android API 版本
    defaultConfig {
        minSdk = 21      // 最低支持 Android 5.0
        targetSdk = 34   // 目标适配 Android 14
    }
}
```

### 2.2 依赖声明

```kotlin
dependencies {
    implementation("androidx.leanback:leanback:1.0.0")  // TV UI 框架
    implementation("androidx.core:core-ktx:1.12.0")     // AndroidX 核心 + Kotlin 扩展
    implementation("com.google.code.gson:gson:2.10.1")  // JSON 解析
    implementation("com.github.bumptech.glide:glide:4.16.0")  // 图片加载
    implementation("com.belerweb:pinyin4j:2.5.1")       // 中文拼音转换
}
```

**`implementation` vs `api`**：`implementation` 表示这个依赖只在本模块内部使用，不会暴露给其他模块。

### 2.3 你需要知道的概念

| 概念 | 说明 |
|------|------|
| **SDK** | Software Development Kit，Android 开发工具包，每个版本对应一个 API Level |
| **compileSdk** | 编译时用哪个版本的 API，决定你能调用哪些新 API |
| **minSdk** | 最低兼容版本，低于此版本的设备无法安装 |
| **targetSdk** | 告诉系统你已适配到哪个版本，影响系统行为（权限模型等） |
| **Maven** | Java/Kotlin 的包管理仓库，类似 Python 的 PyPI |
| **Gradle** | 构建工具，类似 Python 的 pip + setuptools，但更强大 |

---

## 3. Kotlin 语言基础（项目中用到的）

### 3.1 data class — 数据类

`model/Show.kt:5-22`：
```kotlin
data class Show(
    val title: String = "",
    val brief: String = "",
    val image: String = "",
    val year: String = "",
    // ...
) : Serializable
```

`data class` 是 Kotlin 的语法糖，自动生成：
- `equals()` / `hashCode()` — 比较两个对象是否相等
- `toString()` — 打印可读的字符串
- `copy()` — 创建副本并修改部分字段
- 解构：`val (title, brief) = show`

**默认参数**：`= ""` 表示如果不传这个参数，默认值为空字符串。

### 3.2 object — 单例

`util/ShowRepository.kt:9`：
```kotlin
object ShowRepository {
    private var allShows: List<Show>? = null
    fun init(context: Context) { ... }
}
```

`object` 声明一个**单例** — 全局只有一个实例。类似 Python 中手动实现的单例模式。项目中的 `FavoritesManager`、`HistoryManager`、`JsonLoader`、`PinyinUtil` 都是单例。

### 3.3 companion object — 伴生对象

`ShowDetailActivity.kt:29-32`：
```kotlin
companion object {
    const val EXTRA_SHOW = "extra_show"
    const val EXTRA_LAST_EPISODE = "extra_last_episode"
}
```

`companion object` 里的成员类似 Java 的 `static` 成员，可以通过类名直接访问：`ShowDetailActivity.EXTRA_SHOW`。

### 3.4 lateinit — 延迟初始化

`ShowDetailActivity.kt:34`：
```kotlin
private lateinit var show: Show
```

`lateinit` 告诉编译器："这个变量我现在不赋值，但在使用前一定会赋值"。如果忘记赋值就使用，会抛 `UninitializedPropertyAccessException`。适用于 `onCreate()` 中初始化的变量。

### 3.5 可空类型与安全调用

```kotlin
private var browseFragment: BrowseSupportFragment? = null  // ? 表示可为 null

browseFragment?.let { setupBrowseFragment(it) }  // ?. 安全调用，null 时不执行
```

Kotlin 区分**可空** (`Type?`) 和**非空** (`Type`)。`?.` 是安全调用操作符，`?:` (Elvis) 提供默认值：
```kotlin
val url = show.video?.url ?: show.url  // video 为 null 则用 show.url
```

### 3.6 Lambda 表达式

`CategoryActivity.kt:64-68`：
```kotlin
adapter = CategoryAdapter { show ->
    val intent = Intent(this, ShowDetailActivity::class.java)
    intent.putExtra(ShowDetailActivity.EXTRA_SHOW, show)
    startActivity(intent)
}
```

Lambda 是匿名函数，`{ show -> ... }` 表示接收一个参数 `show`。当 Lambda 是最后一个参数时可以移到括号外面（尾随 Lambda）。

### 3.7 集合操作

项目中大量使用 Kotlin 集合操作符：

```kotlin
// filter: 过滤
list.filter { it.year == year }

// map: 转换
history.forEach { historyAdapter.add(it.show) }

// sortedBy / sortedByDescending: 排序
list.sortedByDescending { it.year.toIntOrNull() ?: 0 }

// groupBy: 分组
shows.groupBy { it.fc }

// flatMap: 展平嵌套列表
it.sc.split(",").map { g -> g.trim() }

// take: 取前 N 个
randomShows.take(PAGE_SIZE)

// shuffled: 随机打乱
ShowRepository.getCategoryShows(category).shuffled()

// any: 是否存在满足条件的元素
list.any { it.show.vsetid == vsetid }

// mapNotNull: 转换并过滤 null
list.mapNotNull { it.year.takeIf { y -> y.isNotBlank() } }

// getOrPut: 缓存模式
yearsCache.getOrPut(category) { ... }
```

### 3.8 when 表达式

`MainActivity.kt:89-118`：
```kotlin
when (item) {
    is FilterEntry -> { ... }
    is FavoritesEntry -> { ... }
    is Show -> { ... }
}
```

`when` 类似其他语言的 `switch`，但更强大：可以用 `is` 做类型检查，用 `in` 做范围匹配。

### 3.9 扩展函数（隐式使用）

```kotlin
// String.lowercase() 就是 Kotlin 对 Java String 的扩展
val kw = keyword.lowercase()
```

Kotlin 可以给已有类"添加"新方法，不需要继承。这是 Kotlin 的核心特性之一。

### 3.10 作用域函数 let / apply / run

```kotlin
// apply: 配置对象
val cardView = ImageCardView(parent.context).apply {
    isFocusable = true
    setMainImageDimensions(CARD_WIDTH, CARD_HEIGHT)
}

// let: 在非空时执行
browseFragment?.let { setupBrowseFragment(it) }

// run: 执行代码块并返回结果
?: run {
    finish()
    return
}
```

---

## 4. Android 四大组件：本项目只用了 Activity

Android 有四大组件，本项目只用了 **Activity**：

| 组件 | 用途 | 本项目 |
|------|------|--------|
| **Activity** | 一个"屏幕"，用户看到的界面 | 4 个 Activity |
| Service | 后台任务（无界面） | 未使用 |
| BroadcastReceiver | 监听系统广播 | 未使用 |
| ContentProvider | 跨应用共享数据 | 未使用 |

### 本项目的 4 个 Activity

```
MainActivity          → 主页（浏览分类、历史、收藏入口）
CategoryActivity      → 筛选浏览页（多维度筛选 + 搜索）
ShowDetailActivity    → 剧集详情页（海报、信息、选集）
PlaybackActivity      → 播放器页（WebView 加载 CCTV 网页）
```

用户导航流程：
```
MainActivity → CategoryActivity（筛选/收藏/更多）
MainActivity → ShowDetailActivity → PlaybackActivity
```

---

## 5. AndroidManifest.xml：应用的身份证

`AndroidManifest.xml` 是每个 Android 应用必须有的清单文件。

### 5.1 权限声明

```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
```

Android 是权限沙箱模型，访问网络等敏感操作必须声明权限。用户在安装时（或运行时）授权。

### 5.2 TV 特征声明

```xml
<uses-feature android:name="android.software.leanback" android:required="true" />
<uses-feature android:name="android.hardware.touchscreen" android:required="false" />
```

- `leanback required=true`：声明这是 TV 应用，在手机 Play 商店中不可见
- `touchscreen required=false`：允许安装在没有触摸屏的设备上（TV 没有触摸屏）

### 5.3 Activity 注册

```xml
<activity
    android:name=".MainActivity"
    android:exported="true">           ← 可以被外部启动
    <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LEANBACK_LAUNCHER" />  ← TV 启动器
        <category android:name="android.intent.category.LAUNCHER" />            ← 手机启动器
    </intent-filter>
</activity>
```

**`exported`**：`true` 表示其他应用可以启动这个 Activity；`false` 表示只有本应用内部可以启动。

**`intent-filter`**：声明这个 Activity 能响应哪些"意图"。`MAIN` + `LAUNCHER` 表示它是应用入口。

### 5.4 主题与配置

```xml
<activity
    android:name=".PlaybackActivity"
    android:theme="@style/Theme.CCTVPlayer.Playback"
    android:configChanges="orientation|screenSize|keyboardHidden"
    android:screenOrientation="landscape" />
```

- `configChanges`：屏幕旋转时不重建 Activity（由应用自行处理）
- `screenOrientation="landscape"`：强制横屏（TV 播放器适合横屏）

---

## 6. 布局系统：XML 与 View 树

### 6.1 View 树结构

Android 的 UI 是一棵**树**，每个节点是一个 `View` 或 `ViewGroup`：

```
FrameLayout (根)
└── LinearLayout (垂直)
    ├── LinearLayout (水平)
    │   ├── ImageView (海报)
    │   ├── LinearLayout (信息区)
    │   │   ├── TextView (标题)
    │   │   ├── TextView (元信息)
    │   │   └── TextView (简介)
    │   └── LinearLayout (右侧)
    │       ├── ImageView (收藏按钮)
    │       └── RecyclerView (剧集列表)
    └── ...
```

### 6.2 常用布局类型

| 布局 | 排列方式 | 项目中的使用 |
|------|----------|-------------|
| `FrameLayout` | 层叠（像 PS 图层） | `activity_main.xml` 作为容器 |
| `LinearLayout` | 水平或垂直线性排列 | 大部分布局的主力 |
| `RelativeLayout` | 相对定位 | 未使用 |
| `ConstraintLayout` | 约束定位（更灵活） | 声明了依赖但未直接使用 |

### 6.3 关键属性

```xml
<LinearLayout
    android:layout_width="match_parent"     ← 宽度填满父容器
    android:layout_height="0dp"             ← 高度由 weight 分配
    android:layout_weight="1"               ← 占剩余空间的 1 份
    android:orientation="horizontal"         ← 水平排列
    android:padding="32dp"                  ← 内边距
    android:background="@color/detail_background">  ← 背景色

    <ImageView
        android:layout_width="180dp"        ← 固定宽度
        android:layout_height="match_parent" ← 高度填满父容器
        android:scaleType="fitCenter"       ← 图片缩放模式
        android:focusable="true"            ← 可以获得焦点（TV 遥控器） />
</LinearLayout>
```

### 6.4 `wrap_content` vs `match_parent`

- `wrap_content`：刚好包裹内容大小
- `match_parent`：填满父容器
- `0dp + weight`：按权重分配剩余空间（`LinearLayout` 特有）

### 6.5 `inflate` — 将 XML 转为 View 对象

`ShowDetailActivity.kt:220-222`：
```kotlin
val view = LayoutInflater.from(parent.context)
    .inflate(R.layout.item_episode, parent, false)
```

`LayoutInflater` 把 XML 布局文件转换成内存中的 View 对象树。`R.layout.item_episode` 是编译器自动生成的资源 ID。

---

## 7. Activity 生命周期

Activity 有一套生命周期回调方法，系统在不同时机调用：

```
onCreate()  → Activity 被创建（初始化 UI、数据）
    ↓
onStart()   → Activity 变为可见
    ↓
onResume()  → Activity 获得焦点，可交互
    ↓
（用户操作中）
    ↓
onPause()   → Activity 失去焦点（如弹出对话框）
    ↓
onStop()    → Activity 不可见
    ↓
onDestroy() → Activity 被销毁
```

### 本项目中的实际应用

**`onCreate()`** — 每个 Activity 都重写了它：
```kotlin
// MainActivity.kt:29-40
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)        // 必须调用父类
    setContentView(R.layout.activity_main)   // 设置布局
    ShowRepository.init(this)                 // 初始化数据
}
```

**`onResume()`** — 从后台回来时刷新数据：
```kotlin
// MainActivity.kt:43-46
override fun onResume() {
    super.onResume()
    browseFragment?.let { setupBrowseFragment(it) }  // 重新加载（可能收藏变了）
}
```

**`onPause()` / `onDestroy()`** — 释放资源：
```kotlin
// PlaybackActivity.kt:239-253
override fun onPause() {
    super.onPause()
    webView.onPause()    // 暂停 WebView
}
override fun onDestroy() {
    handler.removeCallbacksAndMessages(null)  // 清除所有待执行的回调
    webView.destroy()     // 销毁 WebView
    super.onDestroy()
}
```

**`savedInstanceState`** — 防止配置变更丢失数据：
```kotlin
if (savedInstanceState == null) {  // 只在首次创建时添加 Fragment
    browseFragment = BrowseSupportFragment()
    supportFragmentManager.beginTransaction()
        .replace(R.id.main_container, browseFragment!!)
        .commit()
}
```

### Bundle 是什么？

`Bundle` 是 Android 的键值对容器，类似 `Map`，用于在 Activity 间传递数据和保存状态。它支持的数据类型有限（基本类型、Serializable、Parcelable 等）。

---

## 8. Intent：Activity 之间的导航

`Intent` 是 Android 中 Activity 间通信的核心机制。

### 8.1 显式 Intent（本项目主要用法）

`ShowDetailActivity.kt:201-207`：
```kotlin
val intent = Intent(this, PlaybackActivity::class.java).apply {
    putExtra(PlaybackActivity.EXTRA_SHOW_TITLE, title)     // 附加数据
    putExtra(PlaybackActivity.EXTRA_EPISODE_NUMBER, episodeNumber)
    putExtra(PlaybackActivity.EXTRA_BASE_URL, url)
}
startActivity(intent)
```

`Intent(当前Activity, 目标Activity)` 创建一个"我要去某处"的意图，`putExtra()` 携带数据。

### 8.2 接收 Intent 数据

```kotlin
// 发送端
intent.putExtra(ShowDetailActivity.EXTRA_SHOW, show)

// 接收端（ShowDetailActivity.kt:41-49）
show = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    intent.getSerializableExtra(EXTRA_SHOW, Show::class.java)  // Android 13+ 新 API
} else {
    @Suppress("DEPRECATION")
    intent.getSerializableExtra(EXTRA_SHOW) as? Show            // 旧 API
}
```

### 8.3 带条件的 Intent

```kotlin
// MainActivity.kt:92-99 — 根据点击项不同，跳转不同
is FilterEntry -> {
    startActivity(Intent(this, CategoryActivity::class.java).apply {
        putExtra(CategoryActivity.EXTRA_CATEGORY, "")  // 传空字符串表示全部
    })
}
is FavoritesEntry -> {
    startActivity(Intent(this, CategoryActivity::class.java).apply {
        putExtra(CategoryActivity.EXTRA_FAVORITES, true)  // 传 true 表示收藏模式
    })
}
```

### 8.4 companion object 定义 Extra Key

```kotlin
companion object {
    const val EXTRA_SHOW = "extra_show"
    const val EXTRA_LAST_EPISODE = "extra_last_episode"
}
```

这是一种约定：用 `companion object` 中的常量定义 Intent 的 key，避免拼写错误，且方便通过类名访问。

---

## 9. RecyclerView：高效列表

### 9.1 为什么需要 RecyclerView？

如果一个列表有 1000 条数据，不可能同时创建 1000 个 View。`RecyclerView` 的核心思想是**复用**：只创建屏幕可见数量 + 少量缓冲的 View，滑出屏幕的 View 被回收并重新绑定数据。

### 9.2 核心三件套

```
RecyclerView
  ├── LayoutManager  → 决定排列方式（线性 / 网格 / 瀑布流）
  ├── Adapter        → 数据与 View 的桥梁
  └── ViewHolder     → 缓存 View 引用（避免反复 findViewById）
```

### 9.3 本项目中的实现

`ShowDetailActivity.kt:210-251` — EpisodeAdapter：

```kotlin
private class EpisodeAdapter(
    private val count: Int,                    // 总集数
    private val highlightEpisode: Int,         // 高亮的集数（上次观看）
    private val onClick: (Int) -> Unit          // 点击回调
) : RecyclerView.Adapter<EpisodeAdapter.EpisodeViewHolder>() {

    // 1. 创建 ViewHolder（inflate 布局）
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EpisodeViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_episode, parent, false)
        return EpisodeViewHolder(view)
    }

    // 2. 绑定数据到 ViewHolder
    override fun onBindViewHolder(holder: EpisodeViewHolder, position: Int) {
        val episodeNumber = position + 1
        holder.textView.text = "$episodeNumber"
        holder.itemView.setOnClickListener { onClick(episodeNumber) }
        // 根据是否高亮设置不同背景
        if (episodeNumber == highlightEpisode) {
            holder.itemView.setBackgroundResource(R.drawable.episode_highlight_bg)
        }
    }

    // 3. 返回数据总数
    override fun getItemCount() = count

    // ViewHolder：缓存子 View 引用
    inner class EpisodeViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val textView: TextView = view.findViewById(R.id.episode_number)
    }
}
```

### 9.4 GridLayoutManager

```kotlin
val layoutManager = GridLayoutManager(this, 4)  // 4 列网格
recyclerView.layoutManager = layoutManager
```

### 9.5 DiffUtil vs notifyDataSetChanged

当前项目用的是 `notifyDataSetChanged()`（全量刷新），效率较低。优化方案是使用 `DiffUtil` 计算差异，只刷新变化的项：
```kotlin
// 当前做法（简单但低效）
fun submitList(newItems: List<Show>) {
    items = newItems
    notifyDataSetChanged()  // 刷新所有项
}

// 推荐做法（高效）
// 使用 ListAdapter + DiffUtil.ItemCallback
```

---

## 10. Leanback 库：TV 专用 UI

### 10.1 什么是 Leanback？

`androidx.leanback` 是 Google 为 Android TV 提供的 UI 框架，提供了：
- **BrowseSupportFragment**：横向行浏览界面（类似 Netflix 首页）
- **Presenter**：类似 RecyclerView.Adapter，但适配 TV 焦点系统
- **ImageCardView**：带图片的卡片组件

### 10.2 BrowseSupportFragment

`MainActivity.kt:36-39`：
```kotlin
browseFragment = BrowseSupportFragment()
supportFragmentManager.beginTransaction()
    .replace(R.id.main_container, browseFragment!!)
    .commit()
```

`BrowseSupportFragment` 提供了：
- 左侧**标题栏**（Header）：可以切换分类
- 右侧**内容区**（Row）：每行是一个横向滚动的卡片列表
- 内置的**焦点管理**：遥控器方向键自动在行和卡片间移动

### 10.3 数据适配器体系

```
ArrayObjectAdapter(ListRowPresenter())
  ├── ListRow(HeaderItem("筛选"), ArrayObjectAdapter(ShowCardPresenter()))
  │   ├── FilterEntry
  │   └── FavoritesEntry
  ├── ListRow(HeaderItem("最近播放"), ArrayObjectAdapter(ShowCardPresenter()))
  │   ├── Show1
  │   └── Show2
  └── ListRow(HeaderItem("电视剧"), ArrayObjectAdapter(ShowCardPresenter()))
      ├── RefreshEntry
      ├── Show3
      └── MoreEntry
```

层级关系：
- **最外层**：`ArrayObjectAdapter` + `ListRowPresenter` → 管理所有行
- **每行**：`ListRow` = `HeaderItem`（标题）+ `ArrayObjectAdapter`（该行的数据）
- **每张卡片**：由 `ShowCardPresenter` 决定如何展示

### 10.4 Presenter（Leanback 版的 Adapter）

`ShowCardPresenter.kt`：
```kotlin
class ShowCardPresenter : Presenter() {
    // 创建 View
    override fun onCreateViewHolder(parent: ViewGroup): ViewHolder {
        val cardView = ImageCardView(parent.context).apply {
            isFocusable = true
            setMainImageDimensions(CARD_WIDTH, CARD_HEIGHT)
        }
        return ViewHolder(cardView)
    }

    // 绑定数据
    override fun onBindViewHolder(viewHolder: ViewHolder, item: Any) {
        val cardView = viewHolder.view as ImageCardView
        when (item) {
            is Show -> {
                cardView.titleText = item.title
                Glide.with(cardView.context).load(item.image).into(cardView.mainImageView)
            }
            is MainActivity.FilterEntry -> {
                cardView.titleText = "筛选浏览"
            }
            // ...
        }
    }
}
```

**关键区别**：`Presenter` 用 `Any` 类型接收 item，需要 `when/is` 做类型判断；而 `RecyclerView.Adapter` 通常用泛型。

### 10.5 Fragment 是什么？

`Fragment` 是可重用的 UI 片段，有自己的生命周期，可以嵌入 Activity 中。`BrowseSupportFragment` 继承自 `Fragment`，封装了 TV 浏览界面的完整逻辑。

```kotlin
// Fragment 事务：将 Fragment 放入容器
supportFragmentManager.beginTransaction()
    .replace(R.id.main_container, browseFragment!!)  // 放入 FrameLayout 容器
    .commit()
```

---

## 11. 数据模型与序列化

### 11.1 Serializable 接口

`model/Show.kt`：
```kotlin
data class Show(...) : Serializable
```

`Serializable` 是 Java 的序列化接口，实现了它，对象就可以：
1. 通过 Intent 传递（`putExtra`）
2. 保存到文件
3. 通过网络传输

### 11.2 为什么用 String 而不是 Int？

```kotlin
val year: String = "",    // 年份用 String
val count: String = "1",  // 集数用 String
val rating: String = "",  // 评分用 String
```

因为 JSON 数据中的字段可能是空字符串或非数字，用 String 存储更安全，在使用时再转换：
```kotlin
val rating = show.rating.toDoubleOrNull()  // 安全转换，失败返回 null
val episodeCount = show.count.toIntOrNull() ?: 1  // 失败默认 1
```

### 11.3 Parcelable vs Serializable

Android 推荐用 `Parcelable` 替代 `Serializable`，性能更好。但 `Serializable` 使用简单，数据量小时差异不大。现代 Android 开发中也可以用 `@Parcelize` 注解自动生成。

---

## 12. SharedPreferences：轻量存储

### 12.1 是什么？

`SharedPreferences`（简称 SP）是 Android 的键值对存储，数据持久化到 XML 文件。适合存储少量配置数据。

### 12.2 使用模式

`FavoritesManager.kt`：
```kotlin
// 获取 SP 实例
private fun getPrefs(context: Context): SharedPreferences {
    return context.getSharedPreferences("favorites", Context.MODE_PRIVATE)
}

// 写入
fun addFavorite(context: Context, show: Show) {
    val prefs = getPrefs(context)
    val list = /* ... 读取现有列表 ... */
    list.add(0, FavoriteItem(show, System.currentTimeMillis()))
    prefs.edit()
        .putString("favorites_list", Gson().toJson(list))  // 存为 JSON 字符串
        .apply()  // 异步写入（commit() 是同步写入）
}

// 读取
fun getFavorites(context: Context): List<FavoriteItem> {
    val raw = prefs.getString("favorites_list", "[]") ?: "[]"
    return Gson().fromJson(raw, type)
}
```

### 12.3 `apply()` vs `commit()`

- `apply()`：异步写入磁盘，不阻塞主线程（推荐）
- `commit()`：同步写入，返回 boolean 表示是否成功

### 12.4 本项目的存储策略

| Manager | SP 文件名 | Key | 存储内容 |
|---------|----------|-----|---------|
| FavoritesManager | `favorites` | `favorites_list` | 收藏列表 JSON |
| HistoryManager | `play_history` | `history_list` | 播放历史 JSON |

两个 Manager 都是将整个列表序列化为 JSON 字符串存入 SP 的同一个 key。这种方式简单但有局限：数据量大时性能差。

---

## 13. JSON 解析：Gson

### 13.1 Gson 是什么？

Gson 是 Google 的 JSON 库，自动将 JSON ↔ Kotlin/Java 对象互转。

### 13.2 使用方式

```kotlin
// JSON → 对象
val json = """{"title":"红楼梦","year":"2010"}"""
val show: Show = Gson().fromJson(json, Show::class.java)

// JSON 数组 → List
val type = object : TypeToken<List<Show>>() {}.type
val shows: List<Show> = Gson().fromJson(jsonArray, type)

// 对象 → JSON
val jsonString = Gson().toJson(show)
```

### 13.3 TypeToken 是什么？

因为 Java/Kotlin 的泛型在运行时被擦除（类型擦除），Gson 无法直接知道 `List<Show>` 中的元素类型。`TypeToken` 是一种"绕过"类型擦除的技巧：

```kotlin
object : TypeToken<List<Show>>() {}.type
// 创建一个匿名内部类，通过反射获取泛型的实际类型
```

### 13.4 从 assets 加载 JSON

`ShowRepository.kt:25-26`：
```kotlin
val assetJson = context.assets.open("data.json").bufferedReader().use { it.readText() }
```

`assets` 目录的文件会被原样打包进 APK，通过 `context.assets.open()` 读取。`.bufferedReader().use { }` 是 Kotlin 的惯用写法，自动关闭流。

---

## 14. 图片加载：Glide

### 14.1 为什么需要 Glide？

直接用 `ImageView.setImageBitmap()` 加载网络图片需要手动处理：下载、解码、缓存、内存管理、生命周期…… Glide 帮你搞定这一切。

### 14.2 基本用法

```kotlin
Glide.with(context)          // 绑定生命周期（Activity 销毁时自动取消）
    .load(url)               // URL、资源 ID、File 都可以
    .centerCrop()            // 裁剪模式
    .diskCacheStrategy(DiskCacheStrategy.ALL)  // 磁盘缓存策略
    .placeholder(R.drawable.card_image_placeholder)  // 加载中的占位图
    .into(imageView)         // 目标 ImageView
```

### 14.3 缓存策略

```kotlin
// ShowCardPresenter.kt — 卡片列表：缓存所有版本
.diskCacheStrategy(DiskCacheStrategy.ALL)

// ShowDetailActivity.kt — 详情页大图：不缓存（总是加载原图）
.diskCacheStrategy(DiskCacheStrategy.NONE)
.override(Target.SIZE_ORIGINAL)
```

### 14.4 内存管理

```kotlin
// ShowCardPresenter.kt:104-107 — 解绑时释放图片
override fun onUnbindViewHolder(viewHolder: ViewHolder) {
    val cardView = viewHolder.view as ImageCardView
    cardView.mainImage = null  // 释放内存，防止 OOM
}
```

---

## 15. WebView：嵌入网页播放器

### 15.1 本项目的播放方案

不使用原生播放器，而是用 `WebView` 加载 CCTV 的网页播放页面，然后通过 CSS/JS 注入实现全屏。

### 15.2 WebView 配置

`PlaybackActivity.kt:62-74`：
```kotlin
webView.settings.apply {
    javaScriptEnabled = true          // 启用 JS（播放器需要）
    domStorageEnabled = true          // 启用 localStorage
    mediaPlaybackRequiresUserGesture = false  // 允许自动播放
    mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW  // 允许混合内容
}
```

### 15.3 WebViewClient 与 WebChromeClient

```kotlin
webView.webViewClient = object : WebViewClient() {
    override fun onPageFinished(view: WebView?, url: String?) {
        // 页面加载完成后注入全屏 CSS
        injectFullscreenCss(view)
    }
}
```

- **WebViewClient**：控制页面加载行为（拦截 URL、页面加载完成回调）
- **WebChromeClient**：处理 JS 对话框、进度条等 UI 事件

### 15.4 JS 注入实现全屏

`PlaybackActivity.kt:123-187`：
```kotlin
webView.evaluateJavascript("""
    (function() {
        var video = document.querySelector('video');
        // 移除所有非 video 元素
        // 设置 video 为全屏固定定位
        video.style.cssText = 'position:fixed;top:0;left:0;width:100vw;height:100vh;...';
        video.play();
    })();
""", null)
```

`evaluateJavascript()` 在 WebView 中执行 JS 代码。这里用它来：
1. 找到页面中的 `<video>` 元素
2. 删除页面其他元素
3. 强制 video 全屏显示

### 15.5 检测视频是否开始播放

```kotlin
webView.evaluateJavascript(
    "document.querySelector('video') && !v.paused && v.currentTime > 0"
) { result ->
    if (result == "true") dismissOverlay()
}
```

每隔 300ms 检查一次，视频开始播放后关闭 loading 遮罩。20 秒超时强制关闭。

---

## 16. TV 遥控器事件处理：D-pad

### 16.1 D-pad 是什么？

TV 遥控器有 5 个方向键：上、下、左、右、确认（中心）。Android 称之为 D-pad（Directional Pad）。

### 16.2 焦点系统

TV 应用没有触摸，全靠**焦点**移动。当前获得焦点的 View 会显示特殊的视觉效果（高亮、放大等）。

```kotlin
// ShowCardPresenter.kt — 设置卡片可聚焦
cardView.isFocusable = true
cardView.isFocusableInTouchMode = true

// EpisodeAdapter — 焦点变化时改变背景
holder.itemView.setOnFocusChangeListener { v, hasFocus ->
    if (hasFocus) {
        v.setBackgroundResource(R.drawable.episode_focused_bg)
    } else {
        v.setBackgroundResource(R.drawable.episode_background)
    }
}
```

### 16.3 按键拦截

`PlaybackActivity.kt:203-237` — 重写 `dispatchKeyEvent` 拦截按键：
```kotlin
override fun dispatchKeyEvent(event: KeyEvent?): Boolean {
    if (event?.action == KeyEvent.ACTION_DOWN) {
        when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_CENTER -> { togglePlayPause(); return true }
            KeyEvent.KEYCODE_DPAD_LEFT   -> { seek(false); return true }
            KeyEvent.KEYCODE_DPAD_RIGHT  -> { seek(true); return true }
            KeyEvent.KEYCODE_DPAD_UP     -> { raiseVolume(); return true }
            KeyEvent.KEYCODE_DPAD_DOWN   -> { lowerVolume(); return true }
        }
    }
    return super.dispatchKeyEvent(event)
}
```

**`dispatchKeyEvent`** 是 Android 的按键分发入口，返回 `true` 表示已消费（不再传递），`false` 表示继续传递。

### 16.4 焦点导航

`CategoryActivity.kt:103-110` — 监听焦点变化：
```kotlin
window.decorView.viewTreeObserver.addOnGlobalFocusChangeListener { _, newFocus ->
    if (newFocus == recyclerView || newFocus.parent == recyclerView) {
        filtersContainer.visibility = View.GONE   // 进入网格时隐藏筛选栏
    } else {
        filtersContainer.visibility = View.VISIBLE // 进入筛选栏时显示
    }
}
```

`CategoryActivity.kt:129-139` — 自定义焦点导航：
```kotlin
// 在网格第一行按上键时，跳转到筛选栏最后一行
if (event.keyCode == KeyEvent.KEYCODE_DPAD_UP && pos < 6) {
    filtersContainer.visibility = View.VISIBLE
    focusLastFilterButton()
    return true
}
```

---

## 17. 线程与异步：Handler / thread

### 17.1 为什么需要异步？

Android 的 UI 操作必须在**主线程**（UI 线程），但网络请求、文件读写等耗时操作不能在主线程（会 ANR — Application Not Responding）。

### 17.2 Handler + Looper

```kotlin
// PlaybackActivity.kt:31
private val handler = Handler(Looper.getMainLooper())
```

`Handler` 可以将任务 post 到指定线程的消息队列。`Looper.getMainLooper()` 获取主线程的 Looper，这样 post 的任务会在主线程执行。

```kotlin
// 延迟执行
handler.postDelayed(checkRunnable, 300)

// 清除所有待执行任务
handler.removeCallbacksAndMessages(null)
```

### 17.3 简单的后台线程

`ShowDetailActivity.kt:157-188`：
```kotlin
thread {  // kotlin.concurrent.thread：启动一个新线程
    try {
        val conn = URL(show.url).openConnection() as HttpURLConnection
        val html = conn.inputStream.bufferedReader().use { it.readText() }

        val episodeLinks = parseEpisodeLinks(html)

        uiHandler.post {  // 切回主线程更新 UI
            if (episodeUrl.isNotBlank()) {
                startPlayback(...)
            }
        }
    } catch (e: Exception) {
        uiHandler.post {
            Toast.makeText(this, "失败: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
```

**模式**：后台线程做耗时操作 → `Handler.post()` 切回主线程更新 UI。

### 17.4 现代替代方案

当前代码使用的是较原始的线程方式，现代 Android 推荐：
- **Kotlin Coroutines**（协程）：轻量级并发，语法更简洁
- **LiveData / Flow**：响应式数据流，自动感知生命周期

---

## 18. 资源系统：drawable / values / assets

### 18.1 三者的区别

| 资源类型 | 目录 | 用途 | 访问方式 |
|---------|------|------|---------|
| **drawable** | `res/drawable/` | 图标、背景 XML | `R.drawable.xxx` |
| **values** | `res/values/` | 颜色、字符串、主题 | `R.color.xxx`, `@string/xxx` |
| **assets** | `assets/` | 原始文件（JSON等） | `context.assets.open()` |

### 18.2 Drawable（矢量图形）

`res/drawable/card_focused_bg.xml` — 用 XML 定义图形：
```xml
<shape xmlns:android="http://schemas.android.com/apk/res/android"
    android:shape="rectangle">
    <solid android:color="@color/card_focused" />
    <corners android:radius="8dp" />
</shape>
```

### 18.3 Values

`res/values/colors.xml` — 颜色定义：
```xml
<color name="background_dark">#FF0D0D0D</color>
<color name="card_focused">#FF3D5AFE</color>
```

`res/values/strings.xml` — 字符串定义：
```xml
<string name="app_name">CCTV 片库</string>
```

### 18.4 R 类

编译器自动生成 `R` 类，每个资源都有唯一 ID：
```kotlin
R.layout.activity_main      // 布局
R.drawable.ic_star          // 图标
R.color.text_primary        // 颜色
R.id.detail_title           // View ID
R.string.app_name           // 字符串
```

### 18.5 Mipmap vs Drawable

`mipmap/` 目录专门放应用图标，系统会根据 DPI 选择合适的分辨率。普通图片放 `drawable/`。

---

## 19. 架构分析与改进建议

### 19.1 当前架构

```
View 层:  Activity + XML 布局
数据层:   ShowRepository (单例) + SharedPreferences
无中间层: 没有 ViewModel / Presenter / UseCase
```

这是最简单的"所有逻辑写在 Activity 中"的架构。

### 19.2 可改进的方向

#### (1) 引入 ViewModel

```kotlin
// 当前：数据直接在 Activity 中管理
class MainActivity : FragmentActivity() {
    override fun onResume() {
        setupBrowseFragment(it)  // 每次回来都重新加载
    }
}

// 改进：ViewModel 持有数据，配置变更不丢失
class MainViewModel : ViewModel() {
    val shows: LiveData<List<Show>> = repository.getShows()
}
```

#### (2) 使用 Coroutines 替代 thread + Handler

```kotlin
// 当前
thread {
    val html = URL(url).openConnection().inputStream...
    handler.post { updateUI(html) }
}

// 改进
lifecycleScope.launch {
    val html = withContext(Dispatchers.IO) { fetchUrl(url) }
    updateUI(html)  // 自动在主线程
}
```

#### (3) 使用 Room 替代 SharedPreferences + JSON

```kotlin
// 当前：整个列表序列化为 JSON 字符串存 SP
prefs.edit().putString("favorites_list", Gson().toJson(list)).apply()

// 改进：Room 数据库，支持查询、分页
@Dao
interface FavoritesDao {
    @Query("SELECT * FROM favorites ORDER BY timestamp DESC")
    fun getAll(): Flow<List<FavoriteEntity>>
}
```

#### (4) RecyclerView 优化

```kotlin
// 当前：全量刷新
notifyDataSetChanged()

// 改进：DiffUtil 差量刷新
class ShowDiffCallback : DiffUtil.ItemCallback<Show>() {
    override fun areItemsTheSame(old: Show, new: Show) = old.vsetid == new.vsetid
    override fun areContentsTheSame(old: Show, new: Show) = old == new
}
```

#### (5) ExoPlayer 替代 WebView

WebView 播放不可控（依赖网页结构），使用 ExoPlayer 可以：
- 直接播放视频 URL
- 完全控制播放 UI
- 更好的性能和稳定性

---

## 20. 术语速查表

| 术语 | 含义 |
|------|------|
| **Activity** | 一个全屏界面，类似浏览器的一个标签页 |
| **Fragment** | 可复用的 UI 片段，嵌入 Activity 中 |
| **View** | UI 的基本单元（按钮、文本、图片等） |
| **ViewGroup** | 能包含子 View 的容器（布局） |
| **Intent** | 组件间通信的消息对象 |
| **Bundle** | 键值对容器，用于传递和保存数据 |
| **Context** | 上下文，代表当前环境，可以访问资源、启动 Activity 等 |
| **LayoutInflater** | 将 XML 布局转为 View 对象 |
| **RecyclerView** | 高效的可滚动列表 |
| **Adapter** | 数据与 View 之间的桥梁 |
| **ViewHolder** | 缓存 View 引用，避免重复 findViewById |
| **Presenter** | Leanback 中的 Adapter 等价物 |
| **SharedPreferences** | 轻量级键值对持久存储 |
| **Serializable** | Java 序列化接口 |
| **Gson** | Google 的 JSON 解析库 |
| **Glide** | 图片加载库（加载、缓存、生命周期管理） |
| **WebView** | 内嵌浏览器组件 |
| **D-pad** | 遥控器方向键 |
| **Leanback** | Google 的 TV UI 框架 |
| **Gradle** | 构建工具（编译、依赖管理、打包） |
| **Maven** | 包仓库（类似 PyPI） |
| **SDK** | 开发工具包 |
| **APK** | Android 安装包 |
| **ANR** | Application Not Responding，主线程阻塞导致 |
| **OOM** | Out Of Memory，内存溢出 |
| **Coroutine** | Kotlin 协程，轻量级并发方案 |
| **LiveData** | 可观察的数据持有者，感知生命周期 |
| **ViewModel** | 为 UI 准备数据的组件，配置变更不丢失 |
| **Room** | Android 官方的 SQLite 封装库 |
| **ExoPlayer** | Google 的媒体播放器库 |

---

## 推荐学习路径

1. **先通读本文档**，对照源码理解每个概念
2. **运行项目**，在 Android Studio 中构建并运行，实际体验每个页面
3. **尝试小改动**：改个颜色、改个文字、加个 Toast 提示
4. **理解数据流**：从 `data.json` → `ShowRepository` → `Activity` → `Adapter` → 屏幕
5. **尝试重构**：选一个改进建议动手实现（推荐从 DiffUtil 开始）
6. **扩展功能**：添加新的筛选维度、新的排序方式、新的 UI 交互
