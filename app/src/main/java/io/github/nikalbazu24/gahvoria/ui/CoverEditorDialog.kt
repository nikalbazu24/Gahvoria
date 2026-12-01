package io.github.nikalbazu24.gahvoria.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.nikalbazu24.gahvoria.core.CoverCrop
import io.github.nikalbazu24.gahvoria.core.Game
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Built-in cartridge cover editor and game renamer: lets the player choose any image, zoom/pan it inside the
 * 3:4 cartridge frame, pick the cartridge tint color, rename the game, or restore automatic covers.
 */
@Composable
fun CoverEditorDialog(s: AppState, g: Game) {
    val c = LocalColors.current
    BackHandler { s.coverEditorFor = null }

    var title by remember(g.path) { mutableStateOf(g.title) }
    var crop by remember(g.path) { mutableStateOf(s.coverCropFor(g)) }
    var sourceBmp by remember(g.path) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(g.path) {
        sourceBmp = withContext(Dispatchers.IO) { s.covers.peek(g) }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            s.decodeCoverUri(uri) { bmp ->
                if (bmp != null) {
                    sourceBmp = bmp
                    crop = crop.copy(zoom = 1f, offsetX = 0f, offsetY = 0f)
                } else {
                    s.say("No pude abrir esa imagen.", NoticeKind.WARN)
                }
            }
        }
    }

    val shape = RoundedCornerShape(28.dp)
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = .5f)).pointerInput(Unit) { detectTapGestures { } }.padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.widthIn(max = 500.dp).heightIn(max = 640.dp)
                .background(c.bg2, shape).border(1.dp, c.line, shape)
                .verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    T("PERSONALIZAR CARTUCHO", 10.sp, FontWeight.ExtraBold, c.accent, spacing = 1.4.sp)
                    T("Carátula y nombre", 18.sp, FontWeight.ExtraBold)
                }
                val closeShape = RoundedCornerShape(12.dp)
                Box(Modifier.press(closeShape) { s.coverEditorFor = null }.background(c.glass, closeShape).padding(horizontal = 12.dp, vertical = 7.dp)) {
                    T("Cerrar", 12.sp, FontWeight.Bold, c.muted)
                }
            }

            // Live cartridge preview
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                val cartShape = RoundedCornerShape(22.dp)
                Column(
                    Modifier.width(180.dp).aspectRatio(0.75f)
                        .clip(cartShape).background(Color(crop.bgArgb.toInt()))
                        .border(1.5.dp, Color.White.copy(alpha = .16f), cartShape),
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            repeat(4) { Box(Modifier.size(10.dp, 3.dp).clip(CircleShape).background(Color.White.copy(alpha = .22f))) }
                        }
                        T(g.kind.label.uppercase(), 9.sp, FontWeight.ExtraBold, Color.White.copy(alpha = .7f))
                    }
                    Box(Modifier.weight(1f).fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = 8.dp).clip(RoundedCornerShape(14.dp)).background(Color(crop.bgArgb.toInt()))) {
                        val bmp = sourceBmp
                        if (bmp != null) {
                            Image(
                                bmp.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().graphicsLayer {
                                    scaleX = crop.zoom
                                    scaleY = crop.zoom
                                    translationX = crop.offsetX * size.width
                                    translationY = crop.offsetY * size.height
                                },
                            )
                        } else {
                            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(c.accent.copy(alpha = .4f), Color(0xFF0D0E12)))),
                                contentAlignment = Alignment.Center) {
                                T("Elige una imagen", 12.sp, FontWeight.Bold, Color.White.copy(alpha = .85f))
                            }
                        }
                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color(0xCC080810))))
                        T(title.ifBlank { g.title }, 13.sp, FontWeight.ExtraBold, Color.White, Modifier.align(Alignment.BottomStart).padding(10.dp), maxLines = 2)
                    }
                }
            }

            SecondaryButton("Elegir imagen de la galería", Modifier.fillMaxWidth()) {
                imagePicker.launch("image/*")
            }

            // Title input
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                T("Nombre en la biblioteca", 12.sp, FontWeight.Bold, c.muted)
                val fieldShape = RoundedCornerShape(14.dp)
                BasicTextField(
                    title, { title = it }, singleLine = true,
                    textStyle = TextStyle(color = c.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = Montserrat),
                    cursorBrush = SolidColor(c.accent),
                    modifier = Modifier.fillMaxWidth().background(c.glass, fieldShape).border(1.dp, c.line, fieldShape).padding(12.dp),
                )
            }

            // Framing sliders
            Glass(Modifier.fillMaxWidth(), radius = 18.dp) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        T("Zoom", 12.sp, FontWeight.Bold, c.muted)
                        T("${(crop.zoom * 100).roundToInt()}%", 12.sp, FontWeight.Bold)
                    }
                    Slider(
                        crop.zoom, { crop = crop.copy(zoom = it).clamped() },
                        valueRange = CoverCrop.MIN_ZOOM..CoverCrop.MAX_ZOOM,
                        colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent, inactiveTrackColor = c.line),
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        T("Posición horizontal", 12.sp, FontWeight.Bold, c.muted)
                        T("${(crop.offsetX * 100).roundToInt()}%", 12.sp, FontWeight.Bold)
                    }
                    Slider(
                        crop.offsetX, { crop = crop.copy(offsetX = it).clamped() },
                        valueRange = -0.45f..0.45f,
                        colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent, inactiveTrackColor = c.line),
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        T("Posición vertical", 12.sp, FontWeight.Bold, c.muted)
                        T("${(crop.offsetY * 100).roundToInt()}%", 12.sp, FontWeight.Bold)
                    }
                    Slider(
                        crop.offsetY, { crop = crop.copy(offsetY = it).clamped() },
                        valueRange = -0.45f..0.45f,
                        colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent, inactiveTrackColor = c.line),
                    )
                }
            }

            // Background swatches
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                T("Color de fondo del cartucho", 12.sp, FontWeight.Bold, c.muted)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CoverCrop.BG_SWATCHES.forEach { argb ->
                        val selected = crop.bgArgb == argb
                        Box(
                            Modifier.size(32.dp)
                                .press(CircleShape) { crop = crop.copy(bgArgb = argb) }
                                .background(Color(argb.toInt()), CircleShape)
                                .border(if (selected) 2.5.dp else 1.dp, if (selected) c.accent else c.line, CircleShape),
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryButton("Guardar", Modifier.weight(1f)) {
                    val bmp = sourceBmp
                    if (bmp != null) {
                        s.saveCustomCover(g, bmp, crop, newTitle = title)
                    } else {
                        s.renameGame(g, title)
                        s.coverEditorFor = null
                    }
                }
                SecondaryButton("Automática") { s.clearCustomCover(g) }
            }
        }
    }
}
