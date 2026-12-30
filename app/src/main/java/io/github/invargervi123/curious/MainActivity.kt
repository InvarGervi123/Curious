package io.github.invargervi123.curious

import android.Manifest
import android.content.*
import android.net.Uri
import android.os.*
import android.speech.tts.*
import android.widget.Toast
import androidx.activity.*
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import org.json.JSONArray
import java.util.Locale

private val gold = Color(0xFFFFDA8A)
private val muted = Color(0xFFAAA9A5)
private val serif = FontFamily.Serif

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(0), navigationBarStyle = SystemBarStyle.dark(0))
        val library = library()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(background = Color.Black, surface = Color.Black,
                primary = gold, onPrimary = Color.Black)) {
                Surface(Modifier.fillMaxSize()) {
                    Magazine(library, intent.getStringExtra("story"))
                }
            }
        }
    }
}

@Composable
private fun Magazine(stories: List<Story>, initial: String?) {
    val context = LocalContext.current
    val prefs = remember { context.preferences() }
    var current by rememberSaveable { mutableStateOf(initial) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var settings by rememberSaveable { mutableStateOf(false) }
    var size by remember { mutableIntStateOf(prefs.getInt("size", 20)) }
    var daily by remember { mutableStateOf(prefs.getBoolean("daily", false)) }
    var saved by remember { mutableStateOf(prefs.getStringSet("saved", emptySet()).orEmpty()) }
    var recent by remember {
        val rows = JSONArray(prefs.getString("history", "[]"))
        mutableStateOf(List(rows.length()) { rows.getString(it) })
    }
    var selection by remember { mutableStateOf<String?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        daily = it
        Daily.schedule(context, it)
    }
    fun browse(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No browser available", Toast.LENGTH_SHORT).show()
        }
    }
    fun random() { current = stories.filter { it.title != current }.random().title }
    val story = stories.find { it.title == current }
    val scroll = rememberLazyListState()
    BackHandler(story != null) { current = null }
    Column(Modifier.safeDrawingPadding().fillMaxSize().widthIn(max = 740.dp)
        .padding(horizontal = 20.dp)) {
        if (story == null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Curious", Modifier.weight(1f), fontFamily = serif, fontWeight = FontWeight.Bold,
                    fontSize = 36.sp)
                TextButton(onClick = { random() }) { Text("Surprise me") }
                TextButton(onClick = { settings = true }) { Text("Aa") }
            }
            val tabs = listOf("Explore", "Saved", "History")
            Row(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tabs.forEachIndexed { i, name ->
                    FilterChip(tab == i, { tab = i }, { Text(name) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = gold,
                            selectedLabelColor = Color.Black))
                }
            }
            val pick = stories.today()
            val articles = when (tab) {
                1 -> stories.filter { it.title in saved }
                2 -> recent.mapNotNull { title -> stories.find { it.title == title } }
                else -> stories - pick
            }
            LazyColumn(state = if (tab == 0) scroll else key(tab) { rememberLazyListState() }) {
                if (tab == 0) item {
                    Column(Modifier.fillMaxWidth().background(Color(0xFF242016), RoundedCornerShape(20.dp))
                        .clickable { current = pick.title }.padding(22.dp)) {
                        Label("Today’s pick   /   " + pick.topic)
                        Text(pick.title, Modifier.padding(vertical = 16.dp), fontSize = 31.sp,
                            lineHeight = 37.sp, fontFamily = serif)
                        Text("Read story   →", color = gold)
                    }
                    Spacer(Modifier.height(12.dp))
                }
                if (articles.isEmpty()) item {
                    Text(if (tab == 1) "Tap Save in a story to keep it here." else "Stories you open will appear here.",
                        Modifier.padding(vertical = 26.dp), color = muted)
                }
                items(articles, key = { it.title }) { article ->
                    Column(Modifier.fillMaxWidth().clickable { current = article.title }
                        .padding(vertical = 18.dp)) {
                        Label(article.topic)
                        Text(article.title, Modifier.padding(top = 6.dp), fontSize = 23.sp,
                            lineHeight = 29.sp, fontFamily = serif)
                    }
                    HorizontalDivider(color = Color(0xFF282828))
                }
            }
        } else key(story.title) {
            LaunchedEffect(story.title) {
                recent = listOf(story.title) + (recent - story.title)
                prefs.edit().putString("history", JSONArray(recent).toString()).apply()
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { current = null }) { Text("← Back") }
                Listen(story.body)
                TextButton(onClick = {
                    saved = if (story.title in saved) saved - story.title else saved + story.title
                    prefs.edit().putStringSet("saved", saved).apply()
                }) { Text(if (story.title in saved) "Saved ✓" else "Save") }
                TextButton(onClick = { settings = true }) { Text("Aa") }
            }
            Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 20.dp)) {
                Label(story.topic)
                Text(story.title, Modifier.padding(vertical = 18.dp), fontFamily = serif,
                    fontSize = 34.sp, lineHeight = 40.sp)
                ReadingText(story.body, size) { selection = it }
                Spacer(Modifier.height(18.dp))
                HorizontalDivider()
                TextButton(onClick = { browse(story.url) }) { Text("Source · " + story.source + " ↗") }
                Button(onClick = { random() }, modifier = Modifier.fillMaxWidth()) { Text("Surprise me") }
            }
        }
    }
    if (settings) AlertDialog(onDismissRequest = { settings = false }, title = { Text("Reading") },
        text = {
            Column {
                Text("Text size", fontSize = size.sp, fontFamily = serif)
                Slider(size.toFloat(), {
                    size = it.toInt()
                    prefs.edit().putInt("size", size).apply()
                }, valueRange = 16f..30f, steps = 13)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Daily story", Modifier.weight(1f))
                    Switch(daily, { enabled ->
                        if (enabled && Build.VERSION.SDK_INT >= 33)
                            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        else {
                            daily = enabled
                            Daily.schedule(context, enabled)
                        }
                    })
                }
                Text("Tap a word or hold and select a sentence to translate it.", color = muted)
            }
        }, confirmButton = { TextButton(onClick = { settings = false }) { Text("Done") } })
    selection?.let { phrase ->
        AlertDialog(onDismissRequest = { selection = null }, title = { Text("Translate") },
            text = { Column {
                Text(phrase, maxLines = 4)
                Text("Opens Google Translate and shares this text with Google.",
                    Modifier.padding(top = 12.dp), color = muted)
            } }, confirmButton = {
                Row {
                    for ((code, name) in listOf("iw" to "Hebrew", "ru" to "Russian")) {
                        TextButton(onClick = {
                            selection = null
                            browse("https://translate.google.com/?sl=en&tl=$code&text=" + Uri.encode(phrase) + "&op=translate")
                        }) { Text(name) }
                    }
                }
            })
    }
}

