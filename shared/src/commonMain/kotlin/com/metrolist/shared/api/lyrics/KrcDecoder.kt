package com.metrolist.shared.api.lyrics

/** zlib inflate; returns null where the platform has no inflater (then KRC falls back to LRC). */
internal expect fun versaInflate(data: ByteArray): ByteArray?

private val krcKey =
    byteArrayOf(64, 71, 97, 119, 94, 50, 116, 71, 81, 54, 49, 45, -50, -46, 110, 105)

/** Decrypts KuGou's KRC payload ("krc1" + XOR + zlib) into text, or null when it is not KRC. */
internal fun decodeKrc(raw: ByteArray): String? {
    if (raw.size <= 4 || raw.decodeToString(0, 4) != "krc1") return null
    val body = ByteArray(raw.size - 4) { i -> (raw[i + 4].toInt() xor krcKey[i % krcKey.size].toInt()).toByte() }
    return versaInflate(body)?.decodeToString()
}

private val krcLineRegex = Regex("""^\[(\d+),(\d+)\](.*)$""")
private val krcWordRegex = Regex("""<(-?\d+),(\d+),\d+>([^<]*)""")

/**
 * KRC lines look like `[lineStart,lineDur]<offset,dur,0>word<offset,dur,0>word…`; word offsets are
 * relative to the line start. This keeps those real per-word (per-character for CJK) timings.
 */
internal fun krcToMlx(
    krc: String,
    title: String?,
    artist: String?,
): String? {
    val builder = MlxBuilder().meta("KuGou KRC").song(title = title, artist = artist)
    var count = 0
    for (raw in krc.lines()) {
        val m = krcLineRegex.matchEntire(raw.trim()) ?: continue
        val lineStart = m.groupValues[1].toLong()
        val lineEnd = lineStart + m.groupValues[2].toLong()
        val words =
            krcWordRegex.findAll(m.groupValues[3]).mapNotNull { w ->
                val text = w.groupValues[3]
                if (text.isEmpty()) return@mapNotNull null
                val s = lineStart + w.groupValues[1].toLong()
                MlxWord(
                    text = text.trimEnd(),
                    startMs = s,
                    endMs = s + w.groupValues[2].toLong(),
                    hasTrailingSpace = text.endsWith(" "),
                )
            }.filter { it.text.isNotBlank() }.toList()
        if (words.isEmpty()) continue
        if (krcCredits.containsMatchIn(words.joinToString("") { it.text })) continue
        builder.line(lineStart, maxOf(lineEnd, words.last().endMs), words = words)
        count++
    }
    return if (count == 0) null else builder.build()
}

private val krcCredits =
    Regex(
        "^(?:作词|作曲|词|曲|编曲|制作人|词曲|填词|混音|录音|监制|作詞|作曲者|編曲|Lyrics|Composer|Composed by|Written by|Arranger|Producer)\\s*[:：]",
        RegexOption.IGNORE_CASE,
    )
