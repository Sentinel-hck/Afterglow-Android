package com.afterglow.app

import android.content.Context
import com.chaquo.python.PyObject
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

data class Track(val id: String, val title: String, val artist: String, val dur: Int)
data class Playlist(val name: String, val tracks: List<Track>, val photo: String = "")
class LyricData(val times: List<Double>, val lines: List<String>)

fun thumb(id: String) = "https://i.ytimg.com/vi/$id/mqdefault.jpg"

/** yt-dlp'yi (Chaquopy ile Python) kullanarak arama ve akış adresi bulur. */
object Yt {
    class Stream(val url: String, val headers: Map<String, String>, val at: Long)

    private val cache = ConcurrentHashMap<String, Stream>()

    @Synchronized
    private fun mod(ctx: Context): PyObject {
        if (!Python.isStarted()) Python.start(AndroidPlatform(ctx.applicationContext))
        return Python.getInstance().getModule("ytwrap")
    }

    fun search(ctx: Context, q: String): List<Track> {
        val arr = JSONArray(mod(ctx).callAttr("search", q, 15).toString())
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Track(o.getString("id"), o.getString("title"), o.optString("artist"), o.optInt("dur"))
        }
    }

    fun stream(ctx: Context, id: String): Stream {
        val c = cache[id]
        if (c != null && System.currentTimeMillis() - c.at < 20 * 60_000L) return c
        val o = JSONObject(mod(ctx).callAttr("stream", id).toString())
        val h = HashMap<String, String>()
        val ho = o.optJSONObject("headers")
        if (ho != null) {
            for (k in ho.keys()) {
                if (!k.equals("Accept-Encoding", ignoreCase = true)) h[k] = ho.optString(k)
            }
        }
        val s = Stream(o.getString("url"), h, System.currentTimeMillis())
        cache[id] = s
        return s
    }
}

/** LRCLIB'den senkron şarkı sözü getirir. */
object Lyrics {
    private fun clean(s: String): String =
        s.replace(Regex("[\\(\\[].*?[\\)\\]]"), "")
            .replace(Regex("\\b(official|video|lyrics?|audio|hd|4k|mv)\\b", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s+"), " ")
            .trim(' ', '-')

    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

    private fun http(u: String): String? = try {
        val c = URL(u).openConnection() as HttpURLConnection
        c.setRequestProperty("User-Agent", "Afterglow/1.0")
        c.connectTimeout = 10000
        c.readTimeout = 10000
        c.inputStream.bufferedReader().use { it.readText() }
    } catch (e: Exception) {
        null
    }

    fun parse(text: String): LyricData {
        val rows = ArrayList<Pair<Double, String>>()
        val ts = Regex("\\[(\\d+):(\\d+(?:\\.\\d+)?)\\]")
        for (line in text.lines()) {
            val ms = ts.findAll(line).toList()
            if (ms.isEmpty()) continue
            val txt = line.replace(Regex("\\[.*?\\]"), "").trim().ifEmpty { "♪" }
            for (m in ms) {
                rows.add(Pair(m.groupValues[1].toInt() * 60 + m.groupValues[2].toDouble(), txt))
            }
        }
        rows.sortBy { it.first }
        return LyricData(rows.map { it.first }, rows.map { it.second })
    }

    fun fetch(t: Track): LyricData {
        val title = clean(t.title)
        val artist = clean(t.artist)
        val queries = listOf(
            "track_name=${enc(title)}&artist_name=${enc(artist)}",
            "q=${enc("$artist $title".trim())}"
        )
        for (q in queries) {
            val txt = http("https://lrclib.net/api/search?$q") ?: continue
            val arr = try { JSONArray(txt) } catch (e: Exception) { continue }
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                if (!o.isNull("syncedLyrics")) {
                    val s = o.getString("syncedLyrics")
                    if (s.isNotBlank()) return parse(s)
                }
            }
        }
        return LyricData(emptyList(), emptyList())
    }
}

/** Listeler, son çalınanlar ve tema ayarını telefonda saklar. */
class Store(ctx: Context) {
    private val sp = ctx.getSharedPreferences("afterglow", Context.MODE_PRIVATE)

    private fun enc(t: Track) = JSONObject().put("id", t.id).put("title", t.title).put("artist", t.artist).put("dur", t.dur)
    private fun dec(o: JSONObject) = Track(o.getString("id"), o.optString("title"), o.optString("artist"), o.optInt("dur"))
    private fun tracks(a: JSONArray): List<Track> = (0 until a.length()).map { dec(a.getJSONObject(it)) }

    fun theme(): String = sp.getString("theme", "Mor") ?: "Mor"
    fun saveTheme(t: String) {
        sp.edit().putString("theme", t).apply()
    }

    fun playlists(): List<Playlist> = try {
        val a = JSONArray(sp.getString("pl", "[]"))
        (0 until a.length()).map {
            val o = a.getJSONObject(it)
            Playlist(o.getString("name"), tracks(o.getJSONArray("tracks")), o.optString("photo"))
        }
    } catch (e: Exception) {
        emptyList()
    }

    fun savePlaylists(p: List<Playlist>) {
        val a = JSONArray()
        for (pl in p) {
            val j = JSONArray()
            for (t in pl.tracks) j.put(enc(t))
            a.put(JSONObject().put("name", pl.name).put("photo", pl.photo).put("tracks", j))
        }
        sp.edit().putString("pl", a.toString()).apply()
    }

    fun recents(): List<Track> = try {
        tracks(JSONArray(sp.getString("rec", "[]")))
    } catch (e: Exception) {
        emptyList()
    }

    fun saveRecents(r: List<Track>) {
        val j = JSONArray()
        for (t in r) j.put(enc(t))
        sp.edit().putString("rec", j.toString()).apply()
    }
}
