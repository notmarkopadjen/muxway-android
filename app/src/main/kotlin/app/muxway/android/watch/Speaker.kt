package app.muxway.android.watch

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import app.muxway.android.protocol.Speech
import java.util.Locale

/**
 * The ear's voice: says the lines [Speech] composed, one at a time, through the phone's own
 * speech engine with a voice that needs no network. It asks other audio to duck while a line
 * is said, falls silent when the headset is pulled, and logs nothing.
 */
class Speaker(context: Context) : TextToSpeech.OnInitListener {
    private val context = context.applicationContext
    private val audio = context.getSystemService(AudioManager::class.java)
    private val queue = Speech.Queue()
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK).setAudioAttributes(attributes).build()
    private var tts: TextToSpeech? = TextToSpeech(this.context, this)

    /** Until the engine answered, a voice is assumed and the lines wait. */
    @Volatile private var ready = false
    @Volatile private var voice = true
    private var busy = false
    private var out: Speech.Out? = null

    /** The output left the ear: nothing more goes to whatever plays now. */
    private val noisy = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) = hush()
    }

    init {
        this.context.registerReceiver(noisy, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY))
    }

    override fun onInit(status: Int) {
        val engine = tts
        val picked = if (status == TextToSpeech.SUCCESS && engine != null) pick(engine) else null
        if (engine != null && picked != null) {
            engine.voice = picked
            engine.setAudioAttributes(attributes)
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onDone(id: String?) = ended()

                @Deprecated("the platform still calls it")
                override fun onError(id: String?) = ended()
                override fun onError(id: String?, code: Int) = ended()
                override fun onStop(id: String?, interrupted: Boolean) = ended()
            })
        }
        voice = picked != null
        mute = if (voice) null else Speech.NO_VOICE
        ready = true
        if (voice) pump() else queue.clear()
    }

    /** An English voice that is on the phone and speaks without a network: the lines are English. */
    private fun pick(engine: TextToSpeech): Voice? {
        val voices = try {
            engine.voices.orEmpty()
        } catch (e: RuntimeException) {
            emptySet()
        }
        val local = voices.filter { !it.isNetworkConnectionRequired && TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features.orEmpty() && it.locale.language == "en" }
        val here = Locale.getDefault().country
        return local.sortedBy { it.name }.let { l -> l.firstOrNull { it.locale.country == here } ?: l.firstOrNull { it.locale.country == "US" } ?: l.firstOrNull() }
    }

    /** Whether a line may be said now, and through what; [loud] is the owner's word for the loudspeaker. */
    fun gate(loud: Boolean): Speech.Gate {
        if (sink != null) return Speech.Gate(Speech.Out.HEADSET)
        val headset = audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { it.type in HEADSETS }
        return Speech.gate(voice, audio.mode != AudioManager.MODE_NORMAL, headset, loud, audio.ringerMode != AudioManager.RINGER_MODE_NORMAL)
    }

    /** Queues [lines], composed for the output [via]; lines composed for another output are dropped first. */
    fun say(lines: List<String>, via: Speech.Out) {
        sink?.let { s ->
            lines.forEach(s)
            return
        }
        synchronized(this) {
            if (out != via) queue.clear()
            out = via
        }
        queue.add(lines, System.currentTimeMillis())
        pump()
    }

    @Synchronized
    private fun pump() {
        val engine = tts ?: return
        if (!ready || busy) return
        val line = queue.take(System.currentTimeMillis())
        if (line == null) {
            audio.abandonAudioFocusRequest(focus)
            return
        }
        audio.requestAudioFocus(focus)
        busy = engine.speak(line, TextToSpeech.QUEUE_FLUSH, null, "ear") == TextToSpeech.SUCCESS
        if (!busy) audio.abandonAudioFocusRequest(focus)
    }

    private fun ended() {
        synchronized(this) { busy = false }
        pump()
    }

    /** Stops the line and forgets the rest. */
    fun hush() {
        queue.clear()
        tts?.stop()
        synchronized(this) { busy = false }
        audio.abandonAudioFocusRequest(focus)
    }

    fun close() {
        hush()
        try {
            context.unregisterReceiver(noisy)
        } catch (e: IllegalArgumentException) {
            // never registered twice, never unregistered twice; a restart in between is harmless
        }
        tts?.shutdown()
        tts = null
        mute = null
    }

    companion object {
        private val HEADSETS = setOf(
            AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            23, // TYPE_HEARING_AID, API 28
            26, // TYPE_BLE_HEADSET, API 31
        )

        /** Why the ear says nothing on this phone, for the settings; null while it can. */
        @Volatile var mute: String? = null

        /** In a UI test the lines go here in place of the engine. */
        @Volatile var sink: ((String) -> Unit)? = null
    }
}
