package io.github.nikalbazu24.gahvoria.ui

import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.nikalbazu24.gahvoria.BuildConfig
import io.github.nikalbazu24.gahvoria.core.Depth
import io.github.nikalbazu24.gahvoria.core.EmulatorSaves
import io.github.nikalbazu24.gahvoria.core.Game
import io.github.nikalbazu24.gahvoria.core.GameCompat
import io.github.nikalbazu24.gahvoria.core.LoadTimes
import io.github.nikalbazu24.gahvoria.core.Palettes
import io.github.nikalbazu24.gahvoria.core.Saves
import io.github.nikalbazu24.gahvoria.core.Support
import io.github.nikalbazu24.gahvoria.core.ThemeMode
import io.github.nikalbazu24.gahvoria.data.Covers
import io.github.nikalbazu24.gahvoria.data.GameReport
import io.github.nikalbazu24.gahvoria.data.Storage
import kotlin.math.roundToInt

/** Full-bleed responsive page container (uses up to 960dp on handhelds/tablets instead of narrow columns). */
@Composable
fun Page(title: String, onBack: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 960.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(42.dp)) {
                if (onBack != null) {
                    val c = LocalColors.current
                    val shape = RoundedCornerShape(13.dp)
                    Box(
                        Modifier.size(38.dp).press(shape, onClick = onBack).background(c.glass, shape).border(1.dp, c.line, shape),
                        contentAlignment = Alignment.Center,
                    ) { T("‹", 22.sp, FontWeight.Bold) }
                    Spacer(Modifier.size(10.dp))
                }
                T(title, 21.sp, FontWeight.ExtraBold, maxLines = 1)
            }
            content()
            Spacer(Modifier.height(10.dp))
        }
    }
}

// -------------------------------------------------------------------- game options (full-width split on Thor)

@Composable
fun GameScreen(s: AppState, g: Game) {
    val c = LocalColors.current
    BackHandler { s.optionsFor = null }
    var tab by remember(g.path) { mutableIntStateOf(0) }
    val profile = remember(g.path, s.profileTick) { s.profile(g) }
    val compat = s.compatFor(g)
    val tabs = listOf("Partidas", "Mando", "Pantalla", "Motor")

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 600.dp
        if (wide) {
            // Split two-pane console layout: left pinned Game Card + Tabs, right full-height detail pane!
            Row(Modifier.fillMaxSize().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(
                    Modifier.width(248.dp).fillMaxHeight().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val backShape = RoundedCornerShape(12.dp)
                        Box(
                            Modifier.size(36.dp).press(backShape) { s.optionsFor = null }.background(c.glass, backShape).border(1.dp, c.line, backShape),
                            contentAlignment = Alignment.Center,
                        ) { T("‹", 20.sp, FontWeight.Bold) }
                        T(g.title, 16.sp, FontWeight.ExtraBold, maxLines = 1, modifier = Modifier.weight(1f))
                    }

                    Glass(Modifier.fillMaxWidth(), radius = 20.dp) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                CartridgeCard(s, g, Modifier.width(66.dp).aspectRatio(0.75f), radius = 14.dp) { s.coverEditorFor = g }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    T(g.title, 14.sp, FontWeight.ExtraBold, maxLines = 2)
                                    T(profile.label.ifEmpty { g.inspection.engineLabel }, 11.sp, FontWeight.SemiBold, c.muted, maxLines = 1)
                                    if (profile.gameVersion.isNotEmpty()) T("v${profile.gameVersion}", 11.sp, FontWeight.Bold, c.accent)
                                }
                            }
                            PrimaryButton("▶  Jugar", Modifier.fillMaxWidth()) { s.play(g) }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                MiniPill("Carátula", Modifier.weight(1f)) { s.coverEditorFor = g }
                                MiniPill("Actualizar", Modifier.weight(1f)) { s.startUpdateGame(g) }
                                MiniPill("Anclar", Modifier.weight(1f)) { s.pinToHome(g) }
                            }
                        }
                    }

                    // Vertical section switcher
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        tabs.forEachIndexed { idx, label ->
                            val on = tab == idx
                            val shape = RoundedCornerShape(14.dp)
                            Row(
                                Modifier.fillMaxWidth().press(shape, role = Role.Tab) { tab = idx }
                                    .background(if (on) c.accent.copy(alpha = .18f) else c.glass, shape)
                                    .border(if (on) 1.5.dp else 1.dp, if (on) c.accent else c.line, shape)
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                T(label, 13.sp, if (on) FontWeight.ExtraBold else FontWeight.SemiBold, if (on) c.accent else c.ink)
                                T("›", 15.sp, FontWeight.Bold, if (on) c.accent else c.faint)
                            }
                        }
                    }
                }

                Column(
                    Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    GameTabBody(s, g, tab, profile, compat)
                    GameFooterActions(s, g)
                    Spacer(Modifier.height(8.dp))
                }
            }
        } else {
            Page(g.title, onBack = { s.optionsFor = null }) {
                Glass(Modifier.fillMaxWidth(), radius = 20.dp) {
                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        CartridgeCard(s, g, Modifier.width(72.dp).aspectRatio(0.75f), radius = 14.dp) { s.coverEditorFor = g }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            T(g.title, 16.sp, FontWeight.ExtraBold, maxLines = 2)
                            T(
                                (profile.label.ifEmpty { g.inspection.engineLabel }) +
                                    (if (profile.gameVersion.isNotEmpty()) " · v${profile.gameVersion}" else ""),
                                11.sp, FontWeight.SemiBold, c.muted,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                MiniPill("Jugar", accent = true) { s.play(g) }
                                MiniPill("Carátula") { s.coverEditorFor = g }
                                MiniPill("Actualizar") { s.startUpdateGame(g) }
                                MiniPill("Anclar") { s.pinToHome(g) }
                            }
                        }
                    }
                }
                Segmented(tabs, tab) { tab = it }
                GameTabBody(s, g, tab, profile, compat)
                GameFooterActions(s, g)
            }
        }
    }
}

