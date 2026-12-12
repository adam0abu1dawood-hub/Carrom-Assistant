
package com.carromassistant

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager

class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var windowLayoutParams: WindowManager.LayoutParams
    private var arrowView: ArrowOverlayView? = null

    override fun onCreate() {
        super.onCreate()
        windowManager =
            getSystemService(Context.WINDOW_SERVICE) as WindowManager
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (arrowView == null) {
            showArrow()
        }

        return START_NOT_STICKY
    }

    private fun showArrow() {
        val density = resources.displayMetrics.density
        val size = (220 * density).toInt()

        val overlayType =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                WindowManager.LayoutParams.TYPE_PHONE
            }

        windowLayoutParams = WindowManager.LayoutParams(
            size,
            size,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (30 * density).toInt()
            y = (160 * density).toInt()
        }

        val view = ArrowOverlayView(this)
        arrowView = view

        try {
            windowManager.addView(view, windowLayoutParams)
        } catch (_: Exception) {
            arrowView = null
            stopSelf()
        }
    }

    override fun onDestroy() {
        arrowView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }
        }

        arrowView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private inner class ArrowOverlayView(
        context: Context
    ) : View(context) {

        private val density = resources.displayMetrics.density

        private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(0, 230, 100)
            strokeWidth = 7f * density
            strokeCap = Paint.Cap.ROUND
            style = Paint.Style.STROKE
        }

        private val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(0, 230, 100)
            style = Paint.Style.FILL
        }

        private val closePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(210, 35, 35, 35)
            style = Paint.Style.FILL
        }

        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 27f * density
            textAlign = Paint.Align.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }

        private var downRawX = 0f
        private var downRawY = 0f
        private var startX = 0
        private var startY = 0
        private var closePressed = false

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val centerX = width / 2f
            val topY = height * 0.23f
            val bottomY = height * 0.82f

            canvas.drawLine(
                centerX, bottomY,
                centerX, topY,
                linePaint
            )

            val arrowHead = Path().apply {
                moveTo(centerX, topY)
                lineTo(centerX - 22f * density, topY + 30f * density)
                lineTo(centerX + 22f * density, topY + 30f * density)
                close()
            }

            canvas.drawPath(arrowHead, headPaint)

            val closeX = width - 26f * density
            val closeY = 26f * density

            canvas.drawCircle(
                closeX, closeY,
                18f * density,
                closePaint
            )

            canvas.drawText(
                "×",
                closeX,
                closeY + 9f * density,
                textPaint
            )
        }

        @Suppress("ClickableViewAccessibility")
        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {

                MotionEvent.ACTION_DOWN -> {
                    closePressed =
                        event.x >= width - 52f * density &&
                        event.y <= 52f * density

                    downRawX = event.rawX
                    downRawY = event.rawY

                    startX = windowLayoutParams.x
                    startY = windowLayoutParams.y

                    return true
                }

                MotionEvent.ACTION_MOVE -> {
                    if (!closePressed) {
                        windowLayoutParams.x =
                            startX + (event.rawX - downRawX).toInt()

                        windowLayoutParams.y =
                            startY + (event.rawY - downRawY).toInt()

                        try {
                            windowManager.updateViewLayout(
                                this,
                                windowLayoutParams
                            )
                        } catch (_: Exception) {
                        }
                    }

                    return true
                }

                MotionEvent.ACTION_UP -> {
                    if (
                        closePressed &&
                        event.x >= width - 52f * density &&
                        event.y <= 52f * density
                    ) {
                        stopSelf()
                    }

                    closePressed = false
                    return true
                }

                MotionEvent.ACTION_CANCEL -> {
                    closePressed = false
                    return true
                }
            }

            return true
        }
    }
}
