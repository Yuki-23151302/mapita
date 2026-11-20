package mx.edu.ita.mapita.core.designsystem.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import mx.edu.ita.mapita.core.designsystem.component.BadgeTone
import mx.edu.ita.mapita.core.designsystem.component.MapitaBottomBar
import mx.edu.ita.mapita.core.designsystem.component.MapitaButton
import mx.edu.ita.mapita.core.designsystem.component.MapitaButtonStyle
import mx.edu.ita.mapita.core.designsystem.component.MapitaCard
import mx.edu.ita.mapita.core.designsystem.component.MapitaCardStyle
import mx.edu.ita.mapita.core.designsystem.component.MapitaDialog
import mx.edu.ita.mapita.core.designsystem.component.MapitaEmptyState
import mx.edu.ita.mapita.core.designsystem.component.MapitaFilterChipRow
import mx.edu.ita.mapita.core.designsystem.component.MapitaLogo
import mx.edu.ita.mapita.core.designsystem.component.MapitaMetricTile
import mx.edu.ita.mapita.core.designsystem.component.MapitaNavItem
import mx.edu.ita.mapita.core.designsystem.component.MapitaOfflineBanner
import mx.edu.ita.mapita.core.designsystem.component.MapitaSearchBar
import mx.edu.ita.mapita.core.designsystem.component.MapitaSectionHeader
import mx.edu.ita.mapita.core.designsystem.component.MapitaStatusBadge
import mx.edu.ita.mapita.core.designsystem.component.MapitaTextButton
import mx.edu.ita.mapita.core.designsystem.component.MapitaTextField
import mx.edu.ita.mapita.core.designsystem.component.MapitaTopBar
import mx.edu.ita.mapita.core.designsystem.theme.MapitaPalette
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Sizing
import mx.edu.ita.mapita.core.designsystem.theme.Spacing

