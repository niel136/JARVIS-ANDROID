package com.jarvis.assistant

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import okhttp3.*
import org.json.JSONObject
import java.io.IOException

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

    var input by remember {
        mutableStateOf("")
    }

    var isSending by remember {
        mutableStateOf(false)
    }

    var messages by remember {
        mutableStateOf(
            listOf(
                ChatMessage(
                    "Sistema inicializado. Interface J.A.R.V.I.S. pronta.",
                    false
                )
            )
        )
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

                Spacer(
                    modifier = Modifier.height(24.dp)
                )

                JarvisCore()

                Spacer(
                    modifier = Modifier.height(24.dp)
                )

                Text(
                    "CONVERSAÇÃO",
                    color = Cyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )

                Spacer(
                    modifier = Modifier.height(10.dp)
                )

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),

                    verticalArrangement =
                        Arrangement.spacedBy(12.dp)
                ) {

                    items(messages) { message ->
                        MessageBubble(message)
                    }
                }

                InputArea(
                    input = input,

                    onInputChange = {
                        input = it
                    },

                    isSending = isSending,

                    onSend = {

                        val text = input.trim()

                        if (
                            text.isNotEmpty() &&
                            !isSending
                        ) {

                            messages =
                                messages +
                                ChatMessage(text, true)

                            input = ""
                            isSending = true

                            sendMessageToServer(text) { reply ->

                                messages =
                                    messages +
                                    ChatMessage(reply, false)

                                isSending = false
                            }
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

    val json = JSONObject()
        .put("message", message)

    val body = RequestBody.create(
        MediaType.parse(
            "application/json; charset=utf-8"
        ),
        json.toString()
    )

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

                    val responseText =
                        it.body()?.string()

                    val reply = if (it.isSuccessful) {

                        try {

                            JSONObject(
                                responseText ?: "{}"
                            ).optString(
                                "reply",
                                "O servidor respondeu, " +
                                "mas não enviou uma mensagem."
                            )

                        } catch (e: Exception) {

                            "Recebi uma resposta, " +
                            "mas não consegui interpretá-la."
                        }

                    } else {

                        "O servidor retornou um erro: " +
                        it.code()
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
                .border(
                    1.dp,
                    Cyan,
                    CircleShape
                ),

            contentAlignment = Alignment.Center
        ) {

            Text(
                "J",
                color = Cyan,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(
            modifier = Modifier.width(12.dp)
        )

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

        Spacer(
            modifier = Modifier.weight(1f)
        )

        Text(
            "● ONLINE",
            color = Cyan,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun JarvisCore() {

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Panel,
                RoundedCornerShape(24.dp)
            )
            .border(
                1.dp,
                Color(0xFF203447),
                RoundedCornerShape(24.dp)
            )
            .padding(24.dp),

        horizontalAlignment =
            Alignment.CenterHorizontally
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
                .border(
                    2.dp,
                    Cyan,
                    CircleShape
                ),

            contentAlignment = Alignment.Center
        ) {

            Box(
                modifier = Modifier
                    .size(80.dp)
                    .background(
                        Cyan.copy(alpha = 0.10f),
                        CircleShape
                    )
                    .border(
                        1.dp,
                        Cyan,
                        CircleShape
                    ),

                contentAlignment = Alignment.Center
            ) {

                Text(
                    "J",
                    color = Cyan,
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Light
                )
            }
        }

        Spacer(
            modifier = Modifier.height(18.dp)
        )

        Text(
            "SYSTEM READY",
            color = Cyan,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 3.sp
        )

        Spacer(
            modifier = Modifier.height(6.dp)
        )

        Text(
            "Aguardando interação",
            color = TextSecondary,
            fontSize = 12.sp
        )
    }
}

@Composable
fun MessageBubble(
    message: ChatMessage
) {

    Row(
        modifier = Modifier.fillMaxWidth(),

        horizontalArrangement =
            if (message.isUser)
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
                if (message.isUser)
                    "VOCÊ"
                else
                    "J.A.R.V.I.S.",

                color =
                    if (message.isUser)
                        Cyan
                    else
                        TextSecondary,

                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )

            Spacer(
                modifier = Modifier.height(6.dp)
            )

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
    onSend: () -> Unit
) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Panel,
                RoundedCornerShape(18.dp)
            )
            .border(
                1.dp,
                Color(0xFF26394A),
                RoundedCornerShape(18.dp)
            )
            .padding(10.dp),

        verticalAlignment =
            Alignment.CenterVertically
    ) {

        BasicTextField(
            value = input,

            onValueChange = onInputChange,

            modifier = Modifier
                .weight(1f)
                .padding(10.dp),

            textStyle =
                androidx.compose.ui.text.TextStyle(
                    color = TextPrimary,
                    fontSize = 14.sp
                ),

            singleLine = true,

            decorationBox = { innerTextField ->

                if (input.isEmpty()) {

                    Text(
                        "Digite uma mensagem...",
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                }

                innerTextField()
            }
        )

        Button(
            onClick = onSend,

            enabled =
                !isSending &&
                input.isNotBlank(),

            colors =
                ButtonDefaults.buttonColors(
                    containerColor = Cyan,
                    contentColor = Background
                ),

            shape =
                RoundedCornerShape(12.dp)
        ) {

            Text(
                if (isSending)
                    "ENVIANDO..."
                else
                    "ENVIAR",

                fontWeight = FontWeight.Bold
            )
        }
    }
}