@Composable
private fun GameTabBody(
    s: AppState,
    g: Game,
    tab: Int,
    profile: io.github.nikalbazu24.gahvoria.core.GameProfile,
    compat: GameCompat,
) {
    when (tab) {
        0 -> GameSavesTab(s, g)
        1 -> GameControlsTab(s, g, compat)
        2 -> GameDisplayTab(s, g, compat)
        else -> GameEngineTab(s, g, profile, compat)
    }
}

@Composable
private fun GameFooterActions(s: AppState, g: Game) {
    val c = LocalColors.current
    val lastErr = remember(g.path, s.coverVersion) { s.lastReport(g) }
    Glass(Modifier.fillMaxWidth()) {
        if (lastErr == null) RowItem("Informe de error", "Este juego no ha dejado errores.")
        else RowItem(
            "Enviar último informe",
            "Error del " + DateUtils.getRelativeTimeSpanString(lastErr.first, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS) +
                ": " + GameReport.firstLine(lastErr.second),
            onClick = { s.sendReport(g, lastErr.second) },
        ) { T("Enviar", 12.sp, FontWeight.Bold, c.accent) }
    }

    if (s.creatorMode) {
        s.mineVersion
        val mine = s.isMine(g)
        Glass(Modifier.fillMaxWidth()) {
            RowItem(
                "Este juego es mío",
                "Guarda el historial de sus errores y activa su panel de creador.",
                role = Role.Switch,
                onClick = { s.setMine(g, !mine) },
            ) { Toggle(mine) }
            if (mine) {
                Divider()
                RowItem("Panel de creador", "Resumen, chequeo, informes y pedidos de ajuste.", onClick = { s.openCreator(g) }) {
                    T("→", 16.sp, FontWeight.Bold, c.faint)
                }
            }
        }
    }

    var step by remember(g.path) { mutableIntStateOf(0) }
    Glass(Modifier.fillMaxWidth()) {
        RowItem(
            when (step) { 0 -> "Quitar de la biblioteca"; else -> "Toca otra vez para confirmar" },
            "No borra la carpeta del juego ni sus partidas.",
            titleColor = c.accent,
            onClick = { if (step == 0) step = 1 else s.forget(g) },
        ) { T("→", 16.sp, FontWeight.Bold, c.faint) }
        Divider()
        RowItem(
            "Borrar juego por completo",
            "Borra su carpeta, partidas y accesos. Pide dos confirmaciones.",
            titleColor = if (c.dark) Color(0xFFFF8E8E) else Color(0xFFC62F3A),
            onClick = { s.deleting = g },
        ) { T("→", 16.sp, FontWeight.Bold, c.faint) }
    }
}

@Composable
private fun MiniPill(text: String, modifier: Modifier = Modifier, accent: Boolean = false, onClick: () -> Unit) {
    val c = LocalColors.current
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier.press(shape, onClick = onClick)
            .background(if (accent) c.accent else c.glassStrong, shape)
            .border(1.dp, if (accent) c.accent else c.line, shape)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) { T(text, 10.sp, FontWeight.ExtraBold, if (accent) c.onAccent else c.ink, maxLines = 1) }
}

@Composable
private fun GameSavesTab(s: AppState, g: Game) {
    val c = LocalColors.current
    val dir = remember(g.path) { s.saveDir(g) }
    val saves = remember(g.path, s.coverVersion) { Saves.list(dir) }
    var discovered by remember(g.path) { mutableStateOf<List<EmulatorSaves.FoundSource>?>(null) }

    Glass(Modifier.fillMaxWidth()) {
        if (saves.isEmpty()) RowItem("Todavía no hay partidas", "Cuando guardes dentro del juego aparecerán aquí.")
        saves.forEachIndexed { i, f ->
            if (i > 0) Divider()
            RowItem(
                f.nameWithoutExtension,
                DateUtils.getRelativeTimeSpanString(f.lastModified(), System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString(),
            )
        }
    }
    T("Se guardan en ${dir.absolutePath}. Compatible con Essentia y JoiPlay.", 12.sp, FontWeight.Medium, c.muted)

    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) s.exportSaves(g, uri)
    }
    val zipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) s.readSaves(g, uri, false)
    }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) s.readSaves(g, uri, true)
    }

    Glass(Modifier.fillMaxWidth()) {
        RowItem("Guardar respaldo", "Un .zip con tus partidas.", onClick = { saver.launch("Respaldo ${Saves.safeName(g.title)}.zip") }) {
            T("Guardar", 12.sp, FontWeight.Bold, c.accent)
        }
        Divider()
        RowItem(
            "Importar de un respaldo",
            "Un .zip hecho por Gahvoria. Antes de reemplazar te pregunta.",
            onClick = { zipPicker.launch(arrayOf("application/zip", "application/octet-stream")) },
        ) { T("Elegir", 12.sp, FontWeight.Bold, c.accent) }
        Divider()
        RowItem(
            "Buscar en JoiPlay, Kirin o Navia XP",
            "Escanea las carpetas conocidas de otros emuladores para traer tus partidas en un toque.",
            onClick = { s.discoverEmulatorSaves(g) { discovered = it } },
        ) { T("Buscar", 12.sp, FontWeight.Bold, c.accent) }
        Divider()
        RowItem(
            "Elegir carpeta de otro emulador",
            "Elige manualmente la carpeta donde están tus partidas.",
            onClick = { folderPicker.launch(null) },
        ) { T("Elegir", 12.sp, FontWeight.Bold, c.accent) }
    }

    discovered?.let { list ->
        Glass(Modifier.fillMaxWidth()) {
            if (list.isEmpty()) {
                RowItem("No encontré carpetas con el mismo nombre", "Puedes elegir la carpeta manualmente con el botón de arriba.")
            } else {
                list.forEachIndexed { idx, src ->
                    if (idx > 0) Divider()
                    RowItem(
                        "${src.emulator} · ${src.folder.name}",
                        "${src.saveCount} partida(s) encontradas · ${src.folder.absolutePath}",
                        onClick = { s.offerEmulatorFolder(g, src) },
                    ) { T("Importar", 12.sp, FontWeight.Bold, c.accent) }
                }
            }
        }
    }
}

