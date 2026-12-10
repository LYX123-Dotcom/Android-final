package cn.campus.ledger

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.WindowInsets
import kotlin.math.roundToInt

object Ui {
    fun dp(context: Context, value: Int): Int =
        (context.resources.displayMetrics.density * value).roundToInt()

    fun background(context: Context, color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(context, radius).toFloat()
    }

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
