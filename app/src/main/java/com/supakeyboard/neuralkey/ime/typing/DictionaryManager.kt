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
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream

enum class KeyboardScriptLayout {
    QWERTY,
    AZERTY,
    QWERTZ,
    ARABIC,
    RUSSIAN
}

data class KeyboardLanguageSpec(
    val code: String,
    val displayName: String,
    val nativeName: String,
    val flag: String,
    val layout: KeyboardScriptLayout,
    val frequencyListUrl: String?,
    val starterWords: List<String>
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
            frequencyListUrl = "$FREQ_BASE/tl/tl_50k.txt",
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
            code = "ja",
            displayName = "Japanese",
            nativeName = "日本語",
            flag = "🇯🇵",
            layout = KeyboardScriptLayout.QWERTY,
            frequencyListUrl = "$FREQ_BASE/ja/ja_50k.txt",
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
            frequencyListUrl = "$FREQ_BASE/hi/hi_50k.txt",
            starterWords = listOf(
                "नमस्ते", "धन्यवाद", "कृपया", "हाँ", "नहीं", "ठीक", "हूँ", "कैसे", "हैं",
                "आज", "कल", "अभी"
            )
        )
    )

    fun find(code: String): KeyboardLanguageSpec =
        languages.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: languages.first()
}

/**
 * Manages multi-language offline & downloadable dictionaries, caching one [SuggestionEngine]
 * per language and merging suggestions for bilingual typing when enabled.
 */
class DictionaryManager(private val context: Context) {

    private val engines = ConcurrentHashMap<String, SuggestionEngine>()
    private val dictDir = File(context.filesDir, "dicts").apply { mkdirs() }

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
            val spec = KeyboardLanguageCatalog.find(languageCode)
            if (spec.code == "en") return@runCatching 100_000
            val url = spec.frequencyListUrl ?: error("No downloadable pack for ${spec.displayName}")
            val response = httpClient.get(url)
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
            tmp.renameTo(target)

            engines.remove(spec.code)
            getEngine(spec.code)
            lines.size
        }
    }

    suspend fun updateAllDownloadedPacks(): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            var updated = 0
            for (spec in KeyboardLanguageCatalog.languages) {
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
                val spec = KeyboardLanguageCatalog.find(code)
                val file = File(dictDir, "${spec.code}.dict")
                val scores = HashMap<String, Int>()
                val words = ArrayList<String>()
                spec.starterWords.forEachIndexed { idx, w ->
                    val norm = w.lowercase(Locale.forLanguageTag(spec.code))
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
                            scores.putIfAbsent(word.lowercase(Locale.forLanguageTag(spec.code)), freqScore)
                            rank++
                        }
                    }
                }
                val model = LanguageModel(scores, emptyMap(), emptyMap())
                SuggestionEngine(words, model, Locale.forLanguageTag(spec.code))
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