@Composable
private fun GameControlsTab(s: AppState, g: Game, compat: GameCompat) {
    Glass(Modifier.fillMaxWidth()) {
        RowItem(
            "Controles táctiles",
            "Botones en pantalla. Se ocultan solos al usar el mando de la Thor o Bluetooth.",
            role = Role.Switch,
            onClick = { s.changeGame(g.path) { it.copy(touch = !it.touch) } },
        ) { Toggle(g.touch) }
        Divider()
        RowItem(
            "Movimiento diagonal (8 direcciones)",
            "Permite caminar en diagonal usando la cruz o el stick en juegos compatibles.",
            role = Role.Switch,
            onClick = { s.saveCompat(g, compat.copy(diagonal = !compat.diagonal)) },
        ) { Toggle(compat.diagonal) }
        Divider()
        RowItem(
            "Vibración en botones táctiles",
            "Pulso háptico corto al tocar los controles en pantalla.",
            role = Role.Switch,
            onClick = { s.saveCompat(g, compat.copy(haptics = !compat.haptics)) },
        ) { Toggle(compat.haptics) }
        Divider()
        RowItem(
            "Toque en pantalla como clic izquierdo",
            "Útil para menús o minijuegos pensados para ratón.",
            role = Role.Switch,
            onClick = { s.saveCompat(g, compat.copy(touchMouse = !compat.touchMouse)) },
        ) { Toggle(compat.touchMouse) }
    }

    ControllerEditor(s, g)

    if (g.touch) {
        Label("Botones en pantalla")
        PadEditor(s, g)
    }
}

@Composable
private fun GameDisplayTab(s: AppState, g: Game, compat: GameCompat) {
    val c = LocalColors.current
    var rev by remember(g.path) { mutableIntStateOf(0) }
    val mode = remember(g.path, rev) { s.screenMode(g) }
    val retro = remember(g.path, rev) { s.retro(g) }
    val tr = remember(g.path, rev) { s.translateGame(g) }

    Label("Orientación")
    val orientList = listOf(GameCompat.ORIENT_LANDSCAPE to "Horizontal", GameCompat.ORIENT_PORTRAIT to "Vertical", GameCompat.ORIENT_AUTO to "Auto")
    Segmented(orientList.map { it.second }, orientList.indexOfFirst { it.first == compat.orientation }.coerceAtLeast(0)) { idx ->
        s.saveCompat(g, compat.copy(orientation = orientList[idx].first))
    }

    Label("Formato de imagen")
    Glass(Modifier.fillMaxWidth()) {
        RowItem("Original (4:3)", "La forma con que se hizo el juego, con barras a los lados.", role = Role.RadioButton,
            onClick = { s.setScreenMode(g, "original"); rev++ }) { Radio(mode == "original") }
        Divider()
        RowItem("Panorámica solo en el mapa", "Más mapa a los lados; menús y batallas conservan su forma.", role = Role.RadioButton,
            onClick = { s.setScreenMode(g, "wide_safe"); rev++ }) { Radio(mode == "wide_safe") }
        Divider()
        RowItem("Panorámica completa (experimental)", "Estira el área visible incluso en batallas y menús.", role = Role.RadioButton,
            onClick = { s.setScreenMode(g, "wide"); rev++ }) { Radio(mode == "wide") }
    }

    Glass(Modifier.fillMaxWidth()) {
        RowItem("Pantalla retro", "Líneas finas como de tele antigua sobre la imagen.",
            role = Role.Switch, onClick = { s.setRetro(g, !retro); rev++ }) { Toggle(retro) }
        Divider()
        RowItem("Mostrar contador de FPS", "Muestra los cuadros por segundo en la esquina superior izquierda.",
            role = Role.Switch, onClick = { s.saveCompat(g, compat.copy(showFps = !compat.showFps)) }) { Toggle(compat.showFps) }
        Divider()
        RowItem(
            "Traducir este juego",
            if (!s.translateOn) "Primero activa «Traducir mientras juegas» en Ajustes → Traducción."
            else if (s.translateProvider == "deepl" && !s.hasDeeplKey) "Falta tu clave de DeepL en Ajustes → Traducción."
            else "Traduce el texto del juego al idioma elegido. No traduce texto dibujado en imágenes.",
            role = Role.Switch,
            onClick = { s.setTranslateGame(g, !tr); rev++ },
        ) { Toggle(tr) }
    }

    var tilt by remember(g.path, rev) { mutableIntStateOf(s.tilt(g)) }
    Label("Profundidad (experimental)")
    Glass(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Segmented(Depth.names, Depth.modeOf(tilt)) { tilt = Depth.angleOf(it); s.setTilt(g, tilt) }
            T("Inclina la imagen hacia atrás con perspectiva. Sin medir todavía en la Thor.", 12.sp, FontWeight.Medium, c.muted)
            if (tilt > 0) Row(verticalAlignment = Alignment.CenterVertically) {
                T("Inclinación", 12.sp, FontWeight.Bold, c.muted)
                Slider(
                    tilt.toFloat(), { tilt = it.roundToInt() }, onValueChangeFinished = { s.setTilt(g, tilt) },
                    valueRange = 5f..Depth.MAX.toFloat(), modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                    colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent, inactiveTrackColor = c.line),
                )
                T("$tilt°", 12.sp, FontWeight.Bold)
            }
        }
    }
    T("Los cambios de pantalla se aplican la próxima vez que abras el juego.", 12.sp, FontWeight.Medium, c.muted)
}

