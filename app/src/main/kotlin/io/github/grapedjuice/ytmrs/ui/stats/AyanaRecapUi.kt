package io.github.grapedjuice.ytmrs.ui.stats

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.grapedjuice.ytmrs.R
import io.github.grapedjuice.ytmrs.innertube.Track
import io.github.grapedjuice.ytmrs.player.DayActivity
import io.github.grapedjuice.ytmrs.player.ListenStats
import io.github.grapedjuice.ytmrs.player.PlaySource
import io.github.grapedjuice.ytmrs.player.PlayedAlbum
import io.github.grapedjuice.ytmrs.player.PlayedArtist
import io.github.grapedjuice.ytmrs.player.Ranked
import io.github.grapedjuice.ytmrs.player.RecapDetails
import io.github.grapedjuice.ytmrs.player.SourceKind
import io.github.grapedjuice.ytmrs.ui.Cover
import io.github.grapedjuice.ytmrs.ui.Icons
import io.github.grapedjuice.ytmrs.ui.LocalMotion
import io.github.grapedjuice.ytmrs.ui.LocalSpec
import io.github.grapedjuice.ytmrs.ui.PillButton
import io.github.grapedjuice.ytmrs.ui.RowMore
import io.github.grapedjuice.ytmrs.ui.Ui
import io.github.grapedjuice.ytmrs.ui.Ytm
import io.github.grapedjuice.ytmrs.ui.ayana.ayanaCardShape
import io.github.grapedjuice.ytmrs.ui.ayana.ayanaChipShape
import io.github.grapedjuice.ytmrs.ui.ayana.ayanaNumericFont
import io.github.grapedjuice.ytmrs.ui.ayana.ayanaSurface
import io.github.grapedjuice.ytmrs.ui.ayana.craftOf
import io.github.grapedjuice.ytmrs.ui.blockPointers
import io.github.grapedjuice.ytmrs.ui.minTouchTarget
import io.github.grapedjuice.ytmrs.ui.np.formatTime
import io.github.grapedjuice.ytmrs.ui.pluralString
import io.github.grapedjuice.ytmrs.ui.routeFor
import io.github.grapedjuice.ytmrs.ui.settings.Divider
import io.github.grapedjuice.ytmrs.ui.tight
import kotlinx.coroutines.delay

