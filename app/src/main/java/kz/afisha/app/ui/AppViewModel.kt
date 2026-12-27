package kz.afisha.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kz.afisha.app.AfishaApp
import kz.afisha.app.data.Category
import kz.afisha.app.data.Event
import kz.afisha.app.data.Mark
import kz.afisha.app.data.Note
import kz.afisha.app.data.ThemeMode
import kz.afisha.app.data.Ticket
import kz.afisha.app.logic.Conflict
import kz.afisha.app.logic.Conflicts
import kz.afisha.app.logic.DateRange
import kz.afisha.app.logic.Pick
import kz.afisha.app.logic.Recommender
import kz.afisha.app.logic.SmartQuery
import kz.afisha.app.logic.isIn
import kz.afisha.app.remind.Reminders

enum class Preset { ALL, TODAY, TOMORROW, WEEKEND, WEEK, CUSTOM }

data class Filter(
    val query: String = "",
    val preset: Preset = Preset.ALL,
    val custom: DateRange? = null,
    val categories: Set<Category> = emptySet(),
    /** Қаланың қазақша атауы. */
    val city: String? = null,
) {
    fun range(today: LocalDate): DateRange? = when (preset) {
        Preset.ALL -> null
        Preset.TODAY -> DateRange.day(today)
        Preset.TOMORROW -> DateRange.day(today.plusDays(1))
        Preset.WEEKEND -> DateRange.weekend(today)
        Preset.WEEK -> DateRange.nextDays(today, 7)
        Preset.CUSTOM -> custom
    }
    /** Іздеу мәтінінен бөлек, батырма астына жиналған сүзгілер саны. */
    val count: Int get() = categories.size + (if (preset == Preset.ALL) 0 else 1) + (if (city == null) 0 else 1)
    val isEmpty: Boolean get() = query.isBlank() && count == 0
}

data class Saved(
    val events: List<Event> = emptyList(),
    val tickets: List<Ticket> = emptyList(),
    val notes: Map<String, Note> = emptyMap(),
    val marks: Map<String, Mark> = emptyMap(),
)

/** Картадағы орын және онда өтетін алдағы іс-шаралар. */
data class Place(val key: String, val lat: Double, val lng: Double, val events: List<Event>) {
    val event: Event get() = events.first()
}

data class UiState(
    /** Room-нан алғашқы деректер келді ме. Келгенше «бос» деп көрсетпейміз. */
    val ready: Boolean = false,
    val saved: Saved = Saved(),
    val byId: Map<String, Event> = emptyMap(),
    val filter: Filter = Filter(),
    val smart: SmartQuery = SmartQuery(),
    /** Сүзгіден өткен алдағы іс-шаралар. */
    val visible: List<Event> = emptyList(),
    val upcoming: List<Event> = emptyList(),
    val places: List<Place> = emptyList(),
    /** Қалалар: қазақша атауы -> сол қаладағы іс-шара. */
    val cities: Map<String, Event> = emptyMap(),
    val picks: List<Pick> = emptyList(),
    /** Билеті бар алдағы іс-шаралар және олардың арасындағы қақтығыстар. */
    val planned: List<Event> = emptyList(),
    val conflicts: List<Conflict> = emptyList(),
    val interests: Set<Category> = emptySet(),
)

sealed interface Message {
    data object NoteSaved : Message
    data object TicketSaved : Message
    data object Loaded : Message
    data object TestSent : Message
    data object VoiceMissing : Message
    data object NoPermission : Message
    data class LoadFailed(val reason: String) : Message
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = (app as AfishaApp).repository
    private val recommender = Recommender()

    val russian = repository.prefs.russian
    val apiUrl = repository.prefs.apiUrl
    val theme = repository.prefs.theme

    private val filter = MutableStateFlow(Filter())

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading

    private val _openEvent = MutableStateFlow<String?>(null)
    val openEvent: StateFlow<String?> = _openEvent

    private val _messages = Channel<Message>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    private val saved = combine(
        repository.dao.events(), repository.dao.tickets(), repository.dao.notes(), repository.dao.marks(),
    ) { events, tickets, notes, marks ->
        Saved(events, tickets, notes.associateBy { it.eventId }, marks.associateBy { it.eventId })
    }

    val state: StateFlow<UiState> =
        combine(saved, filter, repository.prefs.interests) { s, f, i -> build(s, f, i) }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    init {
        refresh(silent = true)
    }

