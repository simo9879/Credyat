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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.debts.presentation.PeopleActions
import app.debts.presentation.PeopleUiState
import app.debts.presentation.PersonRowUi
import app.debts.presentation.SyncStatus
import app.debts.resources.*

@Composable
fun PeoplePane(state: PeopleUiState, actions: PeopleActions, wide: Boolean, modifier: Modifier) {
    val c = MaterialTheme.colorScheme
    DisposableEffect(actions) { onDispose { actions.peopleClosed() } }

    Column(modifier.fillMaxHeight()) {
        Row(
            Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Credyat",
                style =
                    if (wide) MaterialTheme.typography.headlineMedium
                    else MaterialTheme.typography.headlineLarge,
            )
            Spacer(Modifier.width(12.dp))
            Box(Modifier.weight(1f)) { if (state.sync != null) SyncBadge(state.sync) }
            if (wide) AppButton("Add person", actions::addPerson, icon = Res.drawable.person_add)
            IconAction(Res.drawable.settings, "Settings", onClick = actions::openSettings)
        }
        if (state.hasPeople) PeriodFilter(state, actions)
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.spacedBy(12.dp)) {
            val d = LocalDirectionColors.current
            Total("Owed to me", state.owedToMe, d.owedToMeContainer, d.onOwedToMeContainer)
            Total("I owe", state.iOwe, d.iOweContainer, d.onIOweContainer)
        }

        if (!state.hasPeople) {
            EmptyPeople(Modifier.weight(1f), showButton = wide, onAdd = actions::addPerson)
        } else {
            val focus = remember { FocusRequester() }
            LaunchedEffect(state.focusSearch) { if (state.focusSearch) focus.requestFocus() }
            Field(
                "Search people",
                state.query,
                actions::search,
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                Modifier.focusRequester(focus).onFocusChanged {
                    actions.searchFocusChanged(it.isFocused)
                },
                placeholder = "Search people...",
                style = MaterialTheme.typography.bodyMedium,
                showLabel = false,
                leading = Res.drawable.search,
                trailing = {
                    if (state.query.isNotEmpty())
                        IconAction(Res.drawable.close, "Clear search") { actions.search("") }
                    else if (wide) Key("/")
                },
            )
            LazyColumn(
                Modifier.weight(1f),
                contentPadding =
                    PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            ) {
                item {
                    SectionLabel("People (${state.people.size})", Modifier.padding(bottom = 8.dp))
                }
                if (state.people.isEmpty())
                    item {
                        Text(
                            state.noPeopleText,
                            Modifier.padding(vertical = 16.dp),
                            color = c.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                itemsIndexed(state.people, key = { _, p -> p.id }) { i, p ->
                    PersonRow(p, i == 0, i == state.people.lastIndex) { actions.openPerson(p.id) }
                }
                if (state.archivedCount > 0) {
                    item {
                        TextButton(
                            actions::toggleArchivedShown,
                            Modifier.padding(top = 8.dp).heightIn(min = 48.dp),
                        ) {
                            Text(
                                if (state.archivedShown) "Hide archived"
                                else "Show archived (${state.archivedCount})",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                    itemsIndexed(state.archived, key = { _, p -> p.id }) { i, p ->
                        PersonRow(p, i == 0, i == state.archived.lastIndex) {
                            actions.openPerson(p.id)
                        }
                    }
                }
            }
        }

        Hairline()
        if (wide) {
            Row(Modifier.padding(16.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                listOf("N" to "New person", "G" to "I gave", "R" to "I received").forEach {
                    (key, label) ->
                    Key(key)
                    Text(label, style = LocalMono.current, color = c.onSurfaceVariant)
                }
            }
        } else {
            AppButton(
                "Add person",
                actions::addPerson,
                Modifier.fillMaxWidth().padding(16.dp),
                icon = Res.drawable.person_add,
            )
        }
    }
}

/** Shows which period the amounts cover, and opens the picker to change it. */
@Composable
private fun PeriodFilter(state: PeopleUiState, actions: PeopleActions) {
    val c = MaterialTheme.colorScheme
    val period = state.period
    var picking by remember { mutableStateOf(false) }
    Row(
        Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp)
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(MediumShape)
            .background(if (period != null) c.secondaryContainer else c.listSurface)
            .border(1.dp, c.outlineVariant, MediumShape)
            .clickable(onClickLabel = "Choose a period") { picking = true }
            .padding(start = 16.dp),
        Arrangement.spacedBy(8.dp),
        Alignment.CenterVertically,
    ) {
        val content = if (period != null) c.onSecondaryContainer else c.onSurface
        Symbol(Res.drawable.date_range, tint = content)
        OneLine(
            period?.text ?: "All time",
            MaterialTheme.typography.labelLarge,
            content,
            Modifier.weight(1f),
        )
        if (period != null)
            IconAction(Res.drawable.close, "Show all time", content, actions::showAllTime)
    }
    if (picking)
        PeriodPick(
            period?.from,
            period?.to,
            state.latestDate,
            onClose = { picking = false },
            onPick = actions::showPeriod,
        )
}

@Composable
private fun Key(text: String) {
    val c = MaterialTheme.colorScheme
    Box(
        Modifier.clip(SmallShape)
            .background(c.surfaceContainerHigh)
            .border(1.dp, c.outlineVariant, SmallShape)
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(text, style = LocalMono.current, color = c.onSurface)
    }
}

@Composable
private fun SyncBadge(status: SyncStatus) {
    val c = MaterialTheme.colorScheme
    val (icon, text) =
        when (status) {
            SyncStatus.Synced -> Res.drawable.cloud_done to "Synced"
            SyncStatus.Syncing -> Res.drawable.sync to "Syncing..."
            SyncStatus.Offline,
            SyncStatus.NotConnected -> Res.drawable.cloud_off to "Offline"
            SyncStatus.Failed -> Res.drawable.error to "Sync failed"
        }
    val color = if (status == SyncStatus.Failed) c.error else c.onSurfaceVariant
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Symbol(icon, 16.dp, tint = color)
        OneLine(text, MaterialTheme.typography.labelMedium, color)
    }
}

@Composable
private fun RowScope.Total(label: String, amount: String, background: Color, content: Color) {
    Column(
        Modifier.weight(1f)
            .clip(LargeShape)
            .background(background)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, LargeShape)
            .padding(16.dp),
        Arrangement.spacedBy(4.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = content)
        Box(Modifier.height(with(LocalDensity.current) { 28.sp.toDp() }), Alignment.CenterStart) {
            FittedText(amount, MaterialTheme.typography.headlineMedium, content)
        }
    }
}

@Composable
private fun PersonRow(person: PersonRowUi, first: Boolean, last: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val none = CornerSize(0.dp)
    val shape =
        LargeShape.copy(
            topStart = if (first) LargeShape.topStart else none,
            topEnd = if (first) LargeShape.topEnd else none,
            bottomStart = if (last) LargeShape.bottomStart else none,
            bottomEnd = if (last) LargeShape.bottomEnd else none,
        )
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = 68.dp)
            .clip(shape)
            .background(if (person.selected) c.secondaryContainer else c.listSurface)
            .border(0.5.dp, c.outlineVariant, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        Arrangement.spacedBy(12.dp),
        Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    person.name,
                    Modifier.weight(1f, fill = false),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium,
                )
                if (person.hasCharge)
                    Symbol(
                        Res.drawable.event_repeat,
                        16.dp,
                        "Has a monthly charge",
                        c.onSurfaceVariant,
                    )
            }
            Text(
                person.balance.direction.label,
                style = MaterialTheme.typography.labelMedium,
                color = directionColor(person.balance.direction),
            )
        }
        Text(
            person.balance.text,
            style = MaterialTheme.typography.titleMedium,
            color = directionColor(person.balance.direction),
            maxLines = 1,
        )
    }
}

@Composable
private fun EmptyPeople(modifier: Modifier, showButton: Boolean, onAdd: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(
        modifier.fillMaxWidth().padding(24.dp),
        Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        Alignment.CenterHorizontally,
    ) {
        Symbol(Res.drawable.menu_book, 36.dp, tint = c.onSurfaceVariant)
        Text("No people yet", style = MaterialTheme.typography.titleMedium)
        Text(
            "Add someone to start tracking what you gave or received.",
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
            color = c.onSurfaceVariant,
        )
        if (showButton)
            AppButton(
                "Add person",
                onAdd,
                Modifier.padding(top = 8.dp),
                icon = Res.drawable.person_add,
            )
    }
}
