package io.github.nikalbazu24.gahvoria.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.nikalbazu24.gahvoria.core.Palettes
import kotlinx.coroutines.delay

/**
 * Gahvoria v3 full-screen console shell:
 *  - Slim floating bottom action dock on both AYN Thor (100% width) and phones (no Store, no duplicate icon)
 *  - Global animated TaskProgressBanner whenever downloading, installing, or updating
 *  - Dual atmospheric backdrop and blurred modal host.
 */
@Composable
fun GahvoriaApp(s: AppState) {
    val dark = isSystemInDarkTheme()
    val scheme = Palettes.scheme(s.palette, s.mode, dark)
    val colors = Colors.from(scheme, scheme === Palettes.byId(s.palette).dark)
    GahvoriaTheme(colors) {
        Box(Modifier.fillMaxSize()) {
            val c = LocalColors.current
            Box(
                Modifier.fillMaxSize()
                    .background(c.bg)
                    .background(
                        Brush.radialGradient(
                            listOf(c.accent.copy(alpha = if (c.dark) .20f else .13f), Color.Transparent),
                            center = Offset(1100f, -100f),
                            radius = 1350f,
                        ),
                    )
                    .background(
                        Brush.radialGradient(
                            listOf(c.accent3.copy(alpha = if (c.dark) .13f else .08f), Color.Transparent),
                            center = Offset(-100f, 1150f),
                            radius = 1100f,
                        ),
                    )
                    .background(Brush.verticalGradient(listOf(Color.Transparent, c.bg2.copy(alpha = .84f))))
                    .safeDrawingPadding(),
            ) {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val wide = maxWidth > 600.dp
                    val compactH = maxHeight < 500.dp
                    val hasModal = s.errorReport != null || s.intro != null || s.deleting != null ||
                        s.importOffer != null || s.coverEditorFor != null || s.updatingGame != null || s.notificationsOpen
                    val blurred = if (hasModal) Modifier.blur(16.dp) else Modifier
                    val progress = s.activeProgress

                    Column(Modifier.fillMaxSize().then(blurred)) {
                        if (progress != null) {
                            Box(
                                Modifier.fillMaxWidth().padding(horizontal = if (wide) 14.dp else 12.dp, vertical = 3.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                TaskProgressBanner(
                                    p = progress,
                                    modifier = if (wide) Modifier.widthIn(max = 520.dp).fillMaxWidth() else Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        Box(Modifier.weight(1f).fillMaxWidth()) { AppContent(s) }
                        Box(
                            Modifier.fillMaxWidth().padding(
                                horizontal = if (wide) 14.dp else 12.dp,
                                vertical = if (compactH) 4.dp else if (wide) 7.dp else 8.dp,
                            ),
                            contentAlignment = Alignment.Center,
                        ) {
                            ConsoleDock(
                                s = s,
                                wide = wide,
                                compact = compactH,
                                modifier = if (wide) Modifier.widthIn(max = 520.dp).fillMaxWidth() else Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    s.errorReport?.let { ErrorDialog(s, it) }
                    s.deleting?.let { DeleteDialog(s, it) }
                    s.importOffer?.let { ImportDialog(s, it) }
                    s.coverEditorFor?.let { CoverEditorDialog(s, it) }
                    s.updatingGame?.let { UpdateGameDialog(s, it) }
                    if (s.notificationsOpen) NotificationsDialog(s)
                    s.intro?.let { IntroScreen(it, s.introIsUpdate) { s.finishIntro() } }
                    s.notice?.let { n ->
                        NoticeCard(n, Modifier.align(Alignment.BottomCenter).padding(bottom = if (compactH) 52.dp else if (wide) 66.dp else 82.dp)) { s.notice = null }
                    }
                }
            }
            if (s.splash) Splash { s.endSplash() }
        }
    }
}

@Composable
private fun AppContent(s: AppState) {
    val g = s.optionsFor
    if (g != null) { GameScreen(s, g); return }
    if (s.creatorOpen) { CreatorScreen(s); return }
    if (s.tab != Tab.LIBRARY) BackHandler { s.tab = Tab.LIBRARY }
    when (s.tab) {
        Tab.LIBRARY -> LibraryScreen(s)
        Tab.ADD -> AddScreen(s)
        Tab.UPDATES -> UpdatesScreen(s)
        Tab.SETTINGS -> SettingsScreen(s)
    }
}

/**
 * Compact top progress bar shown across all screens whenever Gahvoria is downloading,
 * installing an archive, or updating a game (thin 4dp determinate or smooth sliding bar).
 */
@Composable
private fun TaskProgressBanner(p: AppState.TaskProgress, modifier: Modifier) {
    val c = LocalColors.current
    val shape = RoundedCornerShape(12.dp)
    val smoothFrac by animateFloatAsState(
        targetValue = (p.fraction ?: 0f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 180),
        label = "taskProgress",
    )
    val inf = rememberInfiniteTransition(label = "indet")
    val slide by inf.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1150, easing = LinearEasing), RepeatMode.Restart),
        label = "slide",
    )

    Column(
        modifier
            .clip(shape)
            .background(c.bg2.copy(alpha = .94f))
            .border(1.dp, c.accent.copy(alpha = .38f), shape)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(c.accent))
            T(
                if (p.detail.isNotBlank()) "${p.title} · ${p.detail}" else p.title,
                11.sp,
                FontWeight.Bold,
                c.ink,
                modifier = Modifier.weight(1f),
                maxLines = 1,
            )
            val pctText = p.fraction?.let { "${(it.coerceIn(0f, 1f) * 100).toInt()} %" } ?: "…"
            T(pctText, 10.sp, FontWeight.ExtraBold, c.accent)
        }

        if (p.fraction != null) {
            Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(c.glassStrong)) {
                Box(
                    Modifier.fillMaxWidth(smoothFrac.coerceIn(0f, 1f)).height(4.dp).clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(c.accent, c.accent2, c.accent3))),
                )
            }
        } else {
            Canvas(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape)) {
                drawRoundRect(c.glassStrong, cornerRadius = CornerRadius(size.height / 2f))
                val segW = size.width * 0.36f
                val left = size.width * slide
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(c.accent, c.accent2, c.accent3), startX = left, endX = left + segW),
                    topLeft = Offset(left, 0f),
                    size = Size(segW, size.height),
                    cornerRadius = CornerRadius(size.height / 2f),
                )
            }
        }
    }
}