@Composable
private fun GameEngineTab(s: AppState, g: Game, profile: io.github.nikalbazu24.gahvoria.core.GameProfile, compat: GameCompat) {
    val c = LocalColors.current
    val classic = s.classicAvailable()
    val autoPick = if (profile.recommendedEngine == Game.ENGINE_CLASSIC && classic) "clásico" else "moderno"

    Glass(Modifier.fillMaxWidth()) {
        val options = listOf(
            Triple(
                Game.ENGINE_AUTO, "Automático",
                (if (profile.label.isNotEmpty()) "${profile.label}: " else "") +
                    "usa el motor $autoPick porque ${profile.engineReason}. Si falla al abrir, prueba el otro y recuerda el que funciona.",
            ),
            Triple(Game.ENGINE_MODERN, "Moderno", "Ruby 3.1. Para la mayoría de juegos actuales."),
            Triple(Game.ENGINE_CLASSIC, "Clásico", if (classic) "Ruby 1.8. Para juegos antiguos de RPG Maker XP." else "No incluido en esta versión."),
        )
        options.forEachIndexed { i, (id, name, detail) ->
            if (i > 0) Divider()
            val enabled = id != Game.ENGINE_CLASSIC || classic
            RowItem(
                name, detail, role = Role.RadioButton,
                onClick = if (enabled) ({ s.changeGame(g.path) { it.copy(engine = id) } }) else null,
            ) { Radio(g.engine == id) }
        }
    }

    Label("Caché y compatibilidad")
    Glass(Modifier.fillMaxWidth()) {
        RowItem(
            "Caché de rutas (pathCache)",
            "Acelera la carga de archivos. Apágalo si el juego crea o renombra archivos al vuelo.",
            role = Role.Switch,
            onClick = { s.saveCompat(g, compat.copy(pathCache = !compat.pathCache)) },
        ) { Toggle(compat.pathCache) }
        Divider()
        RowItem(
            "Regenerar caché del juego",
            "Limpia scripts compilados y caché tras mover o actualizar archivos. Nunca toca tus partidas.",
            onClick = { s.regenerateCache(g) },
        ) { T("Regenerar", 12.sp, FontWeight.Bold, c.accent) }
        Divider()
        RowItem(
            "Liberar memoria en pausa (Ruby 1.8)",
            "Ejecuta limpieza de memoria mientras estás quieto en el mapa para reducir parones al cambiar de zona.",
            role = Role.Switch,
            onClick = { s.saveCompat(g, compat.copy(idleGc = !compat.idleGc)) },
        ) { Toggle(compat.idleGc) }
        Divider()
        RowItem(
            "Modo RPG Maker XP puro (sin Essentials)",
            "Desactiva parches exclusivos de Pokémon Essentials para juegos RMXP fuera de ese ecosistema.",
            role = Role.Switch,
            onClick = { s.saveCompat(g, compat.copy(pureRmxp = !compat.pureRmxp)) },
        ) { Toggle(compat.pureRmxp) }
    }

    Label("Parches experimentales (medir en Thor)")
    Glass(Modifier.fillMaxWidth()) {
        RowItem(
            "Parche de texto superpuesto",
            "Desactiva la caché de glifos si ves líneas de texto montadas entre sí.",
            role = Role.Switch,
            onClick = { s.saveCompat(g, compat.copy(textPatch = !compat.textPatch)) },
        ) { Toggle(compat.textPatch) }
        Divider()
        RowItem(
            "Modo seguro GPU Adreno",
            "Activa opciones seguras de OpenGL ES (subImageFix, sin blitting) ante fallos de texturas en Snapdragon / AYN Thor.",
            role = Role.Switch,
            onClick = { s.saveCompat(g, compat.copy(adrenoSafe = !compat.adrenoSafe)) },
        ) { Toggle(compat.adrenoSafe) }
    }

    val last = remember(g.path) { s.lastLoad(g) }
    Glass(Modifier.fillMaxWidth()) {
        RowItem("Última carga", last?.let { LoadTimes.summary(it) } ?: "Todavía no hay tiempos: aparecen después de abrir el juego.")
    }
    val coverSource = s.covers.source(g)
    val coverText = when (coverSource) {
        Covers.Source.CUSTOM -> "Carátula personalizada por ti."
        Covers.Source.WEB -> s.covers.credit(g) ?: "Imagen oficial de Internet."
        Covers.Source.FOLDER -> "Imagen de la carpeta del juego."
        Covers.Source.NONE -> "Dibujada por Gahvoria."
    }
    Glass(Modifier.fillMaxWidth()) {
        RowItem("Carátula", coverText, onClick = { s.coverEditorFor = g }) { T("Editar", 12.sp, FontWeight.Bold, c.accent) }
    }
    var updateUrl by remember(g.path, s.updateUrlTick) { mutableStateOf(s.gameUpdateUrl(g)) }
    val activeNotice = s.updateNoticeFor(g)
    Glass(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                T("Avisos de actualización", 14.sp, FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                if (activeNotice != null) Tag("Nueva v${activeNotice.availableVersion}", c.ok)
            }
            T(
                "Opcional: pega el enlace oficial de GitHub o versión del creador para que la campana te avise cuando salga una nueva versión. También detecta archivos nuevos en Descargas.",
                12.sp, FontWeight.Medium, c.muted,
            )
            Field(updateUrl, "https://github.com/creador/juego") { updateUrl = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton("Guardar enlace", Modifier.weight(1f)) { s.setGameUpdateUrl(g, updateUrl) }
                if (s.gameUpdateUrl(g).isNotEmpty()) {
                    SecondaryButton("Quitar", Modifier.width(96.dp)) {
                        updateUrl = ""
                        s.setGameUpdateUrl(g, "")
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------- add & install (side-by-side on Thor)

@Composable
fun AddScreen(s: AppState) {
    val c = LocalColors.current
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) s.inspectFolder(Storage.pathOf(uri))
    }
    val archivePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) s.pickZip(uri)
    }

    Page("Instalar o añadir") {
        if (!s.hasAccess) {
            Glass(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    T("Permiso necesario", 16.sp, FontWeight.ExtraBold)
                    T("Primero da acceso a tus archivos en Ajustes. Después vuelve aquí para añadir o descomprimir juegos.", 13.sp, FontWeight.Medium, c.muted)
                    PrimaryButton("Ir a Ajustes", Modifier.fillMaxWidth()) { s.tab = Tab.SETTINGS }
                }
            }
            return@Page
        }

        val archiveCard = @Composable { mod: Modifier ->
            Column(mod, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Glass(Modifier.fillMaxWidth(), radius = 22.dp) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Tag(".ZIP · .RAR · .7Z", c.accent)
                        T("Extraer e instalar", 17.sp, FontWeight.ExtraBold)
                        T("Descomprime en segundo plano en Juegos/, crea el acceso para tu frontend y añade el juego automáticamente.",
                            13.sp, FontWeight.Medium, c.muted)
                        PrimaryButton(
                            if (s.zipPick == null) "Elegir archivo comprimido" else "Elegir otro archivo",
                            Modifier.fillMaxWidth(),
                            enabled = s.zipProgress == null,
                        ) { archivePicker.launch(arrayOf("*/*")) }
                    }
                }
                s.zipPick?.let { pick ->
                    Glass(Modifier.fillMaxWidth(), radius = 18.dp) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            T(pick.name, 13.sp, FontWeight.ExtraBold)
                            if (pick.plan != null) {
                                T("✓ Juego detectado (${pick.kind.label}): ${pick.plan.files} archivos.", 12.sp, FontWeight.Bold, c.ok)
                                PrimaryButton("Instalar ahora", Modifier.fillMaxWidth(), enabled = s.zipProgress == null) { s.installZip() }
                            } else {
                                T(pick.problem ?: "No encontré un juego válido dentro del archivo.", 12.sp, FontWeight.SemiBold, c.warn)
                            }
                        }
                    }
                }
            }
        }

        val folderCard = @Composable { mod: Modifier ->
            val f = s.found
            Column(mod, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Glass(Modifier.fillMaxWidth(), radius = 22.dp) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Tag("CARPETA EXISTENTE", c.accent3)
                        T("Añadir carpeta ya extraída", 17.sp, FontWeight.ExtraBold)
                        T("Apunta a la carpeta donde está Game.ini o Data. Gahvoria la lee sin mover ni tocar tus archivos.",
                            13.sp, FontWeight.Medium, c.muted)
                        SecondaryButton(if (f == null) "Elegir carpeta" else "Elegir otra carpeta", Modifier.fillMaxWidth()) { folderPicker.launch(null) }
                        s.addMessage?.let { T(it, 12.sp, FontWeight.SemiBold, c.warn) }
                    }
                }
                if (f != null) {
                    val i = f.inspection
                    Glass(Modifier.fillMaxWidth(), radius = 18.dp) {
                        RowItem("Motor", i.engineLabel) {
                            val (t, col) = when (i.support) {
                                Support.PLAYABLE -> "Listo" to c.ok
                                Support.NEXT_PHASE -> "Próxima fase" to c.warn
                                Support.RESEARCH -> "En investigación" to c.warn
                                Support.NOT_A_GAME -> "No es un juego" to c.warn
                            }
                            T(t, 12.sp, FontWeight.Bold, col)
                        }
                        Divider(); RowItem("Título", i.title)
                        Divider(); RowItem("Carpeta", f.dir.absolutePath)
                    }
                    if (i.support == Support.NOT_A_GAME) {
                        T("No encontré los archivos de un juego en esta carpeta. Elige la carpeta con Game.ini, Data o project.godot.", 12.sp, FontWeight.Medium, c.muted)
                    } else {
                        if (i.support != Support.PLAYABLE) T("Puedes añadirlo para tenerlo a mano; se podrá jugar cuando su motor esté listo.", 12.sp, FontWeight.Medium, c.muted)
                        PrimaryButton("Añadir a la biblioteca", Modifier.fillMaxWidth()) { s.addFound() }
                    }
                }
            }
        }

        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth >= 600.dp) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    archiveCard(Modifier.weight(1f))
                    folderCard(Modifier.weight(1f))
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    archiveCard(Modifier.fillMaxWidth())
                    folderCard(Modifier.fillMaxWidth())
                }
            }
        }
    }
}