/**
 * Catálogo vivo del sistema de diseño (equivalente a la página de componentes
 * de Figma). Sirve para revisión visual y se reemplazará como pantalla de
 * arranque cuando exista el grafo de navegación (Etapa 3).
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DesignSystemCatalog(modifier: Modifier = Modifier) {
    var tab by rememberSaveable { mutableStateOf("inicio") }
    var offline by rememberSaveable { mutableStateOf(false) }
    var showRoomChange by remember { mutableStateOf(false) }
    var control by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("Todos") }
    var sending by remember { mutableStateOf(false) }

    val navItems = listOf(
        MapitaNavItem("inicio", "Inicio", Icons.Outlined.Home, Icons.Filled.Home),
        MapitaNavItem("reportes", "Reportes", Icons.Outlined.ReportProblem, Icons.Filled.ReportProblem, badgeCount = 3),
        MapitaNavItem("clases", "Clases", Icons.Outlined.CalendarMonth, Icons.Filled.CalendarMonth),
        MapitaNavItem("eventos", "Eventos", Icons.Outlined.Event, Icons.Filled.Event),
        MapitaNavItem("perfil", "Perfil", Icons.Outlined.Person, Icons.Filled.Person),
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { MapitaTopBar(title = "Sistema de diseño", onBack = {}) },
        bottomBar = { MapitaBottomBar(items = navItems, selectedRoute = tab, onSelect = { tab = it.route }) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            MapitaOfflineBanner(visible = offline)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item {
                    Box(
                        Modifier.fillMaxWidth().background(MapitaPalette.BrandDeep, MaterialTheme.shapes.large).padding(Spacing.lg),
                        contentAlignment = Alignment.Center,
                    ) { MapitaLogo(maxWidth = 160.dp) }
                }

                item { Section("Colores") { PaletteRow() } }

                item {
                    Section("Tipografía") {
                        Text("Hola, Alumno", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                        Text("Próximas Clases", style = MaterialTheme.typography.titleLarge)
                        Text("Cálculo Diferencial · Edificio L-2, Aula 60", style = MaterialTheme.typography.bodyLarge)
                        Text("09:00 – 10:00 h", style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
                    }
                }

                item {
                    Section("Botones") {
                        MapitaButton("Iniciar Sesión", onClick = { sending = !sending }, loading = sending)
                        MapitaButton("Cómo Llegar", onClick = {}, style = MapitaButtonStyle.Secondary, leadingIcon = Icons.Filled.Directions)
                        MapitaButton("Entendido", onClick = {}, style = MapitaButtonStyle.Outlined)
                        MapitaButton("Rechazar", onClick = {}, style = MapitaButtonStyle.Danger)
                        MapitaButton("Enviar Reporte", onClick = {}, enabled = false)
                        MapitaTextButton("¿Olvidaste tu contraseña?", onClick = {})
                    }
                }

                item {
                    Section("Campos de texto") {
                        MapitaTextField(
                            value = control, onValueChange = { control = it.filter(Char::isDigit) },
                            label = "Número de Control", leadingIcon = Icons.Outlined.Badge, maxLength = 8,
                            errorMessage = if (control.isNotEmpty() && control.length < 8) "El número de control tiene 8 dígitos" else null,
                        )
                        MapitaTextField(
                            value = password, onValueChange = { password = it }, label = "Contraseña",
                            leadingIcon = Icons.Outlined.Lock, isPassword = true, imeAction = ImeAction.Done,
                        )
                        MapitaSearchBar(query = query, onQueryChange = { query = it })
                        MapitaSearchBar(query = "", onQueryChange = {}, onClick = {})
                    }
                }

                item {
                    Section("Estados y filtros") {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            MapitaStatusBadge("Pendiente", BadgeTone.Gold)
                            MapitaStatusBadge("En revisión", BadgeTone.Info)
                            MapitaStatusBadge("Resuelto", BadgeTone.Success)
                            MapitaStatusBadge("Rechazado", BadgeTone.Danger)
                            MapitaStatusBadge("Presente", BadgeTone.Success)
                            MapitaStatusBadge("Retardo", BadgeTone.Warning)
                            MapitaStatusBadge("Ausente", BadgeTone.Danger)
                            MapitaStatusBadge("Justificado", BadgeTone.Info)
                            MapitaStatusBadge("En curso", BadgeTone.Brand)
                            MapitaStatusBadge("Finalizada", BadgeTone.Neutral)
                        }
                    }
                    MapitaFilterChipRow(
                        options = listOf("Todos", "Pendientes", "En revisión", "Resueltos"),
                        selected = filter, onSelect = { filter = it }, label = { it },
                        contentPadding = PaddingValues(top = Spacing.sm),
                    )
                }

                item {
                    Section("Tarjetas") {
                        MapitaCard(onClick = {}) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Cálculo Diferencial (Grupo B)", style = MaterialTheme.typography.titleMedium)
                                    Text("Edificio L-2 · Aula 60 · 09:00–10:00", style = MaterialTheme.typography.bodyMedium, color = MapitaTheme.colors.textSecondary)
                                }
                                MapitaStatusBadge("En curso", BadgeTone.Brand)
                            }
                            MapitaButton("Ver salón", onClick = {}, style = MapitaButtonStyle.Outlined, fillWidth = false, leadingIcon = Icons.Outlined.MeetingRoom)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            MapitaMetricTile("Edificios", "48", Icons.Outlined.Apartment, Modifier.weight(1f))
                            MapitaMetricTile("Reportes", "12", Icons.Outlined.ReportProblem, Modifier.weight(1f), style = MapitaCardStyle.Highlighted)
                        }
                    }
                }

                item {
                    Section("Overlays y sistema") {
                        MapitaButton("Simular aviso de cambio de salón", onClick = { showRoomChange = true }, style = MapitaButtonStyle.Secondary)
                        MapitaButton(if (offline) "Volver a modo en línea" else "Simular sin conexión", onClick = { offline = !offline }, style = MapitaButtonStyle.Outlined)
                    }
                }

                item {
                    Box(Modifier.height(320.dp).fillMaxWidth()) {
                        MapitaEmptyState(
                            icon = Icons.Outlined.EventBusy,
                            title = "Sin clases hoy",
                            message = "No tienes clases programadas para este día. Elige otro día en la barra superior.",
                        )
                    }
                }
            }
        }
    }

    if (showRoomChange) {
        MapitaDialog(
            icon = Icons.Outlined.SwapHoriz,
            iconTint = MapitaTheme.colors.gold,
            title = "Cambio de Salón",
            message = "Tu clase de Matemáticas cambió de salón.",
            body = {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                    MapitaStatusBadge("Antes: Salón 053", BadgeTone.Neutral)
                    MapitaStatusBadge("Ahora: Centro de cómputo B", BadgeTone.Gold)
                }
            },
            confirmLabel = "Trazar nueva ruta",
            confirmIcon = Icons.Filled.Directions,
            onConfirm = { showRoomChange = false },
            dismissLabel = "Entendido",
            onDismiss = { showRoomChange = false },
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(Modifier.widthIn(max = Sizing.ContentMaxWidth).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        MapitaSectionHeader(title)
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaletteRow() {
    val swatches = listOf(
        "Primario" to MapitaPalette.GreenPrimary,
        "Secundario" to MapitaPalette.GreenSecondary,
        "Acento" to MapitaPalette.GreenAccent,
        "Suave" to MapitaPalette.GreenSoft,
        "Dorado" to MapitaPalette.Gold,
        "Retardo" to MapitaPalette.Warning,
        "Error" to MapitaPalette.Error,
        "Info" to MapitaPalette.Info,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        swatches.forEach { (name, color) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(56.dp).background(color, RoundedCornerShape(12.dp)))
                Text(name, style = MaterialTheme.typography.labelSmall, color = Color.Unspecified)
            }
        }
    }
}

@Preview(name = "Catálogo · 412×917", widthDp = 412, heightDp = 917, showBackground = true)
@Composable
private fun DesignSystemCatalogPreview() {
    MapitaTheme { DesignSystemCatalog() }
}
