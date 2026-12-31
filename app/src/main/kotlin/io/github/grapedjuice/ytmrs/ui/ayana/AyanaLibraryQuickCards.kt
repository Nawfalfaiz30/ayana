package io.github.grapedjuice.ytmrs.ui.ayana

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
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
 * Top 2 quick-access feature cards surfaced at the top of Library on Ayana themes:
 * Local Files (MediaStore.Audio) and Personal Tags (Instant Mix + 1-tap offline download).
 */
@Composable
internal fun AyanaLibraryQuickCards(
    activeChip: LibChip,
    localCount: Int,
    tagCount: Int,
    onPickLocal: () -> Unit,
    onPickTags: () -> Unit,
) {
    val style = LocalSpec.current.style
    val shape = RoundedCornerShape(if (style == LookStyle.Walkman) 8.dp else 16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        QuickFeatureCard(
            icon = LocalFolderIcon,
            title = stringResource(R.string.lib_local_files),
            subtitle = if (localCount > 0) pluralStringResource(R.plurals.songs_count, localCount, localCount) else stringResource(R.string.lib_quick_local_sub),
            selected = activeChip == LibChip.LocalFiles,
            shape = shape,
            modifier = Modifier.weight(1f),
            onClick = onPickLocal,
        )
        QuickFeatureCard(
            icon = TagIcon,
            title = stringResource(R.string.lib_tags),
            subtitle = if (tagCount > 0) "$tagCount · ${stringResource(R.string.tag_mix_play)}" else stringResource(R.string.lib_quick_tags_sub),
            selected = activeChip == LibChip.Tags,
            shape = shape,
            modifier = Modifier.weight(1f),
            onClick = onPickTags,
        )
    }
}

@Composable
private fun QuickFeatureCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    shape: RoundedCornerShape,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val iconShape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(if (selected) Ytm.accentSoft else Ytm.surface)
            .border(1.dp, if (selected) Ytm.accent.copy(alpha = 0.65f) else Ytm.line, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(iconShape)
                .background(if (selected) Ytm.accent else Ytm.accentSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) Ytm.onAccent else Ytm.accentText,
                modifier = Modifier.size(17.dp),
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                title,
                color = if (selected) Ytm.accentText else Ytm.text,
                style = tight(13.sp, FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                subtitle,
                color = Ytm.dim,
                style = tight(10.5.sp, FontWeight.Medium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