// -------------------------------------------------------------------- updates (two-column on Thor)

@Composable
fun UpdatesScreen(s: AppState) {
    val c = LocalColors.current
    val u = s.update
    Page("Actualizaciones") {
        val heroCard = @Composable { mod: Modifier ->
            Glass(mod, radius = 24.dp) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val badge = when (u) {
                        is UpdateState.Available, is UpdateState.Downloading, is UpdateState.Ready -> "Nueva versión"
                        is UpdateState.UpToDate -> "Estás al día"
                        is UpdateState.Offline -> "Sin conexión"
                        is UpdateState.NoStable -> "Sin versión estable"
                        is UpdateState.Failed -> "No se pudo"
                        else -> "Versión instalada"
                    }
                    Tag(badge.uppercase(), c.accent)
                    val shown = when (u) {
                        is UpdateState.Available -> u.release.versionName
                        is UpdateState.Downloading -> u.release.versionName
                        is UpdateState.Ready -> u.release.versionName
                        else -> BuildConfig.VERSION_NAME
                    }
                    T("Gahvoria $shown", 28.sp, FontWeight.ExtraBold)
                    T(
                        when (u) {
                            is UpdateState.Available -> "Tienes la ${BuildConfig.VERSION_NAME}. Se descarga, se comprueba que sea Gahvoria y luego Android te pide confirmar. Tus juegos y partidas no se tocan."
                            is UpdateState.Downloading -> "Descargando… No cierres Gahvoria."
                            is UpdateState.Ready -> "Lista para instalar. Android te pedirá confirmar."
                            is UpdateState.UpToDate -> "No hay una versión más nueva."
                            is UpdateState.Offline -> "No pude revisar. Comprueba tu conexión."
                            is UpdateState.NoStable -> "Todavía no hay una versión estable publicada. Elige «Todas las versiones» para recibir las de prueba."
                            is UpdateState.Failed -> u.message
                            is UpdateState.Checking -> "Buscando…"
                            else -> "Gahvoria nunca instala nada sin que lo confirmes."
                        },
                        13.sp, FontWeight.Medium, c.muted,
                    )
                    if (u is UpdateState.Downloading) ProgressBar(u.progress)
                    when (u) {
                        is UpdateState.Available -> PrimaryButton("Descargar e instalar", Modifier.fillMaxWidth()) { s.downloadUpdate(u.release) }
                        is UpdateState.Ready -> PrimaryButton("Instalar", Modifier.fillMaxWidth()) { s.installReady(u) }
                        is UpdateState.Downloading, is UpdateState.Checking -> {}
                        else -> PrimaryButton("Buscar actualización", Modifier.fillMaxWidth()) { s.checkUpdate() }
                    }
                }
            }
        }
        val channelCards = @Composable { mod: Modifier ->
            Column(mod, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Glass(Modifier.fillMaxWidth()) {
                    RowItem(
                        "Todas las versiones",
                        "Recibes cada mejora en cuanto está lista.",
                        role = Role.RadioButton,
                        onClick = { s.chooseChannel(io.github.nikalbazu24.gahvoria.core.UpdateChannel.DEV) },
                    ) { Radio(s.updateChannel == io.github.nikalbazu24.gahvoria.core.UpdateChannel.DEV) }
                    Divider()
                    RowItem(
                        "Solo versiones estables",
                        "Recibes únicamente las marcadas como estables.",
                        role = Role.RadioButton,
                        onClick = { s.chooseChannel(io.github.nikalbazu24.gahvoria.core.UpdateChannel.STABLE) },
                    ) { Radio(s.updateChannel == io.github.nikalbazu24.gahvoria.core.UpdateChannel.STABLE) }
                }
                Glass(Modifier.fillMaxWidth()) {
                    RowItem("Buscar sola", "Al abrir Gahvoria, como mucho cada 6 horas.", role = Role.Switch,
                        onClick = { s.chooseAutoCheck(!s.autoCheck) }) { Toggle(s.autoCheck) }
                    Divider()
                    RowItem("Última comprobación", if (s.lastCheck == 0L) "Nunca" else DateUtils.getRelativeTimeSpanString(s.lastCheck,
                        System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString())
                }
            }
        }

        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth >= 600.dp) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    heroCard(Modifier.weight(1f))
                    channelCards(Modifier.weight(1f))
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    heroCard(Modifier.fillMaxWidth())
                    channelCards(Modifier.fillMaxWidth())
                }
            }
        }
    }
}

