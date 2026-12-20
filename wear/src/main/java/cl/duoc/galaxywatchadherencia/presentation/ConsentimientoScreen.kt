package cl.duoc.galaxywatchadherencia.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text

/**
 * HU7 / T23 (Ornella): Pantalla de consentimiento informado y aviso de límites clínicos.
 * Mantiene los textos originales adaptados al estilo OLED oscuro del reloj.
 */
@Composable
fun ConsentimientoScreen(
    onAceptar: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val listState = rememberScalingLazyListState(initialCenterItemIndex = 0)
    var rechazado by remember { mutableStateOf(false) }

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
            contentPadding = PaddingValues(top = 34.dp, bottom = 32.dp, start = 14.dp, end = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Text(
                    text = "ADHERENCIA",
                    color = ElectricCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    textAlign = TextAlign.Center
                )
            }

            item {
                Text(
                    text = "Bienvenido a GalaxyWatch Adherencia",
                    color = TextWhite,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }

            item {
                ConsentSectionCard(
                    titulo = "¿QUÉ HACE LA APLICACIÓN?",
                    tituloColor = Color(0xFF00F5A0),
                    items = listOf(
                        "• Recuerda tus horarios de medicamentos.",
                        "• Permite confirmar tus tomas.",
                        "• Registra tus confirmaciones para calcular indicadores de adherencia."
                    )
                )
            }

            item {
                ConsentSectionCard(
                    titulo = "¿QUÉ NO HACE?",
                    tituloColor = Color(0xFFFF9E53),
                    items = listOf(
                        "• No verifica que hayas ingerido realmente el medicamento.",
                        "• No reemplaza las indicaciones de tu profesional de salud."
                    )
                )
            }

            item {
                ConsentSectionCard(
                    titulo = "USO DE TUS DATOS",
                    tituloColor = LuminousViolet,
                    items = listOf(
                        "La aplicación podrá utilizar la información que ingreses sobre tus medicamentos, horarios y confirmaciones para gestionar recordatorios y calcular indicadores de adherencia."
                    )
                )
            }

            item {
                Text(
                    text = "Tu decisión sobre el consentimiento:",
                    color = TextSlate,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(GlassSurface)
                        .border(1.2.dp, Color(0xFF00F5A0).copy(alpha = 0.65f), RoundedCornerShape(22.dp))
                        .clickable(role = Role.Button) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            rechazado = false
                            onAceptar()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "ACEPTAR",
                        color = Color(0xFF00F5A0),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }
            }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(GlassSurface)
                        .border(1.2.dp, Color(0xFFFF6B6B).copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                        .clickable(role = Role.Button) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            rechazado = true
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "NO ACEPTAR",
                        color = Color(0xFFFF9E53),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (rechazado) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF2B1418))
                            .border(1.dp, Color(0xFFFF6B6B).copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "No has aceptado el consentimiento. Las funciones que requieren estos datos no deben habilitarse.",
                            color = Color(0xFFFFB4B4),
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsentSectionCard(
    titulo: String,
    tituloColor: Color,
    items: List<String>
) {
    Column(
        modifier = Modifier
            .fillMaxWidth(0.94f)
            .clip(RoundedCornerShape(16.dp))
            .background(GlassSurface)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = titulo,
            color = tituloColor,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(1.dp))
        items.forEach { linea ->
            Text(
                text = linea,
                color = TextWhite.copy(alpha = 0.92f),
                fontSize = 10.5.sp,
                lineHeight = 13.5.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}
