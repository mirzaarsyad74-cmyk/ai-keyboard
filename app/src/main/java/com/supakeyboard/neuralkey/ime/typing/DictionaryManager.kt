package com.supakeyboard.neuralkey.ime.typing

import android.content.Context
import android.util.Log
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream

@Serializable
enum class KeyboardScriptLayout {
    QWERTY,
    AZERTY,
    QWERTZ,
    ARABIC,
    RUSSIAN
}

@Serializable
data class CustomLanguageSpec(
    val code: String,
    val displayName: String,
    val nativeName: String = displayName,
    val flag: String = "🌐",
    val layout: KeyboardScriptLayout = KeyboardScriptLayout.QWERTY
) {
    fun toLanguageSpec(): KeyboardLanguageSpec = KeyboardLanguageSpec(
        code = code,
        displayName = displayName,
        nativeName = nativeName.ifBlank { displayName },
        flag = flag.ifBlank { "🌐" },
        layout = layout,
        frequencyListUrl = null,
        starterWords = emptyList(),
        isCustom = true
    )
}

data class KeyboardLanguageSpec(
    val code: String,
    val displayName: String,
    val nativeName: String,
    val flag: String,
    val layout: KeyboardScriptLayout,
    val frequencyListUrl: String?,
    val starterWords: List<String>,
    val isCustom: Boolean = false
)

object KeyboardLanguageCatalog {
    private const val FREQ_BASE =
        "https://raw.githubusercontent.com/hermitdave/FrequencyWords/master/content/2018"

