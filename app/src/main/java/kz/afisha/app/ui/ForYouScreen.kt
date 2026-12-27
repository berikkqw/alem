package kz.afisha.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kz.afisha.app.R
import kz.afisha.app.data.Category

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ForYouScreen(state: UiState, vm: AppViewModel) {
    val s = LocalStrings.current
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ScreenTitle(s.forYou)
                Text(s.interests, style = MaterialTheme.typography.titleMedium)
                Text(
                    s.interestsHint, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Category.entries.filter { it != Category.OTHER }.forEach { c ->
                        FilterChip(
                            selected = c in state.interests,
                            onClick = { vm.toggleInterest(c) },
                            label = { Text(s.category(c)) },
                        )
                    }
                }
            }
        }
        if (state.ready && state.picks.isEmpty()) {
            item(key = "empty") { EmptyState(R.drawable.ic_spark, s.noPicks) }
        }
        items(state.picks, key = { it.event.id }) { pick ->
            val why = s.reasons(pick.reasons)
            EventTicketCard(
                event = pick.event,
                onClick = { vm.open(pick.event.id) },
                showDate = true,
                footer = if (why.isEmpty()) s.match(pick.percent) else "${s.match(pick.percent)}: $why",
            )
        }
        item(key = "privacy") {
            Text(
                s.onDevice, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}
