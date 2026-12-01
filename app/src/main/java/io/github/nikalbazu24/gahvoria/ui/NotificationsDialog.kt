package io.github.nikalbazu24.gahvoria.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.nikalbazu24.gahvoria.core.UpdateSource
import java.io.File

/**
 * Notification bell button for the top bar: displays a crisp vector bell plus a glowing coral badge
 * whenever unseen game or app updates are available.
 */
@Composable
fun NotificationBellButton(s: AppState, modifier: Modifier = Modifier) {
    val c = LocalColors.current
    val unread = s.unreadNotificationCount
    val total = s.totalNotificationCount
    val active = total > 0
    val shape = RoundedCornerShape(11.dp)

    Box(
        modifier
            .press(shape, role = Role.Button) { s.openNotifications() }
            .background(if (unread > 0) c.accent.copy(alpha = .16f) else c.glass, shape)
            .border(1.dp, if (unread > 0) c.accent.copy(alpha = .48f) else c.line, shape)
            .padding(horizontal = 9.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            BellIcon(color = if (active) c.accent else c.ink)
            if (unread > 0) {
                Box(
                    Modifier.clip(CircleShape).background(c.accent).padding(horizontal = 5.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    T(if (unread > 9) "9+" else "$unread", 9.sp, FontWeight.ExtraBold, c.onAccent)
                }
            } else if (total > 0) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(c.ok))
            }
        }
    }
}

@Composable
private fun BellIcon(color: Color, sizeDp: androidx.compose.ui.unit.Dp = 16.dp) {
    Canvas(Modifier.size(sizeDp)) {
        val k = size.minDimension / 24f
        val st = Stroke(2.1f * k, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val bell = Path().apply {
            moveTo(18f * k, 8f * k)
            cubicTo(18f * k, 4.7f * k, 15.3f * k, 2.5f * k, 12f * k, 2.5f * k)
            cubicTo(8.7f * k, 2.5f * k, 6f * k, 4.7f * k, 6f * k, 8f * k)
            lineTo(6f * k, 14f * k)
            lineTo(4f * k, 17f * k)
            lineTo(20f * k, 17f * k)
            lineTo(18f * k, 14f * k)
            close()
        }
        drawPath(bell, color, style = st)
        drawLine(color, Offset(10f * k, 20.5f * k), Offset(14f * k, 20.5f * k), 2.1f * k, StrokeCap.Round)
    }
}

/**
 * Centered notification modal showing detected updates for installed games (local update archives
 * or configured official release URLs) as well as Gahvoria app updates.
 */
@Composable
fun NotificationsDialog(s: AppState) {
    val c = LocalColors.current
    BackHandler { s.notificationsOpen = false }
    val shape = RoundedCornerShape(26.dp)

    val appRelease = when (val u = s.update) {
        is UpdateState.Available -> u.release
        is UpdateState.Ready -> u.release
        else -> null
    }

    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = .54f))
            .pointerInput(Unit) { detectTapGestures { s.notificationsOpen = false } }
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.widthIn(max = 520.dp).heightIn(max = 620.dp)
                .background(c.bg2, shape).border(1.dp, c.line, shape)
                .pointerInput(Unit) { detectTapGestures { } }
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(c.accent.copy(alpha = .16f)),
                    contentAlignment = Alignment.Center,
                ) { BellIcon(c.accent, 18.dp) }
                Column(Modifier.weight(1f)) {
                    T("NOTIFICACIONES", 10.sp, FontWeight.ExtraBold, c.accent, spacing = 1.4.sp)
                    T("Actualizaciones disponibles", 18.sp, FontWeight.ExtraBold)
                }
                Box(
                    Modifier.press(CircleShape) { s.notificationsOpen = false }
                        .background(c.glass, CircleShape).border(1.dp, c.line, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) { T("✕", 12.sp, FontWeight.ExtraBold, c.muted) }
            }

            if (s.gameUpdates.isNotEmpty()) {
                T("TUS JUEGOS (${s.gameUpdates.size})", 10.sp, FontWeight.ExtraBold, c.muted, spacing = 1.2.sp)
                s.gameUpdates.forEach { n ->
                    val game = s.games.firstOrNull { it.path == n.gamePath }
                    Glass(Modifier.fillMaxWidth(), radius = 18.dp) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                T(n.gameTitle, 15.sp, FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                                val badgeText = if (n.currentVersion.isNotEmpty()) "v${n.currentVersion} → v${n.availableVersion}" else "v${n.availableVersion}"
                                Tag(badgeText, c.ok)
                            }
                            T(
                                if (n.source == UpdateSource.LOCAL_ARCHIVE)
                                    "Archivo detectado: ${n.displayHint}. Puedes aplicarlo conservando tus partidas."
                                else
                                    "Nueva versión publicada en el enlace oficial del juego.",
                                12.sp, FontWeight.Medium, c.muted,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (n.source == UpdateSource.LOCAL_ARCHIVE && game != null) {
                                    PrimaryButton("Actualizar ahora", Modifier.weight(1f)) {
                                        s.startUpdateFromFile(game, File(n.target))
                                    }
                                } else {
                                    PrimaryButton("Abrir página", Modifier.weight(1f)) {
                                        s.openExternalUrl(n.target)
                                    }
                                    if (game != null) {
                                        SecondaryButton("Aplicar .zip", Modifier.weight(1f)) {
                                            s.notificationsOpen = false
                                            s.startUpdateGame(game)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (appRelease != null) {
                T("GAHVORIA APP", 10.sp, FontWeight.ExtraBold, c.muted, spacing = 1.2.sp)
                Glass(Modifier.fillMaxWidth(), radius = 18.dp) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            T("Gahvoria v${appRelease.versionName}", 14.sp, FontWeight.ExtraBold)
                            T("Hay una nueva versión de Gahvoria lista para instalar.", 12.sp, FontWeight.Medium, c.muted)
                        }
                        Box(
                            Modifier.press(RoundedCornerShape(12.dp)) { s.notificationsOpen = false; s.tab = Tab.UPDATES }
                                .background(c.accent, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                        ) { T("Ver", 12.sp, FontWeight.ExtraBold, c.onAccent) }
                    }
                }
            }

            if (s.gameUpdates.isEmpty() && appRelease == null) {
                Glass(Modifier.fillMaxWidth(), radius = 18.dp) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        T("Todo al día", 15.sp, FontWeight.ExtraBold)
                        T(
                            "Gahvoria te avisará aquí cuando descargues un .zip / .7z / .rar más nuevo en Descargas o Gahvoria/Actualizaciones, o cuando el enlace oficial que configures en Opciones del juego publique una versión nueva.",
                            12.sp, FontWeight.Medium, c.muted,
                        )
                    }
                }
            }

            Spacer(Modifier.height(2.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton(
                    if (s.checkingGameUpdates) "Buscando…" else "Buscar ahora",
                    Modifier.weight(1f),
                    enabled = !s.checkingGameUpdates,
                ) {
                    s.checkGameUpdates(silent = false)
                    s.checkUpdate()
                }
                SecondaryButton("Cerrar", Modifier.width(108.dp)) { s.notificationsOpen = false }
            }
        }
    }
}
