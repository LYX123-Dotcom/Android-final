package cn.campus.ledger.overview

import android.view.View
import android.widget.Toast
import androidx.fragment.app.Fragment
import cn.campus.ledger.MainActivity
import cn.campus.ledger.data.LedgerDb

/**
 * 月度页基类：明细页和统计页共用。
 * 进入页面、切月、编辑返回时都会 reload；同一时刻只认最后一次请求的结果。
 */
abstract class MonthlyPage : Fragment() {
    private var requestNumber = 0

    protected fun selectedMonth() = (requireActivity() as MainActivity).selectedMonth()

    override fun onResume() {
        super.onResume()
        reload()
    }

    /** 后台查 [月初, 下月初) 的账单交给子类渲染；请求号防止快切月份时旧数据覆盖新数据。 */
    fun reload() {
        val root = view ?: return
        val month = selectedMonth()
        val context = requireContext().applicationContext
        val request = ++requestNumber
        root.visibility = View.INVISIBLE
        LedgerDb.run({
            val dao = LedgerDb.get(context)
            MonthReport(dao.month(month.atDay(1).toString(), month.plusMonths(1).atDay(1).toString()))
        }, { report ->
            if (request == requestNumber && root === view) {
                display(report)
                root.visibility = View.VISIBLE
            }
        }, {
            if (request == requestNumber && root === view) {
                Toast.makeText(context, "账单读取失败，请切换月份重试", Toast.LENGTH_LONG).show()
            }
        })
    }

    protected abstract fun display(report: MonthReport)
}
