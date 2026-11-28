package com.jarvis.assistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            JarvisApp()
        }
    }
}

private val Background = Color(0xFF080B12)
private val Panel = Color(0xFF111824)
private val Cyan = Color(0xFF00D9FF)
private val TextPrimary = Color(0xFFEAF7FF)
private val TextSecondary = Color(0xFF8CA3B8)

private val httpClient = OkHttpClient()
private val mainHandler = Handler(Looper.getMainLooper())

private const val API_URL =
    "https://jarvis-android-rho.vercel.app/api/chat"

data class ChatMessage(
    val text: String,
    val isUser: Boolean
)

@Composable
fun JarvisApp() {
    val context = androidx.compose.ui.platform.LocalContext.current

    var input by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var isListening by remember { mutableStateOf(false) }

    var messages by remember {
        mutableStateOf(
            listOf(
                ChatMessage(
                    "Sistema inicializado. J.A.R.V.I.S. pronto.",
                    false
                )
            )
        )
    }

    var speechRecognizer by remember {
        mutableStateOf<SpeechRecognizer?>(null)
    }

    var textToSpeech by remember {
        mutableStateOf<TextToSpeech?>(null)
    }

    var startRecognizerAction by remember {
        mutableStateOf<(() -> Unit)?>(null)
    }

    val latestSendMessage by rememberUpdatedState<(String) -> Unit> { text ->
        if (text.isNotBlank() && !isSending) {
            messages = messages + ChatMessage(text, true)
            input = ""
            isSending = true

            sendMessageToServer(text) { reply ->
                messages = messages + ChatMessage(reply, false)
                isSending = false

                textToSpeech?.speak(
                    reply,
                    TextToSpeech.QUEUE_FLUSH,
                    null,
                    "jarvis_reply"
                )
            }
        }
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                startRecognizerAction?.invoke()
            } else {
                messages = messages + ChatMessage(
                    "A permissão do microfone foi negada.",
                    false
                )
            }
        }

    DisposableEffect(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            val recognizer =
                SpeechRecognizer.createSpeechRecognizer(context)

            speechRecognizer = recognizer

            recognizer.setRecognitionListener(
                object : RecognitionListener {

                    override fun onReadyForSpeech(params: Bundle?) {
                        isListening = true
                    }

                    override fun onBeginningOfSpeech() {
                        isListening = true
                    }

                    override fun onRmsChanged(rmsdB: Float) {}

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        isListening = false
                    }

                    override fun onError(error: Int) {
                        isListening = false
                    }

                    override fun onResults(results: Bundle?) {
                        isListening = false

                        val spokenText = results
                            ?.getStringArrayList(
                                SpeechRecognizer.RESULTS_RECOGNITION
                            )
                            ?.firstOrNull()

                        if (!spokenText.isNullOrBlank()) {
                            latestSendMessage(spokenText)
                        }
                    }

                    override fun onPartialResults(
                        partialResults: Bundle?
                    ) {}

                    override fun onEvent(
                        eventType: Int,
                        params: Bundle?
                    ) {}
                }
            )

            startRecognizerAction = {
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
                        RecognizerIntent.EXTRA_PROMPT,
                        "Fale com o J.A.R.V.I.S."
                    )
                }

                isListening = true
                recognizer.startListening(intent)
            }
        }

        textToSpeech = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                textToSpeech?.language = Locale("pt", "BR")
            }
        }

        onDispose {
            startRecognizerAction = null
            speechRecognizer?.destroy()
            speechRecognizer = null
            textToSpeech?.stop()
            textToSpeech?.shutdown()
            textToSpeech = null
        }
    }

    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                Header()

                Spacer(modifier = Modifier.height(20.dp))

                JarvisCore(isListening)

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    "CONVERSAÇÃO",
                    color = Cyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(messages) { message ->
                        MessageBubble(message)
                    }
                }

                InputArea(
                    input = input,
                    onInputChange = { input = it },
                    isSending = isSending,
                    isListening = isListening,
                    onSend = {
                        latestSendMessage(input.trim())
                    },
                    onMic = {
                        if (
                            speechRecognizer == null
                        ) {
                            messages = messages + ChatMessage(
                                "Reconhecimento de voz indisponível neste aparelho.",
                                false
                            )
                        } else if (
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {
                            permissionLauncher.launch(
                                Manifest.permission.RECORD_AUDIO
                            )
                        } else {
                            startRecognizerAction?.invoke()
                        }
                    }
                )
            }
        }
    }
}

