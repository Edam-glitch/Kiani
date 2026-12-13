package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.EducationLevels
import com.example.data.preferences.AccessibilitySettings
import com.example.data.preferences.FontStyleOption
import com.example.data.preferences.ThemeMode
import com.example.ui.components.MentiCard
import com.example.ui.components.shareLearningProfileCard
import com.example.ui.viewmodel.DashboardData
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    data: DashboardData,
    accessibility: AccessibilitySettings,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetHighContrast: (Boolean) -> Unit,
    onSetFontStyle: (FontStyleOption) -> Unit,
    onSetFontScale: (Float) -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onSetAccentTheme: (String) -> Unit,
    onSaveProfileSettings: (nickname: String, grade: String, dailyGoal: Int, passingGrade: Double) -> Unit,
    onRetakeTest: () -> Unit,
    onSignOut: () -> Unit,
    onOpenProgress: (() -> Unit)? = null,
    independentMode: Boolean = false,
    onManageSync: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val profile = data.profile ?: return
    var showBankLab by remember { mutableStateOf(false) }
    if (showBankLab) {
        DiagnosticBankLab(onClose = { showBankLab = false }, profileId = profile.userId)
        return
    }

    var nickname by remember(profile.nickname) { mutableStateOf(profile.nickname) }
    var grade by remember(profile.grade) { mutableStateOf(profile.grade) }
    var dailyGoal by remember(profile.dailyGoalLessons) { mutableIntStateOf(profile.dailyGoalLessons.toInt()) }
    var passingGrade by remember(profile.passingGrade) { mutableDoubleStateOf(profile.passingGrade) }
    val unlockedCustomThemes = data.inventory.any { it.catalogId == "ventaja_tema_interfaz" && it.quantity > 0L }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("profile_scroll"),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = if (independentMode) "Perfil y ajustes" else "Perfil y accesibilidad",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = if (independentMode) "Personaliza tu experiencia." else "Personaliza tu tipografía, contraste visual y metas de estudio.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // The main backup action belongs at the top of settings, not at the end.
        if (independentMode && onManageSync != null) {
            item {
                Button(
                    onClick = onManageSync,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp).testTag("manage_kiani_sync"),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    Text("Copia de seguridad", modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (onOpenProgress != null) {
            item {
                OutlinedButton(onClick = onOpenProgress, modifier = Modifier.fillMaxWidth().testTag("profile_open_progress")) {
                    Text("Ver mi progreso académico")
                }
            }
        }

        item {
            OutlinedButton(onClick = { showBankLab = true }, modifier = Modifier.fillMaxWidth().testTag("profile_open_bank")) {
                Text("Banco pedagógico · práctica")
            }
        }

        // 1. Accessibility & Visual Customization (Typography + High Contrast + Dark/Light Mode)
        item {
            MentiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.AccessibilityNew, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Accesibilidad y diseño visual", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    // Theme Mode
                    Text("Modo de color", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = accessibility.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("theme_mode_${mode.key}")
                            )
                        }
                    }

                    // High Contrast Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Contrast, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Column {
                                Text("Alto contraste visual", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("Colores más nítidos y bordes reforzados", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = accessibility.highContrast,
                            onCheckedChange = onSetHighContrast,
                            modifier = Modifier.testTag("high_contrast_switch")
                        )
                    }

                    // Custom Typography Selection
                    Text("Tipografía", style = MaterialTheme.typography.labelLarge)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FontStyleOption.entries.forEach { option ->
                            FilterChip(
                                selected = accessibility.fontStyle == option,
                                onClick = { onSetFontStyle(option) },
                                label = { Text("${option.label} — ${option.description}") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("font_style_${option.key}")
                            )
                        }
                    }

                    // Font Scale Selection
                    Text(
                        text = "Tamaño del texto (${(accessibility.fontScale * 100).roundToInt()}%)",
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            0.9f to "Pequeño",
                            1.0f to "Normal",
                            1.15f to "Grande",
                            1.3f to "Extra"
                        ).forEach { (scale, label) ->
                            FilterChip(
                                selected = kotlin.math.abs(accessibility.fontScale - scale) < 0.03f,
                                onClick = { onSetFontScale(scale) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("font_scale_$label")
                            )
                        }
                    }

                    // Unlockable Accent Theme Palette
                    if (unlockedCustomThemes) {
                        Text("Paleta desbloqueada (Tienda)", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("indigo" to "Lavanda Kiani", "emerald" to "Esmeralda", "sunset" to "Atardecer").forEach { (key, label) ->
                                FilterChip(
                                    selected = accessibility.accentTheme == key,
                                    onClick = { onSetAccentTheme(key) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }

                    // Optional Haptics Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Vibraciones suaves", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Retroalimentación táctil opcional en retos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = accessibility.hapticsEnabled,
                            onCheckedChange = onSetHaptics,
                            modifier = Modifier.testTag("haptics_switch")
                        )
                    }
                }
            }
        }

        // 2. Academic & Student Settings (Colombian passing grade + daily goal)
        item {
            MentiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Tus preferencias académicas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = nickname,
                        onValueChange = { nickname = it.take(36) },
                        label = { Text("Nombre o apodo") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_nickname_input")
                    )

                    Text("Nivel educativo", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EducationLevels.labels.forEach { (key, label) ->
                            FilterChip(selected = grade == key, onClick = { grade = key }, label = { Text(label) })
                        }
                    }

                    Text("Meta diaria: $dailyGoal lecciones por día", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = dailyGoal.toFloat(),
                        onValueChange = { dailyGoal = it.roundToInt().coerceIn(1, 8) },
                        valueRange = 1f..8f,
                        steps = 6
                    )

                    Text(
                        text = "Umbral de aprobación (Colombia 0.0 – 5.0): ${String.format(Locale.US, "%.1f", passingGrade)}",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = passingGrade.toFloat(),
                        onValueChange = { passingGrade = ((it * 10f).roundToInt() / 10.0).coerceIn(2.5, 4.0) },
                        valueRange = 2.5f..4.0f,
                        steps = 14
                    )

                    Button(
                        onClick = { onSaveProfileSettings(nickname, grade, dailyGoal, passingGrade) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_save_button")
                    ) {
                        Text("Guardar cambios", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 3. Learning Profile Actions & Minor Privacy Notice
        item {
            MentiCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        enabled = !independentMode || profile.testCompleted,
                        onClick = { shareLearningProfileCard(context, profile) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_share_card_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (data.hasEducationalProfile && profile.testCompleted)
                            "Compartir tarjeta del diagnóstico anterior" else "Compartir tarjeta de aprendizaje")
                    }

                    OutlinedButton(
                        onClick = onRetakeTest,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_retake_test_button")
                    ) {
                        Icon(Icons.Rounded.Psychology, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(when {
                            data.hasPausedDiagnostic -> "Reanudar diagnóstico"
                            data.hasEducationalProfile -> "Ver mi perfil educativo o repetir"
                            independentMode && !profile.testCompleted -> "Iniciar diagnóstico"
                            else -> "Repetir test de aprendizaje"
                        })
                    }

                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (independentMode) "Tu perfil se guarda aquí. Android puede restaurar una copia compatible si activaste su respaldo." else "Protección de datos para menores: tus datos educativos son privados y solo se vinculan a tu cuenta de Google.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if(!independentMode && onManageSync!=null) OutlinedButton(onClick=onManageSync,modifier=Modifier.fillMaxWidth().testTag("manage_kiani_sync")) {
                        Text("Volver a mi cuenta Kiani")
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (independentMode) "Volver a bienvenida" else "Cerrar sesión")
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
