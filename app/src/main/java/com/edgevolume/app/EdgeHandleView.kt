package com.edgevolume.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import android.media.AudioManager
import android.graphics.Color
import kotlin.math.abs

class EdgeHandleView(
    context: Context,
    private val audioManager: AudioManager
) : View(context) {

    private val density = resources.displayMetrics.density

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private var lastY = 0f
    private var accumulatedDistance = 0f

    private val stepDistance = 18f * density

    init {
        alpha = EdgeVolumePrefs.getHandleAlpha(context)
        isClickable = true
        contentDescription = "اسحب لأعلى لرفع الصوت ولأسفل لخفضه"
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val width = width.toFloat()
        val height = height.toFloat()

        paint.color = Color.argb(190, 35, 43, 58)
        canvas.drawRoundRect(
            RectF(0f, 0f, width, height),
            width / 2f,
            width / 2f,
            paint
        )

        paint.color = Color.WHITE
        paint.alpha = 220

        val centerX = width / 2f
        val lineWidth = 3f * density
        val lineHeight = 28f * density

        canvas.drawRoundRect(
            RectF(
                centerX - lineWidth / 2f,
                height / 2f - lineHeight / 2f,
                centerX + lineWidth / 2f,
                height / 2f + lineHeight / 2f
            ),
            lineWidth,
            lineWidth,
            paint
        )
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {

        when (event.actionMasked) {

            MotionEvent.ACTION_DOWN -> {
                lastY = event.rawY
                accumulatedDistance = 0f
                parent?.requestDisallowInterceptTouchEvent(true)
                return true
            }

            MotionEvent.ACTION_MOVE -> {

                val currentY = event.rawY
                val difference = lastY - currentY

                accumulatedDistance += difference
                lastY = currentY

                while (abs(accumulatedDistance) >= stepDistance) {

                    if (accumulatedDistance > 0f) {
                        audioManager.adjustStreamVolume(
                            AudioManager.STREAM_MUSIC,
                            AudioManager.ADJUST_RAISE,
                            AudioManager.FLAG_SHOW_UI
                        )

                        accumulatedDistance -= stepDistance

                    } else {
                        audioManager.adjustStreamVolume(
                            AudioManager.STREAM_MUSIC,
                            AudioManager.ADJUST_LOWER,
                            AudioManager.FLAG_SHOW_UI
                        )

                        accumulatedDistance += stepDistance
                    }
                }

                return true
            }

            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> {
                performClick()
                return true
            }
        }

        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}