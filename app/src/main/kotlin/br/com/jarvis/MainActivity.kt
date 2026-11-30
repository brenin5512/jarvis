package br.com.jarvis

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = android.graphics.Color.rgb(5, 7, 11)
        window.navigationBarColor = android.graphics.Color.rgb(5, 7, 11)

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
        color = Color(0xFF05070B)
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF05070B))
                .padding(28.dp),

            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {

            Spacer(modifier = Modifier.height(20.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Text(
                    text = "J.A.R.V.I.S.",
                    color = Color.White,
                    fontSize = 29.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 8.sp
                )

                Spacer(modifier = Modifier.height(9.dp))

                Text(
                    text = "PERSONAL ASSISTANT",
                    color = Color(0xFF7E899A),
                    fontSize = 10.sp,
                    letterSpacing = 4.sp
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                TriangleCore(
                    modifier = Modifier.size(250.dp)
                )

                Spacer(modifier = Modifier.height(42.dp))

                Text(
                    text = "Olá, Senhor.",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Light
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Aguardando inicialização dos sistemas.",
                    color = Color(0xFF8994A5),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Text(
                    text = "NÚCLEO EM DESENVOLVIMENTO",
                    color = Color(0xFF687586),
                    fontSize = 9.sp,
                    letterSpacing = 2.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "JARVIS MOBILE  •  VERSÃO 0.1.0",
                    color = Color(0xFF465263),
                    fontSize = 9.sp,
                    letterSpacing = 1.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
fun TriangleCore(
    modifier: Modifier = Modifier
) {

    val transition = rememberInfiniteTransition(
        label = "Jarvis RGB"
    )

    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 9000,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "Rotation"
    )

    val pulse by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 1800,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Pulse"
    )

    Canvas(modifier = modifier) {

        val center = Offset(
            x = size.width / 2f,
            y = size.height / 2f
        )

        val radius = size.minDimension * 0.40f

        val triangle = Path().apply {

            moveTo(
                center.x,
                center.y - radius
            )

            lineTo(
                center.x + radius * 0.88f,
                center.y + radius * 0.58f
            )

            lineTo(
                center.x - radius * 0.88f,
                center.y + radius * 0.58f
            )

            close()
        }

        val rgbBrush = Brush.sweepGradient(
            colors = listOf(
                Color(0xFF00E5FF),
                Color(0xFF8A2BE2),
                Color(0xFFFF00AA),
                Color(0xFF00FF88),
                Color(0xFF00E5FF)
            ),
            center = center
        )

        withTransform({
            rotate(
                degrees = rotation,
                pivot = center
            )
        }) {

            drawPath(
                path = triangle,
                brush = rgbBrush,
                alpha = pulse * 0.22f,
                style = Stroke(
                    width = 19.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            drawPath(
                path = triangle,
                brush = rgbBrush,
                alpha = pulse,
                style = Stroke(
                    width = 5.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}
