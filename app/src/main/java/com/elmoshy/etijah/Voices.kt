package com.elmoshy.etijah

import android.content.Context

data class Voice(val id: String, val name: String, val group: String)

object Voices {
    val all = (1..5).map { Voice("eg$it", "مؤذن مصري $it", "eg") } + (1..5).map { Voice("sa$it", "مؤذن سعودي $it", "sa") }
    fun resId(ctx: Context, id: String): Int = ctx.resources.getIdentifier(id, "raw", ctx.packageName)
}