    val languages: List<KeyboardLanguageSpec> = listOf(
        KeyboardLanguageSpec(
            code = "en",
            displayName = "English",
            nativeName = "English",
            flag = "🇺🇸",
            layout = KeyboardScriptLayout.QWERTY,
            frequencyListUrl = null, // Bundled full 100k+ SCOWL + N-grams in assets
            starterWords = emptyList()
        ),
        KeyboardLanguageSpec(
            code = "ms",
            displayName = "Malay",
            nativeName = "Bahasa Melayu",
            flag = "🇲🇾",
            layout = KeyboardScriptLayout.QWERTY,
            frequencyListUrl = "$FREQ_BASE/ms/ms_50k.txt",
            starterWords = listOf(
                "saya", "awak", "kamu", "kita", "mereka", "ini", "itu", "yang", "dan", "atau",
                "tidak", "tak", "boleh", "nak", "mahu", "sudah", "dah", "belum", "akan", "sedang",
                "ada", "tiada", "untuk", "dengan", "pada", "dari", "ke", "di", "dalam", "luar",
                "selamat", "pagi", "petang", "malam", "terima", "kasih", "sama", "maaf", "tolong",
                "apa", "khabar", "baik", "sihat", "jom", "makan", "minum", "kerja", "rumah",
                "esok", "hari", "sekarang", "nanti", "kejap", "okey", "baiklah", "jumpa", "lagi",
                "tengah", "buat", "pergi", "balik", "datang", "tahu", "faham", "cuba", "hantar",
                "mesej", "telefon", "kereta", "jalan", "cepat", "lambat", "sayang", "rindu"
            )
        ),
        KeyboardLanguageSpec(
            code = "id",
            displayName = "Indonesian",
            nativeName = "Bahasa Indonesia",
            flag = "🇮🇩",
            layout = KeyboardScriptLayout.QWERTY,
            frequencyListUrl = "$FREQ_BASE/id/id_50k.txt",
            starterWords = listOf(
                "saya", "aku", "kamu", "kita", "kami", "mereka", "ini", "itu", "yang", "dan",
                "atau", "tidak", "nggak", "bisa", "mau", "ingin", "sudah", "udah", "belum",
                "akan", "sedang", "lagi", "ada", "untuk", "dengan", "dari", "ke", "di", "selamat",
                "pagi", "siang", "sore", "malam", "terima", "kasih", "makasih", "maaf", "tolong",
                "apa", "kabar", "baik", "sehat", "ayo", "makan", "minum", "kerja", "rumah", "besok",
                "hari", "sekarang", "nanti", "sebentar", "oke", "siap", "ketemu", "sampai", "jumpa",
                "tahu", "paham", "coba", "kirim", "pesan", "jalan", "cepat", "lama", "sayang"
            )
        ),
        KeyboardLanguageSpec(
            code = "es",
            displayName = "Spanish",
            nativeName = "Español",
            flag = "🇪🇸",
            layout = KeyboardScriptLayout.QWERTY,
            frequencyListUrl = "$FREQ_BASE/es/es_50k.txt",
            starterWords = listOf(
                "hola", "gracias", "por", "favor", "buenos", "días", "tardes", "noches", "cómo",
                "estás", "bien", "que", "qué", "para", "con", "una", "uno", "los", "las", "del",
                "sí", "no", "pero", "porque", "cuando", "donde", "quién", "todo", "nada", "mucho",
                "mañana", "hoy", "ahora", "luego", "casa", "trabajo", "amigo", "perdón", "adiós"
            )
        ),
        KeyboardLanguageSpec(
            code = "fr",
            displayName = "French",
            nativeName = "Français",
            flag = "🇫🇷",
            layout = KeyboardScriptLayout.AZERTY,
            frequencyListUrl = "$FREQ_BASE/fr/fr_50k.txt",
            starterWords = listOf(
                "bonjour", "bonsoir", "merci", "beaucoup", "oui", "non", "salut", "comment",
                "allez", "vous", "bien", "pour", "avec", "dans", "une", "des", "les", "est",
                "que", "qui", "quoi", "demain", "aujourd'hui", "maintenant", "maison", "travail",
                "pardon", "excusez", "moi", "ami", "toujours", "jamais", "au", "revoir"
            )
        ),
        KeyboardLanguageSpec(
            code = "de",
            displayName = "German",
            nativeName = "Deutsch",
            flag = "🇩🇪",
            layout = KeyboardScriptLayout.QWERTZ,
            frequencyListUrl = "$FREQ_BASE/de/de_50k.txt",
            starterWords = listOf(
                "hallo", "danke", "bitte", "guten", "morgen", "tag", "abend", "nacht", "wie",
                "geht", "gut", "und", "oder", "aber", "nicht", "kein", "mit", "für", "auf",
                "das", "die", "der", "ein", "eine", "ich", "du", "wir", "sie", "heute", "morgen",
                "jetzt", "später", "arbeit", "hause", "freund", "entschuldigung", "tschüss"
            )
        ),
        KeyboardLanguageSpec(
            code = "pt",
            displayName = "Portuguese",
            nativeName = "Português",
            flag = "🇧🇷",
            layout = KeyboardScriptLayout.QWERTY,
            frequencyListUrl = "$FREQ_BASE/pt/pt_50k.txt",
            starterWords = listOf(
                "olá", "oi", "obrigado", "obrigada", "por", "favor", "bom", "dia", "boa", "tarde",
                "noite", "tudo", "bem", "como", "você", "sim", "não", "para", "com", "uma",
                "hoje", "amanhã", "agora", "depois", "casa", "trabalho", "amigo", "desculpa", "tchau"
            )
        ),
        KeyboardLanguageSpec(
            code = "it",
            displayName = "Italian",
            nativeName = "Italiano",
            flag = "🇮🇹",
            layout = KeyboardScriptLayout.QWERTY,
            frequencyListUrl = "$FREQ_BASE/it/it_50k.txt",
            starterWords = listOf(
                "ciao", "grazie", "prego", "buongiorno", "buonasera", "come", "stai", "bene",
                "per", "favore", "con", "una", "che", "non", "oggi", "domani", "adesso", "casa",
                "lavoro", "amico", "scusa", "arrivederci"
            )
        ),
        KeyboardLanguageSpec(
            code = "nl",
            displayName = "Dutch",
            nativeName = "Nederlands",
            flag = "🇳🇱",
            layout = KeyboardScriptLayout.QWERTY,
            frequencyListUrl = "$FREQ_BASE/nl/nl_50k.txt",
            starterWords = listOf(
                "hallo", "dank", "bedankt", "alstublieft", "goedemorgen", "goed", "met", "voor",
                "een", "het", "dat", "niet", "vandaag", "morgen", "nu", "werk", "huis", "doei"
            )
        ),
        KeyboardLanguageSpec(
            code = "tr",
            displayName = "Turkish",
            nativeName = "Türkçe",
            flag = "🇹🇷",
            layout = KeyboardScriptLayout.QWERTY,
            frequencyListUrl = "$FREQ_BASE/tr/tr_50k.txt",
            starterWords = listOf(
                "merhaba", "selam", "teşekkürler", "teşekkür", "lütfen", "günaydın", "iyi",
                "akşamlar", "nasılsın", "iyiyim", "evet", "hayır", "tamam", "bugün", "yarın",
                "şimdi", "sonra", "görüşürüz", "hoşça", "kal"
            )
        ),
        KeyboardLanguageSpec(
            code = "vi",
            displayName = "Vietnamese",
            nativeName = "Tiếng Việt",
            flag = "🇻🇳",
            layout = KeyboardScriptLayout.QWERTY,
            frequencyListUrl = "$FREQ_BASE/vi/vi_50k.txt",
            starterWords = listOf(
                "xin", "chào", "cảm", "ơn", "vâng", "không", "được", "rồi", "tốt", "lắm",
                "hôm", "nay", "ngày", "mai", "bây", "giờ", "bạn", "tôi", "nhà", "làm", "việc"
            )
        ),
        KeyboardLanguageSpec(
            code = "tl",
            displayName = "Filipino",
            nativeName = "Tagalog",
            flag = "🇵🇭",
            layout = KeyboardScriptLayout.QWERTY,
            frequencyListUrl = "$FREQ_BASE/tl/tl_full.txt",
            starterWords = listOf(
                "kumusta", "salamat", "po", "opo", "hindi", "oo", "magandang", "umaga", "hapon",
                "gabi", "ako", "ikaw", "tayo", "kami", "bukas", "ngayon", "mamaya", "bahay", "trabaho"
            )
        ),
        KeyboardLanguageSpec(
            code = "ar",
            displayName = "Arabic",
            nativeName = "العربية",
            flag = "🇸🇦",
            layout = KeyboardScriptLayout.ARABIC,
            frequencyListUrl = "$FREQ_BASE/ar/ar_50k.txt",
            starterWords = listOf(
                "السلام", "عليكم", "مرحبا", "شكرا", "عفوا", "نعم", "لا", "كيف", "حالك",
                "بخير", "الحمد", "لله", "صباح", "الخير", "مساء", "اليوم", "غدا", "الآن", "إن", "شاء"
            )
        ),
        KeyboardLanguageSpec(
            code = "ru",
            displayName = "Russian",
            nativeName = "Русский",
            flag = "🇷🇺",
            layout = KeyboardScriptLayout.RUSSIAN,
            frequencyListUrl = "$FREQ_BASE/ru/ru_50k.txt",
            starterWords = listOf(
                "привет", "здравствуйте", "спасибо", "пожалуйста", "хорошо", "да", "нет",
                "как", "дела", "сегодня", "завтра", "сейчас", "дом", "работа", "пока"
            )
        ),
        KeyboardLanguageSpec(
            code = "zh",
            displayName = "Chinese Pinyin",
            nativeName = "中文 (Pinyin)",
            flag = "🇨🇳",
            layout = KeyboardScriptLayout.QWERTY,
            frequencyListUrl = "$FREQ_BASE/zh_cn/zh_cn_50k.txt",
            starterWords = listOf(
                "你好", "谢谢", "不客气", "对不起", "没关系", "好的", "可以", "今天", "明天",
                "现在", "早上好", "晚安", "再见", "请问", "我", "你", "他", "我们"
            )
        ),
        KeyboardLanguageSpec(
            code = "zh_tw",
            displayName = "Chinese (Traditional)",
            nativeName = "繁體中文",
            flag = "🇹🇼",
            layout = KeyboardScriptLayout.QWERTY,
            frequencyListUrl = "$FREQ_BASE/zh_tw/zh_tw_50k.txt",
            starterWords = listOf(
                "你好", "謝謝", "不客氣", "對不起", "沒關係", "好的", "可以", "今天", "明天"
            )
        ),
        KeyboardLanguageSpec(
            code = "ja",
            displayName = "Japanese",
            nativeName = "日本語",
            flag = "🇯🇵",
            layout = KeyboardScriptLayout.QWERTY,
            frequencyListUrl = "$FREQ_BASE/ja/ja_full.txt",
            starterWords = listOf(
                "こんにちは", "おはよう", "こんばんは", "ありがとう", "すみません", "はい", "いいえ",
                "大丈夫", "今日", "明日", "今", "よろしく", "お願いします"
            )
        ),
        KeyboardLanguageSpec(
            code = "ko",
            displayName = "Korean",
            nativeName = "한국어",
            flag = "🇰🇷",
            layout = KeyboardScriptLayout.QWERTY,
            frequencyListUrl = "$FREQ_BASE/ko/ko_50k.txt",
            starterWords = listOf(
                "안녕하세요", "감사합니다", "죄송합니다", "네", "아니요", "괜찮아요", "좋아요",
                "오늘", "내일", "지금", "화이팅"
            )
        ),
        KeyboardLanguageSpec(
            code = "hi",
            displayName = "Hindi",
            nativeName = "हिन्दी",
            flag = "🇮🇳",
            layout = KeyboardScriptLayout.QWERTY,
            frequencyListUrl = "$FREQ_BASE/hi/hi_full.txt",
            starterWords = listOf(
                "नमस्ते", "धन्यवाद", "कृपया", "हाँ", "नहीं", "ठीक", "हूँ", "कैसे", "हैं",
                "आज", "कल", "अभी"
            )
        ),
        KeyboardLanguageSpec(
            code = "sk",
            displayName = "Slovak",
            nativeName = "Slovenčina",
            flag = "🇸🇰",
            layout = KeyboardScriptLayout.QWERTZ,
            frequencyListUrl = "$FREQ_BASE/sk/sk_50k.txt",
            starterWords = listOf(
                "ahoj", "dobrý", "deň", "ďakujem", "prosím", "áno", "nie", "ako", "máš", "dobre",
                "dnes", "zajtra", "teraz", "práca", "domov", "prepáč"
            )
        ),
        KeyboardLanguageSpec(
            code = "cs",
            displayName = "Czech",
            nativeName = "Čeština",
            flag = "🇨🇿",
            layout = KeyboardScriptLayout.QWERTZ,
            frequencyListUrl = "$FREQ_BASE/cs/cs_50k.txt",
            starterWords = listOf(
                "ahoj", "dobrý", "den", "děkuji", "prosím", "ano", "ne", "jak", "máš", "dobře",
                "dnes", "zítra", "teď", "práce", "domů"
            )
        ),
        KeyboardLanguageSpec(
            code = "pl",
            displayName = "Polish",
            nativeName = "Polski",
            flag = "🇵🇱",
            layout = KeyboardScriptLayout.QWERTY,
            frequencyListUrl = "$FREQ_BASE/pl/pl_50k.txt",
            starterWords = listOf(
                "cześć", "dzień", "dobry", "dziękuję", "proszę", "tak", "nie", "jak", "się",
                "masz", "dobrze", "dzisiaj", "jutro", "teraz", "praca", "dom"
            )
        ),
        KeyboardLanguageSpec(
            code = "uk",
            displayName = "Ukrainian",
            nativeName = "Українська",
            flag = "🇺🇦",
            layout = KeyboardScriptLayout.RUSSIAN,
            frequencyListUrl = "$FREQ_BASE/uk/uk_50k.txt",
            starterWords = listOf(
                "привіт", "дякую", "будь", "ласка", "так", "ні", "добре", "сьогодні", "завтра", "зараз"
            )
        ),
        KeyboardLanguageSpec(
            code = "th",
            displayName = "Thai",
            nativeName = "ไทย",
            flag = "🇹🇭",
            layout = KeyboardScriptLayout.QWERTY,
            frequencyListUrl = "$FREQ_BASE/th/th_50k.txt",
            starterWords = listOf(
                "สวัสดี", "ขอบคุณ", "ครับ", "ค่ะ", "ใช่", "ไม่", "วันนี้", "พรุ่งนี้"
            )
        ),
        KeyboardLanguageSpec(
            code = "bn",
            displayName = "Bengali",
            nativeName = "বাংলা",
            flag = "🇧🇩",
            layout = KeyboardScriptLayout.QWERTY,
            frequencyListUrl = "$FREQ_BASE/bn/bn_50k.txt",
            starterWords = listOf("হ্যালো", "ধন্যবাদ", "হ্যাঁ", "না", "ভালো", "আজ", "কাল")
        ),
        KeyboardLanguageSpec(
            code = "ta",
            displayName = "Tamil",
            nativeName = "தமிழ்",
            flag = "🇮🇳",
            layout = KeyboardScriptLayout.QWERTY,
            frequencyListUrl = "$FREQ_BASE/ta/ta_50k.txt",
            starterWords = listOf("வணக்கம்", "நன்றி", "ஆம்", "இல்லை", "இன்று", "நாளை")
        ),
        KeyboardLanguageSpec(
            code = "ur",
            displayName = "Urdu",
            nativeName = "اردو",
            flag = "🇵🇰",
            layout = KeyboardScriptLayout.ARABIC,
            frequencyListUrl = "$FREQ_BASE/ur/ur_50k.txt",
            starterWords = listOf("سلام", "شکریہ", "ہاں", "نہیں", "آج", "کل", "اچھا")
        ),
        KeyboardLanguageSpec(
            code = "fa",
            displayName = "Persian",
            nativeName = "فارسی",
            flag = "🇮🇷",
            layout = KeyboardScriptLayout.ARABIC,
            frequencyListUrl = "$FREQ_BASE/fa/fa_50k.txt",
            starterWords = listOf("سلام", "ممنون", "بله", "نه", "خوب", "امروز", "فردا")
        ),
        KeyboardLanguageSpec(
            code = "sv",
            displayName = "Swedish",
            nativeName = "Svenska",
            flag = "🇸🇪",
            layout = KeyboardScriptLayout.QWERTY,
            frequencyListUrl = "$FREQ_BASE/sv/sv_50k.txt",
            starterWords = listOf("hej", "tack", "ja", "nej", "bra", "idag", "imorgon", "nu")
        ),
        KeyboardLanguageSpec(
            code = "da",
            displayName = "Danish",
            nativeName = "Dansk",
            flag = "🇩🇰",
            layout = KeyboardScriptLayout.QWERTY,
            frequencyListUrl = "$FREQ_BASE/da/da_50k.txt",
            starterWords = listOf("hej", "tak", "ja", "nej", "godt", "i dag", "i morgen")
        ),
        KeyboardLanguageSpec(
            code = "no",
            displayName = "Norwegian",
            nativeName = "Norsk",
            flag = "🇳🇴",
            layout = KeyboardScriptLayout.QWERTY,
            frequencyListUrl = "$FREQ_BASE/no/no_50k.txt",
            starterWords = listOf("hei", "takk", "ja", "nei", "bra", "i dag", "i morgen")
        ),
        KeyboardLanguageSpec(
            code = "fi",
            displayName = "Finnish",
            nativeName = "Suomi",
            flag = "🇫🇮",
            layout = KeyboardScriptLayout.QWERTY,
            frequencyListUrl = "$FREQ_BASE/fi/fi_50k.txt",
            starterWords = listOf("hei", "kiitos", "kyllä", "ei", "hyvä", "tänään", "huomenna")
        ),
        KeyboardLanguageSpec(
            code = "ro",
            displayName = "Romanian",
            nativeName = "Română",
            flag = "🇷🇴",
            layout = KeyboardScriptLayout.QWERTY,
            frequencyListUrl = "$FREQ_BASE/ro/ro_50k.txt",
            starterWords = listOf("salut", "mulțumesc", "da", "nu", "bine", "astăzi", "mâine")
        ),
        KeyboardLanguageSpec(
            code = "hu",
            displayName = "Hungarian",
            nativeName = "Magyar",
            flag = "🇭🇺",
            layout = KeyboardScriptLayout.QWERTZ,
            frequencyListUrl = "$FREQ_BASE/hu/hu_50k.txt",
            starterWords = listOf("szia", "köszönöm", "igen", "nem", "jó", "ma", "holnap")
        ),
        KeyboardLanguageSpec(
            code = "el",
            displayName = "Greek",
            nativeName = "Ελληνικά",
            flag = "🇬🇷",
            layout = KeyboardScriptLayout.QWERTY,
            frequencyListUrl = "$FREQ_BASE/el/el_50k.txt",
            starterWords = listOf("γεια", "ευχαριστώ", "ναι", "όχι", "καλά", "σήμερα", "αύριο")
        ),
        KeyboardLanguageSpec(
            code = "he",
            displayName = "Hebrew",
            nativeName = "עברית",
            flag = "🇮🇱",
            layout = KeyboardScriptLayout.QWERTY,
            frequencyListUrl = "$FREQ_BASE/he/he_50k.txt",
            starterWords = listOf("שלום", "תודה", "כן", "לא", "טוב", "היום", "מחר")
        ),
        KeyboardLanguageSpec(
            code = "hr",
            displayName = "Croatian",
            nativeName = "Hrvatski",
            flag = "🇭🇷",
            layout = KeyboardScriptLayout.QWERTZ,
            frequencyListUrl = "$FREQ_BASE/hr/hr_50k.txt",
            starterWords = listOf("bok", "hvala", "da", "ne", "dobro", "danas", "sutra")
        ),
        KeyboardLanguageSpec(
            code = "sr",
            displayName = "Serbian",
            nativeName = "Српски",
            flag = "🇷🇸",
            layout = KeyboardScriptLayout.QWERTZ,
            frequencyListUrl = "$FREQ_BASE/sr/sr_50k.txt",
            starterWords = listOf("zdravo", "hvala", "da", "ne", "dobro", "danas", "sutra")
        ),
        KeyboardLanguageSpec(
            code = "bg",
            displayName = "Bulgarian",
            nativeName = "Български",
            flag = "🇧🇬",
            layout = KeyboardScriptLayout.RUSSIAN,
            frequencyListUrl = "$FREQ_BASE/bg/bg_50k.txt",
            starterWords = listOf("здравей", "благодаря", "да", "не", "добре", "днес", "утре")
        ),
        KeyboardLanguageSpec(
            code = "ca",
            displayName = "Catalan",
            nativeName = "Català",
            flag = "🇪🇸",
            layout = KeyboardScriptLayout.QWERTY,
            frequencyListUrl = "$FREQ_BASE/ca/ca_50k.txt",
            starterWords = listOf("hola", "gràcies", "si", "no", "bé", "avui", "demà")
        ),
        KeyboardLanguageSpec(
            code = "af",
            displayName = "Afrikaans",
            nativeName = "Afrikaans",
            flag = "🇿🇦",
            layout = KeyboardScriptLayout.QWERTY,
            frequencyListUrl = "$FREQ_BASE/af/af_50k.txt",
            starterWords = listOf("hallo", "dankie", "ja", "nee", "goed", "vandag", "môre")
        )
    )

