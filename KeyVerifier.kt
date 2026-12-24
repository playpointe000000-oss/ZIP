package tn.cvix.menu

import android.content.Context
import android.util.Base64
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec

data class Lic(val plan: String, val exp: Long)

object KeyVerifier {
    private const val PREF = "cvix_lic"
    private const val TOL = 5 * 60_000L
    private const val SEEN_STEP = 60_000L
    private val PLANS = setOf("HOUR", "D3", "WEEK", "MONTH")

    private fun b64u(s: String) = Base64.decode(
        s.replace('-', '+').replace('_', '/'), Base64.NO_WRAP or Base64.NO_PADDING)

    private fun pub(ctx: Context) = KeyFactory.getInstance("RSA").generatePublic(
        X509EncodedKeySpec(ctx.resources.openRawResource(R.raw.cvix_pub).readBytes()))

    fun parse(ctx: Context, token: String, hwid: String): Result<Lic> {
        val p = token.trim().split('.')
        if (p.size != 3 || p[0] != "CVIX1") return Result.failure(Exception("صيغة المفتاح غالطة"))
        return try {
            val payload = b64u(p[1])
            val sig = b64u(p[2])

            val v = Signature.getInstance("SHA256withRSA")
            v.initVerify(pub(ctx))
            v.update(payload)
            if (!v.verify(sig)) return Result.failure(Exception("توقيع مزوّر"))

            val f = String(payload).split('|')
            if (f.size != 3) return Result.failure(Exception("محتوى تالف"))
            if (f[0] !in PLANS) return Result.failure(Exception("خطة غير معروفة"))
            if (f[2] != "ANY" && f[2] != hwid) return Result.failure(Exception("مربوط بجهاز آخر"))

            val exp = f[1].toLongOrNull() ?: return Result.failure(Exception("تاريخ تالف"))
            val now = System.currentTimeMillis()
            if (now > exp + TOL) return Result.failure(Exception("المفتاح منتهي"))

            val sp = ctx.getSharedPreferences(PREF, 0)
            val seen = sp.getLong("seen", 0L)
            if (seen > 0 && now < seen - 15 * 60_000L)
                return Result.failure(Exception("الساعة مرجّعة — صحّح وقت الهاتف"))
            if (now > seen + SEEN_STEP) sp.edit().putLong("seen", now).apply()

            Result.success(Lic(f[0], exp))
        } catch (e: Exception) {
            Result.failure(Exception("تعذّر التحقق: " + (e.message ?: "")))
        }
    }

    fun store(ctx: Context, token: String) =
        ctx.getSharedPreferences(PREF, 0).edit().putString("token", token).apply()

    fun clear(ctx: Context) = ctx.getSharedPreferences(PREF, 0).edit().clear().apply()

    fun remaining(ctx: Context, hwid: String): Long {
        val t = ctx.getSharedPreferences(PREF, 0).getString("token", null) ?: return -1
        val r = parse(ctx, t, hwid)
        return if (r.isSuccess) (r.getOrThrow().exp - System.currentTimeMillis()).coerceAtLeast(0) else -1
    }

    fun planOf(ctx: Context): String? {
        val t = ctx.getSharedPreferences(PREF, 0).getString("token", null) ?: return null
        return runCatching { String(b64u(t.split('.')[1])).split('|')[0] }.getOrNull()
    }

    fun planMs(plan: String): Long = when (plan) {
        "HOUR" -> 3600e3.toLong()
        "D3" -> 3 * 86400e3
        "WEEK" -> 7 * 86400e3
        "MONTH" -> 30 * 86400e3
        else -> 0L
    }

    fun label(plan: String?): String = when (plan) {
        "HOUR" -> "ساعة"
        "D3" -> "3 أيام"
        "WEEK" -> "أسبوع"
        "MONTH" -> "شهر"
        else -> "—"
    }

    fun fmt(ms: Long): String {
        if (ms <= 0) return "00:00:00"
        val d = ms / 86_400_000
        val h = (ms / 3_600_000) % 24
        val m = (ms / 60_000) % 60
        val s = (ms / 1000) % 60
        return if (d > 0) "%d يوم %02d:%02d".format(d, h, m) else "%02d:%02d:%02d".format(h, m, s)
    }
}