@Composable
private fun NoticeCard(n: Notice, modifier: Modifier, onDone: () -> Unit) {
    val c = LocalColors.current
    LaunchedEffect(n) { delay(if (n.action != null) 8000L else 4000L); onDone() }
    val tint = when (n.kind) {
        NoticeKind.INFO -> c.accent3
        NoticeKind.OK -> c.ok
        NoticeKind.WARN -> c.warn
        NoticeKind.ERROR -> if (c.dark) Color(0xFFFF8E8E) else Color(0xFFC62F3A)
    }
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier.padding(horizontal = 16.dp).widthIn(max = 520.dp)
            .press(shape, onClick = onDone).background(c.bg2.copy(alpha = .96f), shape).border(1.dp, c.line, shape)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NoticeIcon(n.kind, tint)
        Spacer(Modifier.width(10.dp))
        T(n.text, 13.sp, FontWeight.SemiBold, modifier = Modifier.weight(1f, fill = false))
        if (n.action != null) {
            Spacer(Modifier.width(10.dp))
            val chip = RoundedCornerShape(10.dp)
            Box(Modifier.press(chip) { n.onAction?.invoke(); onDone() }.background(c.accent.copy(alpha = .16f), chip).padding(horizontal = 10.dp, vertical = 6.dp)) {
                T(n.action, 12.sp, FontWeight.ExtraBold, c.accent)
            }
        }
    }
}

