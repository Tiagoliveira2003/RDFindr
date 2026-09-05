package com.example.radiogoniometryapp.ui.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.Drawable
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable

object CircleMarkerCache {

    private val cache = HashMap<Pair<Triple<Int, Int, Int>, Int>, Drawable>()

    fun get(
        context: Context,
        color: Int,
        size: Int,
        alpha: Int = 255,
        strokeColor: Int = Color.BLACK
    ): Drawable {

        val key = Pair(Triple(color, size, alpha), strokeColor)

        return cache.getOrPut(key) {
            val bitmap = createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val cx = size / 2f
            val radius = cx - 2f

            val fillPaint = Paint().apply {
                this.color = Color.argb(
                    alpha,
                    Color.red(color),
                    Color.green(color),
                    Color.blue(color)
                )
                style = Paint.Style.FILL
                isAntiAlias = true
            }

            val strokePaint = Paint().apply {
                this.color = strokeColor
                style = Paint.Style.STROKE
                strokeWidth = 3f
                isAntiAlias = true
            }

            canvas.drawCircle(cx, cx, radius, fillPaint)
            canvas.drawCircle(cx, cx, radius, strokePaint)

            bitmap.toDrawable(context.resources)
        }
    }
}