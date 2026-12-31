package com.example.data

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class ReaderLine(
    val en: String,
    val hi: String,
    val hinglish: String,
    val vocabWord: String,
    val meaningHi: String,
    val pronunciation: String,
    val inlineImageUrl: String = "",
    val inlineImageAlt: String = ""
)

data class StoryQuizContent(
    val question: String,
    val options: List<String>,
    val answerIndex: Int,
    val explanationHi: String = ""
)

data class JournalStory(
    val id: String,
    val title: String,
    val category: String,
    @DrawableRes val artRes: Int,
    val pastelHex: Long,
    val lines: List<ReaderLine>,
    val quizQuestion: String,
    val quizOptions: List<String>,
    val quizAnswerIndex: Int,
    val sourceUrl: String = "",
    val sourceLabel: String = "",
    val isWebArticle: Boolean = false,
    val imageUrl: String = ""
) {
    val pastelColor: Color get() = Color(pastelHex)
    val readMinutes: Int
        get() = maxOf(1, (lines.sumOf { it.en.split(Regex("\\s+")).size } + 179) / 180)
}

data class ReaderHighlight(
    val key: String,
    val storyId: String,
    val lineIndex: Int,
    val colorIndex: Int,
    val note: String,
    val sentence: String,
    val storyTitle: String,
    val translationHi: String = ""
)

/**
 * Free zero-key HTTPS EN -> HI sentence translator powered by MyMemory
 * (exact endpoint used in `SpeakX-Line-Art (1).html`), with in-memory caching.
 */
object JournalTranslator {
    private val cache = ConcurrentHashMap<String, String>()

    fun cacheHindi(text: String, hindi: String) { cache[text.trim()] = hindi }

    fun cached(text: String): String? = cache[text.trim()]

    // Keep each public translation request below the provider's byte limit.
    internal fun chunks(text: String): List<String> {
        val result = mutableListOf<String>()
        val part = StringBuilder()
        var bytes = 0
        for (word in text.trim().split(Regex("\\s+"))) {
            val size = word.toByteArray().size
            require(size <= 450)
            if (bytes + 1 + size > 450 && part.isNotEmpty()) {
                result.add(part.toString())
                part.clear()
                bytes = 0
            }
            if (part.isNotEmpty()) { part.append(' '); bytes++ }
            part.append(word)
            bytes += size
        }
        if (part.isNotEmpty()) result.add(part.toString())
        return result
    }

    suspend fun translateEnToHi(text: String): Result<String> = withContext(Dispatchers.IO) {
        val clean = text.trim()
        if (clean.isEmpty()) return@withContext Result.failure(IllegalArgumentException("Empty text"))
        cache[clean]?.let { return@withContext Result.success(it) }
        runCatching {
            val translated = chunks(clean).map {
                coroutineContext.ensureActive()
                requestChunk(it)
            }.joinToString(" ")
            cacheHindi(clean, translated)
            translated
        }
    }

    private fun requestChunk(clean: String): String {
        val encoded = URLEncoder.encode(clean, "UTF-8")
        val url = URL("https://api.mymemory.translated.net/get?langpair=en%7Chi&q=$encoded")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
        }
        try {
            val code = conn.responseCode
            check(code in 200..299) { "HTTP $code" }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)
            val status = json.optInt("responseStatus", 0)
            val translated = json.optJSONObject("responseData")?.optString("translatedText").orEmpty().trim()
            check(status == 200 && translated.isNotBlank()) { "Translation unavailable" }
            return translated
        } finally {
            conn.disconnect()
        }
    }
}

data class ReaderPreferences(
    val themeMode: String = "Paper",   // "Paper" | "Sepia" | "Night"
    val nightOverride: String? = null,
    val textSizeSp: Int = 21,          // 18 | 21 | 24 | 27
    val voiceSpeed: Float = 1.0f,      // 0.75 | 1.0 | 1.25
    val showTranslations: Boolean = false,
    val accent: String = "India",      // "India" | "UK" | "US"
    val tutorHelpAfterArticle: Boolean = true
)

/**
 * Built-in 6 original bilingual stories from `SpeakX-Line-Art (1).html` (`storiesX`).
 * Zero placeholder filler: full Hindi + Hinglish translations, key vocabulary, phonetic guides, and quick checks.
 */
