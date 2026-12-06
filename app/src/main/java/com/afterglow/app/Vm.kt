package com.afterglow.app

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class CardInfo(val key: String, val title: String, val sub: String, val photo: String?)

class Vm(app: Application) : AndroidViewModel(app) {
    private val ctx: Context = app.applicationContext
    private val store = Store(ctx)

    var theme by mutableStateOf(store.theme())
    val playlists = mutableStateListOf<Playlist>()
    val recents = mutableStateListOf<Track>()
    val results = mutableStateListOf<Track>()
    var searching by mutableStateOf(false)
    var message by mutableStateOf("")

    var screen by mutableStateOf("home")
    private var lastScreen = "home"
    var listKind by mutableStateOf("")

    var current by mutableStateOf<Track?>(null)
    var playing by mutableStateOf(false)
    var pos by mutableLongStateOf(0L)
    var dur by mutableLongStateOf(0L)
    var lyrics by mutableStateOf(LyricData(emptyList(), emptyList()))
    var lyricIdx by mutableIntStateOf(-1)
    var lyricsLoading by mutableStateOf(false)

    var newListDialog by mutableStateOf(false)
    var pendingAdd by mutableStateOf<Track?>(null)
    var photoTarget: String? = null

    val quote: String = listOf(
        "Bu da geçer, sen düşündüğünden güçlüsün.",
        "Bugün yeterince iyi yaptın.",
        "Derin bir nefes al, müzik seninle.",
        "Fırtınalar da diner, sabret.",
        "Kendine biraz nazik ol, hak ediyorsun.",
        "Her gün yeni bir başlangıç."
    ).random()

