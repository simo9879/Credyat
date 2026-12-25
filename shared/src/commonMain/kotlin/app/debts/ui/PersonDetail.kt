package app.debts.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.debts.presentation.ChargeUi
import app.debts.presentation.PersonActions
import app.debts.presentation.PersonUiState
import app.debts.presentation.RecordUi
import app.debts.resources.*

@Composable
fun PersonPane(person: PersonUiState?, actions: PersonActions, wide: Boolean, modifier: Modifier) {
    val c = MaterialTheme.colorScheme
    if (person == null) {
        Box(modifier.fillMaxHeight(), Alignment.Center) {
            Text(
                "Choose a person to see their records.",
                style = MaterialTheme.typography.bodyMedium,
                color = c.onSurfaceVariant,
            )
        }
        return
    }
    val balance = person.balance
    val charges = person.charges
    val history = person.history

    Column(modifier.fillMaxHeight()) {
        if (!wide)
            Row(Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
                IconAction(Res.drawable.arrow_back, "Back to people", onClick = actions::back)
                Spacer(Modifier.weight(1f))
                PersonButtons(person, actions)
            }
        val side = if (wide) 32.dp else 16.dp
        LazyColumn(
            Modifier.weight(1f).widthIn(max = 860.dp),
            contentPadding = PaddingValues(side, if (wide) 24.dp else 0.dp, side, 32.dp),
        ) {
            item(key = "head-${person.id}") {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(person.name, style = MaterialTheme.typography.headlineLarge)
                        if (person.note.isNotEmpty())
                            Text(
                                person.note,
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.onSurfaceVariant,
                            )
                        if (person.archived) SectionLabel("Archived", Modifier.padding(top = 4.dp))
                        Spacer(Modifier.height(16.dp))
                        Text(
                            balance.direction.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = directionColor(balance.direction),
                        )
                        FittedText(
                            balance.text,
                            if (wide) MaterialTheme.typography.displayLarge
                            else MaterialTheme.typography.displayMedium,
                            directionColor(balance.direction),
                        )
                    }
                    if (wide)
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row { PersonButtons(person, actions) }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RecordButtons(actions, Modifier)
                            }
                        }
                }
                Hairline(Modifier.padding(vertical = 16.dp))
            }
            item(key = "charges") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionLabel("Monthly charges", Modifier.weight(1f))
                    TextButton({ actions.editCharge(null) }, Modifier.heightIn(min = 48.dp)) {
                        Text("Add", style = MaterialTheme.typography.labelLarge)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    charges.forEach { ChargeCard(it) { actions.editCharge(it.id) } }
                    if (charges.isEmpty())
                        Text(
                            "None. Add one to record the same amount every month.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.onSurfaceVariant,
                        )
                }
                Hairline(Modifier.padding(vertical = 16.dp))
                SectionLabel("History", Modifier.padding(bottom = 8.dp))
            }
            if (history.isEmpty())
                item(key = "empty") {
                    Text(
                        "No records yet. ${if (wide) "Use" else "Tap"} \"I gave\" or \"I received\" to add the first entry.",
                        Modifier.fillMaxWidth().padding(24.dp),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.onSurfaceVariant,
                    )
                }
            itemsIndexed(history, key = { _, record -> record.id }) { i, record ->
                HistoryRow(record, wide, i == 0, i == history.lastIndex) {
                    actions.editRecord(record.id)
                }
            }
        }
        if (!wide) {
            Hairline()
            Row(Modifier.padding(16.dp), Arrangement.spacedBy(12.dp)) {
                RecordButtons(actions, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun RecordButtons(actions: PersonActions, modifier: Modifier) {
    AppButton(
        "I gave",
        { actions.addRecord(gave = true) },
        modifier,
        ButtonKind.Gave,
        Res.drawable.north_east,
    )
    AppButton(
        "I received",
        { actions.addRecord(gave = false) },
        modifier,
        ButtonKind.Received,
        Res.drawable.south_west,
    )
}

@Composable
private fun PersonButtons(person: PersonUiState, actions: PersonActions) {
    IconAction(Res.drawable.edit, "Edit person", onClick = actions::editPerson)
    if (person.archived)
        IconAction(Res.drawable.unarchive, "Unarchive person") { actions.setArchived(false) }
    else IconAction(Res.drawable.archive, "Archive person") { actions.setArchived(true) }
    IconAction(
        Res.drawable.delete,
        "Delete person",
        MaterialTheme.colorScheme.error,
        actions::askToDeletePerson,
    )
}

@Composable
private fun ChargeCard(charge: ChargeUi, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val d = LocalDirectionColors.current
    Row(
        Modifier.fillMaxWidth()
            .clip(LargeShape)
            .background(c.surfaceContainerLow)
            .border(1.dp, c.outlineVariant, LargeShape)
            .clickable(onClickLabel = "Edit monthly charge", onClick = onClick)
            .padding(16.dp),
        Arrangement.spacedBy(12.dp),
        Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            if (charge.name.isNotEmpty())
                Text(charge.name, style = MaterialTheme.typography.titleMedium)
            Text(
                charge.amount,
                style =
                    if (charge.name.isEmpty()) MaterialTheme.typography.titleMedium
                    else MaterialTheme.typography.bodyMedium,
            )
            Text(
                charge.schedule,
                style = MaterialTheme.typography.bodyMedium,
                color = c.onSurfaceVariant,
            )
        }
        if (charge.running) Tag(charge.status, d.owedToMeContainer, d.onOwedToMeContainer)
        else Tag(charge.status, c.surfaceContainerHigh, c.onSurfaceVariant)
    }
}

@Composable
private fun HistoryRow(
    record: RecordUi,
    wide: Boolean,
    first: Boolean,
    last: Boolean,
    onClick: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val none = CornerSize(0.dp)
    val shape =
        LargeShape.copy(
            topStart = if (first) LargeShape.topStart else none,
            topEnd = if (first) LargeShape.topEnd else none,
            bottomStart = if (last) LargeShape.bottomStart else none,
            bottomEnd = if (last) LargeShape.bottomEnd else none,
        )
    val balanceText =
        @Composable {
            Text(
                "Balance: ${record.balanceAfter}",
                style = MaterialTheme.typography.labelSmall,
                color = c.onSurfaceVariant,
                maxLines = 1,
            )
        }
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (record.auto) c.listSurfaceMuted else c.listSurface)
            .border(0.5.dp, c.outlineVariant, shape)
            .clickable(onClickLabel = "Edit record", onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        Arrangement.spacedBy(12.dp),
        Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(record.date, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                if (record.auto)
                    Tag(
                        if (wide) "Auto monthly" else "Auto",
                        c.surfaceContainerHigh,
                        c.onSurfaceVariant,
                        Res.drawable.event_repeat,
                    )
                OneLine(record.note, MaterialTheme.typography.bodyMedium, c.onSurfaceVariant)
            }
            if (!wide) balanceText()
        }
        if (wide) balanceText()
        Text(
            record.amount.text,
            style = MaterialTheme.typography.titleMedium,
            color = directionColor(record.amount.direction),
            maxLines = 1,
        )
    }
}