    fun allLanguages(customLanguages: List<CustomLanguageSpec> = emptyList()): List<KeyboardLanguageSpec> {
        if (customLanguages.isEmpty()) return languages
        val builtInCodes = languages.mapTo(HashSet()) { it.code.lowercase(Locale.ROOT) }
        val extras = customLanguages
            .filter { it.code.isNotBlank() && it.code.lowercase(Locale.ROOT) !in builtInCodes }
            .distinctBy { it.code.lowercase(Locale.ROOT) }
            .map { it.toLanguageSpec() }
        return languages + extras
    }

    fun findOrNull(
        code: String,
        customLanguages: List<CustomLanguageSpec> = emptyList()
    ): KeyboardLanguageSpec? {
        return languages.firstOrNull { it.code.equals(code, ignoreCase = true) }
            ?: customLanguages.firstOrNull { it.code.equals(code, ignoreCase = true) }?.toLanguageSpec()
    }

    fun find(
        code: String,
        customLanguages: List<CustomLanguageSpec> = emptyList()
    ): KeyboardLanguageSpec = findOrNull(code, customLanguages) ?: languages.first()
}

/**
 * Manages multi-language offline & downloadable dictionaries, caching one [SuggestionEngine]
 * per language and merging suggestions for bilingual typing when enabled.
 */
