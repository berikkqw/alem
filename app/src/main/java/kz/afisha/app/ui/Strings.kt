package kz.afisha.app.ui

import androidx.compose.runtime.staticCompositionLocalOf
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kz.afisha.app.data.Category
import kz.afisha.app.data.Event
import kz.afisha.app.logic.Conflict
import kz.afisha.app.logic.DateRange
import kz.afisha.app.logic.Reason
import kz.afisha.app.logic.toLocal

val LocalStrings = staticCompositionLocalOf { Strings(false) }

/** Барлық мәтін екі тілде бір жерде тұрады, сондықтан тіл қосымшаны қайта қоспай-ақ ауысады. */
class Strings(val russian: Boolean) {
    private fun t(kk: String, ru: String) = if (russian) ru else kk

    // Мәзір
    val afisha = t("Афиша", "Афиша")
    val forYou = t("Сізге", "Для вас")
    val tickets = t("Билеттер", "Билеты")
    val settings = t("Баптау", "Настройки")
    val map = t("Карта", "Карта")

    // Тема
    val theme = t("Көрініс", "Оформление")
    val themeSystem = t("Телефондағыдай", "Как в телефоне")
    val themeLight = t("Күндізгі", "Дневная")
    val themeDark = t("Түнгі", "Ночная")
    val switchToDark = t("Түнгі режимге ауысу", "Включить ночной режим")
    val switchToLight = t("Күндізгі режимге ауысу", "Включить дневной режим")

    // Сүзгі
    val filters = t("Сүзгі", "Фильтр")
    val whenLabel = t("Қашан", "Когда")
    val whatLabel = t("Не", "Что")
    val whereLabel = t("Қай қалада", "Город")
    val remove = t("Алып тастау", "Убрать")
    fun showCount(n: Int) = t("$n іс-шараны көрсету", "Показать: $n")

    // Карта
    val route = t("Маршрут", "Маршрут")
    val openGoogleMaps = t("Google Maps-та ашу", "Открыть в Google Maps")
    val noPlaces = t("Картада көрсететін орын жоқ", "Нет мест для показа на карте")
    fun eventCount(n: Int) = t("$n іс-шара", "Событий: $n")
    fun photoBy(credit: String) = t("Фото: $credit", "Фото: $credit")

    // Афиша
    val searchHint = t("Сенбідегі концерттер", "Концерты в субботу")
    val understood = t("Түсіндім:", "Понял:")
    val all = t("Барлығы", "Все")
    val today = t("Бүгін", "Сегодня")
    val tomorrow = t("Ертең", "Завтра")
    val weekend = t("Демалыс", "Выходные")
    val week = t("7 күн", "7 дней")
    val pickDates = t("Күн таңдау", "Выбрать даты")
    val pickDatesHint = t("Бірінші және соңғы күнді басыңыз", "Нажмите первый и последний день")
    val nothingFound = t("Бұл сүзгіге сай іс-шара жоқ", "По этому фильтру событий нет")
    val reset = t("Сүзгіні тазалау", "Сбросить фильтр")
    val sampleNote = t(
        "Үлгі тізім көрсетіліп тұр. Нақты іс-шаралар үшін Баптауда API сілтемесін қойыңыз.",
        "Показан демонстрационный список. Для реальных событий укажите ссылку API в настройках.",
    )
    val loading = t("Жүктелуде", "Загрузка")
    val free = t("Тегін", "Бесплатно")
    val sport = t("Спорт", "Спорт")
    val culture = t("Мәдениет", "Культура")
    val voiceSearch = t("Дауыспен іздеу", "Голосовой поиск")
    val voiceMissing = t(
        "Телефонда дауыс тану қызметі жоқ. Google қосымшасын орнатыңыз.",
        "На телефоне нет распознавания речи. Установите приложение Google.",
    )
    val clear = t("Тазалау", "Очистить")

    // Іс-шара
    val back = t("Артқа", "Назад")
    val favorite = t("Таңдаулы", "Избранное")
    val share = t("Бөлісу", "Поделиться")
    
    val saveTicket = t("Билетті сақтау", "Сохранить билет")
    val myTickets = t("Менің билеттерім", "Мои билеты")
    val note = t("Заметка", "Заметка")
    val noteHint = t("Мысалы: Айгүлмен кіреберісте кездесеміз", "Например: встречаемся с Айгуль у входа")
    val save = t("Сақтау", "Сохранить")
    val noteSaved = t("Заметка сақталды", "Заметка сохранена")
    val remindDayBefore = t("Бір күн бұрын еске салу", "Напомнить за день")
    val remindSoon = t(
        "Бір күннен аз қалды, хабарлама бірден келеді",
        "До начала меньше суток, уведомление придёт сразу",
    )
    fun remindAt(e: Event): String {
        val at = e.startAt.toLocal().minusDays(1)
        return "${date(at.toLocalDate())}, ${time(at.hour, at.minute)}"
    }
    val noPermission = t(
        "Хабарландыруға рұқсат жоқ. Телефон баптауынан қосыңыз.",
        "Нет разрешения на уведомления. Включите его в настройках телефона.",
    )
    val reminders = t("Еске салу", "Напоминания")
    val about = t("Сипаттама", "Описание")

