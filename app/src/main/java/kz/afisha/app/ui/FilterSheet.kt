package kz.afisha.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kz.afisha.app.R
import kz.afisha.app.data.Category
import kz.afisha.app.logic.DateRange

/** Барлық сүзгі осы бір батырманың астында. Саны белгіде көрінеді. */
@Composable
fun FilterButton(count: Int, onClick: () -> Unit) {
    val s = LocalStrings.current
    BadgedBox(badge = {
        if (count > 0) {
            Badge(containerColor = MaterialTheme.colorScheme.tertiary) {
                Text("$count", color = MaterialTheme.colorScheme.onTertiary)
            }
        }
    }) {
        Box(
            Modifier.size(56.dp).clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.primary).clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.ic_filter), contentDescription = s.filters,
                tint = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

private fun Strings.preset(filter: Filter, preset: Preset): String = when (preset) {
    Preset.ALL -> all
    Preset.TODAY -> today
    Preset.TOMORROW -> tomorrow
    Preset.WEEKEND -> weekend
    Preset.WEEK -> week
    Preset.CUSTOM -> filter.custom?.let { range(it) } ?: pickDates
}

/** Қосылған сүзгілер бір жолда тұрады, әрқайсысын басып алып тастауға болады. Сүзгі жоқта орын алмайды. */
@Composable
fun ActiveFilters(state: UiState, vm: AppViewModel) {
    val s = LocalStrings.current
    val filter = state.filter
    if (filter.count == 0) return
    Row(
        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (filter.preset != Preset.ALL) {
            RemovableChip(s.preset(filter, filter.preset)) { vm.setPreset(Preset.ALL) }
        }
        filter.city?.let { city ->
            RemovableChip(state.cities[city]?.let { s.city(it) } ?: city) { vm.setCity(null) }
        }
        filter.categories.forEach { c -> RemovableChip(s.category(c)) { vm.toggleCategory(c) } }
    }
}

@Composable
private fun RemovableChip(label: String, onRemove: () -> Unit) {
    InputChip(
        selected = true, onClick = onRemove, label = { Text(label) },
        trailingIcon = {
            Icon(
                painterResource(R.drawable.ic_close),
                contentDescription = LocalStrings.current.remove, modifier = Modifier.size(16.dp),
            )
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterSheet(state: UiState, vm: AppViewModel, onClose: () -> Unit) {
    val s = LocalStrings.current
    val filter = state.filter
    var pickingDates by rememberSaveable { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(s.filters, style = posterStyle(24), modifier = Modifier.weight(1f))
                if (filter.count > 0) TextButton(onClick = vm::clearChips) { Text(s.clear) }
            }
            Text(s.whenLabel, style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Preset.entries.forEach { preset ->
                    FilterChip(
                        selected = filter.preset == preset,
                        onClick = { if (preset == Preset.CUSTOM) pickingDates = true else vm.setPreset(preset) },
                        label = { Text(s.preset(filter, preset)) },
                    )
                }
            }
            Text(s.whatLabel, style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Category.entries.filter { it != Category.OTHER }.forEach { c ->
                    FilterChip(
                        selected = c in filter.categories, onClick = { vm.toggleCategory(c) },
                        label = { Text(s.category(c)) },
                    )
                }
            }
            if (state.cities.size > 1) {
                Text(s.whereLabel, style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.cities.forEach { (city, event) ->
                        FilterChip(
                            selected = filter.city == city,
                            onClick = { vm.setCity(if (filter.city == city) null else city) },
                            label = { Text(s.city(event)) },
                        )
                    }
                }
            }
            Button(onClick = onClose, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Text(s.showCount(state.visible.size))
            }
        }
    }

    if (pickingDates) {
        RangeDialog(
            initial = filter.custom,
            onDismiss = { pickingDates = false },
            onPick = {
                pickingDates = false
                vm.setCustomRange(it)
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RangeDialog(initial: DateRange?, onDismiss: () -> Unit, onPick: (DateRange) -> Unit) {
    val s = LocalStrings.current
    // Күнтізбе күндерді UTC түн ортасымен береді
    fun LocalDate.utc() = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    fun Long.date() = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

    val picker = rememberDateRangePickerState(
        initialSelectedStartDateMillis = initial?.from?.utc(),
        initialSelectedEndDateMillis = initial?.to?.utc(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = picker.selectedStartDateMillis != null,
                onClick = {
                    val from = picker.selectedStartDateMillis?.date()
                    if (from != null) onPick(DateRange(from, picker.selectedEndDateMillis?.date() ?: from))
                },
            ) { Text(s.done) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } },
    ) {
        DateRangePicker(
            state = picker,
            modifier = Modifier.weight(1f),
            title = {
                Text(
                    s.pickDatesHint, style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp),
                )
            },
            headline = {
                val from = picker.selectedStartDateMillis?.date()
                val to = picker.selectedEndDateMillis?.date()
                Text(
                    if (from == null) s.pickDates else s.range(DateRange(from, to ?: from)),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 12.dp),
                )
            },
            showModeToggle = false,
        )
    }
}
