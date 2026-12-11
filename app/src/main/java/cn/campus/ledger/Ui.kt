package cn.campus.ledger

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.WindowInsets
import kotlin.math.roundToInt

/** 通用 UI 工具：dp 换算、圆角背景、系统栏内边距。 */
object Ui {
    /** dp 转 px，Canvas 绘制和自定义 View 里都要用像素值。 */
    fun dp(context: Context, value: Int): Int =
        (context.resources.displayMetrics.density * value).roundToInt()

    fun background(context: Context, color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(context, radius).toFloat()
    }

    /** 把状态栏、导航栏、刘海的安全区转成 padding，避免内容被系统栏遮挡。 */
    fun insets(root: View) {
        root.setOnApplyWindowInsetsListener { view, window ->
            val edges = window.getInsets(
                WindowInsets.Type.systemBars() or WindowInsets.Type.ime() or WindowInsets.Type.displayCutout()
            )
            view.setPadding(edges.left, edges.top, edges.right, edges.bottom)
            window
        }
    }
}