class DictionaryManager(private val context: Context) {

    private val engines = ConcurrentHashMap<String, SuggestionEngine>()
    private val customSpecs = ConcurrentHashMap<String, CustomLanguageSpec>()
    private val dictDir = File(context.filesDir, "dicts").apply { mkdirs() }

    fun setCustomLanguages(custom: List<CustomLanguageSpec>) {
        customSpecs.clear()
        custom.forEach { spec ->
            if (spec.code.isNotBlank()) {
                customSpecs[spec.code.lowercase(Locale.ROOT)] = spec
            }
        }
    }

    private val httpClient by lazy {
        HttpClient(OkHttp) {
            engine {
                config {
                    connectTimeout(15, TimeUnit.SECONDS)
                    readTimeout(60, TimeUnit.SECONDS)
                }
            }
            install(HttpTimeout) {
                requestTimeoutMillis = 60_000
                connectTimeoutMillis = 15_000
            }
        }
    }

    fun getEngine(languageCode: String): SuggestionEngine? {
        val code = languageCode.lowercase(Locale.ROOT)
        engines[code]?.let { return it }
        return synchronized(this) {
            engines[code] ?: loadEngineSync(code)?.also { engines[code] = it }
        }
    }

    fun isPackDownloaded(languageCode: String): Boolean {
        val code = languageCode.lowercase(Locale.ROOT)
        if (code == "en") return true
        val file = File(dictDir, "$code.dict")
        return file.exists() && file.length() > 1024L
    }