object JournalStories {
    val all: List<JournalStory> = listOf(
        JournalStory(
            id = "story-first-interview",
            title = "My first interview at a glass-walled office",
            category = "Job interview",
            artRes = R.drawable.ill_ch_workplace_interviews_fluency,
            pastelHex = 0xFFD8E9F8,
            lines = listOf(
                ReaderLine("At 9:45 AM, Kabir stepped into a quiet reception lobby smelling of fresh coffee.", "सुबह 9:45 बजे कबीर ताज़ी कॉफ़ी की खुशबू वाले शांत रिसेप्शन लॉबी में पहुँचा।", "9:45 AM पर Kabir एक quiet reception lobby में आया।", "reception", "स्वागत कक्ष", "ri-SEP-shuhn"),
                ReaderLine("He smiled at the receptionist and said, “Good morning. I’m here for my scheduled interview with Ms. Rao.”", "उसने रिसेप्शनिस्ट की तरफ़ मुस्कुराते हुए कहा, “सुप्रभात। मैं सुश्री राव के साथ अपने निर्धारित इंटरव्यू के लिए आया हूँ।”", "उसने smile करके कहा, “Good morning. I’m here for my scheduled interview with Ms. Rao.”", "scheduled", "निर्धारित", "SKEJ-oold"),
                ReaderLine("“Welcome, Kabir. Please have a seat and I’ll let the hiring manager know you’ve arrived,” she replied warmly.", "“स्वागत है, कबीर। कृपया बैठिए, मैं हायरिंग मैनेजर को बता देती हूँ कि आप आ गए हैं,” उन्होंने गर्मजोशी से जवाब दिया।", "“Please have a seat, मैं hiring manager को inform कर देती हूँ,” उसने warmly reply किया।", "hiring manager", "भर्ती प्रबंधक", "HY-uh-ring MAN-ij-uh"),
                ReaderLine("Five minutes later, Meera Rao opened the meeting room door and offered a firm handshake.", "पाँच मिनट बाद मीरा राव ने मीटिंग रूम का दरवाज़ा खोला और पूरे आत्मविश्वास से हाथ मिलाया।", "Five minutes बाद Meera Rao ने door खोला और handshake किया।", "handshake", "हाथ मिलाना", "HAND-shayk"),
                ReaderLine("“Thank you for giving me this opportunity, Ms. Rao,” Kabir said politely before sitting down.", "“मुझे यह अवसर देने के लिए धन्यवाद, सुश्री राव,” कबीर ने बैठने से पहले विनम्रता से कहा।", "बैठने से पहले Kabir ने politely कहा, “Thank you for giving me this opportunity.”", "opportunity", "अवसर", "op-uh-TYOO-nuh-tee"),
                ReaderLine("Meera glanced at his résumé and asked, “Could you walk me through your previous experience?”", "मीरा ने उसके रिज़्यूमे पर नज़र डाली और पूछा, “क्या आप मुझे अपने पिछले अनुभव के बारे में बता सकते हैं?”", "Meera ने résumé देखते हुए पूछा, “Could you walk me through your previous experience?”", "walk me through", "क्रम से समझाना", "wawk mee throo"),
                ReaderLine("Kabir paused for a breath and described two college projects he had delivered ahead of deadline.", "कबीर ने साँस ली और अपने दो कॉलेज प्रोजेक्ट बताए जिन्हें उसने समय से पहले पूरा किया था।", "Kabir ने pause लिया और अपने दो projects बताए जो deadline से पहले complete हुए।", "deadline", "अंतिम समय-सीमा", "DED-lyne"),
                ReaderLine("“My strength is staying calm under pressure, and I’m actively working on delegating tasks earlier,” he added honestly.", "“मेरी ताक़त दबाव में शांत रहना है, और मैं काम जल्दी बाँटने की आदत सुधार रहा हूँ,” उसने ईमानदारी से कहा।", "उसने honestly कहा, “मेरी strength दबाव में calm रहना है, और मैं delegating पर काम कर रहा हूँ।”", "delegating", "काम सौंपना", "DEL-uh-gay-ting"),
                ReaderLine("Meera nodded approvingly and asked if Kabir had any questions about the team or culture.", "मीरा ने सहमति में सिर हिलाया और पूछा कि क्या कबीर के पास टीम या कार्य-संस्कृति को लेकर कोई सवाल है।", "Meera ने nod किया और पूछा कि क्या उसे team के बारे में कोई question पूछना है।", "approvingly", "सहमति व सराहना से", "uh-PROO-ving-lee"),
                ReaderLine("“Yes—how do new team members usually measure success during their first ninety days?” Kabir asked.", "“जी हाँ—नए सदस्य पहले नब्बे दिनों में अपनी सफलता को आमतौर पर कैसे मापते हैं?” कबीर ने पूछा।", "Kabir ने पूछा, “New team members पहले 90 days में success कैसे measure करते हैं?”", "measure", "मापना", "MEZH-uh"),
                ReaderLine("As the interview closed, Kabir smiled and said, “I’m looking forward to hearing from you.”", "इंटरव्यू समाप्त होने पर कबीर मुस्कुराया और बोला, “मुझे आपके जवाब का इंतज़ार रहेगा।”", "Interview close होते हुए उसने कहा, “I’m looking forward to hearing from you.”", "looking forward", "उत्सुकता से इंतज़ार करना", "LUK-ing FOR-wuhd"),
                ReaderLine("Walking back into the sunlight, he realised preparation turned nervousness into clear conversation.", "धूप में बाहर निकलते हुए उसने महसूस किया कि तैयारी ने घबराहट को स्पष्ट बातचीत में बदल दिया।", "बाहर आकर उसे realise हुआ कि preparation ने nervousness को clear conversation बना दिया।", "preparation", "तैयारी", "prep-uh-RAY-shuhn")
            ),
            quizQuestion = "What phrase did Kabir use to check in at reception?",
            quizOptions = listOf("I’m here for my scheduled interview.", "Show me the office immediately.", "Where is my salary slip?"),
            quizAnswerIndex = 0
        ),
        JournalStory(
            id = "story-devops-incident",
            title = "Ten minutes to fix a broken deployment",
            category = "DevOps & IT",
            artRes = R.drawable.ill_ch_modals_politeness,
            pastelHex = 0xFFE8DEF7,
            lines = listOf(
                ReaderLine("During the 10 AM daily stand-up, a red alert flashed across the CI/CD dashboard.", "सुबह 10 बजे के डेली स्टैंड-अप में CI/CD डैशबोर्ड पर लाल अलर्ट चमक उठा।", "10 AM daily stand-up में CI/CD dashboard पर एक red alert आया।", "deployment", "सॉफ़्टवेयर को लाइव करना", "dih-PLOY-muhnt"),
                ReaderLine("“The deployment failed during the build stage,” said Dev, sharing his terminal screen.", "“बिल्ड चरण के दौरान डिप्लॉयमेंट फ़ेल हो गया,” देव ने अपनी टर्मिनल स्क्रीन साझा करते हुए कहा।", "Dev ने screen share करके कहा, “The deployment failed during the build stage.”", "build stage", "निर्माण चरण", "bild stayj"),
                ReaderLine("A few customers were already reporting slower responses from the cloud API.", "कुछ ग्राहक पहले ही क्लाउड API के धीमे रिस्पॉन्स की शिकायत कर रहे थे।", "कुछ users cloud API के slow response की report कर रहे थे।", "cloud", "क्लाउड सर्वर सेवा", "klowd"),
                ReaderLine("“Could you check the production logs right now, Nisha?” asked Arjun, the operations lead.", "“निशा, क्या तुम अभी प्रोडक्शन लॉग्स जाँच सकती हो?” ऑपरेशंस लीड अर्जुन ने पूछा।", "Arjun ने पूछा, “Could you check the production logs right now, Nisha?”", "production logs", "लाइव सर्वर रिकॉर्ड", "pruh-DUK-shuhn logz"),
                ReaderLine("Nisha scrolled through the trace lines and spotted a missing environment variable.", "निशा ने ट्रेस लाइन्स देखीं और एक गायब एनवायरनमेंट वेरिएबल पकड़ लिया।", "Nisha ने logs देखे और एक missing environment variable spot किया।", "variable", "बदलने वाला मान / सेटिंग", "VAIR-ee-uh-buhl"),
                ReaderLine("“Users are seeing 502 errors—we need to roll back the latest release first,” Arjun decided calmly.", "“यूज़र्स को 502 एरर दिख रहे हैं—हमें पहले लेटेस्ट रिलीज़ को रोल बैक करना होगा,” अर्जुन ने शांति से निर्णय लिया।", "Arjun ने calmly कहा, “We need to roll back the latest release first.”", "roll back", "पिछले सुरक्षित संस्करण पर लौटना", "rohl bak"),
                ReaderLine("Within two minutes, traffic returned to the previous healthy container without downtime.", "दो मिनट के भीतर बिना डाउनटाइम के ट्रैफ़िक पिछले सही कंटेनर पर लौट आया।", "Two minutes में traffic healthy container पर वापस आ गया।", "downtime", "सेवा बंद रहने का समय", "DOWN-tyme"),
                ReaderLine("Dev restored the config secret, reran the checks, and watched every integration test turn green.", "देव ने कॉन्फ़िग सीक्रेट जोड़ा, चेक दोबारा चलाए और सभी इंटीग्रेशन टेस्ट हरे होते देखे।", "Dev ने config fix किया और सारे integration tests green हो गए।", "integration", "आपसी जोड़ / एकीकरण", "in-tuh-GRAY-shuhn"),
                ReaderLine("“The pipeline is running successfully now, and monitoring latency looks stable,” Nisha reported.", "“पाइपलाइन अब सफलतापूर्वक चल रही है और मॉनिटरिंग लेटेंसी स्थिर है,” निशा ने बताया।", "Nisha बोली, “The pipeline is running successfully now, latency stable है।”", "monitoring", "लगातार निगरानी", "MON-ih-tuh-ring"),
                ReaderLine("“Great teamwork. Let’s investigate the root cause of the issue in our post-incident review,” said Arjun.", "“बढ़िया टीमवर्क। आइए पोस्ट-इंसिडेंट समीक्षा में समस्या की असली जड़ की जाँच करें,” अर्जुन ने कहा।", "Arjun ने कहा, “Let’s investigate the root cause of the issue.”", "root cause", "मूल कारण", "root kawz"),
                ReaderLine("Nobody blamed each other—they added an automated pre-deploy check so the mistake would not return.", "किसी ने एक-दूसरे को दोष नहीं दिया—उन्होंने एक ऑटोमेटेड चेक जोड़ा ताकि गलती दोबारा न हो।", "किसी ने blame नहीं किया—team ने एक automated pre-deploy check add कर दिया।", "automated", "स्वचालित", "AW-tuh-may-tid")
            ),
            quizQuestion = "Why did the team roll back the release first?",
            quizOptions = listOf("To stop 502 errors quickly for users", "To delete all production logs", "To cancel the daily stand-up"),
            quizAnswerIndex = 0
        ),
        JournalStory(
            id = "story-airport-delay",
            title = "Calm English during a delayed flight",
            category = "Travel",
            artRes = R.drawable.ill_c11_l3,
            pastelHex = 0xFFFFEFBB,
            lines = listOf(
                ReaderLine("Rain tapped the tall windows of Gate 14 as the departure board turned amber with “Delayed”.", "गेट 14 की ऊँची खिड़कियों पर बारिश पड़ रही थी और बोर्ड पर पीले अक्षरों में “Delayed” आ गया।", "Gate 14 के board पर अचानक “Delayed” flash हुआ।", "delayed", "विलंबित / देर से", "dih-LAYD"),
                ReaderLine("Passengers rushed to the counter, all speaking at once and growing frustrated.", "यात्री काउंटर की ओर भागे और एक साथ बोलते हुए परेशान होने लगे।", "सभी passengers frustrate होकर counter पर बोल रहे थे।", "frustrated", "परेशान / झुंझलाया हुआ", "FRUS-tray-tid"),
                ReaderLine("Riya waited her turn, breathed steadily, and smiled at the tired airline agent.", "रिया ने अपनी बारी का इंतज़ार किया, गहरी साँस ली और थके हुए एजेंट की तरफ़ मुस्कुराई।", "Riya ने अपनी turn wait की और agent की तरफ़ smile किया।", "turn", "बारी", "turn"),
                ReaderLine("“Excuse me, I have a connecting flight in Mumbai. Could you tell me if I’ll still make it?” she asked.", "“माफ़ कीजिए, मुंबई से मेरी कनेक्टिंग फ़्लाइट है। क्या आप बता सकते हैं कि मैं समय पर पहुँच पाऊँगी?” उसने पूछा।", "उसने politely पूछा, “मेरी connecting flight है, क्या मैं time पर catch कर पाऊँगी?”", "connecting flight", "आगे की जुड़ी उड़ान", "kuh-NEK-ting flyte"),
                ReaderLine("The agent checked the screen carefully. “The delay is forty minutes, so your connection looks tight.”", "एजेंट ने स्क्रीन जाँची और कहा, “देरी चालीस मिनट की है, इसलिए आपकी अगली फ़्लाइट छूटना संभव है।”", "Agent बोला, “40 minutes का delay है, connection थोड़ा tight लग रहा है।”", "tight", "कम समय वाला", "tyte"),
                ReaderLine("“Is there any chance you could move me to the next available flight as a backup?” Riya requested.", "“क्या आप बैकअप के तौर पर मुझे अगली उपलब्ध फ़्लाइट में शिफ़्ट कर सकते हैं?” रिया ने अनुरोध किया।", "Riya ने पूछा, “क्या आप मुझे backup में next available flight पर move कर सकते हैं?”", "available", "उपलब्ध", "uh-VAY-luh-buhl"),
                ReaderLine("Appreciating her calm tone, the agent rebooked her window seat free of charge within seconds.", "उसके शांत लहजे से खुश होकर एजेंट ने बिना शुल्क के कुछ ही पलों में नई विंडो सीट बुक कर दी।", "उसकी calm tone देखकर agent ने free में new seat book कर दी।", "rebooked", "दोबारा बुक किया", "ree-BUKT"),
                ReaderLine("“Here is your updated boarding pass and a meal voucher for the lounge,” he handed her kindly.", "“यह रहा आपका नया बोर्डिंग पास और लाउंज के लिए भोजन कूपन,” उसने आदर से दिया।", "“यह रहा आपका updated boarding pass और meal voucher।”", "boarding pass", "विमान में चढ़ने का टिकट", "BOR-ding pas"),
                ReaderLine("“Thank you so much for sorting this out so quickly,” Riya said sincerely.", "“इतनी जल्दी यह समस्या सुलझाने के लिए आपका बहुत धन्यवाद,” रिया ने दिल से कहा।", "Riya ने कहा, “Thank you so much for sorting this out so quickly.”", "sorting out", "सुलझाना", "SOR-ting owt"),
                ReaderLine("Polite questions didn’t stop the rain, but they turned a stressful evening into an easy journey.", "विनम्र सवालों ने बारिश तो नहीं रोकी, पर एक तनावपूर्ण शाम को आसान सफ़र में बदल दिया।", "Polite questions ने stressful evening को smooth journey बना दिया।", "stressful", "तनावपूर्ण", "STRES-fuhl")
            ),
            quizQuestion = "What helped Riya get rebooked quickly?",
            quizOptions = listOf("Shouting at the counter", "Staying calm and asking a polite backup question", "Walking away from Gate 14"),
            quizAnswerIndex = 1
        ),
        JournalStory(
            id = "story-doctor-visit",
            title = "Describing symptoms clearly at the clinic",
            category = "Health & Life",
            artRes = R.drawable.ill_lib_listening,
            pastelHex = 0xFFD8EEE8,
            lines = listOf(
                ReaderLine("Vikram sat inside the bright clinic room, holding the notes he had typed on his phone.", "विक्रम रोशन क्लिनिक के कमरे में बैठा था और फ़ोन में लिखे अपने नोट्स देख रहा था।", "Vikram clinic room में बैठकर phone पर लिखे notes देख रहा था।", "clinic", "चिकित्सालय / क्लिनिक", "KLIN-ik"),
                ReaderLine("“Good afternoon, Vikram. What brings you in today?” Dr. Nair asked gently.", "“नमस्कार, विक्रम। आज कैसे आना हुआ?” डॉ. नायर ने विनम्रता से पूछा।", "Dr. Nair ने पूछा, “Good afternoon, आज क्या problem है?”", "symptoms", "लक्षण", "SIMP-tuhmz"),
                ReaderLine("“I’ve had a mild fever and a sore throat since Tuesday morning,” Vikram answered clearly.", "“मंगलवार सुबह से मुझे हल्का बुख़ार और गले में खराश है,” विक्रम ने साफ़ बताया।", "उसने clearly बताया, “Tuesday से मुझे mild fever और sore throat है।”", "sore throat", "गले में खराश/दर्द", "sor throht"),
                ReaderLine("“Have you noticed any cough, headache, or fatigue along with it?” the doctor followed up.", "“क्या इसके साथ खाँसी, सिरदर्द या थकान भी महसूस हो रही है?” डॉक्टर ने पूछा।", "Doctor ने पूछा, “क्या इसके साथ cough, headache, या fatigue है?”", "fatigue", "अधिक थकान", "fuh-TEEG"),
                ReaderLine("“A slight headache at night, and I feel tired after climbing the stairs.”", "“रात में हल्का सिरदर्द होता है और सीढ़ियाँ चढ़ने के बाद थकान लगती है।”", "“रात में slight headache है और stairs चढ़ने के बाद tired feel होता है।”", "slight", "हल्का / थोड़ा", "slyte"),
                ReaderLine("Dr. Nair listened to his breathing and checked his temperature before writing the prescription.", "डॉ. नायर ने उसकी साँसें सुनीं और बुख़ार जाँचने के बाद दवा की पर्ची लिखी।", "Dr. Nair ने check-up करके prescription लिखी।", "prescription", "दवा की पर्ची", "pri-SKRIP-shuhn"),
                ReaderLine("“It looks like a viral infection. Should I take this tablet before or after meals?” Vikram asked.", "“यह वायरल संक्रमण लगता है। क्या मुझे यह गोली खाने से पहले लेनी चाहिए या बाद में?” विक्रम ने पूछा।", "Vikram ने पूछा, “Should I take this tablet before or after meals?”", "viral", "वायरस से जुड़ा", "VY-ruhl"),
                ReaderLine("“Take it twice a day after food, and drink plenty of warm water,” Dr. Nair advised.", "“इसे दिन में दो बार खाना खाने के बाद लें और खूब गुनगुना पानी पिएँ,” डॉक्टर ने सलाह दी।", "“इसे दिन में दो बार खाना खाने के बाद लेना और warm water पीना।”", "plenty", "भरपूर / पर्याप्त", "PLEN-tee"),
                ReaderLine("“Thank you, Doctor. When should I come back if the fever doesn’t go down?”", "“धन्यवाद, डॉक्टर। अगर बुख़ार कम न हो तो मुझे कब दोबारा आना चाहिए?”", "“अगर fever कम न हो तो मुझे वापस कब दिखाना चाहिए?”", "go down", "कम होना", "goh down"),
                ReaderLine("“If you still feel unwell on Friday, drop by for a quick follow-up.”", "“अगर शुक्रवार को भी तबीयत ठीक न लगे, तो फ़ॉलो-अप के लिए ज़रूर आ जाना।”", "“Friday तक ठीक न लगे तो follow-up के लिए आ जाना।”", "follow-up", "दोबारा जाँच", "FOL-oh-up")
            ),
            quizQuestion = "When should Vikram take the prescribed tablet?",
            quizOptions = listOf("Twice a day after food", "Only once before sleeping", "Before breakfast only"),
            quizAnswerIndex = 0
        ),
        JournalStory(
            id = "story-cafe-order",
            title = "Ordering naturally at a busy neighbourhood café",
            category = "Everyday English",
            artRes = R.drawable.ill_ch_speaking_pronunciation,
            pastelHex = 0xFFFAE1D6,
            lines = listOf(
                ReaderLine("The tiny café near the metro station buzzed with students typing on laptops.", "मेट्रो स्टेशन के पास का छोटा कैफ़े लैपटॉप पर काम कर रहे छात्रों से गुलज़ार था।", "Metro station के पास का café students से भरा था।", "buzzed", "चहल-पहल से भरा होना", "buzd"),
                ReaderLine("“Hi there! What can I get started for you today?” asked the barista with a smile.", "“नमस्ते! आज आपके लिए क्या बनाऊँ?” बरिस्ता ने मुस्कुराते हुए पूछा।", "Barista ने smile करके पूछा, “What can I get started for you today?”", "barista", "कॉफ़ी बनाने वाला", "buh-REE-stuh"),
                ReaderLine("“Could I please have a medium iced latte with less sugar?” Ananya ordered smoothly.", "“क्या मुझे कम चीनी के साथ एक मीडियम आइस्ड लाटे मिल सकती है?” अनन्या ने सहजता से ऑर्डर दिया।", "Ananya बोली, “Could I please have a medium iced latte with less sugar?”", "medium", "मध्यम आकार", "MEE-dee-uhm"),
                ReaderLine("“Sure thing! Would you like to pair that with a toasted sandwich or a croissant?”", "“बिल्कुल! क्या इसके साथ टोस्टेड सैंडविच या क्रोइसैन लेना पसंद करेंगी?”", "“इसके साथ toasted sandwich लोगी या croissant?”", "pair", "साथ में लेना", "pair"),
                ReaderLine("“Actually, I’ll stick with just the coffee—is the Wi-Fi password on the receipt?”", "“वैसे मैं सिर्फ़ कॉफ़ी ही लूँगी—क्या रसीद पर वाई-फ़ाई का पासवर्ड लिखा है?”", "“मैं सिर्फ़ coffee लूँगी—क्या receipt पर Wi-Fi password है?”", "receipt", "रसीद (साइलेंट ‘p’)", "ri-SEET"),
                ReaderLine("“Yes, it’s printed right at the bottom. Can I grab a name for the cup?”", "“जी, वह नीचे छपा हुआ है। कप पर लिखने के लिए आपका नाम जान सकता हूँ?”", "“हाँ, bottom पर printed है। Cup पर कौन-सा name लिखूँ?”", "printed", "छपा हुआ", "PRIN-tid"),
                ReaderLine("“It’s Ananya—and could I pay by UPI?” she asked while unlocking her phone.", "“अनन्या—और क्या मैं UPI से भुगतान कर सकती हूँ?” उसने फ़ोन अनलॉक करते हुए पूछा।", "“मेरा name Ananya है—क्या UPI से pay कर सकती हूँ?”", "unlocking", "फ़ोन खोलना", "un-LOK-ing"),
                ReaderLine("“Of course, just scan the QR code beside the register. Your drink will be ready in two minutes.”", "“बिल्कुल, काउंटर के पास वाला QR कोड स्कैन कर लीजिए। दो मिनट में आपकी कॉफ़ी तैयार होगी।”", "“QR code scan कर लीजिए, two minutes में coffee ready हो जाएगी।”", "beside", "बगल में", "bih-SYDE"),
                ReaderLine("When her name was called, Ananya checked the cup and said, “Thanks, that looks perfect.”", "नाम पुकारे जाने पर अनन्या ने कप लिया और कहा, “धन्यवाद, यह बिल्कुल बढ़िया है।”", "उसने coffee लेकर कहा, “Thanks, that looks perfect.”", "perfect", "बिल्कुल सही / बढ़िया", "PUR-fikt"),
                ReaderLine("Small polite phrases made an everyday five-minute errand feel effortless in English.", "छोटे विनम्र वाक्यों ने पाँच मिनट के रोज़मर्रा के काम को अंग्रेज़ी में बेहद आसान बना दिया।", "Small polite phrases ने everyday errand को effortless बना दिया।", "effortless", "बिना कठिन प्रयास के", "EF-uht-lis")
            ),
            quizQuestion = "What silent-letter word appeared in the café story?",
            quizOptions = listOf("Receipt", "Coffee", "Sugar"),
            quizAnswerIndex = 0
        ),
        JournalStory(
            id = "story-ask-help",
            title = "A better way to ask a teammate for help",
            category = "At work",
            artRes = R.drawable.ill_ch_workplace_interviews_fluency,
            pastelHex = 0xFFD8E9F8,
            lines = listOf(
                ReaderLine("At 4 PM, Asha stared at the last chart in her quarterly sales deck.", "शाम 4 बजे आशा अपनी तिमाही बिक्री प्रेज़ेंटेशन के आखिरी चार्ट को देख रही थी।", "4 PM पर Asha अपनी presentation के last chart पर अटक गई।", "quarterly", "तिमाही", "KWOR-tuh-lee"),
                ReaderLine("The totals did not match the spreadsheet, and the client call started at 10 AM tomorrow.", "कुल आँकड़े स्प्रेडशीट से मेल नहीं खा रहे थे और कल सुबह 10 बजे क्लाइंट कॉल थी।", "Totals spreadsheet से match नहीं हो रहे थे।", "match", "मेल खाना", "mach"),
                ReaderLine("At first she typed, “Hi Rohan, can you help me? It’s urgent.”", "पहले उसने टाइप किया, “हाय रोहन, क्या तुम मेरी मदद कर सकते हो? बहुत ज़रूरी है।”", "पहले उसने लिखा, “Can you help me? It’s urgent.”", "urgent", "अति आवश्यक", "UR-juhnt"),
                ReaderLine("Then she paused, deleted the message, and rewrote it with context and a clear ask.", "फिर वह रुकी, संदेश हटाया और साफ़ संदर्भ व अनुरोध के साथ दोबारा लिखा।", "फिर उसने message delete किया और clear context के साथ rewrite किया।", "context", "संदर्भ / पृष्ठभूमि", "KON-tekst"),
                ReaderLine("“Hi Rohan, slide 8 shows ₹12 lakh while Sheet B says ₹14 lakh. Could you verify which filter we used before 5:30 PM?”", "“हाय रोहन, स्लाइड 8 पर ₹12 लाख दिख रहे हैं जबकि शीट B में ₹14 लाख। क्या आप 5:30 से पहले फ़िल्टर जाँच सकते हैं?”", "“Slide 8 और Sheet B में mismatch है—5:30 से पहले filter verify कर सकते हो?”", "verify", "सत्यापित करना / जाँचना", "VER-ih-fy"),
                ReaderLine("Two minutes later, Rohan replied, “Good catch! Sheet B included last month’s cancelled orders. I’ve updated it.”", "दो मिनट बाद रोहन ने जवाब दिया, “बढ़िया पकड़ा! शीट B में पिछले महीने के रद्द ऑर्डर शामिल थे। मैंने सुधार दिया है।”", "Rohan ने reply किया, “Good catch! Cancelled orders include हो गए थे, अब fix कर दिया।”", "included", "शामिल किया गया", "in-KLOO-did"),
                ReaderLine("“That saved our presentation—thank you for turning it around so fast!” Asha wrote back.", "“इससे हमारी प्रेज़ेंटेशन बच गई—इतनी जल्दी ठीक करने के लिए धन्यवाद!” आशा ने लिखा।", "Asha ने लिखा, “Thank you for turning it around so fast!”", "turning around", "तेज़ी से पूरा करना", "TUR-ning uh-ROWND"),
                ReaderLine("Clear requests respect everyone’s time and earn faster answers at work.", "स्पष्ट अनुरोध सभी के समय का सम्मान करते हैं और काम पर जल्दी जवाब दिलाते हैं।", "Clear requests से workplace पर faster answers मिलते हैं।", "respect", "सम्मान करना", "ri-SPEKT")
            ),
            quizQuestion = "What made Asha’s second message more effective?",
            quizOptions = listOf("It included the exact slide, numbers, and time", "It only said the word urgent", "It used no numbers at all"),
            quizAnswerIndex = 0
        ),
        JournalStory(
            id = "story-flatmate-talk",
            title = "Solving a noisy evening politely with a flatmate",
            category = "Relationships",
            artRes = R.drawable.ill_ch_idioms_slangs_expressions,
            pastelHex = 0xFFF6DFE9,
            lines = listOf(
                ReaderLine("Three nights in a row, loud video calls drifted through the thin wall until midnight.", "लगातार तीन रातों से पतली दीवार के उस पार से आधी रात तक तेज़ वीडियो कॉल की आवाज़ आती रही।", "तीन रात से wall के पार से loud video calls आ रही थीं।", "drifted", "धीरे-धीरे पहुँचना", "DRIF-tid"),
                ReaderLine("Karan felt exhausted before his morning shift, yet he did not want an awkward argument.", "सुबह की शिफ़्ट से पहले करण थका हुआ था, लेकिन वह अजीब बहस नहीं चाहता था।", "Karan tired था लेकिन argument avoid करना चाहता था।", "argument", "बहस / झगड़ा", "AR-gyoo-muhnt"),
                ReaderLine("Over evening chai, he began softly: “Hey Sameer, do you have a minute to chat?”", "शाम की चाय पर उसने धीरे से शुरुआत की, “अरे समीर, क्या तुम्हारे पास बात करने के लिए एक मिनट है?”", "शाम को चाय पर उसने कहा, “Hey Sameer, do you have a minute?”", "softly", "नरमी से", "SOFT-lee"),
                ReaderLine("“Sure, brother. Everything okay?” Sameer asked, putting down his phone.", "“बिल्कुल भाई, सब ठीक है?” समीर ने फ़ोन नीचे रखकर पूछा।", "Sameer बोला, “Sure, everything okay?”", "brother", "भाई (आत्मीय संबोधन)", "BRUH-thuh"),
                ReaderLine("“I know your family calls are important. Lately the volume has kept me awake past 11, and I have early shifts.”", "“मैं जानता हूँ तुम्हारी परिवार वाली कॉल ज़रूरी हैं। हाल ही में 11 बजे के बाद आवाज़ से मेरी नींद खुल रही है।”", "“Family calls ज़रूरी हैं, पर 11 PM के बाद volume से नींद disturb हो रही है।”", "awake", "जागता हुआ", "uh-WAYK"),
                ReaderLine("Sameer looked genuinely surprised. “Oh, I had no idea! I’ll switch to earphones and use the balcony after 10:30.”", "समीर सच में हैरान रह गया। “अरे, मुझे पता ही नहीं था! मैं ईयरफ़ोन लगा लूँगा और 10:30 के बाद बालकनी में बात करूँगा।”", "Sameer बोला, “Oh, I had no idea! 10:30 के बाद earphones और balcony use करूँगा।”", "genuinely", "सचमुच / ईमानदारी से", "JEN-yoo-in-lee"),
                ReaderLine("“I really appreciate that—thanks for being so understanding,” Karan smiled in relief.", "“मुझे यह बहुत अच्छा लगा—इतना समझने के लिए धन्यवाद,” करण ने राहत से मुस्कुराकर कहा।", "Karan ने relief से कहा, “Thanks for being so understanding.”", "understanding", "समझदार और सहयोगी", "un-duh-STAN-ding"),
                ReaderLine("Speaking honestly without blaming protected both his sleep and their friendship.", "बिना दोष लगाए ईमानदारी से बोलने से उसकी नींद भी बच गई और दोस्ती भी।", "Honest calm talk ने sleep और friendship दोनों save कर लिए।", "honestly", "ईमानदारी से", "ON-ist-lee")
            ),
            quizQuestion = "What compromise did Sameer offer?",
            quizOptions = listOf("Using earphones and the balcony after 10:30", "Moving out immediately", "Stopping all family calls forever"),
            quizAnswerIndex = 0
        ),
        JournalStory(
            id = "story-book-train",
            title = "The book that travelled by train to Jaipur",
            category = "Short stories",
            artRes = R.drawable.ill_lib_books,
            pastelHex = 0xFFFFEFBB,
            lines = listOf(
                ReaderLine("On the overnight train to Jaipur, I noticed a cloth-bound paperback resting on the empty berth beside me.", "जयपुर की रात वाली ट्रेन में मैंने अपनी बगल वाली खाली बर्थ पर एक कपड़े की जिल्द वाली किताब देखी।", "Jaipur की train में empty berth पर एक paperback book रखी थी।", "berth", "ट्रेन की सोने की सीट", "burth"),
                ReaderLine("Inside the cover, someone had taped a handwritten card: “Read a chapter and pass me along.”", "कवर के अंदर किसी ने हाथ से लिखा कार्ड चिपकाया था: “एक अध्याय पढ़ो और मुझे आगे बढ़ा दो।”", "Cover के अंदर handwritten note था: “Read a chapter and pass me along.”", "handwritten", "हाथ से लिखा हुआ", "hand-RIT-uhn"),
                ReaderLine("The conductor smiled as he checked my ticket. “Ah, that’s one of the wandering books.”", "मेरा टिकट जाँचते हुए टीटी ने मुस्कुराकर कहा, “अरे, यह तो सफ़र करने वाली किताबों में से एक है।”", "Ticket checker smile करके बोला, “यह एक wandering book है।”", "wandering", "घूमने / भटकने वाली", "WON-duh-ring"),
                ReaderLine("“Have you seen others like this?” I asked, intrigued by the rows of dates and cities.", "“क्या आपने ऐसी और किताबें देखी हैं?” मैंने तारीख़ों और शहरों की कतारें देखकर जिज्ञासा से पूछा।", "मैंने curiosity से पूछा, “क्या आपने ऐसी और books देखी हैं?”", "intrigued", "उत्सुक और आकर्षित", "in-TREEGD"),
                ReaderLine("“One began in Kochi last winter and turned up in Shimla six months later,” he chuckled.", "“पिछली सर्दियों में एक कोच्चि से शुरू हुई थी और छह महीने बाद शिमला में मिली,” वे हँसकर बोले।", "“एक book Kochi से चलकर six months में Shimla पहुँच गई थी।”", "turned up", "अचानक मिल जाना", "turnd up"),
                ReaderLine("Before stepping down at Jaipur, I added my name, the date, and one short line about the ending.", "जयपुर में उतरने से पहले मैंने अपना नाम, तारीख़ और कहानी के अंत पर एक छोटी लाइन लिख दी।", "Jaipur में मैंने अपना name, date और एक line लिख दी।", "stepping down", "उतरना", "STEP-ing down"),
                ReaderLine("A week later, I left my own favourite novel on a Delhi metro bench with the exact same note.", "एक हफ़्ते बाद मैंने अपना पसंदीदा उपन्यास भी दिल्ली मेट्रो की बेंच पर उसी पर्ची के साथ छोड़ दिया।", "Next week मैंने अपना favourite novel metro bench पर उसी note के साथ छोड़ दिया।", "novel", "उपन्यास", "NOV-uhl"),
                ReaderLine("Stories grow richer every time they are shared with a stranger.", "जब कहानियाँ किसी अजनबी से साझा की जाती हैं, तो वे और भी समृद्ध हो जाती हैं।", "Stories share करने से और भी rich हो जाती हैं।", "stranger", "अजनबी", "STRAYN-juh")
            ),
            quizQuestion = "What instruction was written inside the book cover?",
            quizOptions = listOf("Read a chapter and pass me along.", "Return it to the station office.", "Sell it at Jaipur market."),
            quizAnswerIndex = 0
        )
    )