/** Compact 4-equal-column Recap period switcher that stays crisp single-line even on narrow portrait phones. */
@Composable
internal fun AyanaRecapPeriodBar(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalSpec.current.style
    val craft = craftOf(style)
    val trackShape = RoundedCornerShape(if (craft.cardRadiusDp <= 12) 10.dp else 14.dp)
    val pillShape = RoundedCornerShape(if (craft.cardRadiusDp <= 12) 8.dp else 11.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .ayanaSurface(shape = trackShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        labels.forEachIndexed { i, label ->
            val active = i == selectedIndex
            val bg by animateColorAsState(if (active) Ytm.accent else Color.Transparent, tween(200), label = "recapPeriodBg")
            val fg by animateColorAsState(if (active) Ytm.onAccent else Ytm.dim, tween(200), label = "recapPeriodFg")
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 36.dp)
                    .clip(pillShape)
                    .background(bg)
                    .clickable(role = Role.Tab) { onSelect(i) }
                    .padding(horizontal = 4.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    color = fg,
                    style = tight(11.5.sp, if (active) FontWeight.ExtraBold else FontWeight.SemiBold),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/**
 * Hero summary matching Aeri Desktop's Recap header:
 * Large total time, narrative subtitle (top artist + #1 song repeat count),
 * daily average & active days, total plays & unique songs, plus Play the story / Share card buttons.
 */
@Composable
internal fun RecapHeroCard(
    stats: ListenStats,
    details: RecapDetails,
    words: StatsWords,
    onPlayStory: () -> Unit,
    onShareCard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalSpec.current.style
    val cardShape = ayanaCardShape(style)
    val chipShape = ayanaChipShape(style)
    val numFont = ayanaNumericFont(style)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
            .ayanaSurface(shape = cardShape, accented = true)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            words.time(stats.heardMs),
            color = Ytm.text,
            fontSize = 42.sp,
            lineHeight = 1.04.em,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = numFont,
            letterSpacing = (-0.035).em,
        )

        val topArtist = stats.topArtists.firstOrNull()?.item?.link?.name
        val topSong = stats.topSongs.firstOrNull()
        val narrative = when {
            topArtist != null && topSong != null -> pluralString(
                R.plurals.recap_hero_narrative,
                topSong.plays,
                topArtist,
                topSong.item.title,
                topSong.plays,
            )
            topArtist != null -> stringResource(R.string.recap_hero_narrative_artist, topArtist)
            else -> stringResource(R.string.recap_hero_narrative_plain)
        }
        Text(
            narrative,
            color = Ytm.text.copy(alpha = 0.88f),
            fontSize = 15.sp,
            lineHeight = 1.4.em,
            fontWeight = FontWeight.Medium,
        )

        Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(top = 2.dp)) {
            val dailyPart = stringResource(R.string.stats_a_day, words.time(stats.perDayMs))
            val activePart = pluralString(R.plurals.recap_active_days, details.totalPeriodDays, details.activeDays, details.totalPeriodDays)
            Text(
                "$dailyPart · $activePart",
                color = Ytm.dim,
                fontSize = 12.5.sp,
                fontFamily = numFont,
            )
            val playsText = "${words.number(stats.plays)} ${pluralString(R.plurals.stats_plays, stats.plays)}"
            val songsText = "${words.number(stats.songs)} ${pluralString(R.plurals.stats_songs, stats.songs)}"
            val changeSuffix = words.change(stats)?.let { " · $it" }.orEmpty()
            Text(
                "$playsText · $songsText$changeSuffix",
                color = Ytm.dim,
                fontSize = 12.5.sp,
                fontFamily = numFont,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .minTouchTarget()
                    .clip(chipShape)
                    .background(Ytm.accent)
                    .clickable(role = Role.Button, onClick = onPlayStory)
                    .padding(horizontal = 10.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Play, contentDescription = null, tint = Ytm.onAccent, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(R.string.recap_play_story),
                    color = Ytm.onAccent,
                    style = tight(12.5.sp, FontWeight.ExtraBold),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .minTouchTarget()
                    .clip(chipShape)
                    .background(Ytm.surface2)
                    .border(1.dp, Ytm.line2, chipShape)
                    .clickable(role = Role.Button, onClick = onShareCard)
                    .padding(horizontal = 10.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Share, contentDescription = null, tint = Ytm.text, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(R.string.recap_share_card),
                    color = Ytm.text,
                    style = tight(12.5.sp, FontWeight.Bold),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Aeri Desktop-style Top Albums collage:
 * Featured large #1 album card next to a compact 2x2 grid of #2..#5 albums.
 */
@Composable
internal fun TopAlbumsCollage(
    albums: List<Ranked<PlayedAlbum>>,
    ui: Ui,
    modifier: Modifier = Modifier,
) {
    if (albums.isEmpty()) return
    val style = LocalSpec.current.style
    val craft = craftOf(style)
    val cardShape = ayanaCardShape(style)
    val thumbShape = RoundedCornerShape((craft.cardRadiusDp - 6).coerceAtLeast(6).dp)
    val first = albums.first()
    val rest = albums.drop(1).take(4)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
            .ayanaSurface(shape = cardShape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            stringResource(R.string.stats_top_albums),
            color = Ytm.text,
            style = tight(16.sp, FontWeight.ExtraBold),
        )
        if (rest.isEmpty()) {
            val route = routeFor(first.item.link)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(thumbShape)
                    .then(if (route != null) Modifier.clickable { ui.go(route) } else Modifier)
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Cover(first.item.thumbs, 84.dp, Modifier.size(84.dp), thumbShape)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(first.item.link.name, color = Ytm.text, style = tight(16.sp, FontWeight.ExtraBold), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    val sub = listOfNotNull(
                        first.item.artist?.name,
                        pluralStringResource(R.plurals.plays_times, first.plays, first.plays),
                    ).joinToString(" · ")
                    Text(sub, color = Ytm.dim, style = tight(12.5.sp, FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                // Featured #1 album on the left (52% width)
                val firstRoute = routeFor(first.item.link)
                Column(
                    modifier = Modifier
                        .weight(1.08f)
                        .clip(thumbShape)
                        .then(if (firstRoute != null) Modifier.clickable { ui.go(firstRoute) } else Modifier),
                ) {
                    Box {
                        Cover(first.item.thumbs, 180.dp, Modifier.fillMaxWidth().aspectRatio(1f), thumbShape)
                        Box(
                            Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                                .clip(ayanaChipShape(style))
                                .background(Ytm.accent)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text("#1", color = Ytm.onAccent, style = tight(10.5.sp, FontWeight.ExtraBold))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        first.item.link.name,
                        color = Ytm.text,
                        style = tight(14.sp, FontWeight.ExtraBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val meta = listOfNotNull(
                        first.item.artist?.name,
                        pluralStringResource(R.plurals.plays_times, first.plays, first.plays),
                    ).joinToString(" · ")
                    Text(
                        meta,
                        color = Ytm.dim,
                        style = tight(11.5.sp, FontWeight.Medium),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }

                // 2x2 grid for #2..#5 on the right
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val rows = listOf(rest.take(2), rest.drop(2).take(2)).filter { it.isNotEmpty() }
                    for (row in rows) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (alb in row) {
                                val r = routeFor(alb.item.link)
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(thumbShape)
                                        .then(if (r != null) Modifier.clickable { ui.go(r) } else Modifier),
                                ) {
                                    Cover(alb.item.thumbs, 84.dp, Modifier.fillMaxWidth().aspectRatio(1f), thumbShape)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        alb.item.link.name,
                                        color = Ytm.text,
                                        style = tight(11.5.sp, FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    alb.item.artist?.name?.let { art ->
                                        Text(
                                            art,
                                            color = Ytm.dim,
                                            style = tight(10.5.sp, FontWeight.Normal),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive Day-by-Day (or Month-by-Month) vertical bar chart with embedded album covers at each
 * active bar's base and tap-to-inspect floating tooltip card, inspired by Aeri Desktop Recap.
 */
@Composable
internal fun DayByDayArtworkChart(
    title: String,
    bars: List<DayActivity>,
    words: StatsWords,
    modifier: Modifier = Modifier,
) {
    if (bars.isEmpty()) return
    val style = LocalSpec.current.style
    val cardShape = ayanaCardShape(style)
    val numFont = ayanaNumericFont(style)
    val peakIdx = remember(bars) { bars.indices.maxByOrNull { bars[it].heardMs } ?: -1 }
    var selectedIdx by remember(bars) { mutableIntStateOf(peakIdx) }
    val active = bars.getOrNull(selectedIdx)?.takeIf { it.heardMs > 0L }
    val maxMs = remember(bars) { bars.maxOfOrNull { it.heardMs }?.coerceAtLeast(1L) ?: 1L }
    val refMs = remember(maxMs) { ChartScale.line(maxMs) }
    val singleDay = remember(bars) { bars.all { it.to == it.from } }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
            .ayanaSurface(shape = cardShape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                title,
                color = Ytm.text,
                style = tight(16.sp, FontWeight.ExtraBold),
                modifier = Modifier.weight(1f),
            )
            refMs?.let {
                Text(
                    words.time(it),
                    color = Ytm.dim,
                    style = tight(11.sp, FontWeight.SemiBold).copy(fontFamily = numFont),
                )
            }
        }

        // Floating tooltip card for tapped (or peak) day with smooth crossfade
        AnimatedContent(
            targetState = active,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
            label = "recapDayTooltip",
        ) { day ->
            if (day != null) {
                val dayLabel = if (singleDay) {
                    words.weekdayAndDate(day.from)
                } else {
                    words.range(day.from, day.to)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Ytm.surface2)
                        .border(1.dp, Ytm.accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 11.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (day.topThumbs.isNotEmpty()) {
                        Cover(day.topThumbs, 40.dp, Modifier.size(40.dp), RoundedCornerShape(8.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(dayLabel, color = Ytm.dim, style = tight(11.5.sp, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                words.time(day.heardMs),
                                color = Ytm.text,
                                style = tight(15.sp, FontWeight.ExtraBold).copy(fontFamily = numFont),
                            )
                            day.topLabel?.let { subj ->
                                Text(
                                    stringResource(R.string.recap_mostly_subject, subj),
                                    color = Ytm.accentText,
                                    style = tight(12.sp, FontWeight.Medium),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bar stage: when > 12 bars (e.g. 30-day portrait view), use smooth horizontal scrollable bars (30dp each)
        // so embedded mini covers & date labels never crush into unreadable slivers on narrow portrait phones.
        val barHeight = 148.dp
        val lineColor = Ytm.line2
        val scrollableChart = bars.size > 12
        if (scrollableChart) {
            val rowState = rememberLazyListState()
            LaunchedEffect(bars, peakIdx) {
                val target = (if (peakIdx >= 0) peakIdx else bars.lastIndex).coerceIn(bars.indices)
                rowState.scrollToItem((target - 4).coerceAtLeast(0))
            }
            Box(Modifier.fillMaxWidth().height(barHeight + 22.dp)) {
                Canvas(Modifier.fillMaxWidth().height(barHeight)) {
                    val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    val midY = size.height * 0.5f
                    drawLine(lineColor.copy(alpha = 0.45f), Offset(0f, midY), Offset(size.width, midY), 1.dp.toPx(), pathEffect = dash)
                    drawLine(lineColor.copy(alpha = 0.8f), Offset(0f, size.height - 1f), Offset(size.width, size.height - 1f), 1.dp.toPx())
                }
                LazyRow(
                    state = rowState,
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    itemsIndexed(bars, key = { i, b -> "db-$i-${b.from}" }) { i, b ->
                        val fraction = if (b.heardMs <= 0L) 0f else (b.heardMs.toFloat() / maxMs.toFloat()).coerceIn(0.14f, 1f)
                        val isSel = i == selectedIdx
                        Column(
                            modifier = Modifier
                                .width(30.dp)
                                .fillMaxHeight()
                                .clickable(interactionSource = null, indication = null) {
                                    if (b.heardMs > 0L) selectedIdx = i
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(barHeight),
                                contentAlignment = Alignment.BottomCenter,
                            ) {
                                if (fraction > 0f) {
                                    val barColor = if (isSel) Ytm.accent else Ytm.accent.copy(alpha = 0.46f)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight(fraction)
                                            .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        barColor,
                                                        barColor.copy(alpha = if (isSel) 0.72f else 0.28f),
                                                    ),
                                                ),
                                            ),
                                        contentAlignment = Alignment.BottomCenter,
                                    ) {
                                        if (b.topThumbs.isNotEmpty()) {
                                            Box(
                                                Modifier
                                                    .padding(bottom = 3.dp)
                                                    .size(22.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .border(0.75.dp, Color.White.copy(alpha = if (isSel) 0.8f else 0.3f), RoundedCornerShape(4.dp)),
                                            ) {
                                                Cover(b.topThumbs, 22.dp, Modifier.fillMaxSize(), RoundedCornerShape(4.dp))
                                            }
                                        }
                                    }
                                } else {
                                    Box(
                                        Modifier
                                            .fillMaxWidth(0.55f)
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(Ytm.line.copy(alpha = 0.5f)),
                                    )
                                }
                            }
                            Spacer(Modifier.height(5.dp))
                            Text(
                                words.shortDate(b.from).substringBefore(" "),
                                color = if (isSel) Ytm.accentText else Ytm.dim,
                                style = tight(9.5.sp, if (isSel) FontWeight.ExtraBold else FontWeight.Medium).copy(fontFamily = numFont),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        } else {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(barHeight),
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    val midY = size.height * 0.5f
                    drawLine(lineColor.copy(alpha = 0.45f), Offset(0f, midY), Offset(size.width, midY), 1.dp.toPx(), pathEffect = dash)
                    drawLine(lineColor.copy(alpha = 0.8f), Offset(0f, size.height - 1f), Offset(size.width, size.height - 1f), 1.dp.toPx())
                }

                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    for (i in bars.indices) {
                        val b = bars[i]
                        val fraction = if (b.heardMs <= 0L) 0f else (b.heardMs.toFloat() / maxMs.toFloat()).coerceIn(0.14f, 1f)
                        val isSel = i == selectedIdx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(interactionSource = null, indication = null) {
                                    if (b.heardMs > 0L) selectedIdx = i
                                },
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            if (fraction > 0f) {
                                val barColor = if (isSel) Ytm.accent else Ytm.accent.copy(alpha = 0.46f)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight(fraction)
                                        .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    barColor,
                                                    barColor.copy(alpha = if (isSel) 0.72f else 0.28f),
                                                ),
                                            ),
                                        ),
                                    contentAlignment = Alignment.BottomCenter,
                                ) {
                                    if (b.topThumbs.isNotEmpty()) {
                                        val artSize = if (bars.size <= 8) 24.dp else 18.dp
                                        Box(
                                            Modifier
                                                .padding(bottom = 3.dp)
                                                .size(artSize)
                                                .clip(RoundedCornerShape(4.dp))
                                                .border(0.75.dp, Color.White.copy(alpha = if (isSel) 0.75f else 0.28f), RoundedCornerShape(4.dp)),
                                        ) {
                                            Cover(b.topThumbs, artSize, Modifier.fillMaxSize(), RoundedCornerShape(4.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Compact evenly spaced date axis labels below non-scrolling chart
            val tickCount = minOf(5, bars.size).coerceAtLeast(2)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (t in 0 until tickCount) {
                    val idx = ((bars.lastIndex) * t / (tickCount - 1).coerceAtLeast(1)).coerceIn(bars.indices)
                    val b = bars[idx]
                    Text(
                        words.shortDate(b.from),
                        color = Ytm.dim,
                        style = tight(10.5.sp, FontWeight.Medium).copy(fontFamily = numFont),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

/**
 * Horizontal Top Artists showcase matching Aeri Desktop:
 * Featured larger #1 circular avatar followed by ranked circular portraits & play counts.
 */
@Composable
internal fun TopArtistsCarousel(
    artists: List<Ranked<PlayedArtist>>,
    ui: Ui,
    modifier: Modifier = Modifier,
) {
    if (artists.isEmpty()) return
    val style = LocalSpec.current.style
    val cardShape = ayanaCardShape(style)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
            .ayanaSurface(shape = cardShape)
            .padding(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            stringResource(R.string.stats_top_artists),
            color = Ytm.text,
            style = tight(16.sp, FontWeight.ExtraBold),
            modifier = Modifier.padding(horizontal = 14.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            itemsIndexed(artists.take(12), key = { i, a -> "ta-$i-${a.item.link.name}" }) { index, ranked ->
                val isTop = index == 0
                val avatarSize = if (isTop) 96.dp else 72.dp
                val route = routeFor(ranked.item.link)
                Column(
                    modifier = Modifier
                        .width(if (isTop) 104.dp else 82.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .then(if (route != null) Modifier.clickable { ui.go(route) } else Modifier)
                        .padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            Modifier
                                .size(avatarSize)
                                .clip(CircleShape)
                                .border(
                                    width = if (isTop) 2.5.dp else 1.dp,
                                    color = if (isTop) Ytm.accent else Ytm.line2,
                                    shape = CircleShape,
                                )
                                .padding(if (isTop) 3.dp else 1.dp),
                        ) {
                            Cover(ranked.item.thumbs, avatarSize, Modifier.fillMaxSize(), CircleShape)
                        }
                        if (isTop) {
                            Box(
                                Modifier
                                    .align(Alignment.BottomEnd)
                                    .clip(CircleShape)
                                    .background(Ytm.accent)
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text("#1", color = Ytm.onAccent, style = tight(10.sp, FontWeight.ExtraBold))
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        ranked.item.link.name,
                        color = Ytm.text,
                        style = tight(if (isTop) 13.5.sp else 12.5.sp, FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        pluralStringResource(R.plurals.plays_times, ranked.plays, ranked.plays),
                        color = if (isTop) Ytm.accentText else Ytm.dim,
                        style = tight(11.sp, FontWeight.Medium),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }
    }
}

/**
 * Tabbed "Top songs | Never skipped" numbered track list matching Aeri Desktop Recap.
 */
@Composable
internal fun TabbedTopSongsCard(
    topSongs: List<Ranked<Track>>,
    neverSkipped: List<Ranked<Track>>,
    playingId: String?,
    ui: Ui,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (topSongs.isEmpty() && neverSkipped.isEmpty()) return
    val style = LocalSpec.current.style
    val motion = LocalMotion.current
    val cardShape = ayanaCardShape(style)
    val numFont = ayanaNumericFont(style)
    var tab by remember { mutableIntStateOf(0) } // 0 = Top songs, 1 = Never skipped
    val topTitle = stringResource(R.string.stats_top_songs)
    val neverTitle = stringResource(R.string.recap_never_skipped)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
            .ayanaSurface(shape = cardShape)
            .animateContentSize(animationSpec = tween(240, easing = FastOutSlowInEasing))
            .padding(top = 14.dp, bottom = 10.dp),
    ) {
        // Clean full-width 2-tab segmented switcher (never collides with "Show all" on portrait!)
        val tabShape = RoundedCornerShape(if (craftOf(style).cardRadiusDp <= 12) 8.dp else 12.dp)
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .clip(tabShape)
                .background(Ytm.surface2)
                .border(1.dp, Ytm.line, tabShape)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RecapSegmentedTab(
                label = topTitle,
                selected = tab == 0,
                shape = tabShape,
                modifier = Modifier.weight(1f),
            ) { tab = 0 }
            RecapSegmentedTab(
                label = neverTitle,
                selected = tab == 1,
                shape = tabShape,
                modifier = Modifier.weight(1f),
            ) { tab = 1 }
        }
        Spacer(Modifier.height(10.dp))

        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                if (motion.still) {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                } else {
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { (it * 0.08f * dir).toInt() } + fadeIn(tween(220)))
                        .togetherWith(slideOutHorizontally(tween(160, easing = FastOutLinearInEasing)) { (-it * 0.06f * dir).toInt() } + fadeOut(tween(150)))
                }
            },
            label = "recapSongsTabSwitch",
        ) { currentTab ->
            val activeList = if (currentTab == 0) topSongs else neverSkipped
            val limit = if (expanded) activeList.size else minOf(10, activeList.size)
            val sourceTitle = if (currentTab == 0) topTitle else neverTitle
            Column(Modifier.fillMaxWidth()) {
                if (activeList.isEmpty()) {
                    Text(
                        stringResource(R.string.recap_never_skipped_empty),
                        color = Ytm.dim,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    )
                } else {
                    for (i in 0 until limit) {
                        val r = activeList[i]
                        val isPlaying = r.item.id == playingId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 58.dp)
                                .clickable {
                                    ui.player.play(activeList.map { it.item }, i, PlaySource(SourceKind.Songs, sourceTitle))
                                }
                                .padding(start = 12.dp, end = 4.dp, top = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "${i + 1}",
                                color = if (i == 0 || isPlaying) Ytm.accentText else Ytm.dim,
                                style = tight(13.sp, FontWeight.ExtraBold).copy(fontFamily = numFont, fontFeatureSettings = "tnum"),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(24.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Cover(r.item.thumbs, 44.dp, Modifier.size(44.dp), RoundedCornerShape(10.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    r.item.title,
                                    color = if (isPlaying) Ytm.accentText else Ytm.text,
                                    style = tight(14.sp, FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val meta = listOf(
                                    r.item.artistLine,
                                    pluralStringResource(R.plurals.plays_times, r.plays, r.plays),
                                ).filter { it.isNotEmpty() }.joinToString(" · ")
                                Text(meta, color = Ytm.dim, style = tight(12.sp, FontWeight.Normal), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            r.item.duration?.takeIf { it > 0 }?.let { sec ->
                                Text(
                                    formatTime(sec * 1000L),
                                    color = Ytm.dim,
                                    style = tight(12.sp, FontWeight.Medium).copy(fontFamily = numFont, fontFeatureSettings = "tnum"),
                                    modifier = Modifier.padding(start = 8.dp),
                                )
                            }
                            RowMore { ui.openMenu(r.item) }
                        }
                    }
                    if (activeList.size > 10) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 4.dp)
                                .minTouchTarget()
                                .clip(tabShape)
                                .background(Ytm.surface2)
                                .border(1.dp, Ytm.line2, tabShape)
                                .clickable(role = Role.Button, onClick = onToggleExpand)
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                stringResource(if (expanded) R.string.stats_show_less else R.string.stats_show_all),
                                color = Ytm.accentText,
                                style = tight(12.5.sp, FontWeight.ExtraBold),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecapSegmentedTab(
    label: String,
    selected: Boolean,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(if (selected) Ytm.accent else Color.Transparent, tween(200), label = "recapSegBg")
    val fg by animateColorAsState(if (selected) Ytm.onAccent else Ytm.dim, tween(200), label = "recapSegFg")
    Box(
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(shape)
            .background(bg)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = fg,
            style = tight(12.5.sp, if (selected) FontWeight.ExtraBold else FontWeight.SemiBold),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Aeri Desktop-style "When you listen" 7x24 Mon-Sun heatmap + Insights breakdown key-value table.
 */
@Composable
internal fun WhenYouListenCard(
    details: RecapDetails,
    words: StatsWords,
    modifier: Modifier = Modifier,
) {
    val style = LocalSpec.current.style
    val cardShape = ayanaCardShape(style)
    val numFont = ayanaNumericFont(style)
    val maxCell = remember(details.heatmapMs) {
        details.heatmapMs.maxOfOrNull { row -> row.maxOrNull() ?: 0L }?.coerceAtLeast(1L) ?: 1L
    }
    var tappedCell by remember(details) { mutableIntStateOf(-1) } // wd * 24 + hr
    val accent = Ytm.accent
    val emptyCell = Ytm.surface2

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
            .ayanaSurface(shape = cardShape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.recap_when_you_listen),
                color = Ytm.text,
                style = tight(16.sp, FontWeight.ExtraBold),
                modifier = Modifier.weight(1f),
            )
            AnimatedVisibility(
                visible = tappedCell >= 0,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(140)),
            ) {
                if (tappedCell >= 0) {
                    val wd = tappedCell / 24
                    val hr = tappedCell % 24
                    val cellMs = details.heatmapMs.getOrNull(wd)?.getOrNull(hr) ?: 0L
                    Text(
                        "${words.shortWeekday(wd)} ${words.hourTick(hr)} · ${words.time(cellMs)}",
                        color = Ytm.accentText,
                        style = tight(11.5.sp, FontWeight.Bold).copy(fontFamily = numFont),
                    )
                }
            }
        }

        // 7 rows (Mon..Sun) x 24 hour cells drawn in a single lightweight Canvas
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier.width(28.dp).height(112.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                for (wd in 0 until 7) {
                    Text(
                        words.shortWeekday(wd),
                        color = Ytm.dim,
                        style = tight(10.sp, FontWeight.Medium),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val a11yDesc = stringResource(R.string.recap_when_you_listen)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .semantics { contentDescription = a11yDesc }
                        .pointerInput(details.heatmapMs) {
                            detectTapGestures { pos ->
                                val col = (pos.x / size.width * 24f).toInt().coerceIn(0, 23)
                                val row = (pos.y / size.height * 7f).toInt().coerceIn(0, 6)
                                val idx = row * 24 + col
                                tappedCell = if (tappedCell == idx) -1 else idx
                            }
                        },
                ) {
                    val gapX = 1.5.dp.toPx()
                    val gapY = 2.5.dp.toPx()
                    val cellW = ((size.width - gapX * 23) / 24f).coerceAtLeast(2f)
                    val cellH = ((size.height - gapY * 6) / 7f).coerceAtLeast(4f)
                    val rad = CornerRadius(2.5.dp.toPx())
                    for (wd in 0 until 7) {
                        val row = details.heatmapMs.getOrNull(wd) ?: continue
                        val y = wd * (cellH + gapY)
                        for (hr in 0 until 24) {
                            val v = row.getOrNull(hr) ?: 0L
                            val intensity = if (v <= 0L) 0f else (0.22f + 0.78f * (v.toFloat() / maxCell.toFloat())).coerceIn(0f, 1f)
                            val c = if (intensity <= 0f) emptyCell else lerp(emptyCell, accent, intensity)
                            val x = hr * (cellW + gapX)
                            drawRoundRect(
                                color = c,
                                topLeft = Offset(x, y),
                                size = Size(cellW, cellH),
                                cornerRadius = rad,
                            )
                        }
                    }
                }
                // Hour axis ticks
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    for (h in listOf(0, 6, 12, 18, 0)) {
                        Text(
                            words.hourTick(h),
                            color = Ytm.dim,
                            style = tight(10.sp, FontWeight.Medium).copy(fontFamily = numFont),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Insights Breakdown Key-Value Rows
        Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            details.peakWindow?.let { w ->
                BreakdownRow(
                    label = stringResource(R.string.recap_peak_hours),
                    value = words.hourRange(w.startHour, w.endHour),
                )
            }
            details.biggestDay?.let { bd ->
                Divider()
                BreakdownRow(
                    label = stringResource(R.string.recap_biggest_day),
                    value = "${words.fullDateWithYear(bd.from)} · ${words.time(bd.heardMs)}",
                )
            }
            if (details.periodLongestStreak > 0) {
                Divider()
                BreakdownRow(
                    label = stringResource(R.string.recap_longest_streak),
                    value = pluralStringResource(R.plurals.recap_days_count, details.periodLongestStreak, details.periodLongestStreak),
                )
            }
            details.playedToEndPercent?.let { pct ->
                Divider()
                BreakdownRow(
                    label = stringResource(R.string.recap_played_to_end),
                    value = "$pct%",
                )
            }
            details.skippedPercent?.let { pct ->
                Divider()
                BreakdownRow(
                    label = stringResource(R.string.recap_skipped),
                    value = "$pct%",
                )
            }
            if (details.topSourceKind != null && details.topSourcePercent != null) {
                Divider()
                BreakdownRow(
                    label = stringResource(R.string.recap_mostly_from),
                    value = "${words.sourceKindName(details.topSourceKind!!)} · ${details.topSourcePercent}%",
                )
            }
        }
    }
}

@Composable
private fun BreakdownRow(label: String, value: String) {
    val numFont = ayanaNumericFont()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            label,
            color = Ytm.dim,
            style = tight(13.sp, FontWeight.Medium),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            value,
            color = Ytm.text,
            style = tight(13.sp, FontWeight.ExtraBold).copy(fontFamily = numFont, fontFeatureSettings = "tnum"),
            textAlign = TextAlign.End,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Interactive 5-slide fullscreen Recap Story overlay ("Play the story"), auto-advancing smoothly
 * with tap-left/tap-right navigation and 1-tap share PNG export on the final slide.
 */
@Composable
internal fun RecapStoryOverlay(
    stats: ListenStats,
    details: RecapDetails,
    words: StatsWords,
    periodLabel: String,
    ui: Ui,
    onShareCard: () -> Unit,
    onDismiss: () -> Unit,
) {
    val totalSlides = 5
    var slide by remember { mutableIntStateOf(0) }
    var progress by remember { mutableFloatStateOf(0f) }
    val numFont = ayanaNumericFont()
    val style = LocalSpec.current.style
    val chipShape = ayanaChipShape(style)
    val cardShape = ayanaCardShape(style)

    BackHandler(onBack = onDismiss)

    LaunchedEffect(slide) {
        progress = 0f
        val stepMs = 45L
        val slideMs = 5_500L
        var elapsed = 0L
        while (elapsed < slideMs) {
            delay(stepMs)
            elapsed += stepMs
            progress = (elapsed.toFloat() / slideMs.toFloat()).coerceIn(0f, 1f)
        }
        if (slide < totalSlides - 1) slide++ else onDismiss()
    }

    val bg = Brush.verticalGradient(
        listOf(
            Ytm.theme.color { it.npTop },
            Ytm.theme.color { it.npMid },
            Ytm.theme.color { it.npLow },
        ),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .blockPointers()
            .background(bg)
            .pointerInput(slide) {
                detectTapGestures { pos ->
                    if (pos.x < size.width * 0.32f) {
                        if (slide > 0) slide--
                    } else {
                        if (slide < totalSlides - 1) slide++ else onDismiss()
                    }
                }
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            // Segmented story progress bars
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                for (i in 0 until totalSlides) {
                    val fill = when {
                        i < slide -> 1f
                        i == slide -> progress
                        else -> 0f
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .height(3.5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White.copy(alpha = 0.24f)),
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(fill)
                                .fillMaxHeight()
                                .background(Ytm.accent),
                        )
                    }
                }
            }

            // Top bar: period label + close button
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.recap_story_banner, periodLabel.uppercase()),
                    color = Ytm.accentText,
                    style = tight(11.5.sp, FontWeight.ExtraBold).copy(fontFamily = numFont),
                    modifier = Modifier.weight(1f),
                )
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Ytm.npChip)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Close, contentDescription = stringResource(R.string.close), tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }

            // Active slide body with smooth directional transition
            val storyMotion = LocalMotion.current
            AnimatedContent(
                targetState = slide,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
                transitionSpec = {
                    if (storyMotion.still) {
                        fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                    } else {
                        val dir = if (targetState >= initialState) 1 else -1
                        (slideInHorizontally(spring(dampingRatio = 0.88f, stiffness = 400f)) { (it * 0.10f * dir).toInt() } +
                            fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                            scaleIn(initialScale = 0.96f, animationSpec = tween(260)))
                            .togetherWith(
                                slideOutHorizontally(tween(190, easing = FastOutLinearInEasing)) { (-it * 0.08f * dir).toInt() } +
                                    fadeOut(tween(170)) +
                                    scaleOut(targetScale = 0.96f, animationSpec = tween(170)),
                            )
                    }
                },
                label = "recapStorySlide",
            ) { currentSlide ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    when (currentSlide) {
                    0 -> {
                        // Slide 1: Total music time
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(stringResource(R.string.recap_story_total_kicker), color = Ytm.accentText, style = tight(13.sp, FontWeight.Bold))
                            Text(
                                words.time(stats.heardMs),
                                color = Color.White,
                                fontSize = 54.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = numFont,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                pluralString(R.plurals.recap_active_days, details.totalPeriodDays, details.activeDays, details.totalPeriodDays),
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 15.sp,
                                textAlign = TextAlign.Center,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(top = 12.dp)) {
                                StoryMetricPill(words.number(stats.plays), pluralString(R.plurals.stats_plays, stats.plays))
                                StoryMetricPill(words.number(stats.songs), pluralString(R.plurals.stats_songs, stats.songs))
                                StoryMetricPill(words.number(stats.artists), pluralString(R.plurals.stats_artists, stats.artists))
                            }
                        }
                    }

                    1 -> {
                        // Slide 2: Top Artist
                        val topArtist = stats.topArtists.firstOrNull()
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text(stringResource(R.string.recap_top_artist), color = Ytm.accentText, style = tight(13.sp, FontWeight.Bold))
                            if (topArtist != null) {
                                Box(
                                    Modifier
                                        .size(164.dp)
                                        .clip(CircleShape)
                                        .border(3.dp, Ytm.accent, CircleShape)
                                        .padding(4.dp),
                                ) {
                                    Cover(topArtist.item.thumbs, 164.dp, Modifier.fillMaxSize(), CircleShape)
                                }
                                Text(
                                    topArtist.item.link.name,
                                    color = Color.White,
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    words.playsAndTime(topArtist.plays, topArtist.heardMs),
                                    color = Color.White.copy(alpha = 0.78f),
                                    fontSize = 15.sp,
                                    fontFamily = numFont,
                                )
                            } else {
                                Text(stringResource(R.string.no_stats_yet), color = Color.White.copy(alpha = 0.75f))
                            }
                        }
                    }

                    2 -> {
                        // Slide 3: #1 Song on repeat
                        val topSong = stats.topSongs.firstOrNull()
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text(stringResource(R.string.recap_top_song), color = Ytm.accentText, style = tight(13.sp, FontWeight.Bold))
                            if (topSong != null) {
                                Cover(topSong.item.thumbs, 184.dp, Modifier.size(184.dp), cardShape)
                                Text(
                                    topSong.item.title,
                                    color = Color.White,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "${topSong.item.artistLine} · ${words.playsAndTime(topSong.plays, topSong.heardMs)}",
                                    color = Color.White.copy(alpha = 0.78f),
                                    fontSize = 14.sp,
                                    textAlign = TextAlign.Center,
                                )
                                Row(
                                    Modifier
                                        .clip(chipShape)
                                        .background(Ytm.accent)
                                        .clickable {
                                            ui.player.play(topSong.item)
                                            onDismiss()
                                        }
                                        .padding(horizontal = 18.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                ) {
                                    Icon(Icons.Play, contentDescription = null, tint = Ytm.onAccent, modifier = Modifier.size(16.dp))
                                    Text(stringResource(R.string.play), color = Ytm.onAccent, style = tight(13.5.sp, FontWeight.ExtraBold))
                                }
                            } else {
                                Text(stringResource(R.string.no_stats_yet), color = Color.White.copy(alpha = 0.75f))
                            }
                        }
                    }

                    3 -> {
                        // Slide 4: Rhythm, Peak Hours & Streak
                        val topAlb = stats.topAlbums.firstOrNull()
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text(stringResource(R.string.recap_story_rhythm_kicker), color = Ytm.accentText, style = tight(13.sp, FontWeight.Bold))
                            if (topAlb != null) {
                                Cover(topAlb.item.thumbs, 132.dp, Modifier.size(132.dp), cardShape)
                                Text(topAlb.item.link.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, maxLines = 2)
                            }
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(cardShape)
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                details.peakWindow?.let { w ->
                                    StoryFactRow(stringResource(R.string.recap_peak_hours), words.hourRange(w.startHour, w.endHour))
                                }
                                if (details.periodLongestStreak > 0) {
                                    StoryFactRow(
                                        stringResource(R.string.recap_longest_streak),
                                        pluralStringResource(R.plurals.recap_days_count, details.periodLongestStreak, details.periodLongestStreak),
                                    )
                                }
                                details.playedToEndPercent?.let { pct ->
                                    StoryFactRow(stringResource(R.string.recap_played_to_end), "$pct%")
                                }
                                details.skippedPercent?.let { pct ->
                                    StoryFactRow(stringResource(R.string.recap_skipped), "$pct%")
                                }
                            }
                        }
                    }

                    else -> {
                        // Slide 5: Final Summary + Share CTA
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text(stringResource(R.string.recap_story_end_kicker), color = Ytm.accentText, style = tight(13.sp, FontWeight.Bold))
                            Text(
                                words.time(stats.heardMs),
                                color = Color.White,
                                fontSize = 44.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = numFont,
                            )
                            stats.topArtists.firstOrNull()?.let { a ->
                                Text(
                                    stringResource(R.string.mini_recap_top_artist, a.item.link.name),
                                    color = Color.White.copy(alpha = 0.84f),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                Modifier
                                    .clip(chipShape)
                                    .background(Ytm.accent)
                                    .clickable {
                                        onDismiss()
                                        onShareCard()
                                    }
                                    .padding(horizontal = 22.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Share, contentDescription = null, tint = Ytm.onAccent, modifier = Modifier.size(17.dp))
                                Text(stringResource(R.string.recap_share_card), color = Ytm.onAccent, style = tight(14.sp, FontWeight.ExtraBold))
                            }
                        }
                    }
                }
                }
            }

            Text(
                stringResource(R.string.recap_story_tap_hint),
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 11.5.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            )
        }
    }
}

@Composable
private fun StoryMetricPill(value: String, label: String) {
    val numFont = ayanaNumericFont()
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.10f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, color = Color.White, style = tight(18.sp, FontWeight.ExtraBold).copy(fontFamily = numFont))
        Text(label, color = Color.White.copy(alpha = 0.72f), style = tight(11.sp, FontWeight.Medium))
    }
}

@Composable
private fun StoryFactRow(label: String, value: String) {
    val numFont = ayanaNumericFont()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White.copy(alpha = 0.72f), style = tight(13.sp, FontWeight.Medium), modifier = Modifier.weight(1f))
        Text(value, color = Color.White, style = tight(14.sp, FontWeight.ExtraBold).copy(fontFamily = numFont))
    }
}
