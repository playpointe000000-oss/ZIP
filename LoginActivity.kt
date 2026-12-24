package tn.cvix.menu

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import kotlinx.coroutines.*

class LoginActivity : Activity() {
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private lateinit var status: TextView
    private lateinit var code: EditText
    private lateinit var hwid: String

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        setContentView(R.layout.activity_login)
        hwid = Hwid.get(this)
        status = findViewById(R.id.status)
        code = findViewById(R.id.code)

        findViewById<TextView>(R.id.hwid).text = hwid
        findViewById<Button>(R.id.copy).setOnClickListener { Ui.copy(this, hwid) }
        findViewById<Button>(R.id.back).setOnClickListener { finish() }
        findViewById<Button>(R.id.go).setOnClickListener { verify() }
    }

    private fun verify() {
        val tok = code.text.toString().trim()
        if (tok.isEmpty()) { status.text = "أدخل الكود"; return }

        val r = KeyVerifier.parse(this, tok, hwid)
        if (r.isSuccess) {
            KeyVerifier.store(this, tok)
            status.setTextColor(Color.parseColor("#00E5FF"))
            status.text = "تم التحقق — جاري الدخول"
            Sfx.play(this, "activar")
            scope.launch {
                delay(450)
                startActivity(Intent(this@LoginActivity, DashboardActivity::class.java))
                finish()
            }
        } else {
            status.setTextColor(Color.parseColor("#FF6B6B"))
            status.text = r.exceptionOrNull()?.message
            Sfx.play(this, "desactivar")
        }
    }

    override fun onDestroy() { super.onDestroy(); scope.cancel() }
}
