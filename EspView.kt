package tn.cvix.menu

import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View

class EspView(ctx: Context) : View(ctx) {
    var enabled = false
    var showBox = true
    var showLine = true
    var showName = true
    var showDist = true
    var showHp = true

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 3f; color = Color.parseColor("#00E5FF")
    }
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 9f; color = Color.parseColor("#00E5FF")
        alpha = 70; maskFilter = BlurMaskFilter(14f, BlurMaskFilter.Blur.NORMAL)
    }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#B9F6FF"); textSize = 30f; typeface = Typeface.MONOSPACE
    }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 2f; color = Color.parseColor("#00E5FF"); alpha = 150
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!enabled || !Mem.attached) { postInvalidateOnAnimation(); return }

        val w = width
        val h = height
        val list = try { EspEngine.tick(w, h) } catch (e: Throwable) { emptyList() }

        for (e in list) {
            val bh = (e.screenY - e.headY).coerceAtLeast(40f)
            val bw = bh * 0.45f
            if (showBox) {
                val r = RectF(e.screenX - bw / 2f, e.headY, e.screenX + bw / 2f, e.screenY)
                canvas.drawRect(r, glow)
                canvas.drawRect(r, paint)
            }
            if (showLine) canvas.drawLine(w / 2f, h - 40f, e.screenX, e.screenY, line)

            var ty = e.headY - 12f
            if (showName) { canvas.drawText(e.name.take(14), e.screenX, ty, text); ty -= 34f }
            if (showDist) { canvas.drawText("${e.dist.toInt()}m", e.screenX, ty, text); ty -= 34f }
            if (showHp) canvas.drawText("HP ${e.hp.toInt()}", e.screenX, ty, text)
        }
        postInvalidateOnAnimation()
    }
}
