package kz.afisha.app.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import kz.afisha.app.R
import kz.afisha.app.data.Event
import kz.afisha.app.logic.Conflicts
import kz.afisha.app.logic.DAY_MS
import kz.afisha.app.logic.toLocal

@Composable
fun EventScreen(
    event: Event,
    state: UiState,
    vm: AppViewModel,
    dark: Boolean,
    onAddTicket: () -> Unit,
    onRemind: (Boolean) -> Unit,
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val now = System.currentTimeMillis()
    val mark = state.saved.marks[event.id]
    val tickets = state.saved.tickets.filter { it.eventId == event.id }
    val conflicts = remember(event, state.planned) { Conflicts.with(event, state.planned) }
    val alternatives = remember(conflicts, state.upcoming) {
        if (conflicts.isEmpty()) emptyList()
        else Conflicts.alternatives(event, state.upcoming, state.planned, now)
    }

    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())) {
        Header(
            event, dark, mark?.favorite == true,
            onBack = { vm.open(null) }, onFavorite = { vm.toggleFavorite(event.id) },
        )

        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (conflicts.isNotEmpty()) {
                ConflictCard(
                    title = if (tickets.isEmpty()) s.conflictWithTicket else s.conflictTitle,
                    lines = conflicts.map { s.conflict(it) },
                    alternatives = alternatives,
                    onOpen = vm::open,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Fact(R.drawable.ic_calendar, s.whenText(event))
                Fact(R.drawable.ic_place, "${s.venue(event)}, ${s.city(event)}")
                Fact(R.drawable.ic_ticket, s.price(event))
            }

            Button(onClick = onAddTicket, modifier = Modifier.fillMaxWidth()) {
                Icon(painterResource(R.drawable.ic_ticket), contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(s.saveTicket)
            }
            OutlinedButton(onClick = { share(context, event, s) }, modifier = Modifier.fillMaxWidth()) {
                Icon(painterResource(R.drawable.ic_share), contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(s.share)
            }

            if (event.startAt > now) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(s.remindDayBefore, style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (event.startAt - now < DAY_MS) s.remindSoon else s.remindAt(event),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(checked = mark?.remind == true, onCheckedChange = onRemind)
                }
            }

            VenueSection(event, dark)

            if (tickets.isNotEmpty()) {
                Text(s.myTickets, style = MaterialTheme.typography.titleMedium)
                tickets.forEach { SavedTicket(it, event, onDelete = { vm.deleteTicket(it) }) }
            }

            val savedNote = state.saved.notes[event.id]?.text.orEmpty()
            var note by rememberSaveable(event.id, savedNote) { mutableStateOf(savedNote) }
            Text(s.note, style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = note, onValueChange = { note = it },
                modifier = Modifier.fillMaxWidth(), minLines = 3,
                placeholder = { Text(s.noteHint) }, shape = RoundedCornerShape(14.dp),
            )
            if (note.trim() != savedNote) {
                Button(onClick = {
                    focus.clearFocus()
                    vm.saveNote(event.id, note)
                }) { Text(s.save) }
            }

            if (s.about(event).isNotBlank()) {
                Text(s.about, style = MaterialTheme.typography.titleMedium)
                Text(s.about(event), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun Fact(icon: Int, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Өтетін жер: картадағы нүктесі, маршрут және фото авторы. */
@Composable
private fun VenueSection(event: Event, dark: Boolean) {
    val s = LocalStrings.current
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val lat = event.lat
        val lng = event.lng
        if (lat != null && lng != null) {
            val place = remember(event) { Place("event", lat, lng, listOf(event)) }
            Box(Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(20.dp))) {
                GoogleMapView(
                    places = listOf(place), selected = place.key, dark = dark, interactive = false,
                    onSelect = {}, modifier = Modifier.fillMaxSize(),
                )
                // Кішкентай карта бетті айналдыруға кедергі болмайды, басса Google Maps ашылады
                Box(
                    Modifier.fillMaxSize().clickable(onClickLabel = s.openGoogleMaps) { openMap(context, event, s) }
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { openRoute(context, event, s) }, modifier = Modifier.weight(1f)) {
                Icon(painterResource(R.drawable.ic_route), contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(s.route)
            }
            OutlinedButton(onClick = { openMap(context, event, s) }, modifier = Modifier.weight(1f)) {
                Icon(painterResource(R.drawable.ic_map), contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Google Maps", maxLines = 1)
            }
        }
        val credit = event.photoCredit
        if (event.photo != null && credit != null) {
            val page = event.photoPage
            Text(
                s.photoBy(credit), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = if (page == null) Modifier else Modifier.clickable { openLink(context, page) },
            )
        }
    }
}

@Composable
private fun Header(event: Event, dark: Boolean, favorite: Boolean, onBack: () -> Unit, onFavorite: () -> Unit) {
    val s = LocalStrings.current
    val day = event.startAt.toLocal().toLocalDate()
    LightStatusIcons(dark)
    Box(Modifier.fillMaxWidth().height(360.dp)) {
        VenuePhoto(event, Modifier.fillMaxSize().photoScrim(top = 0.5f), description = s.venue(event))
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            PhotoButton(R.drawable.ic_back, s.back, onBack)
            PhotoButton(
                if (favorite) R.drawable.ic_heart_filled else R.drawable.ic_heart, s.favorite, onFavorite,
            )
        }
        Row(
            Modifier.align(Alignment.BottomStart).padding(16.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(
                Modifier.clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.tertiary)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val ink = MaterialTheme.colorScheme.onTertiary
                Text("${day.dayOfMonth}", style = posterStyle(40), color = ink)
                Text(
                    s.month(day), style = MaterialTheme.typography.labelMedium, color = ink,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
            Column(Modifier.padding(start = 14.dp)) {
                CategoryLabel(event.category, color = Color.White)
                Text(
                    s.title(event), style = posterStyle(26), color = Color.White,
                    maxLines = 4, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
    Ornament(Modifier.padding(top = 10.dp))
}

@Composable
private fun PhotoButton(icon: Int, label: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.background(Color.Black.copy(alpha = 0.45f), CircleShape)) {
        Icon(painterResource(icon), contentDescription = label, tint = Color.White)
    }
}

/** Фото үстінде жүйе жолағының белгілері ақ болады, беттен шыққанда бұрынғы қалпына келеді. */
@Composable
private fun LightStatusIcons(dark: Boolean) {
    val view = LocalView.current
    val window = (LocalContext.current as? Activity)?.window ?: return
    DisposableEffect(dark) {
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = false
        onDispose { controller.isAppearanceLightStatusBars = !dark }
    }
}

private fun share(context: Context, event: Event, s: Strings) {
    val text = "${s.title(event)}\n${s.whenText(event)}\n${s.venue(event)}, ${s.city(event)}"
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, s.share))
}
