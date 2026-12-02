package cl.duoc.galaxywatchadherencia.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales
import cl.duoc.galaxywatchadherencia.presentation.theme.GalaxyWatchAdherenciaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            WearApp()
        }
    }
}

@Composable
fun WearApp() {

    var consentStatus by remember {
        mutableStateOf("PENDIENTE")
    }

    GalaxyWatchAdherenciaTheme {
        AppScaffold {

            val listState = rememberTransformingLazyColumnState()
            val transformationSpec = rememberTransformationSpec()

            ScreenScaffold(
                scrollState = listState
            ) { contentPadding ->

                TransformingLazyColumn(
                    contentPadding = contentPadding,
                    state = listState
                ) {

                    item {
                        ListHeader(
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, transformationSpec),
                            transformation = SurfaceTransformation(transformationSpec)
                        ) {
                            Text("ADHERENCIA")
                        }
                    }

                    item {
                        Text("Bienvenido a GalaxyWatch Adherencia")
                    }

                    item {
                        Text("¿QUE HACE LA APLICACION?")
                    }

                    item {
                        Text("• Recuerda tus horarios de medicamentos.")
                    }

                    item {
                        Text("• Permite confirmar tus tomas.")
                    }

                    item {
                        Text("• Registra tus confirmaciones para calcular indicadores de adherencia.")
                    }

                    item {
                        Text("¿QUE NO HACE?")
                    }

                    item {
                        Text("• No verifica que hayas ingerido realmente el medicamento.")
                    }

                    item {
                        Text("• No reemplaza las indicaciones de tu profesional de salud.")
                    }

                    item {
                        Text("USO DE TUS DATOS")
                    }

                    item {
                        Text(
                            "La aplicacion podra utilizar la informacion " +
                                    "que ingreses sobre tus medicamentos, horarios " +
                                    "y confirmaciones para gestionar recordatorios " +
                                    "y calcular indicadores de adherencia."
                        )
                    }

                    item {
                        Text("Tu decision sobre el consentimiento:")
                    }

                    item {
                        Button(
                            onClick = {
                                consentStatus = "ACEPTADO"
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, transformationSpec),
                            transformation = SurfaceTransformation(transformationSpec)
                        ) {
                            Text("ACEPTAR")
                        }
                    }

                    item {
                        Button(
                            onClick = {
                                consentStatus = "RECHAZADO"
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, transformationSpec),
                            transformation = SurfaceTransformation(transformationSpec)
                        ) {
                            Text("NO ACEPTAR")
                        }
                    }

                    item {
                        Text(
                            when (consentStatus) {
                                "ACEPTADO" ->
                                    "Has aceptado el consentimiento. " +
                                            "Tu decision se ha registrado en esta sesion."

                                "RECHAZADO" ->
                                    "No has aceptado el consentimiento. " +
                                            "Las funciones que requieren estos datos " +
                                            "no deben habilitarse."

                                else ->
                                    "Aun no has seleccionado una opcion."
                            }
                        )
                    }
                }
            }
        }
    }
}

@WearPreviewDevices
@WearPreviewFontScales
@Composable
fun DefaultPreview() {
    GalaxyWatchAdherenciaTheme {
        WearApp()
    }
}
