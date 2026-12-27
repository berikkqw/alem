package kz.afisha.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.afisha.app.R
import kz.afisha.app.data.Event
import kz.afisha.app.remind.Reminders

/** Сақталайын деп тұрған билет. [eventId] белгісіз болса, пайдаланушы тізімнен таңдайды. */
data class TicketDraft(val eventId: String?, val code: String = "", val format: String = "QR_CODE")

private const val TICKETS = 3

@Composable
fun AppRoot(vm: AppViewModel, dark: Boolean) {
    val s = LocalStrings.current
    val state by vm.state.collectAsStateWithLifecycle()
    val openId by vm.openEvent.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var draft by remember { mutableStateOf<TicketDraft?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val texts by rememberUpdatedState(s)

    LaunchedEffect(Unit) {
        vm.messages.collect { snackbar.showSnackbar(texts.message(it)) }
    }

    val askNotifications = rememberNotificationPermission { vm.say(Message.NoPermission) }
    val scan = rememberScanner { code, format ->
        // Ашық тұрған іс-шара болса, билет соған тіркеледі
        draft = TicketDraft(draft?.eventId ?: openId, code, format)
    }

    val opened = openId?.let { state.byId[it] }
    val tabs = rememberSaveableStateHolder()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (opened == null) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    val items = listOf(
                        R.drawable.ic_poster to s.afisha, R.drawable.ic_map to s.map,
                        R.drawable.ic_spark to s.forYou,
                        R.drawable.ic_ticket to s.tickets, R.drawable.ic_tune to s.settings,
                    )
                    items.forEachIndexed { index, (icon, label) ->
                        NavigationBarItem(
                            selected = tab == index,
                            onClick = { tab = index },
                            icon = {
                                BadgedBox(badge = {
                                    if (index == TICKETS && state.conflicts.isNotEmpty()) {
                                        Badge { Text("${state.conflicts.size}") }
                                    }
                                }) { Icon(painterResource(icon), contentDescription = null) }
                            },
                            label = { Text(label, maxLines = 1, softWrap = false) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        // Іс-шара бетінде фото жүйе жолағының астына дейін созылады
        val insets = if (opened == null) Modifier.padding(padding)
        else Modifier.padding(bottom = padding.calculateBottomPadding())
        Box(Modifier.fillMaxSize().then(insets)) {
            if (opened != null) {
                BackHandler { vm.open(null) }
                // Басқа іс-шараға өткенде бет басынан ашылады
                key(opened.id) {
                    EventScreen(
                        event = opened, state = state, vm = vm, dark = dark,
                        onAddTicket = { draft = TicketDraft(opened.id) },
                        onRemind = { on ->
                            if (on) askNotifications()
                            vm.setRemind(opened, on)
                        },
                    )
                }
            } else {
                BackHandler(enabled = tab != 0) { tab = 0 }
                tabs.SaveableStateProvider(tab) {
                    when (tab) {
                        0 -> AfishaScreen(state, vm, loading, dark)
                        1 -> MapScreen(state, vm, dark)
                        2 -> ForYouScreen(state, vm)
                        TICKETS -> TicketsScreen(state, vm, onScan = scan)
                        else -> SettingsScreen(vm, loading, onTest = {
                            askNotifications()
                            vm.testReminder()
                        })
                    }
                }
            }
        }
    }

    draft?.let { current ->
        AddTicketDialog(
            draft = current,
            choices = state.upcoming.sortedByDescending { state.saved.marks[it.id]?.favorite == true },
            byId = state.byId,
            onScan = scan,
            onDismiss = { draft = null },
            onSave = { event: Event, code, format, seat ->
                draft = null
                askNotifications()
                vm.addTicket(event, code, format, seat)
            },
        )
    }
}

private fun Strings.message(m: Message): String = when (m) {
    Message.NoteSaved -> noteSaved
    Message.TicketSaved -> ticketSaved
    Message.Loaded -> loaded
    Message.TestSent -> testSent
    Message.VoiceMissing -> voiceMissing
    Message.NoPermission -> noPermission
    is Message.LoadFailed -> loadFailed(m.reason)
}

/** Android 13-тен бастап хабарландыруға бөлек рұқсат керек. Бірінші қажет болғанда сұраймыз. */
@Composable
private fun rememberNotificationPermission(onDenied: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) onDenied()
    }
    return {
        if (!Reminders.canNotify(context)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else onDenied()
        }
    }
}
