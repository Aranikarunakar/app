package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppStrings
import com.example.model.AppLanguage
import com.example.model.ChatMessage
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LanguageDropdownChip
import com.example.ui.components.NoticeBanner
import java.util.Locale

@Composable
fun AssistantScreen(
    language: AppLanguage,
    messages: List<ChatMessage>,
    streamingReply: String,
    isTyping: Boolean,
    errorMessage: String?,
    onLanguageChange: (AppLanguage) -> Unit,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit,
) {
    val context = LocalContext.current
    val isTe = language == AppLanguage.TE
    val strings = remember(language) { AppStrings.forLanguage(language) }
    var inputText by remember { mutableStateOf("") }
    var showClearDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val tts = remember {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance?.language = Locale.US
            }
        }
        instance
    }

    DisposableEffect(Unit) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                inputText = spoken
            }
        }
    }

    val suggestions = if (isTe) {
        listOf(
            "వరిలో అగ్గి తెగులు నివారణ ఎలా?",
            "మిరపకు సేంద్రియ పురుగుమందులు",
            "టమాటాకు నీటిపారుదల ఎప్పుడు పెట్టాలి?",
            "నేల సారం పెంచుకోవడం ఎలా?",
        )
    } else {
        listOf(
            "How to manage early blight in tomato?",
            "Organic pest control options for chilli",
            "Best irrigation timing for paddy?",
            "How to improve soil organic matter?",
        )
    }

    LaunchedEffect(messages.size, streamingReply) {
        if (messages.isNotEmpty() || streamingReply.isNotEmpty()) {
            listState.animateScrollToItem((messages.size + if (streamingReply.isNotEmpty()) 1 else 0).coerceAtLeast(0))
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.assistantTitle,
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = strings.assistantSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                LanguageDropdownChip(
                    selectedLanguage = language,
                    onLanguageChange = onLanguageChange,
                    modifier = Modifier.testTag("assistant_language_chip")
                )
                if (messages.isNotEmpty()) {
                    IconButton(
                        onClick = { showClearDialog = true },
                        modifier = Modifier.testTag("clear_chat_button")
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Clear conversation")
                    }
                }
            }
        }

        // Chat List
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty() && streamingReply.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Default.Eco,
                        title = strings.assistantEmptyTitle,
                        description = strings.assistantEmptyDesc
                    )
                }
            }

            items(messages, key = { it.id.ifBlank { "${it.sender}_${it.content.hashCode()}" } }) { msg ->
                ChatBubble(
                    text = msg.content,
                    isUser = msg.sender == "user",
                    onSpeak = if (msg.sender == "model") {
                        {
                            val msgLang = AppLanguage.fromCode(msg.language)
                            tts.language = Locale.forLanguageTag(msgLang.localeTag)
                            tts.speak(msg.content.take(800), TextToSpeech.QUEUE_FLUSH, null, "mf_tts")
                        }
                    } else null
                )
            }

            if (streamingReply.isNotEmpty()) {
                item {
                    ChatBubble(text = streamingReply, isUser = false, onSpeak = null)
                }
            } else if (isTyping) {
                item {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            strings.thinkingText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (errorMessage != null) {
                item {
                    NoticeBanner(
                        icon = Icons.Default.Eco,
                        text = errorMessage,
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        // Suggested prompts
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            suggestions.forEach { prompt ->
                SuggestionChip(
                    onClick = { onSendMessage(prompt) },
                    label = { Text(prompt, maxLines = 1) }
                )
            }
        }

        // Input Composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.localeTag)
                        putExtra(RecognizerIntent.EXTRA_PROMPT, strings.assistantInputPlaceholder)
                    }
                    try {
                        voiceLauncher.launch(intent)
                    } catch (_: Exception) { }
                },
                modifier = Modifier.testTag("assistant_voice_button")
            ) {
                Icon(Icons.Default.Mic, contentDescription = "Voice input", tint = MaterialTheme.colorScheme.primary)
            }

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text(strings.assistantInputPlaceholder) },
                maxLines = 3,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.weight(1f).testTag("assistant_input_field")
            )

            Spacer(Modifier.width(6.dp))

            IconButton(
                onClick = {
                    val toSend = inputText.trim()
                    if (toSend.isNotEmpty()) {
                        inputText = ""
                        onSendMessage(toSend)
                    }
                },
                enabled = inputText.isNotBlank() && !isTyping,
                modifier = Modifier
                    .background(
                        if (inputText.isNotBlank() && !isTyping) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant,
                        RoundedCornerShape(50)
                    )
                    .testTag("assistant_send_button")
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send",
                    tint = if (inputText.isNotBlank() && !isTyping) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(strings.clearChatTitle) },
            text = { Text(strings.clearChatDesc) },
            confirmButton = {
                TextButton(onClick = {
                    showClearDialog = false
                    onClearChat()
                }) { Text(strings.btnClear) }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text(strings.btnCancel) }
            }
        )
    }
}

@Composable
private fun ChatBubble(
    text: String,
    isUser: Boolean,
    onSpeak: (() -> Unit)?,
) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            tonalElevation = if (isUser) 0.dp else 1.dp,
            border = if (isUser) null else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
                if (onSpeak != null) {
                    Spacer(Modifier.height(4.dp))
                    Row(modifier = Modifier.align(Alignment.End)) {
                        IconButton(onClick = onSpeak) {
                            Icon(
                                Icons.Default.VolumeUp,
                                contentDescription = "Read aloud",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
