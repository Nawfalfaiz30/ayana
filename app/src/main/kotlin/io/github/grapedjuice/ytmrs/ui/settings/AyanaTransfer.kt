package io.github.grapedjuice.ytmrs.ui.settings

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.grapedjuice.ytmrs.R
import io.github.grapedjuice.ytmrs.innertube.bool
import io.github.grapedjuice.ytmrs.innertube.double
import io.github.grapedjuice.ytmrs.innertube.get
import io.github.grapedjuice.ytmrs.innertube.items
import io.github.grapedjuice.ytmrs.innertube.long
import io.github.grapedjuice.ytmrs.innertube.str
import io.github.grapedjuice.ytmrs.player.Crossfeed
import io.github.grapedjuice.ytmrs.player.EqMath
import io.github.grapedjuice.ytmrs.player.EqPreset
import io.github.grapedjuice.ytmrs.ui.AccentChoice
import io.github.grapedjuice.ytmrs.ui.AppModel
import io.github.grapedjuice.ytmrs.ui.Icons
import io.github.grapedjuice.ytmrs.ui.Look
import io.github.grapedjuice.ytmrs.ui.LookBackground
import io.github.grapedjuice.ytmrs.ui.LookMode
import io.github.grapedjuice.ytmrs.ui.LookPrefs
import io.github.grapedjuice.ytmrs.ui.LookStyle
import io.github.grapedjuice.ytmrs.ui.PlayerCover
import io.github.grapedjuice.ytmrs.ui.Rounding
import io.github.grapedjuice.ytmrs.ui.SheetButton
import io.github.grapedjuice.ytmrs.ui.TextSize
import io.github.grapedjuice.ytmrs.ui.Ui
import io.github.grapedjuice.ytmrs.ui.Ytm
import io.github.grapedjuice.ytmrs.ui.ayana.SeekBarStyle
import io.github.grapedjuice.ytmrs.ui.hex
import io.github.grapedjuice.ytmrs.ui.opaque
import io.github.grapedjuice.ytmrs.ui.rgbOf
import io.github.grapedjuice.ytmrs.ui.uiFont
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

private val PrettyJson = Json { prettyPrint = true }

internal data class EqTransferPayload(
    val enabled: Boolean = true,
    val noClip: Boolean = true,
    val gains: List<Float> = List(EqMath.COUNT) { 0f },
    val night: Boolean = false,
    val crossfeed: String = Crossfeed.Off.key,
    val mono: Boolean = false,
    val balance: Int = 0,
    val presets: List<EqPreset> = emptyList(),
)

internal object AyanaTransferCodec {
    fun encodeEq(p: EqTransferPayload): String {
        val obj = buildJsonObject {
            put("format", "ayana-eq-v1")
            put("enabled", p.enabled)
            put("noClip", p.noClip)
            put("gains", buildJsonArray { p.gains.forEach { add(JsonPrimitive(it)) } })
            put("night", p.night)
            put("crossfeed", p.crossfeed)
            put("mono", p.mono)
            put("balance", p.balance)
            put(
                "presets",
                buildJsonArray {
                    p.presets.forEach { preset ->
                        add(
                            buildJsonObject {
                                put("name", preset.name)
                                put("gains", buildJsonArray { preset.gains.forEach { add(JsonPrimitive(it)) } })
                            },
                        )
                    }
                },
            )
        }
        return PrettyJson.encodeToString(kotlinx.serialization.json.JsonObject.serializer(), obj)
    }

    fun decodeEq(raw: String): EqTransferPayload? = runCatching {
        val root = Json.parseToJsonElement(raw)
        val gainsEl = root["gains"] as? JsonArray ?: return null
        val gains = gainsEl.map { (it.double ?: return null).toFloat().coerceIn(-EqMath.MAX_DB, EqMath.MAX_DB) }
        if (gains.size != EqMath.COUNT) return null
        val presets = root["presets"].items.mapNotNull { item ->
            val name = item["name"].str?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val gArr = item["gains"] as? JsonArray ?: return@mapNotNull null
            val g = gArr.mapNotNull { it.double?.toFloat()?.coerceIn(-EqMath.MAX_DB, EqMath.MAX_DB) }
            if (g.size == EqMath.COUNT) EqPreset(name, g) else null
        }
        EqTransferPayload(
            enabled = root["enabled"].bool ?: true,
            noClip = root["noClip"].bool ?: true,
            gains = gains,
            night = root["night"].bool ?: false,
            crossfeed = root["crossfeed"].str ?: Crossfeed.Off.key,
            mono = root["mono"].bool ?: false,
            balance = (root["balance"].long?.toInt() ?: 0).coerceIn(-100, 100),
            presets = presets,
        )
    }.getOrNull()

