package com.afterglow.app

import android.graphics.Color as AColor
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

val BG = Color(0xFF0E0E18)
val SURF = Color(0xFF1B1B2B)
val THEMES = linkedMapOf(
    "Mor" to Color(0xFF8B5CF6),
    "Mavi" to Color(0xFF3B82F6),
    "Gül" to Color(0xFFF43F5E),
    "Yeşil" to Color(0xFF10B981),
    "Turuncu" to Color(0xFFF97316),
    "Turkuaz" to Color(0xFF06B6D4)
)

fun hueOf(c: Color): Float {
    val hsv = FloatArray(3)
    AColor.colorToHSV(c.toArgb(), hsv)
    return hsv[0]
}

fun fmt(ms: Long): String {
    val s = (ms / 1000).toInt()
    return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}

@Composable
fun App(vm: Vm) {
    val accent = THEMES[vm.theme] ?: Color(0xFF8B5CF6)
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val n = vm.photoTarget
        if (uri != null && n != null) vm.setPhoto(n, uri)
    }
    val pickPhoto: (String) -> Unit = { name ->
        vm.photoTarget = name
        pick.launch("image/*")
    }
    BackHandler(enabled = vm.screen != "home") { vm.back() }
    LaunchedEffect(vm.message) {
        if (vm.message.isNotEmpty()) {
            delay(2500)
            vm.message = ""
        }
    }
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = accent, background = BG, surface = BG,
            onBackground = Color.White, onSurface = Color.White
        )
    ) {
        Surface(Modifier.fillMaxSize(), color = BG) {
            Box(Modifier.fillMaxSize()) {
                when (vm.screen) {
                    "player" -> PlayerScreen(vm, accent)
                    "list" -> ListScreen(vm, accent, pickPhoto)
                    else -> HomeScreen(vm, accent, pickPhoto)
                }
                if (vm.screen != "player") {
                    MiniBar(vm, accent, Modifier.align(Alignment.BottomCenter))
                }
                if (vm.message.isNotEmpty()) {
                    Box(
                        Modifier.align(Alignment.TopCenter).padding(top = 12.dp)
                            .clip(RoundedCornerShape(14.dp)).background(accent)
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                    ) { Text(vm.message, fontWeight = FontWeight.SemiBold) }
                }
                if (vm.newListDialog) {
                    NameDialog("Yeni liste", { vm.newList(it); vm.newListDialog = false }, { vm.newListDialog = false })
                }
                if (vm.pendingAdd != null) {
                    NameDialog("Yeni liste oluştur ve ekle", { vm.newAndAdd(it) }, { vm.pendingAdd = null })
                }
            }
        }
    }
}

@Composable
fun NameDialog(title: String, onOk: (String) -> Unit, onCancel: () -> Unit) {
    var s by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(title) },
        text = {
            TextField(value = s, onValueChange = { s = it }, singleLine = true, placeholder = { Text("Liste adı") })
        },
        confirmButton = { TextButton(onClick = { if (s.isNotBlank()) onOk(s.trim()) }) { Text("Tamam") } },
        dismissButton = { TextButton(onClick = onCancel) { Text("Vazgeç") } }
    )
}

