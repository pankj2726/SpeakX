package com.example.data

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

data class DailyExampleSentence(
    val en: String,
    val hi: String
)

data class DailyWordEntry(
    val word: String,
    val ipa: String,
    val partOfSpeech: String,
    val meaningEn: String,
    val meaningHi: String,
    val definition: String,
    val synonyms: List<String>,
    val antonyms: List<String>,
    val examples: List<DailyExampleSentence>
)

data class DailyQuoteEntry(
    val text: String,
    val author: String,
    val translationHi: String,
    val meaningEn: String
)

/**
 * Local calendar-date (`yyyy-MM-dd`) persistent store for Practice screen's
 * Word of the Day and Daily Quote.
 * Guarantees exactly one word and one verified quote per learner per local calendar day:
 * unchanged across tab switches, recompositions, app restarts, and offline states.
 */
object DailyWarmupStore {
    private const val PREFS_NAME = "speakx_daily_warmup_v1"
    private const val KEY_WORD_DATE = "word_date"
    private const val KEY_WORD_JSON = "word_json"
    private const val KEY_SEEN_WORDS = "seen_words_json"
    private const val KEY_QUOTE_DATE = "quote_date"
    private const val KEY_QUOTE_JSON = "quote_json"
    private const val KEY_SEEN_QUOTES = "seen_quotes_json"

