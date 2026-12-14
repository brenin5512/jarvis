
package br.com.jarvis

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.*
import com.google.firebase.ai.ai
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import kotlinx.coroutines.launch
import java.text.Normalizer
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random
import android.util.Log

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = android.graphics.Color.rgb(3, 4, 10)
        window.navigationBarColor = android.graphics.Color.rgb(3, 4, 10)

        // Inicialização do Firebase e App Check para testes.
        // O provedor Debug deve ser usado somente durante desenvolvimento/testes.
        try {
            FirebaseApp.initializeApp(this)

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )

        } catch (exception: Exception) {
            Log.e(
                "JARVIS_FIREBASE",
                "Falha ao inicializar Firebase App Check",
                exception
            )
        }

        setContent {
            MaterialTheme {
                JarvisInterface()
            }
        }
    }
}

@Composable
fun JarvisInterface() {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isListening by remember {
        mutableStateOf(false)
    }

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    var pendingStart by remember {
        mutableStateOf(false)
    }

    var status by remember {
        mutableStateOf("PRONTO")
    }

    var recognizedText by remember {
        mutableStateOf("")
    }

    var responseText by remember {
        mutableStateOf("")
    }

    var isThinking by remember {
        mutableStateOf(false)
    }

    var speechEnabled by remember {
        mutableStateOf(true)
    }

    var ttsReady by remember {
        mutableStateOf(false)
    }

    var textToSpeech by remember {
        mutableStateOf<TextToSpeech?>(null)
    }

    // Configuração de raciocínio MINIMAL para reduzir a latência.
    val generationConfig = remember {
        generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = ThinkingLevel.MINIMAL
            }
        }
    }

    // Modelo Gemini Flash-Lite com ferramenta de leitura de URLs.
    val generativeModel = remember(generationConfig) {

        Firebase.ai(
            backend = GenerativeBackend.googleAI()
        ).generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig,
            tools = listOf(
                Tool.urlContext()
            )
        )
    }

    // Sessão de conversa para manter o contexto.
    val chat = remember(generativeModel) {
        generativeModel.startChat()
    }

    // Inicialização da voz do JARVIS.
    DisposableEffect(context) {

        lateinit var engine: TextToSpeech

        engine = TextToSpeech(context) { result ->

            if (result == TextToSpeech.SUCCESS) {

                val languageResult = engine.setLanguage(
                    Locale("pt", "BR")
                )

                if (
                    languageResult != TextToSpeech.LANG_MISSING_DATA &&
                    languageResult != TextToSpeech.LANG_NOT_SUPPORTED
                ) {

                    // Preferência por voz masculina brasileira.
                    val availableVoices = engine.voices ?: emptySet()

                    val brazilianVoices = availableVoices.filter {
                        it.locale.language == "pt" &&
                        it.locale.country.equals("BR", ignoreCase = true)
                    }

                    val maleVoice = brazilianVoices.firstOrNull { voice ->

                        val voiceName = voice.name.lowercase(Locale.ROOT)

                        voiceName.contains("male") ||
                        voiceName.contains("mascul") ||
                        voiceName.contains("homem")
                    }

                    if (maleVoice != null) {
                        engine.voice = maleVoice
                    }

                    // Tom mais grave como alternativa.
                    engine.setPitch(0.82f)
                    engine.setSpeechRate(0.94f)

                    ttsReady = true

                } else {
                    ttsReady = false
                }

            } else {
                ttsReady = false
            }
        }

        textToSpeech = engine

        onDispose {
            engine.stop()
            engine.shutdown()
            textToSpeech = null
            ttsReady = false
        }
    }

    // Reconhecedor de voz do Android.
    val speechRecognizer = remember(context) {

        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else {
            null
        }
    }

    // Função para falar a resposta.
    val speakResponse: (String) -> Unit = { message ->

        if (speechEnabled && ttsReady) {

            textToSpeech?.speak(
                message,
                TextToSpeech.QUEUE_FLUSH,
                null,
                "jarvis_response"
            )
        }
    }

    // Interpretação das mensagens recebidas.
    val processMessage: (String) -> Unit = { message ->

        val normalized = Normalizer.normalize(
            message.lowercase(Locale.ROOT),
            Normalizer.Form.NFD
        ).replace("\\p{Mn}+".toRegex(), "")

        when {

            normalized.contains("fique em silencio") ||
            normalized.contains("fique quieto") ||
            normalized.contains("pare de falar") ||
            normalized == "silencio" ||
            normalized == "quiet" -> {

                speechEnabled = false
                textToSpeech?.stop()

                responseText = "Modo silencioso ativado."
                status = "MODO SILENCIOSO"
            }

            normalized.contains("volte a falar") ||
            normalized.contains("voltar a falar") ||
            normalized.contains("pode falar") ||
            normalized.contains("reative a voz") ||
            normalized == "voltar" -> {

                speechEnabled = true

                responseText = "Modo de voz reativado."
                status = "VOZ ATIVADA"

                speakResponse("Modo de voz reativado.")
            }

            else -> {

                scope.launch {

                    isThinking = true
                    status = "CONSULTANDO GEMINI..."
                    responseText = ""

                    try {

                        val urlRegex = Regex(
                            """(?i)\b(?:https?://|www\.)[^\s]+|(?:[a-z0-9-]+\.)+[a-z]{2,}(?:/[^\s]*)?"""
                        )

                        val detectedUrl = urlRegex
                            .find(message)
                            ?.value
                            ?.trimEnd('.', ',', '!', '?', ')', ']')

                        val completeUrl = detectedUrl?.let {

                            when {
                                it.startsWith("https://", true) ||
                                it.startsWith("http://", true) -> it

                                else -> "https://$it"
                            }
                        }

                        val prompt = buildString {

                            append(
                                """
                                Você é JARVIS, um assistente pessoal inteligente.
                                Sua personalidade é formal, educada, objetiva e natural.
                                Você conversa em português brasileiro.
                                Responda diretamente ao que o usuário perguntar.
                                Explique assuntos com clareza e profundidade adequada.
                                Quando solicitado, produza resumos históricos,
                                descrições, explicações, comparações e análises.
                                Não invente informações.
                                Se não souber algo, admita a limitação.
                                Não repita simplesmente a pergunta do usuário.
                                Não diga que acessou uma página se não conseguiu
                                recuperar o conteúdo dela.
                                """.trimIndent()
                            )

                            append("\n\nPedido do usuário: ")
                            append(message)

                            if (completeUrl != null) {

                                append(
                                    """



                                    Analise o conteúdo público desta página:
                                    $completeUrl

                                    Descreva o objetivo do site, seu conteúdo,
                                    seus serviços ou produtos, sua finalidade
                                    e as informações mais importantes.
                                    Baseie a análise no conteúdo recuperado
                                    da página. Se não conseguir acessá-la,
                                    informe isso claramente.
                                    """.trimIndent()
                                )
                            }
                        }

                        // Medição do tempo real da consulta ao Gemini.
                        val requestStartedAt = SystemClock.elapsedRealtime()

                        Log.i(
                            "JARVIS_GEMINI",
                            "Iniciando consulta ao Gemini."
                        )

                        val result = chat.sendMessage(prompt)

                        val elapsedTime =
                            SystemClock.elapsedRealtime() - requestStartedAt

                        Log.i(
                            "JARVIS_GEMINI",
                            "Resposta recebida em ${elapsedTime} ms."
                        )

                        val answer = result.text
                            ?.trim()
                            ?.takeIf { it.isNotBlank() }
                            ?: "Não consegui formular uma resposta neste momento."

                        responseText = answer
                        status = "RESPOSTA RECEBIDA"

                        speakResponse(answer)

                    } catch (exception: Exception) {

                        Log.e(
                            "JARVIS_GEMINI",
                            "Erro ao consultar Gemini",
                            exception
                        )

                        val errorMessage =
                            "Não consegui acessar minha inteligência artificial. " +
                            "Verifique sua conexão com a internet e a configuração do Firebase."

                        responseText = errorMessage
                        status = "ERRO NA CONSULTA"

                        speakResponse(errorMessage)

                    } finally {
                        isThinking = false
                    }
                }
            }
        }
    }

    val currentProcessMessage by rememberUpdatedState(processMessage)

    // Configuração do reconhecimento de fala.
    DisposableEffect(speechRecognizer) {

        val listener = object : RecognitionListener {

            override fun onReadyForSpeech(params: Bundle?) {
                status = "ESCUTANDO..."
                isListening = true
            }

            override fun onBeginningOfSpeech() {
                status = "OUVINDO SUA VOZ..."
            }

            override fun onRmsChanged(rmsdB: Float) {}

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                status = "PROCESSANDO..."
                isListening = false
            }

            override fun onError(error: Int) {

                isListening = false

                status = when (error) {

                    SpeechRecognizer.ERROR_NO_MATCH ->
                        "NÃO ENTENDI. TENTE NOVAMENTE."

                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                        "NENHUMA FALA DETECTADA."

                    SpeechRecognizer.ERROR_NETWORK ->
                        "ERRO DE CONEXÃO."

                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                        "PERMISSÃO DE MICROFONE NECESSÁRIA."

                    else ->
                        "RECONHECIMENTO INDISPONÍVEL."
                }
            }

            override fun onResults(results: Bundle?) {

                isListening = false

                val result = results
                    ?.getStringArrayList(
                        SpeechRecognizer.RESULTS_RECOGNITION
                    )
                    ?.firstOrNull()

                if (!result.isNullOrBlank()) {

                    recognizedText = result
                    status = "COMANDO RECEBIDO"

                    currentProcessMessage(result)

                } else {
                    status = "NÃO FOI POSSÍVEL RECONHECER."
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {

                val partial = partialResults
                    ?.getStringArrayList(
                        SpeechRecognizer.RESULTS_RECOGNITION
                    )
                    ?.firstOrNull()

                if (!partial.isNullOrBlank()) {
                    recognizedText = partial
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        }

        speechRecognizer?.setRecognitionListener(listener)

        if (speechRecognizer == null) {
            status = "RECONHECIMENTO INDISPONÍVEL."
        }

        onDispose {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
    }

    // Iniciar reconhecimento.
    val startListening: () -> Unit = {

        if (speechRecognizer != null) {

            try {

                recognizedText = ""
                status = "INICIANDO ESCUTA..."

                val intent = Intent(
                    RecognizerIntent.ACTION_RECOGNIZE_SPEECH
                ).apply {

                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )

                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE,
                        "pt-BR"
                    )

                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE,
                        "pt-BR"
                    )

                    putExtra(
                        RecognizerIntent.EXTRA_PARTIAL_RESULTS,
                        true
                    )

                    putExtra(
                        RecognizerIntent.EXTRA_MAX_RESULTS,
                        3
                    )
                }

                speechRecognizer.startListening(intent)

            } catch (exception: Exception) {

                isListening = false
                status = "NÃO FOI POSSÍVEL INICIAR O MICROFONE."
            }

        } else {
            status = "RECONHECIMENTO INDISPONÍVEL."
        }
    }

    // Solicitação da permissão do microfone.
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->

        hasPermission = granted

        if (granted) {
            pendingStart = true
        } else {
            status = "PERMISSÃO DE MICROFONE NEGADA."
        }
    }

    LaunchedEffect(hasPermission, pendingStart) {

        if (hasPermission && pendingStart) {

            pendingStart = false
            startListening()
        }
    }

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

            SpaceBackground(
                modifier = Modifier.fillMaxSize()
            )

            // Triângulo RGB original.
            TriangleCore(
                modifier = Modifier
                    .size(stageSize)
                    .align(Alignment.Center)
            )

            // Área de interação por voz.
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        horizontal = 22.dp,
                        vertical = maxHeight * 0.035f
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {

                Text(
                    text = status,
                    color = Color(0xFFB9C7E8),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 2.sp
                )

                if (recognizedText.isNotBlank()) {

                    Text(
                        text = recognizedText,
                        color = Color(0xFF8795B5),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Light,
                        maxLines = 2
                    )
                }

                if (responseText.isNotBlank()) {

                    Text(
                        text = responseText,
                        color = Color(0xFFD6DDF0),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Light,
                        maxLines = 5
                    )
                }

                Button(
                    enabled = !isThinking,
                    onClick = {

                        if (isListening) {

                            speechRecognizer?.cancel()
                            isListening = false
                            status = "ESCUTA INTERROMPIDA."

                        } else {

                            textToSpeech?.stop()

                            if (hasPermission) {
                                startListening()
                            } else {
                                permissionLauncher.launch(
                                    Manifest.permission.RECORD_AUDIO
                                )
                            }
                        }
                    }
                ) {

                    Text(
                        text = when {
                            isThinking -> "JARVIS ESTÁ PENSANDO..."
                            isListening -> "INTERROMPER ESCUTA"
                            else -> "FALAR COM JARVIS"
                        },
                        letterSpacing = 1.5.sp
                    )
                }
            }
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

        drawRect(Color(0xFF03040A))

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
   TRIÂNGULO RGB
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

        val diagonalMovement = Offset(
            x = triangleWidth * movement,
            y = -triangleHeight * movement
        )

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

        drawPath(
            path = triangle,
            color = Color(0xFF00DCFF).copy(alpha = 0.13f),
            style = Stroke(
                width = 26.dp.toPx()
            )
        )

        drawPath(
            path = triangle,
            color = Color(0xFF8200FF).copy(alpha = 0.10f),
            style = Stroke(
                width = 40.dp.toPx()
            )
        )

        clipPath(triangle) {

            drawRect(
                brush = gradient
            )
        }
    }
}