// ---------------------------------------------------------------- ana ekran
@Composable
fun HomeScreen(vm: Vm, accent: Color, pickPhoto: (String) -> Unit) {
    var q by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Afterglow", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            for ((name, col) in THEMES) {
                Box(
                    Modifier.padding(start = 6.dp).size(if (name == vm.theme) 24.dp else 18.dp)
                        .clip(CircleShape).background(col).clickable { vm.changeTheme(name) }
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        TextField(
            value = q,
            onValueChange = { q = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            placeholder = { Text("Şarkı veya sanatçı ara…") },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { vm.search(q) }),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = SURF, unfocusedContainerColor = SURF,
                focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent
            )
        )
        Spacer(Modifier.height(12.dp))
        Text(vm.quote, color = Color(0xB3FFFFFF), fontSize = 14.sp)
        Spacer(Modifier.height(12.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 90.dp)
        ) {
            items(vm.cards()) { c ->
                val isList = c.key.startsWith("p:")
                val name = c.key.removePrefix("p:")
                CardView(
                    c, accent,
                    onClick = {
                        if (c.key == "new") {
                            vm.newListDialog = true
                        } else {
                            vm.openList(c.key)
                        }
                    },
                    menu = if (isList) listOf("🖼 Fotoğraf ekle" to { pickPhoto(name) }, "🗑 Sil" to { vm.deleteList(name) }) else emptyList()
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CardView(c: CardInfo, accent: Color, onClick: () -> Unit, menu: List<Pair<String, () -> Unit>>) {
    var open by remember { mutableStateOf(false) }
    Box(
        Modifier.fillMaxWidth().aspectRatio(1.25f).clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.55f), Color(0xFF1B1030))))
            .combinedClickable(onClick = onClick, onLongClick = { if (menu.isNotEmpty()) open = true })
    ) {
        val photo = c.photo
        if (photo != null) {
            AsyncImage(
                model = if (photo.startsWith("http")) photo else File(photo),
                contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000)))))
        Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
            Text(c.title, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(c.sub, fontSize = 12.sp, color = Color(0xB3FFFFFF))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for ((label, action) in menu) {
                DropdownMenuItem(text = { Text(label) }, onClick = { open = false; action() })
            }
        }
    }
}

// ---------------------------------------------------------------- liste ekranı
@Composable
fun ListScreen(vm: Vm, accent: Color, pickPhoto: (String) -> Unit) {
    val tracks = vm.listTracks()
    val isPlaylist = vm.listKind.startsWith("p:")
    val name = vm.listKind.removePrefix("p:")
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).clickable { vm.back() }, contentAlignment = Alignment.Center) {
                Text("‹", fontSize = 32.sp)
            }
            Text(vm.listTitle(), fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (tracks.isNotEmpty()) {
                Button(onClick = { vm.play(tracks, 0) }) { Text("▶ Çal") }
            }
        }
        if (isPlaylist) {
            Row {
                TextButton(onClick = { pickPhoto(name) }) { Text("🖼 Liste fotoğrafı") }
                TextButton(onClick = { vm.deleteList(name) }) { Text("🗑 Listeyi sil") }
            }
        }
        if (vm.searching) {
            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        }
        Text("İpucu: şarkının sağındaki + ile listeye ekle", fontSize = 12.sp, color = Color(0x99FFFFFF))
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 90.dp)) {
            itemsIndexed(tracks) { i, t ->
                TrackRow(
                    vm, t, accent, vm.current?.id == t.id,
                    onPlay = { vm.play(tracks, i) },
                    onRemove = if (isPlaylist) ({ vm.removeFrom(name, i) }) else null
                )
            }
        }
    }
}

@Composable
fun TrackRow(vm: Vm, t: Track, accent: Color, playing: Boolean, onPlay: () -> Unit, onRemove: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth().clickable { onPlay() }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        AsyncImage(
            model = thumb(t.id), contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)).background(SURF)
        )
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(t.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium,
                color = if (playing) accent else Color.White)
            Text(t.artist + if (t.dur > 0) "  ·  " + fmt(t.dur * 1000L) else "", maxLines = 1,
                overflow = TextOverflow.Ellipsis, fontSize = 12.sp, color = Color(0x99FFFFFF))
        }
        AddButton(vm, t, accent)
        if (onRemove != null) {
            Text("✕", Modifier.padding(start = 10.dp).clickable { onRemove() }, color = Color(0x99FFFFFF))
        }
    }
}

