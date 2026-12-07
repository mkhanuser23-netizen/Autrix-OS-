package com.autrix.feature.assistant

import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.autrix.ai.AssistantRequestContext
import com.autrix.core.design.AutrixButton
import com.autrix.core.design.AutrixIcon
import com.autrix.core.design.AutrixIcons
import com.autrix.core.design.AutrixTheme
import com.autrix.core.design.AutrixType
import com.autrix.core.design.GlassPanel
import com.autrix.core.design.LocalReduceMotion
import com.autrix.core.design.PanelHeader
import com.autrix.core.design.ToggleRow
import com.autrix.core.model.AssistantContext
import com.autrix.core.model.AssistantIntent
import com.autrix.core.model.AutrixModule
import com.autrix.core.model.MediaAction
import com.autrix.core.model.ObdPid
import com.autrix.core.model.Reading
import com.autrix.core.model.SuggestionEngine
import com.autrix.core.model.ThemeMode
import com.autrix.core.model.shortenForSpeech
import com.autrix.feature.nav.NavViewModel
import com.autrix.feature.nav.Place
import com.autrix.feature.nav.handOff
import com.autrix.media.LocalMediaPlayback
import com.autrix.media.MediaState
import com.autrix.obd.LocalVehicle
import com.autrix.ui.RootViewModel
import com.autrix.weather.LocalWeather
import com.autrix.weather.WeatherState
import com.autrix.weather.degrees
import com.autrix.weather.describeWeather
import java.time.LocalTime
import java.util.Locale

private const val MIC = "M12 3a3 3 0 0 1 3 3v6a3 3 0 0 1-6 0V6a3 3 0 0 1 3-3zM5 11a7 7 0 0 0 14 0M12 18v3"

/** Text-to-speech for short replies; released when the screen closes. */
@Composable
private fun rememberSpeaker(): (String) -> Unit {
    val context = LocalContext.current
    val tts = remember {
        var ready = false
        val holder = arrayOfNulls<TextToSpeech>(1)
        holder[0] = TextToSpeech(context.applicationContext) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) holder[0]?.language = Locale.getDefault()
        }
        holder to { ready }
    }
    DisposableEffect(Unit) { onDispose { tts.first[0]?.shutdown() } }
    return { text -> if (tts.second()) tts.first[0]?.speak(shortenForSpeech(text), TextToSpeech.QUEUE_FLUSH, null, "autrix") }
}

