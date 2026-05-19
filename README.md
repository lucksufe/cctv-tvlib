# CCTV 片库 - Android TV 应用

基于 Leanback 库的 Android TV 应用，从内置 JSON 数据生成可浏览的视频片库，通过 WebView 包装 CCTV 网页播放器播放。

## 技术栈
- Kotlin + Android Leanback (TV UI)
- WebView 包装 CCTV 网页播放器
- Gson 解析 JSON
- Glide 图片加载 + 磁盘缓存
- pinyin4j 中文拼音转换
- SharedPreferences 存储播放历史与收藏

## 功能

### 主界面
- **筛选浏览** — 打开多维度筛选页
- **我的收藏** — 查看已收藏影片
- **最近播放** — 最多 20 条历史记录，记住集数
- **各分类行** — [随机刷新] + 6 随机影片 + [更多>]
- **长按收藏** — 长按任意影片卡片收藏/取消

### 筛选浏览
- 多维度筛选：分类、类型、首字拼音(A-Z)、评分、年份
- 拼音首字母搜索：输入多字母前缀匹配（如 amrj → 澳门人家）
- 排序：最新优先 / 最早优先 / 按标题拼音
- 评分筛选按整数位匹配（9 → 9.0~9.9）

### 剧集详情
- 海报、标题、年份、频道、集数、演员、简介
- 评分显示（无评分则隐藏）
- 收藏按钮（星形，点击切换）
- 4 列选集网格，高亮上次观看集数

### 播放器
- WebView 加载 CCTV 播放页，CSS/JS 注入全屏
- D-pad 控制：确认=播放/暂停，左右=快进退 15s，上下=音量
- Loading 遮罩（剧名+集数，播放后淡出）

## 数据缓存
- 首次启动：assets JSON → 算拼音 → 存入 `shows_cached.json`
- 后续启动：直接读缓存，跳过拼音计算
- 数据更新（数量变化）自动重建缓存
- 筛选选项按分类内存缓存

## 数据预处理
```bash
pip install pypinyin
python enrich_data.py data.json
```
预计算拼音字段（titleInitials / fullInitials / fullPinyin），打包前算好可跳过首次加载计算。

## 项目结构
```
com.cctv.tvplayer/
├── MainActivity.kt              # 主界面
├── CategoryActivity.kt          # 筛选浏览 / 收藏列表
├── ShowDetailActivity.kt        # 剧集详情 + 评分 + 收藏
├── PlaybackActivity.kt          # WebView 播放器
├── model/
│   └── Show.kt                  # 数据模型
├── adapter/
│   └── ShowCardPresenter.kt     # 卡片 Presenter
└── util/
    ├── ShowRepository.kt        # 数据仓库（缓存/筛选/排序）
    ├── PinyinHelper.kt          # 拼音工具
    ├── HistoryManager.kt        # 播放历史
    ├── FavoritesManager.kt      # 收藏管理
    └── JsonLoader.kt            # JSON 加载（备用）

res/
├── drawable/                    # 图标资源
├── layout/                      # 布局文件
└── values/                      # 颜色、字符串
```

## D-pad 操作
| 页面 | 方向键 | 确认 | 返回 |
|------|--------|------|------|
| 主界面 | 移动焦点 | 进入详情/刷新/筛选 | 退出 |
| 筛选页 | 切换筛选项 | 应用筛选 | 返回主界面 |
| 详情页 | 选集/收藏按钮 | 播放/收藏切换 | 返回 |
| 播放器 | 快进退/音量 | 播放暂停 | 返回详情 |
