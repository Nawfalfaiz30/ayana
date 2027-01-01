package io.github.grapedjuice.ytmrs.player.local

import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.core.content.edit
import io.github.grapedjuice.ytmrs.innertube.Link
import io.github.grapedjuice.ytmrs.innertube.Thumb
import io.github.grapedjuice.ytmrs.innertube.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

/** Prefix and URI helpers for local device audio items stored in MediaStore. */
object LocalAudioIds {
    const val PREFIX = "local:"
    private const val ALBUM_ART_BASE = "content://media/external/audio/albumart"

    fun isLocal(id: String?): Boolean = id != null && id.startsWith(PREFIX) && decode(id) != null

    fun encode(mediaStoreId: Long): String = "$PREFIX$mediaStoreId"

    fun decode(id: String): Long? =
        if (id.startsWith(PREFIX)) id.removePrefix(PREFIX).toLongOrNull()?.takeIf { it > 0L } else null

    fun contentUri(id: String): Uri? = decode(id)?.let {
        ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, it)
    }

    fun albumArtUri(albumId: Long): Uri? =
        if (albumId > 0L) ContentUris.withAppendedId(Uri.parse(ALBUM_ART_BASE), albumId) else null
}

/** One scanned audio file from device storage. */
data class LocalAudioEntry(
    val track: Track,
    val folder: String,
    val contentUri: Uri,
    val filePath: String?,
)

/**
 * Scans device audio via [MediaStore.Audio] and keeps folder inclusion filters in SharedPreferences.
 * Isolated from YouTube Music networking so local playback runs 100% offline through Media3.
 */
class LocalAudioStore(context: Context) {
    private val app = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefs by lazy { app.getSharedPreferences("local_audio", Context.MODE_PRIVATE) }

    private val _allEntries = MutableStateFlow<List<LocalAudioEntry>>(emptyList())
    private val _excludedFolders = MutableStateFlow<Set<String>>(emptySet())
    private val _scanning = MutableStateFlow(false)
    private val _scanned = MutableStateFlow(false)
    private val observing = AtomicBoolean(false)
    @Volatile private var lastUnknownArtist = "Unknown artist"
    private var debounceScanJob: Job? = null

    val allEntries: StateFlow<List<LocalAudioEntry>> = _allEntries.asStateFlow()
    val excludedFolders: StateFlow<Set<String>> = _excludedFolders.asStateFlow()
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()
    val scanned: StateFlow<Boolean> = _scanned.asStateFlow()

    init {
        scope.launch {
            _excludedFolders.value = prefs.getStringSet(EXCLUDED, emptySet())?.toSet().orEmpty()
        }
    }

    private fun ensureObserverRegistered() {
        if (!observing.compareAndSet(false, true)) return
        runCatching {
            val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    debounceScanJob?.cancel()
                    debounceScanJob = scope.launch {
                        delay(2_000)
                        scanNow(lastUnknownArtist)
                    }
                }
            }
            app.contentResolver.registerContentObserver(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                true,
                observer,
            )
        }.onFailure { observing.set(false) }
    }

    fun folders(): List<String> = _allEntries.value.map { it.folder }.distinct().sortedBy { it.lowercase() }

    fun visibleTracks(): List<Track> {
        val excluded = _excludedFolders.value
        return _allEntries.value.filter { it.folder !in excluded }.map { it.track }
    }

    fun toggleFolder(folder: String) {
        val next = _excludedFolders.value.let { if (folder in it) it - folder else it + folder }
        _excludedFolders.value = next
        scope.launch { prefs.edit { putStringSet(EXCLUDED, next) } }
    }

    fun includeAllFolders() {
        _excludedFolders.value = emptySet()
        scope.launch { prefs.edit { remove(EXCLUDED) } }
    }

    /** Finds a matching .lrc file beside the local audio file, if filesystem path is readable. */
    fun findSidecarLrc(trackId: String): String? {
        val path = _allEntries.value.firstOrNull { it.track.id == trackId }?.filePath ?: return null
        val dot = path.lastIndexOf('.')
        if (dot <= 0) return null
        val lrc = File(path.substring(0, dot) + ".lrc")
        if (!lrc.isFile || lrc.length() > 512 * 1024L) return null
        return runCatching { lrc.readText(Charsets.UTF_8) }.getOrNull()
    }

    fun rescan(unknownArtist: String = "Unknown artist") {
        if (_scanning.value) return
        scope.launch { scanNow(unknownArtist) }
    }

    suspend fun scanNow(unknownArtist: String = "Unknown artist") = withContext(Dispatchers.IO) {
        lastUnknownArtist = unknownArtist
        ensureObserverRegistered()
        _scanning.value = true
        try {
            val found = queryMediaStore(unknownArtist)
            _allEntries.value = found
            _scanned.value = true
        } finally {
            _scanning.value = false
        }
    }

    private fun queryMediaStore(unknownArtist: String): List<LocalAudioEntry> {
        val out = ArrayList<LocalAudioEntry>()
        val hasRelativePath = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.DATA)
            if (hasRelativePath) add(MediaStore.Audio.Media.RELATIVE_PATH)
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.DURATION} >= ?"
        val selectionArgs = arrayOf(MIN_DURATION_MS.toString())
        val sort = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        val cursor = try {
            app.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sort,
            )
        } catch (_: SecurityException) {
            null
        } ?: return emptyList()

        cursor.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val dataCol = c.getColumnIndex(MediaStore.Audio.Media.DATA)
            val relCol = if (hasRelativePath) c.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH) else -1

            while (c.moveToNext()) {
                val mediaId = c.getLong(idCol)
                val durMs = c.getLong(durCol)
                if (durMs < MIN_DURATION_MS) continue
                val title = c.getString(titleCol)?.trim().orEmpty().ifEmpty { "Track $mediaId" }
                val rawArtist = c.getString(artistCol)?.trim().orEmpty()
                val artist = if (rawArtist.isEmpty() || rawArtist.equals("<unknown>", ignoreCase = true)) unknownArtist else rawArtist
                val rawAlbum = c.getString(albumCol)?.trim().orEmpty()
                val album = rawAlbum.takeIf { it.isNotEmpty() && !it.equals("<unknown>", ignoreCase = true) }
                val albumId = c.getLong(albumIdCol)
                val filePath = if (dataCol >= 0) c.getString(dataCol) else null
                val relPath = if (relCol >= 0) c.getString(relCol) else null
                val folder = folderName(relPath, filePath)
                val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, mediaId)
                val art = LocalAudioIds.albumArtUri(albumId)?.toString()
                val track = Track(
                    id = LocalAudioIds.encode(mediaId),
                    title = title,
                    artists = listOf(Link(artist, null)),
                    album = album?.let { Link(it, null) },
                    duration = (durMs / 1000L).toInt().coerceAtLeast(1),
                    thumbs = if (art != null) listOf(Thumb(art, 512, 512)) else emptyList(),
                )
                out += LocalAudioEntry(track, folder, contentUri, filePath)
            }
        }
        return out
    }

    companion object {
        const val MIN_DURATION_MS = 10_000L
        private const val EXCLUDED = "excluded_folders"

        internal fun folderName(relativePath: String?, filePath: String?): String {
            val cleanedRel = relativePath?.trim()?.trimEnd('/', '\\')
            if (!cleanedRel.isNullOrEmpty()) return cleanedRel
            val parent = filePath?.let { File(it).parentFile?.name }?.trim()
            return if (!parent.isNullOrEmpty()) parent else "Storage"
        }
    }
}
