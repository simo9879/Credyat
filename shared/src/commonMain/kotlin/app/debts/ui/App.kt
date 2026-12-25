package app.debts.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.debts.presentation.AppActions
import app.debts.presentation.DebtsViewModel
import app.debts.presentation.DialogUiState
import app.debts.presentation.NoticeUi

@Composable
fun App(viewModel: DebtsViewModel) {
    // Below this point the screens only get state to draw and actions to call.
    val actions: AppActions = viewModel
    val app = viewModel.app
    DebtsTheme(isDark(app.theme)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            BoxWithConstraints(Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
                val wide = maxWidth >= 720.dp
                // On a phone these forms fill the screen; on desktop they open as dialogs over it.
                val dialog = viewModel.dialog
                val fullScreenForm =
                    !wide &&
                        (dialog is DialogUiState.PersonForm || dialog is DialogUiState.ChargeForm)

                OnBack(app.canGoBack, actions::back)

                when {
                    fullScreenForm -> DialogHost(dialog, actions, wide)
                    app.settingsOpen -> SettingsScreen(viewModel.settings, actions, wide)
                    wide ->
                        Row {
                            PeoplePane(
                                viewModel.people,
                                actions,
                                wide = true,
                                Modifier.width(404.dp)
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
                            )
                            VerticalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                            )
                            PersonPane(viewModel.person, actions, wide = true, Modifier.weight(1f))
                        }
                    app.personOpen ->
                        PersonPane(viewModel.person, actions, wide = false, Modifier.fillMaxSize())
                    else ->
                        PeoplePane(viewModel.people, actions, wide = false, Modifier.fillMaxSize())
                }
                if (!fullScreenForm) DialogHost(dialog, actions, wide)
                app.notice?.let {
                    NoticeBar(
                        it,
                        actions::undo,
                        wide,
                        Modifier.align(if (wide) Alignment.BottomEnd else Alignment.BottomCenter),
                    )
                }
            }
        }
    }
}

@Composable
private fun NoticeBar(notice: NoticeUi, onUndo: () -> Unit, wide: Boolean, modifier: Modifier) {
    val c = MaterialTheme.colorScheme
    Surface(
        // Sits above the buttons at the bottom of the phone screens.
        modifier
            .padding(16.dp)
            .padding(bottom = if (wide) 16.dp else 76.dp)
            .then(if (wide) Modifier.widthIn(max = 420.dp) else Modifier.fillMaxWidth())
            .semantics { liveRegion = LiveRegionMode.Polite },
        MediumShape,
        c.inverseSurface,
        c.inverseOnSurface,
    ) {
        Row(
            Modifier.heightIn(min = 52.dp).padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                notice.text,
                Modifier.weight(1f, fill = !wide).padding(vertical = 12.dp),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (notice.canUndo) {
                TextButton(onUndo, Modifier.heightIn(min = 48.dp)) {
                    Text(
                        "Undo",
                        style = MaterialTheme.typography.labelLarge,
                        color = c.inversePrimary,
                    )
                }
            }
        }
    }
}
