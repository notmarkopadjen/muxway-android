package app.muxway.android.protocol

import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * The hub's client calls, protocol v1, JSON. Blocking; callers pick the thread.
 * The token travels in Authorization only and never in a URL, a log or an error.
 */
class Api(private val baseUrl: String, private val token: String, private val userAgent: String) {
    companion object {
        const val MAX_BODY = 2 * 1024 * 1024
        const val MAX_ETAG = 256
        private const val CONNECT_TIMEOUT = 10_000
        private const val READ_TIMEOUT = 40_000
        /** The hub gives the transcriber ninety seconds. */
        private const val TRANSCRIBE_TIMEOUT = 95_000
        /** The hub holds an upload while the agent writes the file. */
        private const val FILE_TIMEOUT = 60_000
        /** The largest file the inbox or a preview root serves. */
        private const val MAX_FILE = 8 * 1024 * 1024
        private const val MAX_PATH = 1024
        /** The rows a read may ask for, as the hub bounds them. */
        const val MAX_LINES = 2000
        /** What a client may name a session it starts. */
        val SESSION_NAME = Regex("^[a-z0-9_-]{1,32}$")

        /** A layout string as tmux writes it: the checksum, then cells of digits, `x,{}[]` and ids. */
        val LAYOUT = Regex("^[0-9a-f]{4},[0-9x,{}\\[\\]]+$")
        private val SESSION_ID = Regex("^[A-Za-z0-9_-]{1,16}$")
    }

    fun hosts(): List<Host> = Json.hosts(get("hosts").body)

    fun panes(): List<Pane> = Json.panes(get("panes").body)

    /** Null when the pane has not changed since [etag]. Colour sequences are kept for [Ansi]. */
    fun read(address: String, lines: Int, etag: String?): PaneRead? {
        val r = get("panes/${encode(address)}?lines=$lines&ansi=1", etag)
        if (r.status == 304) return null
        return Json.read(r.body, r.etag)
    }

    /**
     * Types [text]. With [lines] the pane's screen comes back on the answer (`?read=1`, the view's
     * lines, colours kept), the frame a read would give; null when the hub answered no screen
     * (`204`: a hub older than 2026-11-09), and the caller reads as before. [brief] says the
     * answer will be read on a small screen; only for a host that lists `brief`, since a hub
     * that does not know the field refuses the text.
     */
    fun type(address: String, text: String, lines: Int = 0, client: String? = null, brief: Boolean = false): PaneRead? {
        val clean = Input.typed(text)
        require(clean.isNotEmpty() && Input.utf8Length(clean) <= Input.MAX_TEXT_BYTES) { "text length" }
        if (client != null) require(client == Label.of(client)) { "client" }
        return input(address, Json.text(clean, client, brief), lines)
    }

    /** Sends the named key; with [lines] the screen comes back as [type] says. */
    fun key(address: String, name: String, lines: Int = 0, client: String? = null): PaneRead? {
        require(Input.isKey(name)) { "unknown key" }
        if (client != null) require(client == Label.of(client)) { "client" }
        return input(address, Json.key(name, client), lines)
    }

    private fun input(address: String, json: String, lines: Int): PaneRead? {
        if (lines <= 0) {
            post("panes/${encode(address)}/input", json)
            return null
        }
        require(lines in 1..MAX_LINES) { "lines" }
        val r = post("panes/${encode(address)}/input?read=1&lines=$lines&ansi=1", json)
        return if (r.status == 200 && r.body.isNotEmpty()) Json.read(r.body, r.etag) else null
    }

    /** One of the fixed answers of the question the pane asked; a write, the choice as the listing carried it. */
    fun answer(address: String, choice: String) {
        require(Input.isChoice(choice)) { "choice" }
        post("panes/${encode(address)}/answer", Json.choice(choice))
    }

    /** Parks the pane for later, or wakes it: the owner's mark on the host, a write like an answer. */
    fun later(address: String, on: Boolean) {
        post("panes/${encode(address)}/later", Json.later(on))
    }

