package app.muxway.android.e2e

import java.io.File
import java.net.HttpURLConnection
import java.net.ServerSocket
import java.net.URL
import java.nio.file.Files
import java.util.concurrent.TimeUnit

const val HOST = "alice-laptop"

/** Where the suite runs: the core binary and the run directory, both from scripts/e2e.sh. */
object Env {
    val bin: String? = System.getenv("MUXWAY_BIN")?.takeIf { File(it).canExecute() }
    val runDir: File = File(System.getenv("MUXWAY_RUN_DIR") ?: Files.createTempDirectory("muxway-android-run").toString())
    val secrets = java.util.Collections.synchronizedList(ArrayList<String>())

    fun logs(test: String): File = File(runDir, "logs/$test").also { it.mkdirs() }
}

fun freePort(): Int = ServerSocket(0, 1, java.net.InetAddress.getLoopbackAddress()).use { it.localPort }

fun waitFor(what: String, seconds: Int = 15, ok: () -> Boolean) {
    val end = System.currentTimeMillis() + seconds * 1000L
    while (System.currentTimeMillis() < end) {
        if (ok()) return
        Thread.sleep(100)
    }
    throw AssertionError("timed out waiting for $what")
}

/** Hub, agent and a throwaway tmux server for one test. */
class Core(private val logs: File) {
    private val bin = Env.bin!!
    val dir: File = Files.createTempDirectory("mxw-").toFile().also { it.setReadable(false, false); it.setReadable(true, true) }
    val port = freePort()
    val url = "http://127.0.0.1:$port"
    val tmux = "mxw-android-$port-${java.util.UUID.randomUUID().toString().take(6)}"
    private val procs = LinkedHashMap<String, Process>()
    val hubDir = File(dir, "hub")
    val agentDir = File(dir, "agent")

    fun cli(vararg args: String): String {
        val p = ProcessBuilder(bin, *args).redirectErrorStream(false).start()
        val out = p.inputStream.bufferedReader().readText()
        val err = p.errorStream.bufferedReader().readText()
        if (!p.waitFor(30, TimeUnit.SECONDS) || p.exitValue() != 0) {
            throw IllegalStateException("muxway ${args.take(3).joinToString(" ")}: ${err.trim()}")
        }
        return out.trim()
    }

    private fun spawn(name: String, vararg args: String) {
        val log = File(logs, "$name.log")
        procs[name] = ProcessBuilder(bin, *args).redirectOutput(ProcessBuilder.Redirect.appendTo(log))
            .redirectError(ProcessBuilder.Redirect.appendTo(log)).start()
    }

    fun stop(name: String) {
        val p = procs.remove(name) ?: return
        p.destroy()
        if (!p.waitFor(5, TimeUnit.SECONDS)) p.destroyForcibly()
    }

    fun tmux(vararg args: String): String {
        val p = ProcessBuilder("tmux", "-L", tmux, *args).redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText()
        p.waitFor(10, TimeUnit.SECONDS)
        return out.trim()
    }

    fun start(expose: String? = "--write", allowSessions: Boolean = false, sttUrl: String? = null, allowClose: Boolean = false, inbox: Boolean = false, preview: File? = null): Core {
        val shell = "env -i PATH=/usr/bin:/bin TERM=xterm LANG=C.UTF-8 PS1='$ ' bash --norc --noprofile"
        // In a directory of the run's own: the listing names a writer's directory wherever it
        // lies (the core's #481), so no pane may start in the checkout.
        val scratch = File(dir, "scratch").also { it.mkdirs() }
        tmux("-f", "/dev/null", "new-session", "-d", "-s", "work", "-n", "shell", "-x", "80", "-y", "24", "-c", scratch.path, shell)
        // Panes and sessions made later get the same clean shell.
        tmux("set-option", "-g", "default-command", shell)
        tmux("select-pane", "-t", "work:0.0", "-T", "test-pane")
        val hub = arrayListOf("hub", "serve", "--dir", hubDir.path, "--listen", "127.0.0.1:$port", "--public-url", url)
        if (sttUrl != null) { hub.add("--stt-url"); hub.add(sttUrl) }
        spawn("hub", *hub.toTypedArray())
        waitFor("hub") { File(hubDir, "admin.sock").exists() }
        val code = cli("hub", "pair-code", "--dir", hubDir.path, "--host", HOST)
        cli("agent", "pair", "--dir", agentDir.path, code)
        startAgent(allowSessions, allowClose, inbox, preview)
        val args = arrayListOf("expose", "--tmux-name", tmux, "-t", "work:0.0")
        if (expose != null) args.add(expose)
        cli(*args.toTypedArray())
        return this
    }

