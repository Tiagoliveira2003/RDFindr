package com.example.radiogoniometryapp.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.Drawable
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import com.example.radiogoniometryapp.R

private const val MARKER_SIZE_DP = 42
private const val ICON_SCALE = 1.08f
private const val CIRCLE_RADIUS_FACTOR = 0.38f

object CurrentPositionMarkerCache {
    private val cache = mutableMapOf<Int, Drawable>()

    fun get(context: Context, directionColor: Int): Drawable {

        cache[directionColor]?.let { return it }

        val density = context.resources.displayMetrics.density

        val size = (MARKER_SIZE_DP * density).toInt()
        val iconSize = (size * ICON_SCALE).toInt()
        val shadowPadding = (8 * density).toInt()

        val bitmap = createBitmap(size + shadowPadding * 2, size + shadowPadding * 2)

        val canvas = Canvas(bitmap)

        val centerX = bitmap.width / 2f
        val centerY = bitmap.height / 2f

        canvas.drawCircle(
            centerX,
            centerY,
            size * CIRCLE_RADIUS_FACTOR,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = directionColor
                style = Paint.Style.FILL

                setShadowLayer(
                    18f,
                    0f,
                    6f,
                    android.graphics.Color.argb(100, 0, 0, 0)
                )
            }
        )

        canvas.drawCircle(
            centerX,
            centerY,
            size * CIRCLE_RADIUS_FACTOR,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = directionColor
                style = Paint.Style.FILL
            }
        )

        val icon = ContextCompat.getDrawable(context, R.drawable.position_icon)!!

        icon.setTint(android.graphics.Color.WHITE)

        val left = (centerX - iconSize / 2f).toInt()
        val top = (centerY - iconSize / 2f).toInt()

        icon.setBounds(left, top, left + iconSize, top + iconSize)

        icon.draw(canvas)

        val drawable = bitmap.toDrawable(context.resources)

        cache[directionColor] = drawable

        return drawable
    }
}