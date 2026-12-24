package tn.cvix.menu

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.*
import kotlinx.coroutines.*

class DashboardActivity : Activity() {
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private lateinit var hwid: String
    private lateinit var plan: TextView
    private lateinit var countdown: TextView
    private lateinit var diag: TextView
    private lateinit var pill: View
    private lateinit var pillRest: View
    private lateinit var master: Switch
    private lateinit var kids: List<Switch>

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        hwid = Hwid.get(this)
        if (KeyVerifier.remaining(this, hwid) <= 0) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        setContentView(R.layout.activity_dashboard)
        Cfg.load(this)

        plan = findViewById(R.id.plan)
        countdown = findViewById(R.id.countdown)
        diag = findViewById(R.id.diag)
        pill = findViewById(R.id.pill)
        pillRest = findViewById(R.id.pillRest)
        master = findViewById(R.id.swEsp)

        val swBox = findViewById<Switch>(R.id.swBox)
        val swLine = findViewById<Switch>(R.id.swLine)
        val swName = findViewById<Switch>(R.id.swName)
        val swDist = findViewById<Switch>(R.id.swDist)
        val swHp = findViewById<Switch>(R.id.swHp)
        val swAim = findViewById<Switch>(R.id.swAim)
        kids = listOf(swBox, swLine, swName, swDist, swHp)

        master.isChecked = Cfg.esp
        swBox.isChecked = Cfg.box
        swLine.isChecked = Cfg.line
        swName.isChecked = Cfg.name
        swDist.isChecked = Cfg.dist
        swHp.isChecked = Cfg.hp
        swAim.isChecked = Cfg.aim
        enableKids(Cfg.esp)

        master.setOnCheckedChangeListener { _, v -> Cfg.esp = v; enableKids(v); commit() }
        swBox.setOnCheckedChangeListener { _, v -> Cfg.box = v; commit() }
        swLine.setOnCheckedChangeListener { _, v -> Cfg.line = v; commit() }
        swName.setOnCheckedChangeListener { _, v -> Cfg.name = v; commit() }
        swDist.setOnCheckedChangeListener { _, v -> Cfg.dist = v; commit() }
        swHp.setOnCheckedChangeListener { _, v -> Cfg.hp = v; commit() }
        swAim.setOnCheckedChangeListener { _, v ->
            Cfg.aim = v
            commit()
            if (v && !AimbotService.on) {
                Toast.makeText(this, "فعّل خدمة aim من الإعدادات", Toast.LENGTH_LONG).show()
                Ui.aimPerm(this)
            }
        }

        findViewById<Button>(R.id.attach).setOnClickListener { attach() }
        findViewById<Button>(R.id.start).setOnClickListener { start() }
        findViewById<Button>(R.id.stop).setOnClickListener {
            stopService(Intent(this, OverlayService::class.java))
            Mem.detach()
            diag.text = "متوقف"
        }

        scope.launch { watch() }
    }

    private suspend fun watch() {
        while (true) {
            val left = KeyVerifier.remaining(this@DashboardActivity, hwid)
            if (left < 0) {
                Toast.makeText(this@DashboardActivity, "انتهى الكود", Toast.LENGTH_LONG).show()
                startActivity(Intent(this@DashboardActivity, LoginActivity::class.java))
                finish()
                break
            }
            val p = KeyVerifier.planOf(this@DashboardActivity)
            val total = KeyVerifier.planMs(p ?: "")
            plan.text = "الخطة: " + KeyVerifier.label(p)
            countdown.text = "متبقي: " + KeyVerifier.fmt(left)
            bindPill(if (total > 0) left.toFloat() / total else 0f)
            delay(1000)
        }
    }

    private fun enableKids(on: Boolean) {
        for (x in kids) { x.isEnabled = on; x.alpha = if (on) 1f else 0.45f }
    }

    private fun bindPill(f: Float) {
        val c = f.coerceIn(0.01f, 1f)
        pill.layoutParams = (pill.layoutParams as LinearLayout.LayoutParams).apply { weight = c }
        pillRest.layoutParams = (pillRest.layoutParams as LinearLayout.LayoutParams).apply { weight = 1f - c }
    }

    private fun commit() { Cfg.save(this); Cfg.push() }

    private fun attach() {
        diag.setTextColor(Color.parseColor("#4A6A75"))
        diag.text = "جاري المحاولة…"
        scope.launch(Dispatchers.IO) {
            val pid = Mem.pidOf("com.dts.freefireth") ?: Mem.pidOf("com.dts.freefiremax")
            val ok = pid != null && Mem.attach("com.dts.freefireth", this@DashboardActivity)
            withContext(Dispatchers.Main) {
                diag.setTextColor(Color.parseColor(if (ok) "#00E5FF" else "#FF6B6B"))
                diag.text = when {
                    pid == null -> "فري فاير ماشي شغّال — افتح اللعبة أولاً"
                    ok -> "مربوط • pid=$pid"
                    else -> "فشل — تأكد من root (pid=$pid)"
                }
            }
            if (ok) Mem.detach()
        }
    }

    private fun start() {
        if (KeyVerifier.remaining(this, hwid) <= 0) return
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "امنح صلاحية الـoverlay", Toast.LENGTH_LONG).show()
            Ui.overlayPerm(this)
            return
        }
        startForegroundService(Intent(this, OverlayService::class.java))
        Toast.makeText(this, "المنيو شغّال فوق اللعبة", Toast.LENGTH_SHORT).show()
        moveTaskToBack(true)
    }

    override fun onDestroy() { super.onDestroy(); scope.cancel() }
}
