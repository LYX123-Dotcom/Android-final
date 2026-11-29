package cn.campus.ledger.overview

import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import cn.campus.ledger.MainActivity
import cn.campus.ledger.R
import cn.campus.ledger.Ui
import cn.campus.ledger.data.Budget
import cn.campus.ledger.data.LedgerDb
import cn.campus.ledger.data.Money
import java.text.NumberFormat
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

class BudgetPage : Fragment(), MonthAware {

    private var requestNumber = 0
    private var spent = 0L
    private var limit: Long? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        parent: ViewGroup?,
        state: Bundle?
    ): View = inflater.inflate(R.layout.budget_page, parent, false).also { root ->
        root.findViewById<View>(R.id.set_budget).setOnClickListener { askBudget() }
    }

    override fun onResume() {
        super.onResume()
        reload()
    }

    override fun onMonthChanged() {
        reload()
    }

    private fun selectedMonth(): YearMonth =
        (requireActivity() as MainActivity).selectedMonth()

    private fun reload() {
        val root: View = view ?: return
        val month = selectedMonth()
        val context = requireContext().applicationContext
        val request = ++requestNumber
        root.visibility = View.INVISIBLE
        LedgerDb.run(
            job = {
                val dao = LedgerDb.get(context)
                val report = MonthReport(
                    dao.month(
                        month.atDay(1).toString(),
                        month.plusMonths(1).atDay(1).toString()
                    )
                )
                report.expense to dao.budget(month.toString())?.cents
            },
            onSuccess = { (used, saved) ->
                if (request != requestNumber || root !== view) return@run
                spent = used
                limit = saved
                render(root)
                root.visibility = View.VISIBLE
            },
            onFailure = {
                if (request != requestNumber || root !== view) return@run
                root.visibility = View.VISIBLE
                Toast.makeText(context, "预算读取失败，请切换月份重试", Toast.LENGTH_LONG).show()
            }
        )
    }

    private fun render(root: View) {
        val amount = root.findViewById<TextView>(R.id.budget_amount)
        val bar = root.findViewById<ProgressBar>(R.id.budget_bar)
        val hint = root.findViewById<TextView>(R.id.budget_hint)
        val used = root.findViewById<TextView>(R.id.budget_used)
        val left = root.findViewById<TextView>(R.id.budget_left)
        val rate = root.findViewById<TextView>(R.id.budget_rate)
        val button = root.findViewById<Button>(R.id.set_budget)

        used.text = "¥" + Money.format(spent)
        val current = limit
        if (current == null || current <= 0L) {
            amount.text = "未设置"
            bar.progress = 0
            hint.text = "设置本月预算，随时知道还能花多少"
            hint.setTextColor(Color.parseColor("#D1E6DA"))
            left.text = "—"
            left.setTextColor(Color.parseColor("#1B392C"))
            rate.text = "—"
            rate.setTextColor(Color.parseColor("#1B392C"))
            button.text = "设置本月预算"
            return
        }
        val over = spent - current
        val share = spent.toDouble() / current
        amount.text = "¥" + Money.format(current)
        bar.progress = (share.coerceIn(0.0, 1.0) * 1000).roundToInt()
        hint.text = if (over > 0L) {
            "已超出 ¥" + Money.format(over)
        } else {
            "已用 " + PERCENT.format(share.coerceAtMost(1.0)) + "，还剩 ¥" + Money.format(-over)
        }
        hint.setTextColor(Color.parseColor(if (over > 0L) "#FFD2C4" else "#D1E6DA"))
        left.text = if (over > 0L) "−¥" + Money.format(over) else "¥" + Money.format(-over)
        left.setTextColor(Color.parseColor(if (over > 0L) "#B23B24" else "#1B392C"))
        rate.text = PERCENT.format(share)
        rate.setTextColor(Color.parseColor(if (over > 0L) "#B23B24" else "#1B392C"))
        button.text = "修改本月预算"
    }

    private fun askBudget() {
        val month = selectedMonth()
        val context = requireContext()
        val input = EditText(context).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            hint = "例如 1500"
            setText(limit?.let { Money.format(it) } ?: "")
            setSelection(text.length)
        }
        val box = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(Ui.dp(context, 22), Ui.dp(context, 10), Ui.dp(context, 22), 0)
            addView(input)
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(month.format(MONTH) + " 生活费预算")
            .setMessage("按月设置，只影响当前所选月份")
            .setView(box)
            .setNegativeButton("取消", null)
            .setPositiveButton("保存", null)
            .create()
        if (limit != null) {
            dialog.setButton(AlertDialog.BUTTON_NEUTRAL, "清除") { _, _ -> clearBudget(month) }
        }
        dialog.show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val cents = try {
                Money.parse(input.text.toString().trim())
            } catch (_: IllegalArgumentException) {
                input.error = "请输入大于零的金额，最多八位整数和两位小数"
                return@setOnClickListener
            }
            dialog.dismiss()
            saveBudget(month, cents)
        }
    }

    private fun saveBudget(month: YearMonth, cents: Long) {
        val context = requireContext().applicationContext
        LedgerDb.run(
            job = {
                LedgerDb.get(context).saveBudget(Budget(month.toString(), cents))
                cents
            },
            onSuccess = { saved ->
                if (month != selectedMonth()) return@run
                limit = saved
                view?.let { render(it) }
            },
            onFailure = {
                if (!isAdded) return@run
                Toast.makeText(context, "预算保存失败，请重试", Toast.LENGTH_SHORT).show()
            }
        )
    }

    private fun clearBudget(month: YearMonth) {
        val context = requireContext().applicationContext
        LedgerDb.run(
            job = { LedgerDb.get(context).clearBudget(month.toString()) },
            onSuccess = {
                if (month != selectedMonth()) return@run
                limit = null
                view?.let { render(it) }
            },
            onFailure = {
                if (!isAdded) return@run
                Toast.makeText(context, "预算清除失败，请重试", Toast.LENGTH_SHORT).show()
            }
        )
    }

    private companion object {
        val PERCENT: NumberFormat = NumberFormat.getPercentInstance(Locale.CHINA).apply {
            maximumFractionDigits = 1
        }
        val MONTH: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy年M月", Locale.CHINA)
    }
}
