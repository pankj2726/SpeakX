package com.example.voice

import android.media.*
import android.content.Intent
import com.example.BuildConfig
import com.google.firebase.appcheck.FirebaseAppCheck
import kotlinx.coroutines.tasks.await
import android.os.SystemClock.elapsedRealtime
import android.util.Log
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.example.MainActivity
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Test
import kotlin.math.sin

/** Explicit device tests only. No raw audio, transcripts, tokens or provider errors in reports. */
@OptIn(PublicPreviewAPI::class)
class LiveDeviceTest {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private fun report(s: String) { Log.i("SpeakXCheck", s) }
    private fun device(block: suspend () -> Unit) {
        check(InstrumentationRegistry.getArguments().getString("allowAudio") == "yes")
        val launch = Intent(inst.targetContext, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (BuildConfig.DEBUG) {
            val token = InstrumentationRegistry.getArguments().getString("appCheck")
            check(!token.isNullOrBlank()) { "Missing CI App Check token" }
            launch.putExtra("FIREBASE_APPCHECK_DEBUG_TOKEN", token)
        }
        ActivityScenario.launch<MainActivity>(launch).use {
            runBlocking { withTimeout(75000) { block() } }
        }
    }

    @Test fun appAttestation() = device {
        val provider = FirebaseAppCheck.getInstance()
        val ok = runCatching { withTimeout(15000) { provider.getAppCheckToken(false).await().token.isNotEmpty() } }.getOrDefault(false)
        report("App Check validToken=$ok debugBuild=${BuildConfig.DEBUG}")
        check(ok) { "Firebase App Check unavailable" }
    }

    @Test fun audioHardware() = device {
        val format = AudioFormat.ENCODING_PCM_16BIT
        val input = AudioFormat.CHANNEL_IN_MONO
        val output = AudioFormat.CHANNEL_OUT_MONO
        val min = AudioRecord.getMinBufferSize(16000, input, format)
        val outMin = AudioTrack.getMinBufferSize(24000, output, format)
        check(min > 0 && outMin > 0)
        val mic = AudioRecord(MediaRecorder.AudioSource.VOICE_COMMUNICATION, 16000, input, format, maxOf(min, 1280))
        val speaker = AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(24000).setChannelMask(output).setEncoding(format).build())
            .setBufferSizeInBytes(maxOf(outMin,4800)).setTransferMode(AudioTrack.MODE_STREAM).build()
        try {
            val samples = ShortArray(320)
            val tone = ShortArray(24000) { (850 * sin(it * 2 * Math.PI * 440 / 24000)).toInt().toShort() }
            repeat(2) { cycle -> coroutineScope {
                mic.startRecording()
                check(mic.recordingState == AudioRecord.RECORDSTATE_RECORDING)
                val start = elapsedRealtime()
                val write = async(Dispatchers.IO) {
                    val initial = speaker.playbackHeadPosition
                    val underruns = speaker.underrunCount
                    // Prime the stream and measure starvation before the final silent tail drains.
                    val prefill = minOf(1200, speaker.bufferSizeInFrames)
                    check(speaker.write(tone,0,prefill) == prefill)
                    speaker.play()
                    check(speaker.write(tone,prefill,tone.size-prefill)==tone.size-prefill)
                    val midStreamUnderruns = speaker.underrunCount-underruns
                    withTimeout(5000) { while (speaker.playbackHeadPosition-initial < tone.size) delay(10) }
                    report("speaker cycle=$cycle frames=${speaker.playbackHeadPosition-initial} ms=${elapsedRealtime()-start} midStreamUnderruns=$midStreamUnderruns includingDrain=${speaker.underrunCount-underruns} route=${speaker.routedDevice?.type}")
                    speaker.pause()
                }
                var n = 0
                var peak = 0f
                withTimeout(5000) {
                    while (n < 24000) {
                        ensureActive()
                        val read = mic.read(samples,0,samples.size)
                        check(read > 0)
                        peak = maxOf(peak,LiveAudio.level(samples, read))
                        n += read
                    }
                }
                report("mic cycle=$cycle samples=$n ms=${elapsedRealtime()-start} peakRms=$peak route=${mic.routedDevice?.type}")
                mic.stop()
                write.await()
            }
            }
        } finally {
            mic.release()
            speaker.release()
        }
    }

