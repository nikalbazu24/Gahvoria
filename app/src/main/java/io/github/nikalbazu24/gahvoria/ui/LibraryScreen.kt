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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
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
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Adaptive Gahvoria Library tailored for both AYN Thor (16:9 handheld landscape) and phones:
 *  - Console mode: Full-bleed Hero Banner where the cover, title, metadata and all primary action
 *    buttons are always completely visible (never clipped), paired with an adaptive Game Shelf.
 *  - Grid mode: Dense edge-to-edge Cover Wall (2-5 columns depending on screen width).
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

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compactH = maxHeight < 460.dp
        Column(Modifier.fillMaxSize()) {
            TopUtilityBar(
                s = s,
                compact = compactH,
                searchOpen = searchOpen,
                onToggleSearch = { searchOpen = !searchOpen; if (!searchOpen) query = "" },
            )
            if (searchOpen && s.games.isNotEmpty()) {
                Box(Modifier.padding(horizontal = 14.dp, vertical = 3.dp)) {
                    SettingsSearch(query, hint = "Filtrar juegos…") { query = it }
                }
            }
            if (s.games.isEmpty()) {
                EmptyDeck(s)
                return@BoxWithConstraints
            }
            if (visibleGames.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    T("No encontré «$query» en tu biblioteca.", 14.sp, FontWeight.SemiBold, c.muted)
                }
                return@BoxWithConstraints
            }

            if (s.libraryView == "grid") {
                CoverWallGrid(s, visibleGames)
            } else {
                ConsoleDashboard(s, visibleGames)
            }
        }
    }
}

