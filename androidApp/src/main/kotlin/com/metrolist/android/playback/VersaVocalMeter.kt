package com.metrolist.android.playback

import androidx.media3.common.C
import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.playback.VersaVocal
import com.metrolist.shared.playback.VersaVocalSource
import com.metrolist.shared.state.FloatingLyricsBridge
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sqrt

/**
 * Versa vocal meter: listens to the PCM the player writes to the speaker and rates every 20 ms
 * for "singing voice" (energy in the 200–3500 Hz voice band, mostly centre-panned, loud enough).
 * The rating follows the audio to the moment it is actually played, then the lyric clock stamps
 * it with the song position. From that history it
 *  - finds the lyric offset that best lines up lyric line starts with vocal onsets (auto offset),
 *  - tells the karaoke fill how long the singer has really been singing (so music between words
 *    does not stretch the fill).
 * It is a lightweight heuristic, not speech recognition.
 */
internal object VersaVocalMeter : VersaVocalSource {
    private const val HOP_MS = 20
    private const val HISTORY_MS = 180_000L

    // ---- audio thread: analysis -------------------------------------------------------------
    private class Pending(
        val endUs: Long,
        val score: Float,
        val loudDb: Float,
    )

    private class Played(
        val wallNs: Long,
        val score: Float,
        val loudDb: Float,
    )

    private val pending = ArrayDeque<Pending>() // audio thread only
    private val played = ConcurrentLinkedQueue<Played>()

    private var sampleRate = 0
    private var hopSamples = 0
    private var inHop = 0
    private var eMid = 0.0
    private var eSide = 0.0
    private var eAll = 0.0

    // one-pole filter states: high-pass (200 Hz) then low-pass (3.5 kHz), for mid and side
    private var hpM = 0.0
    private var hpMPrev = 0.0
    private var lpM = 0.0
    private var hpS = 0.0
    private var hpSPrev = 0.0
    private var lpS = 0.0
    private var aHp = 0.0
    private var aLp = 0.0

    fun install() {
        VersaVocal.source = this
    }

    /** Analyses PCM bytes [from, to) of [buffer] that start at [writtenUs] of the output. */
    @Synchronized
    fun analyze(
        buffer: ByteBuffer,
        from: Int,
        to: Int,
        encoding: Int,
        channels: Int,
        rate: Int,
        writtenUs: Long,
    ) {
        if (!VersaVocal.enabled || to <= from || channels <= 0 || rate <= 0) return
        val bytesPerSample =
            when (encoding) {
                C.ENCODING_PCM_16BIT -> 2
                C.ENCODING_PCM_FLOAT -> 4
                else -> return
            }
        if (rate != sampleRate) setup(rate)
        val frameBytes = bytesPerSample * channels
        val b = buffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        var pos = from
        var frameIndex = 0L
        while (pos + frameBytes <= to) {
            val l = sample(b, pos, encoding)
            val r = if (channels > 1) sample(b, pos + bytesPerSample, encoding) else l
            pos += frameBytes
            frameIndex++
            val mid = (l + r) * 0.5
            val side = (l - r) * 0.5
            // high-pass then low-pass (voice band)
            hpM = aHp * (hpM + mid - hpMPrev)
            hpMPrev = mid
            lpM += aLp * (hpM - lpM)
            hpS = aHp * (hpS + side - hpSPrev)
            hpSPrev = side
            lpS += aLp * (hpS - lpS)
            eMid += lpM * lpM
            eSide += lpS * lpS
            eAll += mid * mid
            if (++inHop >= hopSamples) {
                val endUs = writtenUs + frameIndex * 1_000_000L / rate
                emitHop(endUs)
            }
        }
    }

