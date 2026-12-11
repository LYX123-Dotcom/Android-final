package cn.campus.ledger.overview

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import cn.campus.ledger.R
import cn.campus.ledger.Ui

/**
 * 分类环形图（自定义 View）：每个扇区角度 = 分类金额 / 当前总额 × 360，
 * 从 12 点方向（−90°）顺时针绘制，颜色由 categoryColor 按分类取。
 */
class CategoryRing(context: Context, attrs: AttributeSet?) : View(context, attrs) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = Ui.dp(context, 19).toFloat()
    }
    private val bounds = RectF()
    private var ranking: List<Map.Entry<String, Long>> = emptyList()
    private var total = 0L

    internal fun show(ranking: List<Map.Entry<String, Long>>, total: Long) {
        this.ranking = ranking
        this.total = total
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (total <= 0) return

        val middleX = width / 2f
        val middleY = height / 2f
        val radius = (minOf(width, height) - paint.strokeWidth) / 2f - Ui.dp(context, 2)
        if (radius <= 0) return
        bounds.set(middleX - radius, middleY - radius, middleX + radius, middleY + radius)

        var start = -90f
        for ((category, cents) in ranking) {
            val span = (360.0 * cents / total).toFloat()
            paint.color = categoryColor(context, category)
            canvas.drawArc(bounds, start, span, false, paint)
            start += span
        }
    }

    /** 分类到 chart_* 颜色的映射，图例圆点和扇区共用，保证颜色一致。 */
    internal companion object {
        fun categoryColor(context: Context, name: String): Int = context.getColor(
            when (name) {
                "生活费", "餐饮" -> R.color.chart_food
                "交通" -> R.color.chart_transport
                "兼职", "学习" -> R.color.chart_study
                "日用" -> R.color.chart_daily
                else -> R.color.chart_other
            }
        )
    }
}