private fun sendMessageToServer(
    message: String,
    onReply: (String) -> Unit
) {
    val json = JSONObject().put("message", message)
    val mediaType = "application/json; charset=utf-8".toMediaType()
    val body = json.toString().toRequestBody(mediaType)

    val request = Request.Builder()
        .url(API_URL)
        .post(body)
        .build()

    httpClient.newCall(request).enqueue(
        object : Callback {

            override fun onFailure(
                call: Call,
                e: IOException
            ) {
                mainHandler.post {
                    onReply(
                        "Não consegui conectar ao servidor. " +
                        "Verifique sua conexão com a internet."
                    )
                }
            }

            override fun onResponse(
                call: Call,
                response: Response
            ) {
                response.use {
                    val responseText = it.body?.string()

                    val reply = if (it.isSuccessful) {
                        try {
                            JSONObject(responseText ?: "{}")
                                .optString(
                                    "reply",
                                    "O servidor respondeu sem mensagem."
                                )
                        } catch (e: Exception) {
                            "Recebi uma resposta, mas não consegui interpretá-la."
                        }
                    } else {
                        "O servidor retornou um erro: ${it.code}"
                    }

                    mainHandler.post {
                        onReply(reply)
                    }
                }
            }
        }
    )
}

@Composable
fun Header() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .border(1.dp, Cyan, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "J",
                color = Cyan,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column {
            Text(
                "J.A.R.V.I.S.",
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )

            Text(
                "PERSONAL AI ASSISTANT",
                color = TextSecondary,
                fontSize = 9.sp,
                letterSpacing = 1.5.sp
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        Text(
            "● ONLINE",
            color = Cyan,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun JarvisCore(isListening: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Panel, RoundedCornerShape(24.dp))
            .border(
                1.dp,
                Color(0xFF203447),
                RoundedCornerShape(24.dp)
            )
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(170.dp)
                .border(
                    1.dp,
                    Cyan.copy(alpha = 0.35f),
                    CircleShape
                )
                .padding(12.dp)
                .border(
                    1.dp,
                    Cyan.copy(alpha = 0.65f),
                    CircleShape
                )
                .padding(12.dp)
                .border(2.dp, Cyan, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .background(
                        Cyan.copy(alpha = 0.10f),
                        CircleShape
                    )
                    .border(1.dp, Cyan, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (isListening) "•••" else "J",
                    color = Cyan,
                    fontSize = if (isListening) 32.sp else 44.sp,
                    fontWeight = FontWeight.Light
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            if (isListening) "OUVINDO..." else "SYSTEM READY",
            color = Cyan,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 3.sp
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            if (isListening)
                "Fale agora"
            else
                "Toque no microfone para falar",
            color = TextSecondary,
            fontSize = 12.sp
        )
    }
}

@Composable
fun MessageBubble(message: ChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser)
            Arrangement.End
        else
            Arrangement.Start
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 300.dp)
                .background(
                    if (message.isUser)
                        Color(0xFF123044)
                    else
                        Panel,
                    RoundedCornerShape(16.dp)
                )
                .border(
                    1.dp,
                    if (message.isUser)
                        Cyan.copy(alpha = 0.3f)
                    else
                        Color(0xFF243445),
                    RoundedCornerShape(16.dp)
                )
                .padding(14.dp)
        ) {
            Text(
                if (message.isUser) "VOCÊ" else "J.A.R.V.I.S.",
                color = if (message.isUser) Cyan else TextSecondary,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                message.text,
                color = TextPrimary,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
fun InputArea(
    input: String,
    onInputChange: (String) -> Unit,
    isSending: Boolean,
    isListening: Boolean,
    onSend: () -> Unit,
    onMic: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Panel, RoundedCornerShape(18.dp))
            .border(
                1.dp,
                Color(0xFF26394A),
                RoundedCornerShape(18.dp)
            )
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicTextField(
            value = input,
            onValueChange = onInputChange,
            modifier = Modifier
                .weight(1f)
                .padding(10.dp),
            textStyle = androidx.compose.ui.text.TextStyle(
                color = TextPrimary,
                fontSize = 14.sp
            ),
            singleLine = true,
            decorationBox = { innerTextField ->
                if (input.isEmpty()) {
                    Text(
                        "Digite ou fale...",
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                }
                innerTextField()
            }
        )

        Button(
            onClick = onMic,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isListening)
                    Color(0xFFFF4545)
                else
                    Color(0xFF163344),
                contentColor = Color.White
            ),
            shape = CircleShape,
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier.size(48.dp)
        ) {
            Text(
                if (isListening) "■" else "🎙",
                fontSize = 18.sp
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        Button(
            onClick = onSend,
            enabled = !isSending && input.isNotBlank(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Cyan,
                contentColor = Background
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                if (isSending) "..." else "ENVIAR",
                fontWeight = FontWeight.Bold
            )
        }
    }
}
