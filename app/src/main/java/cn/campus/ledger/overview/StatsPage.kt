package cn.campus.ledger.overview

import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.TextView
import cn.campus.ledger.MainActivity
import cn.campus.ledger.R
import cn.campus.ledger.data.Bill
import cn.campus.ledger.data.Money
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

/**
 * 统计页：顶部切换「支出 / 收入」，展示分类环形图、图例占比和每日走势折线图。
 * 两种模式共用同一份 MonthReport，只取对应的总额与排行。
 */
class StatsPage : MonthlyPage() {
    private var report: MonthReport? = null

    override fun onCreateView(inflater: LayoutInflater, parent: ViewGroup?, state: Bundle?): View =
        inflater.inflate(R.layout.monthly_stats, parent, false)

    override fun onViewCreated(page: View, state: Bundle?) {
        val host = requireActivity() as MainActivity
        page.findViewById<RadioGroup>(R.id.stats_mode).apply {
            check(if (host.showingIncomeStats) R.id.stats_income else R.id.stats_expenses)
            setOnCheckedChangeListener { _, button ->
                host.showingIncomeStats = button == R.id.stats_income
                report?.let { showStats(it) }
            }
        }
    }

    override fun display(report: MonthReport) {
        this.report = report
        showStats(report)
    }

    override fun onDestroyView() {
        report = null
        super.onDestroyView()
    }

    /** 总额为 0 时只显示「本月暂无 X」空状态；否则渲染环形图、图例和折线图。 */
    private fun showStats(report: MonthReport) {
        val page = requireView()
        val income = (requireActivity() as MainActivity).showingIncomeStats
        val kind = if (income) "收入" else "支出"
        val total = if (income) report.income else report.expense
        val ranking = if (income) report.incomeRanking else report.expenseRanking
        text(page, R.id.stats_total_label, "当月总${kind}（元）")
        text(page, R.id.stats_total, Money.format(total))
        text(page, R.id.stats_empty, "本月暂无$kind")
        page.findViewById<View>(R.id.stats_scroll).scrollTo(0, 0)
        page.findViewById<View>(R.id.stats_empty).visibility = if (total == 0L) View.VISIBLE else View.GONE
        page.findViewById<View>(R.id.stats_charts).visibility = if (total == 0L) View.GONE else View.VISIBLE
        val list = page.findViewById<LinearLayout>(R.id.ranking)
        list.removeAllViews()
        if (total == 0L) return

        text(page, R.id.stats_distribution_label, "${kind}分布")
        text(page, R.id.stats_trend_label, "每日${kind}走势（元）")
        page.findViewById<CategoryRing>(R.id.category_ring).show(ranking, total)
        val percent = NumberFormat.getPercentInstance(Locale.CHINA).apply { maximumFractionDigits = 1 }
        for ((category, cents) in ranking) {
            val row = layoutInflater.inflate(R.layout.stat_category_row, list, false)
            text(row, R.id.category_name, category)
            text(row, R.id.category_sum, "¥${Money.format(cents)}")
            text(row, R.id.category_share, percent.format(cents.toDouble() / total))
            row.findViewById<View>(R.id.category_marker).background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(CategoryRing.categoryColor(requireContext(), category))
            }
            list.addView(row)
        }
        showTrend(page, report.bills, income, kind)
    }

    /** 按日累加另一方向的账单，标出金额最高的一天；当前月只画到今天，历史月画整月。 */
    private fun showTrend(page: View, bills: List<Bill>, income: Boolean, kind: String) {
        val month = selectedMonth()
        val today = LocalDate.now()
        val daily = LongArray(month.lengthOfMonth())
        var lastDay = if (month == YearMonth.from(today)) today.dayOfMonth else daily.size
        for (bill in bills) {
            if (bill.income != income) continue
            val day = LocalDate.parse(bill.day).dayOfMonth
            daily[day - 1] += bill.cents
            lastDay = maxOf(lastDay, day)
        }

        var peak = 0
        for (index in 1 until lastDay) {
            if (daily[index] > daily[peak]) peak = index
        }
        val summary = "最高 ${peak + 1} 日  ¥${Money.format(daily[peak])}"
        text(page, R.id.stats_peak, summary)
        page.findViewById<DailyTrend>(R.id.daily_trend).apply {
            contentDescription = "每日${kind}折线图。1 日至 $lastDay 日。$summary"
            show(daily.copyOf(lastDay), daily[peak])
        }
    }

    private fun text(root: View, id: Int, content: String) {
        root.findViewById<TextView>(id).text = content
    }
}
