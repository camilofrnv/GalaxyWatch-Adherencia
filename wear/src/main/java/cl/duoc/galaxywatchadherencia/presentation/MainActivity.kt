package cl.duoc.galaxywatchadherencia.presentation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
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
import cl.duoc.galaxywatchadherencia.alarm.MedicationAlarmScheduler
import cl.duoc.galaxywatchadherencia.data.AppDatabase
import cl.duoc.galaxywatchadherencia.data.Estado
import cl.duoc.galaxywatchadherencia.data.RegistroToma
import cl.duoc.galaxywatchadherencia.data.RegistroTomaRepository
import cl.duoc.galaxywatchadherencia.haptics.HapticVibrationManager
import cl.duoc.galaxywatchadherencia.presentation.theme.GalaxyWatchAdherenciaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

// ==============================================================================
// 1. ESTADOS DE PANTALLA Y HELPERS DE PRESENTACIÓN (SOBRE data.RegistroToma - T21)
// ==============================================================================
enum class PantallaWear {
    CONSENTIMIENTO,
    AVISO,
    SELECCION_MOTIVO,
    CONFIRMADA,
    OMITIDA,
    JORNADA_COMPLETADA
}

private fun formatearHoraDeclarada(isoDateTime: String?): String {
    if (isoDateTime.isNullOrBlank()) return "--:--"
    return try {
        OffsetDateTime.parse(isoDateTime).format(DateTimeFormatter.ofPattern("HH:mm"))
    } catch (_: Exception) {
        isoDateTime.take(5)
    }
}

