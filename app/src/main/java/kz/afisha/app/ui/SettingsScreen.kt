package kz.afisha.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.afisha.app.data.ThemeMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(vm: AppViewModel, loading: Boolean, onTest: () -> Unit) {
    val s = LocalStrings.current
    val savedUrl by vm.apiUrl.collectAsStateWithLifecycle()
    val theme by vm.theme.collectAsStateWithLifecycle()
    var url by rememberSaveable(savedUrl) { mutableStateOf(savedUrl) }
    val address = url.trim()
    val valid = address.isEmpty() || address.startsWith("https://", ignoreCase = true)

    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ScreenTitle(s.settings)

        Section(s.language) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !s.russian, onClick = { vm.setRussian(false) }, label = { Text("Қазақша") })
                FilterChip(selected = s.russian, onClick = { vm.setRussian(true) }, label = { Text("Русский") })
            }
        }
        Section(s.theme) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    ThemeMode.SYSTEM to s.themeSystem, ThemeMode.LIGHT to s.themeLight, ThemeMode.DARK to s.themeDark,
                ).forEach { (mode, label) ->
                    FilterChip(selected = theme == mode, onClick = { vm.setTheme(mode) }, label = { Text(label) })
                }
            }
        }
        Section(s.source) {
            OutlinedTextField(
                value = url, onValueChange = { url = it }, singleLine = true, isError = !valid,
                label = { Text(s.apiLabel) },
                supportingText = { Text(if (valid) s.apiHint else s.httpsOnly) },
                modifier = Modifier.fillMaxWidth(),
            )
            Button(onClick = { vm.setApiUrl(address) }, enabled = valid && !loading) {
                Text(if (loading) s.loading else s.load)
            }
        }
        Section(s.testReminder) {
            Text(
                s.testReminderHint, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onTest) { Text(s.send) }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}
