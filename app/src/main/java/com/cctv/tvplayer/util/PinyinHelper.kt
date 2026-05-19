package com.cctv.tvplayer.util

import net.sourceforge.pinyin4j.PinyinHelper
import net.sourceforge.pinyin4j.format.HanyuPinyinCaseType
import net.sourceforge.pinyin4j.format.HanyuPinyinOutputFormat
import net.sourceforge.pinyin4j.format.HanyuPinyinToneType

object PinyinUtil {

    private val format = HanyuPinyinOutputFormat().apply {
        caseType = HanyuPinyinCaseType.LOWERCASE
        toneType = HanyuPinyinToneType.WITHOUT_TONE
    }

    /** Get pinyin initials for a Chinese string, e.g. "赵丽颖" → "zly" */
    fun getInitials(text: String): String {
        val sb = StringBuilder()
        for (char in text) {
            if (char.code in 0x4E00..0x9FFF) {
                val pinyinArray = PinyinHelper.toHanyuPinyinStringArray(char, format)
                if (pinyinArray != null && pinyinArray.isNotEmpty()) {
                    sb.append(pinyinArray[0][0])
                }
            } else if (char.isLetter()) {
                sb.append(char.lowercaseChar())
            }
        }
        return sb.toString()
    }

    /** Get all possible pinyin initials for the first character (handles multi-pronunciation) */
    fun getFirstCharInitials(text: String): Set<String> {
        for (char in text) {
            if (char.code in 0x4E00..0x9FFF) {
                val pinyinArray = PinyinHelper.toHanyuPinyinStringArray(char, format)
                if (pinyinArray != null && pinyinArray.isNotEmpty()) {
                    return pinyinArray.map { it[0].toString() }.toSet()
                }
            } else if (char.isLetter()) {
                return setOf(char.lowercaseChar().toString())
            }
        }
        return emptySet()
    }

    /** Get full pinyin for a Chinese string, e.g. "赵丽颖" → "zhaoliying" */
    fun getFullPinyin(text: String): String {
        val sb = StringBuilder()
        for (char in text) {
            if (char.code in 0x4E00..0x9FFF) {
                val pinyinArray = PinyinHelper.toHanyuPinyinStringArray(char, format)
                if (pinyinArray != null && pinyinArray.isNotEmpty()) {
                    sb.append(pinyinArray[0])
                }
            } else if (char.isLetterOrDigit()) {
                sb.append(char.lowercaseChar())
            }
        }
        return sb.toString()
    }
}
