package app.debts.desktop

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toPainter
import androidx.compose.ui.input.key.*
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import app.debts.data.DebtsRepository
import app.debts.data.DriveRemote
import app.debts.data.FileStore
import app.debts.presentation.DebtsViewModel
import app.debts.ui.App
import java.awt.Dimension
import java.io.File
import java.io.RandomAccessFile
import javax.imageio.ImageIO
import kotlin.system.exitProcess
import kotlinx.coroutines.MainScope

private fun folder(variable: String, fallback: String): File {
    val base =
        System.getenv(variable)?.takeIf { it.startsWith("/") }
            ?: "${System.getProperty("user.home")}/$fallback"
    return File(base, "debts").apply { mkdirs() }
}

private val shortcuts = mapOf(Key.N to 'n', Key.G to 'g', Key.R to 'r', Key.Slash to '/')

private fun loadIcon() = ImageIO.read(object {}.javaClass.getResource("/icon.png")).toPainter()

fun main() {
    val data = folder("XDG_DATA_HOME", ".local/share")
    // Two copies running at once would overwrite each other's changes.
    val lock = RandomAccessFile(File(data, "lock"), "rw").channel.tryLock()
    if (lock == null) {
        System.err.println("Credyat is already open.")
        exitProcess(1)
    }
    application {
        val viewModel = remember {
            val remote = DriveRemote(DesktopAuth(folder("XDG_CONFIG_HOME", ".config")))
            DebtsViewModel(DebtsRepository(FileStore(data), remote, MainScope()))
        }
        val icon = remember { loadIcon() }
        Window(
            onCloseRequest = ::exitApplication,
            title = "Credyat",
            icon = icon,
            state = rememberWindowState(size = DpSize(1200.dp, 800.dp)),
            // On key release, so the letter is not also typed into the field that opens.
            onPreviewKeyEvent = {
                val key = shortcuts[it.key]
                when {
                    it.type != KeyEventType.KeyUp ||
                        it.isCtrlPressed ||
                        it.isAltPressed ||
                        it.isMetaPressed -> false
                    key != null -> viewModel.shortcut(key)
                    else -> false
                }
            },
        ) {
            LaunchedEffect(Unit) { window.minimumSize = Dimension(380, 560) }
            App(viewModel)
        }
    }
}
