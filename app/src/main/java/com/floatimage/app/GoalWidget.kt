package com.floatimage.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.view.Choreographer
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager

/**
 * A floating "Donation Goal" bar (title, robux icon with value / goal, green progress bar with the percentage).
 * Drag to move, double tap to hide. The value, goal, title and size are edited in the app (Tools tab).
 */
object GoalWidget {
    private var view: GoalView? = null
    private var lp: WindowManager.LayoutParams? = null
    private var pending = false
    var shown = false
        private set

    private fun prefs(c: Context) = c.getSharedPreferences("goal", Context.MODE_PRIVATE)
    fun title(c: Context): String = prefs(c).getString("title", "Donation Goal") ?: "Donation Goal"
    fun max(c: Context): Int = prefs(c).getInt("max", 1000).coerceAtLeast(1)
    fun value(c: Context): Int = prefs(c).getInt("value", 0).coerceIn(0, max(c))
    fun scale(c: Context): Int = prefs(c).getInt("scale", 100).coerceIn(50, 170)
    fun percent(c: Context): Int = (value(c).toLong() * 100L / max(c).toLong()).toInt()

    fun setTitle(c: Context, t: String) { prefs(c).edit().putString("title", t).apply(); refresh(c) }
    fun setMax(c: Context, m: Int) {
        val mm = m.coerceIn(1, 1_000_000_000)
        prefs(c).edit().putInt("max", mm).putInt("value", value(c).coerceAtMost(mm)).apply(); refresh(c)
    }
    fun setValue(c: Context, v: Int) { prefs(c).edit().putInt("value", v.coerceIn(0, max(c))).apply(); refresh(c) }
    fun setScale(c: Context, s: Int) { prefs(c).edit().putInt("scale", s.coerceIn(50, 170)).apply(); refresh(c) }

    private fun wm(c: Context) = c.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    fun show(ctx: Context) {
        val c = ctx.applicationContext
        if (view != null) { refresh(c); return }
        val d = c.resources.displayMetrics.density
        val v = GoalView(c)
        val w = (290 * d * scale(c) / 100f).toInt()
        val h = (82 * d * scale(c) / 100f).toInt()
        val p = prefs(c)
        val l = WindowManager.LayoutParams(w, h, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.TOP or Gravity.START
            x = p.getInt("gx", (c.resources.displayMetrics.widthPixels - w) / 2)
            y = p.getInt("gy", (110 * d).toInt())
        }
        v.attach(c, l)
        try { wm(c).addView(v, l) } catch (e: Exception) { return }
        view = v; lp = l; shown = true
        p.edit().putBoolean("on", true).apply()
        refresh(c)
    }

    /** remember = false when the whole app stops: the goal then comes back the next time you tap Show goal. */
    fun hide(ctx: Context, remember: Boolean) {
        val c = ctx.applicationContext
        view?.let { try { wm(c).removeView(it) } catch (e: Exception) { } }
        view = null; lp = null; shown = false
        if (remember) prefs(c).edit().putBoolean("on", false).apply()
    }

    fun refresh(ctx: Context) {
        val c = ctx.applicationContext
        val v = view ?: return
        val l = lp ?: return
        v.title = title(c); v.value = value(c); v.max = max(c)
        val d = c.resources.displayMetrics.density
        val w = (290 * d * scale(c) / 100f).toInt()
        val h = (82 * d * scale(c) / 100f).toInt()
        if (l.width != w || l.height != h) {
            l.x -= (w - l.width) / 2; l.y -= (h - l.height) / 2
            l.width = w; l.height = h
            try { wm(c).updateViewLayout(v, l) } catch (e: Exception) { }
        }
        v.invalidate()
    }

    private fun queue(c: Context) {
        if (pending) return
        pending = true
        Choreographer.getInstance().postFrameCallback {
            pending = false
            val v = view; val l = lp
            if (v != null && l != null) try { wm(c).updateViewLayout(v, l) } catch (e: Exception) { }
        }
    }

    private class GoalView(ctx: Context) : View(ctx) {
        var title = "Donation Goal"
        var value = 0
        var max = 1000
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val rect = RectF()
        private val path = Path()
        private val green = Color.parseColor("#4CDE6B")

