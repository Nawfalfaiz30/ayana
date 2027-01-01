package io.github.grapedjuice.ytmrs.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.grapedjuice.ytmrs.R
import io.github.grapedjuice.ytmrs.ui.AppModel
import io.github.grapedjuice.ytmrs.ui.AvatarButton
import io.github.grapedjuice.ytmrs.ui.Icons
import io.github.grapedjuice.ytmrs.ui.LocalLook
import io.github.grapedjuice.ytmrs.ui.LocalSpec
import io.github.grapedjuice.ytmrs.ui.LocalUi
import io.github.grapedjuice.ytmrs.ui.LookStyle
import io.github.grapedjuice.ytmrs.ui.OfflineNotice
import io.github.grapedjuice.ytmrs.ui.Route
import io.github.grapedjuice.ytmrs.ui.SettingsPage
import io.github.grapedjuice.ytmrs.ui.Tab
import io.github.grapedjuice.ytmrs.ui.Ytm
import io.github.grapedjuice.ytmrs.ui.ayana.kanjiBadge
import io.github.grapedjuice.ytmrs.ui.lookSpacing
import io.github.grapedjuice.ytmrs.ui.lookWeight
import io.github.grapedjuice.ytmrs.ui.tight
import java.util.Calendar

/** The app's name, editorial Japanese greeting, theme badge, and account/settings button. */
internal val headerSection = HomeSection { feed ->
    val model = feed.model
    item { Header(model) }
}

/** Ayana Studio Command Deck right under Home's masthead: Resume/Shuffle, Desk & Focus Mode, and Recap. */
internal val ayanaQuickDeckSection = HomeSection { feed ->
    item(key = "ayana-studio-deck") {
        if (!LocalSpec.current.style.isAyana) return@item
        val ui = feed.ui
        val hasTrack = feed.state.mediaId != null
        val dialTracks = feed.layout?.dial.orEmpty()
        io.github.grapedjuice.ytmrs.ui.ayana.AyanaStudioQuickBar(
            hasActiveTrack = hasTrack,
            isPlaying = feed.state.isPlaying,
            onResumeOrShuffle = {
                if (hasTrack) {
                    feed.player.togglePlayPause()
                } else if (dialTracks.isNotEmpty()) {
                    val src = io.github.grapedjuice.ytmrs.player.PlaySource(
                        io.github.grapedjuice.ytmrs.player.SourceKind.Songs,
                        ui.string(R.string.speed_dial),
                    )
                    feed.player.playAll(dialTracks.shuffled(), src)
                }
            },
            onOpenFocus = { ui.openDeskStand() },
            onOpenRecap = { ui.go(Route.Stats) },
        )
    }
}

/** Says that there is no network, while there is none. */
internal val offlineSection = HomeSection { feed ->
    val ui = feed.ui
    val online by feed.online
    item(key = "offline") {
        // Downloaded songs are in the Library, which opens on them while offline.
        if (!online) OfflineNotice { ui.nav.select(Tab.Library) }
    }
}

@Composable
private fun Header(model: AppModel) {
    val ui = LocalUi.current
    val style = LocalSpec.current.style
    val look = LocalLook.current
    val refresh = stringResource(R.string.home_refresh)
    val brandDesc = stringResource(R.string.brand_sheet_open_desc)
    val greetingRes = remember { greetingForHour(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
    val greeting = stringResource(greetingRes)
    val brandShape = RoundedCornerShape(14.dp)

    Row(
        Modifier.statusBarsPadding().fillMaxWidth().heightIn(min = 58.dp).padding(start = 12.dp, end = 10.dp, top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(brandShape)
                .clickable(onClickLabel = brandDesc) {
                    ui.openSheet { io.github.grapedjuice.ytmrs.ui.ayana.AyanaBrandSheet(ui, model, style) }
                }
                .padding(horizontal = 4.dp, vertical = 4.dp)
                .semantics { customActions = listOf(CustomAccessibilityAction(refresh) { model.refreshHome() }) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Logo(style)
            Spacer(Modifier.width(11.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        stringResource(R.string.app_name),
                        color = Ytm.text,
                        fontSize = 21.sp,
                        fontWeight = lookWeight(FontWeight.ExtraBold),
                        letterSpacing = lookSpacing((-0.03).em),
                        maxLines = 1,
                    )
                    Icon(
                        Icons.ChevronDown,
                        contentDescription = null,
                        tint = Ytm.dim,
                        modifier = Modifier.size(15.dp),
                    )
                }
                Text(
                    greeting,
                    color = Ytm.accentText,
                    style = tight(12.sp, FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        if (style.isAyana) {
            val chipShape = io.github.grapedjuice.ytmrs.ui.ayana.ayanaChipShape(style)
            Row(
                modifier = Modifier
                    .clip(chipShape)
                    .background(Ytm.accentSoft)
                    .border(1.dp, Ytm.line2, chipShape)
                    .clickable { ui.go(Route.Settings(SettingsPage.Theme)) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (style == LookStyle.Sakura && look.sakuraCharacter) {
                    Image(
                        painterResource(R.drawable.ghost),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(16.dp).clip(CircleShape),
                    )
                }
                Text(style.kanjiBadge, color = Ytm.accentText, style = tight(11.5.sp, FontWeight.Bold))
            }
            Spacer(Modifier.width(6.dp))
        }
        AvatarButton(model) { ui.go(Route.Settings()) }
    }
}

private fun greetingForHour(hour: Int): Int = when (hour) {
    in 5..10 -> R.string.home_greeting_morning
    in 11..14 -> R.string.home_greeting_afternoon
    in 15..18 -> R.string.home_greeting_evening
    else -> R.string.home_greeting_night
}

/** Ayana's original character emblem in a crisp circular frame. */
@Composable
private fun Logo(style: LookStyle) {
    val shape = if (style == LookStyle.Walkman) RoundedCornerShape(9.dp) else CircleShape
    Box(
        Modifier
            .size(38.dp)
            .clip(shape)
            .border(1.5.dp, if (style.isAyana) Ytm.accent.copy(alpha = 0.75f) else Ytm.line, shape),
    ) {
        Image(
            painterResource(R.drawable.ghost),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
    }
}
