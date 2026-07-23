package com.example.myexpenses.feature.home.presentation

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myexpenses.R
import com.example.myexpenses.core.common.Category
import com.example.myexpenses.core.common.TransactionType
import com.example.myexpenses.core.ui.SoundPlayer
import com.example.myexpenses.core.ui.theme.AppColors
import com.example.myexpenses.core.voice.ParsedVoiceIntent

/**
 * Press-and-hold voice entry — reached from the Home FAB's "Voice" option.
 * On-device [android.speech.SpeechRecognizer] → [com.example.myexpenses.core.voice.VoiceNLPParser]
 * → editable preview → save. Independent of the manual Add screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceEntryScreen(
    onNavigateBack: () -> Unit,
    viewModel: VoiceViewModel = hiltViewModel()) {

    val voiceState by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Track permission state so the press-and-hold gesture knows whether
    // to start listening or trigger the system permission prompt.
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        // Don't auto-start on grant — user has to press-and-hold deliberately.
    }

    LaunchedEffect(voiceState) {
        if (voiceState == VoiceUiState.Saved) {
            SoundPlayer.playOnce(context, R.raw.faaaa)
            onNavigateBack()
        }
    }

    Scaffold(
        containerColor = AppColors.Background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Voice Entry",
                        style = MaterialTheme.typography.titleLarge,
                        color = AppColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.reset(); onNavigateBack() }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = AppColors.TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.Background)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Spacer(Modifier.height(8.dp))

            MicButton(
                isListening = voiceState is VoiceUiState.Listening || voiceState is VoiceUiState.Partial,
                hasPermission = hasMicPermission,
                onPressStart = { viewModel.startListening() },
                onRelease = { viewModel.stopListening() },
                onCancel = { viewModel.reset() },
                onRequestPermission = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
            )

            AnimatedContent(
                targetState = voiceState,
                transitionSpec = { fadeIn(tween(200)).togetherWith(fadeOut(tween(150))) },
                label = "voice_status"
            ) { state ->
                Text(
                    text = when (state) {
                        is VoiceUiState.Idle        -> "Hold the mic to speak"
                        is VoiceUiState.Listening   -> "Listening… release to send"
                        is VoiceUiState.Partial     -> "\"${state.text}\""
                        is VoiceUiState.Recognized  -> "Got it!"
                        is VoiceUiState.SpeechError -> state.message
                        is VoiceUiState.Saved       -> "Saved!"
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = when (state) {
                        is VoiceUiState.Listening   -> AppColors.Primary
                        is VoiceUiState.SpeechError -> AppColors.Expense
                        else -> AppColors.TextSecondary
                    },
                    textAlign = TextAlign.Center
                )
            }

            AnimatedVisibility(visible = voiceState is VoiceUiState.Listening) {
                WaveformBars()
            }

            if (voiceState is VoiceUiState.Partial) {
                TranscriptCard((voiceState as VoiceUiState.Partial).text)
            }

            if (voiceState is VoiceUiState.Recognized) {
                val recognized = voiceState as VoiceUiState.Recognized
                TranscriptCard(recognized.rawText)
                Spacer(Modifier.height(4.dp))
                ParsedPreviewCard(recognized.parsed, recognized.category)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.reset() },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Retry")
                    }
                    Button(
                        onClick = { viewModel.saveVoiceTransaction {} },
                        enabled = recognized.parsed.amount != null,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AppColors.Primary,
                            contentColor = AppColors.Background,
                            disabledContainerColor = AppColors.PrimaryContainer,
                            disabledContentColor = AppColors.TextDisabled
                        )
                    ) {
                        Icon(Icons.Rounded.Check, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (voiceState is VoiceUiState.Idle || voiceState is VoiceUiState.SpeechError) {
                Text(
                    text = "Try: \"Spent 500 on food\" or \"Received 20000 salary\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextDisabled,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * WhatsApp-style press-and-hold microphone button.
 *
 *  • Press down → onPressStart() (start listening; permission must already be granted)
 *  • Release   → onRelease() (finalize and process the captured speech)
 *  • Cancelled (parent intercepted gesture) → onCancel()
 */
@Composable
private fun MicButton(
    isListening: Boolean,
    hasPermission: Boolean,
    onPressStart: () -> Unit,
    onRelease: () -> Unit,
    onCancel: () -> Unit,
    onRequestPermission: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "mic_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.22f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulse_scale"
    )
    // Press-state scale — the whole button bumps up when finger is down.
    var pressed by remember { mutableStateOf(false) }
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 1.15f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "press_scale"
    )

    Box(contentAlignment = Alignment.Center) {
        if (isListening) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(AppColors.Primary.copy(alpha = 0.18f))
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(88.dp)
                .scale(pressScale)
                .clip(CircleShape)
                .background(if (isListening) AppColors.Primary else AppColors.PrimaryContainer)
                .then(
                    if (!isListening) Modifier.border(1.dp, AppColors.Border, CircleShape)
                    else Modifier
                )
                .pointerInput(hasPermission) {
                    detectTapGestures(
                        onPress = {
                            if (!hasPermission) {
                                onRequestPermission()
                                return@detectTapGestures
                            }
                            pressed = true
                            onPressStart()
                            // Wait for release; tryAwaitRelease returns false
                            // if the gesture was cancelled (e.g. parent took over).
                            val released = tryAwaitRelease()
                            pressed = false
                            if (released) onRelease() else onCancel()
                        }
                    )
                }
        ) {
            Icon(
                imageVector = Icons.Rounded.Mic,
                contentDescription = "Hold to record",
                tint = if (isListening) AppColors.Background else AppColors.Primary,
                modifier = Modifier.size(40.dp)
            )
        }
    }
}

@Composable
private fun TranscriptCard(text: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = AppColors.SurfaceCard,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "\"$text\"",
            style = MaterialTheme.typography.titleMedium,
            color = AppColors.TextPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(20.dp)
        )
    }
}

@Composable
private fun ParsedPreviewCard(parsed: ParsedVoiceIntent, category: Category) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = AppColors.SurfaceElevated,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Parsed as", style = MaterialTheme.typography.labelSmall, color = AppColors.TextSecondary)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                parsed.amount?.let { amount ->
                    val amountColor = if (parsed.type == TransactionType.INCOME) AppColors.Income else AppColors.Expense
                    ParsedChip(label = "₹${String.format("%.0f", amount)}", color = amountColor)
                } ?: ParsedChip(label = "Amount?", color = AppColors.Expense)

                parsed.type?.let { type ->
                    ParsedChip(label = type.name.lowercase().replaceFirstChar { it.uppercase() }, color = AppColors.Primary)
                }

                ParsedChip(label = "${category.emoji} ${category.label}", color = AppColors.TextSecondary)
            }
            if (parsed.amount == null) {
                Text(
                    "No amount detected — say something like \"spent 200\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.Warning
                )
            }
        }
    }
}

@Composable
private fun ParsedChip(label: String, color: Color) {
    Surface(shape = RoundedCornerShape(50), color = color.copy(alpha = 0.15f)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun WaveformBars() {
    val infiniteTransition = rememberInfiniteTransition(label = "waveform")
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(7) { index ->
            val animatedHeight by infiniteTransition.animateFloat(
                initialValue = 6f,
                targetValue = if (index % 2 == 0) 36f else 24f,
                animationSpec = infiniteRepeatable(
                    animation = tween(400 + index * 60, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "bar_$index"
            )
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(animatedHeight.dp)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(AppColors.Primary, AppColors.PrimaryDim)))
            )
        }
    }
}
