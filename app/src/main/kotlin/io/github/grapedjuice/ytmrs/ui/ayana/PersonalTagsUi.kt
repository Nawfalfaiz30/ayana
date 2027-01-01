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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.grapedjuice.ytmrs.R
import io.github.grapedjuice.ytmrs.innertube.Track
import io.github.grapedjuice.ytmrs.player.DownloadStatus
import io.github.grapedjuice.ytmrs.player.PersonalTagStore
import io.github.grapedjuice.ytmrs.player.PlaySource
import io.github.grapedjuice.ytmrs.player.PlayerState
import io.github.grapedjuice.ytmrs.player.SourceKind
import io.github.grapedjuice.ytmrs.player.YtmServices
import io.github.grapedjuice.ytmrs.ui.FilterChip
import io.github.grapedjuice.ytmrs.ui.Icons
import io.github.grapedjuice.ytmrs.ui.LocalSpec
import io.github.grapedjuice.ytmrs.ui.LookStyle
import io.github.grapedjuice.ytmrs.ui.MenuItem
import io.github.grapedjuice.ytmrs.ui.PillButton
import io.github.grapedjuice.ytmrs.ui.SheetButton
import io.github.grapedjuice.ytmrs.ui.SheetTitle
import io.github.grapedjuice.ytmrs.ui.SongMenuItem
import io.github.grapedjuice.ytmrs.ui.Ui
import io.github.grapedjuice.ytmrs.ui.Ytm
import io.github.grapedjuice.ytmrs.ui.home.HomeSection
import io.github.grapedjuice.ytmrs.ui.icon
import io.github.grapedjuice.ytmrs.ui.sheetBottom
import io.github.grapedjuice.ytmrs.ui.sheetField
import io.github.grapedjuice.ytmrs.ui.tight
import io.github.grapedjuice.ytmrs.ui.uiFont

internal val TagIcon = icon(
    "tag",
    "M20.59 13.41l-7.17 7.17a2 2 0 0 1-2.83 0L2 12V2h10l8.59 8.59a2 2 0 0 1 0 2.82z",
    "M7 7h.01",
)

/** Song menu action to attach/detach personal tags on any track. */
internal val tagSongMenuItem = SongMenuItem(115) { ui, track, _ ->
    val context = LocalContext.current
    val snap by YtmServices.get(context).personalTags.state.collectAsState()
    val count = snap.tagsFor(track.id).size
    val label = if (count > 0) "${stringResource(R.string.tag_song)} ($count)" else stringResource(R.string.tag_song)
    MenuItem(TagIcon, label) {
        ui.closeSheet()
        ui.openSheet { PersonalTagSheet(ui, track) }
    }
}

/** Plays a 1-tap shuffled Instant Mix for [tag]. */
internal fun playPersonalTagMix(ui: Ui, tag: String, tracks: List<Track>) {
    if (tracks.isEmpty()) {
        ui.toast(ui.string(R.string.toast_tag_mix_empty, tag))
        return
    }
    val shuffled = tracks.shuffled()
    ui.player.play(shuffled, index = 0, source = PlaySource(SourceKind.Songs, "#$tag"))
    ui.toast(ui.string(R.string.toast_tag_mix_playing, tag, shuffled.size))
}

/** Queues all non-local undownloaded songs tagged with [tag] for offline download in 1 tap. */
internal fun downloadPersonalTagTracks(ui: Ui, tag: String, tracks: List<Track>) {
    val states = ui.offline.states.value
    val pending = tracks.filter { t ->
        !t.id.startsWith("local:") && states[t.id]?.status != DownloadStatus.Done
    }
    if (pending.isEmpty()) {
        ui.toast(ui.string(R.string.toast_tag_all_downloaded, tag))
        return
    }
    ui.offline.download(pending)
    ui.toast(ui.string(R.string.toast_tag_downloading, tag, pending.size))
}

