
package br.com.jarvis

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = android.graphics.Color.rgb(3, 4, 10)
        window.navigationBarColor = android.graphics.Color.rgb(3, 4, 10)

        setContent {
            MaterialTheme {
                JarvisInterface()
            }
        }
    }
}

@Composable
fun JarvisInterface() {

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFF03040A)
    ) {

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF03040A))
        ) {

            val stageSize = minOf(maxWidth * 0.75f, 380.dp)

            // UNIVERSO ESPACIAL
            SpaceBackground(
                modifier = Modifier.fillMaxSize()
            )

            // TÍTULO SUPERIOR
            Text(
                text = "UNIVERSO RGB",
                color = Color(0xFFB9C7E8),
                fontSize = 13.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = 7.sp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = maxHeight * 0.08f)
            )

            // NÚCLEO RGB CENTRAL
            TriangleCore(
                modifier = Modifier
                    .size(stageSize)
                    .align(Alignment.Center)
            )

            // LEGENDA INFERIOR
            Text(
                text = "NÚCLEO RGB · FLUXO CONTÍNUO",
                color = Color(0xFF8795B5),
                fontSize = 10.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = 5.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = maxHeight * 0.09f)
            )
        }
    }
}

/* =========================================
   UNIVERSO E ESTRELAS
========================================= */

private data class Star(
    val x: Float,
    val y: Float,
    val size: Float,
    val phase: Float
)

@Composable
private fun SpaceBackground(
    modifier: Modifier = Modifier
) {

    var stars by remember {
        mutableStateOf<List<Star>>(emptyList())
    }

    var previousSize by remember {
        mutableStateOf(IntSize.Zero)
    }

    val transition = rememberInfiniteTransition(
        label = "Universe Animation"
    )

    val time by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 8000,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "Star Twinkle"
    )

    Canvas(
        modifier = modifier.onSizeChanged { measured ->

            if (measured != previousSize) {

                previousSize = measured

                val total = (
                    measured.width.toLong() *
                    measured.height.toLong() / 1800L
                ).toInt().coerceAtLeast(100)

                stars = List(total) {

                    Star(
                        x = Random.nextFloat() * measured.width,
                        y = Random.nextFloat() * measured.height,
                        size = Random.nextFloat() * 1.5f,
                        phase = Random.nextFloat() *
                            (2.0 * PI).toFloat()
                    )
                }
            }
        }
    ) {

        // Fundo espacial
        drawRect(Color(0xFF03040A))

        // Nebulosa central
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x382C2441),
                    Color.Transparent
                ),
                center = Offset(
                    size.width * 0.5f,
                    size.height * 0.48f
                ),
                radius = size.maxDimension * 0.65f
            )
        )

        // Iluminação azul
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x19004678),
                    Color.Transparent
                ),
                center = Offset(
                    size.width * 0.20f,
                    size.height * 0.20f
                ),
                radius = size.maxDimension * 0.55f
            )
        )

        // Iluminação violeta
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x19640078),
                    Color.Transparent
                ),
                center = Offset(
                    size.width * 0.80f,
                    size.height * 0.75f
                ),
                radius = size.maxDimension * 0.55f
            )
        )

        // Estrelas com brilho pulsante
        stars.forEach { star ->

            val opacity =
                0.25f +
                abs(sin(time + star.phase)) * 0.75f

            drawCircle(
                color = Color(0xFFDCEBFF).copy(
                    alpha = opacity
                ),
                radius = star.size,
                center = Offset(
                    star.x,
                    star.y
                )
            )
        }
    }
}

/* =========================================
   NÚCLEO RGB
   ESPECTRO COMPLETO E CONTÍNUO
   Inferior esquerdo → superior direito
========================================= */

@Composable
fun TriangleCore(
    modifier: Modifier = Modifier
) {

    val transition = rememberInfiniteTransition(
        label = "RGB Core Animation"
    )

    // Fluxo contínuo de 40 segundos.
    // Não existe movimento de retorno.
    val movement by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 40000,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "RGB Diagonal Flow"
    )

    // Espectro RGB ampliado.
    // A primeira e a última cor são iguais
    // para eliminar emendas na repetição.
    val colorStops = arrayOf(

        0.000f to Color(0xFF005AFF),
        0.083f to Color(0xFF263DFF),
        0.166f to Color(0xFF6400FF),
        0.250f to Color(0xFFAD00FF),
        0.333f to Color(0xFFFF00D4),
        0.416f to Color(0xFFFF006F),
        0.500f to Color(0xFFFF1838),
        0.583f to Color(0xFFFF5630),
        0.666f to Color(0xFFFF9600),
        0.750f to Color(0xFFFFD000),
        0.833f to Color(0xFF8CFF00),
        0.916f to Color(0xFF00EBAA),
        0.958f to Color(0xFF00DCFF),
        1.000f to Color(0xFF005AFF)
    )

    Canvas(modifier = modifier) {

        val triangleWidth = size.width * 0.82f
        val triangleHeight = size.height * 0.82f

        val left = (size.width - triangleWidth) / 2f
        val top = (size.height - triangleHeight) / 2f

        // Movimento diagonal preservado.
        val diagonalMovement = Offset(
            x = triangleWidth * movement,
            y = -triangleHeight * movement
        )

        // Gradiente diagonal com espectro RGB completo.
        val gradient = Brush.linearGradient(
            colorStops = colorStops,

            start = Offset(
                left,
                top + triangleHeight
            ) + diagonalMovement,

            end = Offset(
                left + triangleWidth,
                top
            ) + diagonalMovement,

            tileMode = TileMode.Repeated
        )

        // Geometria original do triângulo.
        val triangle = Path().apply {

            moveTo(
                left + triangleWidth * 0.50f,
                top + triangleHeight * 0.03f
            )

            lineTo(
                left + triangleWidth * 0.97f,
                top + triangleHeight * 0.90f
            )

            lineTo(
                left + triangleWidth * 0.03f,
                top + triangleHeight * 0.90f
            )

            close()
        }

        // Iluminação externa ciano
        drawPath(
            path = triangle,
            color = Color(0xFF00DCFF).copy(alpha = 0.13f),
            style = Stroke(
                width = 26.dp.toPx()
            )
        )

        // Iluminação externa violeta
        drawPath(
            path = triangle,
            color = Color(0xFF8200FF).copy(alpha = 0.10f),
            style = Stroke(
                width = 40.dp.toPx()
            )
        )

        // Preenchimento RGB contínuo.
        clipPath(triangle) {

            drawRect(
                brush = gradient
            )
        }
    }
}
