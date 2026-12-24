package tn.cvix.menu

import android.content.Context
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.TimeUnit

object Mem {
    var base = 0L; private set
    private var pid = -1

    val attached get() = base != 0L

    @Synchronized
    fun attach(pkg: String, ctx: Context): Boolean {
        if (attached) return true
        val p = pidOf(pkg) ?: return false
        val maps = runRoot("cat /proc/$p/maps") ?: return false

        var found = 0L
        for (line in maps.lineSequence()) {
            if (line.contains("/libil2cpp.so") && line.contains("r-xp")) {
                found = line.substringBefore('-').toLongOrNull(16) ?: 0L
                break
            }
        }
        if (found == 0L) return false

        val shm = File(ctx.cacheDir, "cvix.shm").absolutePath
        val helper = ctx.applicationInfo.nativeLibraryDir + "/libcvixhelper.so"
        if (Native.startDaemon(p, shm, helper) != 0) return false

        pid = p
        base = found
        return true
    }

    @Synchronized
    fun detach() {
        runCatching { Native.stop() }
        base = 0L
        pid = -1
    }

    fun pidOf(pkg: String): Int? =
        runRoot("pidof $pkg")?.trim()?.split(' ')?.firstOrNull()?.toIntOrNull()

    fun runRoot(cmd: String): String? = try {
        val p = Runtime.getRuntime().exec(arrayOf("su", "-c", cmd))
        val out = p.inputStream.bufferedReader().readText()
        if (!p.waitFor(5, TimeUnit.SECONDS)) { p.destroy(); null } else out.ifBlank { null }
    } catch (e: Exception) { null }

    fun ptr(addr: Long): Long {
        val b = Native.read(addr, 8) ?: return 0L
        return ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN).long
    }

    fun i32(addr: Long): Int {
        val b = Native.read(addr, 4) ?: return 0
        return ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN).int
    }

    fun f32(addr: Long): Float {
        val b = Native.read(addr, 4) ?: return 0f
        return ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN).float
    }

    fun bool(addr: Long): Boolean = (Native.read(addr, 1)?.get(0) ?: 0).toInt() != 0

    fun floats(addr: Long, n: Int): FloatArray? {
        val b = Native.read(addr, n * 4) ?: return null
        val bb = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN)
        return FloatArray(n) { bb.float }
    }

    fun str(addr: Long): String {
        if (addr == 0L) return ""
        val b = Native.read(addr + 0x10, 48) ?: return ""
        val s = StringBuilder()
        for (c in b) { if (c.toInt() == 0) break; s.append(c.toInt().toChar()) }
        return s.toString()
    }
}
