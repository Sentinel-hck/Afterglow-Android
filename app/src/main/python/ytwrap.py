import json
import yt_dlp


def search(q, n=15):
    opts = {"quiet": True, "no_warnings": True, "extract_flat": True, "skip_download": True}
    with yt_dlp.YoutubeDL(opts) as y:
        info = y.extract_info("ytsearch%d:%s" % (n, q), download=False)
    out = []
    for e in info.get("entries") or []:
        if not e or not e.get("id"):
            continue
        title = e.get("title") or "?"
        artist = (e.get("uploader") or e.get("channel") or "").replace(" - Topic", "")
        if " - " in title:
            a, t = title.split(" - ", 1)
            artist, title = a.strip(), t.strip()
        out.append({"id": e["id"], "title": title, "artist": artist, "dur": int(e.get("duration") or 0)})
    return json.dumps(out)


def stream(vid):
    tries = [
        {},
        {"extractor_args": {"youtube": {"player_client": ["android_vr"]}}},
        {"extractor_args": {"youtube": {"player_client": ["ios"]}}},
    ]
    err = None
    for extra in tries:
        try:
            o = {"quiet": True, "no_warnings": True, "noplaylist": True,
                 "format": "bestaudio[ext=m4a]/bestaudio/best", "socket_timeout": 15}
            o.update(extra)
            with yt_dlp.YoutubeDL(o) as y:
                info = y.extract_info("https://www.youtube.com/watch?v=" + vid, download=False)
            return json.dumps({"url": info["url"], "headers": info.get("http_headers") or {}})
        except Exception as e:
            err = e
    raise err
