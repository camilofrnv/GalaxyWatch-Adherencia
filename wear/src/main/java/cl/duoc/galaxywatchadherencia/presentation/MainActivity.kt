package cl.duoc.galaxywatchadherencia.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.ScalingLazyColumnDefaults
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TimeText
import androidx.wear.tooling.preview.devices.WearDevices
import cl.duoc.galaxywatchadherencia.presentation.theme.GalaxyWatchAdherenciaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ==============================================================================
// 1. MODELO DE DOMINIO LOCAL (ALINEADO A T14) Y ESQUEMA DE EJEMPLO (T19)
// ==============================================================================
enum class EstadoToma {
    PENDIENTE,
    TOMADA,
    OMITIDA
}

data class RegistroToma(
    val idRegistro: String,
    val idPaciente: String = "PAC-001",
    val idMedicamento: String,
    val farmaco: String,
    val dosis: String,
    val cantidad: String = "1 comprimido",
    val fechaProgramada: String,
    val horaProgramada: String,
    val horaDeclarada: String? = null,
    val estado: EstadoToma = EstadoToma.PENDIENTE,
    val motivoOmision: String? = null,
    val motivoOtro: String? = null,
    val fechaRegistro: String? = null
)

/**
 * T19: Esquema de 3 horarios de ejemplo precargado en memoria.
 * Punto de entrada para T18 (recordatorio/vibración) y T21 (persistencia local).
 */
fun esquemaTomasEjemplo(fechaProgramada: String = "08/12/2026"): List<RegistroToma> = listOf(
    RegistroToma(
        idRegistro = "TOMA-001",
        idMedicamento = "MED-01",
        farmaco = "Losartán",
        dosis = "50 mg",
        cantidad = "1 comprimido",
        fechaProgramada = fechaProgramada,
        horaProgramada = "08:00"
    ),
    RegistroToma(
        idRegistro = "TOMA-002",
        idMedicamento = "MED-02",
        farmaco = "Metformina",
        dosis = "850 mg",
        cantidad = "1 comprimido",
        fechaProgramada = fechaProgramada,
        horaProgramada = "14:00"
    ),
    RegistroToma(
        idRegistro = "TOMA-003",
        idMedicamento = "MED-03",
        farmaco = "Paracetamol",
        dosis = "500 mg",
        cantidad = "1 comprimido",
        fechaProgramada = fechaProgramada,
        horaProgramada = "20:00"
    )
)

enum class PantallaWear {
    AVISO,
    SELECCION_MOTIVO,
    CONFIRMADA,
    OMITIDA,
    JORNADA_COMPLETADA
}

// ==============================================================================
// 2. PALETA CROMÁTICA VIBRANTE SOBRE NEGRO PURO OLED
// ==============================================================================
val CosmicBlack = Color(0xFF000000) // Fondo 100% negro absoluto OLED
val GlassSurface = Color(0xB8141B2A)
val MintEmeraldBrush = Brush.horizontalGradient(listOf(Color(0xFF00F5A0), Color(0xFF00D9F5)))
val ElectricCyan = Color(0xFF38BDF8)
val LuminousViolet = Color(0xFF818CF8)
val TextWhite = Color(0xFFFFFFFF)
val TextSlate = Color(0xFF94A3B8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GalaxyWatchAdherenciaTheme {
                VibrantWearApp()
            }
        }
    }
}

/**
 * Aplicación principal con orquestador de estado en memoria y navegación atómica de pantallas.
 */
