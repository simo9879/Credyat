package app.debts.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.debts.data.ThemeChoice
import app.debts.presentation.SettingsActions
import app.debts.presentation.SettingsUiState
import app.debts.presentation.SyncStatus
import app.debts.resources.*

@Composable
fun SettingsScreen(state: SettingsUiState, actions: SettingsActions, wide: Boolean) {
    Box(Modifier.fillMaxSize(), Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 640.dp).fillMaxHeight().verticalScroll(rememberScrollState()),
        ) {
            Row(
                Modifier.padding(horizontal = 8.dp, vertical = if (wide) 24.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconAction(Res.drawable.arrow_back, "Back", onClick = actions::back)
                Spacer(Modifier.width(8.dp))
                Text(
                    "Settings",
                    style =
                        if (wide) MaterialTheme.typography.headlineMedium
                        else MaterialTheme.typography.titleLarge,
                )
            }
            Hairline()
            Column(
                Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                Arrangement.spacedBy(8.dp),
            ) {
                SectionLabel("Preferences")
                Card {
                    Text("Theme", style = MaterialTheme.typography.titleMedium)
                    ThemePicker(state.theme, actions::setTheme)
                }
                SectionLabel("Sync & backup", Modifier.padding(top = 16.dp))
                SyncCard(state, actions)
            }
        }
    }
}

@Composable
private fun Card(
    background: Color = MaterialTheme.colorScheme.listSurface,
    border: Color = MaterialTheme.colorScheme.outlineVariant,
    content: @Composable ColumnScope.() -> Unit,
) =
    Column(
        Modifier.fillMaxWidth()
            .clip(LargeShape)
            .background(background)
            .border(1.dp, border, LargeShape)
            .padding(16.dp),
        Arrangement.spacedBy(12.dp),
        content = content,
    )

@Composable
private fun ThemePicker(current: ThemeChoice, onChange: (ThemeChoice) -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth()
            .clip(MediumShape)
            .background(c.surfaceContainer)
            .padding(4.dp)
            .selectableGroup(),
    ) {
        ThemeChoice.entries.forEach { choice ->
            val chosen = choice == current
            Box(
                Modifier.weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(SmallShape)
                    .then(
                        if (chosen)
                            Modifier.background(
                                    if (LocalDark.current) c.surfaceContainerHighest
                                    else c.surfaceContainerLowest,
                                )
                                .border(1.dp, c.outline, SmallShape)
                        else Modifier,
                    )
                    .selectable(chosen, role = Role.RadioButton) { onChange(choice) },
                Alignment.Center,
            ) {
                Text(choice.name, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun SyncCard(state: SettingsUiState, actions: SettingsActions) {
    val c = MaterialTheme.colorScheme
    val syncing = state.status == SyncStatus.Syncing
    val failed = state.status == SyncStatus.Failed
    Card(
        if (failed) c.errorContainer else c.listSurface,
        if (failed) c.error else c.outlineVariant,
    ) {
        val main = if (failed) c.onErrorContainer else c.onSurface
        val soft = if (failed) c.onErrorContainer else c.onSurfaceVariant
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val icon =
                when (state.status) {
                    SyncStatus.Failed -> Res.drawable.error
                    SyncStatus.Syncing -> Res.drawable.sync
                    SyncStatus.Offline,
                    SyncStatus.NotConnected -> Res.drawable.cloud_off
                    SyncStatus.Synced -> Res.drawable.cloud_done
                }
            Symbol(icon, 24.dp, tint = main)
            Column(Modifier.weight(1f)) {
                Text(state.title, style = MaterialTheme.typography.titleMedium, color = main)
                Text(state.detail, style = MaterialTheme.typography.bodyMedium, color = soft)
                if (state.lastSynced != null)
                    Text(
                        state.lastSynced,
                        Modifier.padding(top = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = soft,
                    )
            }
        }
        if (syncing) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (state.connected) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppButton(
                    if (failed) "Retry sync" else "Sync now",
                    actions::syncNow,
                    Modifier.weight(1f),
                    enabled = !syncing,
                )
                if (!failed)
                    AppButton(
                        "Restore",
                        actions::askToRestore,
                        Modifier.weight(1f),
                        ButtonKind.Outlined,
                        enabled = !syncing,
                    )
            }
            TextButton(
                actions::disconnectDrive,
                Modifier.heightIn(min = 48.dp).align(Alignment.CenterHorizontally),
            ) {
                Text("Disconnect", style = MaterialTheme.typography.labelLarge, color = main)
            }
        } else {
            AppButton(
                "Connect Drive",
                actions::connectDrive,
                Modifier.fillMaxWidth(),
                enabled = !syncing,
            )
        }
    }
}