    fun todayKey(nowMillis: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))

    val wordBank: List<DailyWordEntry> = listOf(
        DailyWordEntry(
            word = "Curious",
            ipa = "/ˈkjʊəriəs/",
            partOfSpeech = "Adjective",
            meaningEn = "Eager to know or learn something.",
            meaningHi = "जिज्ञासु · कुछ जानने या सीखने के लिए उत्सुक",
            definition = "Having a strong desire to discover, understand, or learn more about something.",
            synonyms = listOf("Inquisitive", "Interested", "Eager to learn"),
            antonyms = listOf("Uninterested", "Indifferent", "Incurious"),
            examples = listOf(
                DailyExampleSentence("I am curious about how artificial intelligence works.", "मैं यह जानने के लिए उत्सुक हूँ कि कृत्रिम बुद्धिमत्ता कैसे काम करती है।"),
                DailyExampleSentence("She was curious to know what happened during the interview.", "वह जानना चाहती थी कि इंटरव्यू के दौरान क्या हुआ।"),
                DailyExampleSentence("Children are naturally curious about the world around them.", "बच्चे स्वाभाविक रूप से अपने आसपास की दुनिया के बारे में जिज्ञासु होते हैं।")
            )
        ),
        DailyWordEntry(
            word = "Articulate",
            ipa = "/ɑːˈtɪkjʊlət/",
            partOfSpeech = "Adjective",
            meaningEn = "Able to express thoughts clearly and effectively.",
            meaningHi = "स्पष्ट वक्ता · विचार साफ़ रूप से रखने में सक्षम",
            definition = "Speaking or writing in a clear, coherent, and fluent manner that listeners easily understand.",
            synonyms = listOf("Eloquent", "Clear", "Well-spoken"),
            antonyms = listOf("Inarticulate", "Unclear", "Hesitant"),
            examples = listOf(
                DailyExampleSentence("He gave an articulate summary of the project plan.", "उसने प्रोजेक्ट योजना का स्पष्ट और प्रभावी सार प्रस्तुत किया।"),
                DailyExampleSentence("Practice helps you become more articulate in interviews.", "अभ्यास आपको इंटरव्यू में अधिक स्पष्ट रूप से बोलने में मदद करता है।"),
                DailyExampleSentence("Her articulate explanation calmed the entire team.", "उनकी स्पष्ट व्याख्या ने पूरी टीम को निश्चिंत कर दिया।")
            )
        ),
        DailyWordEntry(
            word = "Resilient",
            ipa = "/rɪˈzɪliənt/",
            partOfSpeech = "Adjective",
            meaningEn = "Able to recover quickly from difficulties.",
            meaningHi = "सहनशील · कठिनाइयों से जल्दी उबरने वाला",
            definition = "Capable of adapting well and bouncing back strongly after setbacks, stress, or failure.",
            synonyms = listOf("Adaptable", "Tough", "Strong"),
            antonyms = listOf("Fragile", "Weak", "Vulnerable"),
            examples = listOf(
                DailyExampleSentence("Staying resilient helps you grow after a tough rejection.", "कठिन अस्वीकृति के बाद मजबूत बने रहना आपको आगे बढ़ने में मदद करता है।"),
                DailyExampleSentence("The resilient team fixed the outage before morning.", "धैर्यवान टीम ने सुबह होने से पहले समस्या ठीक कर दी।"),
                DailyExampleSentence("Language learners become resilient by embracing small mistakes.", "छोटी गलतियों को स्वीकार करके भाषा सीखने वाले मजबूत बनते हैं।")
            )
        ),
        DailyWordEntry(
            word = "Reliable",
            ipa = "/rɪˈlaɪəbl/",
            partOfSpeech = "Adjective",
            meaningEn = "Consistently good in quality and trustworthy.",
            meaningHi = "भरोसेमंद · विश्वसनीय",
            definition = "Someone or something you can depend on to work well or keep promises every time.",
            synonyms = listOf("Dependable", "Trustworthy", "Consistent"),
            antonyms = listOf("Unreliable", "Inconsistent", "Untrustworthy"),
            examples = listOf(
                DailyExampleSentence("Managers appreciate reliable teammates who meet deadlines.", "मैनेजर ऐसे भरोसेमंद साथियों को पसंद करते हैं जो समय पर काम पूरा करते हैं।"),
                DailyExampleSentence("I need a reliable way to practise English every day.", "मुझे रोज़ अंग्रेज़ी का अभ्यास करने का एक भरोसेमंद तरीका चाहिए।"),
                DailyExampleSentence("This train is usually reliable during the morning rush.", "सुबह की भीड़ में यह ट्रेन आमतौर पर समय पर चलती है।")
            )
        ),
        DailyWordEntry(
            word = "Clarify",
            ipa = "/ˈklærɪfaɪ/",
            partOfSpeech = "Verb",
            meaningEn = "To make something clearer and easier to understand.",
            meaningHi = "स्पष्ट करना · बात साफ़ करना",
            definition = "To explain a statement, question, or detail so there is no confusion or misunderstanding.",
            synonyms = listOf("Explain", "Clear up", "Simplify"),
            antonyms = listOf("Confuse", "Complicate", "Obscure"),
            examples = listOf(
                DailyExampleSentence("Could you clarify what you mean by the next milestone?", "क्या आप स्पष्ट कर सकते हैं कि अगले चरण से आपका क्या मतलब है?"),
                DailyExampleSentence("Let me clarify the schedule before we send the email.", "ईमेल भेजने से पहले मुझे समय-सारणी स्पष्ट कर लेने दीजिए।"),
                DailyExampleSentence("Asking questions helps clarify difficult grammar rules.", "सवाल पूछने से कठिन व्याकरण नियम स्पष्ट हो जाते हैं।")
            )
        ),
        DailyWordEntry(
            word = "Concise",
            ipa = "/kənˈsaɪs/",
            partOfSpeech = "Adjective",
            meaningEn = "Short, clear, and using only necessary words.",
            meaningHi = "संक्षिप्त · कम शब्दों में स्पष्ट",
            definition = "Giving complete and important information briefly without extra filler words.",
            synonyms = listOf("Brief", "Clear", "Succinct"),
            antonyms = listOf("Wordy", "Lengthy", "Rambling"),
            examples = listOf(
                DailyExampleSentence("Keep your interview introduction concise and focused.", "इंटरव्यू में अपना परिचय संक्षिप्त और केंद्रित रखें।"),
                DailyExampleSentence("A concise email gets a faster reply at work.", "एक संक्षिप्त ईमेल का जवाब काम पर जल्दी मिलता है।"),
                DailyExampleSentence("She gave a concise answer that solved the client's doubt.", "उसने संक्षिप्त जवाब देकर ग्राहक की शंका दूर कर दी।")
            )
        ),
        DailyWordEntry(
            word = "Confident",
            ipa = "/ˈkɒnfɪdənt/",
            partOfSpeech = "Adjective",
            meaningEn = "Feeling sure about your abilities or ideas.",
            meaningHi = "आत्मविश्वासी · खुद पर भरोसा रखने वाला",
            definition = "Believing in your own judgment, skills, and ability to handle situations well.",
            synonyms = listOf("Self-assured", "Certain", "Poised"),
            antonyms = listOf("Insecure", "Uncertain", "Timid"),
            examples = listOf(
                DailyExampleSentence("Speaking slowly makes you sound calm and confident.", "धीरे बोलने से आप शांत और आत्मविश्वासी लगते हैं।"),
                DailyExampleSentence("After practising aloud, he felt confident during the meeting.", "ज़ोर से अभ्यास करने के बाद उसे मीटिंग में आत्मविश्वास महसूस हुआ।"),
                DailyExampleSentence("She is confident about handling customer questions in English.", "वह अंग्रेज़ी में ग्राहकों के सवाल संभालने को लेकर आश्वस्त है।")
            )
        ),
        DailyWordEntry(
            word = "Adapt",
            ipa = "/əˈdæpt/",
            partOfSpeech = "Verb",
            meaningEn = "To adjust smoothly to a new situation.",
            meaningHi = "ढल जाना · परिस्थिति के अनुसार बदलना",
            definition = "To change your approach, habits, or behaviour so you work well in new conditions.",
            synonyms = listOf("Adjust", "Acclimate", "Modify"),
            antonyms = listOf("Resist", "Stagnate", "Refuse"),
            examples = listOf(
                DailyExampleSentence("Good communicators adapt their tone to the listener.", "अच्छे वक्ता श्रोता के अनुसार अपना लहजा ढाल लेते हैं।"),
                DailyExampleSentence("It took two weeks to adapt to the new office routine.", "नए ऑफ़िस रूटीन में ढलने में दो हफ़्ते लगे।"),
                DailyExampleSentence("Travellers learn quickly to adapt to different cultures.", "यात्री अलग संस्कृतियों के अनुसार जल्दी ढलना सीख जाते हैं।")
            )
        ),
        DailyWordEntry(
            word = "Collaborate",
            ipa = "/kəˈlæbəreɪt/",
            partOfSpeech = "Verb",
            meaningEn = "To work together with others toward a shared goal.",
            meaningHi = "सहयोग करना · मिलकर काम करना",
            definition = "To combine effort, ideas, and skills with colleagues or classmates to achieve something.",
            synonyms = listOf("Cooperate", "Team up", "Partner"),
            antonyms = listOf("Compete", "Isolate", "Oppose"),
            examples = listOf(
                DailyExampleSentence("Developers and designers collaborate closely on every feature.", "डेवलपर्स और डिज़ाइनर हर फ़ीचर पर मिलकर काम करते हैं।"),
                DailyExampleSentence("I enjoyed collaborating with your team on this report.", "मुझे इस रिपोर्ट पर आपकी टीम के साथ मिलकर काम करके अच्छा लगा।"),
                DailyExampleSentence("Students learn faster when they collaborate on speaking tasks.", "जब छात्र बोलने के अभ्यास में साथ काम करते हैं तो वे जल्दी सीखते हैं।")
            )
        ),
        DailyWordEntry(
            word = "Consistent",
            ipa = "/kənˈsɪstənt/",
            partOfSpeech = "Adjective",
            meaningEn = "Happening regularly in the same steady way.",
            meaningHi = "निरंतर · लगातार एक जैसा",
            definition = "Acting or improving steadily over time without sudden stops or big drops in effort.",
            synonyms = listOf("Steady", "Regular", "Dependable"),
            antonyms = listOf("Inconsistent", "Irregular", "Unpredictable"),
            examples = listOf(
                DailyExampleSentence("Consistent daily practice beats long weekend cramming.", "रोज़ का नियमित अभ्यास सप्ताहांत की लंबी पढ़ाई से बेहतर है।"),
                DailyExampleSentence("Her polite tone remained consistent throughout the call.", "पूरी कॉल के दौरान उसका विनम्र लहजा एक जैसा बना रहा।"),
                DailyExampleSentence("Being consistent builds trust with both clients and colleagues.", "निरंतरता ग्राहकों और सहकर्मियों दोनों का भरोसा जीतती है।")
            )
        ),
        DailyWordEntry(
            word = "Empathy",
            ipa = "/ˈɛmpəθi/",
            partOfSpeech = "Noun",
            meaningEn = "The ability to understand another person's feelings.",
            meaningHi = "सहानुभूति · दूसरे की भावनाएँ समझना",
            definition = "Truly imagining and caring about what someone else is experiencing from their perspective.",
            synonyms = listOf("Understanding", "Compassion", "Sensitivity"),
            antonyms = listOf("Indifference", "Apathy", "Coldness"),
            examples = listOf(
                DailyExampleSentence("Listening with empathy builds strong workplace relationships.", "सहानुभूति से सुनने से कार्यस्थल पर मज़बूत रिश्ते बनते हैं।"),
                DailyExampleSentence("She showed real empathy when her teammate felt overwhelmed.", "जब उसके साथी पर दबाव बढ़ा, तो उसने सच्ची सहानुभूति दिखाई।"),
                DailyExampleSentence("Empathy helps you choose kinder words during disagreements.", "मतभेद के समय सहानुभूति आपको विनम्र शब्द चुनने में मदद करती है।")
            )
        ),
        DailyWordEntry(
            word = "Persuasive",
            ipa = "/pəˈsweɪsɪv/",
            partOfSpeech = "Adjective",
            meaningEn = "Able to convince others through clear reasoning.",
            meaningHi = "प्रभावशाली · दूसरों को मनाने में सक्षम",
            definition = "Making someone agree with your idea or take action using logical and appealing arguments.",
            synonyms = listOf("Convincing", "Compelling", "Influential"),
            antonyms = listOf("Unconvincing", "Weak", "Doubtful"),
            examples = listOf(
                DailyExampleSentence("He shared a persuasive argument backed by real user data.", "उसने वास्तविक डेटा के आधार पर एक प्रभावशाली तर्क रखा।"),
                DailyExampleSentence("Stories are often more persuasive than long slide decks.", "लंबी स्लाइड्स की तुलना में कहानियाँ अक्सर अधिक प्रभावशाली होती हैं।"),
                DailyExampleSentence("A calm, persuasive voice keeps the audience engaged.", "शांत और प्रभावशाली आवाज़ श्रोताओं का ध्यान बनाए रखती है।")
            )
        ),
        DailyWordEntry(
            word = "Diligent",
            ipa = "/ˈdɪlɪdʒənt/",
            partOfSpeech = "Adjective",
            meaningEn = "Hard-working, careful, and thorough.",
            meaningHi = "मेहनती · लगनशील और सावधान",
            definition = "Showing steady, attentive effort and paying close attention to detail in your work.",
            synonyms = listOf("Hard-working", "Thorough", "Attentive"),
            antonyms = listOf("Careless", "Lazy", "Neglectful"),
            examples = listOf(
                DailyExampleSentence("Diligent preparation made her presentation effortless.", "लगनशील तैयारी ने उसकी प्रस्तुति को सहज बना दिया।"),
                DailyExampleSentence("He is diligent about reviewing new vocabulary every night.", "वह हर रात नए शब्दों की समीक्षा करने में नियमित है।"),
                DailyExampleSentence("Their diligent checks caught the bug before release.", "उनकी सावधानीपूर्वक जाँच ने रिलीज़ से पहले ही बग पकड़ लिया।")
            )
        ),
        DailyWordEntry(
            word = "Fluent",
            ipa = "/ˈfluːənt/",
            partOfSpeech = "Adjective",
            meaningEn = "Able to speak a language smoothly and easily.",
            meaningHi = "धाराप्रवाह · सहजता से बोलने वाला",
            definition = "Expressing yourself naturally in a language without awkward pauses or heavy effort.",
            synonyms = listOf("Smooth", "Natural", "Expressive"),
            antonyms = listOf("Hesitant", "Halting", "Broken"),
            examples = listOf(
                DailyExampleSentence("You do not need an accent to speak fluent English.", "धाराप्रवाह अंग्रेज़ी बोलने के लिए किसी खास लहजे की ज़रूरत नहीं होती।"),
                DailyExampleSentence("Daily conversations make you more fluent week by week.", "रोज़ की बातचीत आपको हर हफ़्ते अधिक धाराप्रवाह बनाती है।"),
                DailyExampleSentence("She is fluent in Hindi, Marathi, and English.", "वह हिंदी, मराठी और अंग्रेज़ी धाराप्रवाह बोलती है।")
            )
        ),
        DailyWordEntry(
            word = "Tactful",
            ipa = "/ˈtæktfʊl/",
            partOfSpeech = "Adjective",
            meaningEn = "Careful not to upset or offend others when speaking.",
            meaningHi = "समझदार और विनम्र · बात को शालीनता से कहने वाला",
            definition = "Showing skill and sensitivity when dealing with delicate topics or giving feedback.",
            synonyms = listOf("Diplomatic", "Polite", "Considerate"),
            antonyms = listOf("Tactless", "Blunt", "Insensitive"),
            examples = listOf(
                DailyExampleSentence("Giving tactful feedback helps teammates improve without feeling hurt.", "विनम्र तरीके से सुझाव देने से साथी बिना बुरा माने सुधार करते हैं।"),
                DailyExampleSentence("She found a tactful way to disagree with the proposal.", "उसने प्रस्ताव से असहमत होने का एक शालीन तरीका निकाला।"),
                DailyExampleSentence("Tactful questions turn tense meetings into productive chats.", "समझदारी भरे सवाल तनावपूर्ण मीटिंग को उपयोगी बातचीत में बदल देते हैं।")
            )
        ),
        DailyWordEntry(
            word = "Grateful",
            ipa = "/ˈɡreɪtfʊl/",
            partOfSpeech = "Adjective",
            meaningEn = "Feeling thankful for kindness or help.",
            meaningHi = "आभारी · कृतज्ञ",
            definition = "Appreciating someone's support, opportunity, or good gesture and showing thanks.",
            synonyms = listOf("Thankful", "Appreciative", "Obliged"),
            antonyms = listOf("Ungrateful", "Thankless", "Unappreciative"),
            examples = listOf(
                DailyExampleSentence("I am grateful for the opportunity to interview today.", "आज इंटरव्यू देने के अवसर के लिए मैं आभारी हूँ।"),
                DailyExampleSentence("We are grateful for your quick help during the launch.", "लॉन्च के दौरान आपकी त्वरित मदद के लिए हम कृतज्ञ हैं।"),
                DailyExampleSentence("Saying why you are grateful makes a thank-you sound sincere.", "यह बताना कि आप क्यों आभारी हैं, धन्यवाद को और सच्चा बनाता है।")
            )
        ),
        DailyWordEntry(
            word = "Pragmatic",
            ipa = "/præɡˈmætɪk/",
            partOfSpeech = "Adjective",
            meaningEn = "Focused on practical solutions rather than theory.",
            meaningHi = "व्यावहारिक · वास्तविक समाधान पर ध्यान देने वाला",
            definition = "Dealing with problems realistically by choosing actions that work in everyday life.",
            synonyms = listOf("Practical", "Realistic", "Sensible"),
            antonyms = listOf("Impractical", "Idealistic", "Unrealistic"),
            examples = listOf(
                DailyExampleSentence("Let us take a pragmatic approach to fixing the bottleneck.", "आइए इस रुकावट को दूर करने के लिए एक व्यावहारिक तरीका अपनाएँ।"),
                DailyExampleSentence("A pragmatic study plan fits around your work hours.", "एक व्यावहारिक अध्ययन योजना आपके काम के समय में फिट बैठती है।"),
                DailyExampleSentence("Her pragmatic advice saved the team two days of effort.", "उनकी व्यावहारिक सलाह ने टीम के दो दिन बचा दिए।")
            )
        ),
        DailyWordEntry(
            word = "Hesitate",
            ipa = "/ˈhɛzɪteɪt/",
            partOfSpeech = "Verb",
            meaningEn = "To pause briefly before acting or speaking because of doubt.",
            meaningHi = "हिचकिचाना · संकोच करना",
            definition = "Stopping or waiting momentarily before speaking or making a choice due to uncertainty.",
            synonyms = listOf("Pause", "Waver", "Hold back"),
            antonyms = listOf("Proceed", "Act boldly", "Commit"),
            examples = listOf(
                DailyExampleSentence("Do not hesitate to ask if anything sounds unclear.", "अगर कुछ स्पष्ट न लगे तो पूछने में हिचकिचाएँ नहीं।"),
                DailyExampleSentence("He used to hesitate before speaking in front of strangers.", "पहले वह अजनबियों के सामने बोलने से पहले हिचकिचाता था।"),
                DailyExampleSentence("Please let me know without hesitating if the timeline changes.", "यदि समय-सीमा बदलती है तो बिना संकोच मुझे बता दें।")
            )
        ),
        DailyWordEntry(
            word = "Insightful",
            ipa = "/ˈɪnsaɪtfʊl/",
            partOfSpeech = "Adjective",
            meaningEn = "Showing a deep and accurate understanding of something.",
            meaningHi = "गहरी समझ वाला · सटीक और उपयोगी",
            definition = "Offering thoughtful observations that help others see a situation or problem more clearly.",
            synonyms = listOf("Perceptive", "Thoughtful", "Observant"),
            antonyms = listOf("Shallow", "Superficial", "Unobservant"),
            examples = listOf(
                DailyExampleSentence("Thank you for sharing such an insightful question.", "इतना गहरी समझ वाला सवाल पूछने के लिए धन्यवाद।"),
                DailyExampleSentence("Her insightful feedback improved the entire article.", "उनकी सटीक प्रतिक्रिया ने पूरे लेख को बेहतर बना दिया।"),
                DailyExampleSentence("Reading diverse stories leads to insightful conversations.", "विविध कहानियाँ पढ़ने से बातचीत और भी समझदारी भरी होती है।")
            )
        ),
        DailyWordEntry(
            word = "Persevere",
            ipa = "/ˌpɜːsɪˈvɪə/",
            partOfSpeech = "Verb",
            meaningEn = "To keep trying despite difficulty or slow progress.",
            meaningHi = "डटे रहना · कठिनाई के बावजूद प्रयास जारी रखना",
            definition = "Continuing steadily toward a goal even when you face obstacles, fatigue, or setbacks.",
            synonyms = listOf("Persist", "Keep going", "Endure"),
            antonyms = listOf("Give up", "Quit", "Abandon"),
            examples = listOf(
                DailyExampleSentence("Learners who persevere become confident speakers.", "जो सीखने वाले डटे रहते हैं, वे आत्मविश्वासी वक्ता बन जाते हैं।"),
                DailyExampleSentence("Even after two failed attempts, she chose to persevere.", "दो असफल प्रयासों के बाद भी उसने कोशिश जारी रखना चुना।"),
                DailyExampleSentence("Persevere for five minutes each day and notice the change.", "हर दिन पाँच मिनट लगातार प्रयास करें और बदलाव देखें।")
            )
        )
    )

    val quoteBank: List<DailyQuoteEntry> = listOf(
        DailyQuoteEntry(
            text = "An investment in knowledge pays the best interest.",
            author = "Benjamin Franklin",
            translationHi = "ज्ञान में किया गया निवेश सबसे अच्छा प्रतिफल देता है।",
            meaningEn = "The time and effort you invest in learning today can benefit you throughout your life."
        ),
        DailyQuoteEntry(
            text = "The more that you read, the more things you will know. The more that you learn, the more places you'll go.",
            author = "Dr. Seuss",
            translationHi = "आप जितना अधिक पढ़ेंगे, उतना अधिक जानेंगे। आप जितना अधिक सीखेंगे, उतनी आगे जाएँगे।",
            meaningEn = "Reading and steady learning expand your opportunities and open doors to new experiences."
        ),
        DailyQuoteEntry(
            text = "Live as if you were to die tomorrow. Learn as if you were to live forever.",
            author = "Mahatma Gandhi",
            translationHi = "ऐसे जियो जैसे कल मरना हो। ऐसे सीखो जैसे हमेशा जीना हो।",
            meaningEn = "Stay curious and committed to learning at every stage of life, without waiting for the perfect day."
        ),
        DailyQuoteEntry(
            text = "Tell me and I forget, teach me and I may remember, involve me and I learn.",
            author = "Benjamin Franklin",
            translationHi = "मुझे बताओ तो मैं भूल जाऊँगा, सिखाओ तो शायद याद रखूँ, मुझे शामिल करो तो मैं सीख जाता हूँ।",
            meaningEn = "Active practice—like speaking and writing yourself—helps you learn much faster than only listening."
        ),
        DailyQuoteEntry(
            text = "To have another language is to possess a second soul.",
            author = "Charlemagne",
            translationHi = "एक और भाषा जानना मानो एक दूसरी आत्मा होने जैसा है।",
            meaningEn = "Learning a new language gives you a fresh way to think, connect with people, and see the world."
        ),
        DailyQuoteEntry(
            text = "Education is the most powerful weapon which you can use to change the world.",
            author = "Nelson Mandela",
            translationHi = "शिक्षा सबसे शक्तिशाली हथियार है जिससे आप दुनिया बदल सकते हैं।",
            meaningEn = "Knowledge empowers you to solve problems, raise your voice, and build a better future."
        ),
        DailyQuoteEntry(
            text = "It does not matter how slowly you go as long as you do not stop.",
            author = "Confucius",
            translationHi = "आप कितनी धीरे चलते हैं यह मायने नहीं रखता, बस रुकना नहीं चाहिए।",
            meaningEn = "Steady daily progress matters far more than speed when building lasting fluency."
        ),
        DailyQuoteEntry(
            text = "The expert in anything was once a beginner.",
            author = "Helen Hayes",
            translationHi = "किसी भी चीज़ का विशेषज्ञ कभी एक शुरुआती ही था।",
            meaningEn = "Every fluent speaker started with simple words and small mistakes—keep going with patience."
        ),
        DailyQuoteEntry(
            text = "A journey of a thousand miles begins with a single step.",
            author = "Lao Tzu",
            translationHi = "हज़ार मील की यात्रा एक छोटे कदम से शुरू होती है।",
            meaningEn = "Big goals feel manageable when you focus on completing one small practice session today."
        ),
        DailyQuoteEntry(
            text = "Success is the sum of small efforts, repeated day in and day out.",
            author = "Robert Collier",
            translationHi = "सफलता हर दिन दोहराए गए छोटे-छोटे प्रयासों का योग है।",
            meaningEn = "Consistent ten-minute habits compound over weeks into remarkable confidence."
        ),
        DailyQuoteEntry(
            text = "Knowledge speaks, but wisdom listens.",
            author = "Jimi Hendrix",
            translationHi = "ज्ञान बोलता है, लेकिन समझदारी सुनती है।",
            meaningEn = "Truly effective communication requires listening carefully before choosing your reply."
        ),
        DailyQuoteEntry(
            text = "If you can't explain it simply, you don't understand it well enough.",
            author = "Albert Einstein",
            translationHi = "यदि आप इसे सरल तरीके से समझा नहीं सकते, तो आप इसे पूरी तरह नहीं समझे हैं।",
            meaningEn = "Clear, simple English shows stronger understanding than complicated, memorized words."
        ),
        DailyQuoteEntry(
            text = "I have no special talent. I am only passionately curious.",
            author = "Albert Einstein",
            translationHi = "मुझमें कोई विशेष प्रतिभा नहीं है। मैं बस बेहद जिज्ञासु हूँ।",
            meaningEn = "Genuine curiosity and asking questions take you much further than relying on talent alone."
        ),
        DailyQuoteEntry(
            text = "You can never understand one language until you understand at least two.",
            author = "Geoffrey Willans",
            translationHi = "जब तक आप कम से कम दो भाषाएँ नहीं समझते, आप एक भाषा को पूरी तरह नहीं समझ सकते।",
            meaningEn = "Comparing English with Hindi helps you notice patterns and express ideas more thoughtfully."
        ),
        DailyQuoteEntry(
            text = "Arise, awake, and stop not until the goal is reached.",
            author = "Swami Vivekananda",
            translationHi = "उठो, जागो और तब तक मत रुको जब तक लक्ष्य प्राप्त न हो जाए।",
            meaningEn = "Stay focused and persistent when working toward your speaking and career goals."
        ),
        DailyQuoteEntry(
            text = "The single biggest problem in communication is the illusion that it has taken place.",
            author = "George Bernard Shaw",
            translationHi = "संवाद की सबसे बड़ी समस्या यह भ्रम है कि बात सही ढंग से समझ ली गई है।",
            meaningEn = "Checking for clarity and asking follow-up questions prevents misunderstandings in conversations."
        )
    )

    fun getOrCreateDailyWord(
        context: Context,
        dateKey: String = todayKey()
    ): DailyWordEntry {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedDate = prefs.getString(KEY_WORD_DATE, null)
        val savedJson = prefs.getString(KEY_WORD_JSON, null)
        if (savedDate == dateKey && !savedJson.isNullOrBlank()) {
            parseWordEntry(savedJson)?.let { return it }
        }
        val seen = parseStringList(prefs.getString(KEY_SEEN_WORDS, null))
        val unseen = wordBank.filter { it.word !in seen }
        val pool = if (unseen.isNotEmpty()) unseen else wordBank
        val idx = ((dateKey.hashCode() and 0x7FFFFFFF) % pool.size)
        val picked = pool[idx]
        val nextSeen = ((if (unseen.isEmpty()) emptyList() else seen) + picked.word).distinct().takeLast(14)
        prefs.edit()
            .putString(KEY_WORD_DATE, dateKey)
            .putString(KEY_WORD_JSON, serializeWordEntry(picked))
            .putString(KEY_SEEN_WORDS, JSONArray(nextSeen).toString())
            .apply()
        return picked
    }

    fun getOrCreateDailyQuote(
        context: Context,
        dateKey: String = todayKey()
    ): DailyQuoteEntry {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedDate = prefs.getString(KEY_QUOTE_DATE, null)
        val savedJson = prefs.getString(KEY_QUOTE_JSON, null)
        if (savedDate == dateKey && !savedJson.isNullOrBlank()) {
            parseQuoteEntry(savedJson)?.let { return it }
        }
        val seen = parseStringList(prefs.getString(KEY_SEEN_QUOTES, null))
        val unseen = quoteBank.filter { it.text !in seen }
        val pool = if (unseen.isNotEmpty()) unseen else quoteBank
        val idx = ((dateKey.hashCode() and 0x7FFFFFFF) % pool.size)
        val picked = pool[idx]
        val nextSeen = ((if (unseen.isEmpty()) emptyList() else seen) + picked.text).distinct().takeLast(12)
        prefs.edit()
            .putString(KEY_QUOTE_DATE, dateKey)
            .putString(KEY_QUOTE_JSON, serializeQuoteEntry(picked))
            .putString(KEY_SEEN_QUOTES, JSONArray(nextSeen).toString())
            .apply()
        return picked
    }

    private fun serializeWordEntry(e: DailyWordEntry): String = JSONObject()
        .put("word", e.word)
        .put("ipa", e.ipa)
        .put("partOfSpeech", e.partOfSpeech)
        .put("meaningEn", e.meaningEn)
        .put("meaningHi", e.meaningHi)
        .put("definition", e.definition)
        .put("synonyms", JSONArray(e.synonyms))
        .put("antonyms", JSONArray(e.antonyms))
        .put("examples", JSONArray().apply {
            e.examples.forEach { ex -> put(JSONObject().put("en", ex.en).put("hi", ex.hi)) }
        })
        .toString()

    private fun parseWordEntry(raw: String): DailyWordEntry? = runCatching {
        val o = JSONObject(raw)
        val exArr = o.optJSONArray("examples") ?: JSONArray()
        val examples = (0 until exArr.length()).mapNotNull { i ->
            val exo = exArr.optJSONObject(i) ?: return@mapNotNull null
            val en = exo.optString("en").trim()
            if (en.isBlank()) null else DailyExampleSentence(en, exo.optString("hi").trim())
        }
        val word = o.optString("word").trim()
        if (word.isBlank()) null else DailyWordEntry(
            word = word,
            ipa = o.optString("ipa"),
            partOfSpeech = o.optString("partOfSpeech"),
            meaningEn = o.optString("meaningEn"),
            meaningHi = o.optString("meaningHi"),
            definition = o.optString("definition"),
            synonyms = parseStringArray(o.optJSONArray("synonyms")),
            antonyms = parseStringArray(o.optJSONArray("antonyms")),
            examples = examples
        )
    }.getOrNull()

    private fun serializeQuoteEntry(q: DailyQuoteEntry): String = JSONObject()
        .put("text", q.text)
        .put("author", q.author)
        .put("translationHi", q.translationHi)
        .put("meaningEn", q.meaningEn)
        .toString()

    private fun parseQuoteEntry(raw: String): DailyQuoteEntry? = runCatching {
        val o = JSONObject(raw)
        val text = o.optString("text").trim()
        if (text.isBlank()) null else DailyQuoteEntry(
            text = text,
            author = o.optString("author"),
            translationHi = o.optString("translationHi"),
            meaningEn = o.optString("meaningEn")
        )
    }.getOrNull()

    private fun parseStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { parseStringArray(JSONArray(raw)) }.getOrDefault(emptyList())
    }

    private fun parseStringArray(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optString(it).trim().takeIf(String::isNotEmpty) }
    }
}