    fun startAgent(allowSessions: Boolean = false, allowClose: Boolean = false, inbox: Boolean = false, preview: File? = null) {
        val args = arrayListOf("agent", "run", "--dir", agentDir.path, "--tmux-name", tmux)
        if (allowSessions) args.add("--allow-sessions")
        if (allowClose) args.add("--allow-close")
        if (inbox) { args.add("--inbox"); args.add("default") }
        if (preview != null) { args.add("--preview"); args.add(preview.path) }
        spawn("agent", *args.toTypedArray())
        waitFor("agent online") { cli("hub", "agents", "--dir", hubDir.path).contains("$HOST\tonline") }
    }

    /** The command-line client as a pane's process runs it: the hub and the token in the environment, the pane's id as tmux sets it. */
    fun client(tok: String, pane: String, vararg args: String): String {
        val pb = ProcessBuilder(bin, "client", *args)
        pb.environment().apply { put("MUXWAY_HUB", url); put("MUXWAY_TOKEN", tok); put("TMUX_PANE", pane); put("MUXWAY_DIR", "") }
        val p = pb.start()
        val out = p.inputStream.bufferedReader().readText()
        val err = p.errorStream.bufferedReader().readText()
        if (!p.waitFor(30, TimeUnit.SECONDS) || p.exitValue() != 0) throw IllegalStateException("muxway client ${args.take(2).joinToString(" ")}: ${err.trim()}")
        return out.trim()
    }

    /** `muxway mail` as the process in [pane] reads it, over the agent's socket; what it printed. */
    fun readMail(pane: String, vararg args: String): String = cli("mail", *args, "--dir", agentDir.path, "--pane", pane)

    fun token(read: String = "$HOST/*", write: String? = "$HOST/*"): String {
        val args = arrayListOf("hub", "token", "create", "--dir", hubDir.path, "--name", "phone", "--read", read)
        if (write != null) { args.add("--write"); args.add(write) }
        return cli(*args.toTypedArray()).also { Env.secrets.add(it) }
    }

    fun revokeAll() {
        for (line in cli("hub", "token", "list", "--dir", hubDir.path).lines().drop(1)) {
            if (line.isNotBlank()) cli("hub", "token", "revoke", "--dir", hubDir.path, line.split(Regex("\\s+"))[0])
        }
    }

    /** The shell of a pane into [dir], waited for. */
    fun cdTo(target: String, dir: File) {
        tmux("send-keys", "-t", target, "cd ${dir.path}", "Enter")
        waitFor("the shell in ${dir.name}") { tmux("display-message", "-p", "-t", target, "#{pane_current_path}").trim() == dir.path }
    }

    /** Where the agent writes files when it runs with `--inbox default`. */
    val inbox: File get() = File(agentDir, "inbox")

    fun paneId(): String = tmux("display-message", "-p", "-t", "work:0.0", "#{pane_id}")

    fun pane(): String = tmux("capture-pane", "-p", "-t", "work:0.0")

    fun command(): String = tmux("display-message", "-p", "-t", "work:0.0", "#{pane_current_command}")

    fun width(): Int = tmux("display-message", "-p", "-t", "work:0.0", "#{pane_width}").trim().toIntOrNull() ?: -1

    fun zoomed(): Boolean = tmux("display-message", "-p", "-t", "work:0.0", "#{window_zoomed_flag}").trim() == "1"

    /** tmux's layout string for the first window, and a pane's size as `WxH`. */
    fun layout(): String = tmux("display-message", "-p", "-t", "work:0", "#{window_layout}").trim()

    fun size(target: String): String = tmux("display-message", "-p", "-t", target, "#{pane_width}x#{pane_height}").trim()

    /** Whether the first window is sized by hand (a fit holds it) rather than by its clients. */
    fun manual(): Boolean = tmux("show-options", "-wv", "-t", "work:0", "window-size").trim() == "manual"

    fun notify(kind: String, text: String, pane: String = paneId()) = cli("notify", "--dir", agentDir.path, "--pane", pane, "--kind", kind, "--text", text)

    /** `muxway ask` in a pane, waiting for a client's answer; [Ask.wait] gives its exit code and what it printed. */
    fun ask(pane: String, text: String, vararg choices: String, timeout: String = "60s"): Ask {
        val args = arrayListOf(bin, "ask", "--dir", agentDir.path, "--pane", pane, "--text", text, "--timeout", timeout)
        for (c in choices) { args.add("--choice"); args.add(c) }
        val p = ProcessBuilder(args).redirectError(ProcessBuilder.Redirect.appendTo(File(logs, "ask.log"))).start()
        return Ask(p)
    }

    fun close() {
        for (name in procs.keys.toList()) stop(name)
        tmux("kill-server")
        for (key in listOf("hub/hub.key", "agent/agent.key")) {
            val f = File(dir, key)
            if (f.exists()) Env.secrets.add(f.readText().trim())
        }
        dir.deleteRecursively()
    }
}

class Ask(private val process: Process) {
    val alive get() = process.isAlive

