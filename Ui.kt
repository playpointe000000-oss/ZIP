package tn.cvix.menu

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast

object Ui {
    fun overlayPerm(a: Activity) = a.startActivity(
        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + a.packageName)))

    fun aimPerm(a: Activity) = a.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))

    fun copy(a: Activity, s: String) {
        (a.getSystemService(Activity.CLIPBOARD_SERVICE) as ClipboardManager)
            .setPrimaryClip(ClipData.newPlainText("hwid", s))
        Toast.makeText(a, "تنُسخ", Toast.LENGTH_SHORT).show()
    }
}