    private var controller: MediaController? = null
    private var queue: List<Track> = emptyList()

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            playing = isPlaying
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            controller?.let { sync(it) }
        }

        override fun onPlayerError(error: PlaybackException) {
            message = "Çalma hatası: " + (error.message ?: "").take(100)
        }
    }

    init {
        playlists.addAll(store.playlists())
        if (playlists.isEmpty()) playlists.add(Playlist("Favoriler", emptyList()))
        recents.addAll(store.recents())

        val token = SessionToken(ctx, ComponentName(ctx, PlaybackService::class.java))
        val future = MediaController.Builder(ctx, token).buildAsync()
        future.addListener({
            try {
                val c = future.get()
                controller = c
                c.addListener(listener)
                sync(c)
            } catch (e: Exception) {
                message = "Oynatıcı başlatılamadı"
            }
        }, ContextCompat.getMainExecutor(ctx))

        viewModelScope.launch {
            while (true) {
                delay(250)
                poll()
            }
        }
    }

    // ---------------- gezinme ----------------
    fun go(s: String) {
        if (s == "player" && screen != "player") lastScreen = screen
        screen = s
    }

    fun back() {
        screen = if (screen == "player") lastScreen else "home"
    }

    fun openList(key: String) {
        listKind = key
        go("list")
    }

    fun changeTheme(name: String) {
        theme = name
        store.saveTheme(name)
    }

    // ---------------- oynatma ----------------
    private fun sync(c: MediaController) {
        playing = c.isPlaying
        val item = c.currentMediaItem ?: return
        val id = item.mediaId
        if (id.isEmpty() || id == current?.id) return
        val t = queue.firstOrNull { it.id == id } ?: Track(
            id,
            item.mediaMetadata.title?.toString() ?: "?",
            item.mediaMetadata.artist?.toString() ?: "",
            0
        )
        current = t
        loadLyrics(t)
        record(t)
    }

    private fun poll() {
        val c = controller ?: return
        pos = c.currentPosition.coerceAtLeast(0L)
        dur = c.duration.coerceAtLeast(0L)
        playing = c.isPlaying
        if (lyrics.times.isNotEmpty()) {
            val s = pos / 1000.0
            val i = lyrics.times.indexOfLast { it <= s }
            if (i != lyricIdx) lyricIdx = i
        }
    }

    fun play(tracks: List<Track>, index: Int) {
        val c = controller
        if (c == null) {
            message = "Oynatıcı hazırlanıyor, birkaç saniye sonra tekrar dene"
            return
        }
        queue = tracks
        val items = tracks.map { t ->
            MediaItem.Builder()
                .setMediaId(t.id)
                .setUri("ytdl:" + t.id)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(t.title)
                        .setArtist(t.artist)
                        .setArtworkUri(Uri.parse(thumb(t.id)))
                        .build()
                )
                .build()
        }
        c.setMediaItems(items, index, 0L)
        c.prepare()
        c.play()
        go("player")
    }

    fun toggle() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else c.play()
    }

    fun next() {
        controller?.seekToNextMediaItem()
    }

    fun previous() {
        controller?.seekToPreviousMediaItem()
    }

    fun seekTo(ms: Long) {
        controller?.seekTo(ms)
    }

    private fun record(t: Track) {
        recents.removeAll { it.id == t.id }
        recents.add(0, t)
        while (recents.size > 50) recents.removeAt(recents.size - 1)
        store.saveRecents(recents.toList())
    }

    private fun loadLyrics(t: Track) {
        lyrics = LyricData(emptyList(), emptyList())
        lyricIdx = -1
        lyricsLoading = true
        viewModelScope.launch {
            val d = withContext(Dispatchers.IO) {
                try {
                    Lyrics.fetch(t)
                } catch (e: Exception) {
                    LyricData(emptyList(), emptyList())
                }
            }
            if (current?.id == t.id) {
                lyrics = d
                lyricsLoading = false
            }
        }
    }

    // ---------------- arama ----------------
    fun search(q: String) {
        if (q.isBlank()) return
        searching = true
        results.clear()
        listKind = "s:$q"
        go("list")
        viewModelScope.launch {
            try {
                val r = withContext(Dispatchers.IO) { Yt.search(ctx, q) }
                results.clear()
                results.addAll(r)
                if (r.isEmpty()) message = "Sonuç bulunamadı"
            } catch (e: Exception) {
                message = "Arama hatası: " + (e.message ?: "").take(120)
            }
            searching = false
        }
    }

    // ---------------- listeler ----------------
    fun cards(): List<CardInfo> {
        val out = ArrayList<CardInfo>()
        out.add(CardInfo("r:", "🕘 Son çalınanlar", "${recents.size} şarkı", recents.firstOrNull()?.let { thumb(it.id) }))
        for (p in playlists) {
            val photo = if (p.photo.isNotEmpty()) p.photo else p.tracks.firstOrNull()?.let { thumb(it.id) }
            out.add(CardInfo("p:" + p.name, p.name, "${p.tracks.size} şarkı", photo))
        }
        out.add(CardInfo("new", "＋ Yeni liste", "Boş liste oluştur", null))
        return out
    }

    fun listTitle(): String = when {
        listKind.startsWith("s:") -> "Arama: " + listKind.removePrefix("s:")
        listKind == "r:" -> "🕘 Son çalınanlar"
        else -> listKind.removePrefix("p:")
    }

    fun listTracks(): List<Track> = when {
        listKind.startsWith("s:") -> results.toList()
        listKind == "r:" -> recents.toList()
        else -> playlists.firstOrNull { it.name == listKind.removePrefix("p:") }?.tracks ?: emptyList()
    }

    private fun savePl() {
        store.savePlaylists(playlists.toList())
    }

    fun newList(name: String): Boolean {
        if (playlists.any { it.name == name }) {
            message = "Bu isimde bir liste var"
            return false
        }
        playlists.add(Playlist(name, emptyList()))
        savePl()
        return true
    }

    fun newAndAdd(name: String) {
        newList(name)
        pendingAdd?.let { addTo(name, it) }
        pendingAdd = null
    }

    fun addTo(name: String, t: Track) {
        val i = playlists.indexOfFirst { it.name == name }
        if (i < 0) return
        val p = playlists[i]
        if (p.tracks.any { it.id == t.id }) {
            message = "Zaten «$name» listesinde"
            return
        }
        playlists[i] = p.copy(tracks = p.tracks + t)
        savePl()
        message = "✔ Eklendi → $name"
    }

    fun removeFrom(name: String, idx: Int) {
        val i = playlists.indexOfFirst { it.name == name }
        if (i < 0) return
        val list = playlists[i].tracks.toMutableList()
        if (idx in list.indices) list.removeAt(idx)
        playlists[i] = playlists[i].copy(tracks = list)
        savePl()
    }

    fun deleteList(name: String) {
        playlists.removeAll { it.name == name }
        savePl()
        if (listKind == "p:$name") go("home")
    }

    fun setPhoto(name: String, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val f = File(ctx.filesDir, "pl_" + System.currentTimeMillis() + ".jpg")
                ctx.contentResolver.openInputStream(uri)?.use { inp -> f.outputStream().use { out -> inp.copyTo(out) } }
                withContext(Dispatchers.Main) {
                    val i = playlists.indexOfFirst { it.name == name }
                    if (i >= 0) {
                        playlists[i] = playlists[i].copy(photo = f.absolutePath)
                        savePl()
                        message = "🖼 Liste fotoğrafı eklendi"
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { message = "Fotoğraf eklenemedi" }
            }
        }
    }

    override fun onCleared() {
        controller?.release()
        super.onCleared()
    }
}
