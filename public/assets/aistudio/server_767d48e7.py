#!/usr/bin/env python3
"""
Clean Cut Optimized Helper Server

Features:
- YouTube search using yt-dlp
- Audio downloading and permanent local caching
- HTTP Range support for efficient audio streaming
- Browser caching
- LRCLIB lyrics search
- Duplicate download protection
- 20-minute audio limit

Setup:
    pip install -U yt-dlp

Run:
    python server.py
    python server.py 9000
"""

import json
import re
import sys
import threading
import urllib.error
import urllib.parse
import urllib.request
import webbrowser

from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

try:
    import yt_dlp
except ImportError:
    yt_dlp = None


# --------------------------------------------------
# CONFIGURATION
# --------------------------------------------------

ROOT = Path(__file__).resolve().parent

CACHE = ROOT / "cache"
CACHE.mkdir(exist_ok=True)

APP = ROOT / "clean-cut.html"

MAX_SECONDS = 20 * 60

CHUNK_SIZE = 64 * 1024

ID_RE = re.compile(r"^[A-Za-z0-9_-]{11}$")

ANSI = re.compile(r"\x1b\[[0-9;]*m")

MIME = {
    ".m4a": "audio/mp4",
    ".mp4": "audio/mp4",
    ".webm": "audio/webm",
    ".opus": "audio/ogg",
    ".ogg": "audio/ogg",
    ".mp3": "audio/mpeg",
}

LRCLIB_KEYS = {
    "q",
    "track_name",
    "artist_name",
    "album_name"
}

_locks = {}
_locks_guard = threading.Lock()


# --------------------------------------------------
# UTILITIES
# --------------------------------------------------

def clean_err(e):
    return (
        ANSI.sub("", str(e))
        .replace("ERROR: ", "")
        .strip()[:300]
        or "Unknown error"
    )


def need_ytdlp():
    if yt_dlp is None:
        raise RuntimeError(
            "yt-dlp is not installed. "
            "Run: pip install -U yt-dlp"
        )


# --------------------------------------------------
# YOUTUBE SEARCH
# --------------------------------------------------

def search(q):

    need_ytdlp()

    opts = {
        "quiet": True,
        "no_warnings": True,
        "extract_flat": True,
        "skip_download": True,
    }

    with yt_dlp.YoutubeDL(opts) as ydl:

        info = ydl.extract_info(
            "ytsearch8:" + q,
            download=False
        )

    out = []

    for e in (info or {}).get("entries") or []:

        vid = e.get("id")

        if not vid or not ID_RE.match(vid):
            continue

        out.append({
            "id": vid,
            "title": e.get("title") or "Untitled",
            "channel": e.get("channel") or e.get("uploader") or "",
            "duration": e.get("duration"),
            "thumb": (
                "https://i.ytimg.com/vi/"
                + vid
                + "/mqdefault.jpg"
            ),
        })

    return out


# --------------------------------------------------
# CACHE MANAGEMENT
# --------------------------------------------------

def find_cached(vid):

    for p in CACHE.glob(vid + ".*"):

        if p.suffix.lower() in MIME:
            return p

    return None


# --------------------------------------------------
# DOWNLOAD AUDIO
# --------------------------------------------------

def fetch(vid):

    need_ytdlp()

    with _locks_guard:

        lock = _locks.setdefault(
            vid,
            threading.Lock()
        )

    with lock:

        meta_path = CACHE / (vid + ".json")

        f = find_cached(vid)

        # Already downloaded
        if f and meta_path.exists():

            meta = json.loads(
                meta_path.read_text("utf-8")
            )

        else:

            opts = {
                "quiet": True,
                "no_warnings": True,
                "noplaylist": True,

                "format": "bestaudio[ext=m4a]/bestaudio/best",

                "outtmpl": str(
                    CACHE / "%(id)s.%(ext)s"
                ),

                "match_filter": (
                    yt_dlp.utils.match_filter_func(
                        "duration <= %d" % MAX_SECONDS
                    )
                ),
            }

            with yt_dlp.YoutubeDL(opts) as ydl:

                info = ydl.extract_info(
                    "https://www.youtube.com/watch?v=" + vid,
                    download=True
                )

            f = find_cached(vid)

            if not f:

                raise RuntimeError(
                    "Could not download this one "
                    "(it may be longer than 20 minutes)."
                )

            meta = {
                "title": info.get("title"),
                "channel": (
                    info.get("channel")
                    or info.get("uploader")
                ),
                "duration": info.get("duration"),
            }

            meta_path.write_text(
                json.dumps(meta),
                "utf-8"
            )

        meta["url"] = "/media/" + f.name

        return meta


# --------------------------------------------------
# LYRICS
# --------------------------------------------------

def lrclib(params):

    clean = {
        k: v
        for k, v in params.items()
        if k in LRCLIB_KEYS
    }

    req = urllib.request.Request(

        "https://lrclib.net/api/search?"
        + urllib.parse.urlencode(clean),

        headers={
            "User-Agent": "CleanCut/1.0"
        }
    )

    with urllib.request.urlopen(
        req,
        timeout=10
    ) as r:

        return r.read()


# --------------------------------------------------
# HTTP SERVER
# --------------------------------------------------

class Handler(BaseHTTPRequestHandler):

    server_version = "CleanCut/1.1"

    protocol_version = "HTTP/1.1"

    def log_message(self, fmt, *args):

        sys.stderr.write(
            "  " + (fmt % args) + "\n"
        )

    def _cors(self):

        self.send_header(
            "Access-Control-Allow-Origin",
            "*"
        )

    def _send(self, code, body, ctype):

        self.send_response(code)

        self._cors()

        self.send_header(
            "Content-Type",
            ctype
        )

        self.send_header(
            "Content-Length",
            str(len(body))
        )

        self.send_header(
            "Cache-Control",
            "no-store"
        )

        self.end_headers()

        self.wfile.write(body)

    def send_json(self, obj, code=200):

        self._send(
            code,
            json.dumps(obj).encode("utf-8"),
            "application/json; charset=utf-8"
        )

    def do_OPTIONS(self):

        self.send_response(204)

        self._cors()

        self.send_header(
            "Access-Control-Allow-Methods",
            "GET, OPTIONS"
        )

        self.send_header(
            "Access-Control-Allow-Headers",
            "*"
        )

        self.end_headers()

    # --------------------------------------------------
    # AUDIO STREAMING WITH HTTP RANGE
    # --------------------------------------------------

    def stream_media(self, path):

        size = path.stat().st_size

        content_type = MIME[path.suffix.lower()]

        range_header = self.headers.get("Range")

        start = 0
        end = size - 1

        if range_header:

            match = re.fullmatch(
                r"bytes=(\d*)-(\d*)",
                range_header.strip()
            )

            if not match:

                self.send_response(416)

                self.send_header(
                    "Content-Range",
                    f"bytes */{size}"
                )

                self.end_headers()

                return

            first, last = match.groups()

            if not first and not last:

                self.send_response(416)

                self.send_header(
                    "Content-Range",
                    f"bytes */{size}"
                )

                self.end_headers()

                return

            if first:

                start = int(first)

            elif last:

                start = max(
                    0,
                    size - int(last)
                )

            if last:

                end = min(
             