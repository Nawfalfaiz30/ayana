package io.github.grapedjuice.ytmrs.ui.ayana

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.grapedjuice.ytmrs.R
import io.github.grapedjuice.ytmrs.innertube.Card
import io.github.grapedjuice.ytmrs.innertube.coverUrl
import io.github.grapedjuice.ytmrs.ui.Cover
import io.github.grapedjuice.ytmrs.ui.CoverPx
import io.github.grapedjuice.ytmrs.ui.CoverSpot
import io.github.grapedjuice.ytmrs.ui.Icons
import io.github.grapedjuice.ytmrs.ui.LocalSpec
import io.github.grapedjuice.ytmrs.ui.Origin
import io.github.grapedjuice.ytmrs.ui.Ytm
import io.github.grapedjuice.ytmrs.ui.cardLine
import io.github.grapedjuice.ytmrs.ui.coverPx
import io.github.grapedjuice.ytmrs.ui.distinctKeys
import io.github.grapedjuice.ytmrs.ui.icon
import io.github.grapedjuice.ytmrs.ui.listKey
import io.github.grapedjuice.ytmrs.ui.tight

private val FocusClockIcon = icon(
    "ayana_focus_clock",
    "M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20z",
    "M12 6v6l4 2",
)

/**
 * Ayana v2.4.0 Editorial Studio Command Deck placed directly under the Home header:
 * Gives 1-tap access to Resume/Shuffle, Desk & Focus Mode, and On-Device Recap with Japanese catalog tags.
 */
@Composable
internal fun AyanaStudioQuickBar(
    hasActiveTrack: Boolean,
    isPlaying: Boolean,
    onResumeOrShuffle: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenRecap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalSpec.current.style
    val craft = craftOf(style)
    val shape = RoundedCornerShape(craft.cardRadiusDp.coerceAtMost(16).dp)
    val numFont = ayanaNumericFont(style)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StudioCommandTile(
            kanji = "再生",
            label = stringResource(if (hasActiveTrack) R.string.home_deck_resume else R.string.home_shuffle_short),
            icon = if (hasActiveTrack) Icons.Play else Icons.Shuffle,
            accented = isPlaying,
            shape = shape,
            numFont = numFont,
            modifier = Modifier.weight(1f),
            onClick = onResumeOrShuffle,
        )
        StudioCommandTile(
            kanji = "集中",
            label = stringResource(R.string.home_deck_focus),
            icon = FocusClockIcon,
            accented = false,
            shape = shape,
            numFont = numFont,
            modifier = Modifier.weight(1f),
            onClick = onOpenFocus,
        )
        StudioCommandTile(
            kanji = "回顧",
            label = stringResource(R.string.home_deck_recap),
            icon = Icons.Stats,
            accented = false,
            shape = shape,
            numFont = numFont,
            modifier = Modifier.weight(1f),
            onClick = onOpenRecap,
        )
    }
}

