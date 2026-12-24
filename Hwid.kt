package tn.cvix.menu

import android.content.Context
import android.os.Build
import android.provider.Settings
import java.security.MessageDigest

object Hwid {
    fun get(ctx: Context): String {
        val raw = Build.FINGERPRINT +
            Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ANDROID_ID) +
            Build.HARDWARE + Build.MODEL
        return MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
            .joinToString("") { "%02x".format(it) }.take(24)
    }
}
