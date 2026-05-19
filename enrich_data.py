#!/usr/bin/env python3
"""
预处理 JSON 数据：为每个影片计算拼音字段
用法: python enrich_data.py data.json
输出: 覆盖原文件（自动备份为 data.json.bak）
"""

import json
import sys
import shutil
from pathlib import Path

try:
    from pypinyin import pinyin, Style
except ImportError:
    print("需要安装 pypinyin: pip install pypinyin")
    sys.exit(1)


def get_first_char_initials(title: str) -> str:
    """标题首字的所有可能首字母（处理多音字），如 '长' → 'cz'"""
    for ch in title:
        if '一' <= ch <= '鿿':
            initials = set()
            for py in pinyin(ch, style=Style.FIRST_LETTER, heteronym=True):
                for p in py:
                    initials.add(p)
            return ''.join(sorted(initials))
        elif ch.isalpha():
            return ch.lower()
    return ''


def get_full_initials(title: str) -> str:
    """标题每个字的首字母，如 '澳门人家' → 'amrj'"""
    result = []
    for ch in title:
        if '一' <= ch <= '鿿':
            py = pinyin(ch, style=Style.FIRST_LETTER, heteronym=True)
            result.append(py[0][0])
        elif ch.isalpha():
            result.append(ch.lower())
    return ''.join(result)


def get_full_pinyin(title: str) -> str:
    """标题全拼音，如 '赵丽颖' → 'zhaoliying'"""
    result = []
    for ch in title:
        if '一' <= ch <= '鿿':
            py = pinyin(ch, style=Style.NORMAL, heteronym=True)
            result.append(py[0][0])
        elif ch.isalnum():
            result.append(ch.lower())
    return ''.join(result)


def enrich(show: dict) -> dict:
    """为单个影片添加拼音字段"""
    title = show.get('title', '')
    show['titleInitials'] = get_first_char_initials(title)
    show['fullInitials'] = get_full_initials(title)
    show['fullPinyin'] = get_full_pinyin(title)
    return show


def main():
    if len(sys.argv) < 2:
        print(f"用法: python {sys.argv[0]} <json文件路径>")
        sys.exit(1)

    path = Path(sys.argv[1])
    if not path.exists():
        print(f"文件不存在: {path}")
        sys.exit(1)

    # 备份原文件
    backup = path.with_suffix('.json.bak')
    shutil.copy2(path, backup)
    print(f"已备份: {backup}")

    # 读取
    with open(path, 'r', encoding='utf-8') as f:
        shows = json.load(f)

    print(f"共 {len(shows)} 条数据，开始计算拼音...")

    # 处理
    for i, show in enumerate(shows):
        enrich(show)
        if (i + 1) % 500 == 0:
            print(f"  已处理 {i + 1}/{len(shows)}")

    # 写回
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(shows, f, ensure_ascii=False, indent=None)

    print(f"完成！已写入 {path}")

    # 验证
    sample = shows[0] if shows else {}
    print(f"\n示例: {sample.get('title', '?')}")
    print(f"  titleInitials: {sample.get('titleInitials', '')}")
    print(f"  fullInitials:  {sample.get('fullInitials', '')}")
    print(f"  fullPinyin:    {sample.get('fullPinyin', '')}")
    print(f"  rating:        {sample.get('rating', '')}")


if __name__ == '__main__':
    main()
