package com.floatimage.app

import android.content.Context
import android.net.Uri
import java.io.File

/** Copies chosen photos, GIFs and videos and puts each one on the screen. Returns how many worked. */
object Picked {
    fun add(ctx: Context, uris: List<Uri>): Int {
        var added = 0
        for (u in uris) {
            try {
                val kind = if ((ctx.contentResolver.getType(u) ?: "").startsWith("video")) "video" else "image"
                val tmp = File(ctx.cacheDir, "pick.tmp")
                ctx.contentResolver.openInputStream(u)?.use { inp -> tmp.outputStream().use { inp.copyTo(it) } }
                Overlays.add(ctx.applicationContext, tmp, null, kind, null)
                added++
            } catch (e: Exception) { }
        }
        return added
    }
}
