package com.example.ai

import android.content.Context
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Dedicated Google Music Flow / AI Flow Music Engine.
 *
 * Powers:
 * 1. Multi-stem music composition (Lead Synth Arp, Sub-Bass, 808 Drums, Ambient Chords, FX Risers).
 * 2. Hardware 16-bit PCM WAV multi-track audio synthesis.
 * 3. AI Lyric & Vocal Cadence Generation with bar-by-bar syllable and flow velocity timing.
 * 4. Flow-to-Video Synchronization Map for 5-minute cinematic music videos, linking camera cuts,
 *    lighting pulses, and scene transitions to the Flow Music BPM and beat drops.
 */
object FlowMusicEngine {
    private const val TAG = "FlowMusicEngine"

    data class FlowStem(
        val id: String,
        val name: String,
        val role: String,
        val enabled: Boolean = true,
        val volume: Float = 0.85f,
        val colorHex: String = "#00F0FF"
    )

    data class FlowScale(
        val name: String,
        val rootKey: String,
        val frequencies: DoubleArray
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is FlowScale) return false
            return name == other.name && rootKey == other.rootKey && frequencies.contentEquals(other.frequencies)
        }

        override fun hashCode(): Int {
            var result = name.hashCode()
            result = 31 * result + rootKey.hashCode()
            result = 31 * result + frequencies.contentHashCode()
            return result
        }
    }

    data class FlowLyricBar(
        val barNumber: Int,
        val timecode: String,
        val section: String,
        val lyrics: String,
        val syllables: Int,
        val flowVelocity: String,
        val videoDirectorCue: String
    )

    data class VideoSyncMarker(
        val timecodeMs: Long,
        val barNumber: Int,
        val beatNumber: Int,
        val eventType: String, // BEAT_PULSE, BASS_DROP, SNARE_CRACK, CHORUS_EXPLODE, SCENE_TRANSITION
        val cameraMotion: String,
        val lightingCueHex: String,
        val visualVfx: String
    )

    data class FlowMusicProject(
        val id: String,
        val title: String,
        val genre: String,
        val mood: String,
        val bpm: Int,
        val scale: FlowScale,
        val stems: List<FlowStem>,
        val durationSeconds: Int,
        val lyricBars: List<FlowLyricBar>,
        val syncMarkers: List<VideoSyncMarker>,
        val audioFilePath: String = ""
    )

    // Preset Flow Scales
    val CYBER_MINOR = FlowScale(
        name = "Cyber D-Minor (Dark Electronic)",
        rootKey = "D",
        frequencies = doubleArrayOf(146.83, 174.61, 196.00, 220.00, 261.63, 293.66, 349.23, 440.00)
    )

    val NEON_SYNTHWAVE = FlowScale(
        name = "Neon A-Minor (Retro Synthwave)",
        rootKey = "A",
        frequencies = doubleArrayOf(110.00, 130.81, 146.83, 164.81, 196.00, 220.00, 261.63, 329.63)
    )

    val PHRYGIAN_DARK = FlowScale(
        name = "F# Phrygian (Aggressive Cyber Trap)",
        rootKey = "F#",
        frequencies = doubleArrayOf(92.50, 98.00, 123.47, 138.59, 146.83, 185.00, 220.00, 277.18)
    )

    val UPLIFTING_MAJOR = FlowScale(
        name = "C Major (Futuristic Uplifting)",
        rootKey = "C",
        frequencies = doubleArrayOf(130.81, 164.81, 196.00, 220.00, 246.94, 261.63, 329.63, 392.00)
    )

    val LOFI_PENTATONIC = FlowScale(
        name = "E Minor Pentatonic (Lo-Fi Chill)",
        rootKey = "E",
        frequencies = doubleArrayOf(82.41, 98.00, 110.00, 123.47, 146.83, 164.81, 196.00, 220.00)
    )

    val ALL_SCALES = listOf(CYBER_MINOR, NEON_SYNTHWAVE, PHRYGIAN_DARK, UPLIFTING_MAJOR, LOFI_PENTATONIC)

    fun getDefaultStems(): List<FlowStem> = listOf(
        FlowStem("stem_lead", "Synth Lead Arp", "High-frequency melody", enabled = true, volume = 0.85f, colorHex = "#00F0FF"),
        FlowStem("stem_bass", "Cyber Sub-Bass", "Low-end punch & sub glide", enabled = true, volume = 0.90f, colorHex = "#FFB703"),
        FlowStem("stem_drums", "808 Drums & Beats", "Kick, snare & hi-hat groove", enabled = true, volume = 0.95f, colorHex = "#E024C3"),
        FlowStem("stem_pad", "Ambient Harmonic Pad", "Warm cinematic chord wash", enabled = true, volume = 0.65f, colorHex = "#8B5CF6"),
        FlowStem("stem_fx", "Cyber FX & Risers", "White noise sweeps & glitch drops", enabled = true, volume = 0.70f, colorHex = "#10B981")
    )

    /**
     * Synthesizes a real multi-stem 16-bit PCM WAV audio file with rich harmonic audio layers
     * tuned strictly to the chosen BPM, scale, and active stems.
     */
    suspend fun synthesizeFlowAudio(
        context: Context,
        title: String,
        bpm: Int = 128,
        durationSeconds: Int = 30,
        scale: FlowScale = CYBER_MINOR,
        stems: List<FlowStem> = getDefaultStems(),
        prompt: String = ""
    ): File = withContext(Dispatchers.IO) {
        val creationsDir = File(context.filesDir, "creations").apply {
            if (!exists()) mkdirs()
        }
        val safeName = title.lowercase().replace(Regex("[^a-z0-9_]"), "_").take(24)
        val audioFile = File(creationsDir, "flow_${safeName}_${System.currentTimeMillis()}.wav")

        val sampleRate = 22050
        val clampedDuration = durationSeconds.coerceIn(5, 300)
        val numSamples = sampleRate * clampedDuration
        val pcmBytes = ByteArray(numSamples * 2)

        val beatDurationSec = 60.0 / bpm.toDouble()
        val sixteenthSec = beatDurationSec / 4.0
        val barDurationSec = beatDurationSec * 4.0

        val isLeadEnabled = stems.find { it.id == "stem_lead" }?.enabled ?: true
        val isBassEnabled = stems.find { it.id == "stem_bass" }?.enabled ?: true
        val isDrumsEnabled = stems.find { it.id == "stem_drums" }?.enabled ?: true
        val isPadEnabled = stems.find { it.id == "stem_pad" }?.enabled ?: true
        val isFxEnabled = stems.find { it.id == "stem_fx" }?.enabled ?: true

        val leadVol = stems.find { it.id == "stem_lead" }?.volume ?: 0.85f
        val bassVol = stems.find { it.id == "stem_bass" }?.volume ?: 0.90f
        val drumsVol = stems.find { it.id == "stem_drums" }?.volume ?: 0.95f
        val padVol = stems.find { it.id == "stem_pad" }?.volume ?: 0.65f
        val fxVol = stems.find { it.id == "stem_fx" }?.volume ?: 0.70f

        val lowerHint = "$prompt $title".lowercase()
        val promptSeed = (prompt.hashCode() xor title.hashCode())
        val isChillOrAmbient = lowerHint.contains("lofi") || lowerHint.contains("lo-fi") || lowerHint.contains("ambient") || lowerHint.contains("chill") || lowerHint.contains("jazz")
        val isTrapOrHipHop = lowerHint.contains("trap") || lowerHint.contains("hip") || lowerHint.contains("808")
        val melodyOrder = IntArray(8) { idx ->
            val raw = ((idx * 3 + (promptSeed and 0xFF)) % scale.frequencies.size)
            raw.coerceIn(0, scale.frequencies.lastIndex)
        }

        val rng = Random(bpm + durationSeconds + promptSeed)

        var byteIndex = 0
        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val barIndex = (t / barDurationSec).toInt()
            val timeInBar = t % barDurationSec
            val timeInBeat = t % beatDurationSec

            var sampleSum = 0.0

            // 1. Drum Stem (Genre-adaptive kick/snare/hat pattern)
            if (isDrumsEnabled && !lowerHint.contains("no drums")) {
                val beatIndex = ((timeInBar / beatDurationSec).toInt()) % 4
                val kickOnBeat = if (isTrapOrHipHop) (beatIndex == 0 || beatIndex == 2) else if (isChillOrAmbient) (beatIndex == 0) else (beatIndex == 0 || beatIndex == 2)

                if (kickOnBeat) {
                    val kickT = timeInBeat
                    if (kickT < 0.22) {
                        val kickPitch = (if (isTrapOrHipHop) 120.0 else 140.0) * exp(-kickT * 22.0) + 46.0
                        val kickEnv = (1.0 - kickT / 0.22).coerceIn(0.0, 1.0)
                        sampleSum += sin(2.0 * PI * kickPitch * kickT) * kickEnv * (if (isChillOrAmbient) 0.30 else 0.45) * drumsVol
                    }
                }

                // Snare on beats 1 and 3 (or beat 2 for half-time trap)
                val snareOnBeat = if (isTrapOrHipHop) (beatIndex == 2) else (beatIndex == 1 || beatIndex == 3)
                if (snareOnBeat) {
                    val snareT = timeInBeat
                    if (snareT < 0.18) {
                        val snareTone = sin(2.0 * PI * 185.0 * snareT) * 0.3
                        val snareNoise = (rng.nextDouble() * 2.0 - 1.0) * 0.7
                        val snareEnv = (1.0 - snareT / 0.18).coerceIn(0.0, 1.0)
                        sampleSum += (snareTone + snareNoise) * snareEnv * (if (isChillOrAmbient) 0.20 else 0.35) * drumsVol
                    }
                }

                // Hi-Hat (16th-note rolls for trap, 8th notes otherwise)
                val hatPeriod = if (isTrapOrHipHop && (barIndex % 2 == 1)) beatDurationSec / 4.0 else beatDurationSec / 2.0
                val eighthT = t % hatPeriod
                if (eighthT < 0.045) {
                    val hatNoise = (rng.nextDouble() * 2.0 - 1.0) * (1.0 - eighthT / 0.045)
                    sampleSum += hatNoise * 0.12 * drumsVol
                }
            }

            // 2. Cyber Sub-Bass Stem (Prompt-seeded progression)
            if (isBassEnabled) {
                val rootFreq = scale.frequencies.firstOrNull() ?: 110.0
                val progStep = (barIndex + (promptSeed and 3)) % 4
                val bassNote = when (progStep) {
                    0 -> rootFreq
                    1 -> rootFreq * 1.25
                    2 -> rootFreq * 1.50
                    else -> rootFreq * 0.89
                }
                val bassEnv = (1.0 - (timeInBeat / beatDurationSec) * 0.4).coerceIn(0.2, 1.0)
                val bassTone = sin(2.0 * PI * (bassNote * 0.5) * t) * 0.7 + sin(2.0 * PI * bassNote * t) * 0.3
                sampleSum += bassTone * bassEnv * 0.35 * bassVol
            }

            // 3. Lead Synth Arpeggiator Stem (Prompt-seeded 16th/8th-note melody + genre timbre)
            if (isLeadEnabled) {
                val noteGrid = if (isChillOrAmbient) beatDurationSec / 2.0 else sixteenthSec
                val stepIdx = ((t / noteGrid).toInt()) % melodyOrder.size
                val leadFreq = scale.frequencies[melodyOrder[stepIdx]]
                val noteT = t % noteGrid
                val leadEnv = (1.0 - (noteT / noteGrid)).coerceIn(0.08, 1.0)
                val leadTone = if (isChillOrAmbient) {
                    // Warm electric-piano/bell harmonic
                    sin(2.0 * PI * leadFreq * t) * 0.72 + sin(2.0 * PI * (leadFreq * 2.0) * t) * 0.18 * leadEnv
                } else {
                    // Rich detuned supersaw cyber lead
                    sin(2.0 * PI * leadFreq * t) * 0.55 +
                        sin(2.0 * PI * (leadFreq * 1.007) * t) * 0.30 +
                        sin(2.0 * PI * (leadFreq * 2.0) * t) * 0.15
                }
                sampleSum += leadTone * leadEnv * 0.28 * leadVol
            }

            // 4. Ambient Harmonic Pad Stem (Warm sustained chords across bars)
            if (isPadEnabled) {
                val chordRoot = scale.frequencies[(barIndex % (scale.frequencies.size - 2))]
                val chordFifth = chordRoot * 1.5
                val padWave = (sin(2.0 * PI * chordRoot * t) + sin(2.0 * PI * chordFifth * t)) * 0.5
                sampleSum += padWave * 0.16 * padVol
            }

            // 5. FX Risers and Drops (Sweep every 4 bars)
            if (isFxEnabled) {
                val timeInFourBars = t % (barDurationSec * 4.0)
                val riserStart = (barDurationSec * 4.0) - beatDurationSec
                if (timeInFourBars >= riserStart) {
                    val riserProgress = (timeInFourBars - riserStart) / beatDurationSec
                    val riserSweep = (rng.nextDouble() * 2.0 - 1.0) * riserProgress
                    sampleSum += riserSweep * 0.18 * fxVol
                }
            }

            // Master soft clipping & 16-bit integer quantization
            val clamped = sampleSum.coerceIn(-1.0, 1.0)
            val sampleShort = (clamped * 28000.0).toInt().toShort()

            pcmBytes[byteIndex++] = (sampleShort.toInt() and 0xFF).toByte()
            pcmBytes[byteIndex++] = ((sampleShort.toInt() shr 8) and 0xFF).toByte()
        }

        // Write WAV Header
        val totalDataLen = pcmBytes.size + 36
        val byteRate = sampleRate * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(totalDataLen)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk
            putShort(1) // Format = PCM
            putShort(1) // Mono
            putInt(sampleRate)
            putInt(byteRate)
            putShort(2) // BlockAlign
            putShort(16) // Bits per sample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(pcmBytes.size)
        }.array()

        FileOutputStream(audioFile).use { out ->
            out.write(header)
            out.write(pcmBytes)
            out.flush()
        }

        Log.i(TAG, "Synthesized Flow Music WAV (${audioFile.length()} bytes) at ${audioFile.absolutePath}")
        audioFile
    }

    /**
     * Generates a Flow-to-Video Synchronization Map for music videos.
     * Computes timecodes for beat drops, camera angle cuts, and visual effects
     * synchronized with the audio track.
     */
    fun generateVideoSyncTimeline(
        bpm: Int = 128,
        durationSeconds: Int = 60,
        genre: String = "Synthwave"
    ): List<VideoSyncMarker> {
        val markers = mutableListOf<VideoSyncMarker>()
        val beatDurationMs = (60_000.0 / bpm).toLong()
        val totalBeats = ((durationSeconds * 1000L) / beatDurationMs).toInt()

        val cameraMotions = listOf(
            "Cinematic Orbit 360",
            "Dynamic Drone Forward Push",
            "Low-Angle High-Speed Dolly",
            "Anamorphic Lens Tilt",
            "Glitch Strobe Freeze",
            "Top-Down Cyber Highway Sweep"
        )

        val lightingColors = listOf("#00F0FF", "#FFB703", "#E024C3", "#8B5CF6", "#10B981")
        val visualVfxList = listOf("Neon Waveform Pulse", "Cyber Grid Horizon Shift", "Particle Flare Shockwave", "Chromatic Distortion")

        var motionIndex = 0
        var vfxIndex = 0

        for (beat in 0 until totalBeats) {
            val timeMs = beat * beatDurationMs
            val barNumber = (beat / 4) + 1
            val beatInBar = (beat % 4) + 1

            // Key musical events: Bass Drops every 8 bars, Snare hits on 2 & 4, Major drops
            val isMajorDrop = barNumber % 8 == 1 && beatInBar == 1
            val isSceneCut = barNumber % 4 == 1 && beatInBar == 1
            val isSnare = beatInBar == 2 || beatInBar == 4

            val eventType = when {
                isMajorDrop -> "BASS_DROP"
                isSceneCut -> "SCENE_TRANSITION"
                isSnare -> "SNARE_CRACK"
                else -> "BEAT_PULSE"
            }

            if (isMajorDrop || isSceneCut || isSnare || beat % 2 == 0) {
                markers.add(
                    VideoSyncMarker(
                        timecodeMs = timeMs,
                        barNumber = barNumber,
                        beatNumber = beatInBar,
                        eventType = eventType,
                        cameraMotion = cameraMotions[motionIndex % cameraMotions.size],
                        lightingCueHex = lightingColors[barNumber % lightingColors.size],
                        visualVfx = visualVfxList[vfxIndex % visualVfxList.size]
                    )
                )
                if (isSceneCut) motionIndex++
                if (isMajorDrop) vfxIndex++
            }
        }

        return markers
    }

    /**
     * Generates structured AI Flow Lyrics and vocal cadence markers tailored for the selected genre.
     */
    fun generateFlowLyrics(
        prompt: String,
        genre: String,
        bpm: Int
    ): List<FlowLyricBar> {
        val topic = if (prompt.isNotBlank()) prompt.trim().take(34) else "Cyber Horizon"
        val cleanGenre = genre.ifBlank { "Electronic" }
        return listOf(
            FlowLyricBar(
                barNumber = 1,
                timecode = "00:00",
                section = "INTRO",
                lyrics = "Tuning into $topic at $bpm BPM / $cleanGenre frequencies rising in the glow",
                syllables = 14,
                flowVelocity = "Moderate (1/8 notes)",
                videoDirectorCue = "Establish $topic skyline • Slow crane descent"
            ),
            FlowLyricBar(
                barNumber = 2,
                timecode = "00:04",
                section = "INTRO BUILD",
                lyrics = "Signal locking onto \"$topic\" in the frame / Harmonic pulse accelerating through the rain",
                syllables = 16,
                flowVelocity = "Accelerating flow",
                videoDirectorCue = "Lighting sweep builds on $cleanGenre pulse"
            ),
            FlowLyricBar(
                barNumber = 3,
                timecode = "00:08",
                section = "VERSE 1",
                lyrics = "Driving through the rhythm of $topic tonight / Every downbeat carving trails of neon light",
                syllables = 15,
                flowVelocity = "Punchy Syncopated",
                videoDirectorCue = "Low dolly track • Beat-matched camera pan"
            ),
            FlowLyricBar(
                barNumber = 4,
                timecode = "00:12",
                section = "VERSE 1",
                lyrics = "Sub-bass heavy underneath the $cleanGenre mix / Turning raw imagination into sonic kinetics",
                syllables = 15,
                flowVelocity = "Staccato Bounce",
                videoDirectorCue = "Dynamic orbit • Speed ramp particles"
            ),
            FlowLyricBar(
                barNumber = 5,
                timecode = "00:16",
                section = "PRE-CHORUS",
                lyrics = "Tempo locked at $bpm, feel the pressure climb / $topic echoes echoing across the timeline",
                syllables = 16,
                flowVelocity = "Double-Time Cadence",
                videoDirectorCue = "Rapid cuts synchronized to snare hits"
            ),
            FlowLyricBar(
                barNumber = 6,
                timecode = "00:20",
                section = "CHORUS DROP",
                lyrics = "RELEASE THE SIGNAL! $topic comes alive! / $cleanGenre thunder keeping every beat in drive!",
                syllables = 16,
                flowVelocity = "High Energy Explosion",
                videoDirectorCue = "BASS DROP: Full-frame anamorphic shockwave"
            ),
            FlowLyricBar(
                barNumber = 7,
                timecode = "00:24",
                section = "HOOK",
                lyrics = "Floating through the chords of $topic unafraid / Zero gravity inside the melody we made",
                syllables = 16,
                flowVelocity = "Melodic Sing-Rap",
                videoDirectorCue = "Soaring aerial gimbal tracking shot"
            ),
            FlowLyricBar(
                barNumber = 8,
                timecode = "00:28",
                section = "OUTRO",
                lyrics = "Reverb trailing softly from the $topic crest / Leaving every $cleanGenre echo cleanly blessed",
                syllables = 15,
                flowVelocity = "Decelerating Drift",
                videoDirectorCue = "Slow tilt into horizon fade"
            )
        )
    }
}
