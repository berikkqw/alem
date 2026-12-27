package kz.afisha.app.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.journeyapps.barcodescanner.BarcodeEncoder
import kz.afisha.app.R
import kz.afisha.app.data.Event
import kz.afisha.app.data.Ticket
import kz.afisha.app.logic.Conflicts

@Composable
fun TicketsScreen(state: UiState, vm: AppViewModel, onScan: () -> Unit) {
    val s = LocalStrings.current
    val now = System.currentTimeMillis()
    val rows = state.saved.tickets
        .mapNotNull { ticket -> state.byId[ticket.eventId]?.let { ticket to it } }
        .sortedBy { it.second.startAt }
    val (coming, past) = rows.partition { it.second.endAt > now }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "title") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ScreenTitle(s.tickets, Modifier.weight(1f))
                Button(onClick = onScan) {
                    Icon(painterResource(R.drawable.ic_scan), contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(s.scan)
                }
            }
        }
        items(state.conflicts, key = { "c-${it.first.id}-${it.second.id}" }) { conflict ->
            // Екіншісінің орнына басқа уақыттағы ұқсас іс-шара ұсынамыз
            val alternatives = remember(conflict, state.upcoming, state.planned) {
                Conflicts.alternatives(conflict.second, state.upcoming, state.planned, now)
            }
            ConflictCard(s.conflictTitle, listOf(s.conflict(conflict)), alternatives, vm::open)
        }
        if (state.ready && rows.isEmpty()) {
            item(key = "empty") { EmptyState(R.drawable.ic_ticket, s.noTickets, s.noTicketsHint) }
        }
        items(coming, key = { "t-${it.first.id}" }) { (ticket, event) ->
            TicketWithEvent(ticket, event, vm)
        }
        if (past.isNotEmpty()) {
            item(key = "past") {
                Text(
                    s.past, style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
            items(past, key = { "t-${it.first.id}" }) { (ticket, event) -> TicketWithEvent(ticket, event, vm) }
        }
    }
}

@Composable
private fun TicketWithEvent(ticket: Ticket, event: Event, vm: AppViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        EventTicketCard(event, onClick = { vm.open(event.id) }, showDate = true)
        SavedTicket(ticket, event, onDelete = { vm.deleteTicket(ticket) })
    }
}

/** Сақталған билет жолы. Басқанда код толық экранға шығады. */
@Composable
fun SavedTicket(ticket: Ticket, event: Event, onDelete: () -> Unit) {
    val s = LocalStrings.current
    var showing by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable { showing = true }
            .padding(start = 16.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(R.drawable.ic_scan), contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            if (ticket.seat.isNotBlank()) Text(ticket.seat, style = MaterialTheme.typography.titleSmall)
            Text(
                ticket.code, style = MaterialTheme.typography.bodyMedium, maxLines = 1,
                overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = { deleting = true }) {
            Icon(painterResource(R.drawable.ic_delete), contentDescription = s.delete)
        }
    }
    if (showing) CodeDialog(ticket, event) { showing = false }
    if (deleting) {
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text(s.deleteTicket) },
            text = { Text(s.title(event)) },
            confirmButton = {
                TextButton(onClick = {
                    deleting = false
                    onDelete()
                }) { Text(s.delete) }
            },
            dismissButton = { TextButton(onClick = { deleting = false }) { Text(s.cancel) } },
        )
    }
}

@Composable
private fun CodeDialog(ticket: Ticket, event: Event, onClose: () -> Unit) {
    val s = LocalStrings.current
    val bitmap = remember(ticket) { barcode(ticket.code, ticket.format) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(s.title(event)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(s.whenText(event))
                if (bitmap != null) {
                    // Сканер оқуы үшін қараңғы темада да фоны ақ болады
                    Image(
                        bitmap.asImageBitmap(), contentDescription = ticket.code,
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                            .background(Color.White).padding(12.dp),
                    )
                } else {
                    Text(s.codeUnreadable)
                }
                Text(ticket.code, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                if (ticket.seat.isNotBlank()) Text(ticket.seat, style = MaterialTheme.typography.titleMedium)
                Text(s.showAtEntrance, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(s.close) } },
    )
}

/** Кодты бастапқы пішімінде қайта салады. Пішімі сәйкес келмесе null. */
private fun barcode(code: String, formatName: String): Bitmap? = runCatching {
    val format = BarcodeFormat.valueOf(formatName)
    val square = format == BarcodeFormat.QR_CODE || format == BarcodeFormat.AZTEC || format == BarcodeFormat.DATA_MATRIX
    val hints = mapOf(EncodeHintType.CHARACTER_SET to "UTF-8", EncodeHintType.MARGIN to 1)
    val matrix = MultiFormatWriter().encode(code, format, 800, if (square) 800 else 320, hints)
    BarcodeEncoder().createBitmap(matrix)
}.getOrNull()

@Composable
fun AddTicketDialog(
    draft: TicketDraft,
    choices: List<Event>,
    byId: Map<String, Event>,
    onScan: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (event: Event, code: String, format: String, seat: String) -> Unit,
) {
    val s = LocalStrings.current
    var eventId by remember { mutableStateOf(draft.eventId) }
    var seat by remember { mutableStateOf("") }
    var code by remember(draft.code) { mutableStateOf(draft.code) }
    val event = eventId?.let { byId[it] }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (event == null) s.chooseEvent else s.saveTicket) },
        text = {
            if (event == null) {
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(choices, key = { it.id }) { choice ->
                        Column(
                            Modifier.fillMaxWidth().clickable { eventId = choice.id }.padding(vertical = 12.dp)
                        ) {
                            Text(s.title(choice), style = MaterialTheme.typography.titleSmall)
                            Text(
                                s.whenText(choice), style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("${s.title(event)}\n${s.whenText(event)}")
                    OutlinedTextField(
                        value = code, onValueChange = { code = it }, singleLine = true,
                        label = { Text(s.ticketCode) }, supportingText = { Text(s.codeHint) },
                        trailingIcon = {
                            IconButton(onClick = onScan) {
                                Icon(painterResource(R.drawable.ic_scan), contentDescription = s.scan)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = seat, onValueChange = { seat = it }, singleLine = true,
                        label = { Text(s.seat) }, placeholder = { Text(s.seatHint) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            if (event != null) {
                TextButton(
                    enabled = code.isNotBlank(),
                    onClick = {
                        // Қолмен өзгертілген код QR ретінде сақталады
                        val format = if (code == draft.code) draft.format else "QR_CODE"
                        onSave(event, code.trim(), format, seat.trim())
                    },
                ) { Text(s.save) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } },
    )
}