@Composable
private fun TopUtilityBar(s: AppState, compact: Boolean, searchOpen: Boolean, onToggleSearch: () -> Unit) {
    val c = LocalColors.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = if (compact) 5.dp else 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Cartridge(if (compact) 22.dp else 26.dp)
        T("Gahvoria", if (compact) 15.sp else 17.sp, FontWeight.ExtraBold)
        if (s.games.isNotEmpty()) {
            T(
                "${s.games.size}",
                11.sp,
                FontWeight.ExtraBold,
                c.accent,
                Modifier.clip(CircleShape).background(c.accent.copy(alpha = .16f)).padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
        Spacer(Modifier.weight(1f))

        if (s.games.size >= 4) {
            val sShape = RoundedCornerShape(11.dp)
            Box(
                Modifier.press(sShape, onClick = onToggleSearch)
                    .background(if (searchOpen) c.accent.copy(alpha = .2f) else c.glass, sShape)
                    .border(1.dp, if (searchOpen) c.accent else c.line, sShape)
                    .padding(horizontal = 10.dp, vertical = if (compact) 4.dp else 6.dp),
            ) { T(if (searchOpen) "×" else "Buscar", 11.sp, FontWeight.Bold, if (searchOpen) c.accent else c.ink) }
        }

        if (s.games.isNotEmpty()) {
            val isGrid = s.libraryView == "grid"
            val vShape = RoundedCornerShape(11.dp)
            Row(Modifier.background(c.glass, vShape).border(1.dp, c.line, vShape).padding(2.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                val pill = RoundedCornerShape(9.dp)
                Box(
                    Modifier.press(pill) { s.chooseLibraryView("showcase") }
                        .background(if (!isGrid) c.accent else Color.Transparent, pill)
                        .padding(horizontal = 9.dp, vertical = if (compact) 4.dp else 5.dp),
                ) { T("Consola", 10.sp, FontWeight.ExtraBold, if (!isGrid) c.onAccent else c.muted) }
                Box(
                    Modifier.press(pill) { s.chooseLibraryView("grid") }
                        .background(if (isGrid) c.accent else Color.Transparent, pill)
                        .padding(horizontal = 9.dp, vertical = if (compact) 4.dp else 5.dp),
                ) { T("Muro", 10.sp, FontWeight.ExtraBold, if (isGrid) c.onAccent else c.muted) }
            }
        }

        NotificationBellButton(s)
    }
}

/**
 * Adaptive Console Dashboard:
 *  - Ultra-short wide screens (< 255dp height): side-by-side split (Hero card on left, game list rail on right)
 *    so the hero card and every button always have full height.
 *  - Standard handheld / landscape (AYN Thor, 255..460dp height): 66% Hero Banner + 34% compact horizontal cover shelf.
 *  - Tall wide screens (tablets) & portrait phones: spacious Hero Banner + horizontal cover shelf below.
 */
@Composable
private fun ConsoleDashboard(s: AppState, games: List<Game>) {
    val c = LocalColors.current
    val activeIdx = s.selected.coerceIn(0, games.lastIndex)
    val game = games[activeIdx]
    val shelfState = rememberLazyListState()

    LaunchedEffect(activeIdx) {
        shelfState.animateScrollToItem(activeIdx)
    }

    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        val wide = maxWidth >= 560.dp
        val ultraShortWide = wide && maxHeight < 255.dp
        val compactLandscape = wide && maxHeight < 460.dp

        if (ultraShortWide) {
            Row(
                Modifier.fillMaxSize().padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HeroBanner(
                    s = s,
                    g = game,
                    wide = true,
                    compact = true,
                    counter = "${activeIdx + 1} / ${games.size}",
                    modifier = Modifier.weight(0.66f).fillMaxHeight(),
                )
                LazyColumn(
                    state = shelfState,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(0.34f).fillMaxHeight(),
                ) {
                    itemsIndexed(games, key = { _, it -> it.path }) { idx, g ->
                        val focused = idx == activeIdx
                        val shape = RoundedCornerShape(14.dp)
                        Row(
                            Modifier.fillMaxWidth()
                                .press(shape) { if (focused) s.play(g) else s.selected = idx }
                                .background(if (focused) c.accent.copy(alpha = .18f) else c.glass, shape)
                                .border(if (focused) 1.5.dp else 1.dp, if (focused) c.accent else c.line, shape)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CartridgeCard(s, g, Modifier.size(34.dp, 44.dp), radius = 8.dp) {
                                if (focused) s.play(g) else s.selected = idx
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                T(g.title, 12.sp, FontWeight.ExtraBold, if (focused) c.ink else c.muted, maxLines = 1)
                                T(g.inspection.engineLabel, 10.sp, FontWeight.SemiBold, c.faint, maxLines = 1)
                            }
                        }
                    }
                }
            }
            return@BoxWithConstraints
        }

        val heroWeight = when {
            compactLandscape -> 0.66f
            wide -> 0.56f
            else -> 0.58f
        }
        val shelfWeight = 1f - heroWeight

        Column(
            Modifier.fillMaxSize().padding(bottom = if (compactLandscape) 4.dp else 8.dp),
            verticalArrangement = Arrangement.spacedBy(if (compactLandscape) 8.dp else 10.dp),
        ) {
            // 1. Hero Banner (always enough height for complete cover + full action buttons)
            HeroBanner(
                s = s,
                g = game,
                wide = wide,
                compact = compactLandscape,
                counter = "${activeIdx + 1} / ${games.size}",
                modifier = Modifier.fillMaxWidth().weight(heroWeight),
            )

            // 2. Full-width horizontal Game Shelf
            Column(Modifier.fillMaxWidth().weight(shelfWeight), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!compactLandscape) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        T("COLECCIÓN · TOCA PARA ELEGIR O ABRIR", 10.sp, FontWeight.ExtraBold, c.muted, spacing = 1.4.sp)
                        T("${activeIdx + 1} / ${games.size}", 11.sp, FontWeight.Bold, c.accent)
                    }
                }
                LazyRow(
                    state = shelfState,
                    horizontalArrangement = Arrangement.spacedBy(if (compactLandscape) 8.dp else 10.dp),
                    contentPadding = PaddingValues(end = 8.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f),
                ) {
                    itemsIndexed(games, key = { _, it -> it.path }) { idx, g ->
                        val focused = idx == activeIdx
                        val radius = if (compactLandscape) 13.dp else 18.dp
                        val cardMod = Modifier
                            .fillMaxHeight()
                            .aspectRatio(0.76f)
                            .border(
                                width = if (focused) 2.5.dp else 1.dp,
                                color = if (focused) c.accent else Color.White.copy(alpha = .12f),
                                shape = RoundedCornerShape(radius),
                            )
                        Box(cardMod) {
                            CartridgeCard(s, g, Modifier.fillMaxSize(), radius = radius) {
                                if (focused) s.play(g) else s.selected = idx
                            }
                            if (focused && !compactLandscape) {
                                Box(
                                    Modifier.align(Alignment.TopEnd).padding(6.dp)
                                        .press(CircleShape) { s.optionsFor = g }
                                        .background(Color(0xC80D0E12), CircleShape)
                                        .padding(horizontal = 7.dp, vertical = 3.dp),
                                ) { T("•••", 10.sp, FontWeight.ExtraBold, Color.White) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroBanner(
    s: AppState,
    g: Game,
    wide: Boolean,
    compact: Boolean,
    counter: String,
    modifier: Modifier,
) {
    val c = LocalColors.current
    val shape = RoundedCornerShape(if (compact) 20.dp else 24.dp)
    val support = g.inspection.support
    val saves = remember(g.path, g.lastPlayed) { if (g.kind.isRpgMaker) Saves.list(s.saveDir(g)) else emptyList<File>() }
    val hasCustomCtrl = s.hasGameController(g)
    val updateNotice = s.updateNoticeFor(g)

    val bmp by produceState(s.covers.peekMemory(g), g.path, s.coverVersion) {
        value = withContext(Dispatchers.IO) { s.covers.peek(g) }
    }

    Box(
        modifier
            .clip(shape)
            .background(if (c.dark) c.bg2 else Color(0xFF1A1B24))
            .border(1.dp, c.line, shape),
    ) {
        // Blurred cover ambient backdrop
        val shown = bmp
        if (shown != null) {
            Image(
                shown.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().blur(24.dp).graphicsLayer { alpha = 0.55f; scaleX = 1.15f; scaleY = 1.15f },
            )
        } else {
            Canvas(Modifier.fillMaxSize()) {
                drawFacets(g.path.hashCode(), Color(0xFF1A1B24), c.accent, c.accent3)
            }
        }
        // Contrast scrim so text & controls always pop sharply
        Box(
            Modifier.fillMaxSize().background(
                Brush.horizontalGradient(
                    0f to Color(0xE80B0C10),
                    0.62f to Color(0xC80B0C10),
                    1f to Color(0x900B0C10),
                ),
            ),
        )

        if (wide) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = if (compact) 14.dp else 18.dp, vertical = if (compact) 11.dp else 16.dp),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 14.dp else 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CartridgeCard(
                    s = s,
                    g = g,
                    modifier = Modifier.fillMaxHeight().aspectRatio(0.75f),
                    radius = if (compact) 14.dp else 18.dp,
                ) { s.play(g) }

                Column(
                    Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 7.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val (stText, stColor) = when (support) {
                                Support.PLAYABLE -> "Listo" to c.ok
                                Support.NEXT_PHASE -> "Próxima fase" to c.warn
                                Support.RESEARCH -> "En investigación" to c.warn
                                Support.NOT_A_GAME -> "No reconocido" to c.warn
                            }
                            Tag(stText, stColor)
                            Tag(g.inspection.engineLabel, Color(0xFFD5D7E4))
                            if (hasCustomCtrl) Tag("Mando", c.accent)
                            if (updateNotice != null) Tag("v${updateNotice.availableVersion}", c.ok)
                            if (compact) {
                                Spacer(Modifier.weight(1f))
                                T(counter, 11.sp, FontWeight.ExtraBold, c.accent)
                            }
                        }

                        T(
                            g.title,
                            if (compact) 20.sp else 25.sp,
                            FontWeight.ExtraBold,
                            Color.White,
                            maxLines = if (compact) 1 else 2,
                        )
                        T(
                            progressLine(g, saves.size, support) +
                                (if (g.playMs > 60_000) "  ·  ${playTime(g.playMs)}" else ""),
                            if (compact) 11.sp else 12.sp,
                            FontWeight.Medium,
                            Color(0xCCD5D7E4),
                            maxLines = 1,
                        )
                    }

                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HeroPlayButton(
                            label = if (support == Support.PLAYABLE) "Jugar" else "No disponible",
                            enabled = support == Support.PLAYABLE,
                            compact = compact,
                            modifier = Modifier.widthIn(min = if (compact) 132.dp else 164.dp),
                        ) { s.play(g) }
                        HeroActionChip("Opciones", compact = compact) { s.optionsFor = g }
                        HeroActionChip("Carátula", compact = compact) { s.coverEditorFor = g }
                        HeroActionChip(if (updateNotice != null) "Actualizar ↑" else "Actualizar", compact = compact) {
                            if (updateNotice != null && updateNotice.source == io.github.nikalbazu24.gahvoria.core.UpdateSource.LOCAL_ARCHIVE) {
                                s.startUpdateFromFile(g, File(updateNotice.target))
                            } else {
                                s.startUpdateGame(g)
                            }
                        }
                    }
                }
            }
        } else {
            // Portrait hero: cover + info stretch cleanly, bottom action bar is always pinned and visible
            Column(
                Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    CartridgeCard(s, g, Modifier.fillMaxHeight().aspectRatio(0.75f), radius = 16.dp) { s.play(g) }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Tag(g.inspection.engineLabel, Color(0xFFD5D7E4))
                            if (updateNotice != null) Tag("v${updateNotice.availableVersion}", c.ok)
                        }
                        T(g.title, 19.sp, FontWeight.ExtraBold, Color.White, maxLines = 2)
                        T(progressLine(g, saves.size, support), 12.sp, FontWeight.Medium, Color(0xCCD5D7E4), maxLines = 2)
                        if (g.playMs > 60_000) T(playTime(g.playMs) + " jugadas", 11.sp, FontWeight.Bold, c.accent)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    HeroPlayButton(
                        label = if (support == Support.PLAYABLE) "Jugar" else "No disponible",
                        enabled = support == Support.PLAYABLE,
                        compact = false,
                        modifier = Modifier.weight(1f),
                    ) { s.play(g) }
                    HeroActionChip("Carátula", compact = false) { s.coverEditorFor = g }
                    HeroActionChip("•••", compact = false) { s.optionsFor = g }
                }
            }
        }
    }
}

