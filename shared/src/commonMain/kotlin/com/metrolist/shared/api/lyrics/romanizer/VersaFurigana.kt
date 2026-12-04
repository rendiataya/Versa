package com.metrolist.shared.api.lyrics.romanizer

import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.model.VersaRuby
import com.metrolist.shared.model.WordTimestamp

/**
 * Versa furigana: a small katakana reading above every kanji run of Japanese lyrics.
 * Readings come from the Glyphmind Japanese dictionary (romaji, read in the context of the whole
 * song) and are turned back into katakana. Only songs that contain kana are treated as Japanese,
 * so Chinese lyrics never get readings.
 */
object VersaFurigana {
    private val japanese = setOf("Japanese")

    fun isKanji(c: Char): Boolean = c.code in 0x4E00..0x9FFF || c.code in 0x3400..0x4DBF || c == '々' || c == '〆'

    private fun isHiragana(c: Char): Boolean = c.code in 0x3041..0x309F

    private fun isKana(c: Char): Boolean = c.code in 0x3041..0x30FF

    suspend fun annotate(entries: List<LyricsEntry>): List<LyricsEntry> {
        if (entries.none { e -> e.text.any(::isKanji) }) return entries
        val fullText = entries.joinToString("\n") { it.text }
        // Japanese only: real Japanese lyrics always contain some kana.
        if (fullText.count(::isKana) < 4) return entries
        runCatching { LyricsRomanizer.prepareDictionariesIfNeeded(fullText, japanese) }
        return entries.map { entry ->
            if (!entry.rubies.isNullOrEmpty() || entry.text.none(::isKanji)) {
                entry
            } else {
                val rubies = runCatching { readings(fullText, entry.text) }.getOrNull()
                if (rubies.isNullOrEmpty()) entry else entry.copy(rubies = rubies)
            }
        }
    }

    private class Seg(
        val start: Int,
        val end: Int,
        val kanjiEnd: Int, // kanji run is [start, kanjiEnd), okurigana [kanjiEnd, end)
    )

    private suspend fun readings(
        fullText: String,
        line: String,
    ): List<VersaRuby> {
        // Split the line into units: kanji run + its trailing hiragana, and everything else.
        val units = mutableListOf<Seg>()
        var i = 0
        while (i < line.length) {
            val start = i
            if (isKanji(line[i])) {
                while (i < line.length && isKanji(line[i])) i++
                val kanjiEnd = i
                while (i < line.length && isHiragana(line[i]) && i - kanjiEnd < 3) i++
                units += Seg(start, i, kanjiEnd)
            } else {
                while (i < line.length && !isKanji(line[i])) i++
                units += Seg(start, i, -1)
            }
        }
        val words = units.map { WordTimestamp(line.substring(it.start, it.end), 0.0, 0.0, hasTrailingSpace = false) }
        val romanized = LyricsRomanizer.romanizeWords(fullText, line, words, japanese, false)?.second ?: return emptyList()
        val out = mutableListOf<VersaRuby>()
        units.forEachIndexed { index, unit ->
            if (unit.kanjiEnd < 0) return@forEachIndexed
            var roman = normalize(romanized.getOrNull(index)?.text ?: return@forEachIndexed)
            if (unit.kanjiEnd < unit.end) {
                val okuri = normalize(LyricsRomanizer.romanizeKana(line.substring(unit.kanjiEnd, unit.end)))
                if (okuri.isNotEmpty() && roman.endsWith(okuri) && roman.length > okuri.length) {
                    roman = roman.dropLast(okuri.length)
                } else if (okuri.isNotEmpty()) {
                    return@forEachIndexed // cannot tell where the kanji reading ends
                }
            }
            val kata = romajiToKatakana(roman) ?: return@forEachIndexed
            out += VersaRuby(unit.start, unit.kanjiEnd, kata)
        }
        return out
    }

    private fun normalize(text: String): String {
        val sb = StringBuilder()
        for (c in text.lowercase()) {
            when (c) {
                'ā', 'â' -> sb.append("aa")
                'ī', 'î' -> sb.append("ii")
                'ū', 'û' -> sb.append("uu")
                'ē', 'ê' -> sb.append("ei")
                'ō', 'ô' -> sb.append("ou")
                in 'a'..'z', '\'' -> sb.append(c)
                else -> {}
            }
        }
        return sb.toString()
    }

    private val table: Map<String, String> =
        buildMap {
            val base =
                """
                a ア i イ u ウ e エ o オ
                ka カ ki キ ku ク ke ケ ko コ ga ガ gi ギ gu グ ge ゲ go ゴ
                sa サ shi シ si シ su ス se セ so ソ za ザ ji ジ zi ジ zu ズ ze ゼ zo ゾ
                ta タ chi チ ti チ tsu ツ tu ツ te テ to ト da ダ di ヂ du ヅ de デ do ド
                na ナ ni ニ nu ヌ ne ネ no ノ
                ha ハ hi ヒ fu フ hu フ he ヘ ho ホ ba バ bi ビ bu ブ be ベ bo ボ pa パ pi ピ pu プ pe ペ po ポ
                ma マ mi ミ mu ム me メ mo モ ya ヤ yu ユ yo ヨ
                ra ラ ri リ ru ル re レ ro ロ wa ワ wo ヲ we ヱ wi ヰ vu ヴ
                kya キャ kyu キュ kyo キョ gya ギャ gyu ギュ gyo ギョ
                sha シャ shu シュ sho ショ she シェ sya シャ syu シュ syo ショ
                ja ジャ ju ジュ jo ジョ je ジェ jya ジャ jyu ジュ jyo ジョ zya ジャ zyu ジュ zyo ジョ
                cha チャ chu チュ cho チョ che チェ tya チャ tyu チュ tyo チョ
                nya ニャ nyu ニュ nyo ニョ hya ヒャ hyu ヒュ hyo ヒョ bya ビャ byu ビュ byo ビョ
                pya ピャ pyu ピュ pyo ピョ mya ミャ myu ミュ myo ミョ rya リャ ryu リュ ryo リョ
                fa ファ fi フィ fe フェ fo フォ
                """.trimIndent().split(Regex("\\s+")).filter { it.isNotBlank() }
            for (k in base.indices step 2) put(base[k], base[k + 1])
        }

    /** Hepburn romaji → katakana; null when something cannot be read back. */
    fun romajiToKatakana(romaji: String): String? {
        if (romaji.isEmpty()) return null
        val sb = StringBuilder()
        var i = 0
        val s = romaji
        while (i < s.length) {
            val c = s[i]
            if (c == '\'') {
                i++
                continue
            }
            if (c == 'n') {
                val next = s.getOrNull(i + 1)
                if (next == null || next == '\'' || (next !in "aiueoy")) {
                    sb.append('ン')
                    i++
                    continue
                }
            }
            // double consonant → small tsu
            val next = s.getOrNull(i + 1)
            if (next != null && c == next && c !in "aiueon") {
                sb.append('ッ')
                i++
                continue
            }
            if (c == 't' && next == 'c') { // "tch" as in matcha
                sb.append('ッ')
                i++
                continue
            }
            var matched = false
            for (len in 3 downTo 1) {
                if (i + len > s.length) continue
                val kana = table[s.substring(i, i + len)] ?: continue
                sb.append(kana)
                i += len
                matched = true
                break
            }
            if (!matched) return null
        }
        return sb.toString()
    }
}
