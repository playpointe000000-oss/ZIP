package tn.cvix.menu

import android.content.Context

object Cfg {
    private const val P = "cvix_cfg"

    var esp = false
    var box = true
    var line = true
    var name = true
    var dist = true
    var hp = true
    var aim = false

    var onChange: (() -> Unit)? = null
    fun push() = onChange?.invoke()

    fun save(c: Context) {
        c.getSharedPreferences(P, 0).edit()
            .putBoolean("esp", esp).putBoolean("box", box).putBoolean("line", line)
            .putBoolean("name", name).putBoolean("dist", dist).putBoolean("hp", hp)
            .putBoolean("aim", aim).apply()
    }

    fun load(c: Context) {
        val sp = c.getSharedPreferences(P, 0)
        esp = sp.getBoolean("esp", false)
        box = sp.getBoolean("box", true)
        line = sp.getBoolean("line", true)
        name = sp.getBoolean("name", true)
        dist = sp.getBoolean("dist", true)
        hp = sp.getBoolean("hp", true)
        aim = sp.getBoolean("aim", false)
    }
}
