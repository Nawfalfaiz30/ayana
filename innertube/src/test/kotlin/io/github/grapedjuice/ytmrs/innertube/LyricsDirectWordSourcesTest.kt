package io.github.grapedjuice.ytmrs.innertube

import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.Deflater
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LyricsDirectWordSourcesTest {
    private val krcKey = byteArrayOf(
        64, 71, 97, 119, 94, 50, 116, 71,
        81, 54, 49, 45, 206.toByte(), 210.toByte(), 110, 105,
    )

    private fun encodeKrcBase64(plain: String): String {
        val raw = plain.toByteArray(Charsets.UTF_8)
        val deflater = Deflater()
        deflater.setInput(raw)
        deflater.finish()
        val deflated = ByteArrayOutputStream()
        val buf = ByteArray(1024)
        while (!deflater.finished()) {
            val n = deflater.deflate(buf)
            if (n > 0) deflated.write(buf, 0, n)
        }
        deflater.end()
        val z = deflated.toByteArray()
        val out = ByteArray(4 + z.size)
        out[0] = 'k'.code.toByte()
        out[1] = 'r'.code.toByte()
        out[2] = 'c'.code.toByte()
        out[3] = '1'.code.toByte()
        for (i in z.indices) out[4 + i] = (z[i].toInt() xor krcKey[i and 15].toInt()).toByte()
        return Base64.getEncoder().encodeToString(out)
    }

    @Test
    fun binimumMatchesCrossScriptAimyonAndDashSuffixAndBlocksUntrustedUrls() {
        val results = InnerTube.json.parseToJsonElement(
            """
            [
              {"track_name":"My First Love is Crying","artist_name":"aimyon","duration":239,"timing_type":"word","lyricsUrl":"https://lrc.red/s/OTHER.ttml"},
              {"track_name":"ai no hana","artist_name":"aimyon","duration":241,"timing_type":"word","lyricsUrl":"https://lrc.red/s/JPWP02370133.ttml"},
              {"track_name":"ai no hana (Live)","artist_name":"aimyon","duration":241,"timing_type":"word","lyricsUrl":"https://lrc.red/s/LIVE.ttml"},
              {"track_name":"Evil","artist_name":"aimyon","duration":241,"timing_type":"word","lyricsUrl":"https://evil.example/a.ttml"}
            ]
            """.trimIndent(),
        ).items

        // Non-Latin Japanese title with Latin artist picks the exact-duration Romanized entry cleanly.
        val picked = LyricsBinimum.pick(results, "愛の花", "aimyon", 241)
        assertNotNull(picked)
        assertEquals("https://lrc.red/s/JPWP02370133.ttml", picked.lyricsUrl)

        // Untrusted URLs and http:// are always rejected.
        assertFalse(LyricsBinimum.isAllowedUrl("http://lrc.red/s/a.ttml"))
        assertFalse(LyricsBinimum.isAllowedUrl("https://evil.example/s/a.ttml"))
        assertTrue(LyricsBinimum.isAllowedUrl("https://lrc.red/s/JPWP02370133.ttml"))

        // Dash-separated bilingual YouTube titles match the English/Romaji suffix too.
        val replicant = InnerTube.json.parseToJsonElement(
            """[{"track_name":"Replicant","artist_name":"Yorushika","duration":217,"timing_type":"word","lyricsUrl":"https://lrc.red/s/REP.ttml"}]""",
        ).items
        assertEquals("https://lrc.red/s/REP.ttml", LyricsBinimum.pick(replicant, "レプリカント - Replicant", "Yorushika", 217)?.lyricsUrl)
    }

    @Test
    fun binimumParsesLrcRedTtmlWithSyllableRomajiAndTranslation() {
        val ttml = """
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:lrc="http://lrc.red/lyric-ttml-internal" xmlns:ttm="http://www.w3.org/ns/ttml#metadata" xml:lang="ja">
              <head><metadata>
                <ttm:agent type="person" xml:id="v1"/>
                <sourceMetadata xmlns="http://lrc.red/lyric-ttml-internal">
                  <translations><translation xml:lang="en-US"><text for="L1">A love</text></translation></translations>
                  <transliterations><transliteration xml:lang="ja-Latn"><text for="L1"><span begin="11.300" end="11.800">ai</span> <span begin="11.800" end="13.500">wo</span></text></transliteration></transliterations>
                </sourceMetadata>
              </metadata></head>
              <body dur="30.0"><div>
                <p begin="11.300" end="13.500" lrc:key="L1" ttm:agent="v1"><span begin="11.300" end="11.800">愛</span><span begin="11.800" end="13.500">を</span></p>
              </div></body>
            </tt>
        """.trimIndent()
        val lyrics = LyricsBinimum.parse(ttml, "word", 30_000)
        assertNotNull(lyrics)
        assertEquals(LyricsProvider.BiniRich, lyrics.provider)
        assertEquals(LyricsSync.Word, lyrics.sync)
        val sung = lyrics.lines.first { !it.instrumental }
        assertEquals("愛を", sung.text)
        assertEquals(listOf(500, 1700), sung.words.map { it.endMs - it.startMs })
        assertEquals("ai wo", sung.romanization)
        assertEquals(1700, sung.romanWords.last().endMs - sung.romanWords.last().startMs)
        assertEquals("A love", sung.translations["en-US"])
    }

    @Test
    fun kugouKrcDecodesSyllablesFiltersCreditsAndRejectsUniformFakeTiming() {
        val rawKrc = """
            [id:123]
            [offset:100]
            [0,250]<0,14,0>愛<14,14,0>の<28,14,0>花<42,14,0> - <56,14,0>あ<70,14,0>い<84,14,0>み<98,14,0>ょ<112,14,0>ん
            [500,300]<0,100,0>词<100,100,0>：<200,100,0>あいみょん
            [900,300]<0,100,0>instruments：<100,200,0>KOHD
            [11400,2400]<0,200,0>言<200,150,0>葉<350,2050,0>を
            [14100,1900]<0,300,0>愛<300,1600,0>へ
        """.trimIndent()

        val encoded = encodeKrcBase64(rawKrc)
        val decoded = LyricsKugou.decodeBase64(encoded)
        assertNotNull(decoded)
        val parsed = LyricsKugou.parse(decoded, 40_000, "愛の花", "aimyon")
        assertNotNull(parsed)
        assertEquals(LyricsProvider.LegatoRich, parsed.provider)
        assertEquals(LyricsSync.Word, parsed.sync)
        assertEquals(listOf("あいみょん"), parsed.songwriters)

        val sung = parsed.lines.filter { !it.instrumental }
        assertEquals(listOf("言葉を", "愛へ"), sung.map { it.text })
        // Offset 100 ms subtracted: line 1 starts at 11300 ms, held ending syllable lasts 2050 ms.
        assertEquals(11_300, sung[0].startMs)
        assertEquals(listOf(200, 150, 2050), sung[0].words.map { it.endMs - it.startMs })

        // Uniform fake timing is rejected.
        val fakeKrc = "[1000,600]<0,200,0>a<200,200,0>b<400,200,0>c\n[2000,600]<0,200,0>d<200,200,0>e<400,200,0>f"
        assertNull(LyricsKugou.parse(fakeKrc, 10_000, "Song", "Artist"))
    }

    @Test
    fun lyricsClientFetchesDirectBinimumAndKugouWithoutTouchingPrivateProxy() = runBlocking {
        val krcPayload = encodeKrcBase64(
            "[1000,1600]<0,250,0>Perjalanan <250,1350,0>membawamu\n[3000,1800]<0,300,0>Bertemu <300,1500,0>denganku",
        )
        val ttmlPayload = """<tt xmlns="http://www.w3.org/ns/ttml"><body dur="242.0"><div><p begin="1.0" end="2.6"><span begin="1.0" end="1.25">Perjalanan </span><span begin="1.25" end="2.6">membawamu</span></p></div></body></tt>"""
        val hosts = ArrayList<String>()
        val http = OkHttpClient.Builder()
            .addInterceptor(
                Interceptor { chain ->
                    val r = chain.request()
                    synchronized(hosts) { hosts += r.url.host }
                    val body = when (r.url.host) {
                        "binimum.test" -> """{"results":[{"track_name":"Hati-Hati di Jalan","artist_name":"Tulus","duration":242,"timing_type":"word","lyricsUrl":"https://lrc.red/s/TULUS.ttml"}]}"""
                        "lrc.red" -> ttmlPayload
                        "kugou-krc.test" -> """{"candidates":[{"id":"1","accesskey":"abc","duration":242000,"score":60,"song":"Hati-Hati di Jalan"}]}"""
                        "kugou-dl.test" -> """{"content":"$krcPayload"}"""
                        else -> "{}"
                    }
                    val code = if (r.url.host in setOf("binimum.test", "lrc.red", "kugou-krc.test", "kugou-dl.test")) 200 else 404
                    Response.Builder()
                        .request(r)
                        .protocol(Protocol.HTTP_1_1)
                        .code(code)
                        .message("")
                        .body(body.toResponseBody("application/json".toMediaType()))
                        .build()
                },
            )
            .build()

        val client = LyricsClient(
            api = InnerTube(http),
            http = http,
            access = null,
            graceMs = 10,
            binimumUrl = "https://binimum.test/lyrics",
            kugouSongUrl = "https://kugou-song.test/search",
            kugouSearchUrl = "https://kugou-krc.test/search",
            kugouDownloadUrl = "https://kugou-dl.test/download",
            unisonUrl = "https://unison.test/lyrics",
            lrclibUrl = "https://lrclib.test/search",
        )
        val set = client.fetch(Track("id1", "Hati-Hati di Jalan", listOf(Link("Tulus")), duration = 242))
        assertNotNull(set.get(LyricsProvider.BiniRich), "Direct BiniLyrics TTML should be fetched")
        assertNotNull(set.get(LyricsProvider.LegatoRich), "Direct KuGou KRC should be fetched")
        assertEquals(LyricsProvider.BiniRich, set.best?.provider)
        assertFalse(hosts.any { it.contains("aerimusic.app", ignoreCase = true) })
    }
}
