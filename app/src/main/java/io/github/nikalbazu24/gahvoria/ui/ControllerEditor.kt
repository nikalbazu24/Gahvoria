package io.github.nikalbazu24.gahvoria.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.nikalbazu24.gahvoria.core.BindTarget
import io.github.nikalbazu24.gahvoria.core.ButtonCombo
import io.github.nikalbazu24.gahvoria.core.ControllerProfile
import io.github.nikalbazu24.gahvoria.core.Game
import io.github.nikalbazu24.gahvoria.core.GamepadButtonId

/**
 * Physical controller remapper and 2-button combo editor (AYN Thor, Xbox, PlayStation, Switch, generic Bluetooth).
 * When [game] is null, edits the global profile; otherwise lets the player toggle between global and per-game profile.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ControllerEditor(s: AppState, game: Game? = null) {
    val c = LocalColors.current
    val hasOverride = game != null && s.hasGameController(game)
    var editingGame by remember(game?.path, hasOverride) { mutableStateOf(game != null && hasOverride) }
    val profile = if (game != null && editingGame) s.controllerFor(game) else s.controllerGlobal()

    var pickingButton by remember { mutableStateOf<GamepadButtonId?>(null) }
    var addingCombo by remember { mutableStateOf(false) }
    var comboFirst by remember { mutableStateOf(GamepadButtonId.SELECT) }
    var comboSecond by remember { mutableStateOf(GamepadButtonId.X) }
    var comboTarget by remember { mutableStateOf(BindTarget.TURBO) }

    fun save(next: ControllerProfile) {
        if (game != null && editingGame) s.saveControllerGame(game, next)
        else s.saveControllerGlobal(next)
    }

    val mainButtons = remember {
        listOf(
            GamepadButtonId.A, GamepadButtonId.B, GamepadButtonId.X, GamepadButtonId.Y,
            GamepadButtonId.L1, GamepadButtonId.R1, GamepadButtonId.L2, GamepadButtonId.R2,
            GamepadButtonId.L3, GamepadButtonId.R3, GamepadButtonId.START, GamepadButtonId.SELECT,
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (game != null) {
            Segmented(listOf("Perfil global", "Solo este juego"), if (editingGame) 1 else 0) { idx ->
                editingGame = idx == 1
                if (editingGame && !s.hasGameController(game)) {
                    s.saveControllerGame(game, s.controllerGlobal())
                }
            }
            if (editingGame) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    T("Este juego usa su propio mapeo de mando.", 12.sp, FontWeight.Medium, c.muted, Modifier.weight(1f))
                    val shape = RoundedCornerShape(10.dp)
                    Box(Modifier.press(shape) { s.clearControllerGame(game); editingGame = false }.padding(horizontal = 8.dp, vertical = 4.dp)) {
                        T("Usar global", 12.sp, FontWeight.Bold, c.accent)
                    }
                }
            }
        }

        Label("Botones físicos")
        Glass(Modifier.fillMaxWidth()) {
            mainButtons.forEachIndexed { idx, btn ->
                if (idx > 0) Divider()
                val cur = profile.targetFor(btn)
                val open = pickingButton == btn
                RowItem(
                    title = "Botón ${btn.label}",
                    detail = cur.label,
                    onClick = { pickingButton = if (open) null else btn },
                ) {
                    val badgeShape = RoundedCornerShape(10.dp)
                    Box(
                        Modifier
                            .background(if (cur.isAction) c.accent.copy(alpha = .18f) else c.glassStrong, badgeShape)
                            .border(1.dp, if (open) c.accent else c.line, badgeShape)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        T(if (open) "Cerrar" else "Cambiar", 11.sp, FontWeight.Bold, if (cur.isAction || open) c.accent else c.ink)
                    }
                }
                if (open) {
                    Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        T("Teclas del juego", 11.sp, FontWeight.Bold, c.muted)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            BindTarget.entries.filter { !it.isAction }.forEach { t ->
                                val selected = t == cur
                                val chip = RoundedCornerShape(10.dp)
                                Box(
                                    Modifier.press(chip) { save(profile.withBinding(btn, t)); pickingButton = null }
                                        .background(if (selected) c.accent else c.glassStrong, chip)
                                        .border(1.dp, if (selected) c.accent else c.line, chip)
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                ) { T(t.label, 11.sp, FontWeight.Bold, if (selected) c.onAccent else c.ink) }
                            }
                        }
                        T("Acciones rápidas de Gahvoria", 11.sp, FontWeight.Bold, c.accent)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            BindTarget.entries.filter { it.isAction }.forEach { t ->
                                val selected = t == cur
                                val chip = RoundedCornerShape(10.dp)
                                Box(
                                    Modifier.press(chip) { save(profile.withBinding(btn, t)); pickingButton = null }
                                        .background(if (selected) c.accent else c.accent.copy(alpha = .12f), chip)
                                        .border(1.dp, if (selected) c.accent else c.accent.copy(alpha = .35f), chip)
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                ) { T(t.label, 11.sp, FontWeight.Bold, if (selected) c.onAccent else c.accent) }
                            }
                        }
                    }
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Label("Combinaciones (Combos)")
            val shape = RoundedCornerShape(12.dp)
            Box(
                Modifier.press(shape) { addingCombo = !addingCombo }
                    .background(c.accent.copy(alpha = .18f), shape)
                    .border(1.dp, c.accent.copy(alpha = .4f), shape)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) { T(if (addingCombo) "Cerrar" else "+ Añadir combo", 11.sp, FontWeight.ExtraBold, c.accent) }
        }

        if (addingCombo) {
            Glass(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    T("Pulsa dos botones a la vez para enviar cualquier tecla o acción (ideal para juegos sin soporte de mando).", 12.sp, FontWeight.Medium, c.muted)
                    T("Primer botón (modificador)", 11.sp, FontWeight.Bold, c.muted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        mainButtons.forEach { b ->
                            val on = b == comboFirst
                            val chip = RoundedCornerShape(10.dp)
                            Box(
                                Modifier.press(chip) { comboFirst = b }
                                    .background(if (on) c.accent else c.glassStrong, chip)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            ) { T(b.label, 11.sp, FontWeight.Bold, if (on) c.onAccent else c.ink) }
                        }
                    }
                    T("Segundo botón", 11.sp, FontWeight.Bold, c.muted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        mainButtons.filter { it != comboFirst }.forEach { b ->
                            val on = b == comboSecond
                            val chip = RoundedCornerShape(10.dp)
                            Box(
                                Modifier.press(chip) { comboSecond = b }
                                    .background(if (on) c.accent else c.glassStrong, chip)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            ) { T(b.label, 11.sp, FontWeight.Bold, if (on) c.onAccent else c.ink) }
                        }
                    }
                    T("Qué envía", 11.sp, FontWeight.Bold, c.muted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BindTarget.entries.filter { it != BindTarget.NONE }.forEach { t ->
                            val on = t == comboTarget
                            val chip = RoundedCornerShape(10.dp)
                            Box(
                                Modifier.press(chip) { comboTarget = t }
                                    .background(if (on) c.accent else c.glassStrong, chip)
                                    .padding(horizontal = 9.dp, vertical = 6.dp),
                            ) { T(t.label, 11.sp, FontWeight.Bold, if (on) c.onAccent else c.ink) }
                        }
                    }
                    PrimaryButton("Guardar combinación", Modifier.fillMaxWidth(), enabled = comboFirst != comboSecond) {
                        save(profile.withCombo(ButtonCombo(comboFirst, comboSecond, comboTarget)))
                        addingCombo = false
                    }
                }
            }
        }

        Glass(Modifier.fillMaxWidth()) {
            if (profile.combos.isEmpty()) {
                RowItem("Sin combinaciones", "Añade una arriba, por ejemplo Select + R1 para Turbo.")
            } else {
                profile.combos.forEachIndexed { i, combo ->
                    if (i > 0) Divider()
                    RowItem(
                        title = "${combo.first.label} + ${combo.second.label}",
                        detail = "Envía: ${combo.target.label}",
                        onClick = { save(profile.withoutCombo(i)) },
                    ) { T("Quitar", 12.sp, FontWeight.Bold, c.accent) }
                }
            }
        }

        if (!profile.isDefault) {
            SecondaryButton("Restaurar mapeo predeterminado", Modifier.fillMaxWidth()) {
                save(ControllerProfile.DEFAULT)
                pickingButton = null
            }
        }
    }
}