/** Bottom sheet to toggle tags on [track] and create custom tags on the spot. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PersonalTagSheet(ui: Ui, track: Track) {
    val store = YtmServices.get(LocalContext.current).personalTags
    val snap by store.state.collectAsState()
    val active = snap.tagsFor(track.id)
    val input = rememberTextFieldState()

    fun addCustomTag() {
        val name = input.text.toString().trim()
        if (name.isEmpty()) return
        store.createTag(name)
        val added = store.toggleTag(track, name)
        input.clearText()
        ui.toast(ui.string(if (added) R.string.toast_tag_added else R.string.toast_tag_removed, name))
    }

    Column(Modifier.padding(bottom = sheetBottom())) {
        SheetTitle(stringResource(R.string.tag_sheet_title))
        Text(
            stringResource(R.string.tag_sheet_subtitle),
            color = Ytm.dim,
            fontSize = 13.5.sp,
            lineHeight = 1.35.em,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 14.dp),
        )
        FlowRow(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (tag in snap.tags) {
                val on = tag in active
                val count = snap.countFor(tag)
                val label = if (count > 0) "#$tag · $count" else "#$tag"
                val custom = tag !in PersonalTagStore.DEFAULT_TAGS
                FilterChip(
                    label = label,
                    on = on,
                    end = if (custom) {
                        {
                            Icon(
                                Icons.Close,
                                contentDescription = stringResource(R.string.tag_delete),
                                tint = if (on) Ytm.chipSelFg else Ytm.dim,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable {
                                        store.deleteTag(tag)
                                        ui.toast(ui.string(R.string.toast_tag_deleted, tag))
                                    },
                            )
                        }
                    } else null,
                ) {
                    val added = store.toggleTag(track, tag)
                    ui.toast(ui.string(if (added) R.string.toast_tag_added else R.string.toast_tag_removed, tag))
                }
            }
        }
        Spacer(Modifier.height(16.dp))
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
                    Text(stringResource(R.string.tag_new_hint), color = Ytm.faint, fontSize = 14.sp, maxLines = 1)
                }
                BasicTextField(
                    state = input,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    textStyle = TextStyle(fontFamily = uiFont, color = Ytm.text, fontSize = 14.5.sp),
                    cursorBrush = SolidColor(Ytm.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    onKeyboardAction = { addCustomTag() },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            SheetButton(stringResource(R.string.tag_add), filled = true, enabled = input.text.isNotBlank()) {
                addCustomTag()
            }
        }
    }
}

/** Home horizontal section showing Personal Tag Instant Mix cards when any tracks are tagged. */
internal val personalTagMixSection = HomeSection { feed ->
    val ui = feed.ui
    item(key = "ayana_personal_tags_mix") {
        val snap by YtmServices.get(LocalContext.current).personalTags.state.collectAsState()
        val populated = remember(snap) { snap.tags.mapNotNull { t -> snap.tracksFor(t).takeIf { it.isNotEmpty() }?.let { t to it } } }
        if (populated.isEmpty()) return@item
        val style = LocalSpec.current.style
        val shape = RoundedCornerShape(if (style == LookStyle.Walkman) 8.dp else 16.dp)
        Column(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(TagIcon, contentDescription = null, tint = Ytm.accentText, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(7.dp))
                Text(
                    stringResource(R.string.home_tag_mix_title),
                    color = Ytm.text,
                    style = tight(16.sp, FontWeight.Bold),
                    modifier = Modifier.weight(1f),
                )
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(populated, key = { it.first }) { (tag, tracks) ->
                    Column(
                        modifier = Modifier
                            .width(148.dp)
                            .clip(shape)
                            .background(Ytm.surface)
                            .border(1.dp, Ytm.line2, shape)
                            .clickable { playPersonalTagMix(ui, tag, tracks) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "#$tag",
                                color = Ytm.text,
                                style = tight(13.5.sp, FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(Icons.Shuffle, contentDescription = null, tint = Ytm.accentText, modifier = Modifier.size(15.dp))
                        }
                        Text(
                            pluralStringResource(R.plurals.songs_count, tracks.size, tracks.size),
                            color = Ytm.accentText,
                            style = tight(11.5.sp, FontWeight.SemiBold),
                            maxLines = 1,
                        )
                        Text(
                            stringResource(R.string.home_tag_mix_tap),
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

/** Header & tag switcher rendered inside Library when [LibChip.Tags] is selected. */
@Composable
internal fun PersonalTagsHead(
    tags: List<String>,
    selectedTag: String?,
    counts: Map<String, Int>,
    selectedTracks: List<Track>,
    onSelectTag: (String) -> Unit,
    onPlayAll: () -> Unit,
    onShuffleMix: () -> Unit,
    onDownloadTag: (() -> Unit)? = null,
    onDeleteTag: ((String) -> Unit)? = null,
) {
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(tags, key = { it }) { tag ->
                val count = counts[tag] ?: 0
                val label = if (count > 0) "#$tag ($count)" else "#$tag"
                FilterChip(label, tag == selectedTag) { onSelectTag(tag) }
            }
        }
        val canDelete = !selectedTag.isNullOrBlank() && onDeleteTag != null && (selectedTag !in PersonalTagStore.DEFAULT_TAGS || selectedTracks.isNotEmpty())
        if (selectedTracks.isNotEmpty() || canDelete) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (selectedTracks.isNotEmpty()) {
                    item(key = "mix") { PillButton(stringResource(R.string.tag_mix_play), onClick = onShuffleMix) }
                    item(key = "play") { PillButton(stringResource(R.string.local_files_play_all), onClick = onPlayAll) }
                    if (onDownloadTag != null) {
                        item(key = "dl") { PillButton(stringResource(R.string.tag_download_all), onClick = onDownloadTag) }
                    }
                }
                if (canDelete && selectedTag != null) {
                    val isCustom = selectedTag !in PersonalTagStore.DEFAULT_TAGS
                    item(key = "del") {
                        PillButton(
                            label = stringResource(if (isCustom) R.string.tag_delete else R.string.tag_clear),
                            onClick = { onDeleteTag?.invoke(selectedTag) },
                        )
                    }
                }
            }
        }
    }
}

/** Empty-state card when a tag or the personal tag collection has no songs yet. */
internal fun LazyListScope.personalTagsEmptyItem() {
    item(key = "ayana_tags_empty") {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(TagIcon, contentDescription = null, tint = Ytm.accentText, modifier = Modifier.size(30.dp))
            Text(
                stringResource(R.string.tag_empty),
                color = Ytm.dim,
                fontSize = 14.sp,
                lineHeight = 1.45.em,
            )
        }
    }
}