@Composable
fun AssistantContent(
    driving: Boolean,
    rootVm: RootViewModel,
    onOpenModule: (AutrixModule) -> Unit,
    vm: AssistantViewModel = hiltViewModel(),
    navVm: NavViewModel = hiltViewModel(),
) {
    val c = AutrixTheme.colors
    val context = LocalContext.current
    val ui by vm.ui.collectAsStateWithLifecycle()
    val media = LocalMediaPlayback.current
    val mediaState by media.state.collectAsStateWithLifecycle()
    val weatherState by LocalWeather.current.state.collectAsStateWithLifecycle()
    val vehicleState by LocalVehicle.current.state.collectAsStateWithLifecycle()
    val recent by navVm.recent.collectAsStateWithLifecycle()
    var speakReplies by rememberSaveable { mutableStateOf(true) }
    var voiceError by rememberSaveable { mutableStateOf<String?>(null) }
    val speak = rememberSpeaker()
    val reply: (String) -> Unit = { if (speakReplies) speak(it) }

    val weatherText = (weatherState as? WeatherState.Ready)?.report?.let { "${it.temperatureC.degrees()} and ${describeWeather(it.code, it.isDay).lowercase()}" }
    val fuel = vehicleState.snapshot.values[ObdPid.FUEL]
    val playing = (mediaState as? MediaState.Active)?.nowPlaying

    fun runLocal(intent: AssistantIntent): String = when (intent) {
        is AssistantIntent.Navigate -> {
            val err = handOff(context, Place(intent.destination, intent.destination))
            if (err == null) { navVm.recordUse(intent.destination); "Sending ${intent.destination} to your maps app." } else err
        }
        is AssistantIntent.Media -> when {
            playing == null && intent.action != MediaAction.PLAY -> "Nothing is playing right now."
            mediaState == MediaState.NoAccess -> "Allow media access in AUTRIX Media first."
            else -> {
                when (intent.action) {
                    MediaAction.PLAY -> if (playing?.isPlaying != true) media.playPause()
                    MediaAction.PAUSE -> if (playing?.isPlaying == true) media.playPause()
                    MediaAction.NEXT -> media.next()
                    MediaAction.PREVIOUS -> media.previous()
                }
                when (intent.action) { MediaAction.PLAY -> "Playing."; MediaAction.PAUSE -> "Paused."; MediaAction.NEXT -> "Next track."; MediaAction.PREVIOUS -> "Previous track." }
            }
        }
        AssistantIntent.Weather -> weatherText?.let { "It's $it." } ?: "I don't have current weather yet."
        AssistantIntent.Fuel -> when (fuel) {
            is Reading.Live -> "Fuel is at ${fuel.value.toInt()} percent."
            is Reading.Demo -> "Only demo data is connected, so I can't tell your real fuel level."
            else -> "I can't read the fuel level. Connect an OBD-II adapter in AUTRIX Vehicle."
        }
        is AssistantIntent.Theme -> { rootVm.setThemeMode(if (intent.night) ThemeMode.NIGHT else ThemeMode.DAY); if (intent.night) "Night flight on." else "Day flight on." }
        is AssistantIntent.Open -> { onOpenModule(intent.module); "Opening ${intent.module.label}." }
    }

    fun submit(text: String) {
        val q = text.trim()
        if (q.isEmpty()) return
        val local = com.autrix.core.model.LocalIntentParser.parse(q)
        if (local != null) {
            val answer = runLocal(local)
            vm.recordLocal(q, answer)
            reply(answer)
        } else {
            vm.ask(
                q,
                AssistantRequestContext(
                    driving = driving,
                    localTime = LocalTime.now().withNano(0).toString(),
                    weather = weatherText,
                    fuelPercent = (fuel as? Reading.Live)?.value,
                    nowPlaying = playing?.let { listOfNotNull(it.title, it.artist).joinToString(" by ") },
                ),
                reply,
            )
        }
    }

    val voice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val heard = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (heard != null) submit(heard)
    }
    val listen = {
        voiceError = null
        try {
            voice.launch(
                Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(RecognizerIntent.EXTRA_PROMPT, "Ask AUTRIX"),
            )
        } catch (e: ActivityNotFoundException) {
            voiceError = "Voice input isn't available on this unit. Install a speech service such as Google."
        }
    }

    val suggestions = SuggestionEngine.suggest(
        AssistantContext(
            hour = LocalTime.now().hour,
            driving = driving,
            fuelPercent = fuel,
            coolantC = vehicleState.snapshot.values[ObdPid.COOLANT],
            weatherCode = (weatherState as? WeatherState.Ready)?.report?.code,
            mediaPlaying = playing?.isPlaying == true,
            mediaAvailable = playing != null,
            recentDestination = recent.firstOrNull()?.label,
        ),
    )

    Column(Modifier.widthIn(max = 900.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            MicButton(listening = ui.busy, onClick = listen)
            Column(Modifier.weight(1f)) {
                Text(if (ui.busy) "Thinking…" else "Tap and speak", style = AutrixType.Headline, color = c.ink)
                Text(
                    "Try “take me to the airport”, “next song”, “how much fuel” or “night mode”." +
                        if (vm.aiConfigured) " Open questions go to the AUTRIX assistant." else "",
                    style = AutrixType.BodySmall, color = c.muted,
                )
            }
        }
        if (voiceError != null) Text(voiceError!!, style = AutrixType.BodySmall, color = c.warning)
        if (!driving) AskField(onSubmit = ::submit)

        ui.exchanges.lastOrNull()?.let { e ->
            GlassPanel(Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("“${e.question}”", style = AutrixType.BodySmall, color = c.muted)
                    Text(e.answer ?: "…", style = AutrixType.Title, color = if (e.failed) c.warning else c.ink)
                }
            }
        }

        if (suggestions.isNotEmpty()) {
            PanelHeader("SUGGESTIONS")
            suggestions.take(3).forEach { s ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .background(c.panelStrong, RoundedCornerShape(14.dp))
                        .border(1.dp, if (s.urgent) c.warning else c.line, RoundedCornerShape(14.dp))
                        .then(if (s.intent != null) Modifier.clickable(role = Role.Button) { val a = runLocal(s.intent!!); vm.recordLocal(s.title, a); reply(a) } else Modifier)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(s.title, style = AutrixType.Body.copy(fontWeight = FontWeight.SemiBold), color = if (s.urgent) c.warning else c.ink)
                        Text(s.detail, style = AutrixType.Caption, color = c.muted)
                    }
                }
            }
        }
        ToggleRow("Speak replies", speakReplies, onCheckedChange = { speakReplies = it })
    }
}

@Composable
private fun MicButton(listening: Boolean, onClick: () -> Unit) {
    val c = AutrixTheme.colors
    val reduce = LocalReduceMotion.current
    val pulse = if (listening && !reduce) {
        rememberInfiniteTransition(label = "mic").animateFloat(0f, 1f, infiniteRepeatable(tween(1400), RepeatMode.Restart), label = "pulse").value
    } else 0f
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(112.dp)) {
        Canvas(Modifier.size(112.dp)) {
            drawCircle(Brush.radialGradient(listOf(c.accent.copy(alpha = 0.35f * (1 - pulse) + 0.1f), Color.Transparent)), radius = size.minDimension / 2 * (0.75f + 0.25f * pulse))
        }
        Box(
            Modifier
                .size(80.dp)
                .background(c.accent, CircleShape)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { contentDescription = "Speak to AUTRIX" },
            contentAlignment = Alignment.Center,
        ) {
            AutrixIcon(MIC, null, c.onAccent, size = 34.dp)
        }
    }
}

@Composable
private fun AskField(onSubmit: (String) -> Unit) {
    val c = AutrixTheme.colors
    var text by rememberSaveable { mutableStateOf("") }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BasicTextField(
            value = text,
            onValueChange = { text = it.take(300) },
            singleLine = true,
            textStyle = AutrixType.Body.copy(color = c.ink),
            cursorBrush = SolidColor(c.accent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onSubmit(text); text = "" }),
            // The whole 52dp box is the field, so it is easy to hit and TalkBack names it.
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 52.dp)
                .background(c.panelStrong, RoundedCornerShape(16.dp))
                .border(1.dp, c.line, RoundedCornerShape(16.dp))
                .semantics { contentDescription = "Type a question for the assistant" },
            decorationBox = { inner ->
                Box(Modifier.heightIn(min = 52.dp).padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
                    if (text.isEmpty()) Text("Or type a question (parked)", style = AutrixType.Body, color = c.muted)
                    inner()
                }
            },
        )
        AutrixButton("Ask", onClick = { onSubmit(text); text = "" }, enabled = text.isNotBlank(), icon = AutrixIcons.Assistant)
    }
}
