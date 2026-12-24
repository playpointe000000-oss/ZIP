package tn.cvix.menu

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent

class AimbotService : AccessibilityService() {
    companion object { @Volatile var on = false }

    private val h = Handler(Looper.getMainLooper())
    private var last = 0L

    override fun onServiceConnected() { h.post(tick) }
    override fun onAccessibilityEvent(e: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    private val tick = object : Runnable {
        override fun run() {
            if (on && Mem.attached && System.currentTimeMillis() - last > 90) {
                last = System.currentTimeMillis()
                val dm = resources.displayMetrics
                val t = runCatching { EspEngine.tick(dm.widthPixels, dm.heightPixels) }
                    .getOrNull()?.firstOrNull { it.dist < 180f }
                if (t != null) tap(t.screenX, t.headY + 40f)
            }
            h.postDelayed(this, 60)
        }
    }

    private fun tap(x: Float, y: Float) {
        val p = Path().apply { moveTo(x, y) }
        val g = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(p, 0, 24))
            .build()
        dispatchGesture(g, null, null)
    }
}
