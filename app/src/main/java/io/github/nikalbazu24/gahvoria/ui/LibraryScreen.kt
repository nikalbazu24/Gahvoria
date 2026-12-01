package io.github.nikalbazu24.gahvoria.ui

import android.text.format.DateUtils
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.nikalbazu24.gahvoria.core.Game
import io.github.nikalbazu24.gahvoria.core.Saves
import io.github.nikalbazu24.gahvoria.core.Support
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.absoluteValue

/**
 * Brand-new Gahvoria v2 Library:
 *  - Command bar with game counter, instant search (when 4+ games) and Showcase <-> Grid switcher.
 *  - Tactile Cartridge cards with top grip notch, engine pill, custom/official/local cover art and D-pad focus rings.
 *  - Showcase mode (hero carousel + live deck) AND Grid mode (fast multi-column browsing for big collections).
 */
@Composable
fun LibraryScreen(s: AppState) {
    val c = LocalColors.current
    var query by remember { mutableStateOf("") }
    var searchOpen by remember { mutableStateOf(false) }

    val visibleGames = remember(s.games, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) s.games else s.games.filter { it.title.lowercase().contains(q) }
    }

    Column(Modifier.fillMaxSize()) {
        CommandHeader(
            s = s,
            searchOpen = searchOpen,
            onToggleSearch = { searchOpen = !searchOpen; if (!searchOpen) query = "" },
        )
        if (searchOpen && s.games.isNotEmpty()) {
            Box(Modifier.padding(horizontal = 18.dp, vertical = 4.dp)) {
                SettingsSearch(query, hint = "Buscar juego en tu biblioteca…") { query = it }
            }
        }
        if (s.games.isEmpty()) {
            EmptyDeck(s)
            return
        }
        if (visibleGames.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                T("No encontré «$query» en tu biblioteca.", 14.sp, FontWeight.SemiBold, c.muted)
            }
            return
        }

        if (s.libraryView == "grid") {
            GridDeck(s, visibleGames)
        } else {
            ShowcaseDeck(s, visibleGames)
        }
    }
}

@Composable
private fun CommandHeader(s: AppState, searchOpen: Boolean, onToggleSearch: () -> Unit) {
    val c = LocalColors.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Cartridge(28.dp)
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                T("Gahvoria", 18.sp, FontWeight.ExtraBold)
                if (s.games.isNotEmpty()) {
                    T(
                        "${s.games.size}",
                        11.sp,
                        FontWeight.ExtraBold,
                        c.accent,
                        Modifier.clip(CircleShape).background(c.accent.copy(alpha = .16f)).padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }

        val u = s.update
        if (u is UpdateState.Available || u is UpdateState.Ready || u is UpdateState.Downloading) {
            val name = when (u) {
                is UpdateState.Available -> u.release.versionName
                is UpdateState.Ready -> u.release.versionName
                is UpdateState.Downloading -> u.release.versionName
                else -> ""
            }
            Row(
                Modifier.press(CircleShape) { s.tab = Tab.UPDATES }
                    .background(c.ok.copy(alpha = .16f), CircleShape)
                    .border(1.dp, c.ok.copy(alpha = .4f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(c.ok))
                Spacer(Modifier.width(6.dp))
                T("v$name", 11.sp, FontWeight.ExtraBold, c.ok)
            }
        }

        if (s.games.size >= 4) {
            val sShape = RoundedCornerShape(12.dp)
            Box(
                Modifier.press(sShape, onClick = onToggleSearch)
                    .background(if (searchOpen) c.accent.copy(alpha = .2f) else c.glass, sShape)
                    .border(1.dp, if (searchOpen) c.accent else c.line, sShape)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
            ) { T(if (searchOpen) "×" else "Buscar", 11.sp, FontWeight.Bold, if (searchOpen) c.accent else c.ink) }
        }

        if (s.games.isNotEmpty()) {
            val isGrid = s.libraryView == "grid"
            val vShape = RoundedCornerShape(12.dp)
            Row(Modifier.background(c.glass, vShape).border(1.dp, c.line, vShape).padding(3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                val pill = RoundedCornerShape(9.dp)
                Box(
                    Modifier.press(pill) { s.chooseLibraryView("showcase") }
                        .background(if (!isGrid) c.accent else Color.Transparent, pill)
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                ) { T("Cartucho", 10.sp, FontWeight.ExtraBold, if (!isGrid) c.onAccent else c.muted) }
                Box(
                    Modifier.press(pill) { s.chooseLibraryView("grid") }
                        .background(if (isGrid) c.accent else Color.Transparent, pill)
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                ) { T("Cuadrícula", 10.sp, FontWeight.ExtraBold, if (isGrid) c.onAccent else c.muted) }
            }
        }
    }
}

@Composable
private fun GridDeck(s: AppState, games: List<Game>) {
    val c = LocalColors.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val cols = when {
            maxWidth >= 900.dp -> 4
            maxWidth >= 560.dp -> 3
            else -> 2
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(cols),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(games, key = { it.path }) { g ->
                Box(Modifier.fillMaxWidth().aspectRatio(0.75f)) {
                    CartridgeCard(s, g, Modifier.fillMaxSize()) { s.play(g) }
                    val optShape = CircleShape
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(8.dp)
                            .press(optShape) { s.optionsFor = g }
                            .background(Color(0xB80D0E12), optShape)
                            .border(1.dp, Color.White.copy(alpha = .2f), optShape)
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                    ) { T("•••", 11.sp, FontWeight.ExtraBold, Color.White) }
                }
            }
        }
    }
}