    private fun setup(rate: Int) {
        sampleRate = rate
        hopSamples = rate * HOP_MS / 1000
        val dt = 1.0 / rate
        val rcHp = 1.0 / (2 * Math.PI * 200.0)
        val rcLp = 1.0 / (2 * Math.PI * 3500.0)
        aHp = rcHp / (rcHp + dt)
        aLp = dt / (rcLp + dt)
        inHop = 0
        eMid = 0.0
        eSide = 0.0
        eAll = 0.0
    }

    private fun sample(
        b: ByteBuffer,
        at: Int,
        encoding: Int,
    ): Double =
        if (encoding == C.ENCODING_PCM_16BIT) b.getShort(at) / 32768.0 else b.getFloat(at).toDouble()

    private fun emitHop(endUs: Long) {
        val n = inHop.coerceAtLeast(1)
        val mid = eMid / n
        val side = eSide / n
        val all = eAll / n
        inHop = 0
        eMid = 0.0
        eSide = 0.0
        eAll = 0.0
        val centre = mid / (mid + side + 1e-12)
        val band = (mid / (all + 1e-12)).coerceIn(0.0, 1.0)
        val score = (centre * centre * sqrt(band)).toFloat()
        val loud = (10 * log10(mid + 1e-12)).toFloat()
        pending.addLast(Pending(endUs, score, loud))
        while (pending.size > 600) pending.removeFirst()
    }

    /** The output reports how far it has played; hops up to there are now audible. */
    @Synchronized
    fun onPlayout(positionUs: Long) {
        if (positionUs < 0) return
        val now = System.nanoTime()
        while (true) {
            val head = pending.firstOrNull() ?: break
            if (head.endUs > positionUs) break
            pending.removeFirst()
            played.add(Played(now, head.score, head.loudDb))
        }
        while (played.size > 2_000) played.poll()
    }

    /** Output flushed (seek, track change): drop audio that will never be played. */
    @Synchronized
    fun onFlush() {
        pending.clear()
        inHop = 0
        eMid = 0.0
        eSide = 0.0
        eAll = 0.0
    }

    // ---- main thread: song-time history, auto offset, singing time --------------------------
    private var times = LongArray(HISTORY_MS.toInt() / HOP_MS)
    private var active = BooleanArray(times.size)
    private var scores = FloatArray(times.size)
    private var count = 0
    private var lastLyrics: List<LyricsEntry>? = null
    private var maxLoud = -120f
    private var scoreFloor = 0f
    private var onRun = 0
    private var offRun = 0
    private var isActive = false
    private var lastEvalMs = 0L
    private var target: Long? = null
    private var applied = 0.0
    private var hasApplied = false
    private var lastCandidate: Long? = null
    private var agree = 0
    private var wordSynced = false

    override fun onFrame(positionMs: Long): Long? {
        val lyrics = FloatingLyricsBridge.lyrics.value
        if (lyrics !== lastLyrics) {
            lastLyrics = lyrics
            reset()
            wordSynced = lyrics.count { !it.words.isNullOrEmpty() } * 2 > lyrics.count { it.text.isNotBlank() }
        }
        val now = System.nanoTime()
        while (true) {
            val p = played.poll() ?: break
            val t = positionMs - (now - p.wallNs) / 1_000_000L
            if (count > 0 && (t < times[count - 1] - 1_500L || t > times[count - 1] + 3_000L)) {
                // seek: the old history no longer matches the song position
                count = 0
                isActive = false
            }
            push(t, p.score, p.loudDb)
        }
        // Word-synced lyrics (KRC, TTML, …) already carry the provider's real timings: never shift
        // them. Auto offset only helps line-synced lyrics.
        if (wordSynced) return null
        val evalNow = now / 1_000_000L
        if (evalNow - lastEvalMs > 2_000L) {
            lastEvalMs = evalNow
            val candidate = evaluateOffset(lyrics)
            // Only trust a shift that three checks in a row agree on; a single noisy guess
            // (music that sounds like a voice) used to pull the lyrics seconds back.
            if (candidate != null && lastCandidate != null && abs(candidate - lastCandidate!!) <= 160L) {
                agree++
            } else {
                agree = 0
            }
            lastCandidate = candidate
            if (candidate != null && agree >= 2) {
                val current = target
                if (current == null || abs(candidate - current) > 250L) target = candidate
            }
        }
        val goal = target ?: return if (hasApplied) applied.toLong() else null
        if (!hasApplied) {
            applied = goal.toDouble()
            hasApplied = true
        } else {
            // glide slowly (about 3 s for a full correction), never jump
            val step = (goal - applied) * 0.02
            applied += step.coerceIn(-12.0, 12.0)
        }
        return applied.toLong()
    }

