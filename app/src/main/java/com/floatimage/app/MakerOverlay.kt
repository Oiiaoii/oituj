package com.floatimage.app

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/**
 * Scene making: the whole screen turns pitch black (in the chosen portrait or landscape), the photos float on top of
 * it and a small draggable panel offers Add, Finish, Save and Discard. Save, Finish and Discard bring the app back.
 */
object MakerOverlay {
    var active = false
        private set
    private var back: View? = null
    private var panel: View? = null
    private var panelLp: WindowManager.LayoutParams? = null
    private var gal: View? = null

    private fun wm(c: Context) = c.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private fun dp(c: Context, v: Int) = (v * c.resources.displayMetrics.density).toInt()

    fun start(ctx: Context, land: Boolean, openGallery: Boolean) {
        val c = ctx.applicationContext
        if (active) stop(c)
        active = true
        val w = wm(c)
        val b = View(c).apply { setBackgroundColor(Color.BLACK); setOnTouchListener { _, _ -> true } }
        val lp = WindowManager.LayoutParams(-1, -1, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.OPAQUE).apply {
            gravity = Gravity.TOP or Gravity.START
            screenOrientation = if (land) ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        try { w.addView(b, lp) } catch (e: Exception) { active = false; return }
        back = b
        // photos that are already on the screen must sit above the black
        Overlays.items.toList().forEach { Overlays.front(c, it) }
        showPanel(c)
        if (openGallery) openGallery(c)
    }

    fun stop(ctx: Context) {
        val c = ctx.applicationContext
        val w = wm(c)
        closeGallery(c, false)
        panel?.let { try { w.removeView(it) } catch (e: Exception) { } }
        back?.let { try { w.removeView(it) } catch (e: Exception) { } }
        panel = null; back = null; active = false
    }

    /** Keeps the panel above the photos (call after photos were added). */
    fun toFront(ctx: Context) {
        if (!active) return
        val c = ctx.applicationContext
        val p = panel ?: return
        val lp = panelLp ?: return
        try { wm(c).removeView(p) } catch (e: Exception) { }
        try { wm(c).addView(p, lp) } catch (e: Exception) { }
    }

    private fun showPanel(c: Context) {
        val surf = Color.parseColor("#F00F1729")
        fun pill(color: Int, r: Int) = GradientDrawable().apply { setColor(color); cornerRadius = dp(c, r).toFloat() }
        val bar = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply { setColor(surf); cornerRadius = dp(c, 30).toFloat(); setStroke(dp(c, 1), Color.parseColor("#552F80FF")) }
            setPadding(dp(c, 8), dp(c, 8), dp(c, 8), dp(c, 8))
        }
        val lp = WindowManager.LayoutParams(-2, -2, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT).apply { gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL; x = 0; y = dp(c, 40) }
        panelLp = lp

        // grip: drag the panel anywhere
        val grip = TextView(c).apply {
            text = "\u22EE\u22EE"; textSize = 18f; setTextColor(Color.parseColor("#8FA6CC")); gravity = Gravity.CENTER
            setPadding(dp(c, 8), dp(c, 8), dp(c, 8), dp(c, 8))
        }
        var lx = 0f; var ly = 0f
        grip.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { v.requestUnbufferedDispatch(e); lx = e.rawX; ly = e.rawY }
                MotionEvent.ACTION_MOVE -> {
                    lp.x += (e.rawX - lx).toInt(); lp.y -= (e.rawY - ly).toInt()
                    lx = e.rawX; ly = e.rawY
                    try { wm(c).updateViewLayout(bar, lp) } catch (x: Exception) { }
                }
            }
            true
        }
        bar.addView(grip)

        fun btn(label: String, bg: GradientDrawable, f: () -> Unit) {
            val t = TextView(c).apply {
                text = label; textSize = 14f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
                background = bg; setPadding(dp(c, 14), dp(c, 11), dp(c, 14), dp(c, 11))
                setOnClickListener { f() }
            }
            bar.addView(t, LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(c, 4); marginEnd = dp(c, 4) })
        }
        val acc = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(Color.parseColor("#2F80FF"), Color.parseColor("#18B4FF")))
            .apply { cornerRadius = dp(c, 20).toFloat() }
        btn("+ Add", pill(Color.parseColor("#26324F"), 20)) { openGallery(c) }
        btn("Finish", pill(Color.parseColor("#26324F"), 20)) { leave(c, "finish") }
        btn("Save", acc) { leave(c, "save") }
        btn("Discard", pill(Color.parseColor("#D64550"), 20)) { leave(c, "discard") }
        panel = bar
        try { wm(c).addView(bar, lp) } catch (e: Exception) { }
    }

    /** Finish, Save or Discard: the black screen goes away and the app comes back to do the rest. */
    private fun leave(c: Context, action: String) {
        SceneMaker.pending = action
        // start the app while the black screen is still visible (Android only lets an app with a visible window do that)
        try {
            c.startActivity(Intent(c, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP))
        } catch (e: Exception) {
            Toast.makeText(c, "Open Float Image to finish the scene", Toast.LENGTH_LONG).show()
        }
        stop(c)
    }

    fun openGallery(c: Context) {
        if (gal != null) return
        if (!GalleryPicker.hasAccess(c)) {
            Toast.makeText(c, "Allow photo access in the app first (Add photo on the Home tab)", Toast.LENGTH_LONG).show()
            return
        }
        val v = GalleryPicker.view(c, { uris ->
            val n = Picked.add(c, uris)
            if (n < uris.size) Toast.makeText(c, "Could not read one of the files", Toast.LENGTH_SHORT).show()
            toFront(c)
        }, { closeGallery(c, true) })
        val lp = WindowManager.LayoutParams(-1, -1, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.OPAQUE).apply { gravity = Gravity.TOP or Gravity.START }
        try { wm(c).addView(v, lp); gal = v } catch (e: Exception) { }
    }

    private fun closeGallery(c: Context, front: Boolean) {
        gal?.let { try { wm(c).removeView(it) } catch (e: Exception) { } }
        gal = null
        if (front) toFront(c)
    }
}