@Composable
private fun HeroPlayButton(
    label: String,
    enabled: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val c = LocalColors.current
    val shape = RoundedCornerShape(if (compact) 13.dp else 16.dp)
    Row(
        modifier
            .height(if (compact) 38.dp else 46.dp)
            .alpha(if (enabled) 1f else .45f)
            .press(shape, enabled, onClick = onClick)
            .background(Brush.horizontalGradient(listOf(c.accent, c.accent2, c.accent3)), shape)
            .padding(horizontal = if (compact) 16.dp else 18.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(if (compact) 10.dp else 12.dp)) {
            val p = androidx.compose.ui.graphics.Path().apply {
                moveTo(0f, 0f); lineTo(size.width, size.height / 2); lineTo(0f, size.height); close()
            }
            drawPath(p, c.onAccent)
        }
        Spacer(Modifier.width(8.dp))
        T(label, if (compact) 13.sp else 14.sp, FontWeight.ExtraBold, c.onAccent, maxLines = 1)
    }
}

@Composable
private fun HeroActionChip(label: String, compact: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(if (compact) 12.dp else 14.dp)
    Box(
        Modifier
            .height(if (compact) 38.dp else 46.dp)
            .press(shape, onClick = onClick)
            .background(Color(0x30FFFFFF), shape)
            .border(1.dp, Color(0x38FFFFFF), shape)
            .padding(horizontal = if (compact) 11.dp else 13.dp),
        contentAlignment = Alignment.Center,
    ) { T(label, if (compact) 11.sp else 12.sp, FontWeight.Bold, Color.White, maxLines = 1) }
}

