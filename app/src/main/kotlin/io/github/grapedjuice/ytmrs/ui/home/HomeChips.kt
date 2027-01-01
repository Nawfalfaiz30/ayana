package io.github.grapedjuice.ytmrs.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import io.github.grapedjuice.ytmrs.innertube.Chip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.grapedjuice.ytmrs.ui.FilterChip
import io.github.grapedjuice.ytmrs.ui.Load
import io.github.grapedjuice.ytmrs.ui.LocalSpec
import io.github.grapedjuice.ytmrs.ui.LookStyle
import io.github.grapedjuice.ytmrs.ui.Ytm
import io.github.grapedjuice.ytmrs.ui.tokenBackground

/** The mood chips. They stay put while the feed under them changes. */
internal val chipsSection = HomeSection { feed ->
    val chips = feed.chips
    val pick = feed.pick
    // Not cascading again once shown: a mood swaps the feed under them.
    if (chips.isNotEmpty()) {
        val m = if (feed.home is Load.Ready && !feed.chipsSettled) feed.next() else Modifier
        item(key = "chips") { Box(m) { Chips(chips, onPick = pick) } }
    }
}

@Composable
private fun Chips(chips: List<Chip>, onPick: (String?) -> Unit) {
    val style = LocalSpec.current.style
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(chips) { chip ->
            if (style.isAyana) {
                val chipShape = io.github.grapedjuice.ytmrs.ui.ayana.ayanaChipShape(style)
                val labelColor by animateColorAsState(if (chip.selected) Ytm.accentText else Ytm.text, tween(180), label = "homeChipFg")
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier
                        .heightIn(min = 34.dp)
                        .then(with(io.github.grapedjuice.ytmrs.ui.ayana.AyanaCardBridge) { Modifier.framedSurface(chipShape, accented = chip.selected) })
                        .clickable { onPick(chip.params) }
                        .animateContentSize(tween(180))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AnimatedVisibility(
                        visible = chip.selected,
                        enter = fadeIn(tween(160)) + expandHorizontally(tween(160)),
                        exit = fadeOut(tween(140)) + shrinkHorizontally(tween(140)),
                    ) {
                        Box(Modifier.size(6.dp).clip(CircleShape).tokenBackground(Ytm.theme) { it.accent })
                    }
                    Text(
                        chip.title,
                        color = labelColor,
                        fontSize = 12.5.sp,
                        fontWeight = if (chip.selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
                return@items
            }
            if (style != LookStyle.Aeri) {
                FilterChip(chip.title, chip.selected) { onPick(chip.params) }
                return@items
            }
            val theme = Ytm.theme
            Box(
                Modifier.heightIn(min = 36.dp).clip(CircleShape)
                    .tokenBackground(theme) { if (chip.selected) it.chipSelBg else it.chipBg }
                    .clickable { onPick(chip.params) }
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(chip.title, color = if (chip.selected) Ytm.theme.to.chipSelFg else Ytm.text, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