    suspend fun downloadLanguagePack(languageCode: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val customList = customSpecs.values.toList()
            val normalizedCode = languageCode.trim().lowercase(Locale.ROOT)
            val spec = KeyboardLanguageCatalog.findOrNull(normalizedCode, customList)
                ?: KeyboardLanguageSpec(
                    code = normalizedCode,
                    displayName = normalizedCode.uppercase(Locale.ROOT),
                    nativeName = normalizedCode,
                    flag = "🌐",
                    layout = KeyboardScriptLayout.QWERTY,
                    frequencyListUrl = null,
                    starterWords = emptyList(),
                    isCustom = true
                )
            if (spec.code == "en") return@runCatching 100_000
            val candidateUrls = buildList {
                spec.frequencyListUrl?.let { url ->
                    add(url)
                    if (url.endsWith("_50k.txt")) add(url.removeSuffix("_50k.txt") + "_full.txt")
                } ?: run {
                    val base = "https://raw.githubusercontent.com/hermitdave/FrequencyWords/master/content/2018/${spec.code}/${spec.code}"
                    add("${base}_50k.txt")
                    add("${base}_full.txt")
                }
            }
            var response = httpClient.get(candidateUrls.first())
            if (response.status.value !in 200..299 && candidateUrls.size > 1) {
                for (fallbackUrl in candidateUrls.drop(1)) {
                    val retry = httpClient.get(fallbackUrl)
                    if (retry.status.value in 200..299) {
                        response = retry
                        break
                    }
                    response = retry
                }
            }
            if (response.status.value !in 200..299) {
                error("Failed to download ${spec.displayName} dictionary (HTTP ${response.status.value})")
            }
            val lines = response.bodyAsText().lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .take(40_000)
                .toList()
            require(lines.size > 100) { "Downloaded dictionary is empty" }

            val target = File(dictDir, "${spec.code}.dict")
            val tmp = File(dictDir, "${spec.code}.dict.tmp")
            tmp.writeText(lines.joinToString("\n"), Charsets.UTF_8)
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }

            engines.remove(spec.code)
            getEngine(spec.code)
            lines.size
        }
    }

    suspend fun updateAllDownloadedPacks(): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            var updated = 0
            val allSpecs = KeyboardLanguageCatalog.allLanguages(customSpecs.values.toList())
            for (spec in allSpecs) {
                if (spec.code != "en" && isPackDownloaded(spec.code)) {
                    if (downloadLanguagePack(spec.code).isSuccess) {
                        updated++
                    }
                }
            }
            updated
        }
    }

    private fun loadEngineSync(code: String): SuggestionEngine? {
        return try {
            if (code == "en") {
                val words = GZIPInputStream(context.assets.open("english_words.dict"))
                    .bufferedReader().use { it.readLines() }
                val model = try {
                    LanguageModel.load { context.assets.open(it) }
                } catch (_: Exception) {
                    LanguageModel.EMPTY
                }
                SuggestionEngine(words, model, Locale.ENGLISH)
            } else {
                val customList = customSpecs.values.toList()
                val spec = KeyboardLanguageCatalog.findOrNull(code, customList)
                    ?: KeyboardLanguageSpec(
                        code = code,
                        displayName = code.uppercase(Locale.ROOT),
                        nativeName = code,
                        flag = "🌐",
                        layout = KeyboardScriptLayout.QWERTY,
                        frequencyListUrl = null,
                        starterWords = emptyList(),
                        isCustom = true
                    )
                val locale = Locale.forLanguageTag(spec.code.replace('_', '-'))
                val file = File(dictDir, "${spec.code}.dict")
                val scores = HashMap<String, Int>()
                val words = ArrayList<String>()
                spec.starterWords.forEachIndexed { idx, w ->
                    val norm = w.lowercase(locale)
                    words.add(norm)
                    scores[norm] = (200 - idx).coerceAtLeast(100)
                }
                if (file.exists()) {
                    var rank = 0
                    file.bufferedReader(Charsets.UTF_8).useLines { seq ->
                        for (line in seq) {
                            val parts = line.split(' ', '\t')
                            val word = parts.firstOrNull()?.trim().orEmpty()
                            if (word.isEmpty()) continue
                            words.add(word)
                            val freqScore = (220 - (rank / 250)).coerceIn(70, 220)
                            scores.putIfAbsent(word.lowercase(locale), freqScore)
                            rank++
                        }
                    }
                }
                val model = LanguageModel(scores, emptyMap(), emptyMap())
                SuggestionEngine(words, model, locale)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed loading dictionary for $code", e)
            null
        }
    }

    companion object {
        private const val TAG = "DictionaryManager"
    }
}
