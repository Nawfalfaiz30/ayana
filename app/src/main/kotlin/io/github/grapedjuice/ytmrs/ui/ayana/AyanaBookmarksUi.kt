package io.github.grapedjuice.ytmrs.ui.ayana

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.grapedjuice.ytmrs.R
import io.github.grapedjuice.ytmrs.player.PlayerState
import io.github.grapedjuice.ytmrs.player.TrackBookmark
import io.github.grapedjuice.ytmrs.player.YtmServices
import io.github.grapedjuice.ytmrs.ui.Icons
import io.github.grapedjuice.ytmrs.ui.LocalSpec
import io.github.grapedjuice.ytmrs.ui.LookStyle
import io.github.grapedjuice.ytmrs.ui.SheetButton
import io.github.grapedjuice.ytmrs.ui.SheetTitle
import io.github.grapedjuice.ytmrs.ui.Ui
import io.github.grapedjuice.ytmrs.ui.Ytm
import io.github.grapedjuice.ytmrs.ui.icon
import io.github.grapedjuice.ytmrs.ui.np.PDim
import io.github.grapedjuice.ytmrs.ui.np.PText
import io.github.grapedjuice.ytmrs.ui.np.formatTime
import io.github.grapedjuice.ytmrs.ui.sheetBottom
import io.github.grapedjuice.ytmrs.ui.sheetField
import io.github.grapedjuice.ytmrs.ui.tight
import io.github.grapedjuice.ytmrs.ui.uiFont

internal val BookmarkIcon = icon(
    "bookmark",
    "M19 21l-7-5-7 5V5a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2z",
)

private val PRESET_BOOKMARK_RES = listOf(
    R.string.bm_preset_intro,
    R.string.bm_preset_chorus1,
    R.string.bm_preset_bridge,
    R.string.bm_preset_solo,
    R.string.bm_preset_chorus2,
    R.string.bm_preset_outro,
)

/**
 * Compact horizontal row of saved timestamp bookmarks right below the SeekBar in Now Playing.
 * Only shown when the current track has at least one saved bookmark, keeping empty tracks clean.
 */
