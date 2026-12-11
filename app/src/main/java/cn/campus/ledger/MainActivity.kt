package cn.campus.ledger

import android.os.Bundle
import android.widget.TextView
import androidx.fragment.app.FragmentActivity
import cn.campus.ledger.budget.BudgetPage
import cn.campus.ledger.overview.DetailsPage
import cn.campus.ledger.overview.MonthlyPage
import cn.campus.ledger.overview.StatsPage
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * 主界面：持有「当前月份」和「当前 Tab」，三个页面共用这两个状态。
 * 切月只通知当前页刷新；旋转屏幕时月份、Tab、统计模式都从 Bundle 恢复。
 */
class MainActivity : FragmentActivity() {
    private lateinit var month: YearMonth
    private var tab = 0
    var showingIncomeStats = false

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        month = state?.getString("month")?.let(YearMonth::parse) ?: YearMonth.now()
        tab = state?.getInt("tab") ?: 0
        showingIncomeStats = state?.getBoolean("showingIncomeStats") ?: false
        setContentView(R.layout.activity_main)
        Ui.insets(findViewById(R.id.root))

        findViewById<TextView>(R.id.previous).setOnClickListener { moveMonth(-1) }
        findViewById<TextView>(R.id.next).setOnClickListener { moveMonth(1) }
        tabs.forEachIndexed { index, id ->
            findViewById<TextView>(id).setOnClickListener {
                if (tab != index) {
                    tab = index
                    refreshHeader()
                    showPage()
                }
            }
        }
        refreshHeader()
        if (supportFragmentManager.findFragmentById(R.id.content) == null) showPage()
    }

    /** 供三个 Tab 读取共享的当前月份。 */
    fun selectedMonth(): YearMonth = month

    /** 切月后按当前页类型分别刷新：明细/统计继承 MonthlyPage，预算页单独处理。 */
    private fun moveMonth(step: Long) {
        month = month.plusMonths(step)
        refreshHeader()
        when (val page = supportFragmentManager.findFragmentById(R.id.content)) {
            is MonthlyPage -> page.reload()
            is BudgetPage -> page.reload()
        }
    }

    /** 按 Tab 下标替换 content 容器里的 Fragment：0 明细、1 统计、2 预算。 */
    private fun showPage() {
        val page = when (tab) {
            1 -> StatsPage()
            2 -> BudgetPage()
            else -> DetailsPage()
        }
        supportFragmentManager.beginTransaction().replace(R.id.content, page).commit()
    }

    private fun refreshHeader() {
        findViewById<TextView>(R.id.month).text = month.format(monthLabel)
        findViewById<TextView>(R.id.page_title).text = titles[tab]
        tabs.forEachIndexed { index, id ->
            findViewById<TextView>(id).apply {
                isSelected = index == tab
                setBackgroundResource(if (isSelected) R.drawable.active_tab else android.R.color.transparent)
            }
        }
    }

    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        out.putString("month", month.toString())
        out.putInt("tab", tab)
        out.putBoolean("showingIncomeStats", showingIncomeStats)
    }

    private companion object {
        val monthLabel: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy年M月", Locale.CHINA)
        val tabs = intArrayOf(R.id.nav_ledger, R.id.nav_stats, R.id.nav_budget)
        val titles = arrayOf("校园账本", "分类统计", "生活费预算")
    }
}