@Composable
private fun NoticeIcon(kind: NoticeKind, tint: Color) {
    Canvas(Modifier.size(26.dp)) {
        drawCircle(tint.copy(alpha = .2f))
        val k = 15.dp.toPx() / 24f
        val ox = (size.width - 24f * k) / 2f
        val oy = (size.height - 24f * k) / 2f
        fun o(x: Float, y: Float) = Offset(ox + x * k, oy + y * k)
        val w = 2f * k
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(tint, o(x1, y1), o(x2, y2), w, StrokeCap.Round)
        when (kind) {
            NoticeKind.INFO -> {
                drawCircle(tint, 9f * k, o(12f, 12f), style = Stroke(w))
                line(12f, 11f, 12f, 16f); drawCircle(tint, 1.1f * k, o(12f, 8f))
            }
            NoticeKind.OK -> { line(5f, 12.5f, 9.5f, 17f); line(9.5f, 17f, 19f, 7.5f) }
            NoticeKind.WARN -> {
                val tri = androidx.compose.ui.graphics.Path().apply {
                    moveTo(o(12f, 4f).x, o(12f, 4f).y); lineTo(o(21f, 20f).x, o(21f, 20f).y); lineTo(o(3f, 20f).x, o(3f, 20f).y); close()
                }
                drawPath(tri, tint, style = Stroke(w, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                line(12f, 10f, 12f, 14f); drawCircle(tint, 1.1f * k, o(12f, 17f))
            }
            NoticeKind.ERROR -> {
                drawCircle(tint, 9f * k, o(12f, 12f), style = Stroke(w))
                line(9f, 9f, 15f, 15f); line(15f, 9f, 9f, 15f)
            }
        }
    }
}

/**
 * Bottom floating 4-tab action bar on both AYN Thor and phones (no repeated app icon):
 *  - On wide/Thor screens: slim single-row pill with icon + label side-by-side (~46dp tall) freeing 100% width.
 *  - On phones: compact 4-tab floating dock.
 */
@Composable
private fun ConsoleDock(s: AppState, wide: Boolean, compact: Boolean = false, modifier: Modifier) {
    val c = LocalColors.current
    val shape = RoundedCornerShape(if (compact) 16.dp else if (wide) 20.dp else 22.dp)
    val items = listOf(
        Tab.LIBRARY to "Juegos",
        Tab.ADD to "Instalar",
        Tab.UPDATES to "App",
        Tab.SETTINGS to "Ajustes",
    )
    val pendingApp = s.update.let { it is UpdateState.Available || it is UpdateState.Ready }
    val pendingGames = s.gameUpdates.isNotEmpty()

    Row(
        modifier.clip(shape).background(c.glassStrong).border(1.dp, c.line, shape).padding(if (compact) 3.dp else 5.dp),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp),
    ) {
        items.forEach { (t, label) ->
            val on = s.tab == t && s.optionsFor == null && !s.creatorOpen
            val itemShape = RoundedCornerShape(if (compact) 12.dp else 15.dp)
            Box(
                Modifier.weight(1f)
                    .press(itemShape, role = Role.Tab) { s.optionsFor = null; s.creatorOpen = false; s.tab = t }
                    .background(if (on) c.accent.copy(alpha = .18f) else Color.Transparent, itemShape)
                    .border(1.dp, if (on) c.accent.copy(alpha = .42f) else Color.Transparent, itemShape)
                    .padding(vertical = if (compact) 6.dp else if (wide) 9.dp else 8.dp, horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (wide) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DockIcon(t, if (on) c.accent else c.faint)
                        T(label, 11.sp, if (on) FontWeight.ExtraBold else FontWeight.SemiBold, if (on) c.ink else c.faint, maxLines = 1)
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        DockIcon(t, if (on) c.accent else c.faint)
                        Spacer(Modifier.height(3.dp))
                        T(label, 10.sp, if (on) FontWeight.ExtraBold else FontWeight.SemiBold, if (on) c.ink else c.faint, maxLines = 1)
                    }
                }
                if ((t == Tab.UPDATES && pendingApp) || (t == Tab.LIBRARY && pendingGames)) {
                    Box(Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 6.dp).size(7.dp).clip(CircleShape).background(c.accent))
                }
            }
        }
    }
}

@Composable
private fun DockIcon(t: Tab, color: Color) {
    Canvas(Modifier.size(20.dp)) {
        val k = size.minDimension / 24f
        val st = Stroke(width = 2.0f * k, cap = StrokeCap.Round)
        fun o(x: Float, y: Float) = Offset(x * k, y * k)
        when (t) {
            Tab.LIBRARY -> {
                for ((x, y) in listOf(3.5f to 3.5f, 13.5f to 3.5f, 3.5f to 13.5f, 13.5f to 13.5f)) {
                    drawRoundRect(color, o(x, y), Size(7f * k, 7f * k), CornerRadius(2.2f * k), style = st)
                }
            }
            Tab.ADD -> {
                drawRoundRect(color, o(4f, 4f), Size(16f * k, 16f * k), CornerRadius(4f * k), style = st)
                drawLine(color, o(12f, 8f), o(12f, 16f), st.width, StrokeCap.Round)
                drawLine(color, o(8f, 12f), o(16f, 12f), st.width, StrokeCap.Round)
            }
            Tab.UPDATES -> {
                drawLine(color, o(12f, 4f), o(12f, 15f), st.width, StrokeCap.Round)
                drawLine(color, o(12f, 15f), o(8f, 11f), st.width, StrokeCap.Round)
                drawLine(color, o(12f, 15f), o(16f, 11f), st.width, StrokeCap.Round)
                drawLine(color, o(5f, 20f), o(19f, 20f), st.width, StrokeCap.Round)
            }
            Tab.SETTINGS -> {
                drawLine(color, o(4f, 7f), o(13f, 7f), st.width, StrokeCap.Round); drawLine(color, o(17f, 7f), o(20f, 7f), st.width, StrokeCap.Round)
                drawLine(color, o(4f, 17f), o(7f, 17f), st.width, StrokeCap.Round); drawLine(color, o(11f, 17f), o(20f, 17f), st.width, StrokeCap.Round)
                drawCircle(color, 2f * k, o(15f, 7f), style = st); drawCircle(color, 2f * k, o(9f, 17f), style = st)
            }
        }
    }
}