@Composable
private fun ShowcaseDeck(s: AppState, games: List<Game>) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > maxHeight && maxWidth > 600.dp
        val start = s.selected.coerceIn(0, games.lastIndex)
        val pager = rememberPagerState(initialPage = start) { games.size }
        val scope = rememberCoroutineScope()
        LaunchedEffect(pager) { snapshotFlow { pager.currentPage }.collect { s.selected = it } }
        LaunchedEffect(games.size, s.selected) {
            val target = s.selected.coerceIn(0, games.lastIndex)
            if (pager.currentPage != target) pager.scrollToPage(target)
        }
        val game = games[pager.currentPage.coerceIn(0, games.lastIndex)]
        val coverH = if (wide) (maxHeight - 36.dp).coerceAtMost(330.dp) else 296.dp
        val coverW = coverH * .75f
        val railWidth = if (wide) maxWidth * .48f else maxWidth

        val carousel = @Composable { mod: Modifier ->
            Column(mod, horizontalAlignment = Alignment.CenterHorizontally) {
                HorizontalPager(
                    state = pager,
                    contentPadding = PaddingValues(horizontal = ((railWidth - coverW) / 2).coerceAtLeast(0.dp)),
                    pageSpacing = 22.dp,
                    modifier = Modifier.fillMaxWidth().height(coverH + 22.dp),
                ) { page ->
                    val offset = ((pager.currentPage - page) + pager.currentPageOffsetFraction).absoluteValue.coerceAtMost(1f)
                    CartridgeCard(
                        s = s,
                        g = games[page],
                        modifier = Modifier.size(coverW, coverH).graphicsLayer {
                            val k = 1f - offset * .11f
                            scaleX = k; scaleY = k; alpha = 1f - offset * .42f
                        },
                    ) {
                        scope.launch {
                            if (page == pager.currentPage) s.play(games[page])
                            else pager.animateScrollToPage(page)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Dots(games.size, pager.currentPage)
            }
        }

        if (wide) {
            Row(Modifier.fillMaxSize().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                carousel(Modifier.weight(.48f))
                HeroInfo(s, game, Modifier.weight(.52f).padding(start = 18.dp, end = 26.dp).verticalScroll(rememberScrollState()))
            }
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                carousel(Modifier.fillMaxWidth())
                Spacer(Modifier.height(14.dp))
                HeroInfo(s, game, Modifier.padding(horizontal = 20.dp))
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

/** Tactile Cartridge Card: physical top grip ribs, artwork, Ruby/engine badge and crisp bottom title bar. */
@Composable
fun CartridgeCard(s: AppState, g: Game, modifier: Modifier, onClick: () -> Unit) {
    val c = LocalColors.current
    val shape = RoundedCornerShape(24.dp)
    val paletteColors = listOf(c.accent, c.accent2, c.accent3)
    val seed = g.path.hashCode()

    Box(
        modifier
            .shadow(16.dp, shape, ambientColor = c.accent, spotColor = c.accent)
            .press(shape, onClick = onClick)
            .background(if (c.dark) c.bg2 else Color(0xFF1F2029), shape)
            .border(1.dp, Color.White.copy(alpha = .14f), shape),
    ) {
        val base = if (c.dark) c.bg2 else Color(0xFF22232C)
        Canvas(Modifier.fillMaxSize()) {
            drawFacets(seed, base, paletteColors[(seed and 0xff) % 3], paletteColors[((seed shr 8) and 0xff) % 3])
        }
        val bmp by produceState(s.covers.peekMemory(g), g.path, s.coverVersion) {
            value = withContext(Dispatchers.IO) { s.covers.peek(g) }
        }
        val shown = bmp
        if (shown != null) {
            val instant = remember(g.path) { s.covers.peekMemory(g) != null }
            var on by remember(g.path) { mutableStateOf(instant) }
            LaunchedEffect(Unit) { on = true }
            val a by animateFloatAsState(if (on) 1f else 0f, if (instant) snap() else tween(220), label = "cover")
            Image(shown.asImageBitmap(), null, Modifier.fillMaxSize().graphicsLayer { alpha = a }, contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color(0x55080810), 0.3f to Color.Transparent, 0.6f to Color.Transparent, 1f to Color(0xDD080810))))
        }

        // Cartridge top grip notch + badge
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(4) {
                    Box(Modifier.size(8.dp, 2.5.dp).clip(CircleShape).background(Color.White.copy(alpha = .35f)))
                }
            }
            val engineTag = when {
                g.engine == Game.ENGINE_CLASSIC -> "RUBY 1.8"
                g.engine == Game.ENGINE_MODERN -> "RUBY 3.1"
                g.essentials -> "ESSENTIALS"
                else -> g.kind.label.uppercase()
            }
            T(
                engineTag,
                9.sp,
                FontWeight.ExtraBold,
                Color(0xFFF2F2F6),
                Modifier.clip(CircleShape).background(Color(0x99080810)).padding(horizontal = 8.dp, vertical = 3.dp),
                spacing = .8.sp,
            )
        }

        // Bottom title overlay
        Column(Modifier.align(Alignment.BottomStart).padding(14.dp)) {
            T(g.title, 15.sp, FontWeight.ExtraBold, Color(0xFFF2F2F6), maxLines = 2)
            if (g.playMs > 60_000) {
                T(playTime(g.playMs), 10.sp, FontWeight.SemiBold, Color(0xCCF2F2F6))
            }
        }
    }
}

