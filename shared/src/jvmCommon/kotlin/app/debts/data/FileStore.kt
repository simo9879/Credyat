package app.debts.data

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

class FileStore(private val dir: File) : LocalFiles {
    init {
        dir.mkdirs()
    }

    override fun read(name: String): String? = File(dir, name).takeIf { it.exists() }?.readText()

    // Written to a second file first, so a crash midway leaves the old one intact.
    override fun write(name: String, text: String) {
        val temp = File(dir, "$name.tmp")
        temp.outputStream().use {
            it.write(text.toByteArray())
            it.fd.sync()
        }
        Files.move(
            temp.toPath(),
            File(dir, name).toPath(),
            StandardCopyOption.REPLACE_EXISTING,
            StandardCopyOption.ATOMIC_MOVE,
        )
    }

    override fun setAside(name: String) {
        File(dir, name).renameTo(File(dir, "$name.unreadable-${System.currentTimeMillis()}"))
    }
}