/** Dense edge-to-edge Cover Wall maximizing screen real estate for big collections. */
@Composable
private fun CoverWallGrid(s: AppState, games: List<Game>) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val cols = when {
            maxWidth >= 960.dp -> 5
            maxWidth >= 680.dp -> 4
            maxWidth >= 460.dp -> 3
            else -> 2
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(cols),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(games, key = { it.path }) { g ->
                Box(Modifier.fillMaxWidth().aspectRatio(0.75f)) {
                    CartridgeCard(s, g, Modifier.fillMaxSize(), radius = 18.dp) { s.play(g) }
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(7.dp)
                            .press(CircleShape) { s.optionsFor = g }
                            .background(Color(0xC80D0E12), CircleShape)
                            .border(1.dp, Color.White.copy(alpha = .2f), CircleShape)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) { T("•••", 10.sp, FontWeight.ExtraBold, Color.White) }
                }
            }
        }
    }
}

/** Clean Cover Card with subtle engine tag and crisp bottom title scrim. */
@Composable
fun CartridgeCard(
    s: AppState,
    g: Game,
    modifier: Modifier,
    radius: androidx.compose.ui.unit.Dp = 20.dp,
    onClick: () -> Unit,
) {
    val c = LocalColors.current
    val shape = RoundedCornerShape(radius)
    val paletteColors = listOf(c.accent, c.accent2, c.accent3)
    val seed = g.path.hashCode()

    Box(
        modifier
            .shadow(10.dp, shape, ambientColor = c.accent, spotColor = c.accent)
            .press(shape, onClick = onClick)
            .background(if (c.dark) c.bg2 else Color(0xFF1F2029), shape),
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
            val a by animateFloatAsState(if (on) 1f else 0f, if (instant) snap() else tween(200), label = "cover")
            Image(shown.asImageBitmap(), null, Modifier.fillMaxSize().graphicsLayer { alpha = a }, contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color(0x44080810), 0.45f to Color.Transparent, 1f to Color(0xDF080810))))
        }

        val engineTag = when {
            g.engine == Game.ENGINE_CLASSIC -> "1.8"
            g.engine == Game.ENGINE_MODERN -> "3.1"
            g.essentials -> "ESS"
            else -> "XP"
        }
        val notice = s.updateNoticeFor(g)
        Row(Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            T(
                engineTag,
                9.sp,
                FontWeight.ExtraBold,
                Color(0xFFF2F2F6),
                Modifier.clip(CircleShape).background(Color(0xA6080810)).padding(horizontal = 7.dp, vertical = 3.dp),
                spacing = .6.sp,
            )
            if (notice != null) {
                T(
                    "↑ v${notice.availableVersion}",
                    9.sp,
                    FontWeight.ExtraBold,
                    Color(0xFF0A140F),
                    Modifier.clip(CircleShape).background(c.ok).padding(horizontal = 6.dp, vertical = 3.dp),
                )
            }
        }

        Column(Modifier.align(Alignment.BottomStart).padding(10.dp)) {
            T(g.title, 13.sp, FontWeight.ExtraBold, Color(0xFFF2F2F6), maxLines = 2)
        }
    }
}