@Composable
fun VibrantWearApp() {
    fun obtenerFechaActual(): String {
        return try {
            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
        } catch (_: Exception) {
            "08/12/2026"
        }
    }

    fun obtenerHoraActual(): String {
        return try {
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        } catch (_: Exception) {
            "10:02"
        }
    }

    // TODO(T21): Reemplazar este estado en memoria por ViewModel / DataStore persistente.
    var tomasDelDia by remember { mutableStateOf(esquemaTomasEjemplo(obtenerFechaActual())) }
    var indiceActual by remember { mutableIntStateOf(0) }
    var tomaEnFeedback by remember { mutableStateOf<RegistroToma?>(null) }
    var pantallaActual by remember { mutableStateOf(PantallaWear.AVISO) }

    val tomaMostrada = tomasDelDia.getOrNull(indiceActual)

    fun registrarResultadoToma(
        tomaObjetivo: RegistroToma,
        nuevoEstado: EstadoToma,
        motivo: String? = null
    ) {
        // Regla T14: Una toma ya registrada no puede volver a registrarse.
        if (tomaObjetivo.estado != EstadoToma.PENDIENTE) return

        val hora = obtenerHoraActual()
        val fechaReg = "${obtenerFechaActual()} $hora"
        val tomaActualizada = tomaObjetivo.copy(
            estado = nuevoEstado,
            horaDeclarada = hora,
            motivoOmision = if (nuevoEstado == EstadoToma.TOMADA) null else motivo,
            fechaRegistro = fechaReg
        )
        tomasDelDia = tomasDelDia.map { item ->
            if (item.idRegistro == tomaObjetivo.idRegistro) tomaActualizada else item
        }
        tomaEnFeedback = tomaActualizada
    }

    fun avanzarASiguienteToma() {
        val siguienteIndice = tomasDelDia.indexOfFirst { it.estado == EstadoToma.PENDIENTE }
        if (siguienteIndice >= 0) {
            indiceActual = siguienteIndice
            pantallaActual = PantallaWear.AVISO
        } else {
            pantallaActual = PantallaWear.JORNADA_COMPLETADA
        }
    }

    fun reiniciarDemo() {
        tomasDelDia = esquemaTomasEjemplo(obtenerFechaActual())
        indiceActual = 0
        tomaEnFeedback = null
        pantallaActual = PantallaWear.AVISO
    }

    AppScaffold(
        timeText = { TimeText() },
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicBlack)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CosmicBlack)
        ) {
            AnimatedContent(
                targetState = pantallaActual,
                transitionSpec = {
                    when (targetState) {
                        PantallaWear.SELECCION_MOTIVO -> {
                            (slideInVertically { it / 2 } + fadeIn()).togetherWith(slideOutVertically { -it / 2 } + fadeOut())
                        }
                        PantallaWear.CONFIRMADA, PantallaWear.OMITIDA, PantallaWear.JORNADA_COMPLETADA -> {
                            (fadeIn(animationSpec = tween(250)) + scaleIn(initialScale = 0.92f))
                                .togetherWith(fadeOut(animationSpec = tween(150)))
                        }
                        PantallaWear.AVISO -> {
                            (fadeIn(animationSpec = tween(250))).togetherWith(fadeOut(animationSpec = tween(150)))
                        }
                    }
                },
                label = "vibrantScreenTransitions",
                modifier = Modifier.fillMaxSize()
            ) { pantalla ->
                when (pantalla) {
                    PantallaWear.AVISO -> {
                        if (tomaMostrada != null) {
                            Vista1AvisoDiscreto(
                                toma = tomaMostrada,
                                numeroToma = indiceActual + 1,
                                totalTomas = tomasDelDia.size,
                                onConfirmar = {
                                    // TODO(T21): Persistir confirmación en DataStore.
                                    registrarResultadoToma(tomaMostrada, EstadoToma.TOMADA)
                                    pantallaActual = PantallaWear.CONFIRMADA
                                },
                                onAhoraNo = {
                                    pantallaActual = PantallaWear.SELECCION_MOTIVO
                                }
                            )
                        } else {
                            VistaJornadaCompletada(
                                tomas = tomasDelDia,
                                onReiniciar = { reiniciarDemo() }
                            )
                        }
                    }
                    PantallaWear.SELECCION_MOTIVO -> {
                        Vista2MotivoOmision(
                            onSeleccionarMotivo = { motivoSeleccionado ->
                                // TODO(T21): Persistir omisión + motivo en DataStore.
                                tomaMostrada?.let {
                                    registrarResultadoToma(it, EstadoToma.OMITIDA, motivoSeleccionado)
                                }
                                pantallaActual = PantallaWear.OMITIDA
                            },
                            onVolver = {
                                pantallaActual = PantallaWear.AVISO
                            }
                        )
                    }
                    PantallaWear.CONFIRMADA -> {
                        VistaConfirmadaFeedback(
                            toma = tomaEnFeedback ?: tomasDelDia.first(),
                            onAutoDismiss = { avanzarASiguienteToma() }
                        )
                    }
                    PantallaWear.OMITIDA -> {
                        VistaOmitidaFeedback(
                            toma = tomaEnFeedback ?: tomasDelDia.first(),
                            onAutoDismiss = { avanzarASiguienteToma() }
                        )
                    }
                    PantallaWear.JORNADA_COMPLETADA -> {
                        VistaJornadaCompletada(
                            tomas = tomasDelDia,
                            onReiniciar = { reiniciarDemo() }
                        )
                    }
                }
            }
        }
    }
}

