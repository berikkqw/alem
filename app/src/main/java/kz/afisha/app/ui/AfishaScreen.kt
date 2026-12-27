package kz.afisha.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate
import kz.afisha.app.R
import kz.afisha.app.data.Event
import kz.afisha.app.data.Kind
import kz.afisha.app.data.ThemeMode
import kz.afisha.app.logic.SmartQuery
import kz.afisha.app.logic.toLocal

@Composable
fun AfishaScreen(state: UiState, vm: AppViewModel, loading: Boolean, dark: Boolean) {
    val s = LocalStrings.current
    val apiUrl by vm.apiUrl.collectAsStateWithLifecycle()
    var filtering by rememberSaveable { mutableStateOf(false) }
    // Мәтінді экранда ұстаймыз: әр әріпте деректер қорын күтпей, бірден көрінеді
    var query by rememberSaveable { mutableStateOf(state.filter.query) }
    val setQuery = { text: String ->
        query = text
        vm.setQuery(text)
    }
    val voice = rememberVoiceInput(onMissing = { vm.say(Message.VoiceMissing) }, onText = setQuery)

    // Басталып кеткен көрмелер бүгінгі топта тұрады
    val today = LocalDate.now()
    val groups = remember(state.visible, today) {
        state.visible.groupBy { maxOf(it.startAt.toLocal().toLocalDate(), today) }.toSortedMap()
    }
    val soon = remember(state.upcoming) { state.upcoming.distinctBy { it.venueKk }.take(6) }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.padding(start = 16.dp, end = 8.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BrandLogo()
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { vm.setTheme(if (dark) ThemeMode.LIGHT else ThemeMode.DARK) }) {
                Icon(
                    painterResource(if (dark) R.drawable.ic_sun else R.drawable.ic_moon),
                    contentDescription = if (dark) s.switchToLight else s.switchToDark,
                )
            }
        }
        Row(
            Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SearchField(query, setQuery, voice, Modifier.weight(1f))
            FilterButton(state.filter.count) { filtering = true }
        }
        ActiveFilters(state, vm)
        Understood(state.smart)

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (state.filter.isEmpty && soon.isNotEmpty()) {
                item(key = "soon") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(soon, key = { it.id }) { SoonCard(it) { vm.open(it.id) } }
                    }
                }
                if (apiUrl.isEmpty()) {
                    item(key = "sample") {
                        Text(
                            s.sampleNote, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            }
            if (state.visible.isEmpty()) {
                item(key = "empty") {
                    if (loading || !state.ready) {
                        Row(Modifier.fillMaxWidth().padding(48.dp), horizontalArrangement = Arrangement.Center) {
                            CircularProgressIndicator()
                        }
                    } else {
                        EmptyState(R.drawable.ic_search, s.nothingFound) {
                            if (!state.filter.isEmpty) {
                                OutlinedButton(onClick = {
                                    query = ""
                                    vm.resetFilter()
                                }) { Text(s.reset) }
                            }
                        }
                    }
                }
            }
            groups.forEach { (day, events) ->
                item(key = "day-$day") { DayHeader(day) }
                items(events, key = { it.id }) { event ->
                    val mark = state.saved.marks[event.id]
                    EventTicketCard(
                        event = event,
                        onClick = { vm.open(event.id) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                        mark = when {
                            state.planned.any { it.id == event.id } -> R.drawable.ic_ticket
                            mark?.favorite == true -> R.drawable.ic_heart_filled
                            else -> null
                        },
                    )
                }
            }
        }
    }

    if (filtering) FilterSheet(state, vm) { filtering = false }
}

/** Белгі мен ат: Нұр Әлем шары және älem жазуы. */
@Composable
private fun BrandLogo() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(R.drawable.logo_mark), contentDescription = null, Modifier.size(34.dp))
        Spacer(Modifier.width(10.dp))
        Image(
            painterResource(R.drawable.logo_word), contentDescription = "älem",
            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onBackground),
            contentScale = ContentScale.FillHeight, modifier = Modifier.height(32.dp),
        )
    }
}

/** Жақындағы іс-шараның үлкен фотолы карточкасы. */
@Composable
private fun SoonCard(event: Event, onClick: () -> Unit) {
    val s = LocalStrings.current
    val start = event.startAt.toLocal()
    Box(
        Modifier.width(288.dp).height(196.dp).clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick)
    ) {
        VenuePhoto(event, Modifier.fillMaxSize().photoScrim())
        Column(
            Modifier.padding(12.dp).clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.tertiary).padding(horizontal = 10.dp, vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val ink = MaterialTheme.colorScheme.onTertiary
            Text("${start.dayOfMonth}", style = posterStyle(26), color = ink)
            Text(
                s.month(start.toLocalDate()), style = MaterialTheme.typography.labelSmall, color = ink,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
        Column(Modifier.align(Alignment.BottomStart).padding(14.dp)) {
            Text(
                s.title(event), style = posterStyle(20), color = Color.White,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${s.startTime(event)} · ${s.venue(event)}", style = MaterialTheme.typography.bodySmall,
                color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DayHeader(day: LocalDate) {
    val s = LocalStrings.current
    Row(
        Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("${day.dayOfMonth}", style = posterStyle(34))
        Column {
            Text(s.month(day), style = MaterialTheme.typography.titleSmall)
            Text(
                s.dayName(day)?.let { "$it, ${s.weekday(day)}" } ?: s.weekday(day),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit, onVoice: () -> Unit, modifier: Modifier) {
    val s = LocalStrings.current
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value = query,
        onValueChange = onChange,
        modifier = modifier,
        placeholder = { Text(s.searchHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
        trailingIcon = {
            // Мәтін терілсе тазалау, бос болса дауыс батырмасы: орын аз алады
            if (query.isNotEmpty()) {
                IconButton(onClick = { onChange("") }) {
                    Icon(painterResource(R.drawable.ic_close), contentDescription = s.clear)
                }
            } else {
                IconButton(onClick = onVoice) {
                    Icon(
                        painterResource(R.drawable.ic_mic), contentDescription = s.voiceSearch,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
    )
}

/** Сөйлемнен не түсінгенімізді көрсетеді, сонда нәтиже неге осындай екені анық болады. */
@Composable
private fun Understood(q: SmartQuery) {
    val s = LocalStrings.current
    val parts = buildList {
        q.range?.let { add(s.range(it)) }
        q.categories.forEach { add(s.category(it)) }
        q.kind?.let { add(if (it == Kind.SPORT) s.sport else s.culture) }
        q.city?.let { add(it) }
        if (q.free) add(s.free)
        if (q.words.isNotEmpty()) add("«${q.words.joinToString(" ")}»")
    }
    if (parts.isEmpty()) return
    Text(
        "${s.understood} ${parts.joinToString(" + ")}",
        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
    )
}
