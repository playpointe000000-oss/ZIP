package tn.cvix.menu

import kotlin.math.abs
import kotlin.math.sqrt

data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    fun len() = sqrt(x * x + y * y + z * z)
}

data class Entity(
    val screenX: Float, val screenY: Float, val dist: Float,
    val hp: Float, val name: String, val headY: Float
)

object EspEngine {
    private var matrix = FloatArray(16)
    private var localPos = Vec3(0f, 0f, 0f)
    private var localTeam = 0

    fun tick(w: Int, h: Int): List<Entity> {
        if (!Mem.attached || w <= 0 || h <= 0) return emptyList()

        val facadeCls = Mem.ptr(Mem.base + Offsets.GAMEFACADE_CLASS)
        if (facadeCls == 0L) return emptyList()
        val statics = Mem.ptr(facadeCls + Offsets.STATIC_FIELDS)
        val facade = Mem.ptr(statics + Offsets.GAMEFACADE_INSTANCE)
        if (facade == 0L) return emptyList()
        val match = Mem.ptr(facade + Offsets.MATCH)
        if (match == 0L) return emptyList()

        val local = Mem.ptr(match + Offsets.LOCAL_PLAYER)
        if (local != 0L) {
            localTeam = Mem.i32(local + Offsets.ENT_TEAM)
            Mem.floats(local + Offsets.ENT_POSITION, 3)?.let {
                localPos = Vec3(it[0], it[1], it[2])
            }
        }

        val cam = Mem.ptr(match + Offsets.CAMERA)
        if (cam == 0L) return emptyList()
        matrix = Mem.floats(cam + Offsets.VIEW_MATRIX, 16) ?: return emptyList()

        val pm = Mem.ptr(match + Offsets.PLAYER_MANAGER)
        if (pm == 0L) return emptyList()
        val list = Mem.ptr(pm + Offsets.PLAYER_LIST)
        if (list == 0L) return emptyList()
        val size = Mem.i32(list + Offsets.LIST_SIZE)
        val items = Mem.ptr(list + Offsets.LIST_ITEMS)
        if (items == 0L || size <= 0 || size > 60) return emptyList()

        val out = ArrayList<Entity>()
        for (i in 0 until size) {
            val e = Mem.ptr(items + Offsets.ARRAY_DATA + i * 8L)
            if (e == 0L || e == local) continue
            if (Mem.bool(e + Offsets.ENT_IS_DEAD)) continue
            if (Mem.i32(e + Offsets.ENT_TEAM) == localTeam) continue

            val pos = Mem.floats(e + Offsets.ENT_POSITION, 3) ?: continue
            val p = Vec3(pos[0], pos[1], pos[2])
            val head = Mem.floats(e + Offsets.ENT_HEAD, 3)?.let { Vec3(it[0], it[1], it[2]) } ?: p
            val d = (p - localPos).len()
            if (d > 400f) continue

            val sp = w2s(p, w, h) ?: continue
            val hp = w2s(head, w, h) ?: sp

            out.add(Entity(sp.first, sp.second, d, Mem.f32(e + Offsets.ENT_HEALTH),
                Mem.str(Mem.ptr(e + Offsets.ENT_NAME)), hp.second))
        }
        return out.sortedBy { it.dist }
    }

    fun w2s(v: Vec3, w: Int, h: Int): Pair<Float, Float>? {
        val m = matrix
        val cx = m[0] * v.x + m[4] * v.y + m[8] * v.z + m[12]
        val cy = m[1] * v.x + m[5] * v.y + m[9] * v.z + m[13]
        val cw = m[3] * v.x + m[7] * v.y + m[11] * v.z + m[15]
        if (cw < 0.01f) return null
        val sx = (w / 2f) * (1f + cx / cw)
        val sy = (h / 2f) * (1f - cy / cw)
        if (abs(sx) > w * 4f || abs(sy) > h * 4f) return null
        return sx to sy
    }
}