    @Test fun appWebSocket() = device {
        val voice = VoiceController(inst.targetContext, true)
        val start = elapsedRealtime()
        try {
            voice.startLiveCall("Kore","You teach English. Speak briefly.","Say hello in English now.", { _, _ -> })
            val state = withTimeout(30000) { voice.liveState.first { it !is LiveConnectionState.Connecting } }
            check(state == LiveConnectionState.Connected) { "Direct call failed" }
            check(voice.liveTransport.value=="Gemini Live")
            report("socket readyMs=${elapsedRealtime()-start}")
            withTimeout(20000) { voice.isAiSpeaking.first { it } }
            report("app playbackMs=${elapsedRealtime()-start}")
            voice.toggleLiveMute()
            delay(1000)
            check(voice.isLiveMuted.value && voice.micLevel.value == 0f)
            voice.toggleLiveMute()
            delay(500)
            check(!voice.isLiveMuted.value && voice.liveState.value==LiveConnectionState.Connected)
            voice.disconnectLive()
            check(voice.liveState.value==LiveConnectionState.Disconnected)
            report("app mute resume disconnect OK")
        } finally { voice.release() }
    }

    @Test fun spokenWebSocket() = device {
        val audio = inst.context.assets.open("question.pcm").use { it.readBytes() }
        val config = liveGenerationConfig {
            responseModality = ResponseModality.AUDIO
            speechConfig = SpeechConfig(voice = Voice("Kore"))
            inputAudioTranscription = AudioTranscriptionConfig()
            outputAudioTranscription = AudioTranscriptionConfig()
        }
        for (model in listOf("gemini-4-live","gemini-3.8-live")) {
            val start = elapsedRealtime()
            try {
                val session = withTimeout(12000) {
                    Firebase.ai(backend=GenerativeBackend.googleAI()).liveModel(modelName=model, generationConfig=config,
                        systemInstruction=content { text("Answer the spoken English question in one short sentence.") }).connect()
                }
                try {
                    report("$model connectedMs=${elapsedRealtime()-start}")
                    withTimeout(20000) {
                        val receive = async {
                            var bytes = 0
                            var chunks = 0
                            val transcript = StringBuilder()
                            var output = 0
                            session.receive().first { message ->
                                if (message !is LiveServerContent) return@first false
                                transcript.append(message.inputTranscription?.text.orEmpty())
                                output += message.outputTranscription?.text.orEmpty().length
                                message.content?.parts?.filterIsInstance<InlineDataPart>()?.forEach {
                                    if (it.mimeType.startsWith("audio/pcm")) {
                                        if (chunks++ == 0) report("$model firstPcmFromStartMs=${elapsedRealtime()-start}")
                                        bytes += it.inlineData.size
                                    }
                                }
                                bytes >= 4800 && chunks >= 2 && transcript.contains("water",true) && output > 0
                            }
                            report("$model verified speech transcript and reply chunks=$chunks pcmBytes=$bytes")
                        }
                        val stream = audio + ByteArray(48000)
                        for (i in stream.indices step 640) {
                            if (receive.isCompleted) break
                            session.sendAudioRealtime(InlineData(stream.copyOfRange(i,minOf(i+640,stream.size)), "audio/pcm;rate=16000"))
                            delay(20)
                        }
                        receive.await()
                    }
                    return@device
                } finally { runCatching { session.close() } }
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()
                val causes = generateSequence<Throwable>(e) { it.cause }.take(6).toList()
                val msg = causes.joinToString(" ") { it.message.orEmpty() }
                val flags = listOf("403","404","429","400","1008","1011","quota","billing","App Check","permission","not found","not supported","disabled","invalid","unauthenticated","timeout","network","unavailable","API key","denied").filter { msg.contains(it,true) }
                report("$model error=${causes.map { it.javaClass.simpleName }} flags=$flags")
            }
        }
        error("No live model passed spoken input and streamed output")
    }
}