@Composable
private fun Label(name: String) {
    Text(name.uppercase(), color = gold, letterSpacing = 1.6.sp, fontSize = 11.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun Listen(body: String) {
    val context = LocalContext.current
    var engine by remember { mutableStateOf<TextToSpeech?>(null) }
    var playing by remember { mutableStateOf(false) }
    DisposableEffect(Unit) { onDispose { engine?.shutdown() } }
    fun finish(failed: Boolean) {
        playing = false
        if (failed) Toast.makeText(context, "Check your English speech engine and voice data.", Toast.LENGTH_LONG).show()
    }
    TextButton(onClick = {
        if (playing) {
            engine?.stop()
            playing = false
        } else {
            playing = true
            engine?.shutdown()
            val main = Handler(Looper.getMainLooper())
            var speaker: TextToSpeech? = null
            speaker = TextToSpeech(context.applicationContext) { status ->
                main.post {
                    val voice = speaker ?: return@post
                    if (!playing || engine !== voice) return@post
                    if (status != TextToSpeech.SUCCESS || voice.setLanguage(Locale.ENGLISH) < 0) {
                        finish(true)
                        return@post
                    }
                    voice.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(id: String) {}
                        override fun onDone(id: String) { main.post { if (engine === voice) finish(false) } }
                        override fun onError(id: String) { main.post { if (engine === voice) finish(true) } }
                    })
                    if (voice.speak(body, TextToSpeech.QUEUE_FLUSH, null, "story") == TextToSpeech.ERROR) finish(true)
                }
            }
            engine = speaker
        }
    }) { Text(if (playing) "Stop" else "Listen") }
}