    /** Rotates stories so pulling to refresh surfaces genuinely unseen stories first. */
    fun rotateStories(
        stories: List<JournalStory>,
        seenIds: Set<String>
    ): List<JournalStory> {
        if (stories.size <= 1) return stories
        val unseen = stories.filterNot { it.id in seenIds }
        val seen = stories.filter { it.id in seenIds }
        return if (unseen.isNotEmpty()) unseen.shuffled() + seen else stories.shuffled()
    }

    fun byId(id: String): JournalStory? = all.firstOrNull { it.id == id }

    /** Converts a live `BlogPost` + optional extracted `ArticleContent` (hero + inline media) into a `JournalStory`. */
    fun fromBlogPost(post: BlogPost, content: ArticleContent): JournalStory {
        val lines = mutableListOf<ReaderLine>()
        var pendingImg = ""
        var pendingAlt = ""
        for (block in content.blocks) {
            if (block.imageUrl.isNotBlank()) {
                if (lines.isNotEmpty() && lines.last().inlineImageUrl.isBlank()) {
                    val last = lines.removeAt(lines.lastIndex)
                    lines.add(last.copy(inlineImageUrl = block.imageUrl, inlineImageAlt = block.alt))
                } else {
                    pendingImg = block.imageUrl
                    pendingAlt = block.alt
                }
            } else if (block.text.isNotBlank()) {
                val text = block.text.trim()
                val word = Regex("[A-Za-z]{5,}").find(text)?.value
                    ?: text.split(Regex("\\s+")).firstOrNull().orEmpty().trim(',', '.', '!', '?')
                lines.add(
                    ReaderLine(
                        en = text,
                        hi = "",
                        hinglish = "",
                        vocabWord = word,
                        meaningHi = "",
                        pronunciation = "",
                        inlineImageUrl = pendingImg,
                        inlineImageAlt = pendingAlt
                    )
                )
                pendingImg = ""
                pendingAlt = ""
            }
        }
        val finalLines = lines.ifEmpty {
            listOf(
                ReaderLine(
                    en = post.excerpt.ifBlank { post.title },
                    hi = "",
                    hinglish = "",
                    vocabWord = Regex("[A-Za-z]{5,}").find(post.excerpt)?.value.orEmpty(),
                    meaningHi = "",
                    pronunciation = ""
                )
            )
        }
        val artFallback = when ((post.topic.hashCode() and 0x7FFFFFFF) % 6) {
            0 -> R.drawable.ill_ch_workplace_interviews_fluency
            1 -> R.drawable.ill_lib_books
            2 -> R.drawable.ill_lib_listening
            3 -> R.drawable.ill_lib_dictionary
            4 -> R.drawable.ill_prof_learning_preferences
            else -> R.drawable.ill_game_speaking_challenge
        }
        return JournalStory(
            id = "web-${post.id}",
            title = post.title,
            category = post.platform.ifBlank { post.topic },
            artRes = artFallback,
            pastelHex = listOf(0xFFFFE6A8, 0xFFDCEDFC, 0xFFFBDACE, 0xFFD8F0E3, 0xFFEAE2FD)[(post.id.hashCode() and 0x7FFFFFFF) % 5],
            lines = finalLines,
            quizQuestion = "",
            quizOptions = emptyList(),
            quizAnswerIndex = 0,
            sourceUrl = post.url,
            sourceLabel = post.platform.ifBlank { post.author },
            isWebArticle = true,
            imageUrl = content.heroImageUrl.ifBlank { post.bannerUrl }
        )
    }

