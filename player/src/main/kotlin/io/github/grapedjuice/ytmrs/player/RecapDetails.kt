package io.github.grapedjuice.ytmrs.player

import io.github.grapedjuice.ytmrs.innertube.Thumb
import io.github.grapedjuice.ytmrs.innertube.Track
import java.time.LocalDate
import kotlin.math.roundToInt

/** One time bucket in the Day-by-Day chart, carrying its dominant album/song art for the embedded thumbnail. */
data class DayActivity(
    val from: Long,
    val to: Long,
    val heardMs: Long,
    val plays: Int,
    val topLabel: String?,
    val topThumbs: List<Thumb>,
)

/** Best 3-hour circular window of listening activity (e.g. 22:00 - 01:00). */
data class PeakHoursWindow(
    val startHour: Int,
    val endHour: Int,
    val heardMs: Long,
)

/**
 * Extended Aeri Desktop-grade recap metrics computed purely on-device from [Play] history.
 * Zero network calls, zero telemetry.
 */
data class RecapDetails(
    val activeDays: Int,
    val totalPeriodDays: Int,
    val dailyBars: List<DayActivity>,
    val neverSkipped: List<Ranked<Track>>,
    /** 7 rows (0=Monday .. 6=Sunday) x 24 columns (hour 0..23) of listening duration in ms. */
    val heatmapMs: List<List<Long>>,
    val peakWindow: PeakHoursWindow?,
    val biggestDay: DayActivity?,
    val periodLongestStreak: Int,
    val playedToEndPercent: Int?,
    val skippedPercent: Int?,
    val topSourceKind: String?,
    val topSourcePercent: Int?,
)

/** Pure computation engine for Desktop-style listening recap statistics. */
object RecapDetailsMath {
    private const val WINDOW_HOURS = 3

    fun of(plays: List<Play>, period: StatsPeriod, today: Long, stats: ListenStats, top: Int = 10): RecapDetails {
        val all = plays.sortedBy { it.startedMs }
        fun day(p: Play) = minOf(p.day, today)
        val rawStart = StatsMath.start(period, today)
        val own = all.filter { day(it) in rawStart..today }

        val activeDaySet = own.filter { it.heardMs > 0L }.mapTo(java.util.TreeSet()) { day(it) }
        val totalPeriodDays = when (period) {
            StatsPeriod.Week -> 7
            StatsPeriod.Month -> 30
            StatsPeriod.Year -> (today - rawStart + 1).toInt()
            StatsPeriod.All -> (stats.to - stats.from + 1).toInt()
        }.coerceAtLeast(1)

        // 7 x 24 weekday-by-hour heatmap (handles plays spanning midnight accurately)
        val heat = Array(7) { LongArray(24) }
        for (p in own) spreadWeekdayHour(p, heat, today)

        // Best 3-hour sliding window across the 24-hour clock
        val peakWindow = peakWindowOf(stats.byHour)

        // Day-by-day (or month-by-month) bars with dominant album/track artwork per bucket
        val dailyBars = buildBucketActivities(own, stats.bars, ::day)

        // Single biggest calendar day inside the selected period
        val biggestDay = own
            .groupBy { day(it) }
            .maxByOrNull { (_, list) -> list.sumOf { it.heardMs } }
            ?.let { (d, list) ->
                val (label, thumbs) = dominantSubject(list)
                DayActivity(
                    from = d,
                    to = d,
                    heardMs = list.sumOf { it.heardMs },
                    plays = list.count { it.counts },
                    topLabel = label,
                    topThumbs = thumbs,
                )
            }

        // Longest streak within this period specifically
        val countedDays = own.filter { it.counts }.mapTo(java.util.TreeSet()) { day(it) }
        val periodStreak = StatsMath.streaks(countedDays, today).second?.days ?: 0

        // Never-skipped songs: counted at least once in period AND skipped 0 times in period
        val skippedIds = own.filter { it.skipped }.mapTo(HashSet()) { it.song.id }
        val neverSkipped = StatsMath.topSongs(own.filter { it.counts && it.song.id !in skippedIds }).take(top)

        // Completion & skip ratios
        val totalEvents = own.size
        val playedToEndPercent = if (totalEvents > 0) {
            (own.count { it.ended == PlayEnd.Done } * 100.0 / totalEvents).roundToInt().coerceIn(0, 100)
        } else null
        val skippedPercent = if (totalEvents > 0) {
            (own.count { it.skipped } * 100.0 / totalEvents).roundToInt().coerceIn(0, 100)
        } else null

        // Dominant playback source context
        val withSource = own.mapNotNull { it.context?.kind?.takeIf(String::isNotBlank) }
        val topSourceEntry = withSource.groupingBy { it }.eachCount().maxByOrNull { it.value }
        val topSourceKind = topSourceEntry?.key
        val topSourcePercent = if (topSourceEntry != null && withSource.isNotEmpty()) {
            (topSourceEntry.value * 100.0 / withSource.size).roundToInt().coerceIn(0, 100)
        } else null

        return RecapDetails(
            activeDays = activeDaySet.size,
            totalPeriodDays = totalPeriodDays,
            dailyBars = dailyBars,
            neverSkipped = neverSkipped,
            heatmapMs = heat.map { it.toList() },
            peakWindow = peakWindow,
            biggestDay = biggestDay,
            periodLongestStreak = periodStreak,
            playedToEndPercent = playedToEndPercent,
            skippedPercent = skippedPercent,
            topSourceKind = topSourceKind,
            topSourcePercent = topSourcePercent,
        )
    }

