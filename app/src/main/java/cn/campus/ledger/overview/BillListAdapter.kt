package cn.campus.ledger.overview

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import cn.campus.ledger.R
import cn.campus.ledger.Ui
import cn.campus.ledger.data.Bill
import cn.campus.ledger.data.Money
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * 明细列表适配器：第 0 项是汇总头（收入/支出/结余 + 记一笔），其余是账单行。
 * 同日只显示一次日期标题；收入绿色、支出深色，分类配不同小图标。
 */
internal class BillListAdapter(
    private val add: () -> Unit,
    private val edit: (Long) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private var report: MonthReport? = null

    fun show(updated: MonthReport) {
        report = updated
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = report?.let { it.bills.size + 1 } ?: 0
    override fun getItemViewType(position: Int): Int = if (position == 0) HEADER else ROW

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == HEADER) {
            Header(inflater.inflate(R.layout.ledger_header, parent, false), add)
        } else {
            Row(inflater.inflate(R.layout.bill_row, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val current = checkNotNull(report)
        if (holder is Header) {
            holder.balance.text = Money.format(current.income - current.expense)
            holder.income.text = Money.format(current.income)
            holder.expense.text = Money.format(current.expense)
            holder.empty.visibility = if (current.bills.isEmpty()) View.VISIBLE else View.GONE
            return
        }

        val row = holder as Row
        val bill = current.bills[position - 1]
        // 与上一行日期不同才是当日第一条，才显示日期标题。
        val firstOfDay = position == 1 || bill.day != current.bills[position - 2].day
        row.date.visibility = if (firstOfDay) View.VISIBLE else View.GONE
        if (firstOfDay) row.date.text = LocalDate.parse(bill.day).format(dayLabel)
        row.category.text = bill.category
        row.note.text = bill.note
        row.note.visibility = if (bill.note.isEmpty()) View.GONE else View.VISIBLE
        val sign = if (bill.income) "+¥" else "−¥"
        row.amount.text = sign + Money.format(bill.cents)
        val context = row.itemView.context
        row.amount.setTextColor(context.getColor(if (bill.income) R.color.brand else R.color.ink))
        row.icon.setImageResource(categoryIcon(bill))
        val iconTint = context.getColor(if (bill.income) R.color.brand_tint else R.color.icon_tint)
        row.icon.background = Ui.background(context, iconTint, 12)
        row.editable.setOnClickListener { edit(bill.id) }
    }

    /** 收入统一用收入图标，支出按分类映射到餐饮/交通/学习/日用/其他。 */
    private fun categoryIcon(bill: Bill): Int {
        if (bill.income) return R.drawable.ic_income
        return when (bill.category) {
            "餐饮" -> R.drawable.ic_food
            "交通" -> R.drawable.ic_commute
            "学习" -> R.drawable.ic_study
            "日用" -> R.drawable.ic_daily
            else -> R.drawable.ic_other
        }
    }

    private class Header(root: View, add: () -> Unit) : RecyclerView.ViewHolder(root) {
        val balance: TextView = root.findViewById(R.id.balance)
        val income: TextView = root.findViewById(R.id.month_income)
        val expense: TextView = root.findViewById(R.id.month_expense)
        val empty: View = root.findViewById(R.id.empty)

        init {
            root.findViewById<View>(R.id.add).setOnClickListener { add() }
        }
    }

    private class Row(root: View) : RecyclerView.ViewHolder(root) {
        val date: TextView = root.findViewById(R.id.date_group)
        val category: TextView = root.findViewById(R.id.bill_category)
        val note: TextView = root.findViewById(R.id.bill_note)
        val amount: TextView = root.findViewById(R.id.bill_amount)
        val icon: ImageView = root.findViewById(R.id.bill_icon)
        val editable: View = root.findViewById(R.id.edit_row)
    }

    private companion object {
        const val HEADER = 0
        const val ROW = 1
        val dayLabel: DateTimeFormatter = DateTimeFormatter.ofPattern("M月d日  EEEE", Locale.CHINA)
    }
}
