package pl.tvstraznik

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Ekran testowy etapu 0: stan strażnika, przycisk blokady testowej i dziennik zdarzeń. */
class MainActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var status: TextView
    private lateinit var events: TextView

    private val refresher = object : Runnable {
        override fun run() {
            refresh()
            handler.postDelayed(this, 2000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        status = TextView(this).apply {
            textSize = 18f
            setTextColor(Color.WHITE)
            setPadding(0, 16, 0, 16)
        }
        events = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.LTGRAY)
            typeface = Typeface.MONOSPACE
        }

        val testButton = button("Blokada testowa 2 min") {
            TestBlock.start(this)
            EventLog.add(this, "Start blokady testowej na 2 minuty")
            refresh()
        }
        val stopButton = button("Zakończ test") {
            TestBlock.stop(this)
            EventLog.add(this, "Test zakończony ręcznie")
            refresh()
        }
        val settingsButton = button("Ustawienia ułatwień dostępu") { openAccessibilitySettings() }

        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(testButton)
            addView(stopButton)
            addView(settingsButton)
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 32, 48, 32)
            addView(TextView(this@MainActivity).apply {
                text = "TV Strażnik – test (etap 0)"
                textSize = 28f
                setTextColor(Color.WHITE)
            })
            addView(status)
            addView(buttons)
            addView(TextView(this@MainActivity).apply {
                text = "Ostatnie zdarzenia (najnowsze na górze):"
                textSize = 18f
                setTextColor(Color.WHITE)
                setPadding(0, 24, 0, 8)
            })
            addView(events)
        }

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.rgb(16, 20, 24))
            isFocusable = true
            addView(content)
        }
        setContentView(scroll)
        testButton.requestFocus()
    }

    override fun onResume() {
        super.onResume()
        handler.post(refresher)
    }

    override fun onPause() {
        handler.removeCallbacks(refresher)
        super.onPause()
    }

    private fun button(text: String, onClick: () -> Unit) = Button(this).apply {
        this.text = text
        setOnClickListener { onClick() }
    }

    private fun refresh() {
        val until = TestBlock.until(this)
        val block = if (System.currentTimeMillis() < until) {
            "aktywna do " + SimpleDateFormat("HH:mm:ss", Locale.ROOT).format(Date(until))
        } else {
            "wyłączona"
        }
        status.text = buildString {
            appendLine("Usługa włączona w ustawieniach: ${yesNo(isServiceEnabled())}")
            appendLine("Usługa działa teraz: ${yesNo(GuardService.instance != null)}")
            appendLine("Użytkownik Androida: ${Process.myUserHandle()}")
            append("Blokada testowa: $block")
        }
        val lines = EventLog.latest(this, 20)
        events.text = if (lines.isEmpty()) "Brak zdarzeń" else lines.joinToString("\n")
    }

    private fun yesNo(value: Boolean) = if (value) "tak" else "nie"

    private fun isServiceEnabled(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val me = ComponentName(this, GuardService::class.java)
        return enabled.split(':').any { ComponentName.unflattenFromString(it) == me }
    }

    private fun openAccessibilitySettings() {
        try {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        } catch (e: Exception) {
            EventLog.add(this, "Nie mogę otworzyć ustawień ułatwień dostępu (${e.javaClass.simpleName})")
            refresh()
        }
    }
}
