package tn.cvix.menu

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import kotlinx.coroutines.*

class HomeActivity : Activity() {
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private lateinit var plan: TextView
    private lateinit var countdown: TextView
    private lateinit var enter: Button
    private lateinit var hwid: String

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        setContentView(R.layout.activity_home)
        hwid = Hwid.get(this)
        plan = findViewById(R.id.plan)
        countdown = findViewById(R.id.countdown)
        enter = findViewById(R.id.enter)

        enter.setOnClickListener {
            val next = if (KeyVerifier.remaining(this, hwid) > 0)
                DashboardActivity::class.java else LoginActivity::class.java
            startActivity(Intent(this, next))
        }
        findViewById<Button>(R.id.perms).setOnClickListener { perms() }
        findViewById<Button>(R.id.about).setOnClickListener { about() }

        scope.launch {
            while (true) {
                val left = KeyVerifier.remaining(this@HomeActivity, hwid)
                if (left < 0) {
                    plan.text = "غير مفعّل"
                    plan.setTextColor(Color.parseColor("#FF6B6B"))
                    countdown.text = "أدخل كود للتفعيل"
                    enter.text = getString(R.string.home_enter)
                } else {
                    plan.text = "مفعّل • " + KeyVerifier.label(KeyVerifier.planOf(this@HomeActivity))
                    plan.setTextColor(Color.parseColor("#00E5FF"))
                    countdown.text = "متبقي: " + KeyVerifier.fmt(left)
                    enter.text = getString(R.string.home_continue)
                }
                delay(1000)
            }
        }
    }

    private fun perms() {
        AlertDialog.Builder(this)
            .setTitle("الصلاحيات")
            .setMessage("1) صلاحية الـoverlay\n2) خدمة الـaim\n3) root مطلوب للقراءة")
            .setPositiveButton("overlay") { _, _ -> Ui.overlayPerm(this) }
            .setNeutralButton("aim") { _, _ -> Ui.aimPerm(this) }
            .setNegativeButton("إغلاق", null)
            .show()
    }

    private fun about() {
        AlertDialog.Builder(this)
            .setTitle("CVIX VIP 56.1")
            .setMessage("محرك قراءة فقط — بلا كتابة في ذاكرة اللعبة.")
            .setPositiveButton("نسخ HWID") { _, _ -> Ui.copy(this, hwid) }
            .setNegativeButton("إغلاق", null)
            .show()
    }

    override fun onDestroy() { super.onDestroy(); scope.cancel() }
}