    /** Every pane the token may read that waits for someone, oldest first, the parked ones after. */
    fun inbox(): List<Pane> = Json.inbox(get("inbox").body)

    /** The mail a pane's process holds, read and unread, oldest first; a reader's call. */
    fun mailbox(address: String): List<Letter> = Json.mailbox(get("panes/${encode(address)}/mail").body)

    /** What panes said to panes, mail and typed, the last hundred entries, oldest first. */
    fun talk(): List<TalkEntry> = Json.talk(get("talk?limit=${MailRows.MAX_ENTRIES}").body)

    /**
     * A message for the pane's process, held by its host and never typed. The owner is no pane,
     * so it carries no origin and the process reads it as from you. The mail's id.
     */
    fun mail(address: String, text: String): Long {
        val clean = Input.typed(text)
        require(clean.isNotEmpty() && clean.length <= MailRows.MAX_TEXT) { "text length" }
        return Json.mailed(post("panes/${encode(address)}/mail", Json.text(clean)).body)
    }

    /**
     * Shares the pane read-only: a link and a password for one person, for [ttl] seconds; a
     * writer's call on a writable pane. The share, with its password this once.
     */
    fun share(address: String, ttl: Int, password: String): Share {
        require(ttl in Shares.MIN_TTL..Shares.MAX_TTL) { "ttl" }
        require(Shares.validPassword(password)) { "password" }
        return Json.share(post("panes/${encode(address)}/shares", Json.shareBody(ttl, password)).body)
    }

    /** The token's live shares, soonest to end first; 404 on a hub older than shares. */
    fun shares(): List<Share> = Json.shares(get("shares").body)

    /** Ends a share, and every observer's session with it. */
    fun revokeShare(id: String) {
        require(Shares.ID.matches(id)) { "share id" }
        call("DELETE", "shares/$id", null, null, null)
    }

    /**
     * A mouse button at a cell (1-based) of the pane, the wheel turned [count] notches; a hub
     * without mouse input answers bad_json, one from before the count bad_input to a count.
     */
    fun mouse(address: String, button: String, x: Int, y: Int, count: Int = 1, client: String? = null) {
        require(Input.isMouse(button, x, y, count)) { "mouse" }
        if (client != null) require(client == Label.of(client)) { "client" }
        post("panes/${encode(address)}/input", Json.mouse(button, x, y, count, client))
    }

    /**
     * Sizes the pane on the host, as a terminal would; answers the pane as listed afterwards.
     * With [window] the whole window takes the size, and with [zoom] the pane is shown alone in
     * it, as tmux's own zoom does, so no neighbour is squeezed. A [layout], with the window
     * scope only, lays the window's panes out as the tiles are: a tmux layout string naming
     * exactly the window's panes; the answer then lists them all. On a host that lists `move`
     * a layout of another shape than the window moves its panes only with [move], and without
     * it is dropped ([Resized.layoutDropped]); [move] is for such a host alone, since a hub
     * that does not know the field refuses the request.
     */
    fun resize(address: String, cols: Int, rows: Int, window: Boolean = false, zoom: Boolean = false, layout: String? = null, client: String? = null, move: Boolean = false): Resized {
        require(cols in 20..500 && rows in 5..300) { "size" }
        if (layout != null) {
            require(window && layout.length <= WindowLayout.MAX_BYTES && LAYOUT.matches(layout)) { "layout" }
        }
        require(!move || layout != null) { "move" }
        if (client != null) require(client == Label.of(client)) { "client" }
        return Json.resized(post("panes/${encode(address)}/resize", Json.size(cols, rows, window, zoom, layout, client, move)).body)
    }

    /** Lays the pane's window out as [layout] at the size it has, with fit off; the window's panes when they moved. */
    fun arrange(address: String, layout: String): Resized {
        require(layout.length <= WindowLayout.MAX_BYTES && LAYOUT.matches(layout)) { "layout" }
        return Json.resized(post("panes/${encode(address)}/resize", Json.arrange(layout)).body)
    }

