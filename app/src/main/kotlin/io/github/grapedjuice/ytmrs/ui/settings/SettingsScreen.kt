package io.github.grapedjuice.ytmrs.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.grapedjuice.ytmrs.BuildConfig
import io.github.grapedjuice.ytmrs.R
import io.github.grapedjuice.ytmrs.ui.AppModel
import io.github.grapedjuice.ytmrs.ui.GlassHeader
import io.github.grapedjuice.ytmrs.ui.LocalMotion
import io.github.grapedjuice.ytmrs.ui.LocalSpec
import io.github.grapedjuice.ytmrs.ui.LocalUi
import io.github.grapedjuice.ytmrs.ui.LookStyle
import io.github.grapedjuice.ytmrs.ui.PageTitle
import io.github.grapedjuice.ytmrs.ui.Route
import io.github.grapedjuice.ytmrs.ui.SettingsPage
import io.github.grapedjuice.ytmrs.ui.Ytm
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.text.style.TextOverflow
import io.github.grapedjuice.ytmrs.player.AmbientKind
import io.github.grapedjuice.ytmrs.player.AudioPipelineStatus
import io.github.grapedjuice.ytmrs.ui.Icons
import io.github.grapedjuice.ytmrs.ui.LocalLook
import io.github.grapedjuice.ytmrs.ui.ayana.ambientLabelRes
import io.github.grapedjuice.ytmrs.ui.ayana.ayanaChipShape
import io.github.grapedjuice.ytmrs.ui.ayana.ayanaNumericFont
import io.github.grapedjuice.ytmrs.ui.ayana.ayanaSurface
import io.github.grapedjuice.ytmrs.ui.ayana.craftOf
import io.github.grapedjuice.ytmrs.ui.ayana.kanjiBadge
import io.github.grapedjuice.ytmrs.ui.glass.underGlass
import io.github.grapedjuice.ytmrs.ui.headerScroll
import io.github.grapedjuice.ytmrs.ui.pageEndPadding
import io.github.grapedjuice.ytmrs.ui.statusTop
import io.github.grapedjuice.ytmrs.ui.tight

/** Settings and its pages, each a list under a header with Back. */
@Composable
fun SettingsScreen(page: SettingsPage, model: AppModel) {
    val ui = LocalUi.current
    val list = rememberLazyListState()
    val scrolled by remember { derivedStateOf { list.headerScroll() > 6f } }
    val collapsed by remember { derivedStateOf { list.headerScroll() > 60f } }
    val section = sectionOf(page)
    val title = stringResource(section?.title ?: R.string.settings)
    // Opened for one setting that a search found.
    val found = remember { model.settingFound?.takeIf { it.page == page } }
    val motion = LocalMotion.current
    LaunchedEffect(found) {
        if (found == null) return@LaunchedEffect
        model.settingFound = null
        found.show(list, motion)
    }
    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalFoundSetting provides found) {
            LazyColumn(state = list, modifier = Modifier.underGlass().fillMaxSize().imePadding(), contentPadding = pageEndPadding()) {
                item(key = "title") {
                    val style = LocalSpec.current.style
                    if (page == SettingsPage.Root && style.isAyana) {
                        val badgeShape = RoundedCornerShape(if (style == LookStyle.Walkman) 6.dp else 999.dp)
                        Row(
                            Modifier.fillMaxWidth().padding(top = statusTop() + 60.dp, end = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.weight(1f)) { PageTitle(title) }
                            Box(
                                Modifier
                                    .padding(bottom = 12.dp)
                                    .clip(badgeShape)
                                    .background(Ytm.accentSoft)
                                    .border(1.dp, Ytm.line2, badgeShape)
                                    .clickable { ui.go(Route.Settings(SettingsPage.Theme)) }
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                            ) {
                                Text(
                                    "${style.kanjiBadge} · v${BuildConfig.VERSION_NAME}",
                                    color = Ytm.accentText,
                                    style = tight(11.sp, FontWeight.Bold),
                                    maxLines = 1,
                                )
                            }
                        }
                    } else {
                        Box(Modifier.padding(top = statusTop() + 60.dp)) { PageTitle(title) }
                    }
                }
                if (page == SettingsPage.Root) rootItems(model) else section?.let { s -> item(key = page.name) { s.content(model) } }
            }
        }
        GlassHeader(title, scrolled, collapsed, onBack = { ui.nav.pop() }, onMore = null)
    }
}

private fun LazyListScope.rootItems(model: AppModel) {
    item(key = "root") {
        val find = rememberTextFieldState()
        val q = find.text.toString().trim()
        Column {
            SearchBox(find, R.string.search_settings)
            if (q.isEmpty()) Pages(model) else Hits(model, q)
        }
    }
}

/** A tip when there is one, Ayana's control dashboard + quick hub, the account, and the pages under their headings. */
@Composable
private fun Pages(model: AppModel) {
    val ui = LocalUi.current
    val style = LocalSpec.current.style
    TipCard(model)
    if (style.isAyana) {
        AyanaSettingsDashboard(model)
    }
    AccountCard(model) { accountSection.open(ui) }
    val pinned = if (style.isAyana) setOf(SettingsPage.Theme, SettingsPage.Equalizer, SettingsPage.Lyrics, SettingsPage.Playback) else emptySet()
    for ((group, rows) in sections.filter { it.shown(model) && it.page !in pinned }.groupBy { it.group }) {
        if (group == null) continue
        Group(stringResource(group)) {
            rows.forEachIndexed { i, s ->
                if (i > 0) Divider()
                NavRow(s.icon, stringResource(s.title), null, hint = s.hint(model)) { s.open(ui) }
            }
        }
    }
}

