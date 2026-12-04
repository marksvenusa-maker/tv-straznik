package pl.tvstraznik

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Prosty dziennik zdarzeń zapisywany w pliku aplikacji.
 * Przeżywa restart Streamera, więc po teście widać, co się działo.
 */
object EventLog {
    private const val FILE_NAME = "zdarzenia.log"
    private const val MAX_LINES = 300
    private val lock = Any()

    fun add(context: Context, message: String) {
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).format(Date())
        try {
            synchronized(lock) {
                val file = File(context.filesDir, FILE_NAME)
                val lines = if (file.exists()) file.readLines().toMutableList() else mutableListOf()
                lines.add("$time  $message")
                file.writeText(lines.takeLast(MAX_LINES).joinToString("\n") + "\n")
            }
        } catch (ignored: Exception) {
            // Dziennik nie może nigdy wywrócić strażnika.
        }
    }

    fun latest(context: Context, count: Int): List<String> {
        return try {
            synchronized(lock) {
                val file = File(context.filesDir, FILE_NAME)
                if (!file.exists()) {
                    emptyList()
                } else {
                    file.readLines().filter { it.isNotBlank() }.takeLast(count).reversed()
                }
            }
        } catch (ignored: Exception) {
            emptyList()
        }
    }
}