    /** One more pane in a window, beside ("h") or below ("v") a pane there you may type into; the new pane. */
    fun split(host: String, session: String, window: Int, direction: String, dir: String? = null, home: Boolean = false, start: String? = null): Pane {
        require(direction == "h" || direction == "v") { "direction" }
        require(dir == null || Where.validDir(dir)) { "dir" }
        require(!(home && dir != null)) { "dir and home" }
        require(start == null || start in Starters.WORDS) { "start" }
        return Json.resized(post("windows/${encode("$host/$session")}/$window/panes", Json.split(direction, dir, home, start)).body).pane
    }

    /** A session on a host whose agent allows it, named [name]; its first pane. */
    fun newSession(host: String, name: String): Pane {
        require(SESSION_NAME.matches(name)) { "session name" }
        return Json.resized(post("hosts/${encode(host)}/sessions", Json.name(name)).body).pane
    }

    /** Names the pane, for a writer on a host that renames; empty takes the name away. The pane as listed after. */
    fun rename(address: String, alias: String): Pane {
        require(Lens.ALIAS.matches(alias)) { "alias" }
        return Json.resized(post("panes/${encode(address)}/alias", Json.alias(alias)).body).pane
    }

    /** Closes the pane on its host, ending what runs in it; where the agent allows it. */
    fun closePane(address: String) {
        post("panes/${encode(address)}/close", "{}")
    }

    /** Gives the pane and its window back to tmux's own sizing. */
    fun release(address: String) {
        post("panes/${encode(address)}/resize", Json.fitAuto())
    }

    /** Whether the hub has a transcriber: 204 says yes, 404 no. */
    fun hasTranscriber(): Boolean = try {
        get("transcribe").status == 204
    } catch (e: ApiException) {
        if (e.code == "not_found") false else throw e
    }

    /** A spoken clip, as [Clip.wav] makes it, to the hub's transcriber; the text it heard. */
    fun transcribe(wav: ByteArray): String {
        require(wav.size in 45..(4 shl 20)) { "clip size" }
        return Json.transcript(call("POST", "transcribe", wav, "audio/wav", null, TRANSCRIBE_TIMEOUT).body)
    }

    /** Whether the pane takes files: 204 says yes; a refusal (no inbox, read only, no such pane) no. */
    fun takesFiles(address: String): Boolean = try {
        get("panes/${encode(address)}/files").status == 204
    } catch (e: ApiException) {
        if (e.status > 0) false else throw e
    }

    /** A file for the pane's program, into its host's inbox; where it went. Of the phone's name only [ext] is sent. */
    fun sendFile(address: String, data: ByteArray, type: String, ext: String? = null): Sent {
        val part = Files.multipart(data, type, ext)
        return Json.sent(call("POST", "panes/${encode(address)}/files", part.body, part.contentType, null, FILE_TIMEOUT).body)
    }

    /** One file of the host's inbox back, by the name the agent gave it. */
    fun readFile(address: String, name: String): Fetched = fetch("panes/${encode(address)}/files/${encode(name)}")

    /** A file a pane printed the path of, from under the host's preview roots; a writer's call. */
    fun previewFile(address: String, path: String): Fetched = fetch("panes/${encode(address)}/preview?path=${query(path)}")

    /** The pane's own directory, listed by the host for a writer; null when unchanged since [etag]. */
    fun dir(address: String, etag: String?): Pair<Listing, String>? {
        val r = get("panes/${encode(address)}/dir", etag)
        if (r.status == 304) return null
        return Json.listing(r.body) to r.etag
    }

    /** Git's view of the repository the pane works in, on a host with preview roots; a writer's call. */
    fun git(address: String): ChangeSet = Json.changes(get("panes/${encode(address)}/git").body)

    /** One change's diff against the last commit, for a path the status listed. */
    fun gitDiff(address: String, path: String): Diff {
        require(Changes.askable(path)) { "path" }
        return Json.diff(get("panes/${encode(address)}/git/diff?path=${query(path)}").body)
    }

