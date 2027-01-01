package io.github.grapedjuice.ytmrs.ui.ayana

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.grapedjuice.ytmrs.R
import io.github.grapedjuice.ytmrs.ui.LibChip
import io.github.grapedjuice.ytmrs.ui.LocalSpec
import io.github.grapedjuice.ytmrs.ui.LookStyle
import io.github.grapedjuice.ytmrs.ui.Ytm
import io.github.grapedjuice.ytmrs.ui.icon
import io.github.grapedjuice.ytmrs.ui.tight

private val LocalFolderIcon = icon(
    "local_folder",
    "M22 19a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h5l2 3h9a2 2 0 0 1 2 2z",
)

/**
 * Top 3-Tile Bento Vault Grid at the top of Library on Ayana themes:
 * Liked Songs, Local Files (MediaStore.Audio), and Personal Tags (Instant Mix + 1-tap offline download).
 */
@Composable
internal fun AyanaLibraryQuickCards(
    activeChip: LibChip,
    likedCount: Int?,
    localCount: Int,
    tagCount: Int,
    onPickLiked: () -> Unit,
    onPickLocal: () -> Unit,
    onPickTags: () -> Unit,
) {
    val style = LocalSpec.current.style
    val craft = craftOf(style)
    val numFont = ayanaNumericFont(style)
    val shape = RoundedCornerShape(craft.cardRadiusDp.coerceAtMost(16).dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        VaultBentoTile(
            icon = io.github.grapedjuice.ytmrs.ui.Icons.Heart,
            title = stringResource(R.string.lib_vault_liked),
            metric = likedCount?.toString() ?: "-",
            selected = activeChip == LibChip.Songs,
            shape = shape,
            numFont = numFont,
            modifier = Modifier.weight(1f),
            onClick = onPickLiked,
        )
        VaultBentoTile(
            icon = LocalFolderIcon,
            title = stringResource(R.string.lib_vault_local),
            metric = if (localCount > 0) localCount.toString() else stringResource(R.string.lib_vault_local_short),
            selected = activeChip == LibChip.LocalFiles,
            shape = shape,
            numFont = numFont,
            modifier = Modifier.weight(1f),
            onClick = onPickLocal,
        )
        VaultBentoTile(
            icon = TagIcon,
            title = stringResource(R.string.lib_vault_tags),
            metric = if (tagCount > 0) "#$tagCount" else stringResource(R.string.lib_vault_mix_short),
            selected = activeChip == LibChip.Tags,
            shape = shape,
            numFont = numFont,
            modifier = Modifier.weight(1f),
            onClick = onPickTags,
        )
    }
}

@Composable
private fun VaultBentoTile(
    icon: ImageVector,
    title: String,
    metric: String,
    selected: Boolean,
    shape: RoundedCornerShape,
    numFont: androidx.compose.ui.text.font.FontFamily,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val iconShape = ayanaChipShape()
    val iconBg by animateColorAsState(if (selected) Ytm.accent else Ytm.accentSoft, tween(180), label = "vaultIconBg")
    val iconFg by animateColorAsState(if (selected) Ytm.onAccent else Ytm.accentText, tween(180), label = "vaultIconFg")
    val metricFg by animateColorAsState(if (selected) Ytm.accentText else Ytm.dim, tween(180), label = "vaultMetricFg")
    val titleFg by animateColorAsState(if (selected) Ytm.accentText else Ytm.text, tween(180), label = "vaultTitleFg")
    Column(
        modifier = modifier
            .ayanaSurface(shape = shape, accented = selected)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(iconShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = iconFg,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                metric,
                color = metricFg,
                style = tight(12.sp, FontWeight.ExtraBold).copy(fontFamily = numFont),
                maxLines = 1,
                softWrap = false,
            )
        }
        Text(
            title,
            color = titleFg,
            style = tight(12.5.sp, FontWeight.ExtraBold),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