    /** Backward-compatible overload accepting plain extracted paragraphs. */
    fun fromBlogPost(post: BlogPost, paragraphs: List<String>? = null): JournalStory {
        val blocks = (paragraphs?.takeIf { it.isNotEmpty() }
            ?: post.body.split("\n\n").filter { it.isNotBlank() }
            .ifEmpty { listOf(post.excerpt.ifBlank { post.title }) })
            .map { ArticleBlock(text = it) }
        return fromBlogPost(post, ArticleContent(heroImageUrl = post.bannerUrl, blocks = blocks))
    }
}

/** Persistent SharedPreferences store for the Reading Studio & Journal preferences. */
class JournalReaderStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    // Save a reading snapshot for web articles, books, and Gemini-generated stories.
    fun keep(story: JournalStory) {
        if (!story.isWebArticle && !story.id.startsWith("book-") && !story.id.startsWith("ai-")) return
        val richLines = JSONArray().apply {
            story.lines.forEach { l ->
                put(
                    JSONObject()
                        .put("en", l.en)
                        .put("hi", l.hi)
                        .put("hinglish", l.hinglish)
                        .put("vocabWord", l.vocabWord)
                        .put("meaningHi", l.meaningHi)
                        .put("pronunciation", l.pronunciation)
                        .put("inlineImageUrl", l.inlineImageUrl)
                        .put("inlineImageAlt", l.inlineImageAlt)
                )
            }
        }
        val data = JSONObject()
            .put("title", story.title)
            .put("category", story.category)
            .put("url", story.sourceUrl)
            .put("sourceLabel", story.sourceLabel)
            .put("imageUrl", story.imageUrl)
            .put("quizQuestion", story.quizQuestion)
            .put("quizOptions", JSONArray(story.quizOptions))
            .put("quizAnswerIndex", story.quizAnswerIndex)
            .put("lines", JSONArray(story.lines.map { it.en }))
            .put("richLines", richLines)
        prefs.edit().putString("snapshot:${story.id}", data.toString()).apply()
        if (story.id.startsWith("ai-")) {
            val ids = (prefs.getStringSet(KEY_AI_STORIES, emptySet()).orEmpty() + story.id).toSet()
            prefs.edit().putStringSet(KEY_AI_STORIES, ids).apply()
        }
    }

    fun aiStories(): List<JournalStory> =
        prefs.getStringSet(KEY_AI_STORIES, emptySet()).orEmpty()
            .mapNotNull(::resolve)
            .reversed()

    fun resolve(id: String): JournalStory? {
        JournalStories.byId(id)?.let { return it }
        val encoded = prefs.getString("snapshot:$id", null) ?: return null
        return runCatching {
            val data = JSONObject(encoded)
            val rich = data.optJSONArray("richLines")
            val lines = if (rich != null && rich.length() > 0) {
                (0 until rich.length()).mapNotNull { i ->
                    val o = rich.optJSONObject(i) ?: return@mapNotNull null
                    val en = o.optString("en").trim()
                    if (en.isBlank()) null else ReaderLine(
                        en = en,
                        hi = o.optString("hi"),
                        hinglish = o.optString("hinglish"),
                        vocabWord = o.optString("vocabWord"),
                        meaningHi = o.optString("meaningHi"),
                        pronunciation = o.optString("pronunciation"),
                        inlineImageUrl = o.optString("inlineImageUrl"),
                        inlineImageAlt = o.optString("inlineImageAlt")
                    )
                }
            } else {
                val values = data.getJSONArray("lines")
                List(values.length()) { idx ->
                    val text = values.getString(idx)
                    ReaderLine(text, "", "", Regex("[A-Za-z]{5,}").find(text)?.value.orEmpty(), "", "")
                }
            }
            if (lines.isEmpty()) return@runCatching null
            val qOptsArr = data.optJSONArray("quizOptions")
            val qOpts = if (qOptsArr != null) (0 until qOptsArr.length()).map { qOptsArr.optString(it) }.filter { it.isNotBlank() } else emptyList()
            val cat = data.getString("category")
            JournalStory(
                id = id,
                title = data.getString("title"),
                category = cat,
                artRes = if (id.startsWith("book-") || id.startsWith("ai-")) R.drawable.ill_lib_books else R.drawable.ill_ch_workplace_interviews_fluency,
                pastelHex = listOf(0xFFFAE1D6, 0xFFD8E9F8, 0xFFFFEFBB, 0xFFE8DEF7, 0xFFD8EEE8)[(id.hashCode() and 0x7FFFFFFF) % 5],
                lines = lines,
                quizQuestion = data.optString("quizQuestion"),
                quizOptions = qOpts,
                quizAnswerIndex = data.optInt("quizAnswerIndex", 0).coerceIn(0, (qOpts.size - 1).coerceAtLeast(0)),
                sourceUrl = data.optString("url"),
                sourceLabel = data.optString("sourceLabel", cat),
                isWebArticle = !id.startsWith("book-") && !id.startsWith("ai-"),
                imageUrl = data.optString("imageUrl")
            )
        }.getOrNull()
    }

    fun bookmarkedStoryIds(): Set<String> =
        prefs.getStringSet(KEY_BOOKMARKS, emptySet()).orEmpty().toSet()

    fun toggleBookmark(storyId: String): Set<String> {
        val next = bookmarkedStoryIds().toMutableSet()
        if (!next.add(storyId)) next.remove(storyId)
        prefs.edit().putStringSet(KEY_BOOKMARKS, next).apply()
        return next
    }

    fun finishedStoryIds(): Set<String> =
        prefs.getStringSet(KEY_FINISHED, emptySet()).orEmpty().toSet()

    fun markFinished(storyId: String): Set<String> {
        val next = finishedStoryIds() + storyId
        prefs.edit().putStringSet(KEY_FINISHED, next).apply()
        return next
    }

    fun highlights(): Map<String, ReaderHighlight> {
        val raw = prefs.getString(KEY_HIGHLIGHTS, "").orEmpty()
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val arr = JSONArray(raw)
            val map = LinkedHashMap<String, ReaderHighlight>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val key = o.optString("key")
                if (key.isBlank()) continue
                map[key] = ReaderHighlight(
                    key = key,
                    storyId = o.optString("storyId"),
                    lineIndex = o.optInt("lineIndex", 0),
                    colorIndex = o.optInt("colorIndex", 0).coerceIn(0, 3),
                    note = o.optString("note"),
                    sentence = o.optString("sentence"),
                    storyTitle = o.optString("storyTitle"),
                    translationHi = o.optString("translationHi")
                )
            }
            map
        }.getOrDefault(emptyMap())
    }

    fun saveHighlight(h: ReaderHighlight): Map<String, ReaderHighlight> {
        val next = highlights().toMutableMap()
        next[h.key] = h
        writeHighlights(next)
        return next
    }

    fun removeHighlight(key: String): Map<String, ReaderHighlight> {
        val next = highlights().toMutableMap()
        next.remove(key)
        writeHighlights(next)
        return next
    }

    private fun writeHighlights(map: Map<String, ReaderHighlight>) {
        val arr = JSONArray()
        map.values.toList().takeLast(200).forEach { h ->
            arr.put(
                JSONObject()
                    .put("key", h.key)
                    .put("storyId", h.storyId)
                    .put("lineIndex", h.lineIndex)
                    .put("colorIndex", h.colorIndex)
                    .put("note", h.note)
                    .put("sentence", h.sentence)
                    .put("storyTitle", h.storyTitle)
                    .put("translationHi", h.translationHi)
            )
        }
        prefs.edit().putString(KEY_HIGHLIGHTS, arr.toString()).apply()
    }

    fun preferences(): ReaderPreferences = ReaderPreferences(
        themeMode = prefs.getString(KEY_THEME, "Paper") ?: "Paper",
        nightOverride = prefs.getString(KEY_NIGHT_OVERRIDE, null),
        textSizeSp = prefs.getInt(KEY_SIZE, 21).coerceIn(18, 27),
        voiceSpeed = prefs.getFloat(KEY_SPEED, 1.0f).coerceIn(0.75f, 1.25f),
        showTranslations = prefs.getBoolean(KEY_BI, false),
        accent = prefs.getString(KEY_ACCENT, "India") ?: "India",
        tutorHelpAfterArticle = prefs.getBoolean(KEY_TUTOR_HELP, true)
    )

    fun savePreferences(p: ReaderPreferences) {
        prefs.edit()
            .putString(KEY_THEME, p.themeMode)
            .putString(KEY_NIGHT_OVERRIDE, p.nightOverride)
            .putInt(KEY_SIZE, p.textSizeSp)
            .putFloat(KEY_SPEED, p.voiceSpeed)
            .putBoolean(KEY_BI, p.showTranslations)
            .putString(KEY_ACCENT, p.accent)
            .putBoolean(KEY_TUTOR_HELP, p.tutorHelpAfterArticle)
            .apply()
    }

    fun scrollPosition(storyId: String): Int =
        prefs.getInt("$KEY_SCROLL_PREFIX$storyId", 0)

    fun saveScrollPosition(storyId: String, scrollPx: Int) {
        prefs.edit().putInt("$KEY_SCROLL_PREFIX$storyId", scrollPx.coerceAtLeast(0)).apply()
    }

    fun bookPageIndex(bookId: String): Int =
        prefs.getInt("$KEY_BOOK_PAGE_PREFIX$bookId", 0).coerceAtLeast(0)

    fun saveBookPageIndex(bookId: String, pageIndex: Int) {
        prefs.edit().putInt("$KEY_BOOK_PAGE_PREFIX$bookId", pageIndex.coerceAtLeast(0)).apply()
    }

    companion object {
        private const val PREFS = "sx_reading_journal_v1"
        private const val KEY_BOOKMARKS = "bookmarks"
        private const val KEY_FINISHED = "finished"
        private const val KEY_HIGHLIGHTS = "highlights_json"
        private const val KEY_THEME = "reader_theme"
        private const val KEY_NIGHT_OVERRIDE = "reader_night_override"
        private const val KEY_SIZE = "reader_size_sp"
        private const val KEY_SPEED = "reader_speed"
        private const val KEY_BI = "reader_show_bi"
        private const val KEY_ACCENT = "reader_accent"
        private const val KEY_TUTOR_HELP = "reader_tutor_help"
        private const val KEY_SCROLL_PREFIX = "scroll_"
        private const val KEY_BOOK_PAGE_PREFIX = "book_page_"
        private const val KEY_AI_STORIES = "ai_story_ids"
    }
}
