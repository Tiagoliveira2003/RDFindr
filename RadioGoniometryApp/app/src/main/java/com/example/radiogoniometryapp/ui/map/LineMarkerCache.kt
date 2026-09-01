package com.example.radiogoniometryapp.ui.map

import android.content.Context
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import com.example.radiogoniometryapp.R

object LineMarkerCache {
    private val cache = HashMap<Pair<Int, Int>, Drawable>()

    fun get(context: Context, color: Int, size: Int): Drawable {
        val key = color to size

        return cache.getOrPut(key) {
            val drawable = ContextCompat.getDrawable(context, R.drawable.line_marker)!!.mutate()

            val bitmap = createBitmap(size, size)
            val canvas = Canvas(bitmap)

            drawable.setBounds(0, 0, size, size)
            drawable.draw(canvas)

            bitmap.toDrawable(context.resources).apply { setTint(color) }
        }
    }
}