package pl.tvstraznik

import android.content.Context

/** Blokada testowa z etapu 0: zaczyna się po naciśnięciu przycisku i trwa 2 minuty. */
object TestBlock {
    private const val PREFS = "straznik"
    private const val KEY_UNTIL = "test_block_until"
    const val DURATION_MS = 2 * 60 * 1000L

    fun start(context: Context) {
        prefs(context).edit().putLong(KEY_UNTIL, System.currentTimeMillis() + DURATION_MS).apply()
    }

    fun stop(context: Context) {
        prefs(context).edit().putLong(KEY_UNTIL, 0L).apply()
    }

    fun until(context: Context): Long = prefs(context).getLong(KEY_UNTIL, 0L)

    fun isActive(context: Context): Boolean = System.currentTimeMillis() < until(context)

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
