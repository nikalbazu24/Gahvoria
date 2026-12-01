package io.github.nikalbazu24.gahvoria.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.nikalbazu24.gahvoria.core.Game

/**
 * Safe in-place game updater modal: lets the player select a newer .zip, .rar or .7z archive, backs up current saves
 * automatically if toggled on, replaces game files while preserving all saves/user files, and clears script cache.
 */
@Composable
fun UpdateGameDialog(s: AppState, g: Game) {
    val c = LocalColors.current
    var backupFirst by remember(g.path) { mutableStateOf(true) }
    BackHandler { s.updatingGame = null; s.updatePick = null }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) s.pickUpdateArchive(uri)
    }

    val shape = RoundedCornerShape(28.dp)
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = .5f)).pointerInput(Unit) { detectTapGestures { } }.padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.widthIn(max = 480.dp).heightIn(max = 600.dp)
                .background(c.bg2, shape).border(1.dp, c.line, shape)
                .verticalScroll(rememberScrollState()).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            T("ACTUALIZAR JUEGO", 10.sp, FontWeight.ExtraBold, c.accent, spacing = 1.4.sp)
            T(g.title, 20.sp, FontWeight.ExtraBold)
            T("Elige el .zip, .rar o .7z de la versión nueva. Gahvoria reemplazará los archivos del juego, regenerará la caché y conservará intactas todas tus partidas y archivos generados.",
                13.sp, FontWeight.Medium, c.muted)

            Glass(Modifier.fillMaxWidth(), radius = 16.dp) {
                RowItem(
                    "Respaldo automático previo",
                    "Guarda una copia .zip de tus partidas en Gahvoria/Respaldos antes de actualizar.",
                    role = Role.Switch,
                    onClick = { backupFirst = !backupFirst },
                ) { Toggle(backupFirst) }
            }

            val pick = s.updatePick
            if (pick != null) {
                Glass(Modifier.fillMaxWidth(), radius = 16.dp) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        T(pick.name, 13.sp, FontWeight.ExtraBold)
                        if (pick.plan != null) {
                            T("✓ Archivo válido (${pick.kind.label}): ${pick.plan.files} archivos listos para actualizar.", 12.sp, FontWeight.Bold, c.ok)
                            T("Tus partidas (Game.rxdata, Save*.rxdata, LastSave.dat, capturas) no se sobrescriben.", 12.sp, FontWeight.Medium, c.muted)
                        } else {
                            T(pick.problem ?: "No encontré un juego de RPG Maker dentro de este archivo.", 12.sp, FontWeight.SemiBold, c.warn)
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            if (pick?.plan != null) {
                PrimaryButton("Actualizar ahora", Modifier.fillMaxWidth()) { s.applyGameUpdate(backupFirst) }
                SecondaryButton("Elegir otro archivo", Modifier.fillMaxWidth()) { picker.launch(arrayOf("*/*")) }
            } else {
                PrimaryButton("Elegir .zip, .rar o .7z", Modifier.fillMaxWidth()) { picker.launch(arrayOf("*/*")) }
            }
            SecondaryButton("Cancelar", Modifier.fillMaxWidth()) { s.updatingGame = null; s.updatePick = null }
        }
    }
}