// ==============================================================================
// 3. VISTA 1 — AVISO DISCRETO (HU1) — HORA Y FÁRMACO AGRANDADOS, SIN REBORDE
// ==============================================================================
@Composable
private fun Vista1AvisoDiscreto(
    toma: RegistroToma,
    numeroToma: Int,
    totalTomas: Int,
    onConfirmar: () -> Unit,
    onAhoraNo: () -> Unit
) {
    val haptic = LocalHapticFeedback.current

    val infiniteTransition = rememberInfiniteTransition(label = "pulseTransition")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.40f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    val confirmInteractionSource = remember { MutableInteractionSource() }
    val isConfirmPressed by confirmInteractionSource.collectIsPressedAsState()
    val confirmScale by animateFloatAsState(
        targetValue = if (isConfirmPressed) 0.94f else 1.0f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 400f),
        label = "confirmScale"
    )

    val omitInteractionSource = remember { MutableInteractionSource() }
    val isOmitPressed by omitInteractionSource.collectIsPressedAsState()
    val omitScale by animateFloatAsState(
        targetValue = if (isOmitPressed) 0.94f else 1.0f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 400f),
        label = "omitScale"
    )

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
    ) {
        val isSmall = maxHeight < 210.dp
        val topPad = if (isSmall) 17.dp else 22.dp
        val bottomPad = if (isSmall) 16.dp else 18.dp
        val horizPad = if (isSmall) 14.dp else 18.dp
        val statusFontSize = if (isSmall) 10.5.sp else 11.sp
        val horaFontSize = if (isSmall) 31.sp else 36.sp
        val farmacoFontSize = if (isSmall) 15.sp else 16.sp
        val dosisFontSize = if (isSmall) 12.5.sp else 13.5.sp
        val cantidadFontSize = if (isSmall) 11.5.sp else 12.sp
        val confirmHeight = if (isSmall) 37.dp else 42.dp
        val confirmWidthFraction = if (isSmall) 0.78f else 0.80f
        val confirmTextSize = if (isSmall) 13.5.sp else 14.5.sp
        val omitHeight = if (isSmall) 32.dp else 36.dp
        val omitWidthFraction = if (isSmall) 0.49f else 0.52f
        val omitBottomRadius = if (isSmall) 24.dp else 28.dp
        val omitTextSize = if (isSmall) 12.sp else 13.sp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = topPad, bottom = bottomPad, start = horizPad, end = horizPad),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Mitad Superior: Información de la Toma
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = if (isSmall) 0.dp else 2.dp)
            ) {
                // Punto verde pulsante + "Toma programada"
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isSmall) 6.dp else 7.dp)
                            .graphicsLayer { alpha = pulseAlpha }
                            .background(Color(0xFF00F5A0), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Toma $numeroToma de $totalTomas",
                        color = TextSlate,
                        fontSize = statusFontSize,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Hora programada responsiva
                Text(
                    text = toma.horaProgramada,
                    color = TextWhite,
                    fontSize = horaFontSize,
                    fontWeight = FontWeight.Bold,
                    lineHeight = horaFontSize,
                    textAlign = TextAlign.Center
                )

                // Fármaco y dosis
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = toma.farmaco,
                        color = TextWhite,
                        fontSize = farmacoFontSize,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "• ${toma.dosis}",
                        color = TextSlate,
                        fontSize = dosisFontSize,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }

                // Cantidad de comprimidos a tomar
                Text(
                    text = "Tomar ${toma.cantidad}",
                    color = TextWhite,
                    fontSize = cantidadFontSize,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Mitad Inferior: Botones de Interacción
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (isSmall) 2.dp else 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isSmall) 4.dp else 5.dp)
            ) {
                // Botón Píldora con degradado MintEmerald
                Box(
                    modifier = Modifier
                        .fillMaxWidth(confirmWidthFraction)
                        .height(confirmHeight)
                        .graphicsLayer {
                            scaleX = confirmScale
                            scaleY = confirmScale
                        }
                        .clip(CircleShape)
                        .background(MintEmeraldBrush)
                        .clickable(
                            interactionSource = confirmInteractionSource,
                            indication = null,
                            role = Role.Button
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onConfirmar()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = CosmicBlack,
                            modifier = Modifier.size(if (isSmall) 17.dp else 20.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Confirmar",
                            color = CosmicBlack,
                            fontSize = confirmTextSize,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Botón curvo glass "Ahora no"
                Box(
                    modifier = Modifier
                        .fillMaxWidth(omitWidthFraction)
                        .height(omitHeight)
                        .graphicsLayer {
                            scaleX = omitScale
                            scaleY = omitScale
                        }
                        .clip(
                            RoundedCornerShape(
                                topStart = 14.dp,
                                topEnd = 14.dp,
                                bottomStart = omitBottomRadius,
                                bottomEnd = omitBottomRadius
                            )
                        )
                        .background(GlassSurface)
                        .border(
                            width = 1.2.dp,
                            color = Color(0xFFFF6B6B).copy(alpha = 0.65f),
                            shape = RoundedCornerShape(
                                topStart = 14.dp,
                                topEnd = 14.dp,
                                bottomStart = omitBottomRadius,
                                bottomEnd = omitBottomRadius
                            )
                        )
                        .clickable(
                            interactionSource = omitInteractionSource,
                            indication = null,
                            role = Role.Button
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAhoraNo()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "✕",
                            color = Color(0xFFFF9E53),
                            fontSize = omitTextSize,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Ahora no",
                            color = Color(0xFFFF9E53),
                            fontSize = omitTextSize,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

// ==============================================================================
// 4. VISTA 2 — MOTIVO EN 1 TOQUE + BOTÓN VOLVER (HU2)
// ==============================================================================
@Composable
private fun Vista2MotivoOmision(
    onSeleccionarMotivo: (String) -> Unit,
    onVolver: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val listState = rememberScalingLazyListState(initialCenterItemIndex = 1)

    ScreenScaffold(
        scrollState = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicBlack)
    ) {
        ScalingLazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(CosmicBlack),
            autoCentering = null,
            scalingParams = ScalingLazyColumnDefaults.scalingParams(
                edgeScale = 0.65f,
                edgeAlpha = 0.55f,
                minTransitionArea = 0.25f,
                maxTransitionArea = 0.70f
            ),
            contentPadding = PaddingValues(top = 34.dp, bottom = 28.dp, start = 8.dp, end = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item {
                Text(
                    text = "Motivo",
                    color = TextWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }

            item {
                GlassMotivoCard(
                    titulo = "Ocupado / Olvido",
                    subtitulo = "Reprogramar en 15 min",
                    badgeColor = LuminousViolet,
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = LuminousViolet,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSeleccionarMotivo("Ocupado / Olvido")
                    }
                )
            }

            item {
                GlassMotivoCard(
                    titulo = "Efectos secundarios",
                    subtitulo = "Detener avisos de hoy",
                    badgeColor = LuminousViolet,
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = LuminousViolet,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSeleccionarMotivo("Efectos secundarios")
                    }
                )
            }

            item {
                GlassMotivoCard(
                    titulo = "Mejoría percibida",
                    subtitulo = "Registrar motivo",
                    badgeColor = LuminousViolet,
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = LuminousViolet,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSeleccionarMotivo("Mejoría percibida")
                    }
                )
            }

            item {
                val backInteractionSource = remember { MutableInteractionSource() }
                val isBackPressed by backInteractionSource.collectIsPressedAsState()
                val backScale by animateFloatAsState(
                    targetValue = if (isBackPressed) 0.94f else 1.0f,
                    animationSpec = spring(dampingRatio = 0.6f, stiffness = 400f),
                    label = "backScale"
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.54f)
                        .height(38.dp)
                        .graphicsLayer {
                            scaleX = backScale
                            scaleY = backScale
                        }
                        .clip(CircleShape)
                        .background(GlassSurface)
                        .border(
                            width = 1.dp,
                            color = Color(0xFFFF6B6B).copy(alpha = 0.55f),
                            shape = CircleShape
                        )
                        .clickable(
                            interactionSource = backInteractionSource,
                            indication = null,
                            role = Role.Button
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onVolver()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color(0xFFFF9E53),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Volver",
                            color = Color(0xFFFF9E53),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassMotivoCard(
    titulo: String,
    subtitulo: String,
    badgeColor: Color,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1.0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 380f),
        label = "pressScale"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .height(54.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(22.dp))
            .background(GlassSurface)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 5.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .border(width = 1.5.dp, color = badgeColor, shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                icon()
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = titulo,
                    color = TextWhite,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = subtitulo,
                    color = TextSlate,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            Text(
                text = "›",
                color = TextSlate.copy(alpha = 0.6f),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ==============================================================================
// 5. VISTA CONFIRMADA — 2 SEGUNDOS, CENTRADA, CON ANIMACIÓN DE ENTRADA DEL VISTO
// ==============================================================================
@Composable
private fun VistaConfirmadaFeedback(
    toma: RegistroToma,
    onAutoDismiss: () -> Unit
) {
    val accentColor = Color(0xFF00F5A0)

    val currentOnAutoDismiss by rememberUpdatedState(onAutoDismiss)

    val iconScale = remember { Animatable(0f) }
    val iconAlpha = remember { Animatable(0f) }

    LaunchedEffect(toma.idRegistro) {
        launch {
            iconScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        launch {
            iconAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(280)
            )
        }
        delay(1800L)
        currentOnAutoDismiss()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicBlack)
            .clickable { currentOnAutoDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .graphicsLayer {
                        scaleX = iconScale.value
                        scaleY = iconScale.value
                        alpha = iconAlpha.value
                    }
                    .clip(CircleShape)
                    .background(GlassSurface)
                    .border(width = 2.dp, color = accentColor, shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Confirmado",
                    tint = accentColor,
                    modifier = Modifier.size(32.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Toma declarada",
                color = TextWhite,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            val horaReporte = toma.horaDeclarada ?: "10:02"
            Text(
                text = "${toma.farmaco} ${toma.dosis} • $horaReporte",
                color = TextSlate,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Normal,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ==============================================================================
// 6. VISTA OMITIDA — 2 SEGUNDOS, CENTRADA, CON ANIMACIÓN DEL ÍCONO STOP / PAUSA
// ==============================================================================
@Composable
private fun VistaOmitidaFeedback(
    toma: RegistroToma,
    onAutoDismiss: () -> Unit
) {
    val accentColor = Color(0xFFFF6B6B)

    val currentOnAutoDismiss by rememberUpdatedState(onAutoDismiss)

    val stopScale = remember { Animatable(0f) }
    val stopAlpha = remember { Animatable(0f) }

    LaunchedEffect(toma.idRegistro) {
        launch {
            stopScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        launch {
            stopAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(280)
            )
        }
        delay(1800L)
        currentOnAutoDismiss()
    }

    val motivoFijo = remember { toma.motivoOmision }
    val tituloFijo = remember(motivoFijo) {
        when (motivoFijo) {
            "Ocupado / Olvido" -> "Aviso pospuesto"
            "Efectos secundarios" -> "Avisos detenidos"
            else -> "Motivo registrado"
        }
    }
    val subtituloFijo = remember(motivoFijo) {
        when (motivoFijo) {
            "Ocupado / Olvido" -> "Reprogramado en 15 min"
            "Efectos secundarios" -> "Detener avisos de hoy"
            else -> "Registro actualizado"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicBlack)
            .clickable { currentOnAutoDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .graphicsLayer {
                        scaleX = stopScale.value
                        scaleY = stopScale.value
                        alpha = stopAlpha.value
                    }
                    .clip(CircleShape)
                    .background(GlassSurface)
                    .border(width = 2.dp, color = accentColor, shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(7.dp)
                            .height(26.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFF9E53))
                    )
                    Box(
                        modifier = Modifier
                            .width(7.dp)
                            .height(26.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFF9E53))
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = tituloFijo,
                color = TextWhite,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = subtituloFijo,
                color = TextSlate,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Normal,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ==============================================================================
// 7. VISTA JORNADA COMPLETADA — RESUMEN DEL ESQUEMA DE 3 HORARIOS (T19)
// ==============================================================================
@Composable
private fun VistaJornadaCompletada(
    tomas: List<RegistroToma>,
    onReiniciar: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val tomadasCount = tomas.count { it.estado == EstadoToma.TOMADA }
    val omitidasCount = tomas.count { it.estado == EstadoToma.OMITIDA }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicBlack)
    ) {
        val isSmall = maxHeight < 210.dp
        val iconBoxSize = if (isSmall) 44.dp else 54.dp
        val titleSize = if (isSmall) 16.sp else 18.sp
        val subtitleSize = if (isSmall) 12.sp else 13.sp
        val btnHeight = if (isSmall) 36.dp else 42.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = if (isSmall) 22.dp else 26.dp,
                    bottom = if (isSmall) 16.dp else 20.dp,
                    start = 16.dp,
                    end = 16.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(iconBoxSize)
                        .clip(CircleShape)
                        .background(GlassSurface)
                        .border(2.dp, Color(0xFF00F5A0), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Esquema completado",
                        tint = Color(0xFF00F5A0),
                        modifier = Modifier.size(if (isSmall) 24.dp else 28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(if (isSmall) 6.dp else 10.dp))

                Text(
                    text = "Esquema al día",
                    color = TextWhite,
                    fontSize = titleSize,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = "$tomadasCount tomadas • $omitidasCount omitidas",
                    color = TextSlate,
                    fontSize = subtitleSize,
                    textAlign = TextAlign.Center
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .height(btnHeight)
                    .clip(CircleShape)
                    .background(GlassSurface)
                    .border(1.2.dp, ElectricCyan.copy(alpha = 0.7f), CircleShape)
                    .clickable(role = Role.Button) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onReiniciar()
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Reiniciar demo",
                    color = ElectricCyan,
                    fontSize = if (isSmall) 12.5.sp else 13.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

// ==============================================================================
// 8. PREVIEWS OBLIGATORIOS (SMALL_ROUND Y LARGE_ROUND)
// ==============================================================================
@Preview(device = WearDevices.SMALL_ROUND, showSystemUi = true)
@Composable
fun VibrantWearAppSmallPreview() {
    GalaxyWatchAdherenciaTheme {
        VibrantWearApp()
    }
}

@Preview(device = WearDevices.LARGE_ROUND, showSystemUi = true)
@Composable
fun VibrantWearAppLargePreview() {
    GalaxyWatchAdherenciaTheme {
        VibrantWearApp()
    }
}
