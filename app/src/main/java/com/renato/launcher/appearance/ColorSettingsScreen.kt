package com.renato.launcher.appearance

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.renato.launcher.core.model.InstalledApp
import com.renato.launcher.search.SearchWindowEffect
import com.renato.launcher.ui.icons.rememberLauncherAppIcon
import com.renato.launcher.ui.theme.LauncherTheme
import java.util.Locale
import kotlin.math.roundToInt

private fun hex(argb: Int) = "%06X".format(Locale.ROOT, argb and 0xFFFFFF)
private fun parseHex(text: String): Int? = text.trim().removePrefix("#")
    .takeIf { it.matches(Regex("[0-9a-fA-F]{6}")) }?.toInt(16)?.or(0xFF000000.toInt())

@Composable
fun ColorSettingsScreen(
    saved: LauncherColors,
    apps: List<InstalledApp>,
    onCancel: () -> Unit,
    onSave: (LauncherColors) -> Unit
) {
    var custom by rememberSaveable { mutableStateOf(saved.custom) }
    var accent by rememberSaveable { mutableStateOf(hex(saved.accent)) }
    var panel by rememberSaveable { mutableStateOf(hex(saved.panel)) }
    var accentColor by rememberSaveable { mutableIntStateOf(saved.accent) }
    var panelColor by rememberSaveable { mutableIntStateOf(saved.panel) }
    var opacity by rememberSaveable { mutableIntStateOf(saved.opacity) }
    var editAccent by rememberSaveable { mutableStateOf(true) }
    val draft = LauncherColors(custom, accentColor, panelColor, opacity)
    val valid = !custom || (parseHex(accent) != null && parseHex(panel) != null)
    BackHandler(onBack = onCancel)

    SearchWindowEffect()
    LauncherTheme(colors = draft) {
        // Match Home's light foreground when Android cannot report the wallpaper palette.
        PanelTheme(wallpaperFallback = Color.Black) {
            val scheme = MaterialTheme.colorScheme
            val action = if (custom) Color(draft.accent) else scheme.primary
            StatusBarOn(scheme.surface)
            Surface(color = searchPanelColor(), contentColor = scheme.onSurface) {
                Column(Modifier.fillMaxSize().imePadding()) {
                    Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp)) {
                        Text("Apariencia", style = MaterialTheme.typography.labelLarge)
                        Text("Colores", style = MaterialTheme.typography.headlineMedium)
                    }
                    ColorPreview(apps)
                    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp)) {
                        listOf(false to "Seguir los colores del sistema", true to "Personalizar").forEach { (mode, label) ->
                            Row(Modifier.fillMaxWidth().heightIn(min = 44.dp)
                                .selectable(custom == mode, role = Role.RadioButton, onClick = { custom = mode }),
                                verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = custom == mode, onClick = null)
                                Spacer(Modifier.width(12.dp))
                                Text(label)
                            }
                        }
                        if (custom) {
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(editAccent, { editAccent = true }, label = { Text("Acento") })
                                FilterChip(!editAccent, { editAccent = false }, label = { Text("Paneles") })
                            }
                            val value = if (editAccent) accent else panel
                            val change: (String) -> Unit = { input ->
                                if (editAccent) {
                                    accent = input
                                    parseHex(input)?.let { accentColor = it }
                                } else {
                                    panel = input
                                    parseHex(input)?.let { panelColor = it }
                                }
                            }
                            key(editAccent) {
                                HueSlider(
                                    argb = if (editAccent) accentColor else panelColor,
                                    label = if (editAccent) "Color del acento" else "Color de los paneles",
                                    onColorChange = { change(hex(it)) }
                                )
                            }
                            OutlinedTextField(value, change, Modifier.fillMaxWidth(), singleLine = true,
                                label = { Text(if (editAccent) "HEX del acento" else "HEX de los paneles") },
                                placeholder = { Text("#RRGGBB") }, isError = parseHex(value) == null,
                                supportingText = if (parseHex(value) == null) {
                                    { Text("Introduce seis dígitos HEX, por ejemplo #4268DA.") }
                                } else null)
                            Spacer(Modifier.height(16.dp))
                            Text("Opacidad de los paneles · $opacity %", style = MaterialTheme.typography.titleSmall)
                            Slider(opacity.toFloat(), { opacity = it.roundToInt() }, valueRange = 0f..100f,
                                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Opacidad de los paneles" })
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Más fondo", style = MaterialTheme.typography.labelMedium)
                                Text("Más opaco", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        TextButton(onClick = {
                            val defaults = LauncherColors()
                            custom = false
                            accent = hex(defaults.accent)
                            panel = hex(defaults.panel)
                            accentColor = defaults.accent
                            panelColor = defaults.panel
                            opacity = defaults.opacity
                        }) { Text("Restablecer colores del sistema") }
                    }
                    Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)) {
                        TextButton(onClick = onCancel) { Text("Cancelar") }
                        Button(onClick = { onSave(draft) }, enabled = valid,
                            colors = ButtonDefaults.buttonColors(containerColor = action, contentColor = ink(action))) {
                            Text("Guardar")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HueSlider(argb: Int, label: String, onColorChange: (Int) -> Unit) {
    val hsv = remember(argb) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(argb, it) }
    }
    // Red occurs at both ends. Keep the thumb on the end the user dragged to.
    var nearEnd by rememberSaveable { mutableStateOf(false) }
    val hue = if (nearEnd && hsv[0] == 0f) 360f else hsv[0]
    // Neutral colors have no hue. Moving the thumb starts a chromatic selection.
    val saturation = hsv[1].takeIf { it > 0f } ?: 1f
    val brightness = hsv[2].takeIf { it > 0f } ?: 1f
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val gradient = remember(saturation, brightness, rtl) {
        val stops = (0..6).map { Color.hsv(it * 60f, saturation, brightness) }
        Brush.horizontalGradient(if (rtl) stops.reversed() else stops)
    }
    val selected = Color(argb)
    val code = "#" + hex(argb)
    val thumbSize = 24.dp
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val badgeWidth = minOf(84.dp, maxWidth)
        val center = thumbSize / 2 + (maxWidth - thumbSize) * (hue / 360f)
        Surface(
            modifier = Modifier.offset(x = (center - badgeWidth / 2).coerceIn(0.dp, maxWidth - badgeWidth))
                .width(badgeWidth),
            shape = CircleShape, color = selected, contentColor = ink(selected),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Box(Modifier.padding(vertical = 2.dp), contentAlignment = Alignment.Center) {
                Text(code, style = MaterialTheme.typography.labelLarge, fontFamily = FontFamily.Monospace)
            }
        }
        Slider(
            value = hue,
            onValueChange = { degrees ->
                nearEnd = degrees > 180f
                onColorChange(Color.hsv(degrees, saturation, brightness).toArgb())
            },
            valueRange = 0f..360f,
            modifier = Modifier.fillMaxWidth().padding(top = 25.dp).semantics {
                contentDescription = label
                stateDescription = code
            },
            thumb = {
                Box(Modifier.size(thumbSize).background(selected, CircleShape)
                    .border(2.dp, ink(selected), CircleShape))
            },
            track = {
                Box(Modifier.fillMaxWidth().height(12.dp).background(gradient, CircleShape)
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape))
            }
        )
    }
}

@Composable
private fun ColorPreview(apps: List<InstalledApp>) {
    val shape = RoundedCornerShape(16.dp)
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().padding(8.dp).border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
            .padding(horizontal = 14.dp, vertical = 6.dp)) { Text("Buscar aplicaciones") }
        // Custom collections already have the tint drawn by the settings background.
        val collectionColor = if (LocalLauncherColors.current.custom) Color.Transparent else panelColor(1f)
        Surface(shape = shape, color = collectionColor, contentColor = MaterialTheme.colorScheme.onSurface,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text("Colección de muestra", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                apps.forEach { Image(rememberLauncherAppIcon(it), it.label, Modifier.size(24.dp)) }
            }
        }
    }
}
