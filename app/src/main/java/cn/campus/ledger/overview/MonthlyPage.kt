package cn.campus.ledger.overview

import android.view.View
import android.widget.Toast
import androidx.fragment.app.Fragment
import cn.campus.ledger.MainActivity
import cn.campus.ledger.data.LedgerDb

abstract class MonthlyPage : Fragment() {
    private var requestNumber = 0

    protected fun selectedMonth() = (requireActivity() as MainActivity).selectedMonth()

    override fun onResume() {
        super.onResume()
        reload()
    }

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
