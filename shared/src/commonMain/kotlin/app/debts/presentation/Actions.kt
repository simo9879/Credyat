package app.debts.presentation

import app.debts.data.ThemeChoice
import kotlinx.datetime.LocalDate

// What each screen can ask for. The screens only know these, not who handles them.

interface PeopleActions {
    fun openPerson(id: String)

    fun addPerson()

    fun openSettings()

    fun search(query: String)

    fun searchFocusChanged(focused: Boolean)

    fun toggleArchivedShown()

    /** Counts only records from [from] to [to], both included. */
    fun showPeriod(from: LocalDate, to: LocalDate)

    fun showAllTime()

    /** The list left the screen, so its search starts over next time. */
    fun peopleClosed()
}

interface PersonActions {
    fun back()

    fun editPerson()

    fun setArchived(archived: Boolean)

    fun askToDeletePerson()

    fun addRecord(gave: Boolean)

    fun editRecord(id: String)

    /** Opens a new charge when [id] is null. */
    fun editCharge(id: String?)
}

interface SettingsActions {
    fun back()

    fun setTheme(theme: ThemeChoice)

    fun connectDrive()

    fun syncNow()

    fun askToRestore()

    fun disconnectDrive()
}

interface DialogActions {
    fun changeName(name: String)

    fun changeNote(note: String)

    fun changeAmount(text: String)

    fun typeAmount(key: Char)

    fun eraseAmount()

    /** [positive] means "I gave" or "Owes me". */
    fun changeDirection(positive: Boolean)

    fun changeDate(date: LocalDate)

    fun changeDay(text: String)

    fun changeStart(date: LocalDate)

    fun changeEnd(date: LocalDate?)

    fun changePaused(paused: Boolean)

    /** Saves the open form, or goes ahead with what the open dialog asks. */
    fun confirmDialog()

    /** Deletes the record or charge being edited. */
    fun deleteEdited()

    fun closeDialog()
}

interface AppActions : PeopleActions, PersonActions, SettingsActions, DialogActions {
    override fun back()

    fun undo()
}
