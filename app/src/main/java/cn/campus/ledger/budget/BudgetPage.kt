package cn.campus.ledger.budget

import android.app.AlertDialog
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import cn.campus.ledger.MainActivity
import cn.campus.ledger.R
import cn.campus.ledger.Ui
import cn.campus.ledger.data.LedgerDao
import cn.campus.ledger.data.LedgerDb
import cn.campus.ledger.data.Money
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 预算页：按月读取额度与支出，算剩余、进度和日均可用额。
 * requestNumber 用来丢弃切换月份时的过期查询结果，保证显示的是最后选择的月份。
 */
class BudgetPage : Fragment() {
    private lateinit var dao: LedgerDao
    private var limit: Long? = null
    private var requestNumber = 0

    override fun onCreateView(inflater: LayoutInflater, parent: ViewGroup?, state: Bundle?): View =
        inflater.inflate(R.layout.page_budget, parent, false)

    override fun onViewCreated(view: View, state: Bundle?) {
        dao = LedgerDb.get(requireContext())
        view.findViewById<View>(R.id.edit_budget).setOnClickListener { editBudget() }
    }

    override fun onResume() {
        super.onResume()
        reload()
    }

    private fun selectedMonth(): YearMonth = (requireActivity() as MainActivity).selectedMonth()

    /** 先显示「正在读取」，再后台查预算和支出，结果回来时校验请求是否仍然有效。 */
    fun reload() {
        val root = view ?: return
        val month = selectedMonth()
        val request = ++requestNumber
        root.findViewById<View>(R.id.edit_budget).isEnabled = false
        put(root, R.id.budget_label, "月预算")
        put(root, R.id.budget_result, "正在读取")
        put(root, R.id.budget_values, "")
        root.findViewById<View>(R.id.daily_card).visibility = View.GONE
        root.findViewById<View>(R.id.budget_progress).visibility = View.GONE
        LedgerDb.run({
            val used = dao.expenses(month.atDay(1).toString(), month.plusMonths(1).atDay(1).toString())
            Amounts(dao.budget(month.toString()), used)
        }, { amounts ->
            if (request == requestNumber && view === root) showBudget(root, month, amounts)
        }, {
            if (request == requestNumber && view === root) {
                put(root, R.id.budget_result, "读取失败")
                put(root, R.id.budget_values, "可切换月份后重试")
            }
        })
    }

    /** 剩余 = 预算 − 支出；超支取绝对值显示。仅当前月算日均可用：max(0,剩余) / 含今天的剩余天数。 */
    private fun showBudget(root: View, month: YearMonth, amounts: Amounts) {
        val monthlyLimit = amounts.limit
        limit = monthlyLimit
        root.findViewById<Button>(R.id.edit_budget).apply {
            isEnabled = true
            text = if (monthlyLimit == null) "设置预算" else "修改预算"
        }
        if (monthlyLimit == null) {
            put(root, R.id.budget_result, "尚未设置")
            put(root, R.id.budget_values, "本月已用 ¥${Money.format(amounts.used)}")
            return
        }

        val remaining = monthlyLimit - amounts.used
        val label = when {
            remaining < 0 -> "已超出预算"
            remaining == 0L -> "预算已用完"
            else -> "剩余预算"
        }
        put(root, R.id.budget_label, label)
        put(root, R.id.budget_result, "¥${Money.format(abs(remaining))}")
        put(
            root, R.id.budget_values,
            "预算 ¥${Money.format(monthlyLimit)}  ·  已用 ¥${Money.format(amounts.used)}"
        )
        root.findViewById<ProgressBar>(R.id.budget_progress).apply {
            visibility = View.VISIBLE
            progress = (1000 * minOf(1.0, amounts.used.toDouble() / monthlyLimit)).roundToInt()
            contentDescription = "预算使用进度"
        }

        val today = LocalDate.now()
        if (month == YearMonth.from(today)) {
            val days = month.lengthOfMonth() - today.dayOfMonth + 1
            val dailyCents = maxOf(0, remaining) / days
            root.findViewById<View>(R.id.daily_card).visibility = View.VISIBLE
            put(root, R.id.daily_allowance, "¥${Money.format(dailyCents)}")
            put(root, R.id.daily_days, "剩余 $days 天（含今天）")
        }
    }

    private fun editBudget() {
        val month = selectedMonth()
        val context = requireContext()
        val input = EditText(context).apply {
            isSingleLine = true
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            hint = "输入金额（元）"
            limit?.let { setText(Money.format(it)) }
        }
        val margin = Ui.dp(context, 24)
        val field = FrameLayout(context).apply {
            setPadding(margin, 0, margin, 0)
            addView(input)
        }

        val dialog = AlertDialog.Builder(context)
            .setTitle("$month 生活费预算")
            .setView(field)
            .setNegativeButton("取消", null)
            .setPositiveButton("保存", null)
            .show()
        val save = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
        save.setOnClickListener {
            val cents = try {
                Money.parse(input.text.toString().trim())
            } catch (_: IllegalArgumentException) {
                input.error = "请输入大于零的金额，最多两位小数"
                return@setOnClickListener
            }
            save.isEnabled = false
            LedgerDb.run({
                dao.setBudget(MonthlyBudget(month.toString(), cents))
            }, {
                dialog.dismiss()
                reload()
            }, {
                save.isEnabled = true
                if (isAdded) Toast.makeText(context, "预算保存失败，请重试", Toast.LENGTH_SHORT).show()
            })
        }
    }

    private fun put(root: View, id: Int, text: String) {
        root.findViewById<TextView>(id).text = text
    }

    private data class Amounts(val limit: Long?, val used: Long)
}
