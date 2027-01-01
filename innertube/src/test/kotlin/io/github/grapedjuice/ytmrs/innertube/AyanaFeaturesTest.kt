package io.github.grapedjuice.ytmrs.innertube

import io.github.grapedjuice.ytmrs.innertube.update.UpdateCheck
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AyanaFeaturesTest {

    @Test
    fun lyricsClientNeverCallsPrivateProxyWithoutAccessKey() = runBlocking {
        val hosts = CopyOnWriteArrayList<String>()
        val client = OkHttpClient.Builder()
            .addInterceptor(
                Interceptor { chain ->
                    val req = chain.request()
                    hosts += req.url.host
                    Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(404)
                        .message("Not Found")
                        .body("".toResponseBody("application/json".toMediaType()))
                        .build()
                },
            )
            .build()
        val api = InnerTube(client)
        val lyricsClient = LyricsClient(api, http = client, access = null, graceMs = 10, streamWaitMs = 2500)
        val track = Track(id = "dQw4w9WgXcQ", title = "Never Gonna Give You Up", artists = listOf(Link("Rick Astley", null)), duration = 213)
        lyricsClient.fetch(track)
        assertFalse(hosts.any { it.contains("aerimusic.app", ignoreCase = true) }, "Private lyrics proxy must never be called without a key; hosts=$hosts")
    }

    @Test
    fun ayanaDefaultLyricsSourcesEnablesDirectSyllableSourcesAndDisablesProxyOnly() {
        val def = LyricsSources.AYANA_DEFAULT
        assertTrue(def.netease, "NetEase should be enabled by default in Ayana")
        assertTrue(def.binimum, "Direct BiniLyrics TTML should be enabled by default in Ayana")
        assertTrue(def.kugouDirect, "Direct KuGou KRC should be enabled by default in Ayana")
        assertTrue(def.list.filter { it.first.proxyOnly }.all { !it.second }, "Proxy-only providers should be disabled by default")
    }

    @Test
    fun updateCheckSkipsNetworkWhenRepoBlank() = runBlocking {
        var called = false
        val client = OkHttpClient.Builder()
            .addInterceptor(
                Interceptor { chain ->
                    called = true
                    throw AssertionError("Network must not be called when repo is blank")
                },
            )
            .build()
        assertNull(UpdateCheck.check(client, "1.0.0", repo = ""))
        assertEquals(0L, UpdateCheck.downloads(client, "1.0.0", repo = ""))
        assertFalse(called)
    }

    @Test
    fun updateCheckRecognizesAyanaApkAssets() {
        val release = Json.parseToJsonElement(
            """
            {
              "tag_name": "v1.1.0",
              "assets": [
                {
                  "name": "ayana-1.1.0-arm64-v8a.apk",
                  "state": "uploaded",
                  "size": 6100000,
                  "browser_download_url": "https://github.com/NawfalFaiz30/ayana/releases/download/v1.1.0/ayana-1.1.0-arm64-v8a.apk"
                }
              ]
            }
            """.trimIndent(),
        )
        val asset = UpdateCheck.apkAsset(release, listOf("arm64-v8a"))
        assertNotNull(asset)
    }
}
