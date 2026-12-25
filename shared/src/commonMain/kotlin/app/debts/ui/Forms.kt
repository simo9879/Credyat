package app.debts.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.debts.data.CURRENCY
import app.debts.presentation.DialogActions
import app.debts.presentation.DialogUiState
import app.debts.resources.*

@Composable
fun DialogHost(dialog: DialogUiState?, actions: DialogActions, wide: Boolean) {
    when (dialog) {
        null -> Unit
        is DialogUiState.RecordForm -> RecordForm(dialog, actions, wide)
        is DialogUiState.PersonForm -> PersonForm(dialog, actions, wide)
        is DialogUiState.ChargeForm -> ChargeForm(dialog, actions, wide)
        is DialogUiState.DeletePerson ->
            Confirm(dialog.title, dialog.text, "Delete person", actions)
        DialogUiState.ConfirmRestore ->
            Confirm(
                "Restore from Google Drive?",
                "This replaces everything on this device with the copy in Google Drive. Changes that have not synced yet will be lost.",
                "Restore",
                actions,
            )
    }
}

@Composable
private fun Panel(onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val c = MaterialTheme.colorScheme
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            Modifier.padding(16.dp).widthIn(max = 460.dp),
            LargeShape,
            if (LocalDark.current) c.surfaceContainerHigh else c.surfaceContainerLowest,
            c.onSurface,
        ) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
                Arrangement.spacedBy(16.dp),
                content = content,
            )
        }
    }
}

@Composable
private fun Confirm(title: String, text: String, action: String, actions: DialogActions) =
    Panel(actions::closeDialog) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(Modifier.align(Alignment.End), Arrangement.spacedBy(8.dp)) {
            AppButton("Cancel", actions::closeDialog, kind = ButtonKind.Outlined)
            AppButton(action, actions::confirmDialog, kind = ButtonKind.Danger)
        }
    }

/** A dialog on desktop, a full screen on the phone. Enter saves. */
@Composable
private fun FormFrame(
    title: String,
    subtitle: String?,
    saveLabel: String,
    canSave: Boolean,
    wide: Boolean,
    actions: DialogActions,
    deleteLabel: String? = null,
    fields: @Composable ColumnScope.() -> Unit,
) {
    val enterSaves = Modifier.onPreviewKeyEvent {
        val enter =
            it.type == KeyEventType.KeyDown && (it.key == Key.Enter || it.key == Key.NumPadEnter)
        if (enter && canSave) actions.confirmDialog()
        enter && canSave
    }
    val heading =
        @Composable {
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge)
                if (subtitle != null)
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
            }
        }
    val delete =
        @Composable {
            if (deleteLabel != null)
                TextButton(actions::deleteEdited, Modifier.heightIn(min = 48.dp)) {
                    Text(
                        deleteLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
        }
    if (wide)
        Panel(actions::closeDialog) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { heading() }
                IconAction(Res.drawable.close, "Close", onClick = actions::closeDialog)
            }
            Column(enterSaves, Arrangement.spacedBy(16.dp), content = fields)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (deleteLabel != null) delete()
                else
                    Text(
                        "Enter to save",
                        style = LocalMono.current,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                Spacer(Modifier.weight(1f))
                AppButton("Cancel", actions::closeDialog, kind = ButtonKind.Outlined)
                AppButton(saveLabel, actions::confirmDialog, enabled = canSave)
            }
        }
    else
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
            Row(Modifier.padding(8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                IconAction(Res.drawable.close, "Close", onClick = actions::closeDialog)
                heading()
            }
            Hairline()
            Column(
                Modifier.weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .then(enterSaves),
                Arrangement.spacedBy(16.dp),
            ) {
                fields()
                delete()
            }
            Hairline()
            Row(Modifier.padding(16.dp), Arrangement.spacedBy(8.dp)) {
                AppButton("Cancel", actions::closeDialog, Modifier.weight(1f), ButtonKind.Outlined)
                AppButton(saveLabel, actions::confirmDialog, Modifier.weight(1f), enabled = canSave)
            }
        }
}

