package ru.netology.nmedia.ui

import android.animation.AnimatorSet
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PointF
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.core.content.withStyledAttributes
import ru.netology.nmedia.R
import ru.netology.nmedia.util.AndroidUtils
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class StatsView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
    defStyleRes: Int = 0,
) : View(context, attrs, defStyleAttr, defStyleRes) {

    private var radius = 0F
    private var center = PointF(0F, 0F)
    private var oval = RectF(0F, 0F, 0F, 0F)

    private var lineWidth = AndroidUtils.dp(context, 5F).toFloat()
    private var fontSize = AndroidUtils.dp(context, 40F).toFloat()
    private var colors = emptyList<Int>()
    private var resolvedColors = emptyList<Int>()

    private var progress = 0F
    private var rotationProgress = 0F
    private var animatorSet: AnimatorSet? = null

    init {
        context.withStyledAttributes(attrs, R.styleable.StatsView) {
            lineWidth = getDimension(R.styleable.StatsView_lineWidth, lineWidth)
            fontSize = getDimension(R.styleable.StatsView_fontSize, fontSize)
            val resId = getResourceId(R.styleable.StatsView_colors, 0)
            colors = if (resId != 0) {
                resources.getIntArray(resId).toList()
            } else {
                emptyList()
            }
        }
    }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = lineWidth
        strokeCap = Paint.Cap.BUTT
        strokeJoin = Paint.Join.ROUND
    }

    private val capPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val overlapPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = lineWidth
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        textAlign = Paint.Align.CENTER
        textSize = fontSize
    }

    var data: List<Float> = emptyList()
        set(value) {
            field = value
            resolvedColors = value.mapIndexed { index, _ ->
                colors.getOrNull(index) ?: randomColor()
            }
            update()
        }

    override fun onDetachedFromWindow() {
        animatorSet?.cancel()
        animatorSet = null
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        radius = min(w, h) / 2F - lineWidth / 2F
        center = PointF(w / 2F, h / 2F)
        oval = RectF(
            center.x - radius,
            center.y - radius,
            center.x + radius,
            center.y + radius,
        )
    }

    override fun onDraw(canvas: Canvas) {
        if (data.isEmpty()) return

        val total = data.sum()
        if (total <= 0F) return

        val baseStart = -90F + 360F * rotationProgress
        var startFrom = baseStart

        val segmentStarts = mutableListOf<Float>()
        val segmentAngles = mutableListOf<Float>()

        data.forEachIndexed { index, datum ->
            val angle = 360F * datum / total
            val color = resolvedColors.getOrElse(index) { randomColor() }

            segmentStarts += startFrom
            segmentAngles += angle

            paint.color = color
            canvas.drawArc(
                oval,
                startFrom,
                angle * progress,
                false,
                paint,
            )

            if (progress > 0F) {
                capPaint.color = color
                val radians = Math.toRadians(startFrom.toDouble())
                val x = center.x + radius * cos(radians).toFloat()
                val y = center.y + radius * sin(radians).toFloat()
                canvas.drawCircle(x, y, lineWidth / 2F, capPaint)
            }

            startFrom += angle
        }

        // Наплыв второго сегмента на первый
        if (segmentStarts.size > 1 && progress > 0F) {
            val overlapAngle = 6F
            val purpleStart = segmentStarts[1]
            val purpleColor = resolvedColors[1]

            overlapPaint.color = purpleColor
            canvas.drawArc(
                oval,
                purpleStart - overlapAngle,
                overlapAngle * progress,
                false,
                overlapPaint,
            )
        }

        canvas.drawText(
            "%.2f%%".format(progress * 100F),
            center.x,
            center.y + textPaint.textSize / 4F,
            textPaint,
        )
    }

    private fun update() {
        animatorSet?.cancel()

        progress = 0F
        rotationProgress = 0F

        if (data.isEmpty() || data.sum() <= 0F) {
            invalidate()
            return
        }

        val fillAnimator = ValueAnimator.ofFloat(0F, 1F).apply {
            duration = 1200L
            interpolator = LinearInterpolator()
            addUpdateListener { animator ->
                progress = animator.animatedValue as Float
                invalidate()
            }
        }

        val rotateAnimator = ValueAnimator.ofFloat(0F, 1F).apply {
            duration = 1200L
            interpolator = LinearInterpolator()
            addUpdateListener { animator ->
                rotationProgress = animator.animatedValue as Float
                invalidate()
            }
        }

        animatorSet = AnimatorSet().apply {
            playTogether(fillAnimator, rotateAnimator)
            start()
        }
    }

    private fun randomColor(): Int =
        Random.nextInt(0xFF000000.toInt(), 0xFFFFFFFF.toInt())
}