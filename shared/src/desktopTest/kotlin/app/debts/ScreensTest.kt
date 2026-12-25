package app.debts

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import app.debts.data.*
import app.debts.presentation.DebtsViewModel
import app.debts.ui.App
import java.io.File
import java.nio.file.Files
import kotlin.test.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.datetime.LocalDate

/** Draws every screen into build/screens, so layout changes can be looked at. */
class ScreensTest {
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val out = File("build/screens").apply { mkdirs() }

    @AfterTest fun stop() = scope.cancel()

    private fun viewModel(theme: ThemeChoice, filled: Boolean = true): DebtsViewModel {
        var time = 1_798_100_000_000
        val r =
            DebtsRepository(
                FileStore(Files.createTempDirectory("debts").toFile()),
                FakeDrive(),
                scope,
                { time++ },
                { LocalDate(2026, 12, 24) },
            )
        val vm = DebtsViewModel(r, scope)
        r.setTheme(theme)
        if (!filled) return vm
        r.savePerson(null, "Jonah Lindqvist", "Concert tickets & rideshare", -4_250)
        r.savePerson(null, "Alexandrina Konstantopoulos-Vandenberg", "", 124_850_000)
        r.savePerson(null, "Priya Nair", "", 0)
        r.savePerson(null, "يوسف العلوي", "", -1_800)
        val maya = r.savePerson(null, "Maya Patel", "Shared apartment utilities & groceries", 0)
        r.saveCharge(
            r.draftCharge(maya, null, 12_000, 1, LocalDate(2026, 10, 1), null, false, "Internet"),
        )
        r.saveRecord(maya, null, -8_000, LocalDate(2026, 11, 18), "Bank transfer")
        r.saveRecord(maya, null, 2_500, LocalDate(2026, 12, 24), "Dinner split")
        r.connect()
        vm.openPerson(maya)
        return vm
    }

    private fun draw(
        name: String,
        theme: ThemeChoice,
        wide: Boolean,
        vm: DebtsViewModel = viewModel(theme),
        click: Offset? = null,
        setup: DebtsViewModel.() -> Unit = {},
    ) {
        vm.setup()
        val scene =
            if (wide) ImageComposeScene(1200, 800, Density(1f)) { App(vm) }
            else ImageComposeScene(824, 1830, Density(2f)) { App(vm) }
        try {
            // Resources load in the background and sheets animate in.
            var image = scene.render(0)
            if (click != null) {
                scene.sendPointerEvent(PointerEventType.Press, click)
                scene.sendPointerEvent(PointerEventType.Release, click)
            }
            for (i in 1..25) {
                Thread.sleep(20)
                image = scene.render(i * 40_000_000L)
            }
            File(out, "$name.png").writeBytes(image.encodeToData()!!.bytes)
        } finally {
            scene.close()
        }
    }

    @Test
    fun phone() {
        val l = ThemeChoice.Light
        val d = ThemeChoice.Dark
        draw("phone-people-light", l, false) { back() }
        draw("phone-people-dark", d, false) { back() }
        draw("phone-period", l, false) {
            back()
            showPeriod(LocalDate(2026, 11, 1), LocalDate(2026, 11, 30))
        }
        draw("phone-period-picker", l, false, click = Offset(300f, 160f)) {
            back()
            showPeriod(LocalDate(2026, 11, 1), LocalDate(2026, 11, 30))
        }
        draw("phone-empty", l, false, viewModel(l, filled = false))
        draw("phone-detail-light", l, false)
        draw("phone-detail-dark", d, false) {
            editRecord(person!!.history.first().id)
            deleteEdited()
        }
        draw("phone-charges", l, false) {
            editCharge(null)
            changeName("Rent")
            changeAmount("900")
            changeDirection(false)
            confirmDialog()
        }
        draw("phone-record-light", l, false) { addRecord(gave = true) }
        draw("phone-record-dark", d, false) {
            editRecord(person!!.history.first().id)
            changeDirection(false)
        }
        draw("phone-person", l, false) { addPerson() }
        draw("phone-charge", l, false) { editCharge(person!!.charges.single().id) }
        draw("phone-settings", l, false) { openSettings() }
        draw("phone-delete", l, false) { askToDeletePerson() }
    }

    @Test
    fun desktop() {
        val l = ThemeChoice.Light
        val d = ThemeChoice.Dark
        draw("desktop-main-light", l, true)
        draw("desktop-main-dark", d, true)
        draw("desktop-period-picker", d, true, click = Offset(150f, 90f))
        draw("desktop-record", l, true) { addRecord(gave = true) }
        draw("desktop-charge", d, true) { editCharge(null) }
        draw("desktop-person", l, true) { addPerson() }
        draw("desktop-settings", d, true) { openSettings() }
    }
}
