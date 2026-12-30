package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ai.ExtractionSource
import com.example.ui.theme.QfAiTeal
import com.example.ui.theme.QfAiTealBorder
import com.example.ui.theme.QfAiTealBright
import com.example.ui.theme.QfAiTealGlowFill
import com.example.ui.theme.QfAiTealSoft
import com.example.ui.theme.QfElectricAmber
import com.example.ui.theme.QfElectricAmberBorder
import com.example.ui.theme.QfElectricAmberSoft
import com.example.ui.theme.QfObsidian
import com.example.ui.theme.QfSurfaceWhite
import com.example.ui.theme.QfUrgentRed
import com.example.ui.theme.QfUrgentRedBorder
import com.example.ui.theme.QfUrgentRedSoft
import com.example.ui.theme.QfZincTextSecondary
import com.example.ui.theme.QfZincTextTertiary
import java.util.Locale

@Composable
fun AiIntakeCard(
    prompt: String,
    isAnalyzing: Boolean,
    followUpMessage: String?,
    missingFields: List<String>,
    source: ExtractionSource?,
    errorMessage: String?,
    onPromptChange: (String) -> Unit,
    onAutoFillClick: () -> Unit,
    onVoiceResult: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isInPreview = LocalInspectionMode.current

    var isListening by remember { mutableStateOf(false) }
    var partialTranscript by remember { mutableStateOf("") }
    var voiceError by remember { mutableStateOf<String?>(null) }
    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    val currentOnPromptChange by rememberUpdatedState(onPromptChange)
    val currentOnVoiceResult by rememberUpdatedState(onVoiceResult)

    val permissionDeniedMsg = stringResource(R.string.ai_voice_permission_denied)
    val voiceUnavailableMsg = stringResource(R.string.ai_voice_unavailable)

    fun startSpeechCapture() {
        voiceError = null
        partialTranscript = ""

        if (isInPreview || !SpeechRecognizer.isRecognitionAvailable(context)) {
            voiceError = voiceUnavailableMsg
            return
        }

        val recognizer = speechRecognizer ?: SpeechRecognizer.createSpeechRecognizer(context).also { created ->
            created.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListening = true
                    voiceError = null
                }

                override fun onBeginningOfSpeech() {
                    isListening = true
                }

                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    isListening = false
                }

                override fun onError(error: Int) {
                    isListening = false
                    partialTranscript = ""
                    voiceError = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Didn't catch that — tap Speak to Fill and try again."
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error. Please check your microphone."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> permissionDeniedMsg
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Voice recognition needs a connection right now. Try typing above."
                        SpeechRecognizer.ERROR_CLIENT -> null
                        else -> "Couldn't finish listening. Tap Speak to Fill to retry."
                    }
                }

                override fun onResults(results: Bundle?) {
                    isListening = false
                    val spoken = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    partialTranscript = ""
                    if (spoken.isNotEmpty()) {
                        currentOnPromptChange(spoken)
                        currentOnVoiceResult(spoken)
                    } else {
                        voiceError = "Didn't catch any words — try speaking a bit closer."
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (partial.isNotEmpty()) {
                        partialTranscript = partial
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
            speechRecognizer = created
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        runCatching {
            recognizer.startListening(intent)
            isListening = true
        }.onFailure {
            isListening = false
            voiceError = voiceUnavailableMsg
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            startSpeechCapture()
        } else {
            voiceError = permissionDeniedMsg
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { speechRecognizer?.cancel() }
            runCatching { speechRecognizer?.destroy() }
            speechRecognizer = null
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "voice_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isListening) 1.18f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_scale",
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = if (isListening) 0.45f else 0f,
        targetValue = if (isListening) 0.10f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )

    val combinedError = voiceError ?: errorMessage

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .neoShadow(offset = 2.dp, color = QfAiTeal, cornerRadius = 14.dp)
            .testTag("ai_intake_card"),
        shape = RoundedCornerShape(14.dp),
        color = QfAiTealSoft,
        border = BorderStroke(1.dp, QfAiTealBorder),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Badge + calming header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(QfAiTeal),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = QfSurfaceWhite,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.ai_intake_badge),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp,
                    ),
                    color = QfAiTeal,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.ai_intake_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = QfObsidian,
                )
                Text(
                    text = stringResource(R.string.ai_intake_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = QfZincTextSecondary,
                )
            }

            // Natural-language input box + prominent Speak to Fill mic button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = if (isListening && partialTranscript.isNotEmpty()) partialTranscript else prompt,
                    onValueChange = { text ->
                        voiceError = null
                        onPromptChange(text)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_intake_input"),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.ai_intake_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = QfZincTextTertiary,
                        )
                    },
                    enabled = !isAnalyzing && !isListening,
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(10.dp),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = QfObsidian),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = QfSurfaceWhite,
                        unfocusedContainerColor = QfSurfaceWhite,
                        disabledContainerColor = if (isListening) QfAiTealGlowFill.copy(alpha = 0.45f) else QfSurfaceWhite.copy(alpha = 0.85f),
                        focusedBorderColor = QfAiTeal,
                        unfocusedBorderColor = QfAiTealBorder,
                        disabledBorderColor = if (isListening) QfAiTealBright else QfAiTealBorder,
                        disabledTextColor = QfObsidian,
                        cursorColor = QfAiTeal,
                    ),
                )

                // Prominent pulsing Microphone Button ("Speak to Fill")
                Box(
                    modifier = Modifier.size(width = 76.dp, height = 84.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isListening) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .scale(pulseScale)
                                .alpha(pulseAlpha)
                                .clip(RoundedCornerShape(14.dp))
                                .background(QfUrgentRed),
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .size(width = 74.dp, height = 82.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(
                                enabled = !isAnalyzing,
                                role = Role.Button,
                            ) {
                                if (isListening) {
                                    runCatching { speechRecognizer?.stopListening() }
                                    isListening = false
                                } else {
                                    val hasPermission = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO,
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPermission) {
                                        startSpeechCapture()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            }
                            .testTag("ai_voice_button"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isListening) QfUrgentRed else QfSurfaceWhite,
                        border = BorderStroke(
                            width = if (isListening) 1.5.dp else 1.25.dp,
                            color = if (isListening) QfUrgentRed else QfAiTeal,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (isListening) QfSurfaceWhite.copy(alpha = 0.22f) else QfAiTealGlowFill),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                                    contentDescription = if (isListening) "Stop listening" else stringResource(R.string.ai_voice_speak_to_fill),
                                    tint = if (isListening) QfSurfaceWhite else QfAiTeal,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(modifier = Modifier.size(5.dp))
                            Text(
                                text = if (isListening) "Stop" else "Speak\nto Fill",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 11.sp,
                                    fontSize = 9.5.sp,
                                ),
                                color = if (isListening) QfSurfaceWhite else QfAiTeal,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                            )
                        }
                    }
                }
            }

            // Live listening indicator + partial transcript
            AnimatedVisibility(
                visible = isListening,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_voice_listening_banner"),
                    shape = RoundedCornerShape(8.dp),
                    color = QfSurfaceWhite,
                    border = BorderStroke(1.dp, QfAiTealBright),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = null,
                            tint = QfUrgentRed,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (partialTranscript.isNotEmpty()) {
                                "“$partialTranscript”"
                            } else {
                                stringResource(R.string.ai_voice_listening)
                            },
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Medium,
                                color = QfObsidian,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Auto-Fill CTA Button
            Button(
                onClick = onAutoFillClick,
                enabled = !isAnalyzing && !isListening,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("ai_autofill_button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = QfAiTeal,
                    contentColor = QfSurfaceWhite,
                    disabledContainerColor = QfAiTeal.copy(alpha = 0.65f),
                    disabledContentColor = QfSurfaceWhite,
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            ) {
                if (isAnalyzing) {
                    CircularProgressIndicator(
                        color = QfSurfaceWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.ai_intake_loading),
                        style = MaterialTheme.typography.labelLarge,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.ai_intake_button),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            // Validation or voice error
            AnimatedVisibility(visible = combinedError != null) {
                if (combinedError != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = QfUrgentRedSoft,
                        border = BorderStroke(1.dp, QfUrgentRedBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = QfUrgentRed,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = combinedError,
                                style = MaterialTheme.typography.bodySmall,
                                color = QfUrgentRed,
                            )
                        }
                    }
                }
            }

            // Calming AI Follow-Up Response Bubble
            AnimatedVisibility(
                visible = followUpMessage != null && !isAnalyzing,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                if (followUpMessage != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_followup_bubble"),
                        shape = RoundedCornerShape(10.dp),
                        color = QfSurfaceWhite,
                        border = BorderStroke(1.dp, QfAiTealBorder),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Psychology,
                                        contentDescription = null,
                                        tint = QfAiTeal,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "QUANTUMFIND ASSISTANT",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.4.sp,
                                        ),
                                        color = QfAiTeal,
                                    )
                                }

                                if (source != null) {
                                    val isOfflineFallback = source == ExtractionSource.LOCAL_FALLBACK
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isOfflineFallback) QfElectricAmberSoft else QfAiTealGlowFill,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isOfflineFallback) QfElectricAmberBorder else QfAiTealBorder,
                                        ),
                                    ) {
                                        Text(
                                            text = if (isOfflineFallback) {
                                                stringResource(R.string.ai_source_local)
                                            } else {
                                                stringResource(R.string.ai_source_gemini)
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = if (isOfflineFallback) QfElectricAmber else QfAiTeal,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }

                            if (source == ExtractionSource.LOCAL_FALLBACK) {
                                Text(
                                    text = stringResource(R.string.ai_fallback_note),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium,
                                        color = QfElectricAmber,
                                    ),
                                    modifier = Modifier.testTag("ai_offline_fallback_note"),
                                )
                            }

                            Text(
                                text = followUpMessage,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = QfObsidian,
                                    fontWeight = FontWeight.Medium,
                                ),
                            )

                            if (missingFields.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    missingFields.forEach { field ->
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = QfAiTealSoft,
                                            border = BorderStroke(1.dp, QfAiTealBorder),
                                        ) {
                                            Text(
                                                text = "Check: $field",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = QfAiTeal,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AiAutoFilledTag(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .border(1.dp, QfAiTealBright, RoundedCornerShape(4.dp)),
        shape = RoundedCornerShape(4.dp),
        color = QfAiTealGlowFill,
    ) {
        Text(
            text = stringResource(R.string.ai_filled_badge),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
            ),
            color = QfAiTeal,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
        )
    }
}
