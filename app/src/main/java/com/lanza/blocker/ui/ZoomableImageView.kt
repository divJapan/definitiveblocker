package com.lanza.blocker.ui

import android.content.Context
import android.graphics.Matrix
import android.graphics.PointF
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import androidx.appcompat.widget.AppCompatImageView
import kotlin.math.min

/**
 * ImageView con supporto a zoom (pizzico), trascinamento quando ingrandita,
 * doppio tocco per ingrandire/rimpicciolire rapidamente, e un callback per
 * il tocco singolo (usato per mostrare/nascondere i controlli, come nella
 * galleria di sistema).
 */
class ZoomableImageView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : AppCompatImageView(context, attrs) {

    private val matrixValues = FloatArray(9)
    private val imageMatrix2 = Matrix()

    private var minScale = 1f
    private var maxScale = 4f
    private var currentScale = 1f

    private var lastFocusX = 0f
    private var lastFocusY = 0f
    private var isDragging = false
    private val dragStart = PointF()

    var onSingleTap: (() -> Unit)? = null

    private val scaleDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            val newScale = (currentScale * detector.scaleFactor).coerceIn(minScale, maxScale)
            val factor = newScale / currentScale
            currentScale = newScale
            imageMatrix2.postScale(factor, factor, detector.focusX, detector.focusY)
            constrainMatrix()
            imageMatrix = imageMatrix2
            return true
        }
    })

    private val gestureDetector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
            onSingleTap?.invoke()
            return true
        }

        override fun onDoubleTap(e: MotionEvent): Boolean {
            val target = if (currentScale > minScale + 0.1f) minScale else 2.5f
            val factor = target / currentScale
            currentScale = target
            imageMatrix2.postScale(factor, factor, e.x, e.y)
            constrainMatrix()
            imageMatrix = imageMatrix2
            return true
        }
    })

    init {
        scaleType = ScaleType.MATRIX
    }

    override fun setImageDrawable(drawable: android.graphics.drawable.Drawable?) {
        super.setImageDrawable(drawable)
        // Ogni volta che arriva una nuova immagine (es. da Glide), riparte
        // da zoom normale invece di mantenere lo zoom della foto precedente.
        post { resetZoom() }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        gestureDetector.onTouchEvent(event)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                dragStart.set(event.x, event.y)
                isDragging = true
                parent?.requestDisallowInterceptTouchEvent(currentScale > minScale + 0.05f)
            }
            MotionEvent.ACTION_MOVE -> {
                if (isDragging && currentScale > minScale + 0.05f && event.pointerCount == 1) {
                    val dx = event.x - dragStart.x
                    val dy = event.y - dragStart.y
                    imageMatrix2.postTranslate(dx, dy)
                    constrainMatrix()
                    imageMatrix = imageMatrix2
                    dragStart.set(event.x, event.y)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isDragging = false
                parent?.requestDisallowInterceptTouchEvent(false)
            }
        }
        return true
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        resetZoom()
    }

    /** Riporta l'immagine allo stato iniziale (adattata, non ingrandita). */
    fun resetZoom() {
        currentScale = 1f
        imageMatrix2.reset()
        val d = drawable ?: return
        val viewWidth = width.toFloat()
        val viewHeight = height.toFloat()
        val drawableWidth = d.intrinsicWidth.toFloat()
        val drawableHeight = d.intrinsicHeight.toFloat()
        if (viewWidth <= 0 || viewHeight <= 0 || drawableWidth <= 0 || drawableHeight <= 0) return

        val scaleFit = min(viewWidth / drawableWidth, viewHeight / drawableHeight)
        val dx = (viewWidth - drawableWidth * scaleFit) / 2f
        val dy = (viewHeight - drawableHeight * scaleFit) / 2f

        imageMatrix2.setScale(scaleFit, scaleFit)
        imageMatrix2.postTranslate(dx, dy)
        imageMatrix = imageMatrix2
    }

    /** Evita di trascinare l'immagine fuori dai bordi visibili quando è ingrandita. */
    private fun constrainMatrix() {
        val d = drawable ?: return
        imageMatrix2.getValues(matrixValues)

        val drawableWidth = d.intrinsicWidth * matrixValues[Matrix.MSCALE_X]
        val drawableHeight = d.intrinsicHeight * matrixValues[Matrix.MSCALE_Y]
        val viewWidth = width.toFloat()
        val viewHeight = height.toFloat()

        var deltaX = 0f
        var deltaY = 0f

        if (drawableWidth > viewWidth) {
            val minX = viewWidth - drawableWidth
            val currentX = matrixValues[Matrix.MTRANS_X]
            deltaX = when {
                currentX > 0 -> -currentX
                currentX < minX -> minX - currentX
                else -> 0f
            }
        } else {
            deltaX = (viewWidth - drawableWidth) / 2f - matrixValues[Matrix.MTRANS_X]
        }

        if (drawableHeight > viewHeight) {
            val minY = viewHeight - drawableHeight
            val currentY = matrixValues[Matrix.MTRANS_Y]
            deltaY = when {
                currentY > 0 -> -currentY
                currentY < minY -> minY - currentY
                else -> 0f
            }
        } else {
            deltaY = (viewHeight - drawableHeight) / 2f - matrixValues[Matrix.MTRANS_Y]
        }

        imageMatrix2.postTranslate(deltaX, deltaY)
    }
}
