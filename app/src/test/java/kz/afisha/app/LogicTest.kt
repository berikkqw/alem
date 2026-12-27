package kz.afisha.app

import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kz.afisha.app.data.Category
import kz.afisha.app.data.Event
import kz.afisha.app.data.EventJson
import kz.afisha.app.data.Kind
import kz.afisha.app.logic.Conflicts
import kz.afisha.app.logic.DAY_MS
import kz.afisha.app.logic.DateRange
import kz.afisha.app.logic.Reason
import kz.afisha.app.logic.Recommender
import kz.afisha.app.logic.SmartQuery
import kz.afisha.app.logic.isIn
import kz.afisha.app.logic.reminderDelay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LogicTest {
    private val zone = ZoneId.systemDefault()
    private val friday = LocalDate.of(2026, 12, 25)
    private val cities = listOf("Алматы" to "Алматы", "Астана" to "Астана", "Қарағанды" to "Караганда")

    private fun at(day: Int, hour: Int, minute: Int = 0) =
        LocalDateTime.of(2026, 12, day, hour, minute).atZone(zone).toInstant().toEpochMilli()

    private fun event(
        id: String, start: Long, minutes: Int = 120, category: Category = Category.CONCERT,
        city: String = "Алматы", venue: String = "Клуб", tags: String = "", price: Int = 1000, title: String = id,
    ) = Event(id, title, title, category, city, city, venue, venue, "", "", start, start + minutes * 60_000L, price, tags, loadedAt = 0)

    private fun ask(text: String) = SmartQuery.parse(text, cities, friday)

    // Іздеу

    @Test fun kazakhSentence() {
        val q = ask("Сенбідегі тегін концерттер Алматыда")
        assertEquals(DateRange.day(LocalDate.of(2026, 12, 26)), q.range)
        assertEquals(setOf(Category.CONCERT), q.categories)
        assertTrue(q.free)
        assertEquals("Алматы", q.city)
        assertEquals(emptyList<String>(), q.words)
    }

    @Test fun russianSentence() {
        val q = ask("Покажи спортивные события в Астане в выходные")
        assertEquals(DateRange(LocalDate.of(2026, 12, 26), LocalDate.of(2026, 12, 27)), q.range)
        assertEquals(Kind.SPORT, q.kind)
        assertEquals("Астана", q.city)
        assertEquals(emptyList<String>(), q.words)
    }

    @Test fun weekdaysAreNotConfused() {
        assertEquals(LocalDate.of(2026, 12, 28), ask("дүйсенбіде").range?.from)
        assertEquals(LocalDate.of(2026, 12, 27), ask("жексенбі").range?.from)
        assertEquals(LocalDate.of(2026, 12, 31), ask("бейсенбі").range?.from)
        assertEquals(friday, ask("жұма").range?.from)
    }

    @Test fun datesWithMonth() {
        assertEquals(LocalDate.of(2026, 12, 27), ask("27 желтоқсанда").range?.from)
        assertEquals(LocalDate.of(2027, 1, 5), ask("футбол 5 января").range?.from)
        assertNull(ask("31 ақпан").range)
        // Айдың аты санынсыз келсе, ол іздеу сөзі
        assertEquals(listOf("наурыз"), ask("Наурыз").words)
    }

    @Test fun nextWeek() {
        assertEquals(DateRange(LocalDate.of(2026, 12, 28), LocalDate.of(2027, 1, 3)), ask("келесі аптада").range)
        assertEquals(DateRange(LocalDate.of(2027, 1, 2), LocalDate.of(2027, 1, 3)), ask("келесі демалыс").range)
    }

    @Test fun wordEndingsMatch() {
        val opera = event("1", at(26, 18), category = Category.THEATRE, title = "«Абай» операсы")
        assertTrue(ask("операға").matches(opera))
        assertTrue(ask("абай").matches(opera))
        assertFalse(ask("балет").matches(opera))
    }

    // Күн сүзгісі

    @Test fun weekendRange() {
        val weekend = DateRange(LocalDate.of(2026, 12, 26), LocalDate.of(2026, 12, 27))
        assertEquals(weekend, DateRange.weekend(friday))
        assertEquals(weekend, DateRange.weekend(LocalDate.of(2026, 12, 26)))
        assertEquals(DateRange.day(LocalDate.of(2026, 12, 27)), DateRange.weekend(LocalDate.of(2026, 12, 27)))
    }

    @Test fun longEventIsInsideRange() {
        val expo = event("e", at(20, 10), minutes = 10 * 1440)
        assertTrue(expo.isIn(DateRange.day(friday)))
        assertFalse(expo.isIn(DateRange.day(LocalDate.of(2026, 12, 31))))
        // Түн ортасында біткен концерт келесі күнге өтпейді
        assertFalse(event("n", at(25, 22)).isIn(DateRange.day(LocalDate.of(2026, 12, 26))))
    }

    // Еске салу

    @Test fun reminderIsOneDayBefore() {
        val start = at(27, 19)
        assertEquals(DAY_MS, reminderDelay(start, start - 2 * DAY_MS))
        assertEquals(0L, reminderDelay(start, start - 60_000))
        assertNull(reminderDelay(start, start))
    }

    // Қақтығыс

    @Test fun conflicts() {
        val a = event("a", at(26, 18))                                   // 18:00–20:00
        val overlap = event("b", at(26, 19), venue = "Театр")
        val tight = event("c", at(26, 20, 30), venue = "Театр")
        val fine = event("d", at(26, 21), venue = "Театр")
        val sameHall = event("e", at(26, 20))
        val farCity = event("f", at(26, 23), city = "Астана")
        assertTrue(Conflicts.between(a, overlap)!!.overlaps)
        assertEquals(30L, Conflicts.between(tight, a)!!.gapMinutes)
        assertFalse(Conflicts.between(a, tight)!!.overlaps)
        assertNull(Conflicts.between(a, fine))
        assertNull(Conflicts.between(a, sameHall))
        assertNotNull(Conflicts.between(a, farCity))
        assertNull(Conflicts.between(a, event("x", at(20, 10), minutes = 10 * 1440, venue = "Музей")))
        assertEquals(1, Conflicts.findAll(listOf(a, a, overlap)).size)
    }

    @Test fun alternativesFitThePlan() {
        val a = event("a", at(26, 18))
        val b = event("b", at(26, 19), venue = "Театр")
        val stillClashes = event("c", at(26, 18, 30), venue = "Зал")
        val good = event("d", at(27, 19), venue = "Зал")
        val sport = event("s", at(27, 12), category = Category.FOOTBALL)
        val found = Conflicts.alternatives(b, listOf(a, b, stillClashes, good, sport), listOf(a, b), now = at(25, 12))
        assertEquals(listOf("d"), found.map { it.id })
    }

    // Ұсыныс

    @Test fun recommendsSimilarAndExplains() {
        val liked = event("l", at(20, 20), tags = "jazz")
        val jazz = event("j", at(27, 20), tags = "jazz")
        val rock = event("r", at(27, 20), tags = "rock")
        val hockey = event("h", at(27, 12), category = Category.HOCKEY, city = "Астана", price = 0)
        val picks = Recommender(zone).recommend(
            listOf(hockey, rock, jazz, liked), listOf(Recommender.Signal(liked, Recommender.TICKET)), emptySet(),
        )
        assertEquals("j", picks.first().event.id)
        assertFalse(picks.any { it.event.id == "l" || it.event.id == "h" })
        assertTrue(Reason.ByTag("jazz") in picks.first().reasons)
        assertTrue(picks.all { it.percent in 25..99 })
    }

    @Test fun emptyTasteGivesNothingAndInterestsStart() {
        val list = listOf(event("a", at(26, 18)), event("h", at(26, 18), category = Category.HOCKEY))
        assertTrue(Recommender(zone).recommend(list, emptyList(), emptySet()).isEmpty())
        assertEquals("h", Recommender(zone).recommend(list, emptyList(), setOf(Category.HOCKEY)).first().event.id)
    }

    // JSON

    @Test fun bundledListIsValid() {
        val text = File("src/main/assets/events.json").readText()
        val events = EventJson.parse(text, friday, zone, stamp = 7)
        assertEquals(26, events.size)
        assertEquals(26, events.map { it.id }.toSet().size)
        assertTrue(events.none { it.category == Category.OTHER || it.endAt <= it.startAt })
        // Әр іс-шара картада тұрады және фотосы мен авторы бар. Қазақстан шегі: 40..56, 46..88
        assertTrue(events.all { it.lat!! in 40.0..56.0 && it.lng!! in 46.0..88.0 })
        assertTrue(events.all { it.photo!!.startsWith("https://commons.wikimedia.org/") && it.photoCredit != null })
        assertTrue(events.all { it.titleKk.isNotBlank() && it.titleRu.isNotBlank() && it.loadedAt == 7L })
    }

    @Test fun apiFormat() {
        val events = EventJson.parse(
            """[{"id":5,"title":"Jazz","category":"concert","city":{"ru":"Астана"},"start":"2026-12-26T19:00","tags":["Jazz"]},
                {"id":6,"title":"Бұзық жазба","start":"қате"},
                {"id":7,"title":"Offset","start":"2026-12-26T19:00:00+05:00","end":"2026-12-26T20:00:00+05:00"}]""",
            friday, zone, 0,
        )
        assertEquals(listOf("5", "7"), events.map { it.id })
        assertEquals(at(26, 19), events[0].startAt)
        assertEquals("Астана", events[0].cityKk)
        assertNull(events[0].lat)
        assertNull(events[0].photo)
        assertEquals("jazz", events[0].tags)
        assertEquals(3_600_000L, events[1].endAt - events[1].startAt)
    }
}