@Composable
private fun StudioCommandTile(
    kanji: String,
    label: String,
    icon: ImageVector,
    accented: Boolean,
    shape: RoundedCornerShape,
    numFont: androidx.compose.ui.text.font.FontFamily,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val chipShape = ayanaChipShape()
    val badgeBg by animateColorAsState(if (accented) Ytm.accent else Ytm.accentSoft, tween(180), label = "cmdBadgeBg")
    val badgeFg by animateColorAsState(if (accented) Ytm.onAccent else Ytm.accentText, tween(180), label = "cmdBadgeFg")
    Column(
        modifier = modifier
            .heightIn(min = 66.dp)
            .ayanaSurface(shape = shape, accented = accented)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                Modifier
                    .size(26.dp)
                    .clip(chipShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = badgeFg,
                    modifier = Modifier.size(13.dp),
                )
            }
            Text(
                kanji,
                color = Ytm.accentText,
                style = tight(10.sp, FontWeight.ExtraBold, 0.06.em).copy(fontFamily = numFont),
                maxLines = 1,
                softWrap = false,
            )
        }
        Text(
            label,
            color = Ytm.text,
            style = tight(12.5.sp, FontWeight.ExtraBold),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Editorial Home shelf dispatcher: alternates 3 structurally distinct Japanese magazine / record-deck layouts
 * instead of repeating identical YouTube-style square horizontal carousels.
 */
@Composable
internal fun AyanaEditorialShelf(
    cards: List<Card>,
    variant: Int,
    onLongPress: (Card) -> Unit,
    onOpen: (Card, Origin?) -> Unit,
) {
    if (cards.isEmpty()) return
    // Artist-only shelves always get the dedicated horizontal artist studio capsule deck.
    if (cards.all { it.round }) {
        AyanaArtistStudioStrip(cards = cards, onLongPress = onLongPress, onOpen = onOpen)
        return
    }
    when (variant % 3) {
        0 -> AyanaSpotlightShelf(cards = cards, onLongPress = onLongPress, onOpen = onOpen)
        1 -> AyanaObiCaseShelf(cards = cards, onLongPress = onLongPress, onOpen = onOpen)
        else -> AyanaEditorialGridShelf(cards = cards, onLongPress = onLongPress, onOpen = onOpen)
    }
}

/**
 * Variant 0 — Bento Magazine Spotlight + Stacked Ranked Queue:
 * Featured #01 large poster on the left paired with 3 crisp numbered horizontal tracks/albums on the right,
 * plus a compact horizontal strip below for overflow items (#05+).
 */
@Composable
internal fun AyanaSpotlightShelf(
    cards: List<Card>,
    onLongPress: (Card) -> Unit,
    onOpen: (Card, Origin?) -> Unit,
) {
    if (cards.isEmpty()) return
    val style = LocalSpec.current.style
    val craft = craftOf(style)
    val numFont = ayanaNumericFont(style)
    val radiusDp = craft.cardRadiusDp.coerceAtMost(20)
    val cardShape = Ytm.corners.card(radiusDp)
    val thumbShape = RoundedCornerShape((radiusDp - 6).coerceAtLeast(5).dp)
    val corners = Ytm.corners
    val first = cards.first()
    val side = cards.drop(1).take(3)
    val rest = cards.drop(4).take(10)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            // Left Featured #01 Poster Card
            val spot = remember(first.target.listKey) { CoverSpot() }
            val px = coverPx(180.dp)
            val cornerScale = corners.card
            Column(
                modifier = Modifier
                    .weight(if (side.isEmpty()) 1f else 0.96f)
                    .ayanaSurface(shape = cardShape, accented = true)
                    .combinedClickable(onLongClick = { onLongPress(first) }) {
                        onOpen(first, Origin(spot.box(), coverUrl(first.thumbs, px), radiusDp.toFloat() * cornerScale))
                    }
                    .padding(9.dp),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.02f)
                        .clip(thumbShape)
                        .onPlaced { spot.at = it },
                ) {
                    CoverPx(first.thumbs, px, Modifier.fillMaxSize(), thumbShape)
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.45f to Color.Transparent,
                                    1f to Color.Black.copy(alpha = 0.52f),
                                ),
                            ),
                    )
                    // Catalog index tag top-left
                    Box(
                        Modifier
                            .align(Alignment.TopStart)
                            .padding(7.dp)
                            .clip(ayanaChipShape(style))
                            .background(Color.Black.copy(alpha = 0.68f))
                            .border(0.75.dp, Ytm.accent.copy(alpha = 0.7f), ayanaChipShape(style))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text(
                            "01 · ${stringResource(R.string.home_featured_badge)}",
                            color = Color.White,
                            style = tight(9.sp, FontWeight.ExtraBold, 0.06.em).copy(fontFamily = numFont),
                            maxLines = 1,
                        )
                    }
                    // Floating play circle bottom-right
                    Box(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .padding(7.dp)
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Ytm.accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Play, contentDescription = null, tint = Ytm.onAccent, modifier = Modifier.size(14.dp))
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    first.title,
                    color = Ytm.text,
                    style = tight(13.5.sp, FontWeight.ExtraBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val sub = cardLine(first, withKind = false)
                if (sub.isNotEmpty()) {
                    Text(
                        sub,
                        color = Ytm.dim,
                        style = tight(11.sp, FontWeight.Medium),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }

            // Right Stacked Ranked Cards (#02, #03, #04)
            if (side.isNotEmpty()) {
                Column(
                    modifier = Modifier.weight(1.04f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    side.forEachIndexed { idx, c ->
                        val sSpot = remember(c.target.listKey) { CoverSpot() }
                        val sPx = coverPx(52.dp)
                        val miniShape = RoundedCornerShape((radiusDp - 8).coerceAtLeast(5).dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .ayanaSurface(shape = RoundedCornerShape(craft.cardRadiusDp.coerceAtMost(14).dp))
                                .combinedClickable(onLongClick = { onLongPress(c) }) {
                                    val o = if (c.round) null else Origin(sSpot.box(), coverUrl(c.thumbs, sPx), 10f)
                                    onOpen(c, o)
                                }
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CoverPx(
                                c.thumbs,
                                sPx,
                                Modifier.size(48.dp).onPlaced { sSpot.at = it },
                                if (c.round) CircleShape else miniShape,
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "0${idx + 2}",
                                    color = Ytm.accentText,
                                    style = tight(9.5.sp, FontWeight.ExtraBold).copy(fontFamily = numFont),
                                    maxLines = 1,
                                )
                                Text(
                                    c.title,
                                    color = Ytm.text,
                                    style = tight(12.sp, FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val detail = cardLine(c, withKind = false)
                                if (detail.isNotEmpty()) {
                                    Text(
                                        detail,
                                        color = Ytm.dim,
                                        style = tight(10.5.sp, FontWeight.Normal),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Compact overflow horizontal mini-ribbon for remaining cards (#05+)
        if (rest.isNotEmpty()) {
            val keys = remember(rest) { distinctKeys(rest) { it.target.listKey } }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(rest, key = { i, _ -> "sp-${keys[i]}" }) { i, c ->
                    val miniShape = RoundedCornerShape(craft.cardRadiusDp.coerceAtMost(14).dp)
                    Row(
                        modifier = Modifier
                            .width(196.dp)
                            .ayanaSurface(shape = miniShape)
                            .combinedClickable(onLongClick = { onLongPress(c) }) { onOpen(c, null) }
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        Cover(
                            c.thumbs,
                            38.dp,
                            Modifier.size(38.dp),
                            if (c.round) CircleShape else RoundedCornerShape(8.dp),
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                c.title,
                                color = Ytm.text,
                                style = tight(12.sp, FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val line = cardLine(c, withKind = false)
                            if (line.isNotEmpty()) {
                                Text(
                                    line,
                                    color = Ytm.dim,
                                    style = tight(10.5.sp, FontWeight.Normal),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Variant 1 — Japanese CD Obi-Case Horizontal Rack:
 * Wide rectangular cards (256dp x 94dp) featuring a colored left vertical Obi stripe, crisp square jacket,
 * monospace catalog index (A-01, A-02...), 2-line title, and artist line.
 */
@Composable
internal fun AyanaObiCaseShelf(
    cards: List<Card>,
    onLongPress: (Card) -> Unit,
    onOpen: (Card, Origin?) -> Unit,
) {
    if (cards.isEmpty()) return
    val style = LocalSpec.current.style
    val craft = craftOf(style)
    val numFont = ayanaNumericFont(style)
    val radiusDp = craft.cardRadiusDp.coerceAtMost(18)
    val cardShape = Ytm.corners.card(radiusDp)
    val thumbShape = RoundedCornerShape((radiusDp - 8).coerceAtLeast(4).dp)
    val keys = remember(cards) { distinctKeys(cards) { it.target.listKey } }

    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        itemsIndexed(cards, key = { i, _ -> "obi-${keys[i]}" }) { index, c ->
            val spot = remember(c.target.listKey) { CoverSpot() }
            val px = coverPx(76.dp)
            Row(
                modifier = Modifier
                    .width(258.dp)
                    .height(94.dp)
                    .ayanaSurface(shape = cardShape)
                    .combinedClickable(onLongClick = { onLongPress(c) }) {
                        val o = if (c.round) null else Origin(spot.box(), coverUrl(c.thumbs, px), 10f)
                        onOpen(c, o)
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Signature Japanese vertical Obi color spine
                Box(
                    Modifier
                        .width(6.dp)
                        .fillMaxHeight()
                        .background(if (index == 0) Ytm.accent else Ytm.accent.copy(alpha = 0.48f)),
                )
                Spacer(Modifier.width(9.dp))
                CoverPx(
                    c.thumbs,
                    px,
                    Modifier.size(72.dp).onPlaced { spot.at = it },
                    if (c.round) CircleShape else thumbShape,
                )
                Spacer(Modifier.width(11.dp))
                Column(
                    Modifier
                        .weight(1f)
                        .padding(end = 10.dp, top = 8.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        stringResource(R.string.home_obi_disc_index, index + 1),
                        color = Ytm.accentText,
                        style = tight(9.5.sp, FontWeight.ExtraBold, 0.08.em).copy(fontFamily = numFont),
                        maxLines = 1,
                    )
                    Text(
                        c.title,
                        color = Ytm.text,
                        style = tight(13.5.sp, FontWeight.ExtraBold),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val line = cardLine(c, withKind = false)
                    if (line.isNotEmpty()) {
                        Text(
                            line,
                            color = Ytm.dim,
                            style = tight(11.sp, FontWeight.Normal),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Variant 2 — Edge-to-Edge 2-Column Editorial Record Grid (2x2 Bento):
 * Breaks horizontal carousel fatigue with crisp framed sleeves in 2 columns, plus a slim horizontal tail if > 4 items.
 */
@Composable
internal fun AyanaEditorialGridShelf(
    cards: List<Card>,
    onLongPress: (Card) -> Unit,
    onOpen: (Card, Origin?) -> Unit,
) {
    if (cards.isEmpty()) return
    val style = LocalSpec.current.style
    val craft = craftOf(style)
    val numFont = ayanaNumericFont(style)
    val radiusDp = craft.cardRadiusDp.coerceAtMost(18)
    val cardShape = Ytm.corners.card(radiusDp)
    val thumbShape = RoundedCornerShape((radiusDp - 6).coerceAtLeast(5).dp)
    val corners = Ytm.corners
    val gridItems = cards.take(4)
    val tail = cards.drop(4).take(8)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            for (row in gridItems.chunked(2)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (c in row) {
                        val spot = remember(c.target.listKey) { CoverSpot() }
                        val px = coverPx(160.dp)
                        val cornerScale = corners.card
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .ayanaSurface(shape = cardShape)
                                .combinedClickable(onLongClick = { onLongPress(c) }) {
                                    val o = if (c.round) null else Origin(spot.box(), coverUrl(c.thumbs, px), radiusDp.toFloat() * cornerScale)
                                    onOpen(c, o)
                                }
                                .padding(9.dp),
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1.16f)
                                    .clip(if (c.round) CircleShape else thumbShape)
                                    .onPlaced { spot.at = it },
                            ) {
                                CoverPx(c.thumbs, px, Modifier.fillMaxSize(), if (c.round) CircleShape else thumbShape)
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(Modifier.size(width = 12.dp, height = 2.dp).clip(RoundedCornerShape(999.dp)).background(Ytm.accent))
                                Text(
                                    c.title,
                                    color = Ytm.text,
                                    style = tight(13.sp, FontWeight.ExtraBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            val line = cardLine(c, withKind = false)
                            if (line.isNotEmpty()) {
                                Text(
                                    line,
                                    color = Ytm.dim,
                                    style = tight(11.sp, FontWeight.Normal),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        if (tail.isNotEmpty()) {
            val keys = remember(tail) { distinctKeys(tail) { it.target.listKey } }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(tail, key = { i, _ -> "gt-${keys[i]}" }) { i, c ->
                    Row(
                        modifier = Modifier
                            .width(184.dp)
                            .ayanaSurface(shape = RoundedCornerShape(craft.cardRadiusDp.coerceAtMost(14).dp))
                            .combinedClickable(onLongClick = { onLongPress(c) }) { onOpen(c, null) }
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Cover(c.thumbs, 36.dp, Modifier.size(36.dp), if (c.round) CircleShape else RoundedCornerShape(7.dp))
                        Column(Modifier.weight(1f)) {
                            Text(c.title, color = Ytm.text, style = tight(12.sp, FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val line = cardLine(c, withKind = false)
                            if (line.isNotEmpty()) {
                                Text(
                                    line,
                                    color = Ytm.dim,
                                    style = tight(10.5.sp, FontWeight.Normal).copy(fontFamily = numFont),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Horizontal Artist Studio Capsule Deck (replaces plain floating artist circles):
 * 2-row staggered horizontal capsules with framed circular portrait, bold name, and subtle chevron.
 */
@Composable
internal fun AyanaArtistStudioStrip(
    cards: List<Card>,
    onLongPress: (Card) -> Unit,
    onOpen: (Card, Origin?) -> Unit,
) {
    if (cards.isEmpty()) return
    val style = LocalSpec.current.style
    val chipShape = ayanaChipShape(style)
    val pairs = remember(cards) { cards.chunked(2) }

    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        itemsIndexed(pairs, key = { i, pair -> "ar-$i-${pair.first().target.listKey}" }) { _, pair ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (c in pair) {
                    Row(
                        modifier = Modifier
                            .width(196.dp)
                            .ayanaSurface(shape = chipShape)
                            .combinedClickable(onLongClick = { onLongPress(c) }) { onOpen(c, null) }
                            .padding(start = 7.dp, end = 12.dp, top = 7.dp, bottom = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, Ytm.accent.copy(alpha = 0.6f), CircleShape)
                                .padding(2.dp),
                        ) {
                            Cover(c.thumbs, 40.dp, Modifier.fillMaxSize(), CircleShape)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                c.title,
                                color = Ytm.text,
                                style = tight(13.sp, FontWeight.ExtraBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                stringResource(R.string.kind_artist),
                                color = Ytm.dim,
                                style = tight(10.5.sp, FontWeight.Medium),
                                maxLines = 1,
                            )
                        }
                        Icon(Icons.ChevronRight, contentDescription = null, tint = Ytm.accentText, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}