    /** The exit code and stdout once the ask ended; -1 when it is still waiting after [seconds]. */
    fun wait(seconds: Long = 15): Pair<Int, String> {
        if (!process.waitFor(seconds, TimeUnit.SECONDS)) return -1 to ""
        return process.exitValue() to process.inputStream.bufferedReader().readText().trim()
    }

    fun kill() = process.destroyForcibly()
}

/** Git in [dir] as a made-up person, with no configuration of the machine's. */
fun git(dir: File, vararg args: String) {
    val pb = ProcessBuilder("git", "-C", dir.path, *args).redirectErrorStream(true)
    pb.environment().putAll(mapOf(
        "GIT_AUTHOR_NAME" to "alice", "GIT_AUTHOR_EMAIL" to "alice@example.com", "GIT_COMMITTER_NAME" to "alice", "GIT_COMMITTER_EMAIL" to "alice@example.com",
        "GIT_CONFIG_GLOBAL" to "/dev/null", "GIT_CONFIG_NOSYSTEM" to "1",
    ))
    val p = pb.start()
    val out = p.inputStream.bufferedReader().readText()
    if (!p.waitFor(30, TimeUnit.SECONDS) || p.exitValue() != 0) throw IllegalStateException("git ${args.joinToString(" ")}: $out")
}

/** A repository with a trail of changes, as the core's own test makes it: one of each kind, odd names included. */
fun gitRepo(dir: File) {
    fun write(p: String, s: String) { File(dir, p).also { it.parentFile?.mkdirs() }.writeText(s) }
    fun git(vararg args: String) = git(dir, *args)
    write("src/a.go", "package a\n")
    write("src/gone.go", "package gone\n")
    write("src/old.go", "package old\n")
    write("src/same.go", "package same\n")
    git("init", "-q", "-b", "main")
    git("add", ".")
    git("commit", "-q", "-m", "first")
    write("src/a.go", "package a\n\nfunc A() {}\n")
    File(dir, "src/gone.go").delete()
    write("src/new.go", "package new\n")
    write("notes.txt", "loose\n")
    write("with space.txt", "space\n")
    File(dir, "src/old.go").renameTo(File(dir, "src/moved.go"))
    git("add", "src/new.go", "src/old.go", "src/moved.go")
}

class Seen(val method: String, val path: String, val headers: Map<String, String>)

/**
 * A recording proxy in front of the hub, like a reverse proxy a user might run.
 * Modes make it misbehave on purpose for the security tests.
 */
class Relay(private val hub: String, logs: File) {
    var mode = "normal"
    val seen = java.util.Collections.synchronizedList(ArrayList<Seen>())
    private val log = File(logs, "relay.log")
    private val server = TinyServer { handle(it) }
    val url = server.url

    private fun handle(r: Request): Response {
        seen.add(Seen(r.method, r.uri, r.headers))
        log.appendText("${r.method} ${r.uri} headers=${r.headers.keys.sorted()} body=${r.body.size}\n")
        val reading = r.method == "GET" && r.path.startsWith("/v1/panes/")
        val json = mapOf("Content-Type" to "application/json")
        when {
            mode == "big" && reading -> return Response(200, ("{\"pane\":{},\"content\":\"" + "x".repeat(10 shl 20) + "\"}").toByteArray(), json)
            mode == "garbage" && reading -> return Response(200, byteArrayOf(0x6f, 0x6b, 0x20, 0xff.toByte(), 0xfe.toByte(), 0x1b, 0x5b, 0x33, 0x31, 0x6d, 0x07, 0x00, 0x0a), json)
            mode == "html" && reading -> return Response(200, "<html>gateway</html>".toByteArray(), mapOf("Content-Type" to "text/html"))
            mode == "control" && reading -> return Response(200, "{\"pane\":{\"address\":\"$HOST/work/0.0\",\"mode\":\"write\"},\"content\":\"ok \\u001b[31mred\\u0007 \\u0000nul\\r\\nend\\n\"}".toByteArray(), json)
        }
        val c = URL(hub + r.uri).openConnection() as HttpURLConnection
        c.requestMethod = r.method
        c.instanceFollowRedirects = false
        for ((k, v) in r.headers) if (k !in setOf("host", "connection", "content-length")) c.setRequestProperty(k, v)
        if (r.body.isNotEmpty()) { c.doOutput = true; c.outputStream.use { it.write(r.body) } }
        val status = c.responseCode
        val data = (if (status >= 400) c.errorStream else c.inputStream)?.readBytes() ?: ByteArray(0)
        val headers = HashMap<String, String>()
        c.getHeaderField("ETag")?.let { headers["ETag"] = it }
        c.getHeaderField("Content-Type")?.let { headers["Content-Type"] = it }
        c.getHeaderField("Muxway-File")?.let { headers["Muxway-File"] = it }
        c.disconnect()
        return Response(status, data, headers)
    }

    fun close() = server.close()
}
