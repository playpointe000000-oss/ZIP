package tn.cvix.menu

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import kotlinx.coroutines.*

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private var menu: LinearLayout? = null
    private var esp: EspView? = null
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var hwid = ""

    override fun onBind(i: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        hwid = Hwid.get(this)
        notifyFg()
        Sfx.play(this, "welcome_baby")
        addEsp()
        addMenu()
        Cfg.load(this)
        applyCfg()
        Cfg.onChange = { applyCfg() }
        scope.launch { loop() }
    }

    private suspend fun loop() {
        while (true) {
            if (KeyVerifier.remaining(this, hwid) <= 0) { stopSelf(); break }
            if (!Mem.attached) {
                for (p in listOf("com.dts.freefireth", "com.dts.freefiremax")) {
                    if (Mem.attach(p, this@OverlayService)) break
                }
            } else {
                val alive = Mem.pidOf("com.dts.freefireth") ?: Mem.pidOf("com.dts.freefiremax")
                if (alive == null) Mem.detach()
            }
            delay(2500)
        }
    }

    private fun applyCfg() {
        esp?.let {
            it.enabled = Cfg.esp
            it.showBox = Cfg.box
            it.showLine = Cfg.line
            it.showName = Cfg.name
            it.showDist = Cfg.dist
            it.showHp = Cfg.hp
        }
        AimbotService.on = Cfg.aim
    }

    private fun baseParams(type: Int, w: Int, h: Int) = WindowManager.LayoutParams(
        w, h, type,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT
    )

    private fun overlayType() =
        if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else WindowManager.LayoutParams.TYPE_PHONE

    private fun addEsp() {
        val v = EspView(this)
        val p = baseParams(overlayType(),
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
        p.flags = p.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        p.gravity = Gravity.TOP or Gravity.START
        wm.addView(v, p)
        esp = v
    }

    private fun addMenu() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#E605080D"))
            setPadding(28, 20, 28, 20)
            alpha = 0.4f
        }
        box.addView(TextView(this).apply {
            text = "CVIX VIP"
            setTextColor(Color.parseColor("#00E5FF"))
            textSize = 18f
            typeface = Typeface.MONOSPACE
        })

        val st = TextView(this).apply {
            setTextColor(Color.parseColor("#4A6A75")); textSize = 11f
        }
        box.addView(st)

        scope.launch {
            while (true) {
                withContext(Dispatchers.Main) {
                    st.text = if (Mem.attached)
                        "مربوط • " + KeyVerifier.fmt(KeyVerifier.remaining(this@OverlayService, hwid))
                    else "في انتظار اللعبة"
                }
                delay(1000)
            }
        }

        val master = sw("ESP", Cfg.esp) { v ->
            Cfg.esp = v; Cfg.save(this); Cfg.push()
        }
        box.addView(master)
        box.addView(sw("صناديق", Cfg.box) { v -> Cfg.box = v; Cfg.save(this); Cfg.push() })
        box.addView(sw("خطوط", Cfg.line) { v -> Cfg.line = v; Cfg.save(this); Cfg.push() })
        box.addView(sw("أسماء", Cfg.name) { v -> Cfg.name = v; Cfg.save(this); Cfg.push() })
        box.addView(sw("مسافة", Cfg.dist) { v -> Cfg.dist = v; Cfg.save(this); Cfg.push() })
        box.addView(sw("صحة", Cfg.hp) { v -> Cfg.hp = v; Cfg.save(this); Cfg.push() })
        box.addView(sw("Aim assist", Cfg.aim) { v -> Cfg.aim = v; Cfg.save(this); Cfg.push() })

        val p = baseParams(overlayType(), 460, WindowManager.LayoutParams.WRAP_CONTENT)
        p.gravity = Gravity.TOP or Gravity.START
        p.x = 40
        p.y = 220

        var dx = 0
        var dy = 0
        var fx = 0f
        var fy = 0f
        box.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    dx = p.x; dy = p.y; fx = e.rawX; fy = e.rawY; box.alpha = 1f; false
                }
                MotionEvent.ACTION_MOVE -> {
                    p.x = dx + (e.rawX - fx).toInt()
                    p.y = dy + (e.rawY - fy).toInt()
                    wm.updateViewLayout(box, p)
                    true
                }
                MotionEvent.ACTION_UP -> { box.alpha = 0.85f; true }
                else -> false
            }
        }
        wm.addView(box, p)
        menu = box
    }

    private fun sw(label: String, def: Boolean, cb: (Boolean) -> Unit): Switch {
        val s = Switch(this)
        s.text = label
        s.setTextColor(Color.parseColor("#B9F6FF"))
        s.textSize = 12f
        s.isChecked = def
        s.setOnCheckedChangeListener { _, v -> cb(v) }
        return s
    }

    private fun notifyFg() {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel("cvix", "CVIX", NotificationManager.IMPORTANCE_LOW))
        val n = Notification.Builder(this, "cvix")
            .setContentTitle("CVIX VIP شغّال")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34)
            startForeground(7, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(7, n)
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
        Cfg.onChange = null
        Mem.detach()
        Sfx.play(this, "desactivar")
        esp?.let { runCatching { wm.removeView(it) } }
        menu?.let { runCatching { wm.removeView(it) } }
    }
}
