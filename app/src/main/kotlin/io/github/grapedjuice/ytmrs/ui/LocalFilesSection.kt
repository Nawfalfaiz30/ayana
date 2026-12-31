package io.github.grapedjuice.ytmrs.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import io.github.grapedjuice.ytmrs.R
import io.github.grapedjuice.ytmrs.player.local.LocalAudioStore
import io.github.grapedjuice.ytmrs.ui.material.MaterialCheckRow

internal fun localAudioPermission(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

internal fun hasLocalAudioPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, localAudioPermission()) == PackageManager.PERMISSION_GRANTED

@Composable
internal fun LocalFilesPermissionCard(onGrant: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            stringResource(R.string.local_files_title),
            color = Ytm.text,
            style = tight(18.sp, FontWeight.Bold),
        )
        Text(
            stringResource(R.string.local_files_permission),
            color = Ytm.dim,
            fontSize = 14.sp,
            lineHeight = 1.45.em,
        )
        Spacer(Modifier.height(4.dp))
        PillButton(stringResource(R.string.local_files_grant), onClick = onGrant)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LocalFilesHead(
    totalCount: Int,
    folderCount: Int,
    includedFolderCount: Int,
    scanning: Boolean,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onFolders: () -> Unit,
    onRescan: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (totalCount > 0) {
                PillButton(stringResource(R.string.local_files_play_all), onClick = onPlay)
                PillButton(stringResource(R.string.local_files_shuffle), onClick = onShuffle)
            }
            if (folderCount > 0) {
                val label = if (includedFolderCount == folderCount) {
                    stringResource(R.string.local_files_folders)
                } else {
                    stringResource(R.string.local_files_folders_count, includedFolderCount, folderCount)
                }
                PillButton(label, onClick = onFolders)
            }
            PillButton(
                stringResource(R.string.local_files_rescan),
                onClick = { if (!scanning) onRescan() },
            )
        }
    }
}

@Composable
internal fun LocalFoldersSheet(store: LocalAudioStore, ui: Ui) {
    val entries by store.allEntries.collectAsState()
    val excluded by store.excludedFolders.collectAsState()
    val folders = entries.map { it.folder }.distinct().sortedBy { it.lowercase() }
    Column(Modifier.padding(bottom = sheetBottom())) {
        Row(
            Modifier.fillMaxWidth().padding(end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BoxTitle(stringResource(R.string.local_files_folders), Modifier.weight(1f))
            if (excluded.isNotEmpty()) {
                SheetButton(stringResource(R.string.local_files_folders_all), filled = false, enabled = true) {
                    store.includeAllFolders()
                }
            }
        }
        LazyColumn {
            items(folders.size) { i ->
                val folder = folders[i]
                val count = entries.count { it.folder == folder }
                val included = folder !in excluded
                val flip: () -> Unit = { store.toggleFolder(folder) }
                if (LocalSpec.current.style == LookStyle.Material) {
                    MaterialCheckRow("$folder ($count)", included, flip)
                } else {
                    CheckRow(folder, "$count", included, flip)
                }
            }
        }
    }
}

@Composable
private fun BoxTitle(text: String, modifier: Modifier = Modifier) {
    Column(modifier) { SheetTitle(text) }
}
