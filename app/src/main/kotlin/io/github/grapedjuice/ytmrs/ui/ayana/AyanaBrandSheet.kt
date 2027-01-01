package io.github.grapedjuice.ytmrs.ui.ayana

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.grapedjuice.ytmrs.BuildConfig
import io.github.grapedjuice.ytmrs.R
import io.github.grapedjuice.ytmrs.player.AmbientKind
import io.github.grapedjuice.ytmrs.player.AudioPipelineStatus
import io.github.grapedjuice.ytmrs.ui.AppModel
import io.github.grapedjuice.ytmrs.ui.Icons
import io.github.grapedjuice.ytmrs.ui.LocalLook
import io.github.grapedjuice.ytmrs.ui.LookStyle
import io.github.grapedjuice.ytmrs.ui.Route
import io.github.grapedjuice.ytmrs.ui.SettingsPage
import io.github.grapedjuice.ytmrs.ui.Ui
import io.github.grapedjuice.ytmrs.ui.Ytm
import io.github.grapedjuice.ytmrs.ui.sheetBottom
import io.github.grapedjuice.ytmrs.ui.tight

/**
 * Interactive Ayana Brand Hub sheet launched by tapping the Ayana logo in Home's header:
 * displays active theme & DSP telemetry, 6 one-tap feature shortcuts, and About Ayana info.
 */
