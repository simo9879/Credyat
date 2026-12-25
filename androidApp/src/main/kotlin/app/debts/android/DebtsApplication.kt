package app.debts.android

import android.app.Application
import app.debts.data.DebtsRepository
import app.debts.data.DriveRemote
import app.debts.data.FileStore
import kotlinx.coroutines.MainScope

class DebtsApplication : Application() {
    val auth by lazy { AndroidAuth(this) }
    val repository by lazy { DebtsRepository(FileStore(filesDir), DriveRemote(auth), MainScope()) }
}
