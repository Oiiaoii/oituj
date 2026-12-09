package com.floatimage.app

import android.graphics.Color

/** Colour themes for the app screens. All of them are dark so text stays easy to read. */
object Themes {
    class T(
        val id: String, val name: String,
        val bg: Int, val card: Int, val card2: Int, val border: Int,
        val accent: Int, val accent2: Int, val muted: Int
    )

    private fun c(s: String) = Color.parseColor(s)

    val all = listOf(
        T("ocean", "Ocean", c("#070B14"), c("#0F1729"), c("#17233B"), c("#1E2C4B"), c("#2F80FF"), c("#18B4FF"), c("#8FA6CC")),
        T("midnight", "Midnight", c("#000000"), c("#0B0B10"), c("#16161E"), c("#25252F"), c("#5B8CFF"), c("#A7B6FF"), c("#9A9DB5")),
        T("emerald", "Emerald", c("#04110C"), c("#0A1C15"), c("#11291F"), c("#1B3A2D"), c("#17C27A"), c("#3DE6B0"), c("#8FC4AD")),
        T("violet", "Violet", c("#0B0714"), c("#151022"), c("#211A36"), c("#2D2448"), c("#8B5CF6"), c("#B794FF"), c("#A99BD0")),
        T("sunset", "Sunset", c("#120A06"), c("#1E130C"), c("#2C1C12"), c("#432A1A"), c("#FF7A1A"), c("#FFB02E"), c("#D2A98A")),
        T("crimson", "Crimson", c("#12060A"), c("#1F0C12"), c("#2E1219"), c("#451B26"), c("#E5233B"), c("#FF5C6C"), c("#D49AA4"))
    )

    fun get(id: String?): T = all.firstOrNull { it.id == id } ?: all[0]
}
