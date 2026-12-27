package kz.afisha.app.logic

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kz.afisha.app.data.Category
import kz.afisha.app.data.Event
import kz.afisha.app.data.Kind

/**
 * Дауыспен айтылған не терілген еркін сөйлемді сүзгіге айналдырады:
 * "сенбідегі тегін концерттер" -> сенбі + концерт + тегін.
 * Қазақша мен орысша сөздер аралас келсе де түсінеді.
 */
data class SmartQuery(
    val range: DateRange? = null,
    val categories: Set<Category> = emptySet(),
    val kind: Kind? = null,
    val city: String? = null,
    val free: Boolean = false,
    /** Танылмаған сөздер атаудан, орыннан және сипаттамадан ізделеді. */
    val words: List<String> = emptyList(),
) {
    fun matches(e: Event): Boolean {
        if (range != null && !e.isIn(range)) return false
        if (categories.isNotEmpty() && e.category !in categories) return false
        if (kind != null && e.category.kind != kind) return false
        if (city != null && e.cityKk != city) return false
        if (free && e.price > 0) return false
        if (words.isEmpty()) return true
        val text = tokens(
            listOf(e.titleKk, e.titleRu, e.venueKk, e.venueRu, e.cityKk, e.cityRu, e.aboutKk, e.aboutRu, e.tags)
                .joinToString(" ")
        )
        return words.all { word -> stem(word).let { s -> text.any { it.startsWith(s) } } }
    }

    companion object {
        private val categoryStems = listOf(
            "концерт" to Category.CONCERT,
            "театр" to Category.THEATRE, "спектакл" to Category.THEATRE,
            "қойылым" to Category.THEATRE, "постановк" to Category.THEATRE,
            "көрме" to Category.EXHIBITION, "выставк" to Category.EXHIBITION, "выставок" to Category.EXHIBITION,
            "фестивал" to Category.FESTIVAL,
            "футбол" to Category.FOOTBALL,
            "хоккей" to Category.HOCKEY, "хоккея" to Category.HOCKEY,
            "баскетбол" to Category.BASKETBALL,
            "бокс" to Category.FIGHT, "күрес" to Category.FIGHT, "жекпе" to Category.FIGHT, "борьб" to Category.FIGHT,
            "марафон" to Category.RUN, "жүгір" to Category.RUN, "забег" to Category.RUN,
        )
        private val weekdayStems = listOf(
            "дүйсенбі" to DayOfWeek.MONDAY, "понедельник" to DayOfWeek.MONDAY,
            "сейсенбі" to DayOfWeek.TUESDAY, "вторник" to DayOfWeek.TUESDAY,
            "сәрсенбі" to DayOfWeek.WEDNESDAY, "среду" to DayOfWeek.WEDNESDAY, "среда" to DayOfWeek.WEDNESDAY,
            "бейсенбі" to DayOfWeek.THURSDAY, "четверг" to DayOfWeek.THURSDAY,
            "жұма" to DayOfWeek.FRIDAY, "пятниц" to DayOfWeek.FRIDAY,
            "сенбі" to DayOfWeek.SATURDAY, "суббот" to DayOfWeek.SATURDAY,
            "жексенбі" to DayOfWeek.SUNDAY, "воскресен" to DayOfWeek.SUNDAY,
        )
        private val monthStems = listOf(
            listOf("қаңтар", "январ"), listOf("ақпан", "феврал"), listOf("наурыз", "март"),
            listOf("сәуір", "апрел"), listOf("мамыр", "мая", "май"), listOf("маусым", "июн"),
            listOf("шілде", "июл"), listOf("тамыз", "август"), listOf("қыркүйек", "сентябр"),
            listOf("қазан", "октябр"), listOf("қараша", "ноябр"), listOf("желтоқсан", "декабр"),
        )
        private val stopWords = setOf(
            "бар", "ма", "ме", "ба", "бе", "па", "пе", "не", "қандай", "іс", "шара", "шаралар", "шараларды",
            "көрсет", "көрсетші", "тап", "тапшы", "іздеу", "ізде", "маған", "мен", "үшін", "және", "болатын",
            "өтетін", "қайда", "осы", "күні", "күнгі", "күн", "билет", "билеттер",
            "что", "есть", "на", "в", "во", "и", "с", "по", "к", "для", "мне", "где", "куда", "покажи", "найди",
            "какие", "какой", "эту", "этой", "этот", "эти", "этих", "ближайшие", "сходить", "пойти", "билеты", "будет",
        )
        private val stopStems = listOf("мероприят", "событи")

        fun tokens(text: String): List<String> =
            text.lowercase().replace('ё', 'е').split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }

        /** Қазақ және орыс жалғауларын ескеру үшін сөздің соңын қысқартады. */
        private fun stem(word: String): String =
            if (word.length <= 4) word else word.dropLast(minOf(3, word.length - 4))

        private fun cityStem(name: String): String =
            name.lowercase().replace('ё', 'е').let { it.take(maxOf(4, it.length - 2)) }

        /** [cities]: қаланың қазақша және орысша атауы. */
        fun parse(text: String, cities: Collection<Pair<String, String>>, today: LocalDate): SmartQuery {
            val list = tokens(text)
            var range: DateRange? = null
            val categories = linkedSetOf<Category>()
            var kind: Kind? = null
            var city: String? = null
            var free = false
            val words = ArrayList<String>()
            val next = list.any { it.startsWith("келесі") || it.startsWith("следующ") }

            var i = 0
            while (i < list.size) {
                val t = list[i]
                val number = t.toIntOrNull()
                val month = if (number in 1..31 && i + 1 < list.size) monthOf(list[i + 1]) else null
                if (number != null && month != null) {
                    dateOf(number, month, today)?.let { range = DateRange.day(it) }
                    i += 2
                    continue
                }
                val weekday = weekdayStems.firstOrNull { t.startsWith(it.first) }?.second
                val category = categoryStems.firstOrNull { t.startsWith(it.first) }?.second
                val cityHit = cities.firstOrNull { (kk, ru) ->
                    (kk.isNotBlank() && t.startsWith(cityStem(kk))) || (ru.isNotBlank() && t.startsWith(cityStem(ru)))
                }
                when {
                    t.startsWith("бүгін") || t.startsWith("сегодня") -> range = DateRange.day(today)
                    t.startsWith("ертең") || t == "завтра" -> range = DateRange.day(today.plusDays(1))
                    t.startsWith("бүрсігүн") || t == "послезавтра" -> range = DateRange.day(today.plusDays(2))
                    t.startsWith("демалыс") || t.startsWith("выходн") -> {
                        val weekend = DateRange.weekend(today)
                        range = if (next) DateRange(
                            weekend.to.plusDays(6), weekend.to.plusDays(7)
                        ) else weekend
                    }
                    t.startsWith("апта") || t.startsWith("недел") -> range = if (next) {
                        val monday = today.with(TemporalAdjusters.next(DayOfWeek.MONDAY))
                        DateRange(monday, monday.plusDays(6))
                    } else DateRange.nextDays(today, 7)
                    t == "айда" || t == "ай" || t.startsWith("месяц") -> range = DateRange.nextDays(today, 30)
                    weekday != null -> range = DateRange.day(today.with(TemporalAdjusters.nextOrSame(weekday)))
                    category != null -> categories += category
                    t.startsWith("спорт") -> kind = Kind.SPORT
                    t.startsWith("мәдени") || t.startsWith("культур") -> kind = Kind.CULTURE
                    t.startsWith("тегін") || t.startsWith("бесплат") -> free = true
                    cityHit != null -> city = cityHit.first
                    t.startsWith("келесі") || t.startsWith("следующ") -> Unit
                    t in stopWords || stopStems.any { t.startsWith(it) } -> Unit
                    else -> words += t
                }
                i++
            }
            return SmartQuery(range, categories, kind, city, free, words)
        }

        private fun monthOf(token: String): Int? =
            monthStems.indexOfFirst { stems -> stems.any { token.startsWith(it) } }.takeIf { it >= 0 }?.plus(1)

        private fun dateOf(day: Int, month: Int, today: LocalDate): LocalDate? = runCatching {
            val date = LocalDate.of(today.year, month, day)
            if (date.isBefore(today)) date.plusYears(1) else date
        }.getOrNull()
    }
}
