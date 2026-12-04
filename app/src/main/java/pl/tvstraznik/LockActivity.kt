package pl.tvstraznik

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale

/** Pełnoekranowy ekran blokady. Znika sam, gdy blokada testowa się skończy. */
class LockActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var countdown: TextView

    private val tick = object : Runnable {
        override fun run() {
            val left = TestBlock.until(this@LockActivity) - System.currentTimeMillis()
            if (left <= 0) {
                EventLog.add(this@LockActivity, "Koniec blokady testowej")
                finish()
                return
            }
            val seconds = left / 1000
            countdown.text = String.format(Locale.ROOT, "Koniec za %d:%02d", seconds / 60, seconds % 60)
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        countdown = label("", 26f, Color.LTGRAY)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.rgb(16, 20, 24))
            addView(label("Przerwa od telewizora", 44f, Color.WHITE))
            addView(label("Test blokady (etap 0)", 22f, Color.GRAY))
            addView(countdown)
        }
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        visible = true
        handler.post(tick)
    }

    override fun onPause() {
        visible = false
        handler.removeCallbacks(tick)
        super.onPause()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        // W czasie blokady przycisk Wstecz nie zamyka ekranu.
        if (keyCode == KeyEvent.KEYCODE_BACK) return true
        return super.onKeyDown(keyCode, event)
    }

    @Deprecated("Wstecz jest celowo zablokowany w czasie blokady")
    override fun onBackPressed() {
        // Celowo nic.
    }

    private fun label(text: String, size: Float, color: Int) = TextView(this).apply {
        this.text = text
        textSize = size
        setTextColor(color)
        gravity = Gravity.CENTER
        setPadding(0, 16, 0, 16)
    }

    companion object {
        @Volatile
        var visible = false
    }
}
