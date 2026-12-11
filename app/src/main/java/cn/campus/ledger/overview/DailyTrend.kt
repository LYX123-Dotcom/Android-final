package cn.campus.ledger.overview

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.icu.text.CompactDecimalFormat
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import cn.campus.ledger.R
import cn.campus.ledger.Ui
import java.math.BigDecimal
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

/**
 * 每日走势折线图（自定义 View）：纵轴刻度按峰值自动取整，
 * 依次画网格线、渐变面积、折线和金额点，点只在非零日期绘制。
 */
class DailyTrend(context: Context, attrs: AttributeSet?) : View(context, attrs) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Path()
    private val area = Path()
    private val lineColor = context.getColor(R.color.brand)
    private val gridColor = context.getColor(R.color.outline)
    private val labelColor = context.getColor(R.color.muted)
    private val fillStart = context.getColor(R.color.chart_fill_start)
    private val fillEnd = context.getColor(R.color.chart_fill_end)
    private val compact = CompactDecimalFormat.getInstance(Locale.CHINA, CompactDecimalFormat.CompactStyle.SHORT)
    private var daily = LongArray(0)
    private var step = 0L

    internal fun show(daily: LongArray, peak: Long) {
        this.daily = daily
        step = axisStep(peak)
        invalidate()
    }

    /** 纵轴刻度：峰值分 3 档后向下取 10 的幂，再选 1/2/2.5/5/10 中够用的最小倍数。 */
    private fun axisStep(peak: Long): Long {
        val target = maxOf(1.0, peak.toDouble() / LEVELS)
        val base = 10.0.pow(floor(log10(target)))
        val multiple = axisMultiples.first { it * base >= target }
        return ceil(multiple * base).toLong()
    }

    private fun formatAxis(cents: Long): String = if (cents >= 1_000_000) {
        compact.format(cents / 100.0)
    } else {
        BigDecimal.valueOf(cents, 2).stripTrailingZeros().toPlainString()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (daily.isEmpty()) return

        paint.style = Paint.Style.FILL
        paint.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 11f, resources.displayMetrics)
        paint.textAlign = Paint.Align.LEFT
        val ticks = Array(LEVELS + 1) { formatAxis(step * it) }
        val labelWidth = ticks.maxOf { paint.measureText(it) }
        val left = labelWidth + Ui.dp(context, 10)
        val right = (width - Ui.dp(context, 10)).toFloat()
        val top = -paint.ascent() + Ui.dp(context, 2)
        val bottom = height - (paint.descent() - paint.ascent()) - Ui.dp(context, 7)
        if (right <= left || bottom <= top) return

        for (i in ticks.indices) {
            val y = bottom - (bottom - top) * i / LEVELS
            paint.color = gridColor
            paint.strokeWidth = Ui.dp(context, 1).toFloat()
            canvas.drawLine(left, y, right, y, paint)
            paint.color = labelColor
            canvas.drawText(ticks[i], 0f, y - (paint.ascent() + paint.descent()) / 2f, paint)
        }

        line.reset()
        for (index in daily.indices) {
            val x = pointX(index, left, right)
            val y = pointY(index, top, bottom)
            if (index == 0) line.moveTo(x, y) else line.lineTo(x, y)
        }
        area.set(line)
        area.lineTo(pointX(daily.lastIndex, left, right), bottom)
        area.lineTo(pointX(0, left, right), bottom)
        area.close()
        paint.color = lineColor
        paint.shader = LinearGradient(0f, top, 0f, bottom, fillStart, fillEnd, Shader.TileMode.CLAMP)
        canvas.drawPath(area, paint)
        paint.shader = null

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = Ui.dp(context, 2).toFloat()
        paint.strokeJoin = Paint.Join.ROUND
        canvas.drawPath(line, paint)
        paint.style = Paint.Style.FILL
        for (index in daily.indices) {
            if (daily[index] != 0L) {
                canvas.drawCircle(
                    pointX(index, left, right), pointY(index, top, bottom), Ui.dp(context, 3).toFloat(), paint
                )
            }
        }

        paint.color = labelColor
        val baseline = height - paint.descent()
        canvas.drawText("1日", left, baseline, paint)
        if (daily.size >= 8) {
            val middleDay = (daily.size + 1) / 2
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText("${middleDay}日", pointX(middleDay - 1, left, right), baseline, paint)
        }
        if (daily.size > 1) {
            paint.textAlign = Paint.Align.RIGHT
            canvas.drawText("${daily.size}日", right, baseline, paint)
        }
    }

    private fun pointX(index: Int, left: Float, right: Float): Float = if (daily.size == 1) {
        (left + right) / 2
    } else {
        left + (right - left) * index / daily.lastIndex
    }

    /** 金额到 Y 坐标：值越大越靠上，满量程对应顶端。 */
    private fun pointY(index: Int, top: Float, bottom: Float): Float =
        bottom - ((bottom - top) * daily[index] / (step.toDouble() * LEVELS)).toFloat()

    private companion object {
        const val LEVELS = 3
        val axisMultiples = doubleArrayOf(1.0, 2.0, 2.5, 5.0, 10.0)
    }
}