@Composable
private fun Dots(count: Int, current: Int) {
    val c = LocalColors.current
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(count.coerceAtMost(12)) { i ->
            Box(Modifier.size(if (i == current) 22.dp else 6.dp, 6.dp).clip(CircleShape).background(if (i == current) c.accent else c.faint))
        }
    }
}

@Composable
private fun HeroInfo(s: AppState, g: Game, modifier: Modifier) {
    val c = LocalColors.current
    val support = g.inspection.support
    val saves = remember(g.path, g.lastPlayed) { if (g.kind.isRpgMaker) Saves.list(s.saveDir(g)) else emptyList<File>() }
    val hasCustomCtrl = s.hasGameController(g)

    Column(modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        T(g.title, 26.sp, FontWeight.ExtraBold, maxLines = 2)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val (text, color) = when (support) {
                Support.PLAYABLE -> "Listo para jugar" to c.ok
                Support.NEXT_PHASE -> "Próxima fase" to c.warn
                Support.RESEARCH -> "En investigación" to c.warn
                Support.NOT_A_GAME -> "No reconocido" to c.warn
            }
            T(
                text,
                11.sp,
                FontWeight.ExtraBold,
                color,
                Modifier.clip(CircleShape).background(color.copy(alpha = .16f)).padding(horizontal = 9.dp, vertical = 4.dp),
            )
            T(g.inspection.engineLabel, 12.sp, FontWeight.SemiBold, c.muted)
            if (hasCustomCtrl) {
                T("· Mando propio", 11.sp, FontWeight.Bold, c.accent)
            }
        }

        Glass(Modifier.fillMaxWidth(), radius = 18.dp) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 13.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    T("TU AVENTURA", 10.sp, FontWeight.ExtraBold, c.accent, spacing = 1.5.sp)
                    if (g.playMs > 60_000) T(playTime(g.playMs) + " jugadas", 11.sp, FontWeight.Bold, c.muted)
                }
                Spacer(Modifier.height(4.dp))
                T(progressLine(g, saves.size, support), 13.sp, FontWeight.Medium)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton(
                if (support == Support.PLAYABLE) "Jugar" else "Aún no disponible",
                Modifier.weight(1f),
                enabled = support == Support.PLAYABLE,
                icon = {
                    Canvas(Modifier.size(13.dp)) {
                        val p = androidx.compose.ui.graphics.Path().apply {
                            moveTo(0f, 0f); lineTo(size.width, size.height / 2); lineTo(0f, size.height); close()
                        }
                        drawPath(p, c.onAccent)
                    }
                },
            ) { s.play(g) }
            val shape = RoundedCornerShape(18.dp)
            Box(
                Modifier.size(56.dp).press(shape) { s.optionsFor = g }
                    .background(c.glass, shape).border(1.dp, c.line, shape),
                contentAlignment = Alignment.Center,
            ) { T("•••", 14.sp, FontWeight.ExtraBold) }
        }

        // Quick action pills right under Play
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuickChip("Carátula", Modifier.weight(1f)) { s.coverEditorFor = g }
            QuickChip("Actualizar", Modifier.weight(1f)) { s.startUpdateGame(g) }
            QuickChip("Opciones", Modifier.weight(1f)) { s.optionsFor = g }
        }
    }
}