    private fun reset() {
        count = 0
        maxLoud = -120f
        scoreFloor = 0f
        isActive = false
        onRun = 0
        offRun = 0
        target = null
        hasApplied = false
        applied = 0.0
        lastCandidate = null
        agree = 0
    }

    private fun push(
        t: Long,
        score: Float,
        loudDb: Float,
    ) {
        if (count == times.size) {
            val drop = times.size / 4
            System.arraycopy(times, drop, times, 0, count - drop)
            System.arraycopy(active, drop, active, 0, count - drop)
            System.arraycopy(scores, drop, scores, 0, count - drop)
            count -= drop
        }
        maxLoud = maxOf(maxLoud - 0.002f, loudDb)
        // slow-moving floor of the voice score: singing stands out above it
        scoreFloor += (score - scoreFloor) * 0.01f
        val voiced = loudDb > maxLoud - 30f && score > scoreFloor * 1.12f && score > 0.12f
        if (voiced) {
            onRun++
            offRun = 0
        } else {
            offRun++
            onRun = 0
        }
        if (!isActive && onRun >= 3) isActive = true
        if (isActive && offRun >= 9) isActive = false
        times[count] = t
        scores[count] = score
        active[count] = isActive
        count++
    }

    /** Offset (ms, added to the song position) that best matches lyric line starts to vocal onsets. */
    private fun evaluateOffset(lyrics: List<LyricsEntry>): Long? {
        if (count < 1_500) return null // need ~30 s of audio
        val from = times[0] + 3_000L
        val to = times[count - 1] - 3_000L
        val onsets = ArrayList<Long>()
        for (i in 1 until count) if (active[i] && !active[i - 1]) onsets += times[i]
        if (onsets.size < 6) return null
        val lines = lyrics.filter { e -> e.time in from..to && e.text.any { it.isLetterOrDigit() } }.map { it.time }
        if (lines.size < 6) return null

        fun hits(off: Long): Int =
            lines.count { lt ->
                val want = lt + off
                onsets.any { abs(it - want) <= 140L }
            }
        var bestOff = 0L
        var best = -1
        var off = -3_000L
        while (off <= 3_000L) {
            val h = hits(off)
            if (h > best || (h == best && abs(off) < abs(bestOff))) {
                best = h
                bestOff = off
            }
            off += 40L
        }
        val atZero = hits(0L)
        val ratio = best.toFloat() / lines.size
        // Confident only when clearly better than no shift and most lines agree.
        if (ratio < 0.45f || best - atZero < maxOf(2, lines.size / 6)) return null
        if (abs(bestOff) < 120L) return 0L
        // A line at lyric time T is heard at T + off, so the lyric clock runs `off` behind.
        return -bestOff
    }

    override fun singingMsBetween(
        fromMs: Long,
        toMs: Long,
    ): Long? {
        if (count == 0 || toMs <= fromMs) return null
        if (times[0] > fromMs + 200L) return null // no history for that span (just started / seeked)
        var lo = 0
        var hi = count - 1
        while (lo < hi) {
            val mid = (lo + hi) / 2
            if (times[mid] < fromMs) lo = mid + 1 else hi = mid
        }
        var sung = 0L
        var i = lo
        while (i < count && times[i] < toMs) {
            if (active[i]) sung += HOP_MS
            i++
        }
        return sung
    }
}