    // Билет
    val noTickets = t("Әзірге билет жоқ", "Билетов пока нет")
    val noTicketsHint = t(
        "Билеттегі QR не штрихкодты сканерлеңіз, ол осында сақталады.",
        "Отсканируйте QR или штрихкод билета, и он сохранится здесь.",
    )
    val scan = t("Сканерлеу", "Сканировать")
    val scanPrompt = t("QR не штрихкодты жақтауға келтіріңіз", "Наведите рамку на QR или штрихкод")
    val ticketCode = t("Билет коды", "Код билета")
    val codeHint = t("Сканерлеңіз немесе қолмен теріңіз", "Отсканируйте или введите вручную")
    val seat = t("Орын (міндетті емес)", "Место (необязательно)")
    val seatHint = t("Қатар 5, орын 12", "Ряд 5, место 12")
    val chooseEvent = t("Бұл қай іс-шараның билеті?", "На какое событие этот билет?")
    val ticketSaved = t("Билет сақталды, бір күн бұрын еске саламыз", "Билет сохранён, напомним за день")
    val showAtEntrance = t("Кіреберісте осы кодты көрсетіңіз", "Покажите этот код на входе")
    val codeUnreadable = t("Бұл кодты сурет қылу мүмкін емес", "Этот код нельзя показать картинкой")
    val delete = t("Өшіру", "Удалить")
    val deleteTicket = t("Билетті өшіру керек пе?", "Удалить билет?")
    val cancel = t("Бас тарту", "Отмена")
    val close = t("Жабу", "Закрыть")
    val done = t("Дайын", "Готово")
    val past = t("Өткен", "Прошедшие")

    // Қақтығыс
    val conflictTitle = t("Уақыт қақтығысы", "Пересечение по времени")
    val conflictWithTicket = t("Билетіңізбен қақтығысады", "Пересекается с вашим билетом")
    val insteadOf = t("Орнына баруға болады:", "Чем можно заменить:")
    fun conflict(c: Conflict): String {
        val pair = "«${title(c.first)}» ${t("және", "и")} «${title(c.second)}»"
        return if (c.overlaps) {
            t("$pair бір уақытқа түседі", "$pair идут одновременно")
        } else {
            t(
                "$pair арасында ${duration(c.gapMinutes)} ғана бар, жолға жетпеуі мүмкін",
                "$pair: между ними всего ${duration(c.gapMinutes)}, можно не успеть доехать",
            )
        }
    }
    private fun duration(minutes: Long): String {
        val h = minutes / 60
        val m = minutes % 60
        return listOfNotNull(
            if (h > 0) "$h ${t("сағ", "ч")}" else null,
            if (m > 0 || h == 0L) "$m ${t("мин", "мин")}" else null,
        ).joinToString(" ")
    }

    // Сізге
    val interests = t("Не қызықтырады?", "Что вам интересно?")
    val interestsHint = t(
        "Бірнешеуін таңдаңыз. Билет пен таңдаулыларыңыз көбейген сайын ұсыныс дәлденеді.",
        "Выберите несколько. Чем больше билетов и избранного, тем точнее подборка.",
    )
    val noPicks = t("Санат таңдасаңыз, ұсыныс осында шығады", "Выберите категории, и здесь появится подборка")
    val onDevice = t("Есеп телефонда жасалады, деректер ешқайда жіберілмейді", "Расчёт идёт на телефоне, данные никуда не отправляются")
    fun match(percent: Int) = t("$percent% сәйкес", "$percent% совпадение")
    fun reasons(list: List<Reason>): String = list.joinToString(" · ") { reason(it) }
    private fun reason(r: Reason): String = when (r) {
        is Reason.ByCategory -> category(r.category)
        is Reason.ByTag -> tag(r.tag)
        is Reason.ByCity -> city(r.event)
        Reason.Weekend -> t("демалыс күні", "выходной день")
        Reason.Free -> t("тегін", "бесплатно")
    }

    // Баптау
    val language = t("Тіл", "Язык")
    val source = t("Іс-шаралар көзі", "Источник событий")
    val apiLabel = t("API сілтемесі (https)", "Ссылка API (https)")
    val apiHint = t("Бос қалдырсаңыз, ішкі үлгі тізім қолданылады", "Если пусто, используется встроенный список")
    val load = t("Жүктеу", "Загрузить")
    val httpsOnly = t("Сілтеме https:// деп басталуы керек", "Ссылка должна начинаться с https://")
    val loaded = t("Тізім жаңартылды", "Список обновлён")
    fun loadFailed(reason: String) = t(
        "Жүктеу мүмкін болмады, сақталған тізім көрсетілді ($reason)",
        "Не удалось загрузить, показан сохранённый список ($reason)",
    )
    val testReminder = t("Хабарламаны тексеру", "Проверить уведомление")
    val testReminderHint = t(
        "Үлгі хабарлама 10 секундтан кейін келеді. Қосымшаны жауып тұрсаңыз да болады.",
        "Пример придёт через 10 секунд. Приложение можно свернуть.",
    )
    val send = t("Жіберу", "Отправить")
    val testSent = t("10 секундтан кейін хабарлама келеді", "Уведомление придёт через 10 секунд")