private fun previewTomasEjemplo(): List<RegistroToma> {
    val hoy = LocalDate.now().toString()
    val ahora = OffsetDateTime.now().toString()
    return listOf(
        RegistroToma(1, 1, 1, "Losartán", "50 mg", hoy, "08:00", estado = Estado.PENDIENTE, fechaRegistro = ahora),
        RegistroToma(2, 1, 2, "Metformina", "850 mg", hoy, "14:00", estado = Estado.PENDIENTE, fechaRegistro = ahora),
        RegistroToma(3, 1, 3, "Paracetamol", "500 mg", hoy, "20:00", estado = Estado.PENDIENTE, fechaRegistro = ahora)
    )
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
 * Orquestador principal integrado:
 * - HU7 / T23 (Ornella): Consentimiento informado en cada arranque (modo demo).
 * - HU6 / T21 (Melany): Persistencia local con Room (AppDatabase + RegistroTomaRepository).
 * - HU5 / T19 (Jonhatan): Esquema de 3 horarios precargado en Room + pantallas OLED responsivas.
 * - HU5 / T18 (Nicolás): Alarmas exactas múltiples, vibración discreta y reprogramación 15 min.
 */
@Composable
fun VibrantWearApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember(context) {
        RegistroTomaRepository(AppDatabase.obtener(context).registroTomaDao())
    }
    val hoy = remember { LocalDate.now().toString() }

    val tomasDelDia by repository.tomasDelDia(hoy).collectAsState(initial = emptyList())

    var pantallaActual by remember { mutableStateOf(PantallaWear.CONSENTIMIENTO) }
    var indiceActual by remember { mutableIntStateOf(0) }
    var tomaEnFeedback by remember { mutableStateOf<RegistroToma?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    // Precarga el esquema de 3 horarios de T19 en Room si aún no existen tomas hoy.
    LaunchedEffect(repository, hoy) {
        repository.asegurarEsquemaDemo(hoy)
    }

    val tomaMostrada = tomasDelDia.getOrNull(indiceActual)

    fun solicitarPermisoNotificacionesSiAplica() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    fun avanzarASiguienteToma() {
        val siguienteIndice = tomasDelDia.indexOfFirst { it.estado == Estado.PENDIENTE }
        if (siguienteIndice >= 0) {
            indiceActual = siguienteIndice
            pantallaActual = PantallaWear.AVISO
        } else {
            pantallaActual = PantallaWear.JORNADA_COMPLETADA
        }
    }

    fun reiniciarDemo() {
        scope.launch {
            repository.reiniciarEsquemaDemo(hoy)
            indiceActual = 0
            tomaEnFeedback = null
            pantallaActual = PantallaWear.AVISO
        }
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
                        PantallaWear.AVISO, PantallaWear.CONSENTIMIENTO -> {
                            (fadeIn(animationSpec = tween(250))).togetherWith(fadeOut(animationSpec = tween(150)))
                        }
                    }
                },
                label = "vibrantScreenTransitions",
                modifier = Modifier.fillMaxSize()
            ) { pantalla ->
                when (pantalla) {
                    PantallaWear.CONSENTIMIENTO -> {
                        ConsentimientoScreen(
                            onAceptar = {
                                solicitarPermisoNotificacionesSiAplica()
                                MedicationAlarmScheduler.scheduleSchemeAlarms(context, tomasDelDia)
                                val primerPendiente = tomasDelDia.indexOfFirst { it.estado == Estado.PENDIENTE }
                                if (primerPendiente >= 0) {
                                    indiceActual = primerPendiente
                                    pantallaActual = PantallaWear.AVISO
                                } else {
                                    pantallaActual = PantallaWear.JORNADA_COMPLETADA
                                }
                            }
                        )
                    }
                    PantallaWear.AVISO -> {
                        if (tomaMostrada != null) {
                            Vista1AvisoDiscreto(
                                toma = tomaMostrada,
                                numeroToma = indiceActual + 1,
                                totalTomas = tomasDelDia.size,
                                onConfirmar = {
                                    scope.launch {
                                        val resultado = repository.confirmar(tomaMostrada.idRegistro)
                                        if (resultado.isSuccess) {
                                            MedicationAlarmScheduler.cancelAlarm(context, tomaMostrada.idRegistro.toInt())
                                            tomaEnFeedback = tomaMostrada.copy(
                                                estado = Estado.TOMADA,
                                                horaDeclarada = OffsetDateTime.now().toString(),
                                                motivoOmision = null
                                            )
                                            pantallaActual = PantallaWear.CONFIRMADA
                                        }
                                    }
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
                                val target = tomaMostrada ?: return@Vista2MotivoOmision
                                scope.launch {
                                    val resultado = repository.omitir(
                                        idRegistro = target.idRegistro,
                                        motivo = motivoSeleccionado
                                    )
                                    if (resultado.isSuccess) {
                                        when (motivoSeleccionado) {
                                            "Ocupado / Olvido" -> {
                                                MedicationAlarmScheduler.scheduleSnooze15Minutes(
                                                    context = context,
                                                    idRegistro = target.idRegistro,
                                                    timeLabel = target.horaProgramada
                                                )
                                            }
                                            "Efectos secundarios" -> {
                                                MedicationAlarmScheduler.cancelAlarm(
                                                    context = context,
                                                    requestCode = target.idRegistro.toInt()
                                                )
                                            }
                                        }
                                        tomaEnFeedback = target.copy(
                                            estado = Estado.OMITIDA,
                                            motivoOmision = motivoSeleccionado,
                                            horaDeclarada = OffsetDateTime.now().toString()
                                        )
                                        pantallaActual = PantallaWear.OMITIDA
                                    }
                                }
                            },
                            onVolver = {
                                pantallaActual = PantallaWear.AVISO
                            }
                        )
                    }
                    PantallaWear.CONFIRMADA -> {
                        val fallback = tomasDelDia.firstOrNull() ?: previewTomasEjemplo().first()
                        VistaConfirmadaFeedback(
                            toma = tomaEnFeedback ?: fallback,
                            onAutoDismiss = { avanzarASiguienteToma() }
                        )
                    }
                    PantallaWear.OMITIDA -> {
                        val fallback = tomasDelDia.firstOrNull() ?: previewTomasEjemplo().first()
                        VistaOmitidaFeedback(
                            toma = tomaEnFeedback ?: fallback,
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
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current

    // T18 + T19: Dispara la vibración háptica discreta de 2 pulsos cada vez que aparece una toma.
    LaunchedEffect(toma.idRegistro) {
        if (!isPreview) {
            HapticVibrationManager.triggerDiscreteVibration(context)
        }
    }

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
                        text = toma.nombreFarmaco,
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
                    text = "Tomar 1 comprimido",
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

            val horaReporte = formatearHoraDeclarada(toma.horaDeclarada)
            Text(
                text = "${toma.nombreFarmaco} ${toma.dosis} • $horaReporte",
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
    val tomadasCount = tomas.count { it.estado == Estado.TOMADA }
    val omitidasCount = tomas.count { it.estado == Estado.OMITIDA }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicBlack)
    ) {
        val isSmall = maxHeight < 210.dp
        val iconBoxSize = if (isSmall) 42.dp else 52.dp
        val titleSize = if (isSmall) 15.5.sp else 17.5.sp
        val subtitleSize = if (isSmall) 11.5.sp else 13.sp
        val btnHeight = if (isSmall) 36.dp else 42.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = if (isSmall) 20.dp else 26.dp,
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
                        modifier = Modifier.size(if (isSmall) 22.dp else 28.dp)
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
                    .fillMaxWidth(0.76f)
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
                    fontSize = if (isSmall) 12.sp else 13.5.sp,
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