        fun attach(c: Context, l: WindowManager.LayoutParams) {
            var lx = 0f; var ly = 0f
            val gd = GestureDetector(c, object : GestureDetector.SimpleOnGestureListener() {
                override fun onDown(e: MotionEvent): Boolean = true
                override fun onDoubleTap(e: MotionEvent): Boolean { hide(c, true); return true }
            })
            setOnTouchListener { v, e ->
                gd.onTouchEvent(e)
                when (e.actionMasked) {
                    MotionEvent.ACTION_DOWN -> { v.requestUnbufferedDispatch(e); lx = e.rawX; ly = e.rawY }
                    MotionEvent.ACTION_MOVE -> {
                        l.x += (e.rawX - lx).toInt(); l.y += (e.rawY - ly).toInt()
                        lx = e.rawX; ly = e.rawY
                        queue(c)
                    }
                    MotionEvent.ACTION_UP -> c.getSharedPreferences("goal", Context.MODE_PRIVATE).edit().putInt("gx", l.x).putInt("gy", l.y).apply()
                }
                true
            }
        }

        override fun onDraw(cv: Canvas) {
            val w = width.toFloat(); val h = height.toFloat()
            val d = resources.displayMetrics.density
            val pad = h * 0.14f
            // card
            p.style = Paint.Style.FILL; p.color = Color.parseColor("#2B343C")
            rect.set(0f, 0f, w, h); cv.drawRoundRect(rect, h * 0.22f, h * 0.22f, p)
            p.style = Paint.Style.STROKE; p.strokeWidth = d; p.color = Color.parseColor("#26FFFFFF")
            rect.set(d / 2, d / 2, w - d / 2, h - d / 2); cv.drawRoundRect(rect, h * 0.22f, h * 0.22f, p)

            // right: robux icon + "value / goal"
            val ts = h * 0.27f
            val base = h * 0.40f
            p.style = Paint.Style.FILL; p.typeface = Typeface.DEFAULT_BOLD; p.textSize = ts; p.color = Color.WHITE
            val vt = String.format("%,d / %,d", value, max)
            p.textAlign = Paint.Align.RIGHT
            cv.drawText(vt, w - pad, base, p)
            val tw = p.measureText(vt)
            val r = ts * 0.46f
            val cx = w - pad - tw - r * 1.5f
            val cy = base - ts * 0.34f
            p.style = Paint.Style.STROKE; p.strokeWidth = h * 0.032f; p.color = Color.WHITE
            path.reset()
            for (i in 0..5) {
                val a = Math.toRadians(-90.0 + 60.0 * i)
                val x = cx + r * Math.cos(a).toFloat(); val y = cy + r * Math.sin(a).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close(); cv.drawPath(path, p)
            val q = r * 0.36f
            rect.set(cx - q, cy - q, cx + q, cy + q); cv.drawRoundRect(rect, q * 0.35f, q * 0.35f, p)

            // left: title (shortened when it would run into the value)
            p.style = Paint.Style.FILL; p.textAlign = Paint.Align.LEFT; p.textSize = ts; p.color = Color.WHITE
            val room = (cx - r * 1.4f) - pad - pad
            var t = title
            if (p.measureText(t) > room) {
                while (t.length > 1 && p.measureText("$t...") > room) t = t.dropLast(1)
                t = "$t..."
            }
            cv.drawText(t, pad, base, p)

            // progress bar
            val top = h * 0.57f; val bottom = h * 0.89f
            val frac = if (max <= 0) 0f else (value.toFloat() / max.toFloat()).coerceIn(0f, 1f)
            rect.set(pad, top, w - pad, bottom)
            val br = (bottom - top) / 2f
            p.style = Paint.Style.FILL; p.color = Color.argb(90, 76, 222, 107)
            cv.drawRoundRect(rect, br, br, p)
            if (frac > 0f) {
                cv.save()
                path.reset(); path.addRoundRect(rect, br, br, Path.Direction.CW); cv.clipPath(path)
                p.color = green
                cv.drawRect(pad, top, pad + (w - 2 * pad) * frac, bottom, p)
                cv.restore()
            }
            // percentage text with a dark outline
            val pct = (value.toLong() * 100L / max.coerceAtLeast(1).toLong()).toInt()
            val label = "$pct%"
            p.textAlign = Paint.Align.CENTER; p.textSize = h * 0.21f
            val ty = (top + bottom) / 2f - (p.ascent() + p.descent()) / 2f
            p.style = Paint.Style.STROKE; p.strokeWidth = h * 0.045f; p.color = Color.parseColor("#66000000")
            cv.drawText(label, w / 2f, ty, p)
            p.style = Paint.Style.FILL; p.color = Color.WHITE
            cv.drawText(label, w / 2f, ty, p)
        }
    }
}