    // Деректер
    fun title(e: Event) = if (russian) e.titleRu else e.titleKk
    fun city(e: Event) = if (russian) e.cityRu else e.cityKk
    fun venue(e: Event) = if (russian) e.venueRu else e.venueKk
    fun about(e: Event) = if (russian) e.aboutRu else e.aboutKk
    fun price(e: Event): String = if (e.price == 0) free else {
        val amount = e.price.toString().reversed().chunked(3).joinToString("\u00A0").reversed()
        t("$amount\u00A0₸ бастап", "от $amount\u00A0₸")
    }

    fun category(c: Category): String = when (c) {
        Category.CONCERT -> t("Концерт", "Концерт")
        Category.THEATRE -> t("Театр", "Театр")
        Category.EXHIBITION -> t("Көрме", "Выставка")
        Category.FESTIVAL -> t("Фестиваль", "Фестиваль")
        Category.FOOTBALL -> t("Футбол", "Футбол")
        Category.HOCKEY -> t("Хоккей", "Хоккей")
        Category.BASKETBALL -> t("Баскетбол", "Баскетбол")
        Category.FIGHT -> t("Жекпе-жек", "Единоборства")
        Category.RUN -> t("Жүгіру", "Бег")
        Category.OTHER -> t("Басқа", "Другое")
    }

    private fun tag(tag: String): String = when (tag) {
        "jazz" -> t("джаз", "джаз")
        "classical" -> t("классика", "классика")
        "opera" -> t("опера", "опера")
        "ballet" -> t("балет", "балет")
        "rock" -> t("рок", "рок")
        "pop" -> t("поп", "поп")
        "folk" -> t("дәстүрлі музыка", "народная музыка")
        "drama" -> t("драма", "драма")
        "comedy" -> t("комедия", "комедия")
        "family" -> t("отбасымен", "для всей семьи")
        "art" -> t("сурет өнері", "искусство")
        "history" -> t("тарих", "история")
        "food" -> t("тағам", "еда")
        "cinema" -> t("кино", "кино")
        "outdoor" -> t("ашық аспан астында", "на воздухе")
        "league" -> t("чемпионат", "чемпионат")
        "national" -> t("ұлттық спорт", "национальный спорт")
        "books" -> t("кітап", "книги")
        else -> tag
    }

    // Күн мен уақыт
    private val monthsKk = listOf(
        "қаңтар", "ақпан", "наурыз", "сәуір", "мамыр", "маусым",
        "шілде", "тамыз", "қыркүйек", "қазан", "қараша", "желтоқсан",
    )
    private val monthsRu = listOf(
        "января", "февраля", "марта", "апреля", "мая", "июня",
        "июля", "августа", "сентября", "октября", "ноября", "декабря",
    )
    private val daysKk = listOf("дүйсенбі", "сейсенбі", "сәрсенбі", "бейсенбі", "жұма", "сенбі", "жексенбі")
    private val daysRu = listOf("понедельник", "вторник", "среда", "четверг", "пятница", "суббота", "воскресенье")

    fun month(date: LocalDate) = (if (russian) monthsRu else monthsKk)[date.monthValue - 1]
    fun weekday(date: LocalDate) = (if (russian) daysRu else daysKk)[date.dayOfWeek.value - 1]
    fun date(date: LocalDate) = "${date.dayOfMonth} ${month(date)}"
    fun time(hour: Int, minute: Int) = "%02d:%02d".format(java.util.Locale.ROOT, hour, minute)
    fun startTime(e: Event) = e.startAt.toLocal().let { time(it.hour, it.minute) }

    fun range(r: DateRange): String = when {
        r.from == r.to -> dayName(r.from) ?: date(r.from)
        r.from.month == r.to.month -> "${r.from.dayOfMonth}–${date(r.to)}"
        else -> "${date(r.from)} – ${date(r.to)}"
    }

    fun dayName(date: LocalDate): String? = when (ChronoUnit.DAYS.between(LocalDate.now(), date)) {
        0L -> today
        1L -> tomorrow
        else -> null
    }

    /** "Ертең, 19:00" немесе "27 желтоқсан, жексенбі, 19:00". */
    fun whenText(e: Event): String {
        val start = e.startAt.toLocal()
        val end = e.endAt.toLocal()
        val day = start.toLocalDate()
        val name = dayName(day) ?: "${date(day)}, ${weekday(day)}"
        val until = if (ChronoUnit.HOURS.between(start, end) > 18) {
            t(" (${date(end.toLocalDate())} дейін)", " (до ${date(end.toLocalDate())})")
        } else ""
        return "$name, ${time(start.hour, start.minute)}$until"
    }
}