@Composable
private fun rememberAutoFocus(): FocusRequester {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    return focus
}

@Composable
private fun PersonForm(state: DialogUiState.PersonForm, actions: DialogActions, wide: Boolean) {
    val focus = rememberAutoFocus()
    FormFrame(
        if (state.isNew) "Add person" else "Edit person",
        null,
        "Save person",
        state.canSave,
        wide,
        actions,
    ) {
        Field(
            "Name",
            state.name,
            actions::changeName,
            inputModifier = Modifier.focusRequester(focus),
        )
        Field("Note (optional)", state.note, actions::changeNote)
        if (state.isNew) {
            Hairline()
            SectionLabel("Starting balance (optional)")
            Field(
                "Amount",
                state.amount,
                actions::changeAmount,
                placeholder = "0.00",
                suffix = CURRENCY,
                style = MaterialTheme.typography.titleMedium,
                keyboard = DecimalKeyboard,
            )
            DirectionPicker("Owes me", "I owe", state.owesMe, onChange = actions::changeDirection)
        }
    }
}

@Composable
private fun ChargeForm(state: DialogUiState.ChargeForm, actions: DialogActions, wide: Boolean) {
    var picking by remember { mutableStateOf<String?>(null) }
    val focus = rememberAutoFocus()

    FormFrame(
        "Monthly charge",
        state.personName,
        "Save charge",
        state.canSave,
        wide,
        actions,
        deleteLabel = if (state.canDelete) "Delete charge" else null,
    ) {
        Field(
            "Amount",
            state.amount,
            actions::changeAmount,
            inputModifier = Modifier.focusRequester(focus),
            placeholder = "0.00",
            suffix = CURRENCY,
            style = MaterialTheme.typography.titleLarge,
            keyboard = DecimalKeyboard,
        )
        DirectionPicker("Owes me", "I owe", state.owesMe, onChange = actions::changeDirection)
        Field("Name (optional)", state.name, actions::changeName, placeholder = "Rent, internet...")
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Field(
                "Day of month",
                state.day,
                actions::changeDay,
                keyboard = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            Text(
                state.dayHint,
                style = MaterialTheme.typography.bodyMedium,
                color =
                    if (state.dayValid) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.error,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PickerField("Start date", state.startText, Modifier.weight(1f)) { picking = "start" }
            PickerField(
                "End date (optional)",
                state.endText,
                Modifier.weight(1f),
                faded = state.end == null,
            ) {
                picking = "end"
            }
        }
        if (state.endsTooEarly)
            Text(
                "The end date is before the start date.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        if (state.alreadyDue != null)
            Text(state.alreadyDue, style = MaterialTheme.typography.labelLarge)
        val c = MaterialTheme.colorScheme
        Row(
            Modifier.fillMaxWidth()
                .clip(LargeShape)
                .background(c.surfaceContainerLow)
                .border(1.dp, c.outlineVariant, LargeShape)
                .toggleable(state.paused, role = Role.Switch, onValueChange = actions::changePaused)
                .padding(16.dp),
            Arrangement.spacedBy(12.dp),
            Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Pause monthly charge", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Skip automatic entries until resumed",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.onSurfaceVariant,
                )
            }
            Switch(state.paused, onCheckedChange = null)
        }
    }
    when (picking) {
        "start" ->
            DatePick(state.start, onClose = { picking = null }, onPick = actions::changeStart)
        "end" ->
            DatePick(
                state.end ?: state.start,
                onClear = { actions.changeEnd(null) },
                onClose = { picking = null },
                onPick = actions::changeEnd,
            )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordForm(state: DialogUiState.RecordForm, actions: DialogActions, wide: Boolean) {
    var picking by remember { mutableStateOf(false) }

    if (wide) {
        val focus = rememberAutoFocus()
        FormFrame(
            state.title,
            "Current balance: ${state.currentBalance}",
            "Save record",
            state.canSave,
            true,
            actions,
            deleteLabel = if (state.canDelete) "Delete record" else null,
        ) {
            DirectionPicker("I gave", "I received", state.gave, onChange = actions::changeDirection)
            Field(
                "Amount",
                state.amount,
                actions::changeAmount,
                inputModifier = Modifier.focusRequester(focus),
                placeholder = "0.00",
                suffix = CURRENCY,
                style = MaterialTheme.typography.headlineMedium,
                keyboard = DecimalKeyboard,
            )
            Row(
                Modifier.fillMaxWidth()
                    .clip(MediumShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MediumShape)
                    .padding(16.dp),
                Arrangement.SpaceBetween,
                Alignment.CenterVertically,
            ) {
                Text(
                    "New balance",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "${state.newBalance.text} (${state.newBalance.direction.label})",
                    style = MaterialTheme.typography.titleMedium,
                    color = directionColor(state.newBalance.direction),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PickerField("Date", state.dateText, Modifier.weight(1f)) { picking = true }
                Field(
                    "Note (optional)",
                    state.note,
                    actions::changeNote,
                    Modifier.weight(1f),
                    placeholder = state.chargeName,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    } else {
        val c = MaterialTheme.colorScheme
        ModalBottomSheet(
            actions::closeDialog,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = SheetShape,
            containerColor =
                if (LocalDark.current) c.surfaceContainer else c.surfaceContainerLowest,
            scrimColor = c.scrim.copy(alpha = 0.4f),
            dragHandle = null,
        ) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        OneLine(state.title, MaterialTheme.typography.titleLarge, c.onSurface)
                        Text(
                            "Current: ${state.currentBalance}",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.onSurfaceVariant,
                        )
                    }
                    if (state.canDelete)
                        IconAction(
                            Res.drawable.delete,
                            "Delete record",
                            c.error,
                            actions::deleteEdited,
                        )
                    IconAction(Res.drawable.close, "Close", onClick = actions::closeDialog)
                }
                DirectionPicker(
                    "I gave",
                    "I received",
                    state.gave,
                    onChange = actions::changeDirection,
                )
                Row(
                    Modifier.fillMaxWidth()
                        .clip(LargeShape)
                        .background(c.surfaceContainerLow)
                        .border(1.dp, c.outlineVariant, LargeShape)
                        .padding(16.dp),
                    Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        SectionLabel("Amount")
                        FittedText(
                            "${state.amountDisplay} $CURRENCY",
                            MaterialTheme.typography.displayMedium,
                            if (state.amount.isEmpty()) c.onSurfaceVariant else c.onSurface,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        SectionLabel("New balance")
                        Text(
                            state.newBalance.text,
                            style = MaterialTheme.typography.titleMedium,
                            color = directionColor(state.newBalance.direction),
                        )
                        Text(
                            state.newBalance.direction.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = directionColor(state.newBalance.direction),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PickerField("Date", state.dateText, Modifier.weight(2f)) { picking = true }
                    Field(
                        "Note (optional)",
                        state.note,
                        actions::changeNote,
                        Modifier.weight(3f),
                        placeholder = state.chargeName.ifEmpty { "Add a note..." },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Keypad(actions::typeAmount, actions::eraseAmount)
                AppButton(
                    "Save record",
                    actions::confirmDialog,
                    Modifier.fillMaxWidth(),
                    enabled = state.canSave,
                )
            }
        }
    }
    if (picking)
        DatePick(
            state.date,
            latest = state.latestDate,
            onClose = { picking = false },
            onPick = actions::changeDate,
        )
}

@Composable
private fun Keypad(onKey: (Char) -> Unit, onErase: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("123", "456", "789", ".0<").forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { k ->
                    val label =
                        when (k) {
                            '<' -> "Delete digit"
                            '.' -> "Decimal point"
                            else -> "$k"
                        }
                    Box(
                        Modifier.weight(1f)
                            .height(52.dp)
                            .clip(SmallShape)
                            .background(c.surfaceContainerHigh)
                            .clickable(role = Role.Button) { if (k == '<') onErase() else onKey(k) }
                            .semantics { contentDescription = label },
                        Alignment.Center,
                    ) {
                        if (k == '<') Symbol(Res.drawable.backspace, 22.dp)
                        else Text("$k", style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        }
    }
}