    internal fun peakWindowOf(byHour: List<Long>): PeakHoursWindow? {
        if (byHour.size != 24) return null
        val total = byHour.sum()
        if (total <= 0L) return null
        var bestStart = 0
        var bestMs = -1L
        for (h in 0 until 24) {
            var sum = 0L
            for (k in 0 until WINDOW_HOURS) sum += byHour[(h + k) % 24]
            if (sum > bestMs) {
                bestMs = sum
                bestStart = h
            }
        }
        return PeakHoursWindow(
            startHour = bestStart,
            endHour = (bestStart + WINDOW_HOURS) % 24,
            heardMs = bestMs,
        )
    }

    private fun spreadWeekdayHour(p: Play, heat: Array<LongArray>, today: Long) {
        var at = p.localMs
        var left = p.heardMs
        while (left > 0L) {
            val part = minOf(left, StatsMath.HOUR_MS - Math.floorMod(at, StatsMath.HOUR_MS))
            val d = minOf(Math.floorDiv(at, StatsMath.DAY_MS), today)
            val wd = StatsMath.weekday(d)
            val hr = (Math.floorMod(at, StatsMath.DAY_MS) / StatsMath.HOUR_MS).toInt()
            heat[wd][hr] += part
            at += part
            left -= part
        }
    }

    private fun buildBucketActivities(
        own: List<Play>,
        bars: List<StatsBar>,
        day: (Play) -> Long,
    ): List<DayActivity> {
        if (bars.isEmpty()) return emptyList()
        val buckets = Array(bars.size) { ArrayList<Play>() }
        val starts = LongArray(bars.size) { bars[it].from }
        for (p in own) {
            val d = day(p)
            val idx = starts.binarySearch(d).let { if (it >= 0) it else -it - 2 }
            if (idx in buckets.indices && d <= bars[idx].to) {
                buckets[idx] += p
            }
        }
        return bars.indices.map { i ->
            val b = bars[i]
            val list = buckets[i]
            val (label, thumbs) = dominantSubject(list)
            DayActivity(
                from = b.from,
                to = b.to,
                heardMs = b.heardMs,
                plays = list.count { it.counts },
                topLabel = label,
                topThumbs = thumbs,
            )
        }
    }

    /** Picks the most-heard album in [list], falling back to the most-heard song title + artwork. */
    private fun dominantSubject(list: List<Play>): Pair<String?, List<Thumb>> {
        if (list.isEmpty()) return null to emptyList()
        val albumBest = list
            .filter { !it.song.album?.name.isNullOrBlank() }
            .groupBy { it.song.album!!.name }
            .maxByOrNull { (_, ps) -> ps.sumOf { it.heardMs } }
        if (albumBest != null) {
            val thumbs = albumBest.value.lastOrNull { it.song.thumbs.isNotEmpty() }?.song?.thumbs.orEmpty()
            return albumBest.key to thumbs
        }
        val songBest = list
            .groupBy { it.song.id }
            .maxByOrNull { (_, ps) -> ps.sumOf { it.heardMs } }
            ?.value
            ?.lastOrNull()
        return songBest?.song?.title to songBest?.song?.thumbs.orEmpty()
    }
}