    fun encodeTheme(look: Look): String {
        val accentStr = when (val a = look.accent) {
            null -> null
            AccentChoice.Cover -> "cover"
            is AccentChoice.Fixed -> hex(a.rgb)
        }
        val obj = buildJsonObject {
            put("format", "ayana-theme-v1")
            put("style", look.style.id)
            put("mode", look.mode.name)
            if (accentStr != null) put("accent", accentStr)
            put("rounding", look.rounding.name)
            put("text", look.text.name)
            put("background", look.background.name)
            put("moves", look.moves)
            put("dimBright", look.dimBright)
            put("playerCover", look.playerCover.name)
            put("visualizer", look.visualizer)
            put("sakuraCharacter", look.sakuraCharacter)
            put("deskStandKeepOn", look.deskStandKeepOn)
            put("ambientParticles", look.ambientParticles)
            put("seekBarStyle", look.seekBarStyle.key)
        }
        return PrettyJson.encodeToString(kotlinx.serialization.json.JsonObject.serializer(), obj)
    }

    fun decodeTheme(raw: String, base: Look = Look()): Look? = runCatching {
        val root = Json.parseToJsonElement(raw)
        val styleId = root["style"].str ?: return null
        val accent = when (val a = root["accent"].str) {
            null -> null
            "cover" -> AccentChoice.Cover
            else -> parseHexColor(a)?.let { AccentChoice.Fixed(it) }
        }
        base.copy(
            style = LookStyle.of(styleId),
            mode = root["mode"].str?.let { m -> LookMode.entries.firstOrNull { it.name == m } } ?: base.mode,
            accent = accent,
            rounding = root["rounding"].str?.let { r -> Rounding.entries.firstOrNull { it.name == r } } ?: base.rounding,
            text = root["text"].str?.let { t -> TextSize.entries.firstOrNull { it.name == t } } ?: base.text,
            background = LookBackground.saved(root["background"].str),
            moves = root["moves"].bool ?: base.moves,
            dimBright = root["dimBright"].bool ?: base.dimBright,
            playerCover = root["playerCover"].str?.let { c -> PlayerCover.entries.firstOrNull { it.name == c } } ?: base.playerCover,
            visualizer = root["visualizer"].bool ?: base.visualizer,
            sakuraCharacter = root["sakuraCharacter"].bool ?: base.sakuraCharacter,
            deskStandKeepOn = root["deskStandKeepOn"].bool ?: base.deskStandKeepOn,
            ambientParticles = root["ambientParticles"].bool ?: base.ambientParticles,
            seekBarStyle = root["seekBarStyle"].str?.let { SeekBarStyle.fromKey(it) } ?: base.seekBarStyle,
        )
    }.getOrNull()

    fun parseHexColor(input: String): Int? {
        val trimmed = input.trim()
        val normalized = if (trimmed.startsWith("#")) trimmed else "#$trimmed"
        return rgbOf(normalized)
    }
}

private fun writeTextUri(context: Context, uri: Uri, content: String): Boolean = runCatching {
    context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
        out.write(content.toByteArray(Charsets.UTF_8))
    } != null
}.getOrDefault(false)

private fun readTextUri(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.openInputStream(uri)?.use { inp ->
        val bytes = inp.readBytes()
        if (bytes.size > 512 * 1024) return null
        bytes.toString(Charsets.UTF_8)
    }
}.getOrNull()

@Composable
internal fun EqTransferGroup(model: AppModel, ui: Ui) {
    val context = LocalContext.current
    val playbackPrefs = model.services.playbackPrefs
    val soundPrefs = model.services.soundPrefs

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val payload = EqTransferPayload(
            enabled = playbackPrefs.eqOn.value,
            noClip = playbackPrefs.eqNoClip.value,
            gains = playbackPrefs.eqGains.value,
            night = soundPrefs.night.value,
            crossfeed = soundPrefs.crossfeed.value.key,
            mono = soundPrefs.mono.value,
            balance = soundPrefs.balance.value,
            presets = soundPrefs.presets.value,
        )
        val ok = writeTextUri(context, uri, AyanaTransferCodec.encodeEq(payload))
        ui.toast(ui.string(if (ok) R.string.toast_eq_exported else R.string.toast_eq_import_failed))
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val raw = readTextUri(context, uri)
        val parsed = raw?.let(AyanaTransferCodec::decodeEq)
        if (parsed == null) {
            ui.toast(ui.string(R.string.toast_eq_import_failed))
            return@rememberLauncherForActivityResult
        }
        playbackPrefs.setEqOn(parsed.enabled)
        playbackPrefs.setEqNoClip(parsed.noClip)
        playbackPrefs.setEqGains(parsed.gains, save = true)
        soundPrefs.setNight(parsed.night)
        soundPrefs.setCrossfeed(Crossfeed.fromKey(parsed.crossfeed))
        soundPrefs.setMono(parsed.mono)
        soundPrefs.setBalance(parsed.balance)
        if (parsed.presets.isNotEmpty()) {
            val existing = soundPrefs.presets.value.associateBy { it.name }.toMutableMap()
            for (p in parsed.presets) existing[p.name] = p
            soundPrefs.setPresets(existing.values.toList())
        }
        ui.toast(ui.string(R.string.toast_eq_imported))
    }

    Group(stringResource(R.string.grp_eq_transfer)) {
        NavRow(Icons.Share, stringResource(R.string.eq_export_json), stringResource(R.string.eq_export_json_detail), chevron = false) {
            runCatching { exportLauncher.launch("ayana-equalizer.json") }
        }
        Divider()
        NavRow(Icons.Download, stringResource(R.string.eq_import_json), stringResource(R.string.eq_import_json_detail), chevron = false) {
            runCatching { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
        }
    }
}