@Composable
private fun QuickChip(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = LocalColors.current
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier.press(shape, onClick = onClick)
            .background(c.glass, shape).border(1.dp, c.line, shape)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) { T(label, 12.sp, FontWeight.Bold, c.ink, maxLines = 1) }
}

private fun progressLine(g: Game, saves: Int, support: Support): String = when {
    support == Support.NEXT_PHASE -> "Godot llega en la fase 2b del plan."
    support == Support.RESEARCH -> "Unity se evalúa en la fase 4; aún no se puede jugar."
    support == Support.NOT_A_GAME -> "No reconocí el motor de esta carpeta."
    g.lastPlayed == 0L && saves == 0 -> "Empieza una nueva aventura."
    else -> buildString {
        if (g.lastPlayed > 0) append("Última vez " + DateUtils.getRelativeTimeSpanString(g.lastPlayed, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS))
        if (saves > 0) { if (isNotEmpty()) append(" · "); append(if (saves == 1) "1 partida guardada" else "$saves partidas guardadas") }
    }
}

fun playTime(ms: Long): String {
    val min = ms / 60_000
    return if (min < 60) "$min min" else "${min / 60} h ${min % 60} min"
}

@Composable
private fun EmptyDeck(s: AppState) {
    val c = LocalColors.current
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Cartridge(74.dp)
        Spacer(Modifier.height(18.dp))
        T("Tu biblioteca está lista", 24.sp, FontWeight.ExtraBold, align = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        T(
            "Añade una carpeta de RPG Maker / Pokémon Essentials o instala directo desde un archivo .zip, .rar o .7z.",
            14.sp, FontWeight.Medium, c.muted, align = TextAlign.Center,
        )
        Spacer(Modifier.height(22.dp))
        PrimaryButton("Instalar o añadir juego", Modifier.fillMaxWidth(.82f)) { s.tab = Tab.ADD }
        Spacer(Modifier.height(10.dp))
        SecondaryButton("Explorar tienda", Modifier.fillMaxWidth(.82f)) { s.tab = Tab.STORE }
    }
}