@Composable
internal fun NowPlayingBookmarkStrip(
    state: PlayerState,
    ui: Ui,
    modifier: Modifier = Modifier,
) {
    val trackId = state.mediaId ?: return
    if (state.computer != null) return
    val services = YtmServices.get(LocalContext.current)
    val all by services.bookmarks.state.collectAsState()
    val marks = all[trackId].orEmpty()
    if (marks.isEmpty()) return

    val style = LocalSpec.current.style
    val chipShape = RoundedCornerShape(if (style == LookStyle.Walkman) 6.dp else 9.dp)

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(marks, key = { it.id }) { bm ->
            Row(
                modifier = Modifier
                    .clip(chipShape)
                    .background(Ytm.npChip)
                    .border(1.dp, Ytm.line2, chipShape)
                    .clickable {
                        ui.player.seekTo(bm.positionMs)
                    }
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    formatTime(bm.positionMs),
                    color = Ytm.accentText,
                    style = TextStyle(fontFamily = uiFont, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                    maxLines = 1,
                )
                Text(
                    bm.label,
                    color = PText,
                    style = tight(11.sp, FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        item(key = "add_more") {
            Row(
                modifier = Modifier
                    .clip(chipShape)
                    .background(Ytm.accentSoft)
                    .border(1.dp, Ytm.accent.copy(alpha = 0.5f), chipShape)
                    .clickable {
                        val pos = ui.player.positionMs()
                        ui.openSheet { TrackBookmarksSheet(ui, trackId, pos, state.durationMs) }
                    }
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "+ ${stringResource(R.string.bookmarks_add)}",
                    color = Ytm.accentText,
                    style = tight(11.sp, FontWeight.Bold),
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Bottom sheet to add, jump to, convert to A-B Loop, or delete saved timestamp bookmarks for [trackId].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TrackBookmarksSheet(
    ui: Ui,
    trackId: String,
    initialPositionMs: Long,
    durationMs: Long,
) {
    val context = LocalContext.current
    val services = YtmServices.get(context)
    val all by services.bookmarks.state.collectAsState()
    val marks = all[trackId].orEmpty()
    val input = rememberTextFieldState()
    val livePos = ui.player.positionMs().takeIf { it > 0L } ?: initialPositionMs

    fun saveMark(customLabel: String = input.text.toString()) {
        val pos = ui.player.positionMs().coerceAtLeast(0L)
        val saved = services.bookmarks.add(trackId, pos, customLabel)
        input.clearText()
        ui.toast(ui.string(R.string.toast_bookmark_saved, saved.label, formatTime(saved.positionMs)))
    }

    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .padding(bottom = sheetBottom()),
    ) {
        SheetTitle(stringResource(R.string.bookmarks_title))

        // Quick preset label chips
        FlowRow(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (presetRes in PRESET_BOOKMARK_RES) {
                val preset = stringResource(presetRes)
                val shape = RoundedCornerShape(999.dp)
                Box(
                    Modifier
                        .clip(shape)
                        .background(Ytm.surface)
                        .border(1.dp, Ytm.line, shape)
                        .clickable { input.setTextAndPlaceCursorAtEnd(preset) }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(preset, color = Ytm.dim, style = tight(11.5.sp, FontWeight.SemiBold))
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Input row + Save at current timestamp
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .sheetField(Ytm.corners.button(14), high = 44.dp, side = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (input.text.isEmpty()) {
                    Text(stringResource(R.string.bookmarks_label_hint), color = Ytm.faint, fontSize = 13.5.sp, maxLines = 1)
                }
                BasicTextField(
                    state = input,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    textStyle = TextStyle(fontFamily = uiFont, color = Ytm.text, fontSize = 14.sp),
                    cursorBrush = SolidColor(Ytm.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    onKeyboardAction = { saveMark() },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            SheetButton(stringResource(R.string.bookmarks_add), filled = true, enabled = true) {
                saveMark()
            }
        }

        Text(
            stringResource(R.string.bookmarks_add_here, formatTime(livePos)),
            color = Ytm.dim,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        )

        if (marks.isEmpty()) {
            Text(
                stringResource(R.string.bookmarks_empty),
                color = Ytm.dim,
                fontSize = 13.5.sp,
                lineHeight = 1.4.em,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            )
        } else {
            Spacer(Modifier.height(6.dp))
            marks.forEachIndexed { idx, bm ->
                BookmarkRow(
                    bm = bm,
                    next = marks.getOrNull(idx + 1),
                    durationMs = durationMs,
                    onJump = {
                        ui.player.seekTo(bm.positionMs)
                        ui.closeSheet()
                    },
                    onLoopToNext = { endMs ->
                        val startSec = bm.positionMs / 1000.0
                        val endSec = endMs / 1000.0
                        if (endSec >= startSec + 2.0) {
                            services.abRepeat.setRange(trackId, startSec, endSec)
                            ui.player.seekTo(bm.positionMs)
                            ui.toast(ui.string(R.string.toast_bookmark_loop, formatTime(bm.positionMs), formatTime(endMs)))
                            ui.closeSheet()
                        }
                    },
                    onDelete = {
                        services.bookmarks.remove(trackId, bm.id)
                        ui.toast(ui.string(R.string.toast_bookmark_removed))
                    },
                )
            }
        }
    }
}

@Composable
private fun BookmarkRow(
    bm: TrackBookmark,
    next: TrackBookmark?,
    durationMs: Long,
    onJump: () -> Unit,
    onLoopToNext: (Long) -> Unit,
    onDelete: () -> Unit,
) {
    val loopEndMs = next?.positionMs ?: durationMs.takeIf { it > bm.positionMs + 2000L }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Ytm.surface)
            .border(1.dp, Ytm.line, RoundedCornerShape(14.dp))
            .clickable(onClick = onJump)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            formatTime(bm.positionMs),
            color = Ytm.accentText,
            style = TextStyle(fontFamily = uiFont, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            bm.label,
            color = Ytm.text,
            style = tight(14.sp, FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (loopEndMs != null) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Ytm.accentSoft)
                    .clickable { onLoopToNext(loopEndMs) }
                    .padding(horizontal = 8.dp, vertical = 5.dp),
            ) {
                Text("A-B", color = Ytm.accentText, style = tight(11.sp, FontWeight.Bold))
            }
            Spacer(Modifier.width(6.dp))
        }
        Box(
            Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onDelete),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Close, contentDescription = stringResource(R.string.bookmarks_delete), tint = Ytm.dim, modifier = Modifier.size(16.dp))
        }
    }
}