// -------------------------------------------------------------------- settings (full-width dual-pane on Thor)

private enum class Sec(val title: String, val hint: String, val words: String) {
    ESSENTIAL("Lo esencial", "Acceso a tus archivos", "acceso permiso archivos"),
    CONTROLLER("Mando global", "Botones y combos (AYN Thor)", "mando control gamepad botones combos thor turbo autofire"),
    FILES("Frontends y accesos", "Díptico, Daijishō, ES-DE", "accesos launcher frontend diptico daijisho es-de cocoon iisu carpeta atajos"),
    LOOK("Apariencia", "Claro, oscuro y 11 paletas", "apariencia colores paleta estilo tema modo oscuro claro sistema icono"),
    COVERS("Carátulas", "Imágenes de los juegos", "caratulas portadas imagenes internet catalogo"),
    TRANSLATE("Traducción", "Juegos en otro idioma", "traduccion traductor idioma ingles"),
    REPORTS("Informes", "Cuando un juego falla", "informes errores enviar drive"),
    CREATOR("Creadores", "Probar tu fan game", "creadores creador panel fangame juego propio errores informes chequeo"),
    ABOUT("Acerca de", "Versión e introducción", "acerca version introduccion licencias motor");

    fun matches(q: String): Boolean {
        val n = q.trim().lowercase()
        if (n.isEmpty()) return true
        val flat = java.text.Normalizer.normalize(n, java.text.Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")
        return title.lowercase().contains(n) || hint.lowercase().contains(n) || words.contains(flat)
    }
}

@Composable
private fun secColor(sec: Sec): Color {
    val c = LocalColors.current
    return when (sec) {
        Sec.ESSENTIAL -> c.accent
        Sec.CONTROLLER -> c.ok
        Sec.FILES -> c.accent3
        Sec.LOOK -> c.accent2
        Sec.COVERS -> c.ok
        Sec.TRANSLATE -> c.accent2
        Sec.REPORTS -> c.warn
        Sec.CREATOR -> c.accent3
        Sec.ABOUT -> c.muted
    }
}

@Composable
fun SettingsScreen(s: AppState) {
    val c = LocalColors.current
    var query by remember { mutableStateOf("") }
    var open by remember { mutableStateOf<Sec?>(null) }
    var picked by remember { mutableStateOf(Sec.ESSENTIAL) }
    val shown = Sec.entries.filter { it.matches(query) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 600.dp
        if (wide) {
            Row(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.width(228.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    T("Ajustes", 21.sp, FontWeight.ExtraBold, modifier = Modifier.height(40.dp))
                    SettingsSearch(query) { query = it }
                    for (sec in Sec.entries) {
                        val on = sec == picked && query.isBlank()
                        val dim = !sec.matches(query)
                        val col = secColor(sec)
                        val shape = RoundedCornerShape(14.dp)
                        Row(
                            Modifier.fillMaxWidth().press(shape, role = Role.Tab) { picked = sec; query = "" }
                                .background(if (on) col.copy(alpha = .22f) else c.glass, shape)
                                .border(if (on) 1.5.dp else 1.dp, if (on) col else c.line, shape)
                                .padding(horizontal = 12.dp, vertical = 10.dp).alpha(if (dim) .4f else 1f),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(9.dp).clip(CircleShape).background(col))
                            Spacer(Modifier.size(10.dp))
                            Column {
                                T(sec.title, 13.sp, FontWeight.Bold)
                                T(sec.hint, 11.sp, FontWeight.Medium, c.muted, maxLines = 1)
                            }
                        }
                    }
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 48.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val list = if (query.isBlank()) listOf(picked) else shown
                    if (list.isEmpty()) T("No encontré ese ajuste.", 13.sp, FontWeight.Medium, c.muted)
                    for (sec in list) { Label(sec.title, secColor(sec)); SecContent(s, sec) }
                    Spacer(Modifier.height(8.dp))
                }
            }
        } else {
            val cur = open
            if (cur != null && query.isBlank()) {
                BackHandler { open = null }
                Page(cur.title, onBack = { open = null }) { SecContent(s, cur) }
            } else Page("Ajustes") {
                SettingsSearch(query) { query = it }
                if (shown.isEmpty()) T("No encontré ese ajuste.", 13.sp, FontWeight.Medium, c.muted)
                Glass(Modifier.fillMaxWidth()) {
                    shown.forEachIndexed { i, sec ->
                        if (i > 0) Divider()
                        RowItem(sec.title, sec.hint, onClick = { open = sec; query = "" }) {
                            Box(Modifier.size(9.dp).clip(CircleShape).background(secColor(sec)))
                            Spacer(Modifier.size(10.dp))
                            T("›", 18.sp, FontWeight.Bold, c.faint)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SettingsSearch(query: String, hint: String = "Buscar un ajuste", onChange: (String) -> Unit) {
    val c = LocalColors.current
    val shape = RoundedCornerShape(13.dp)
    androidx.compose.foundation.text.BasicTextField(
        query, onChange, singleLine = true,
        textStyle = androidx.compose.ui.text.TextStyle(color = c.ink, fontSize = 13.sp, fontWeight = FontWeight.Medium, fontFamily = Montserrat),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(c.accent),
        modifier = Modifier.fillMaxWidth().background(c.glass, shape).border(1.dp, c.line, shape).padding(horizontal = 13.dp, vertical = 10.dp),
        decorationBox = { inner -> Box { if (query.isEmpty()) T(hint, 13.sp, FontWeight.Medium, c.faint); inner() } },
    )
}

@Composable
private fun SecContent(s: AppState, sec: Sec) {
    val c = LocalColors.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (sec) {
            Sec.ESSENTIAL -> {
                Glass(Modifier.fillMaxWidth()) {
                    RowItem(
                        "Acceso a tus archivos",
                        if (s.hasAccess) "Concedido. Gahvoria lee tus juegos y guarda las partidas junto a ellos."
                        else "Necesario para abrir juegos y guardar partidas junto a ellos.",
                        onClick = if (s.hasAccess) null else ({ s.askAccess() }),
                    ) {
                        T(if (s.hasAccess) "Listo" else "Dar acceso", 12.sp, FontWeight.Bold, if (s.hasAccess) c.ok else c.accent)
                    }
                }
            }
            Sec.CONTROLLER -> {
                T("Este perfil se usa en todos los juegos que no tengan su propio mapeo personalizado. Configura tu AYN Thor una sola vez.", 12.sp, FontWeight.Medium, c.muted)
                ControllerEditor(s, game = null)
            }
            Sec.FILES -> {
                val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
                    if (uri != null) Storage.pathOf(uri)?.let { s.createShortcuts(it) }
                }
                Glass(Modifier.fillMaxWidth()) {
                    RowItem(
                        "Carpeta de accesos (.gahvoria)",
                        (s.shortcutsPath ?: "Todavía no creada. Se propone ROMs/Gahvoria.") +
                            "\nCompatible con Díptico, Daijishō, ES-DE, Cocoon e iiSU. Al añadir o renombrar un juego los accesos se actualizan solos.",
                    )
                    Divider()
                    RowItem("Elegir carpeta", null, onClick = { folderPicker.launch(null) }) { T("Elegir", 12.sp, FontWeight.Bold, c.accent) }
                    Divider()
                    RowItem(if (s.shortcutsOn) "Actualizar accesos" else "Crear accesos", null, onClick = { s.createShortcuts() }) {
                        T(if (s.shortcutsOn) "Actualizar" else "Crear", 12.sp, FontWeight.Bold, c.accent)
                    }
                }
            }
            Sec.LOOK -> {
                Segmented(listOf("Sistema", "Oscuro", "Claro"), ThemeMode.entries.indexOf(s.mode)) { s.chooseMode(ThemeMode.entries[it]) }
                Glass(Modifier.fillMaxWidth()) {
                    RowItem(
                        "Cambiar también el icono",
                        "El nuevo icono de Gahvoria en tu inicio toma los colores elegidos.",
                        role = Role.Switch,
                        onClick = { s.chooseIconFollows(!s.iconFollows) },
                    ) { Toggle(s.iconFollows) }
                }
                Glass(Modifier.fillMaxWidth()) {
                    Palettes.all.forEachIndexed { i, p ->
                        if (i > 0) Divider()
                        RowItem(p.name, if (i == 0) "Principal" else null, role = Role.RadioButton, onClick = { s.choosePalette(p.id) }) {
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                for (v in listOf(p.dark.accent, p.dark.accent2, p.dark.accent3)) {
                                    Box(Modifier.size(18.dp).clip(CircleShape).background(Color(v.toInt())).border(2.dp, c.bg2, CircleShape))
                                }
                            }
                            Spacer(Modifier.size(12.dp))
                            Radio(s.palette == p.id)
                        }
                    }
                }
            }
            Sec.COVERS -> Glass(Modifier.fillMaxWidth()) {
                RowItem(
                    "Buscar imágenes en Internet",
                    "Busca la carátula cuando el juego está en el catálogo de portadas; si no, usa la de su carpeta. Tus carátulas personalizadas siempre tienen prioridad.",
                    role = Role.Switch,
                    onClick = { s.chooseCoversOnline(!s.coversOnline) },
                ) { Toggle(s.coversOnline) }
            }
            Sec.REPORTS -> Glass(Modifier.fillMaxWidth()) {
                RowItem(
                    "Envío de informes",
                    if (s.canSendReports) "Activado. Solo se envían cuando tú tocas Enviar informe."
                    else "Esta versión solo puede copiarlos.",
                )
                Divider()
                RowItem("Último error de cada juego", "Está en las opciones de ese juego.")
            }
            Sec.TRANSLATE -> {
                Glass(Modifier.fillMaxWidth()) {
                    RowItem(
                        "Traducir mientras juegas",
                        "Apagado hasta que lo actives. Después eliges en qué juegos, en sus opciones → Pantalla.",
                        role = Role.Switch,
                        onClick = { s.chooseTranslateOn(!s.translateOn) },
                    ) { Toggle(s.translateOn) }
                }
                if (s.translateOn) {
                    Label("Con qué traducir")
                    Glass(Modifier.fillMaxWidth()) {
                        RowItem(
                            "En el teléfono (gratis)",
                            "Traductor de Google sin conexión. Baja un paquete de idioma la primera vez (necesita Internet). Calidad modesta.",
                            role = Role.RadioButton,
                            onClick = { s.chooseTranslateProvider("mlkit") },
                        ) { Radio(s.translateProvider == "mlkit") }
                        Divider()
                        RowItem(
                            "DeepL con tu propia clave",
                            "Mejor calidad. La clave y el gasto son tuyos; Gahvoria no incluye ninguna.",
                            role = Role.RadioButton,
                            onClick = { s.chooseTranslateProvider("deepl") },
                        ) { Radio(s.translateProvider == "deepl") }
                        if (s.translateProvider == "deepl") {
                            Divider()
                            var key by remember { mutableStateOf("") }
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                val shape = RoundedCornerShape(14.dp)
                                androidx.compose.foundation.text.BasicTextField(
                                    key, { key = it }, singleLine = true,
                                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                                    textStyle = androidx.compose.ui.text.TextStyle(color = c.ink, fontSize = 14.sp, fontWeight = FontWeight.Medium, fontFamily = Montserrat),
                                    cursorBrush = androidx.compose.ui.graphics.SolidColor(c.accent),
                                    modifier = Modifier.fillMaxWidth().background(c.glass, shape).border(1.dp, c.line, shape).padding(14.dp),
                                    decorationBox = { inner -> Box { if (key.isEmpty()) T(if (s.hasDeeplKey) "Clave guardada en este teléfono" else "Pega tu clave de DeepL", 14.sp, FontWeight.Medium, c.faint); inner() } },
                                )
                                SecondaryButton("Guardar y comprobar clave", Modifier.fillMaxWidth(), enabled = key.isNotBlank()) { s.saveDeeplKey(key); key = "" }
                                s.deeplState?.let { T(it, 12.sp, FontWeight.SemiBold, c.muted) }
                            }
                        }
                    }
                    Label("Traducir a")
                    Glass(Modifier.fillMaxWidth()) {
                        listOf("es" to "Español", "en" to "Inglés", "pt" to "Portugués").forEachIndexed { i, (id, name) ->
                            if (i > 0) Divider()
                            RowItem(name, null, role = Role.RadioButton, onClick = { s.chooseTranslateTarget(id) }) { Radio(s.translateTarget == id) }
                        }
                    }
                    Label("Memoria")
                    val total = remember(s.translationsVersion, s.coverVersion) { s.translationsTotal() }
                    val status = remember(s.translationsVersion, s.coverVersion) { s.translateStatus() }
                    Glass(Modifier.fillMaxWidth()) {
                        RowItem("Traducciones guardadas", "${total.first} frases · ${io.github.nikalbazu24.gahvoria.data.Translations.humanSize(total.second)}. Se reutilizan al reabrir el juego, sin esperar.")
                        if (status != null) { Divider(); RowItem("Último aviso del traductor", status.second) }
                        Divider()
                        RowItem(
                            "Borrar traducciones guardadas",
                            "Solo borra esta memoria. No toca juegos ni partidas.",
                            titleColor = c.accent,
                            onClick = { s.clearTranslations() },
                        ) { T("Borrar", 12.sp, FontWeight.Bold, c.accent) }
                    }
                }
            }
            Sec.CREATOR -> {
                Glass(Modifier.fillMaxWidth()) {
                    RowItem(
                        "Modo creador",
                        "Para quien hace un fan game: chequeo del juego, historial de errores y pedidos de ajuste.",
                        role = Role.Switch,
                        onClick = { s.chooseCreatorMode(!s.creatorMode) },
                    ) { Toggle(s.creatorMode) }
                    if (s.creatorMode) {
                        Divider()
                        RowItem("Abrir el panel de creador", "Marca tus juegos y míralos uno por uno.", onClick = { s.openCreator() }) {
                            T("→", 16.sp, FontWeight.Bold, c.faint)
                        }
                    }
                }
                T("Es opcional. Con el modo apagado, Gahvoria se ve igual que para cualquier jugador.", 12.sp, FontWeight.Medium, c.muted)
            }
            Sec.ABOUT -> Glass(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Cartridge(52.dp)
                    Spacer(Modifier.size(14.dp))
                    Column {
                        T("Gahvoria", 16.sp, FontWeight.Bold)
                        T("Versión ${BuildConfig.VERSION_NAME}", 12.sp, FontWeight.Medium, c.muted)
                    }
                }
                Divider()
                RowItem("Motor de juego", "mkxp-z (licencia GPL 2.0), moderno y clásico.")
                Divider()
                RowItem("Tipografía", "Montserrat (SIL Open Font License).")
                Divider()
                RowItem("Código", "github.com/nikalbazu24/Gahvoria")
                Divider()
                RowItem("Ver introducción", null, onClick = { s.showIntro() }) { T("→", 16.sp, FontWeight.Bold, c.faint) }
            }
        }
    }
}