/**
 * Ayana Control Center header for Settings root:
 * replaces Aeri's plain vertical list with a theme-crafted status deck (active theme, audio pipeline,
 * one-tap Desk/Focus mode launcher) + a 2x2 Quick Hub grid for the 4 most-visited pages.
 */
@Composable
private fun AyanaSettingsDashboard(model: AppModel) {
    val ui = LocalUi.current
    val look = LocalLook.current
    val style = LocalSpec.current.style
    val craft = craftOf(style)
    val pipeline by AudioPipelineStatus.info.collectAsState()
    val eqOn by model.services.playbackPrefs.eqOn.collectAsState()
    val ambient by model.services.soundPrefs.ambientKind.collectAsState()
    val numFont = ayanaNumericFont(style)

    val cardShape = RoundedCornerShape(craft.cardRadiusDp.dp)
    val chipShape = ayanaChipShape(style)

    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Active Theme + Audio Engine Status Banner
        Row(
            Modifier
                .fillMaxWidth()
                .ayanaSurface(shape = cardShape, accented = true)
                .clickable { ui.go(Route.Settings(SettingsPage.Theme)) }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(chipShape)
                    .background(Ytm.accent),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    style.kanjiBadge,
                    color = Ytm.onAccent,
                    style = tight(14.sp, FontWeight.ExtraBold),
                    maxLines = 1,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    stringResource(craft.headerEyebrowRes),
                    color = Ytm.accentText,
                    style = tight(10.sp, FontWeight.ExtraBold).copy(fontFamily = numFont),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    stringResource(look.style.title),
                    color = Ytm.text,
                    style = tight(16.sp, FontWeight.ExtraBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val ambientText = if (ambient != AmbientKind.Off) stringResource(ambientLabelRes(ambient)) else null
                val dspParts = buildList {
                    if (pipeline.sampleRate > 0) add(pipeline.bitLabel)
                    if (eqOn) add("EQ")
                    if (ambientText != null) add(ambientText)
                }
                val subtitle = if (dspParts.isNotEmpty()) dspParts.joinToString(" · ") else stringResource(R.string.ayana_settings_audio_ready)
                Text(
                    subtitle,
                    color = Ytm.dim,
                    style = tight(11.5.sp, FontWeight.Medium).copy(fontFamily = numFont),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                Modifier
                    .clip(chipShape)
                    .background(Ytm.accentSoft)
                    .border(1.dp, Ytm.line2, chipShape)
                    .clickable {
                        ui.nav.pop()
                        ui.openDeskStand()
                    }
                    .padding(horizontal = 10.dp, vertical = 7.dp),
            ) {
                Text(
                    stringResource(R.string.desk_focus_short),
                    color = Ytm.accentText,
                    style = tight(11.sp, FontWeight.Bold),
                    maxLines = 1,
                )
            }
        }

        // 2x2 Quick Hub tiles for primary daily settings
        val hubSections = listOfNotNull(
            sectionOf(SettingsPage.Theme),
            sectionOf(SettingsPage.Equalizer),
            sectionOf(SettingsPage.Lyrics),
            sectionOf(SettingsPage.Playback),
        )
        for (pair in hubSections.chunked(2)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (s in pair) {
                    val detail = s.detail(model)
                    Column(
                        Modifier
                            .weight(1f)
                            .ayanaSurface(shape = cardShape)
                            .clickable { s.open(ui) }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(32.dp)
                                    .clip(chipShape)
                                    .background(Ytm.accentSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(s.icon, contentDescription = null, tint = Ytm.accentText, modifier = Modifier.size(17.dp))
                            }
                            Spacer(Modifier.weight(1f))
                            Icon(Icons.ChevronRight, contentDescription = null, tint = Ytm.faint, modifier = Modifier.size(16.dp))
                        }
                        Text(
                            stringResource(s.title),
                            color = Ytm.text,
                            style = tight(13.5.sp, FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (detail.isNotEmpty()) {
                            Text(
                                detail,
                                color = Ytm.dim,
                                style = tight(11.sp, FontWeight.Normal),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** What a search in Settings found: single settings, each with the page it is on, and whole pages. */
@Composable
private fun Hits(model: AppModel, q: String) {
    val ui = LocalUi.current
    val details = sections.filter { it.shown(model) }.associateWith { it.detail(model) }
    val finder = remember(details) { SettingsFinder(details.keys.toList(), settingEntries.filter { it.shown(model) }, { ui.string(it) }) { details[it].orEmpty() } }
    val hits = remember(finder, q) { finder.find(q) }
    if (hits.isEmpty()) {
        Text(stringResource(R.string.no_settings_match), color = Ytm.dim, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(30.dp))
        return
    }
    Panel(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 18.dp)) {
        hits.forEachIndexed { i, hit ->
            if (i > 0) Divider()
            val entry = hit.entry
            if (entry == null) {
                NavRow(hit.section.icon, stringResource(hit.section.title), details[hit.section]) { hit.section.open(ui) }
            } else {
                // A page's own name says nothing about where it is.
                val place = if (entry.isFor(hit.section)) details[hit.section] else listOfNotNull(sectionOf(entry.on)?.title, entry.under).map { stringResource(it) }.joinToString(" · ")
                NavRow(hit.section.icon, stringResource(entry.title), place) {
                    model.settingFound = FoundSetting(entry.page, listOfNotNull(entry.title, entry.or).map { ui.string(it) })
                    hit.section.open(ui)
                }
            }
        }
    }
}
