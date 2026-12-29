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
        ActivityScenario.launch<MainActivity>(launch).use {
            runBlocking { withTimeout(75000) { block() } }
        }
    }

    @Test fun spokenWebSocket() = device {
        try {
            val result = withTimeout(30000) { FirebaseAppCheck.getInstance().getAppCheckToken(false).await() }
            check(result.token.isNotBlank())
            report("Production App Check verified")
        } catch (e: Exception) {
            val causes = generateSequence<Throwable>(e) { it.cause }.take(6).toList()
            val msg = causes.joinToString(" ") { it.message.orEmpty() }
            val flags = listOf("403","401","429","400","attestation failed","invalid","package","key type","invalid_key","invalid_package","api_key","recaptcha","timeout","network","denied","too many","no appcheckprovider","not registered","service_disabled","blocked","not allowed","error getting app check token").filter { msg.contains(it,true) }
            report("App Check failure classes=${causes.map { it.javaClass.simpleName }} flags=$flags")
            error("App verification failed")
        }
        val audio = inst.context.assets.open("question.pcm").use { it.readBytes() }
        val config = liveGenerationConfig {
            responseModality = ResponseModality.AUDIO
            speechConfig = SpeechConfig(voice = Voice("Kore"))
            inputAudioTranscription = AudioTranscriptionConfig()
            outputAudioTranscription = AudioTranscriptionConfig()
        }
        for (model in listOf("gemini-3.8-live","gemini-4-live")) {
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
