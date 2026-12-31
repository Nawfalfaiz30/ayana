package io.github.grapedjuice.ytmrs.player

import android.content.Context
import androidx.core.content.edit
import io.github.grapedjuice.ytmrs.innertube.Link
import io.github.grapedjuice.ytmrs.innertube.Thumb
import io.github.grapedjuice.ytmrs.innertube.Track
import io.github.grapedjuice.ytmrs.innertube.get
import io.github.grapedjuice.ytmrs.innertube.items
import io.github.grapedjuice.ytmrs.innertube.long
import io.github.grapedjuice.ytmrs.innertube.str
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Snapshot of all personal tags and the songs assigned to each tag. */
data class PersonalTagsSnapshot(
    val tags: List<String> = PersonalTagStore.DEFAULT_TAGS,
    val byTag: Map<String, List<Track>> = emptyMap(),
) {
    fun tracksFor(tag: String): List<Track> = byTag[tag].orEmpty()

    fun tagsFor(trackId: String): Set<String> = buildSet {
        for ((tag, list) in byTag) {
            if (list.any { it.id == trackId }) add(tag)
        }
    }

    fun countFor(tag: String): Int = byTag[tag]?.size ?: 0
}

/**
 * Local persistent storage for Ayana's Personal Tags & Instant Mixes.
 * Stores curated starter tags plus custom user tags and lightweight track snapshots as JSON.
 */
class PersonalTagStore(
    private val readRaw: () -> String?,
    private val writeRaw: (String) -> Unit,
) {
    constructor(context: Context) : this(
        readRaw = {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_DATA, null)
        },
        writeRaw = { json ->
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit { putString(KEY_DATA, json) }
        },
    )

    private val _state = MutableStateFlow(decode(readRaw()))
    val state: StateFlow<PersonalTagsSnapshot> = _state.asStateFlow()

    /** Adds [name] as a personal tag if not already present. Returns true if newly created. */
    fun createTag(name: String): Boolean {
        val clean = name.trim().take(28)
        if (clean.isEmpty()) return false
        val cur = _state.value
        if (cur.tags.any { it.equals(clean, ignoreCase = true) }) return false
        update(cur.copy(tags = cur.tags + clean))
        return true
    }

    /** Removes a custom tag and its track associations. Starter presets clear their tracks. */
    fun deleteTag(tag: String) {
        val cur = _state.value
        val nextTags = if (tag in DEFAULT_TAGS) cur.tags else cur.tags.filterNot { it == tag }
        val nextMap = cur.byTag - tag
        update(PersonalTagsSnapshot(nextTags, nextMap))
    }

    /** Toggles [tag] on [track]. Returns true if the tag is now attached, false if removed. */
    fun toggleTag(track: Track, tag: String): Boolean {
        val clean = tag.trim().take(28)
        if (clean.isEmpty()) return false
        val cur = _state.value
        val canonical = cur.tags.firstOrNull { it.equals(clean, ignoreCase = true) } ?: clean
        val existing = cur.byTag[canonical].orEmpty()
        val has = existing.any { it.id == track.id }
        val nextList = if (has) existing.filterNot { it.id == track.id } else listOf(track) + existing
        val nextTags = if (canonical in cur.tags) cur.tags else cur.tags + canonical
        val nextMap = cur.byTag.toMutableMap().apply {
            if (nextList.isEmpty()) remove(canonical) else put(canonical, nextList)
        }
        update(PersonalTagsSnapshot(nextTags, nextMap))
        return !has
    }

    fun tracksFor(tag: String): List<Track> = _state.value.tracksFor(tag)

    fun tagsFor(trackId: String): Set<String> = _state.value.tagsFor(trackId)

    private fun update(next: PersonalTagsSnapshot) {
        _state.value = next
        writeRaw(encode(next))
    }

    companion object {
        private const val PREFS_NAME = "ayana_personal_tags"
        private const val KEY_DATA = "tags_v1"

        val DEFAULT_TAGS: List<String> = listOf("Anime OP/ED", "Ngoding", "Malam", "FLAC")

        internal fun encode(snapshot: PersonalTagsSnapshot): String {
            val obj = buildJsonObject {
                put("tags", buildJsonArray { snapshot.tags.forEach { add(JsonPrimitive(it)) } })
                put(
                    "byTag",
                    buildJsonObject {
                        for ((tag, list) in snapshot.byTag) {
                            put(
                                tag,
                                buildJsonArray {
                                    list.forEach { t ->
                                        add(
                                            buildJsonObject {
                                                put("id", t.id)
                                                put("title", t.title)
                                                put("artist", t.artistLine)
                                                t.album?.name?.let { put("album", it) }
                                                t.duration?.let { put("duration", it) }
                                                t.thumbs.lastOrNull()?.url?.let { put("thumb", it) }
                                            },
                                        )
                                    }
                                },
                            )
                        }
                    },
                )
            }
            return Json.encodeToString(JsonObject.serializer(), obj)
        }

        internal fun decode(raw: String?): PersonalTagsSnapshot {
            if (raw.isNullOrBlank()) return PersonalTagsSnapshot()
            return runCatching {
                val root = Json.parseToJsonElement(raw) as? JsonObject ?: return PersonalTagsSnapshot()
                val loadedTags = root["tags"].items.mapNotNull { it.str?.trim()?.takeIf(String::isNotEmpty) }
                val mergedTags = buildList {
                    for (t in DEFAULT_TAGS) add(t)
                    for (t in loadedTags) if (none { it.equals(t, ignoreCase = true) }) add(t)
                }
                val byTagObj = root["byTag"] as? JsonObject
                val byTag = LinkedHashMap<String, List<Track>>()
                if (byTagObj != null) {
                    for ((tag, el) in byTagObj) {
                        val tracks = el.items.mapNotNull { item ->
                            val id = item["id"].str ?: return@mapNotNull null
                            val title = item["title"].str ?: return@mapNotNull null
                            val artist = item["artist"].str.orEmpty()
                            val albumName = item["album"].str
                            val duration = item["duration"].long?.toInt()
                            val thumb = item["thumb"].str
                            Track(
                                id = id,
                                title = title,
                                artists = if (artist.isNotEmpty()) listOf(Link(artist, null)) else emptyList(),
                                album = albumName?.let { Link(it, null) },
                                duration = duration,
                                thumbs = if (thumb != null) listOf(Thumb(thumb, 256, 256)) else emptyList(),
                            )
                        }
                        if (tracks.isNotEmpty()) byTag[tag] = tracks
                    }
                }
                PersonalTagsSnapshot(tags = mergedTags, byTag = byTag)
            }.getOrDefault(PersonalTagsSnapshot())
        }
    }
}