@Composable
fun AddButton(vm: Vm, t: Track, accent: Color, size: Dp = 38.dp) {
    var open by remember { mutableStateOf(false) }
    Box {
        Box(Modifier.size(size).clip(CircleShape).background(accent).clickable { open = true }, contentAlignment = Alignment.Center) {
            Text("+", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for (p in vm.playlists) {
                val has = p.tracks.any { it.id == t.id }
                DropdownMenuItem(text = { Text((if (has) "✔  " else "") + p.name) }, onClick = { open = false; vm.addTo(p.name, t) })
            }
            DropdownMenuItem(text = { Text("＋ Yeni liste oluştur…") }, onClick = { open = false; vm.pendingAdd = t })
        }
    }
}

// ---------------------------------------------------------------- mini çubuk
@Composable
fun MiniBar(vm: Vm, accent: Color, modifier: Modifier) {
    val t = vm.current ?: return
    Row(
        modifier.fillMaxWidth().padding(12.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xF01B1B2B))
            .clickable { vm.go("player") }.padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = thumb(t.id), contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp))
        )
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(t.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
            Text(t.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp, color = Color(0x99FFFFFF))
        }
        Ctl(if (vm.playing) 2 else 1, 44.dp, accent, true) { vm.toggle() }
    }
}

/** Çizilmiş kontrol düğmeleri: 0 geri, 1 oynat, 2 duraklat, 3 ileri. */
@Composable
fun Ctl(kind: Int, size: Dp, accent: Color, filled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(size).clip(CircleShape).background(if (filled) accent else Color(0x33FFFFFF)).clickable { onClick() }
    ) {
        Canvas(Modifier.fillMaxSize()) { drawGlyph(kind) }
    }
}

private fun DrawScope.drawGlyph(kind: Int) {
    val c = Offset(size.width / 2, size.height / 2)
    val u = size.width * 0.22f
    val w = Color.White
    when (kind) {
        1 -> drawPath(Path().apply {
            moveTo(c.x - u * 0.7f, c.y - u); lineTo(c.x - u * 0.7f, c.y + u); lineTo(c.x + u * 1.1f, c.y); close()
        }, w)
        2 -> {
            drawRoundRect(w, Offset(c.x - u * 0.9f, c.y - u), Size(u * 0.6f, u * 2f), CornerRadius(4f, 4f))
            drawRoundRect(w, Offset(c.x + u * 0.3f, c.y - u), Size(u * 0.6f, u * 2f), CornerRadius(4f, 4f))
        }
        3 -> {
            drawPath(Path().apply {
                moveTo(c.x - u * 0.9f, c.y - u * 0.9f); lineTo(c.x - u * 0.9f, c.y + u * 0.9f); lineTo(c.x + u * 0.6f, c.y); close()
            }, w)
            drawRect(w, Offset(c.x + u * 0.8f, c.y - u * 0.9f), Size(u * 0.28f, u * 1.8f))
        }
        else -> {
            drawPath(Path().apply {
                moveTo(c.x + u * 0.9f, c.y - u * 0.9f); lineTo(c.x + u * 0.9f, c.y + u * 0.9f); lineTo(c.x - u * 0.6f, c.y); close()
            }, w)
            drawRect(w, Offset(c.x - u * 1.08f, c.y - u * 0.9f), Size(u * 0.28f, u * 1.8f))
        }
    }
}