    private fun fetch(path: String): Fetched {
        val c = try {
            URL("$baseUrl/v1/$path").openConnection() as HttpURLConnection
        } catch (e: Exception) {
            throw ApiException(0, "offline")
        }
        try {
            c.connectTimeout = CONNECT_TIMEOUT
            c.readTimeout = FILE_TIMEOUT
            c.instanceFollowRedirects = false
            c.setRequestProperty("Authorization", "Bearer $token")
            c.setRequestProperty("User-Agent", userAgent)
            val status = c.responseCode
            if (status != 200) throw ApiException(status, Json.error(c.errorStream?.let { readCapped(it) } ?: ""))
            val type = (c.contentType ?: "application/octet-stream").substringBefore(';').trim().lowercase()
            val out = java.io.ByteArrayOutputStream()
            c.inputStream.use { s ->
                val buf = ByteArray(64 * 1024)
                while (out.size() <= MAX_FILE) {
                    val n = s.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                }
            }
            if (out.size() > MAX_FILE) throw ApiException(0, "bad_answer")
            return Fetched(type, out.toByteArray(), foundOf(c.getHeaderField("Muxway-File")))
        } catch (e: IOException) {
            throw ApiException(0, "offline")
        } finally {
            c.disconnect()
        }
    }

    /** A query value, percent-encoded but for the unreserved characters. */
    private fun query(s: String): String {
        val out = StringBuilder()
        for (b in s.toByteArray(Charsets.UTF_8)) {
            val ch = b.toInt() and 0xff
            val k = ch.toChar()
            if (k.isLetterOrDigit() && ch < 0x80 || k in "-._~") out.append(k)
            else out.append('%').append("0123456789ABCDEF"[ch shr 4]).append("0123456789ABCDEF"[ch and 15])
        }
        return out.toString()
    }

    /** Whether this token carries the admin grant. */
    fun isAdmin(): Boolean = Json.admin(get("me").body)

    /** The hub's latest log lines; admin only. */
    fun adminLog(limit: Int = 200): List<LogLine> {
        require(limit in 1..500) { "limit" }
        return Json.log(get("admin/log?limit=$limit").body)
    }

    /** Who is connected; admin only. */
    fun adminClients(): List<AdminClient> = Json.clients(get("admin/overview").body)

    /** Ends one browser session; admin only. */
    fun endSession(id: String) {
        require(SESSION_ID.matches(id)) { "session id" }
        call("DELETE", "admin/sessions/$id", null, null, null)
    }

    /** The desk, the view the owner's clients share; null when unchanged since [etag]. A hub older than desks answers `404`. */
    fun desk(etag: String?): Pair<Desk, String>? {
        val r = get("desk", etag)
        if (r.status == 304) return null
        return Json.desk(r.body) to r.etag
    }

    /** Replaces the desk with [d]; the desk as the hub stored it, with its `rev`. A writer's call. */
    fun putDesk(d: Desk): Desk {
        require(d.panes.size <= Desks.MAX_PANES && d.order.size <= Desks.MAX_ORDER) { "desk" }
        val body = Json.deskBody(d)
        require(body.length <= 8 * 1024) { "desk size" }
        return Json.desk(call("PUT", "desk", body.toByteArray(Charsets.UTF_8), "application/json", null).body)
    }

    /**
     * The colours the owner pinned on directories, and the answer's tag; null when unchanged
     * since [etag]. A writer's call: a reader is answered `403 read_only`, and a hub older than
     * the map `404`, where the formula alone colours.
     */
    fun colours(etag: String?): Pair<ColourMap, String>? {
        val r = get("colours", etag)
        if (r.status == 304) return null
        return Json.colours(r.body) to r.etag
    }

    /**
     * Replaces the colour map with [m], read at its `rev`; the map as the hub stored it. `409
     * stale` says the map moved since: read it again and write once more.
     */
    fun putColours(m: ColourMap): ColourMap {
        require(m.colours.size <= Colours.MAX_ENTRIES) { "colours" }
        require(m.colours.all { (k, v) -> Colours.validPath(k) && (v == Colours.NONE || v in Colours.NAMES) }) { "colour" }
        val body = Json.coloursBody(m)
        require(body.length <= 64 * 1024) { "colours size" }
        return Json.colours(call("PUT", "colours", body.toByteArray(Charsets.UTF_8), "application/json", null).body)
    }