@Composable
internal fun ThemeCustomGroup(look: Look, prefs: LookPrefs, ui: Ui) {
    val context = LocalContext.current
    val currentFixed = (look.accent as? AccentChoice.Fixed)?.rgb
    val hexState = rememberTextFieldState(currentFixed?.let { hex(it).uppercase() } ?: "")
    var invalid by remember { mutableStateOf(false) }

    LaunchedEffect(currentFixed) {
        if (currentFixed != null) {
            val formatted = hex(currentFixed).uppercase()
            if (hexState.text.toString().trim().uppercase() != formatted) {
                hexState.setTextAndPlaceCursorAtEnd(formatted)
            }
            invalid = false
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val ok = writeTextUri(context, uri, AyanaTransferCodec.encodeTheme(look))
        ui.toast(ui.string(if (ok) R.string.toast_theme_exported else R.string.toast_theme_import_failed))
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val raw = readTextUri(context, uri)
        val parsed = raw?.let { AyanaTransferCodec.decodeTheme(it, look) }
        if (parsed == null) {
            ui.toast(ui.string(R.string.toast_theme_import_failed))
            return@rememberLauncherForActivityResult
        }
        prefs.applyLook(parsed)
        ui.toast(ui.string(R.string.toast_theme_imported))
    }

    fun applyHex() {
        val parsed = AyanaTransferCodec.parseHexColor(hexState.text.toString())
        if (parsed == null) {
            invalid = true
        } else {
            invalid = false
            prefs.setAccent(AccentChoice.Fixed(parsed))
        }
    }

    Group(stringResource(R.string.grp_theme_custom)) {
        Opt(stringResource(R.string.theme_custom_hex), stringResource(R.string.theme_custom_hex_detail)) {}
        Row(
            Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val previewRgb = AyanaTransferCodec.parseHexColor(hexState.text.toString()) ?: currentFixed
            Box(
                Modifier.size(32.dp)
                    .background(previewRgb?.let(::opaque) ?: Ytm.surface2, CircleShape)
                    .border(1.5.dp, Ytm.line2, CircleShape),
            )
            Box(
                Modifier.weight(1f).fieldBox(high = 44.dp, side = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (hexState.text.isEmpty()) {
                    Text(stringResource(R.string.theme_custom_hex_hint), color = Ytm.faint, fontSize = 14.sp, maxLines = 1)
                }
                BasicTextField(
                    state = hexState,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    textStyle = TextStyle(fontFamily = uiFont, color = Ytm.text, fontSize = 14.5.sp),
                    cursorBrush = SolidColor(Ytm.accent),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Done,
                    ),
                    onKeyboardAction = { applyHex() },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            SheetButton(stringResource(R.string.theme_custom_hex_apply), filled = true, enabled = hexState.text.isNotBlank()) { applyHex() }
            if (currentFixed != null) {
                SheetButton(stringResource(R.string.theme_custom_hex_clear), filled = false, enabled = true) {
                    prefs.setAccent(null)
                    hexState.setTextAndPlaceCursorAtEnd("")
                    invalid = false
                }
            }
        }
        if (invalid) {
            Text(
                stringResource(R.string.theme_custom_hex_invalid), color = Ytm.error, fontSize = 12.5.sp,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
            )
        }
        Divider()
        NavRow(Icons.Share, stringResource(R.string.theme_export_json), stringResource(R.string.theme_export_json_detail), chevron = false) {
            runCatching { exportLauncher.launch("ayana-theme.json") }
        }
        Divider()
        NavRow(Icons.Download, stringResource(R.string.theme_import_json), stringResource(R.string.theme_import_json_detail), chevron = false) {
            runCatching { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
        }
    }
}