@Composable
internal fun AyanaBrandSheet(
    ui: Ui,
    model: AppModel,
    style: LookStyle,
) {
    val look = LocalLook.current
    val craft = craftOf(style)
    val cardShape = RoundedCornerShape(craft.cardRadiusDp.coerceAtMost(20).dp)
    val chipShape = ayanaChipShape(style)
    val numFont = ayanaNumericFont(style)
    val pipeline by AudioPipelineStatus.info.collectAsState()
    val eqOn by model.services.playbackPrefs.eqOn.collectAsState()
    val ambient by model.services.soundPrefs.ambientKind.collectAsState()
    val ambientText = if (ambient != AmbientKind.Off) stringResource(ambientLabelRes(ambient)) else null
    val telemetry = buildList {
        if (pipeline.sampleRate > 0) add(pipeline.bitLabel) else add(stringResource(R.string.ayana_settings_audio_ready))
        if (eqOn) add("EQ")
        if (ambientText != null) add(ambientText)
    }.joinToString(" · ")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = sheetBottom()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Identity Hero Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .ayanaSurface(shape = cardShape, accented = true)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val logoShape = if (style == LookStyle.Walkman) RoundedCornerShape(12.dp) else CircleShape
            Box(
                Modifier
                    .size(54.dp)
                    .clip(logoShape)
                    .border(2.dp, Ytm.accent.copy(alpha = 0.8f), logoShape),
            ) {
                Image(
                    painterResource(R.drawable.ghost),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(
                        stringResource(R.string.app_name),
                        color = Ytm.text,
                        style = tight(20.sp, FontWeight.ExtraBold),
                        maxLines = 1,
                    )
                    Text(
                        "v${BuildConfig.VERSION_NAME}",
                        color = Ytm.accentText,
                        style = tight(10.5.sp, FontWeight.ExtraBold).copy(fontFamily = numFont),
                        modifier = Modifier
                            .clip(chipShape)
                            .background(Ytm.accentSoft)
                            .border(1.dp, Ytm.line2, chipShape)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
                Text(
                    "${stringResource(look.style.title)} · ${stringResource(craft.headerEyebrowRes)}",
                    color = Ytm.accentText,
                    style = tight(11.5.sp, FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    telemetry,
                    color = Ytm.dim,
                    style = tight(11.sp, FontWeight.Medium).copy(fontFamily = numFont),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Quick Feature Shortcuts Grid (2x3)
        Text(
            stringResource(R.string.brand_sheet_features),
            color = Ytm.dim,
            style = tight(12.sp, FontWeight.Bold),
            modifier = Modifier.padding(start = 2.dp, top = 2.dp),
        )

        val features = listOf(
            BrandFeatureItem(
                icon = DeskStandIcon,
                title = stringResource(R.string.desk_focus_short),
                detail = stringResource(R.string.brand_sheet_desk_sub),
            ) {
                ui.closeSheet()
                ui.openDeskStand()
            },
            BrandFeatureItem(
                icon = Icons.Stats,
                title = stringResource(R.string.recap_nav_label),
                detail = stringResource(R.string.brand_sheet_recap_sub),
            ) {
                ui.closeSheet()
                ui.go(Route.Stats)
            },
            BrandFeatureItem(
                icon = Icons.Disc,
                title = stringResource(R.string.set_theme),
                detail = stringResource(R.string.brand_sheet_themes_sub),
            ) {
                ui.closeSheet()
                ui.go(Route.Settings(SettingsPage.Theme))
            },
            BrandFeatureItem(
                icon = Icons.Sliders,
                title = stringResource(R.string.equalizer),
                detail = stringResource(R.string.brand_sheet_eq_sub),
            ) {
                ui.closeSheet()
                ui.go(Route.Settings(SettingsPage.Equalizer))
            },
            BrandFeatureItem(
                icon = Icons.Mic,
                title = stringResource(R.string.set_lyrics),
                detail = stringResource(R.string.brand_sheet_lyrics_sub),
            ) {
                ui.closeSheet()
                ui.go(Route.Settings(SettingsPage.Lyrics))
            },
            BrandFeatureItem(
                icon = Icons.Gauge,
                title = stringResource(R.string.nav_settings),
                detail = stringResource(R.string.brand_sheet_settings_sub),
            ) {
                ui.closeSheet()
                ui.go(Route.Settings())
            },
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (pair in features.chunked(2)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (item in pair) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 82.dp)
                                .ayanaSurface(shape = RoundedCornerShape(craft.cardRadiusDp.coerceAtMost(16).dp))
                                .clickable(onClick = item.onClick)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(30.dp)
                                    .clip(chipShape)
                                    .background(Ytm.accentSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(item.icon, contentDescription = null, tint = Ytm.accentText, modifier = Modifier.size(16.dp))
                            }
                            Text(
                                item.title,
                                color = Ytm.text,
                                style = tight(13.sp, FontWeight.ExtraBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                item.detail,
                                color = Ytm.dim,
                                fontSize = 11.sp,
                                lineHeight = 1.3.em,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // About Ayana Footer Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .ayanaSurface(shape = cardShape)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Info, contentDescription = null, tint = Ytm.accentText, modifier = Modifier.size(16.dp))
                Text(
                    stringResource(R.string.brand_sheet_about_title),
                    color = Ytm.text,
                    style = tight(14.sp, FontWeight.ExtraBold),
                )
            }
            Text(
                stringResource(R.string.brand_sheet_about_body),
                color = Ytm.dim,
                fontSize = 12.5.sp,
                lineHeight = 1.4.em,
            )
            Text(
                stringResource(R.string.ayana_fork_credit),
                color = Ytm.accentText,
                style = tight(11.5.sp, FontWeight.SemiBold),
            )
            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(chipShape)
                    .background(Ytm.accentSoft)
                    .border(1.dp, Ytm.line2, chipShape)
                    .clickable {
                        ui.closeSheet()
                        ui.go(Route.Settings(SettingsPage.About))
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    stringResource(R.string.brand_sheet_open_about),
                    color = Ytm.accentText,
                    style = tight(12.5.sp, FontWeight.ExtraBold),
                    maxLines = 1,
                )
                Spacer(Modifier.width(4.dp))
                Icon(Icons.ChevronRight, contentDescription = null, tint = Ytm.accentText, modifier = Modifier.size(15.dp))
            }
        }
    }
}

private data class BrandFeatureItem(
    val icon: ImageVector,
    val title: String,
    val detail: String,
    val onClick: () -> Unit,
)