    fun events(after: Long?, wait: Int, limit: Int = 50): Events {
        val q = StringBuilder("events?wait=$wait&limit=$limit")
        if (after != null) q.append("&after=$after")
        return Json.events(get(q.toString()).body)
    }

    private class Response(val status: Int, val body: String, val etag: String)

    /** A file's bytes as the hub serves them, with the type its name says; [found] is the file's path on the host when it came from elsewhere in the pane's repository, else empty. */
    class Fetched(val type: String, val bytes: ByteArray, val found: String = "")

    private fun get(path: String, etag: String? = null) = call("GET", path, null, null, etag)

    private fun post(path: String, json: String) = call("POST", path, json.toByteArray(Charsets.UTF_8), "application/json", null)

    private fun call(method: String, path: String, body: ByteArray?, contentType: String?, etag: String?, readTimeout: Int = READ_TIMEOUT): Response {
        val c = try {
            URL("$baseUrl/v1/$path").openConnection() as HttpURLConnection
        } catch (e: Exception) {
            throw ApiException(0, "offline")
        }
        try {
            c.connectTimeout = CONNECT_TIMEOUT
            c.readTimeout = readTimeout
            c.requestMethod = method
            c.instanceFollowRedirects = false
            c.setRequestProperty("Authorization", "Bearer $token")
            c.setRequestProperty("Accept", "application/json")
            c.setRequestProperty("User-Agent", userAgent)
            if (!etag.isNullOrEmpty()) c.setRequestProperty("If-None-Match", etag)
            if (body != null) {
                c.doOutput = true
                c.setRequestProperty("Content-Type", contentType)
                c.setFixedLengthStreamingMode(body.size)
                c.outputStream.use { it.write(body) }
            }
            val status = c.responseCode
            val stream = if (status >= 400) c.errorStream else c.inputStream
            val body = if (status == 204 || status == 304 || stream == null) "" else readCapped(stream)
            if (status == 200 || status == 201 || status == 204 || status == 304) {
                return Response(status, body, etagOf(c.getHeaderField("ETag")))
            }
            throw ApiException(status, Json.error(body))
        } catch (e: IOException) {
            throw ApiException(0, "offline")
        } catch (e: IllegalArgumentException) {
            throw ApiException(0, "bad_answer")
        } finally {
            c.disconnect()
        }
    }

    /** The path a preview was found at is shown as text, so it is cleaned and bounded as a path the hub names is. */
    private fun foundOf(raw: String?): String {
        val p = Input.printable(raw ?: return "")
        return if (p.length > MAX_PATH) "" else p
    }

    /** An ETag goes back to the hub as a header, so only printable ASCII of a sane length is kept. */
    private fun etagOf(raw: String?): String {
        val t = raw ?: return ""
        if (t.length > MAX_ETAG || t.any { it < ' ' || it > '~' }) return ""
        return t
    }

    /** Reads at most MAX_BODY bytes; whatever follows is dropped unread. */
    private fun readCapped(stream: InputStream): String = stream.use { s ->
        val buf = ByteArray(16 * 1024)
        val out = java.io.ByteArrayOutputStream()
        while (out.size() < MAX_BODY) {
            val n = s.read(buf, 0, minOf(buf.size, MAX_BODY - out.size()))
            if (n < 0) break
            out.write(buf, 0, n)
        }
        out.toString("UTF-8")
    }

    /** Percent-encodes every path segment of an address, keeping / and @. */
    private fun encode(address: String): String = address.split('/').joinToString("/") { seg ->
        val out = StringBuilder()
        for (b in seg.toByteArray(Charsets.UTF_8)) {
            val ch = b.toInt() and 0xff
            val k = ch.toChar()
            if (k.isLetterOrDigit() && ch < 0x80 || k in "-._~@") out.append(k)
            else out.append('%').append("0123456789ABCDEF"[ch shr 4]).append("0123456789ABCDEF"[ch and 15])
        }
        out.toString()
    }
}