    private fun build(s: Saved, f: Filter, interests: Set<Category>): UiState {
        val now = System.currentTimeMillis()
        val today = LocalDate.now()
        val byId = s.events.associateBy { it.id }
        val upcoming = s.events.filter { it.endAt > now }

        // Чиппен таңдалған сүзгі сөйлемдегіден басым болады
        val parsed = SmartQuery.parse(f.query, s.events.map { it.cityKk to it.cityRu }.distinct(), today)
        val smart = parsed.copy(
            range = if (f.preset == Preset.ALL) parsed.range else null,
            categories = if (f.categories.isEmpty()) parsed.categories else emptySet(),
            city = if (f.city == null) parsed.city else null,
        )
        val range = f.range(today)
        val visible = upcoming.filter { e ->
            (range == null || e.isIn(range)) &&
                (f.categories.isEmpty() || e.category in f.categories) &&
                (f.city == null || e.cityKk == f.city) &&
                smart.matches(e)
        }

        val planned = s.tickets.mapNotNull { byId[it.eventId] }.filter { it.endAt > now }.distinctBy { it.id }
        return UiState(
            ready = true, saved = s, byId = byId, filter = f, smart = smart, visible = visible, upcoming = upcoming,
            places = places(upcoming),
            cities = upcoming.filter { it.cityKk.isNotBlank() }.associateBy { it.cityKk },
            picks = recommender.recommend(upcoming, signals(s, byId), interests),
            planned = planned, conflicts = Conflicts.findAll(planned), interests = interests,
        )
    }

    private fun places(upcoming: List<Event>): List<Place> = upcoming
        .filter { it.lat != null && it.lng != null }
        .groupBy { "${it.cityKk}/${it.venueKk}" }
        .map { (key, events) -> Place(key, events.first().lat!!, events.first().lng!!, events) }

    private fun signals(s: Saved, byId: Map<String, Event>): List<Recommender.Signal> {
        val weights = HashMap<String, Double>()
        fun add(id: String, weight: Double) { weights[id] = (weights[id] ?: 0.0) + weight }
        s.tickets.map { it.eventId }.distinct().forEach { add(it, Recommender.TICKET) }
        s.marks.values.forEach {
            if (it.favorite) add(it.eventId, Recommender.FAVORITE)
            if (it.remind) add(it.eventId, Recommender.REMINDER)
        }
        s.notes.keys.forEach { add(it, Recommender.NOTE) }
        return weights.mapNotNull { (id, weight) -> byId[id]?.let { Recommender.Signal(it, weight) } }
    }

    fun refresh(silent: Boolean = false) {
        if (_loading.value) return
        _loading.value = true
        viewModelScope.launch {
            try {
                repository.refresh()
                if (!silent) say(Message.Loaded)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                say(Message.LoadFailed(e.message ?: e.javaClass.simpleName))
            } finally {
                _loading.value = false
            }
        }
    }

    fun say(message: Message) { _messages.trySend(message) }

    fun setQuery(text: String) = filter.update { it.copy(query = text) }
    fun setPreset(preset: Preset) = filter.update { it.copy(preset = preset, custom = null) }
    fun setCustomRange(range: DateRange) = filter.update { it.copy(preset = Preset.CUSTOM, custom = range) }
    fun toggleCategory(c: Category) = filter.update {
        it.copy(categories = if (c in it.categories) it.categories - c else it.categories + c)
    }
    fun setCity(city: String?) = filter.update { it.copy(city = city) }
    fun resetFilter() { filter.value = Filter() }
    fun clearChips() = filter.update { Filter(query = it.query) }

    fun open(eventId: String?) { _openEvent.value = eventId }

    fun setTheme(mode: ThemeMode) = repository.prefs.setTheme(mode)
    fun setRussian(value: Boolean) = repository.prefs.setRussian(value)
    fun toggleInterest(c: Category) = repository.prefs.toggleInterest(c)
    fun setApiUrl(url: String) {
        repository.prefs.setApiUrl(url)
        refresh()
    }

    fun toggleFavorite(id: String) { viewModelScope.launch { repository.toggleFavorite(id) } }
    fun setRemind(event: Event, on: Boolean) { viewModelScope.launch { repository.setRemind(event, on) } }

    fun saveNote(id: String, text: String) {
        viewModelScope.launch {
            repository.saveNote(id, text)
            say(Message.NoteSaved)
        }
    }

    fun addTicket(event: Event, code: String, format: String, seat: String) {
        viewModelScope.launch {
            repository.addTicket(event, code, format, seat)
            say(Message.TicketSaved)
        }
    }

    fun deleteTicket(ticket: Ticket) { viewModelScope.launch { repository.dao.deleteTicket(ticket) } }

    fun testReminder() {
        val s = state.value
        val event = s.planned.firstOrNull() ?: s.upcoming.firstOrNull() ?: return
        Reminders.test(getApplication(), event.id)
        say(Message.TestSent)
    }
}
