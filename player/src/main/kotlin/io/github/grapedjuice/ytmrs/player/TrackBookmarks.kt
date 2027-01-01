package io.github.grapedjuice.ytmrs.player

import io.github.grapedjuice.ytmrs.innertube.get
import io.github.grapedjuice.ytmrs.innertube.items
import io.github.grapedjuice.ytmrs.innertube.long
import io.github.grapedjuice.ytmrs.innertube.str
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.File
import java.util.UUID

/** A named timestamp bookmark saved on a track (e.g., "Intro", "Reff 1", "Guitar Solo"). */
data class TrackBookmark(
    val id: String,
    val positionMs: Long,
    val label: String,
)

/**
 * Persistent per-track timestamp bookmarks stored locally as JSON.
 * Lets listeners jump straight to favorite song sections or feed two bookmarks into [AbRepeat].
 */
class TrackBookmarkStore(private val fileProvider: () -> File) {
    private val disk = Dispatchers.IO.limitedParallelism(1)
    private val scope = CoroutineScope(SupervisorJob() + disk)
    private val loaded = CompletableDeferred<Unit>()
    private val _state = MutableStateFlow<Map<String, List<TrackBookmark>>>(emptyMap())
    val state: StateFlow<Map<String, List<TrackBookmark>>> = _state.asStateFlow()

    init {
        scope.launch {
            val fromDisk = readFromDisk()
            if (fromDisk.isNotEmpty()) {
                val current = _state.value
                if (current.isEmpty()) {
                    _state.value = fromDisk
                } else {
                    val merged = LinkedHashMap<String, List<TrackBookmark>>(fromDisk)
                    for ((tid, list) in current) {
                        val combined = (merged[tid].orEmpty() + list)
                            .distinctBy { it.id }
                            .sortedBy { it.positionMs }
                        merged[tid] = combined
                    }
                    _state.value = merged
                }
            }
            loaded.complete(Unit)
        }
    }

    /** Suspends until initial disk load has completed (useful in tests and backup flows). */
    suspend fun awaitLoaded() {
        loaded.await()
    }

    /** Returns bookmarks for [trackId] sorted ascending by [TrackBookmark.positionMs]. */
    fun forTrack(trackId: String?): List<TrackBookmark> =
        if (trackId.isNullOrBlank()) emptyList() else _state.value[trackId].orEmpty()

    /** Saves a new bookmark for [trackId] at [positionMs] with [label] (auto-labeled if blank). */
    fun add(trackId: String, positionMs: Long, label: String): TrackBookmark {
        val cleanPos = positionMs.coerceAtLeast(0L)
        val current = _state.value[trackId].orEmpty()
        val cleanLabel = label.trim().ifEmpty { "Mark ${current.size + 1}" }.take(32)
        val bookmark = TrackBookmark(
            id = UUID.randomUUID().toString().take(8),
            positionMs = cleanPos,
            label = cleanLabel,
        )
        val updatedList = (current + bookmark).sortedBy { it.positionMs }
        val next = _state.value.toMutableMap()
        next[trackId] = updatedList
        _state.value = next
        persist(next)
        return bookmark
    }

    /** Removes [bookmarkId] from [trackId]. */
    fun remove(trackId: String, bookmarkId: String) {
        val current = _state.value[trackId].orEmpty()
        val filtered = current.filterNot { it.id == bookmarkId }
        if (filtered.size == current.size) return
        val next = _state.value.toMutableMap()
        if (filtered.isEmpty()) next.remove(trackId) else next[trackId] = filtered
        _state.value = next
        persist(next)
    }

    /** Removes all bookmarks for [trackId]. */
    fun clearTrack(trackId: String) {
        if (trackId !in _state.value) return
        val next = _state.value.toMutableMap()
        next.remove(trackId)
        _state.value = next
        persist(next)
    }

    private fun persist(map: Map<String, List<TrackBookmark>>) {
        scope.launch {
            loaded.await()
            val snapshot = _state.value.mapValues { it.value.toList() }
            try {
                val f = fileProvider()
                f.parentFile?.mkdirs()
                val tmp = File(f.parentFile, "${f.name}.tmp")
                val encoded = encode(snapshot)
                tmp.writeText(encoded)
                if (!tmp.renameTo(f)) {
                    f.writeText(encoded)
                    tmp.delete()
                }
            } catch (_: Throwable) {
                // Best-effort local persistence
            }
        }
    }

    private fun readFromDisk(): Map<String, List<TrackBookmark>> {
        val f = fileProvider()
        if (!f.exists()) return emptyMap()
        val raw = runCatching { f.readText() }.getOrNull() ?: return emptyMap()
        if (raw.isBlank()) return emptyMap()
        val parsed = decodeStrict(raw)
        if (parsed != null) return parsed
        // Preserve corrupt file as `.bak` so subsequent saves never silently erase user data.
        try {
            val bak = File(f.parentFile, "${f.name}.bak")
            f.copyTo(bak, overwrite = true)
        } catch (_: Throwable) {
            // Best-effort backup
        }
        return emptyMap()
    }

    internal companion object {
        fun encode(map: Map<String, List<TrackBookmark>>): String {
            val obj = buildJsonObject {
                put("version", 1)
                put(
                    "tracks",
                    buildJsonObject {
                        for ((trackId, list) in map) {
                            if (list.isEmpty()) continue
                            put(
                                trackId,
                                buildJsonArray {
                                    for (bm in list) {
                                        add(
                                            buildJsonObject {
                                                put("id", bm.id)
                                                put("ms", bm.positionMs)
                                                put("label", bm.label)
                                            },
                                        )
                                    }
                                },
                            )
                        }
                    },
                )
            }
            return obj.toString()
        }

        fun decode(raw: String): Map<String, List<TrackBookmark>> = decodeStrict(raw).orEmpty()

        internal fun decodeStrict(raw: String): Map<String, List<TrackBookmark>>? = runCatching {
            val root = Json.parseToJsonElement(raw)
            val tracksObj = root["tracks"] as? JsonObject ?: return null
            val out = LinkedHashMap<String, List<TrackBookmark>>()
            for ((trackId, el) in tracksObj) {
                val list = el.items.mapNotNull { item ->
                    val id = item["id"].str?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val ms = item["ms"].long?.coerceAtLeast(0L) ?: return@mapNotNull null
                    val label = item["label"].str?.trim()?.takeIf { it.isNotEmpty() } ?: "Mark"
                    TrackBookmark(id, ms, label)
                }.sortedBy { it.positionMs }
                if (list.isNotEmpty()) out[trackId] = list
            }
            out
        }.getOrNull()
    }
}