private fun progressLine(g: Game, saves: Int, support: Support): String = when {
    support == Support.NEXT_PHASE -> "Godot llega en la fase 2b del plan."
    support == Support.RESEARCH -> "Unity se evalúa en la fase 4; aún no se puede jugar."
    support == Support.NOT_A_GAME -> "No reconocí el motor de esta carpeta."
    g.lastPlayed == 0L && saves == 0 -> "Empieza una nueva aventura."
    else -> buildString {
        if (g.lastPlayed > 0) append("Última vez " + DateUtils.getRelativeTimeSpanString(g.lastPlayed, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS))
        if (saves > 0) { if (isNotEmpty()) append(" · "); append(if (saves == 1) "1 partida" else "$saves partidas") }
    }
}

fun playTime(ms: Long): String {
    val min = ms / 60_000
    return if (min < 60) "$min min" else "${min / 60} h ${min % 60} min"
}

@Composable
private fun EmptyDeck(s: AppState) {
    val c = LocalColors.current
    Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
        Glass(Modifier.fillMaxWidth().padding(horizontal = 6.dp), radius = 26.dp) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier.size(56.dp).clip(RoundedCornerShape(18.dp))
                        .background(c.accent.copy(alpha = .14f))
                        .border(1.dp, c.accent.copy(alpha = .32f), RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    T("+", 28.sp, FontWeight.ExtraBold, c.accent)
                }
                T("Tu colección empieza aquí", 22.sp, FontWeight.ExtraBold, align = TextAlign.Center)
                T(
                    "Instala tus juegos de RPG Maker o Pokémon Essentials desde un .zip / .rar / .7z o elige una carpeta ya extraída. Compatible con Díptico, Daijishō y ES-DE.",
                    13.sp, FontWeight.Medium, c.muted, align = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                PrimaryButton("Instalar o añadir juego", Modifier.fillMaxWidth()) { s.tab = Tab.ADD }
            }
        }
    }
}
