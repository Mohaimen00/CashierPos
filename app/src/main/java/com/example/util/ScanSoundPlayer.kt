package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.SoundPool
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object ScanSoundPlayer {

    private const val SAMPLE_RATE = 48000
    private const val LEADING_SILENCE_MS = 12
    private const val TRAILING_SILENCE_MS = 48

    private const val CACHE_DIR_NAME = "pos_sfx_v4"

    private const val DEBOUNCE_SCAN_SUCCESS_MS = 120L
    private const val DEBOUNCE_SOFT_CLICK_MS = 50L
    private const val DEBOUNCE_SELECTION_HAPTIC_MS = 40L
    private const val DEBOUNCE_BEAM_RECEIVED_MS = 800L
    private const val DEBOUNCE_DELIVERY_ACK_MS = 350L
    private const val DEBOUNCE_PEER_EVENT_MS = 600L

    private enum class SoundProfile(val fileName: String) {
        SCAN_SUCCESS("sfx_scan_success_v4.wav"),
        ITEM_SAVED("sfx_item_saved_v4.wav"),
        BEAM_SENT("sfx_beam_sent_v4.wav"),
        BEAM_RECEIVED("sfx_beam_received_v4.wav"),
        BEAM_ACK("sfx_beam_ack_v4.wav"),
        PEER_CONNECTED("sfx_peer_connected_v4.wav"),
        PEER_DISCONNECTED("sfx_peer_disconnected_v4.wav"),
        BATCH_SYNC_COMPLETE("sfx_batch_sync_v4.wav"),
        SYNC_DECLINED("sfx_sync_declined_v4.wav"),
        ITEM_DELETED("sfx_item_deleted_v4.wav"),
        ACTION_ERROR("sfx_action_error_v4.wav"),
        SOFT_CLICK("sfx_soft_click_v4.wav"),
        MESH_ENABLED("sfx_mesh_enabled_v4.wav"),
        MESH_DISABLED("sfx_mesh_disabled_v4.wav")
    }

    @Volatile
    private var appContext: Context? = null

    @Volatile
    var soundEffectsEnabled: Boolean = true

    @Volatile
    var vibrationEnabled: Boolean = true

    @Volatile
    private var toneGenerator: ToneGenerator? = null

    @Volatile
    private var soundPool: SoundPool? = null

    private val soundPoolIds = ConcurrentHashMap<SoundProfile, Int>()
    private val loadedSoundIds = ConcurrentHashMap.newKeySet<Int>()

    private val audioExecutor: ScheduledExecutorService = Executors.newSingleThreadScheduledExecutor { runnable ->
        Thread(runnable, "PosAudioSynthThread").apply { isDaemon = true }
    }

    data class SynthNote(
        val freqHz: Double,
        val durationMs: Int,
        val volume: Double = 0.75,
        val secondHarmonicRatio: Double = 0.22,
        val gapAfterMs: Int = 0
    )

    // Preloaded synthesized 48 kHz zero-pop PCM buffers for distinct, non-cluttering POS audio feedback
    private val scanSuccessPcm: ShortArray by lazy {
        // Crisp, bright POS scan chirp (~2100 Hz, 48ms)
        synthesizeNotesPcm(
            listOf(
                SynthNote(freqHz = 2100.0, durationMs = 48, volume = 0.85, secondHarmonicRatio = 0.10)
            )
        )
    }

    private val itemSavedPcm: ShortArray by lazy {
        // Warm 2-note bell confirmation (E5 -> B5)
        synthesizeNotesPcm(
            listOf(
                SynthNote(freqHz = 659.25, durationMs = 36, volume = 0.62, secondHarmonicRatio = 0.20, gapAfterMs = 8),
                SynthNote(freqHz = 987.77, durationMs = 64, volume = 0.72, secondHarmonicRatio = 0.24)
            )
        )
    }

    private val beamSentPcm: ShortArray by lazy {
        // Light rising lift for outgoing P2P beam
        synthesizeNotesPcm(
            listOf(
                SynthNote(freqHz = 540.0, durationMs = 34, volume = 0.58, secondHarmonicRatio = 0.16, gapAfterMs = 6),
                SynthNote(freqHz = 940.0, durationMs = 54, volume = 0.66, secondHarmonicRatio = 0.20)
            )
        )
    }

    private val beamReceivedPcm: ShortArray by lazy {
        // Warm marimba-like 2-note chime (G5 -> D6) for incoming P2P beam or offer
        synthesizeNotesPcm(
            listOf(
                SynthNote(freqHz = 783.99, durationMs = 44, volume = 0.68, secondHarmonicRatio = 0.18, gapAfterMs = 10),
                SynthNote(freqHz = 1174.66, durationMs = 76, volume = 0.76, secondHarmonicRatio = 0.22)
            )
        )
    }

    private val beamAckPcm: ShortArray by lazy {
        // Subtle, quiet high ping confirming delivery ACK
        synthesizeNotesPcm(
            listOf(
                SynthNote(freqHz = 1046.50, durationMs = 32, volume = 0.42, secondHarmonicRatio = 0.12)
            )
        )
    }

    private val peerConnectedPcm: ShortArray by lazy {
        // Soft 2-note radar ping (A5 -> E6) when a register connects
        synthesizeNotesPcm(
            listOf(
                SynthNote(freqHz = 880.0, durationMs = 34, volume = 0.48, secondHarmonicRatio = 0.14, gapAfterMs = 10),
                SynthNote(freqHz = 1318.5, durationMs = 52, volume = 0.52, secondHarmonicRatio = 0.18)
            )
        )
    }

    private val peerDisconnectedPcm: ShortArray by lazy {
        // Gentle descending drop (E5 -> B4) when a connected register drops
        synthesizeNotesPcm(
            listOf(
                SynthNote(freqHz = 659.25, durationMs = 36, volume = 0.44, secondHarmonicRatio = 0.14, gapAfterMs = 10),
                SynthNote(freqHz = 493.88, durationMs = 58, volume = 0.46, secondHarmonicRatio = 0.12)
            )
        )
    }

    private val batchSyncCompletePcm: ShortArray by lazy {
        // Upbeat 3-note harmonic triad (C5 -> E5 -> C6)
        synthesizeNotesPcm(
            listOf(
                SynthNote(freqHz = 523.25, durationMs = 42, volume = 0.66, secondHarmonicRatio = 0.20, gapAfterMs = 6),
                SynthNote(freqHz = 659.25, durationMs = 42, volume = 0.72, secondHarmonicRatio = 0.24, gapAfterMs = 6),
                SynthNote(freqHz = 1046.50, durationMs = 95, volume = 0.82, secondHarmonicRatio = 0.28)
            )
        )
    }

    private val syncDeclinedPcm: ShortArray by lazy {
        // Polite neutral step-down (F5 -> D5), distinct from harsh error buzz
        synthesizeNotesPcm(
            listOf(
                SynthNote(freqHz = 698.46, durationMs = 44, volume = 0.52, secondHarmonicRatio = 0.16, gapAfterMs = 14),
                SynthNote(freqHz = 587.33, durationMs = 68, volume = 0.54, secondHarmonicRatio = 0.14)
            )
        )
    }

    private val itemDeletedPcm: ShortArray by lazy {
        // Short muted downward tap for deleting items, photos, or history entries
        synthesizeNotesPcm(
            listOf(
                SynthNote(freqHz = 380.0, durationMs = 26, volume = 0.50, secondHarmonicRatio = 0.12, gapAfterMs = 6),
                SynthNote(freqHz = 240.0, durationMs = 40, volume = 0.44, secondHarmonicRatio = 0.10)
            )
        )
    }

    private val actionErrorPcm: ShortArray by lazy {
        // Distinct low double-buzz alert for failed scans, network drops, or validation errors
        synthesizeNotesPcm(
            listOf(
                SynthNote(freqHz = 210.0, durationMs = 52, volume = 0.72, secondHarmonicRatio = 0.36, gapAfterMs = 22),
                SynthNote(freqHz = 175.0, durationMs = 68, volume = 0.75, secondHarmonicRatio = 0.38)
            )
        )
    }

    private val softClickPcm: ShortArray by lazy {
        // Ultra-subtle muted tactile tap for switches and modal triggers
        synthesizeNotesPcm(
            listOf(
                SynthNote(freqHz = 650.0, durationMs = 8, volume = 0.15, secondHarmonicRatio = 0.05)
            )
        )
    }

    private val meshEnabledPcm: ShortArray by lazy {
        // Rising 2-note harmonic chime (D5 -> A5) when Beam radio activates
        synthesizeNotesPcm(
            listOf(
                SynthNote(freqHz = 587.33, durationMs = 48, volume = 0.68, secondHarmonicRatio = 0.22, gapAfterMs = 10),
                SynthNote(freqHz = 880.00, durationMs = 82, volume = 0.78, secondHarmonicRatio = 0.26)
            )
        )
    }

    private val meshDisabledPcm: ShortArray by lazy {
        // Smooth descending 2-note chime (G5 -> C5) when Beam radio deactivates
        synthesizeNotesPcm(
            listOf(
                SynthNote(freqHz = 783.99, durationMs = 46, volume = 0.62, secondHarmonicRatio = 0.18, gapAfterMs = 10),
                SynthNote(freqHz = 523.25, durationMs = 76, volume = 0.56, secondHarmonicRatio = 0.16)
            )
        )
    }

    fun initialize(
        context: Context,
        soundEnabled: Boolean = true,
        vibrateEnabled: Boolean = true
    ) {
        val ctx = context.applicationContext
        appContext = ctx
        soundEffectsEnabled = soundEnabled
        vibrationEnabled = vibrateEnabled
        initSoundPoolAsync(ctx)
    }

    private fun pcmForProfile(profile: SoundProfile): ShortArray = when (profile) {
        SoundProfile.SCAN_SUCCESS -> scanSuccessPcm
        SoundProfile.ITEM_SAVED -> itemSavedPcm
        SoundProfile.BEAM_SENT -> beamSentPcm
        SoundProfile.BEAM_RECEIVED -> beamReceivedPcm
        SoundProfile.BEAM_ACK -> beamAckPcm
        SoundProfile.PEER_CONNECTED -> peerConnectedPcm
        SoundProfile.PEER_DISCONNECTED -> peerDisconnectedPcm
        SoundProfile.BATCH_SYNC_COMPLETE -> batchSyncCompletePcm
        SoundProfile.SYNC_DECLINED -> syncDeclinedPcm
        SoundProfile.ITEM_DELETED -> itemDeletedPcm
        SoundProfile.ACTION_ERROR -> actionErrorPcm
        SoundProfile.SOFT_CLICK -> softClickPcm
        SoundProfile.MESH_ENABLED -> meshEnabledPcm
        SoundProfile.MESH_DISABLED -> meshDisabledPcm
    }

    private fun writeWavFileIfNeeded(file: File, pcm: ShortArray) {
        val dataBytes = pcm.size * 2
        val expectedFileSize = 44 + dataBytes
        if (file.exists() && file.length() == expectedFileSize.toLong()) return

        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataBytes)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM fmt chunk size
            putShort(1) // AudioFormat = 1 (PCM)
            putShort(1) // NumChannels = 1 (Mono)
            putInt(SAMPLE_RATE)
            putInt(SAMPLE_RATE * 2) // ByteRate = SampleRate * NumChannels * BitsPerSample/8
            putShort(2) // BlockAlign
            putShort(16) // BitsPerSample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataBytes)
        }.array()

        val pcmBytes = ByteBuffer.allocate(dataBytes).order(ByteOrder.LITTLE_ENDIAN).apply {
            for (sample in pcm) {
                putShort(sample)
            }
        }.array()

        FileOutputStream(file).use { out ->
            out.write(header)
            out.write(pcmBytes)
        }
    }

    private fun initSoundPoolAsync(ctx: Context) {
        if (soundPool != null) return
        try {
            audioExecutor.execute {
                if (soundPool != null) return@execute
                try {
                    val attrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    val pool = SoundPool.Builder()
                        .setMaxStreams(4)
                        .setAudioAttributes(attrs)
                        .build()
                    pool.setOnLoadCompleteListener { _, sampleId, status ->
                        if (status == 0) {
                            loadedSoundIds.add(sampleId)
                        }
                    }
                    val dir = File(ctx.cacheDir, CACHE_DIR_NAME).apply { mkdirs() }
                    soundPool = pool
                    for (profile in SoundProfile.entries) {
                        try {
                            val wavFile = File(dir, profile.fileName)
                            writeWavFileIfNeeded(wavFile, pcmForProfile(profile))
                            val id = pool.load(wavFile.absolutePath, 1)
                            if (id > 0) {
                                soundPoolIds[profile] = id
                            }
                        } catch (_: Throwable) {
                        }
                    }
                } catch (_: Throwable) {
                    soundPool = null
                }
            }
        } catch (_: Throwable) {
        }
    }

    private fun initToneGeneratorSafely() {
        if (toneGenerator == null) {
            try {
                toneGenerator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100)
            } catch (_: Throwable) {
                try {
                    toneGenerator = ToneGenerator(AudioManager.STREAM_SYSTEM, 100)
                } catch (_: Throwable) {
                    toneGenerator = null
                }
            }
        }
    }

    private fun getVibrator(): Vibrator? {
        val ctx = appContext ?: return null
        return try {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator != null && vibrator.hasVibrator()) vibrator else null
        } catch (_: Throwable) {
            null
        }
    }

    fun triggerHapticFeedback(durationMs: Long = 38L, amplitude: Int = 180) {
        if (!vibrationEnabled) return
        val vibrator = getVibrator() ?: return
        try {
            val safeDuration = durationMs.coerceAtLeast(1L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val safeAmp = amplitude.coerceIn(1, 255)
                vibrator.vibrate(VibrationEffect.createOneShot(safeDuration, safeAmp))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(safeDuration)
            }
        } catch (_: Throwable) {
        }
    }

    fun triggerHapticPattern(timings: LongArray, amplitudes: IntArray) {
        if (!vibrationEnabled) return
        val vibrator = getVibrator() ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val clampedAmps = IntArray(amplitudes.size) { idx -> amplitudes[idx].coerceIn(0, 255) }
                vibrator.vibrate(VibrationEffect.createWaveform(timings, clampedAmps, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(timings, -1)
            }
        } catch (_: Throwable) {
        }
    }

    private fun synthesizeNotesPcm(notes: List<SynthNote>): ShortArray {
        val notesMs = notes.sumOf { it.durationMs + it.gapAfterMs }.coerceAtLeast(1)
        val leadSamples = (SAMPLE_RATE * LEADING_SILENCE_MS) / 1000
        val trailSamples = (SAMPLE_RATE * TRAILING_SILENCE_MS) / 1000
        val bodySamples = (SAMPLE_RATE * notesMs) / 1000
        val totalSamples = leadSamples + bodySamples + trailSamples
        val buffer = ShortArray(totalSamples)
        var writeCursor = leadSamples

        for (note in notes) {
            val noteSamples = (SAMPLE_RATE * note.durationMs) / 1000
            val attackSamples = ((SAMPLE_RATE * 5) / 1000).coerceAtLeast(1).coerceAtMost(noteSamples / 3)
            val releaseSamples = ((SAMPLE_RATE * 18) / 1000).coerceAtLeast(1).coerceAtMost(noteSamples / 2)
            val releaseStart = noteSamples - releaseSamples

            for (i in 0 until noteSamples) {
                if (writeCursor >= leadSamples + bodySamples) break
                val t = i.toDouble() / SAMPLE_RATE.toDouble()

                // Raised-cosine (Hann) attack and release so both amplitude and slope hit exact zero (zero speaker pop)
                val env = when {
                    i < attackSamples -> {
                        0.5 * (1.0 - cos(PI * i.toDouble() / attackSamples.toDouble()))
                    }
                    i >= releaseStart -> {
                        val remProgress = (i - releaseStart).toDouble() / releaseSamples.toDouble()
                        val sustainAtRelease = 1.0 - (0.18 * (releaseStart.toDouble() / noteSamples.toDouble()))
                        sustainAtRelease * 0.5 * (1.0 + cos(PI * remProgress))
                    }
                    else -> {
                        val progress = i.toDouble() / noteSamples.toDouble()
                        1.0 - (0.18 * progress)
                    }
                }

                val fundamental = sin(2.0 * PI * note.freqHz * t)
                val overtone = sin(2.0 * PI * (note.freqHz * 2.0) * t) * note.secondHarmonicRatio
                val norm = (fundamental + overtone) / (1.0 + note.secondHarmonicRatio)
                val sampleVal = (norm * env * note.volume * 0.85 * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                buffer[writeCursor++] = sampleVal.toShort()
            }

            val gapSamples = (SAMPLE_RATE * note.gapAfterMs) / 1000
            writeCursor = (writeCursor + gapSamples).coerceAtMost(leadSamples + bodySamples)
        }
        return buffer
    }

    private fun releaseTrackSafely(track: AudioTrack?) {
        if (track == null) return
        try {
            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                track.pause()
                track.flush()
            }
            track.stop()
        } catch (_: Throwable) {
        }
        try {
            track.release()
        } catch (_: Throwable) {
        }
    }

    private fun playProfileOrFallback(profile: SoundProfile, fallbackTone: Int, fallbackDurationMs: Int) {
        if (!soundEffectsEnabled) return
        val pool = soundPool
        val sampleId = soundPoolIds[profile]
        if (pool != null && sampleId != null && loadedSoundIds.contains(sampleId)) {
            try {
                val streamId = pool.play(sampleId, 1.0f, 1.0f, 1, 0, 1.0f)
                if (streamId != 0) return
            } catch (_: Throwable) {
            }
        }
        playPreloadedPcmOrFallback(pcmForProfile(profile), fallbackTone, fallbackDurationMs)
    }

    private fun playPreloadedPcmOrFallback(pcm: ShortArray, fallbackTone: Int, fallbackDurationMs: Int) {
        if (!soundEffectsEnabled) return
        try {
            audioExecutor.execute {
                if (!soundEffectsEnabled) return@execute
                var track: AudioTrack? = null
                var scheduledRelease = false
                try {
                    val attrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    val format = AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()

                    val minBufferBytes = AudioTrack.getMinBufferSize(
                        SAMPLE_RATE,
                        AudioFormat.CHANNEL_OUT_MONO,
                        AudioFormat.ENCODING_PCM_16BIT
                    ).coerceAtLeast(2)

                    val minBufferSamples = (minBufferBytes + 1) / 2
                    val paddedSize = maxOf(pcm.size, minBufferSamples) + ((SAMPLE_RATE * 60) / 1000)
                    val paddedPcm = ShortArray(paddedSize)
                    pcm.copyInto(paddedPcm)
                    val bufferBytes = paddedPcm.size * 2

                    track = AudioTrack(
                        attrs,
                        format,
                        bufferBytes,
                        AudioTrack.MODE_STATIC,
                        AudioManager.AUDIO_SESSION_ID_GENERATE
                    )
                    track.write(paddedPcm, 0, paddedPcm.size)
                    if (!soundEffectsEnabled) return@execute
                    track.play()
                    val durationMs = (paddedPcm.size * 1000L) / SAMPLE_RATE + 180L
                    val activeTrack = track
                    audioExecutor.schedule(
                        { releaseTrackSafely(activeTrack) },
                        durationMs,
                        TimeUnit.MILLISECONDS
                    )
                    scheduledRelease = true
                } catch (_: Throwable) {
                    playToneSafely(fallbackTone, fallbackDurationMs)
                } finally {
                    if (!scheduledRelease) {
                        releaseTrackSafely(track)
                    }
                }
            }
        } catch (_: Throwable) {
            playToneSafely(fallbackTone, fallbackDurationMs)
        }
    }

    private fun playToneSafely(toneType: Int, durationMs: Int = 60): Boolean {
        if (!soundEffectsEnabled) return false
        return try {
            initToneGeneratorSafely()
            toneGenerator?.startTone(toneType, durationMs) ?: false
        } catch (_: Throwable) {
            toneGenerator = null
            false
        }
    }

    @Volatile
    private var lastScanSuccessAtMs: Long = 0L

    @Volatile
    private var lastSoftClickAtMs: Long = 0L

    @Volatile
    private var lastSelectionHapticAtMs: Long = 0L

    @Volatile
    private var lastBeamReceivedAtMs: Long = 0L

    @Volatile
    private var lastDeliveryAckAtMs: Long = 0L

    @Volatile
    private var lastPeerConnectedAtMs: Long = 0L

    @Volatile
    private var lastPeerDisconnectedAtMs: Long = 0L

    // --- Silent Haptic-Only Micro Feedback (Zero Audio Clutter) ---

    @Synchronized
    fun triggerSelectionHaptic() {
        val now = System.currentTimeMillis()
        if (now - lastSelectionHapticAtMs < DEBOUNCE_SELECTION_HAPTIC_MS) return
        lastSelectionHapticAtMs = now
        triggerHapticFeedback(durationMs = 12L, amplitude = 110)
    }

    @Synchronized
    fun triggerCopyHaptic() {
        triggerHapticPattern(
            timings = longArrayOf(0L, 12L, 28L, 16L),
            amplitudes = intArrayOf(0, 120, 0, 150)
        )
    }

    @Synchronized
    fun triggerLockHaptic() {
        triggerHapticPattern(
            timings = longArrayOf(0L, 20L, 35L, 34L),
            amplitudes = intArrayOf(0, 160, 0, 210)
        )
    }

    // --- Distinct Semantic Sound + Tactile Profiles ---

    /**
     * Crisp, bright POS scan chirp (~2100 Hz, 48ms) for camera and image barcode hits.
     */
    @Synchronized
    fun playScanSuccess() {
        val now = System.currentTimeMillis()
        if (now - lastScanSuccessAtMs < DEBOUNCE_SCAN_SUCCESS_MS) return
        lastScanSuccessAtMs = now
        triggerHapticFeedback(durationMs = 28L, amplitude = 215)
        if (!soundEffectsEnabled) return
        playProfileOrFallback(
            profile = SoundProfile.SCAN_SUCCESS,
            fallbackTone = ToneGenerator.TONE_PROP_BEEP,
            fallbackDurationMs = 48
        )
    }

    /**
     * Warm 2-note bell confirmation when items are saved to catalog or restored from Recently Deleted.
     */
    @Synchronized
    fun playItemSaved() {
        triggerHapticPattern(
            timings = longArrayOf(0L, 18L, 35L, 26L),
            amplitudes = intArrayOf(0, 150, 0, 200)
        )
        if (!soundEffectsEnabled) return
        playProfileOrFallback(
            profile = SoundProfile.ITEM_SAVED,
            fallbackTone = ToneGenerator.TONE_PROP_ACK,
            fallbackDurationMs = 80
        )
    }

    /**
     * Light rising lift when beaming an item or message out to another register.
     */
    @Synchronized
    fun playBeamSent() {
        triggerHapticFeedback(durationMs = 22L, amplitude = 155)
        if (!soundEffectsEnabled) return
        playProfileOrFallback(
            profile = SoundProfile.BEAM_SENT,
            fallbackTone = ToneGenerator.TONE_PROP_ACK,
            fallbackDurationMs = 70
        )
    }

    /**
     * Warm marimba chime for incoming beams / sync offers.
     * Burst-debounced (800ms) so multi-item Beam Tray batches chime ONCE cleanly instead of beeping per item.
     */
    @Synchronized
    fun playBeamReceived() {
        val now = System.currentTimeMillis()
        if (now - lastBeamReceivedAtMs < DEBOUNCE_BEAM_RECEIVED_MS) return
        lastBeamReceivedAtMs = now
        triggerHapticPattern(
            timings = longArrayOf(0L, 22L, 45L, 34L),
            amplitudes = intArrayOf(0, 145, 0, 195)
        )
        if (!soundEffectsEnabled) return
        playProfileOrFallback(
            profile = SoundProfile.BEAM_RECEIVED,
            fallbackTone = ToneGenerator.TONE_PROP_ACK,
            fallbackDurationMs = 95
        )
    }

    /**
     * Subtle high ping confirming remote delivery ACK (debounced 350ms).
     */
    @Synchronized
    fun playDeliveryAck() {
        val now = System.currentTimeMillis()
        if (now - lastDeliveryAckAtMs < DEBOUNCE_DELIVERY_ACK_MS) return
        lastDeliveryAckAtMs = now
        triggerHapticFeedback(durationMs = 14L, amplitude = 115)
        if (!soundEffectsEnabled) return
        playProfileOrFallback(
            profile = SoundProfile.BEAM_ACK,
            fallbackTone = ToneGenerator.TONE_PROP_BEEP2,
            fallbackDurationMs = 30
        )
    }

    /**
     * Upbeat harmonic triad when bulk sync, backup, or Beam Tray delivery completes.
     */
    @Synchronized
    fun playBatchSyncComplete() {
        triggerHapticPattern(
            timings = longArrayOf(0L, 24L, 50L, 46L),
            amplitudes = intArrayOf(0, 165, 0, 230)
        )
        if (!soundEffectsEnabled) return
        playProfileOrFallback(
            profile = SoundProfile.BATCH_SYNC_COMPLETE,
            fallbackTone = ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD,
            fallbackDurationMs = 120
        )
    }

    /**
     * Polite neutral step-down tone when a receiver declines a sync offer (distinct from Error buzz).
     */
    @Synchronized
    fun playSyncDeclined() {
        triggerHapticPattern(
            timings = longArrayOf(0L, 22L, 42L, 22L),
            amplitudes = intArrayOf(0, 140, 0, 140)
        )
        if (!soundEffectsEnabled) return
        playProfileOrFallback(
            profile = SoundProfile.SYNC_DECLINED,
            fallbackTone = ToneGenerator.TONE_PROP_NACK,
            fallbackDurationMs = 80
        )
    }

    /**
     * Short muted downward tap for deleting items, photos, or history entries.
     */
    @Synchronized
    fun playItemDeleted() {
        triggerHapticFeedback(durationMs = 30L, amplitude = 165)
        if (!soundEffectsEnabled) return
        playProfileOrFallback(
            profile = SoundProfile.ITEM_DELETED,
            fallbackTone = ToneGenerator.TONE_PROP_NACK,
            fallbackDurationMs = 60
        )
    }

    /**
     * Distinct low double-buzz alert for failed scans, network drops, or validation errors.
     */
    @Synchronized
    fun playActionError() {
        triggerHapticPattern(
            timings = longArrayOf(0L, 42L, 55L, 62L),
            amplitudes = intArrayOf(0, 200, 0, 240)
        )
        if (!soundEffectsEnabled) return
        playProfileOrFallback(
            profile = SoundProfile.ACTION_ERROR,
            fallbackTone = ToneGenerator.TONE_SUP_ERROR,
            fallbackDurationMs = 120
        )
    }

    /**
     * Ultra-subtle muted tactile click for switches and modal triggers.
     */
    @Synchronized
    fun playSoftClick() {
        val now = System.currentTimeMillis()
        if (now - lastSoftClickAtMs < DEBOUNCE_SOFT_CLICK_MS) return
        lastSoftClickAtMs = now
        triggerHapticFeedback(durationMs = 14L, amplitude = 115)
        if (!soundEffectsEnabled) return
        playProfileOrFallback(
            profile = SoundProfile.SOFT_CLICK,
            fallbackTone = ToneGenerator.TONE_PROP_BEEP2,
            fallbackDurationMs = 16
        )
    }

    /**
     * Beam radio activation (rising 2-note chime + double-tick) and deactivation (descending chime + single tap).
     */
    @Synchronized
    fun playMeshToggleSound(enabled: Boolean) {
        if (enabled) {
            triggerHapticPattern(
                timings = longArrayOf(0L, 20L, 38L, 28L),
                amplitudes = intArrayOf(0, 155, 0, 210)
            )
            if (!soundEffectsEnabled) return
            playProfileOrFallback(
                profile = SoundProfile.MESH_ENABLED,
                fallbackTone = ToneGenerator.TONE_PROP_ACK,
                fallbackDurationMs = 85
            )
        } else {
            triggerHapticFeedback(durationMs = 28L, amplitude = 155)
            if (!soundEffectsEnabled) return
            playProfileOrFallback(
                profile = SoundProfile.MESH_DISABLED,
                fallbackTone = ToneGenerator.TONE_PROP_BEEP2,
                fallbackDurationMs = 70
            )
        }
    }

    /**
     * Soft 2-note radar ping when a peer register connects (debounced 600ms).
     */
    @Synchronized
    fun playRegisterFoundSound() {
        val now = System.currentTimeMillis()
        if (now - lastPeerConnectedAtMs < DEBOUNCE_PEER_EVENT_MS) return
        lastPeerConnectedAtMs = now
        triggerHapticFeedback(durationMs = 20L, amplitude = 130)
        if (!soundEffectsEnabled) return
        playProfileOrFallback(
            profile = SoundProfile.PEER_CONNECTED,
            fallbackTone = ToneGenerator.TONE_PROP_ACK,
            fallbackDurationMs = 75
        )
    }

    /**
     * Gentle descending tone when a connected peer drops (debounced 600ms).
     */
    @Synchronized
    fun playPeerDisconnectedSound() {
        val now = System.currentTimeMillis()
        if (now - lastPeerDisconnectedAtMs < DEBOUNCE_PEER_EVENT_MS) return
        lastPeerDisconnectedAtMs = now
        triggerHapticFeedback(durationMs = 18L, amplitude = 110)
        if (!soundEffectsEnabled) return
        playProfileOrFallback(
            profile = SoundProfile.PEER_DISCONNECTED,
            fallbackTone = ToneGenerator.TONE_PROP_BEEP2,
            fallbackDurationMs = 65
        )
    }

    // --- Backward-Compatible Semantic Aliases ---

    @Synchronized
    fun playBeamTransferred() {
        playBeamSent()
    }

    @Synchronized
    fun playScanBeep() {
        playScanSuccess()
    }

    @Synchronized
    fun playSubtleDeleteSound() {
        playItemDeleted()
    }

    @Synchronized
    fun playToggleHaptic() {
        triggerSelectionHaptic()
    }

    @Synchronized
    fun playMaintenanceCallIssuedSound() {
        playBeamSent()
    }

    @Synchronized
    fun playMaintenanceAckReceivedSound() {
        playDeliveryAck()
    }

    private val chaChingPcm: ShortArray by lazy {
        val totalMs = 520
        val totalSamples = (SAMPLE_RATE * totalMs) / 1000
        val buffer = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val tMs = (i * 1000.0) / SAMPLE_RATE.toDouble()
            val tSec = i.toDouble() / SAMPLE_RATE.toDouble()
            val sample = when {
                tMs < 75.0 -> {
                    val env = sin(PI * (tMs / 75.0))
                    val wave = sin(2.0 * PI * 1175.0 * tSec) * 0.65 +
                        sin(2.0 * PI * 2349.0 * tSec) * 0.35
                    wave * env * 0.55
                }
                tMs >= 95.0 -> {
                    val bellMs = tMs - 95.0
                    val attack = (bellMs / 6.0).coerceIn(0.0, 1.0)
                    val decay = kotlin.math.exp(-bellMs / 155.0)
                    val bell = sin(2.0 * PI * 1760.0 * tSec) * 0.55 +
                        sin(2.0 * PI * 2637.0 * tSec) * 0.30 +
                        sin(2.0 * PI * 3520.0 * tSec) * 0.15
                    bell * attack * decay * 0.68
                }
                else -> 0.0
            }
            buffer[i] = (sample * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        buffer
    }

    private val pianoNoteFrequencies = doubleArrayOf(
        523.25, // C5
        587.33, // D5
        659.25, // E5
        698.46, // F5
        783.99, // G5
        880.00, // A5
        987.77, // B5
        1046.50 // C6
    )

    private val pianoNotePcmCache: Array<ShortArray?> = arrayOfNulls(8)

    private fun getPianoNotePcm(noteIndex: Int): ShortArray {
        val idx = noteIndex.coerceIn(0, pianoNoteFrequencies.lastIndex)
        pianoNotePcmCache[idx]?.let { return it }
        val freq = pianoNoteFrequencies[idx]
        val durationMs = 230
        val totalSamples = (SAMPLE_RATE * durationMs) / 1000
        val attackSamples = (SAMPLE_RATE * 6) / 1000
        val releaseSamples = (SAMPLE_RATE * 35) / 1000
        val releaseStart = totalSamples - releaseSamples
        val pcm = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE.toDouble()
            val env = when {
                i < attackSamples -> 0.5 * (1.0 - cos(PI * i.toDouble() / attackSamples.toDouble()))
                i >= releaseStart -> {
                    val p = (i - releaseStart).toDouble() / releaseSamples.toDouble()
                    kotlin.math.exp(-i.toDouble() / (SAMPLE_RATE * 0.11)) * 0.5 * (1.0 + cos(PI * p))
                }
                else -> kotlin.math.exp(-i.toDouble() / (SAMPLE_RATE * 0.11))
            }
            val wave = sin(2.0 * PI * freq * t) * 0.72 +
                sin(2.0 * PI * (freq * 2.0) * t) * 0.22 +
                sin(2.0 * PI * (freq * 3.0) * t) * 0.06
            pcm[i] = (wave * env * 0.75 * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        pianoNotePcmCache[idx] = pcm
        return pcm
    }

    @Synchronized
    fun playCashRegisterChaChing() {
        triggerHapticFeedback(durationMs = 30L, amplitude = 175)
        if (!soundEffectsEnabled) return
        playPreloadedPcmOrFallback(chaChingPcm, ToneGenerator.TONE_PROP_ACK, 180)
    }

    @Synchronized
    fun playPianoNote(noteIndex: Int) {
        if (!soundEffectsEnabled) return
        val pcm = getPianoNotePcm(noteIndex)
        playPreloadedPcmOrFallback(pcm, ToneGenerator.TONE_PROP_BEEP, 90)
    }

    @Synchronized
    fun release() {
        try {
            soundPool?.release()
        } catch (_: Throwable) {
        } finally {
            soundPool = null
            soundPoolIds.clear()
            loadedSoundIds.clear()
        }
        try {
            toneGenerator?.release()
        } catch (_: Throwable) {
        } finally {
            toneGenerator = null
            appContext = null
        }
    }
}