// ---------------------------------------------------------------- oynatıcı ekranı
@Composable
fun PlayerScreen(vm: Vm, accent: Color) {
    val t = vm.current
    var tt by remember { mutableFloatStateOf(0f) }
    var rot by remember { mutableFloatStateOf(0f) }
    val en by animateFloatAsState(if (vm.playing) 1f else 0.1f, tween(700), label = "en")
    val enS = rememberUpdatedState(en)
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { n ->
                if (last != 0L) rot = (rot + (n - last) / 1e9f * 28f * enS.value) % 360f
                last = n
                tt = n / 1e9f
            }
        }
    }
    val hue = remember(accent) { hueOf(accent) }
    var drag by remember { mutableStateOf<Float?>(null) }

    Box(Modifier.fillMaxSize()) {
        if (t != null) {
            AsyncImage(model = thumb(t.id), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        Box(Modifier.fillMaxSize().background(Color(0xDD0A0A14)))
        Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(CircleShape).clickable { vm.back() }, contentAlignment = Alignment.Center) {
                    Text("‹", fontSize = 32.sp)
                }
                Spacer(Modifier.weight(1f))
                if (t != null) AddButton(vm, t, accent)
            }

            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                val side = if (maxWidth < maxHeight) maxWidth else maxHeight
                Canvas(Modifier.fillMaxSize()) {
                    val cx = size.width / 2
                    val cy = size.height / 2
                    val r = min(size.width, size.height) * 0.30f
                    val time = tt
                    val beat = max(0f, sin(time * 2f * PI.toFloat() * 2f)).pow(3)
                    val n = 72
                    for (i in 0 until n) {
                        val k = if (i < n / 2) i else n - 1 - i
                        val v = (0.3f + 0.7f * abs(sin(time * 1.7f + k * 0.35f) * sin(time * 0.9f + k * 0.11f))) *
                            (0.15f + 0.85f * en) * (0.7f + 0.5f * beat)
                        val a = i.toFloat() / n * 2f * PI.toFloat() + time * 0.12f
                        val l = r * 0.08f + v * r * 0.8f
                        val dx = cos(a)
                        val dy = sin(a)
                        val col = Color.hsv((hue + v * 40f) % 360f, 0.6f, 1f)
                        val p0 = Offset(cx + dx * r, cy + dy * r)
                        val p1 = Offset(cx + dx * (r + l), cy + dy * (r + l))
                        drawLine(col.copy(alpha = 0.25f), p0, p1, strokeWidth = r * 0.12f, cap = StrokeCap.Round)
                        drawLine(col, p0, p1, strokeWidth = r * 0.05f, cap = StrokeCap.Round)
                    }
                }
                if (t != null) {
                    AsyncImage(
                        model = thumb(t.id), contentDescription = null, contentScale = ContentScale.Crop,
                        modifier = Modifier.align(Alignment.Center).size(side * 0.5f).clip(CircleShape)
                            .graphicsLayer { rotationZ = rot }
                    )
                }
            }

            val cur = when {
                vm.lyrics.lines.isEmpty() -> if (vm.lyricsLoading) "…" else "Senkron söz bulunamadı"
                else -> vm.lyrics.lines.getOrNull(vm.lyricIdx) ?: "♪"
            }
            val nxt = vm.lyrics.lines.getOrNull(vm.lyricIdx + 1) ?: ""
            Column(Modifier.fillMaxWidth().height(120.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Crossfade(targetState = cur, animationSpec = tween(350), label = "ly") { s ->
                    Text(
                        s, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                        maxLines = 3, style = TextStyle(shadow = Shadow(accent, Offset.Zero, 28f))
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(nxt, color = Color(0x88FFFFFF), fontSize = 15.sp, textAlign = TextAlign.Center, maxLines = 2)
            }

            Text(t?.title ?: "", fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(t?.artist ?: "", fontSize = 13.sp, color = Color(0x99FFFFFF), maxLines = 1)

            Slider(
                value = drag ?: vm.pos.toFloat(),
                onValueChange = { drag = it },
                onValueChangeFinished = {
                    drag?.let { vm.seekTo(it.toLong()) }
                    drag = null
                },
                valueRange = 0f..max(1f, vm.dur.toFloat()),
                colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = accent, inactiveTrackColor = Color(0x33FFFFFF))
            )
            Row(Modifier.fillMaxWidth()) {
                Text(fmt(vm.pos), fontSize = 12.sp, color = Color(0x99FFFFFF))
                Spacer(Modifier.weight(1f))
                Text(fmt(vm.dur), fontSize = 12.sp, color = Color(0x99FFFFFF))
            }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Ctl(0, 56.dp, accent, false) { vm.previous() }
                Ctl(if (vm.playing) 2 else 1, 76.dp, accent, true) { vm.toggle() }
                Ctl(3, 56.dp, accent, false) { vm.next() }
            }
        }
    }
}
