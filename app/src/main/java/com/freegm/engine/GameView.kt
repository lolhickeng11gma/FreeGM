package com.freegm.engine

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View

class GameView(ctx: Context, private val engine: GameEngine) : View(ctx) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var scale = 1f
    private var ox = 0f
    private var oy = 0f

    override fun onDraw(c: Canvas) {
        engine.update()
        val r = engine.room
        scale = minOf(width / r.width.toFloat(), height / r.height.toFloat())
        ox = (width - r.width * scale) / 2f
        oy = (height - r.height * scale) / 2f
        c.drawColor(Color.BLACK)
        c.save()
        c.translate(ox, oy)
        c.scale(scale, scale)
        c.clipRect(0f, 0f, r.width.toFloat(), r.height.toFloat())
        paint.color = r.bg.toInt()
        c.drawRect(0f, 0f, r.width.toFloat(), r.height.toFloat(), paint)
        for (i in engine.instances) {
            paint.color = i.obj.color.toInt()
            c.drawRect(i.x, i.y, i.x + i.obj.w, i.y + i.obj.h, paint)
        }
        c.restore()
        engine.lastError?.let {
            paint.color = Color.RED
            paint.textSize = 32f
            c.drawText(it, 16f, 48f, paint)
        }
        postInvalidateOnAnimation()
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        engine.touchX = (e.x - ox) / scale
        engine.touchY = (e.y - oy) / scale
        engine.touching = e.actionMasked != MotionEvent.ACTION_UP &&
            e.actionMasked != MotionEvent.ACTION_CANCEL
        return true
    }
}
