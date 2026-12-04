package pl.tvstraznik

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Strażnik: usługa ułatwień dostępu, która widzi, jaka aplikacja jest na ekranie.
 * W etapie 0 zasłania aplikacje tylko w czasie blokady testowej i zapisuje,
 * który sposób zasłaniania zadziałał (aktywność czy nakładka).
 */
class GuardService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var currentPackage: String? = null
    private var allowedPackages: Set<String> = emptySet()
    private var lastLockAt = 0L
    private var overlay: View? = null

    private val periodicCheck = object : Runnable {
        override fun run() {
            evaluate("sprawdzenie co 15 s")
            handler.postDelayed(this, CHECK_INTERVAL_MS)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        allowedPackages = findAllowedPackages()
        EventLog.add(this, "Usługa uruchomiona (użytkownik Androida: ${Process.myUserHandle()})")
        EventLog.add(this, "Dozwolone w teście: ${allowedPackages.sorted().joinToString()}")
        handler.removeCallbacks(periodicCheck)
        handler.postDelayed(periodicCheck, CHECK_INTERVAL_MS)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg != currentPackage) {
            currentPackage = pkg
            EventLog.add(this, "Na ekranie: $pkg")
        }
        evaluate("zmiana okna")
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        removeOverlay()
        if (instance === this) instance = null
        EventLog.add(this, "Usługa zatrzymana")
        super.onDestroy()
    }

    private fun evaluate(reason: String) {
        if (!TestBlock.isActive(this)) {
            removeOverlay()
            return
        }
        val pkg = currentPackage ?: return
        if (pkg in allowedPackages) return
        if (LockActivity.visible || overlay != null) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastLockAt < MIN_LOCK_GAP_MS) return
        lastLockAt = now
        lock(pkg, reason)
    }

    private fun lock(pkg: String, reason: String) {
        EventLog.add(this, "Blokada: zasłaniam $pkg ($reason)")
        // Najpierw ekran główny, żeby film nie grał dalej pod blokadą.
        performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
        handler.postDelayed({ showLockActivity() }, 400)
        handler.postDelayed({ verifyLockShown() }, 2500)
    }

    private fun showLockActivity() {
        try {
            val intent = Intent(this, LockActivity::class.java).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
            startActivity(intent)
        } catch (e: Exception) {
            EventLog.add(this, "Ekran blokady: błąd startu (${e.javaClass.simpleName})")
        }
    }

    private fun verifyLockShown() {
        if (!TestBlock.isActive(this)) return
        if (LockActivity.visible) {
            EventLog.add(this, "Blokada działa: ekran blokady (aktywność)")
        } else {
            EventLog.add(this, "Ekran blokady się nie pokazał, próbuję nakładki")
            showOverlay()
        }
    }

    private fun showOverlay() {
        if (overlay != null) return
        try {
            val view = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setBackgroundColor(Color.rgb(16, 20, 24))
                isFocusable = true
                isFocusableInTouchMode = true
                addView(label("Przerwa od telewizora", 40f, Color.WHITE))
                addView(label("Test blokady (nakładka)", 22f, Color.LTGRAY))
            }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.OPAQUE
            )
            windowManager().addView(view, params)
            view.requestFocus()
            overlay = view
            EventLog.add(this, "Blokada działa: nakładka ułatwień dostępu")
            val left = TestBlock.until(this) - System.currentTimeMillis()
            handler.postDelayed({ evaluate("koniec blokady") }, left.coerceAtLeast(0L) + 500)
        } catch (e: Exception) {
            EventLog.add(this, "Nakładka się nie udała (${e.javaClass.simpleName}: ${e.message})")
        }
    }

    private fun removeOverlay() {
        val view = overlay ?: return
        try {
            windowManager().removeView(view)
        } catch (ignored: Exception) {
        }
        overlay = null
        EventLog.add(this, "Nakładka zdjęta")
    }

    private fun label(text: String, size: Float, color: Int) = TextView(this).apply {
        this.text = text
        textSize = size
        setTextColor(color)
        gravity = Gravity.CENTER
    }

    private fun windowManager() = getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private fun findAllowedPackages(): Set<String> {
        val result = mutableSetOf(packageName, "com.android.systemui", "android")
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        try {
            packageManager.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)
                ?.activityInfo?.packageName?.let { result.add(it) }
            packageManager.queryIntentActivities(home, 0)
                .mapNotNull { it.activityInfo?.packageName }
                .forEach { result.add(it) }
        } catch (e: Exception) {
            EventLog.add(this, "Nie znalazłem ekranu głównego (${e.javaClass.simpleName})")
        }
        return result
    }

    companion object {
        private const val CHECK_INTERVAL_MS = 15_000L
        private const val MIN_LOCK_GAP_MS = 3_000L

        @Volatile
        var instance: GuardService? = null
            private set
    }
}
